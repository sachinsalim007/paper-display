package com.paper.reader.data

enum class PaperTone(val label: String) {
    CREAM("Cream"),
    GREY("Grey"),
    NIGHT_INK("Night Ink")
}

enum class DitheringStrength(val label: String, val level: Int, val grainAlpha: Float) {
    SUBTLE("Subtle", 1, 0.035f),
    MEDIUM("Medium", 2, 0.065f),
    CRISP("Crisp", 3, 0.105f)
}

enum class RefreshStyle(val label: String, val subtitle: String) {
    PAGE_TURN_ONLY(
        label = "Page turn only",
        subtitle = "Reader pages stay static and request minimal panel refresh."
    ),
    EVERY_10S(
        label = "Standard calm",
        subtitle = "Allows periodic status updates with a 30 Hz refresh cap."
    )
}

enum class ReaderTypeface(val label: String) {
    SERIF("Serif"),
    SANS("Sans"),
    MONO("Mono")
}

enum class ReaderMargins(val label: String, val horizontalDp: Int) {
    NARROW("Narrow", 16),
    BALANCED("Balanced", 24),
    WIDE("Wide", 36)
}

data class PaperSettings(
    val paperModeEnabled: Boolean = false,
    val systemOverlayEnabled: Boolean = true,
    val paperTone: PaperTone = PaperTone.CREAM,
    val ditheringStrength: DitheringStrength = DitheringStrength.MEDIUM,
    val refreshStyle: RefreshStyle = RefreshStyle.PAGE_TURN_ONLY,
    val fontSizePt: Int = 18,
    val typeface: ReaderTypeface = ReaderTypeface.SERIF,
    val margins: ReaderMargins = ReaderMargins.BALANCED,
    val brightnessPercent: Int = 65,
    val warmthPercent: Int = 80,
    val onboardingCompleted: Boolean = false,
    val readerTipDismissed: Boolean = false,
    val useSystemGrayscaleIfGranted: Boolean = true,
    val pausedPackages: Set<String> = emptySet(),
    val powerSaverEnabled: Boolean = false,
    val powerSaverAllowedPackages: List<String> = emptyList(),
    val powerSaverPreviousTone: PaperTone? = null,
    val totalPaperMinutes: Int = 0,
    val totalMeasuredDropPct: Float = 0f,
    val baselineDrainPctPerHourNormal: Float = 8.4f
) {
    val hasRealMeasurement: Boolean
        get() = totalPaperMinutes >= 30 && totalMeasuredDropPct > 0f

    val effectivePaperDrainPctPerHour: Float
        get() = if (hasRealMeasurement) {
            (totalMeasuredDropPct / (totalPaperMinutes / 60f)).coerceIn(0.5f, 20f)
        } else {
            5.8f
        }

    fun withPowerSaverToggled(enable: Boolean): PaperSettings {
        if (enable == powerSaverEnabled) return this
        return if (enable) {
            copy(
                powerSaverEnabled = true,
                paperModeEnabled = true,
                powerSaverPreviousTone = powerSaverPreviousTone ?: paperTone,
                paperTone = PaperTone.NIGHT_INK
            )
        } else {
            copy(
                powerSaverEnabled = false,
                paperTone = powerSaverPreviousTone ?: paperTone,
                powerSaverPreviousTone = null
            )
        }
    }

    fun withPowerSaverAppToggled(packageName: String): PaperSettings {
        val current = powerSaverAllowedPackages
        val next = if (packageName in current) {
            current - packageName
        } else if (current.size < MAX_POWER_SAVER_CUSTOM_APPS) {
            current + packageName
        } else {
            current
        }
        return copy(powerSaverAllowedPackages = next)
    }

    companion object {
        const val MAX_POWER_SAVER_CUSTOM_APPS = 6
    }
}
