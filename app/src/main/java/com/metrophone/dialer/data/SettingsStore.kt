package com.metrophone.dialer.data

import android.content.Context
import com.metrophone.dialer.model.AppLanguage
import com.metrophone.dialer.model.MetroAccent
import com.metrophone.dialer.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("metro_phone_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<UserSettings> = _settings.asStateFlow()

    private val _speedDialNumbers = MutableStateFlow(loadSpeedDialNumbers())
    val speedDialNumbers: StateFlow<List<String>> = _speedDialNumbers.asStateFlow()

    private fun loadSettings(): UserSettings {
        val accentId = prefs.getString(KEY_ACCENT, MetroAccent.CYAN.id)
        val darkTheme = prefs.getBoolean(KEY_DARK_THEME, true)
        val langCode = prefs.getString(KEY_LANGUAGE, AppLanguage.ARABIC.code)
        val dtmf = prefs.getBoolean(KEY_DTMF, true)
        val haptic = prefs.getBoolean(KEY_HAPTIC, true)
        val arabicLetters = prefs.getBoolean(KEY_ARABIC_LETTERS, true)

        return UserSettings(
            accent = MetroAccent.fromId(accentId),
            darkTheme = darkTheme,
            language = if (langCode == AppLanguage.ENGLISH.code) AppLanguage.ENGLISH else AppLanguage.ARABIC,
            dtmfTones = dtmf,
            hapticFeedback = haptic,
            showArabicKeypadLetters = arabicLetters
        )
    }

    private fun loadSpeedDialNumbers(): List<String> {
        val raw = prefs.getString(KEY_SPEED_DIAL, "") ?: ""
        return raw.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    }

    fun setAccent(accent: MetroAccent) {
        prefs.edit().putString(KEY_ACCENT, accent.id).apply()
        _settings.value = _settings.value.copy(accent = accent)
    }

    fun setDarkTheme(dark: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_THEME, dark).apply()
        _settings.value = _settings.value.copy(darkTheme = dark)
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _settings.value = _settings.value.copy(language = language)
    }

    fun setDtmfTones(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DTMF, enabled).apply()
        _settings.value = _settings.value.copy(dtmfTones = enabled)
    }

    fun setHapticFeedback(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HAPTIC, enabled).apply()
        _settings.value = _settings.value.copy(hapticFeedback = enabled)
    }

    fun setShowArabicKeypadLetters(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ARABIC_LETTERS, enabled).apply()
        _settings.value = _settings.value.copy(showArabicKeypadLetters = enabled)
    }

    fun addSpeedDial(number: String) {
        val normalized = normalizePhoneKey(number)
        val current = _speedDialNumbers.value.toMutableList()
        if (current.none { normalizePhoneKey(it) == normalized }) {
            current.add(number.trim())
            saveSpeedDial(current)
        }
    }

    fun removeSpeedDial(number: String) {
        val normalized = normalizePhoneKey(number)
        val updated = _speedDialNumbers.value.filterNot { normalizePhoneKey(it) == normalized }
        saveSpeedDial(updated)
    }

    private fun saveSpeedDial(list: List<String>) {
        prefs.edit().putString(KEY_SPEED_DIAL, list.joinToString("|")).apply()
        _speedDialNumbers.value = list
    }

    companion object {
        private const val KEY_ACCENT = "accent_id"
        private const val KEY_DARK_THEME = "dark_theme"
        private const val KEY_LANGUAGE = "language_code"
        private const val KEY_DTMF = "dtmf_tones"
        private const val KEY_HAPTIC = "haptic_feedback"
        private const val KEY_ARABIC_LETTERS = "arabic_keypad_letters"
        private const val KEY_SPEED_DIAL = "speed_dial_numbers"

        fun normalizePhoneKey(raw: String): String =
            raw.filter { it.isDigit() || it == '+' }
    }
}
