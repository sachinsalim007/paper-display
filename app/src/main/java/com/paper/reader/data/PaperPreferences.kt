package com.paper.reader.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PaperPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<PaperSettings> = _settings.asStateFlow()

    private fun loadFromPrefs(): PaperSettings {
        val rawTypeface = prefs.getString(KEY_TYPEFACE, null)
        val typeface = when (rawTypeface) {
            "PT_SANS", "SANS" -> ReaderTypeface.SANS
            "MONO" -> ReaderTypeface.MONO
            else -> ReaderTypeface.SERIF
        }

        val rawPrevTone = prefs.getString(KEY_POWER_SAVER_PREV_TONE, null)
        val prevTone = rawPrevTone?.let { enumByName(it, PaperTone.CREAM) }
        val savedAllowed = (prefs.getString(KEY_POWER_SAVER_APPS, null) ?: "")
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS)

        return PaperSettings(
            paperModeEnabled = prefs.getBoolean(KEY_PAPER_MODE, false),
            systemOverlayEnabled = prefs.getBoolean(KEY_SYSTEM_OVERLAY, true),
            paperTone = enumByName(prefs.getString(KEY_TONE, null), PaperTone.CREAM),
            ditheringStrength = enumByName(prefs.getString(KEY_DITHER, null), DitheringStrength.MEDIUM),
            refreshStyle = enumByName(prefs.getString(KEY_REFRESH, null), RefreshStyle.PAGE_TURN_ONLY),
            fontSizePt = prefs.getInt(KEY_FONT_SIZE, 18).coerceIn(14, 28),
            typeface = typeface,
            margins = enumByName(prefs.getString(KEY_MARGINS, null), ReaderMargins.BALANCED),
            brightnessPercent = prefs.getInt(KEY_BRIGHTNESS, 65).coerceIn(15, 100),
            warmthPercent = prefs.getInt(KEY_WARMTH, 80).coerceIn(0, 100),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDED, false),
            readerTipDismissed = prefs.getBoolean(KEY_READER_TIP_DISMISSED, false),
            useSystemGrayscaleIfGranted = prefs.getBoolean(KEY_SYS_GRAYSCALE, true),
            pausedPackages = prefs.getStringSet(KEY_PAUSED_APPS, emptySet())?.toSet() ?: emptySet(),
            powerSaverEnabled = prefs.getBoolean(KEY_POWER_SAVER_ENABLED, false),
            powerSaverAllowedPackages = savedAllowed,
            powerSaverPreviousTone = prevTone,
            totalPaperMinutes = prefs.getInt(KEY_MINUTES, 0).coerceAtLeast(0),
            totalMeasuredDropPct = prefs.getFloat(KEY_MEASURED_DROP, 0f).coerceAtLeast(0f),
            baselineDrainPctPerHourNormal = prefs.getFloat(KEY_DRAIN_NORMAL, 8.4f)
        )
    }

    fun update(transform: (PaperSettings) -> PaperSettings) {
        _settings.update { current ->
            val next = transform(current)
            saveToPrefs(next)
            next
        }
    }

    private fun saveToPrefs(s: PaperSettings) {
        prefs.edit()
            .putBoolean(KEY_PAPER_MODE, s.paperModeEnabled)
            .putBoolean(KEY_SYSTEM_OVERLAY, s.systemOverlayEnabled)
            .putString(KEY_TONE, s.paperTone.name)
            .putString(KEY_DITHER, s.ditheringStrength.name)
            .putString(KEY_REFRESH, s.refreshStyle.name)
            .putInt(KEY_FONT_SIZE, s.fontSizePt)
            .putString(KEY_TYPEFACE, s.typeface.name)
            .putString(KEY_MARGINS, s.margins.name)
            .putInt(KEY_BRIGHTNESS, s.brightnessPercent)
            .putInt(KEY_WARMTH, s.warmthPercent)
            .putBoolean(KEY_ONBOARDED, s.onboardingCompleted)
            .putBoolean(KEY_READER_TIP_DISMISSED, s.readerTipDismissed)
            .putBoolean(KEY_SYS_GRAYSCALE, s.useSystemGrayscaleIfGranted)
            .putStringSet(KEY_PAUSED_APPS, s.pausedPackages)
            .putBoolean(KEY_POWER_SAVER_ENABLED, s.powerSaverEnabled)
            .putString(KEY_POWER_SAVER_APPS, s.powerSaverAllowedPackages.joinToString(","))
            .putString(KEY_POWER_SAVER_PREV_TONE, s.powerSaverPreviousTone?.name)
            .putInt(KEY_MINUTES, s.totalPaperMinutes)
            .putFloat(KEY_MEASURED_DROP, s.totalMeasuredDropPct)
            .putFloat(KEY_DRAIN_NORMAL, s.baselineDrainPctPerHourNormal)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumByName(name: String?, fallback: T): T {
        if (name == null) return fallback
        return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
    }

    companion object {
        private const val PREFS_NAME = "paper_preferences"
        private const val KEY_PAPER_MODE = "paper_mode_enabled"
        private const val KEY_SYSTEM_OVERLAY = "system_overlay_enabled"
        private const val KEY_TONE = "paper_tone"
        private const val KEY_DITHER = "dithering_strength"
        private const val KEY_REFRESH = "refresh_style"
        private const val KEY_FONT_SIZE = "font_size_pt"
        private const val KEY_TYPEFACE = "reader_typeface"
        private const val KEY_MARGINS = "reader_margins"
        private const val KEY_BRIGHTNESS = "brightness_pct"
        private const val KEY_WARMTH = "warmth_pct"
        private const val KEY_ONBOARDED = "onboarding_completed"
        private const val KEY_READER_TIP_DISMISSED = "reader_tip_dismissed"
        private const val KEY_SYS_GRAYSCALE = "use_sys_grayscale"
        private const val KEY_PAUSED_APPS = "paused_packages"
        private const val KEY_POWER_SAVER_ENABLED = "power_saver_enabled"
        private const val KEY_POWER_SAVER_APPS = "power_saver_allowed_apps"
        private const val KEY_POWER_SAVER_PREV_TONE = "power_saver_prev_tone"
        private const val KEY_MINUTES = "total_paper_minutes_v2"
        private const val KEY_MEASURED_DROP = "total_measured_drop_pct"
        private const val KEY_DRAIN_NORMAL = "drain_pct_hr_normal"
    }
}
