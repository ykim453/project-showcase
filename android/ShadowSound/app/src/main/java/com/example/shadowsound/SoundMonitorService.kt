package com.example.shadowsound

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.mediapipe.tasks.audio.audioclassifier.AudioClassifier
import com.google.mediapipe.tasks.audio.core.RunningMode
import com.google.mediapipe.tasks.components.containers.AudioData
import com.google.mediapipe.tasks.core.BaseOptions
import kotlin.concurrent.thread
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

class SoundMonitorService : Service() {

    companion object {
        const val ACTION_START = "com.example.shadowsound.START"
        const val ACTION_STOP = "com.example.shadowsound.STOP"
        private const val CHANNEL_MONITOR = "shadow_monitor"
        private const val CHANNEL_ALERT = "shadow_alert"
        private const val NOTIF_MONITOR_ID = 1001
        private const val NOTIF_ALERT_ID = 1002
        private const val SAMPLE_RATE = 16000
        private const val WINDOW_SAMPLES = 15600 // YAMNet 0.975s window at 16kHz
        private const val HOP_SAMPLES = 7800     // Classify every ~0.49s
        private const val COOLDOWN_MS = 4500L
        private const val TAG = "ShadowSoundService"

        fun triggerVibration(context: Context, sound: DangerSound) {
            if (!SoundEventStore.vibrateEnabled) return
            val vibrator: Vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val effect = if (vibrator.hasAmplitudeControl()) {
                    VibrationEffect.createWaveform(sound.vibrationTimings, sound.vibrationAmps, -1)
                } else {
                    VibrationEffect.createWaveform(sound.vibrationTimings, -1)
                }
                vibrator.vibrate(effect)
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(sound.vibrationTimings, -1)
            }
        }
    }

    @Volatile private var isRunning = false
    private var workerThread: Thread? = null
    private var classifier: AudioClassifier? = null
    private var lastAlertTime = 0L
    private var lastCandidateId: String? = null
    private var candidateStreak = 0

    override fun onCreate() {
        super.onCreate()
        SoundEventStore.loadPrefs(this)
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopMonitoring()
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        if (!isRunning) {
            startMonitoring()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        stopMonitoring()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startAsForeground() {
        val notification = buildMonitorNotification("실시간 AI 위험 소리 감지 중...")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIF_MONITOR_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIF_MONITOR_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startMonitoring() {
        isRunning = true
        SoundEventStore.setMonitoring(true, "YAMNet AI 모델 초기화 중...")

        workerThread = thread(name = "ShadowSoundAudioThread") {
            var recorder: AudioRecord? = null
            try {
                val baseOptions = BaseOptions.builder()
                    .setModelAssetPath("yamnet.tflite")
                    .build()
                val options = AudioClassifier.AudioClassifierOptions.builder()
                    .setBaseOptions(baseOptions)
                    .setRunningMode(RunningMode.AUDIO_CLIPS)
                    .setMaxResults(8)
                    .setScoreThreshold(0.05f)
                    .build()
                classifier = AudioClassifier.createFromOptions(this, options)

                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(HOP_SAMPLES * 2)

                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    SoundEventStore.setMonitoring(false, "마이크 초기화에 실패했습니다.")
                    stopSelf()
                    return@thread
                }

                val format = AudioData.AudioDataFormat.builder()
                    .setNumOfChannels(1)
                    .setSampleRate(SAMPLE_RATE.toFloat())
                    .build()

                val ringBuffer = FloatArray(WINDOW_SAMPLES)
                val shortBuf = ShortArray(HOP_SAMPLES)
                var filled = false

                recorder.startRecording()
                SoundEventStore.setMonitoring(true, "실시간 AI 감지 중 (YAMNet)")

                while (isRunning) {
                    val read = recorder.read(shortBuf, 0, shortBuf.size)
                    if (read <= 0) continue

                    // Shift ring buffer left and append new normalized PCM samples
                    val shift = read.coerceAtMost(WINDOW_SAMPLES)
                    System.arraycopy(ringBuffer, shift, ringBuffer, 0, WINDOW_SAMPLES - shift)
                    var sumSq = 0.0
                    for (i in 0 until shift) {
                        val f = shortBuf[i] / 32768.0f
                        ringBuffer[WINDOW_SAMPLES - shift + i] = f
                        sumSq += (f * f)
                    }
                    filled = true

                    val rms = sqrt(sumSq / shift.coerceAtLeast(1)).toFloat()
                    val db = (20.0 * log10(rms.coerceAtLeast(1e-4f)) + 96.0).toInt().coerceIn(22, 110)

                    // Downsample latest slice for live waveform
                    val wave = FloatArray(64)
                    val chunk = (shift / 64).coerceAtLeast(1)
                    for (i in 0 until 64) {
                        val start = (WINDOW_SAMPLES - shift) + i * chunk
                        val end = (start + chunk).coerceAtMost(WINDOW_SAMPLES)
                        var peak = 0f
                        for (j in start until end) {
                            if (abs(ringBuffer[j]) > abs(peak)) peak = ringBuffer[j]
                        }
                        wave[i] = (peak * 2.8f).coerceIn(-1f, 1f)
                    }

                    if (!filled) continue

                    val audioData = AudioData.create(format, WINDOW_SAMPLES)
                    audioData.load(ringBuffer)
                    val result = classifier?.classify(audioData)

                    val categories = result
                        ?.classificationResults()
                        ?.firstOrNull()
                        ?.classifications()
                        ?.firstOrNull()
                        ?.categories()
                        ?: emptyList()

                    val topRaw = categories.maxByOrNull { it.score() }
                        ?.let { "${it.categoryName()} (${(it.score() * 100).toInt()}%)" }
                        ?: "조용함"

                    val probs = mutableMapOf<DangerSound, Int>()
                    var bestDanger: DangerSound? = null
                    var bestScore = 0f

                    for (sound in DangerSound.entries) {
                        val score = categories
                            .filter { it.categoryName() in sound.yamnetLabels }
                            .maxOfOrNull { it.score() } ?: 0f
                        probs[sound] = (score * 100).toInt().coerceIn(0, 100)
                        if (score > bestScore) {
                            bestScore = score
                            bestDanger = sound
                        }
                    }

                    SoundEventStore.updateLiveAudio(db, wave, topRaw, probs)

                    val threshold = SoundEventStore.confidenceThreshold
                    val now = System.currentTimeMillis()
                    if (bestDanger != null && bestScore >= threshold) {
                        val requiredStreak = if (bestDanger == DangerSound.GLASS) 1 else 2
                        if (lastCandidateId == bestDanger.id) {
                            candidateStreak += 1
                        } else {
                            lastCandidateId = bestDanger.id
                            candidateStreak = 1
                        }

                        if (candidateStreak >= requiredStreak && now - lastAlertTime > COOLDOWN_MS) {
                            lastAlertTime = now
                            candidateStreak = 0
                            val event = SoundEvent(
                                sound = bestDanger,
                                confidence = (bestScore * 100).toInt().coerceIn(1, 99),
                                db = db,
                                timestampMs = now,
                                isSimulated = false
                            )
                            SoundEventStore.emitAlert(applicationContext, event)
                            triggerVibration(applicationContext, bestDanger)
                            showAlertNotification(event)
                        }
                    } else {
                        candidateStreak = 0
                        lastCandidateId = null
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Audio monitor error", e)
                SoundEventStore.setMonitoring(false, "오류: ${e.localizedMessage ?: "감지 중단"}")
            } finally {
                try { recorder?.stop() } catch (_: Exception) {}
                try { recorder?.release() } catch (_: Exception) {}
                try { classifier?.close() } catch (_: Exception) {}
                classifier = null
            }
        }
    }

    private fun stopMonitoring() {
        isRunning = false
        try {
            workerThread?.join(600)
        } catch (_: Exception) {}
        workerThread = null
        SoundEventStore.setMonitoring(false, "감지가 중지되었습니다.")
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            val monChannel = NotificationChannel(
                CHANNEL_MONITOR,
                getString(R.string.notif_channel_monitor),
                NotificationManager.IMPORTANCE_LOW
            )
            val alertChannel = NotificationChannel(
                CHANNEL_ALERT,
                getString(R.string.notif_channel_alert),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
            }
            nm.createNotificationChannel(monChannel)
            nm.createNotificationChannel(alertChannel)
        }
    }

    private fun buildMonitorNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, SoundMonitorService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("Shadow Sound")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "중지", stopIntent)
            .build()
    }

    private fun showAlertNotification(event: SoundEvent) {
        val openIntent = PendingIntent.getActivity(
            this,
            2,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_ALERT)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("${event.sound.severityKo}: ${event.sound.labelKo} 감지됨!")
            .setContentText("신뢰도 ${event.confidence}% · ${event.db} dB · ${event.sound.patternDescKo}")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIF_ALERT_ID, notif)
    }
}
