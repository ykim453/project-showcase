package com.example.scrollstop

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.scrollstop.databinding.ActivityMainBinding
import com.google.android.material.materialswitch.MaterialSwitch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.KOREA)
    private var focusTimer: CountDownTimer? = null
    private var focusRunning = false
    private var focusRemainingMs = 25 * 60 * 1000L

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { startVpnWithPermission() }

    private val vpnPermLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            launchVpnService()
        } else {
            Toast.makeText(this, "VPN 권한이 허용되지 않았습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BlockRuleStore.load(this)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupControls()
        observeState()
    }

    override fun onDestroy() {
        focusTimer?.cancel()
        super.onDestroy()
    }

    private fun setupControls() {
        binding.btnToggleVpn.setOnClickListener {
            val cur = BlockRuleStore.state.value
            if (cur.vpnRunning) {
                if (cur.focusLocked) {
                    Toast.makeText(this, "집중 세션 진행 중에는 보호를 끌 수 없습니다.", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                startService(Intent(this, ScrollStopVpnService::class.java).apply {
                    action = ScrollStopVpnService.ACTION_STOP
                })
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    startVpnWithPermission()
                }
            }
        }

        binding.btnModeNormal.setOnClickListener { BlockRuleStore.setMode(this, "normal") }
        binding.btnModeStrict.setOnClickListener { BlockRuleStore.setMode(this, "strict") }
        binding.btnModeSleep.setOnClickListener { BlockRuleStore.setMode(this, "sleep") }

        binding.btnToggleFocus.setOnClickListener {
            if (focusRunning) stopFocusSession() else startFocusSession()
        }

        binding.btnAddDomain.setOnClickListener {
            val raw = binding.etCustomDomain.text.toString()
            if (BlockRuleStore.addCustomRule(this, raw, raw)) {
                binding.etCustomDomain.setText("")
                Toast.makeText(this, "차단 도메인이 추가되었습니다.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "유효한 도메인 형식을 입력하세요. (예: twitch.tv)", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnClearLogs.setOnClickListener {
            BlockRuleStore.clearLogs()
        }
    }

    private fun startVpnWithPermission() {
        val prepareIntent = VpnService.prepare(this)
        if (prepareIntent != null) {
            vpnPermLauncher.launch(prepareIntent)
        } else {
            launchVpnService()
        }
    }

    private fun launchVpnService() {
        val intent = Intent(this, ScrollStopVpnService::class.java).apply {
            action = ScrollStopVpnService.ACTION_START
        }
        ContextCompat.startForegroundService(this, intent)
    }

    private fun startFocusSession() {
        if (!BlockRuleStore.state.value.vpnRunning) {
            startVpnWithPermission()
        }
        focusRunning = true
        BlockRuleStore.setFocusLocked(true)
        binding.btnToggleFocus.text = "세션 중단"
        focusTimer?.cancel()
        focusTimer = object : CountDownTimer(focusRemainingMs, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                focusRemainingMs = millisUntilFinished
                val totalSec = millisUntilFinished / 1000
                binding.tvFocusTimer.text = String.format(Locale.KOREA, "%02d:%02d", totalSec / 60, totalSec % 60)
            }
            override fun onFinish() {
                Toast.makeText(this@MainActivity, "25분 집중 세션 완료!", Toast.LENGTH_LONG).show()
                stopFocusSession()
            }
        }.start()
    }

    private fun stopFocusSession() {
        focusTimer?.cancel()
        focusRunning = false
        focusRemainingMs = 25 * 60 * 1000L
        BlockRuleStore.setFocusLocked(false)
        binding.tvFocusTimer.text = "25:00"
        binding.btnToggleFocus.text = "집중 시작"
    }

    private fun observeState() {
        lifecycleScope.launch {
            BlockRuleStore.state.collectLatest { st ->
                binding.tvBlockedCount.text = st.blockedCount.toString()
                binding.tvAllowedCount.text = st.allowedCount.toString()

                val modeKo = when (st.mode) {
                    "strict" -> "엄격 디톡스"
                    "sleep" -> "수면 보호"
                    else -> "일반 집중"
                }

                if (st.vpnRunning) {
                    binding.tvVpnBadge.text = "보호 ON"
                    binding.tvVpnBadge.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.status_safe))
                    binding.tvVpnHeadline.text = "DNS/VPN 보호 중 ($modeKo)"
                    binding.btnToggleVpn.text = "보호 중지"
                } else {
                    binding.tvVpnBadge.text = "보호 OFF"
                    binding.tvVpnBadge.setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_muted))
                    binding.tvVpnHeadline.text = "DNS/VPN 보호 꺼짐 ($modeKo)"
                    binding.btnToggleVpn.text = "보호 시작"
                }

                highlightModeButton(st.mode)
                renderRules(st.rules)
                renderLogs(st.logs)
            }
        }
    }

    private fun highlightModeButton(mode: String) {
        val activeColor = ContextCompat.getColor(this, R.color.accent_blue)
        val mutedColor = ContextCompat.getColor(this, R.color.text_muted)
        binding.btnModeNormal.setTextColor(if (mode == "normal") activeColor else mutedColor)
        binding.btnModeStrict.setTextColor(if (mode == "strict") activeColor else mutedColor)
        binding.btnModeSleep.setTextColor(if (mode == "sleep") activeColor else mutedColor)
    }

    private fun renderRules(rules: List<BlockGroup>) {
        binding.containerRules.removeAllViews()
        for (rule in rules) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 8, 0, 8)
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            left.addView(TextView(this).apply {
                text = rule.name + if (rule.isCustom) " (사용자)" else ""
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
                textSize = 14f
                setTypeface(null, android.graphics.Typeface.BOLD)
            })
            left.addView(TextView(this).apply {
                text = rule.domains.joinToString(", ")
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_muted))
                textSize = 12f
            })

            val sw = MaterialSwitch(this).apply {
                isChecked = rule.enabled
                setOnClickListener {
                    val ok = BlockRuleStore.toggleRule(this@MainActivity, rule.id)
                    if (!ok) {
                        isChecked = true
                        Toast.makeText(
                            this@MainActivity,
                            "엄격/집중 모드에서는 차단을 해제할 수 없습니다.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            row.addView(left)
            if (rule.isCustom) {
                val del = TextView(this).apply {
                    text = "삭제"
                    setTextColor(ContextCompat.getColor(this@MainActivity, R.color.status_danger))
                    textSize = 12f
                    setPadding(16, 8, 16, 8)
                    setOnClickListener { BlockRuleStore.removeCustomRule(this@MainActivity, rule.id) }
                }
                row.addView(del)
            }
            row.addView(sw)
            binding.containerRules.addView(row)
        }
    }

    private fun renderLogs(logs: List<DnsLogEntry>) {
        binding.containerLogs.removeAllViews()
        if (logs.isEmpty()) {
            binding.containerLogs.addView(TextView(this).apply {
                text = "VPN 보호를 켜면 실시간 DNS 질의가 여기에 표시됩니다."
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_muted))
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(0, 18, 0, 18)
            })
            return
        }
        for (entry in logs.take(25)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, 6, 0, 6)
            }
            val left = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            left.addView(TextView(this).apply {
                text = entry.domain
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_primary))
                textSize = 13f
            })
            left.addView(TextView(this).apply {
                text = "${timeFormat.format(Date(entry.timestampMs))} · ${entry.queryType}" +
                    if (entry.matchedRule != null) " · ${entry.matchedRule}" else ""
                setTextColor(ContextCompat.getColor(this@MainActivity, R.color.text_muted))
                textSize = 12f
            })
            val badge = TextView(this).apply {
                text = if (entry.blocked) "BLOCKED" else "ALLOWED"
                setTextColor(
                    ContextCompat.getColor(
                        this@MainActivity,
                        if (entry.blocked) R.color.status_danger else R.color.status_safe
                    )
                )
                textSize = 12f
                setTypeface(null, android.graphics.Typeface.BOLD)
            }
            row.addView(left)
            row.addView(badge)
            binding.containerLogs.addView(row)
        }
    }
}
