package com.example.scrollstop

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

data class BlockGroup(
    val id: String,
    val name: String,
    val domains: List<String>,
    val enabled: Boolean,
    val isCustom: Boolean = false
)

data class DnsLogEntry(
    val domain: String,
    val queryType: String,
    val blocked: Boolean,
    val matchedRule: String?,
    val timestampMs: Long
)

data class ScrollStopUiState(
    val vpnRunning: Boolean = false,
    val vpnStartedAtMs: Long = 0L,
    val mode: String = "normal", // normal, strict, sleep
    val focusLocked: Boolean = false,
    val blockedCount: Int = 0,
    val allowedCount: Int = 0,
    val rules: List<BlockGroup> = emptyList(),
    val logs: List<DnsLogEntry> = emptyList()
)

object BlockRuleStore {
    private const val PREFS = "scrollstop_prefs"
    private const val KEY_RULES = "rules_json"
    private const val KEY_MODE = "mode"
    private const val KEY_BLOCKED_COUNT = "blocked_count"

    val defaultGroups = listOf(
        BlockGroup(
            id = "instagram",
            name = "Instagram",
            domains = listOf("instagram.com", "cdninstagram.com", "ig.me"),
            enabled = true
        ),
        BlockGroup(
            id = "tiktok",
            name = "TikTok",
            domains = listOf("tiktok.com", "tiktokv.com", "tiktokcdn.com", "musical.ly"),
            enabled = true
        ),
        BlockGroup(
            id = "x",
            name = "X (Twitter)",
            domains = listOf("x.com", "twitter.com", "twimg.com", "t.co"),
            enabled = true
        ),
        BlockGroup(
            id = "threads",
            name = "Threads",
            domains = listOf("threads.net"),
            enabled = true
        ),
        BlockGroup(
            id = "facebook",
            name = "Facebook",
            domains = listOf("facebook.com", "fbcdn.net", "fb.com"),
            enabled = true
        ),
        BlockGroup(
            id = "reddit",
            name = "Reddit",
            domains = listOf("reddit.com", "redd.it", "redditmedia.com"),
            enabled = false
        ),
        BlockGroup(
            id = "communities",
            name = "커뮤니티 (디시/에펨)",
            domains = listOf("dcinside.com", "fmkorea.com", "ruliweb.com"),
            enabled = false
        )
    )

    private val _state = MutableStateFlow(ScrollStopUiState(rules = defaultGroups))
    val state: StateFlow<ScrollStopUiState> = _state

    @Volatile private var activeRulesSnapshot: List<BlockGroup> = defaultGroups
    @Volatile private var sleepModeAllSocial: Boolean = false

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val mode = prefs.getString(KEY_MODE, "normal") ?: "normal"
        val blockedCount = prefs.getInt(KEY_BLOCKED_COUNT, 0)
        val raw = prefs.getString(KEY_RULES, null)

        val rules = if (raw.isNullOrBlank()) {
            defaultGroups
        } else {
            try {
                val arr = JSONArray(raw)
                val parsed = mutableListOf<BlockGroup>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val dArr = o.getJSONArray("domains")
                    val domains = mutableListOf<String>()
                    for (j in 0 until dArr.length()) domains.add(dArr.getString(j))
                    parsed.add(
                        BlockGroup(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            domains = domains,
                            enabled = o.getBoolean("enabled"),
                            isCustom = o.optBoolean("custom", false)
                        )
                    )
                }
                if (parsed.isEmpty()) defaultGroups else parsed
            } catch (_: Exception) {
                defaultGroups
            }
        }
        activeRulesSnapshot = rules
        sleepModeAllSocial = (mode == "sleep")
        _state.value = _state.value.copy(
            mode = mode,
            blockedCount = blockedCount,
            rules = rules
        )
    }

    fun matchBlockedRule(domain: String, rules: List<BlockGroup> = activeRulesSnapshot, blockAllSocial: Boolean = sleepModeAllSocial): BlockGroup? {
        val normalized = domain.trim('.').lowercase()
        for (rule in rules) {
            if (!rule.enabled && !blockAllSocial) continue
            for (d in rule.domains) {
                val target = d.trim('.').lowercase()
                if (normalized == target || normalized.endsWith(".$target")) {
                    return rule
                }
            }
        }
        return null
    }

    fun setVpnRunning(running: Boolean) {
        _state.value = _state.value.copy(
            vpnRunning = running,
            vpnStartedAtMs = if (running) System.currentTimeMillis() else 0L
        )
    }

    fun setMode(context: Context, mode: String) {
        sleepModeAllSocial = (mode == "sleep")
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_MODE, mode).apply()
        _state.value = _state.value.copy(mode = mode)
    }

    fun setFocusLocked(locked: Boolean) {
        _state.value = _state.value.copy(focusLocked = locked)
    }

    fun toggleRule(context: Context, ruleId: String): Boolean {
        val current = _state.value
        val target = current.rules.firstOrNull { it.id == ruleId } ?: return false
        if (target.enabled && current.vpnRunning && (current.mode == "strict" || current.focusLocked)) {
            return false
        }
        val updated = current.rules.map {
            if (it.id == ruleId) it.copy(enabled = !it.enabled) else it
        }
        saveRules(context, updated)
        return true
    }

    fun addCustomRule(context: Context, name: String, domainRaw: String): Boolean {
        val domain = domainRaw.trim()
            .lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .removePrefix("www.")
        if (domain.isBlank() || !domain.contains(".")) return false
        val newGroup = BlockGroup(
            id = "custom_${System.currentTimeMillis()}",
            name = name.ifBlank { domain },
            domains = listOf(domain),
            enabled = true,
            isCustom = true
        )
        saveRules(context, listOf(newGroup) + _state.value.rules)
        return true
    }

    fun removeCustomRule(context: Context, ruleId: String) {
        val updated = _state.value.rules.filterNot { it.id == ruleId && it.isCustom }
        saveRules(context, updated)
    }

    fun recordDnsEvent(context: Context, entry: DnsLogEntry) {
        val cur = _state.value
        val newBlocked = if (entry.blocked) cur.blockedCount + 1 else cur.blockedCount
        val newAllowed = if (!entry.blocked) cur.allowedCount + 1 else cur.allowedCount
        val newLogs = (listOf(entry) + cur.logs).take(80)
        _state.value = cur.copy(
            blockedCount = newBlocked,
            allowedCount = newAllowed,
            logs = newLogs
        )
        if (entry.blocked) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(KEY_BLOCKED_COUNT, newBlocked).apply()
        }
    }

    fun clearLogs() {
        _state.value = _state.value.copy(logs = emptyList())
    }

    private fun saveRules(context: Context, rules: List<BlockGroup>) {
        activeRulesSnapshot = rules
        _state.value = _state.value.copy(rules = rules)
        val arr = JSONArray()
        for (r in rules) {
            val dArr = JSONArray()
            r.domains.forEach { dArr.put(it) }
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("name", r.name)
                    put("domains", dArr)
                    put("enabled", r.enabled)
                    put("custom", r.isCustom)
                }
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_RULES, arr.toString()).apply()
    }
}
