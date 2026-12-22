package com.metrophone.dialer.model

import androidx.compose.ui.graphics.Color

enum class AppLanguage(val code: String, val isRtl: Boolean) {
    ARABIC("ar", true),
    ENGLISH("en", false)
}

enum class MetroAccent(
    val id: String,
    val color: Color,
    val nameAr: String,
    val nameEn: String
) {
    CYAN("cyan", Color(0xFF1BA1E2), "سماوي", "cyan"),
    COBALT("cobalt", Color(0xFF0050EF), "كوبالت", "cobalt"),
    LIME("lime", Color(0xFFA4C400), "ليموني", "lime"),
    GREEN("green", Color(0xFF60A917), "أخضر", "green"),
    EMERALD("emerald", Color(0xFF008A00), "زمردي", "emerald"),
    TEAL("teal", Color(0xFF00ABA9), "تركواز", "teal"),
    INDIGO("indigo", Color(0xFF6A00FF), "نيلي", "indigo"),
    VIOLET("violet", Color(0xFFAA00FF), "بنفسجي", "violet"),
    PINK("pink", Color(0xFFF472D0), "وردي", "pink"),
    MAGENTA("magenta", Color(0xFFD80073), "أرجواني", "magenta"),
    CRIMSON("crimson", Color(0xFFA20025), "قرمزي", "crimson"),
    RED("red", Color(0xFFE51400), "أحمر", "red"),
    ORANGE("orange", Color(0xFFFA6800), "برتقالي", "orange"),
    AMBER("amber", Color(0xFFF0A30A), "كهرماني", "amber"),
    YELLOW("yellow", Color(0xFFE3C800), "أصفر", "yellow"),
    BROWN("brown", Color(0xFF825A2C), "بني", "brown"),
    OLIVE("olive", Color(0xFF6D8764), "زيتوني", "olive"),
    STEEL("steel", Color(0xFF647687), "فولاذي", "steel"),
    MAUVE("mauve", Color(0xFF76608A), "موف", "mauve"),
    SIENNA("sienna", Color(0xFFA0522D), "قرفي", "sienna");

    companion object {
        fun fromId(id: String?): MetroAccent =
            entries.firstOrNull { it.id == id } ?: CYAN
    }
}

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED,
    REJECTED
}

data class CallLogEntry(
    val id: Long,
    val name: String?,
    val number: String,
    val photoUri: String?,
    val timestampMillis: Long,
    val durationSeconds: Long,
    val direction: CallDirection,
    val count: Int = 1
) {
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: number
    val hasContactName: Boolean get() = !name.isNullOrBlank()
}

data class ContactItem(
    val id: Long,
    val name: String,
    val number: String,
    val photoUri: String?,
    val label: String? = null,
    val isFavorite: Boolean = false
)

enum class CallPhase {
    IDLE,
    RINGING,
    DIALING,
    ACTIVE,
    HOLDING,
    DISCONNECTED
}

enum class AudioRoute {
    EARPIECE,
    SPEAKER,
    BLUETOOTH,
    WIRED_HEADSET
}

data class CallSession(
    val id: String,
    val number: String,
    val name: String?,
    val photoUri: String?,
    val phase: CallPhase,
    val connectedAtMillis: Long? = null,
    val isMuted: Boolean = false,
    val isOnHold: Boolean = false,
    val audioRoute: AudioRoute = AudioRoute.EARPIECE,
    val availableRoutes: Set<AudioRoute> = setOf(AudioRoute.EARPIECE, AudioRoute.SPEAKER),
    val isSimulated: Boolean = false,
    val disconnectCauseLabel: String? = null
) {
    val displayName: String get() = name?.takeIf { it.isNotBlank() } ?: number
}

data class UserSettings(
    val accent: MetroAccent = MetroAccent.CYAN,
    val darkTheme: Boolean = true,
    val language: AppLanguage = AppLanguage.ARABIC,
    val dtmfTones: Boolean = true,
    val hapticFeedback: Boolean = true,
    val showArabicKeypadLetters: Boolean = true
)
