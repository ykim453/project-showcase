package com.example.shadowsound

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

data class SoundEvent(
    val sound: DangerSound,
    val confidence: Int,
    val db: Int,
    val timestampMs: Long,
    val isSimulated: Boolean = false
)

data class MonitorUiState(
    val isMonitoring: Boolean = false,
    val statusMessage: String = "감지 대기 중",
    val currentDb: Int = 0,
    val topRawLabel: String = "-",
    val waveform: FloatArray = FloatArray(64),
    val activeAlert: SoundEvent? = null,
    val probabilities: Map<DangerSound, Int> = DangerSound.entries.associateWith { 0 },
    val history: List<SoundEvent> = emptyList()
)

object SoundEventStore {
    private const val PREFS = "shadow_sound_prefs"
    private const val KEY_HISTORY = "history_json"
    private const val KEY_THRESHOLD = "threshold_pct"
    private const val KEY_FLASH = "flash_enabled"
    private const val KEY_VIBRATE = "vibrate_enabled"

    private val _state = MutableStateFlow(MonitorUiState())
    val state: StateFlow<MonitorUiState> = _state

    @Volatile var confidenceThreshold: Float = 0.35f
    @Volatile var flashEnabled: Boolean = true
    @Volatile var vibrateEnabled: Boolean = true

    fun loadPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        confidenceThreshold = prefs.getInt(KEY_THRESHOLD, 35) / 100f
        flashEnabled = prefs.getBoolean(KEY_FLASH, true)
        vibrateEnabled = prefs.getBoolean(KEY_VIBRATE, true)

        val raw = prefs.getString(KEY_HISTORY, "[]") ?: "[]"
        val list = mutableListOf<SoundEvent>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    SoundEvent(
                        sound = DangerSound.fromId(obj.getString("soundId")),
                        confidence = obj.getInt("confidence"),
                        db = obj.getInt("db"),
                        timestampMs = obj.getLong("ts"),
                        isSimulated = obj.optBoolean("sim", false)
                    )
                )
            }
        } catch (_: Exception) { }
        _state.value = _state.value.copy(history = list)
    }

    fun saveSettings(context: Context, thresholdPct: Int, flash: Boolean, vibrate: Boolean) {
        confidenceThreshold = thresholdPct / 100f
        flashEnabled = flash
        vibrateEnabled = vibrate
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt(KEY_THRESHOLD, thresholdPct)
            .putBoolean(KEY_FLASH, flash)
            .putBoolean(KEY_VIBRATE, vibrate)
            .apply()
    }

    fun setMonitoring(running: Boolean, message: String) {
        _state.value = _state.value.copy(
            isMonitoring = running,
            statusMessage = message
        )
    }

    fun updateLiveAudio(
        db: Int,
        waveform: FloatArray,
        topRawLabel: String,
        probs: Map<DangerSound, Int>
    ) {
        _state.value = _state.value.copy(
            currentDb = db,
            waveform = waveform,
            topRawLabel = topRawLabel,
            probabilities = probs
        )
    }

    fun emitAlert(context: Context, event: SoundEvent) {
        val updatedHistory = (listOf(event) + _state.value.history).take(40)
        _state.value = _state.value.copy(
            activeAlert = event,
            history = updatedHistory
        )
        persistHistory(context, updatedHistory)
    }

    fun dismissAlert() {
        _state.value = _state.value.copy(activeAlert = null)
    }

    fun clearHistory(context: Context) {
        _state.value = _state.value.copy(history = emptyList())
        persistHistory(context, emptyList())
    }

    private fun persistHistory(context: Context, list: List<SoundEvent>) {
        val arr = JSONArray()
        for (e in list) {
            arr.put(
                JSONObject().apply {
                    put("soundId", e.sound.id)
                    put("confidence", e.confidence)
                    put("db", e.db)
                    put("ts", e.timestampMs)
                    put("sim", e.isSimulated)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY, arr.toString())
            .apply()
    }
}
