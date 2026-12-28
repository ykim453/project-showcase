package com.example.shadowsound

import android.graphics.Color

enum class DangerSound(
    val id: String,
    val labelKo: String,
    val severityKo: String,
    val isCritical: Boolean,
    val colorHex: Int,
    val descriptionKo: String,
    val patternDescKo: String,
    val vibrationTimings: LongArray,
    val vibrationAmps: IntArray,
    val yamnetLabels: Set<String>
) {
    SIREN(
        id = "siren",
        labelKo = "사이렌",
        severityKo = "긴급",
        isCritical = true,
        colorHex = Color.parseColor("#EF4444"),
        descriptionKo = "긴급 차량 사이렌이 감지되었습니다. 주변과 도로 상황을 즉시 확인하세요.",
        patternDescKo = "길게-짧게 반복 진동",
        vibrationTimings = longArrayOf(0, 500, 120, 220, 120, 500, 120, 220),
        vibrationAmps = intArrayOf(0, 255, 0, 180, 0, 255, 0, 180),
        yamnetLabels = setOf(
            "Siren",
            "Civil defense siren",
            "Police car (siren)",
            "Ambulance (siren)",
            "Fire engine, fire truck (siren)"
        )
    ),
    ALARM(
        id = "alarm",
        labelKo = "화재 경보기",
        severityKo = "긴급",
        isCritical = true,
        colorHex = Color.parseColor("#EF4444"),
        descriptionKo = "화재 비상벨 또는 경보기가 감지되었습니다. 출구를 확인하고 안전하게 대피하세요.",
        patternDescKo = "빠른 3연타 경보 진동",
        vibrationTimings = longArrayOf(0, 180, 90, 180, 90, 180, 260, 180, 90, 180, 90, 180),
        vibrationAmps = intArrayOf(0, 255, 0, 255, 0, 255, 0, 255, 0, 255, 0, 255),
        yamnetLabels = setOf(
            "Smoke detector, smoke alarm",
            "Fire alarm",
            "Alarm",
            "Car alarm",
            "Buzzer",
            "Alarm clock"
        )
    ),
    GLASS(
        id = "glass",
        labelKo = "유리 파손",
        severityKo = "긴급",
        isCritical = true,
        colorHex = Color.parseColor("#EF4444"),
        descriptionKo = "유리 깨지는 충격음이 감지되었습니다. 파편 및 주변 위험에 주의하세요.",
        patternDescKo = "강한 단일-이중 충격",
        vibrationTimings = longArrayOf(0, 650, 110, 320),
        vibrationAmps = intArrayOf(0, 255, 0, 220),
        yamnetLabels = setOf(
            "Glass",
            "Shatter"
        )
    ),
    SHOUT(
        id = "shout",
        labelKo = "고함 · 비명",
        severityKo = "주의",
        isCritical = false,
        colorHex = Color.parseColor("#F59E0B"),
        descriptionKo = "주변에서 큰 고함이나 비명이 감지되었습니다. 시야를 확보하세요.",
        patternDescKo = "짧게-길게 2연속 주의",
        vibrationTimings = longArrayOf(0, 260, 120, 420),
        vibrationAmps = intArrayOf(0, 190, 0, 255),
        yamnetLabels = setOf(
            "Screaming",
            "Shout",
            "Yell",
            "Children shouting"
        )
    ),
    DOORBELL(
        id = "doorbell",
        labelKo = "초인종 · 노크",
        severityKo = "일상",
        isCritical = false,
        colorHex = Color.parseColor("#4F8CFF"),
        descriptionKo = "현관문에서 초인종 또는 노크 소리가 감지되었습니다.",
        patternDescKo = "부드러운 2회 안내",
        vibrationTimings = longArrayOf(0, 160, 140, 160),
        vibrationAmps = intArrayOf(0, 150, 0, 150),
        yamnetLabels = setOf(
            "Doorbell",
            "Knock"
        )
    );

    companion object {
        fun fromId(id: String): DangerSound = entries.firstOrNull { it.id == id } ?: SIREN
    }
}
