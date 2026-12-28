package com.example.shadowsound

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.Dialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.shadowsound.databinding.ActivityMainBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val probBars = mutableMapOf<DangerSound, Pair<TextView, ProgressBar>>()
    private var flashAnimator: ObjectAnimator? = null
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.KOREA)

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micOk = results[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (micOk) {
            startMonitorService()
        } else {
            Toast.makeText(this, "마이크 권한이 필요합니다.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SoundEventStore.loadPrefs(this)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupProbabilityRows()
        setupControls()
        observeState()
    }

    override fun onDestroy() {
        stopFlash()
        super.onDestroy()
    }

    private fun setupProbabilityRows() {
        binding.containerProbabilities.removeAllViews()
        for (sound in DangerSound.entries) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 6, 0, 10)
            }
            val labelRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            val nameTv = TextView(this).apply {
                text = "${sound.labelKo} (${sound.severityKo})"
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
                textSize = 13f
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val pctTv = TextView(this).apply {
                text = "0%"
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_muted))
                textSize = 13f
            }
            val bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                progress = 0
                progressTintList = android.content.res.ColorStateList.valueOf(sound.colorHex)
                progressBackgroundTintList = android.content.res.ColorStateList.valueOf(
                    ContextCompat.getColor(this@MainActivity, R.color.bg_elevated)
                )
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    (8 * resources.displayMetrics.density).toInt()
                ).apply { topMargin = 6 }
            }
            labelRow.addView(nameTv)
            labelRow.addView(pctTv)
            row.addView(labelRow)
            row.addView(bar)
            binding.containerProbabilities.addView(row)
            probBars[sound] = pctTv to bar
        }
    }

    private fun setupControls() {
        val currentPct = (SoundEventStore.confidenceThreshold * 100).toInt().coerceIn(10, 80)
        binding.seekThreshold.progress = currentPct - 10
        binding.tvThresholdLabel.text = "감지 임계값: ${currentPct}% (낮을수록 민감)"
        binding.switchFlash.isChecked = SoundEventStore.flashEnabled
        binding.switchVibrate.isChecked = SoundEventStore.vibrateEnabled

        binding.btnToggleMonitor.setOnClickListener {
            if (SoundEventStore.state.value.isMonitoring) {
                stopMonitorService()
            } else {
                requestPermissionsAndStart()
            }
        }

        binding.btnDismissAlert.setOnClickListener {
            SoundEventStore.dismissAlert()
        }

        binding.btnShowHelpCard.setOnClickListener {
            val active = SoundEventStore.state.value.activeAlert?.sound ?: DangerSound.SIREN
            showHelpDialog(active)
        }

        binding.seekThreshold.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                val pct = progress + 10
                binding.tvThresholdLabel.text = "감지 임계값: ${pct}% (낮을수록 민감)"
                SoundEventStore.saveSettings(
                    this@MainActivity,
                    pct,
                    binding.switchFlash.isChecked,
                    binding.switchVibrate.isChecked
                )
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        binding.switchFlash.setOnCheckedChangeListener { _, isChecked ->
            SoundEventStore.saveSettings(
                this,
                binding.seekThreshold.progress + 10,
                isChecked,
                binding.switchVibrate.isChecked
            )
            if (!isChecked) stopFlash()
        }

        binding.switchVibrate.setOnCheckedChangeListener { _, isChecked ->
            SoundEventStore.saveSettings(
                this,
                binding.seekThreshold.progress + 10,
                binding.switchFlash.isChecked,
                isChecked
            )
        }

        binding.btnTestSiren.setOnClickListener { simulateAlert(DangerSound.SIREN) }
        binding.btnTestAlarm.setOnClickListener { simulateAlert(DangerSound.ALARM) }
        binding.btnTestGlass.setOnClickListener { simulateAlert(DangerSound.GLASS) }
        binding.btnTestShout.setOnClickListener { simulateAlert(DangerSound.SHOUT) }
        binding.btnTestDoor.setOnClickListener { simulateAlert(DangerSound.DOORBELL) }

        binding.btnClearHistory.setOnClickListener {
            SoundEventStore.clearHistory(this)
        }
    }

    private fun simulateAlert(sound: DangerSound) {
        val event = SoundEvent(
            sound = sound,
            confidence = 94,
            db = when (sound) {
                DangerSound.ALARM -> 96
                DangerSound.SIREN -> 91
                DangerSound.GLASS -> 88
                DangerSound.SHOUT -> 82
                DangerSound.DOORBELL -> 69
            },
            timestampMs = System.currentTimeMillis(),
            isSimulated = true
        )
        SoundEventStore.emitAlert(this, event)
        SoundMonitorService.triggerVibration(this, sound)
    }

    private fun requestPermissionsAndStart() {
        val perms = mutableListOf(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        val missing = perms.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            startMonitorService()
        } else {
            permLauncher.launch(missing.toTypedArray())
        }
    }

    private fun startMonitorService() {
        val intent = Intent(this, SoundMonitorService::class.java).apply {
            action = SoundMonitorService.ACTION_START
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun stopMonitorService() {
        val intent = Intent(this, SoundMonitorService::class.java).apply {
            action = SoundMonitorService.ACTION_STOP
        }
        startService(intent)
    }

    private fun observeState() {
        lifecycleScope.launch {
            SoundEventStore.state.collectLatest { st ->
                binding.tvStatusSub.text = st.statusMessage
                binding.tvBadgeState.text = if (st.isMonitoring) "AI 감지 중" else "대기 중"
                binding.tvBadgeState.setTextColor(
                    ContextCompat.getColor(
                        this@MainActivity,
                        if (st.isMonitoring) R.color.status_safe else R.color.text_muted
                    )
                )
                binding.btnToggleMonitor.text = if (st.isMonitoring) "감지 중지" else "감지 시작"
                binding.tvLiveDb.text = st.currentDb.toString()
                binding.tvRawLabel.text = "AI 원시 분류: ${st.topRawLabel}"

                val waveColor = st.activeAlert?.sound?.colorHex
                    ?: ContextCompat.getColor(
                        this@MainActivity,
                        if (st.isMonitoring) R.color.status_safe else R.color.accent_blue
                    )
                binding.waveformView.updateWaveform(st.waveform, waveColor)

                for ((sound, pair) in probBars) {
                    val p = st.probabilities[sound] ?: 0
                    pair.first.text = "${p}%"
                    pair.second.progress = p
                }

                val alert = st.activeAlert
                if (alert != null) {
                    binding.cardActiveAlert.visibility = View.VISIBLE
                    binding.tvAlertSeverity.text = "${alert.sound.severityKo} 알림" + if (alert.isSimulated) " (테스트)" else " (실제 감지)"
                    binding.tvAlertSeverity.setTextColor(alert.sound.colorHex)
                    binding.tvAlertTitle.text = "${alert.sound.labelKo} 감지됨!"
                    binding.tvAlertMeta.text = "신뢰도 ${alert.confidence}% · ${alert.db} dB · ${alert.sound.patternDescKo}"
                    binding.tvAlertDesc.text = alert.sound.descriptionKo
                    if (SoundEventStore.flashEnabled && (alert.sound.isCritical || alert.sound == DangerSound.SHOUT)) {
                        startFlash(alert.sound.colorHex)
                    } else {
                        stopFlash()
                    }
                } else {
                    binding.cardActiveAlert.visibility = View.GONE
                    stopFlash()
                }

                renderHistory(st.history)
            }
        }
    }

    private fun startFlash(color: Int) {
        if (flashAnimator?.isRunning == true) return
        binding.viewFlashOverlay.setBackgroundColor(color)
        flashAnimator = ObjectAnimator.ofFloat(binding.viewFlashOverlay, View.ALPHA, 0f, 0.34f, 0f).apply {
            duration = 650
            repeatCount = ValueAnimator.INFINITE
            start()
        }
    }

    private fun stopFlash() {
        flashAnimator?.cancel()
        flashAnimator = null
        binding.viewFlashOverlay.alpha = 0f
    }

    private fun renderHistory(history: List<SoundEvent>) {
        binding.containerHistory.removeAllViews()
        if (history.isEmpty()) {
            binding.containerHistory.addView(TextView(this).apply {
                text = "아직 감지된 위험 소리가 없습니다."
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_muted))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(0, 20, 0, 20)
            })
            return
        }
        for (item in history.take(15)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 10, 0, 10)
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            left.addView(TextView(this).apply {
                text = "${item.sound.labelKo} (${item.sound.severityKo})" + if (item.isSimulated) " · 테스트" else ""
                setTextColor(item.sound.colorHex)
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            left.addView(TextView(this).apply {
                text = "${timeFormat.format(Date(item.timestampMs))} · 신뢰도 ${item.confidence}%"
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_muted))
                textSize = 12f
            })
            val right = TextView(this).apply {
                text = "${item.db} dB"
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            row.addView(left)
            row.addView(right)
            binding.containerHistory.addView(row)
        }
    }

    private fun showHelpDialog(sound: DangerSound) {
        val dialog = Dialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_help_card, null)
        dialog.setContentView(view)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.92).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

        view.findViewById<TextView>(R.id.tvHelpSound).text = "감지된 소리: ${sound.labelKo} (${sound.severityKo})"
        view.findViewById<View>(R.id.btnSend119Sms).setOnClickListener {
            val smsBody = "[119 문자신고] 청각장애가 있습니다. 주변에서 '${sound.labelKo}' 소리가 감지되었습니다. 전화 대신 문자로 연락해 주세요."
            val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:119")).apply {
                putExtra("sms_body", smsBody)
            }
            try {
                startActivity(smsIntent)
            } catch (_: Exception) {
                Toast.makeText(this, "문자 앱을 열 수 없습니다.", Toast.LENGTH_SHORT).show()
            }
        }
        view.findViewById<View>(R.id.btnCloseHelp).setOnClickListener {
            dialog.dismiss()
        }
        dialog.show()
    }
}
