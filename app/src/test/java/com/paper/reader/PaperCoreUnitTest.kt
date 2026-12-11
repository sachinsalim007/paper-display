package com.paper.reader

import com.paper.reader.data.BookFormat
import com.paper.reader.data.BookItem
import com.paper.reader.data.DitheringStrength
import com.paper.reader.data.PaperColorMath
import com.paper.reader.data.CalendarGridHelper
import com.paper.reader.data.ClockFormatHelper
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.PaperTone
import com.paper.reader.data.WeatherIconType
import com.paper.reader.data.WeatherParser
import com.paper.reader.data.ReaderMargins
import com.paper.reader.data.RefreshStyle
import com.paper.reader.data.TextPaginator
import com.paper.reader.ui.theme.PaperCreamColors
import com.paper.reader.ui.theme.PaperGreyColors
import com.paper.reader.ui.theme.PaperNightColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow
import kotlin.math.roundToInt

class PaperCoreUnitTest {

    @Test
    fun paginator_returnsSingleBlankPage_forEmptyContent() {
        val pages = TextPaginator.paginate("", fontSizePt = 18, marginDp = 24)
        assertEquals(listOf(""), pages)
    }

    @Test
    fun paginator_increasesPageCount_whenFontSizeIncreases() {
        val sample = List(15) { "Quiet matte paper rests the eyes during long evening reading sessions." }
            .joinToString("\n\n")
        val smallPages = TextPaginator.paginate(sample, fontSizePt = 14, marginDp = 16)
        val largePages = TextPaginator.paginate(sample, fontSizePt = 24, marginDp = 36)
        assertTrue(largePages.size > smallPages.size)
    }

    @Test
    fun paginator_splitsLongSingleParagraphSafely() {
        val longPara = List(220) { "word$it" }.joinToString(" ")
        val pages = TextPaginator.paginate(longPara, fontSizePt = 18, marginDp = 24)
        assertTrue(pages.size >= 2)
        assertTrue(pages.all { it.isNotBlank() })
    }

    @Test
    fun bookItem_progressPercent_isClamped() {
        val book = BookItem(
            id = "b1",
            title = "Test",
            author = "Author",
            chapterLabel = "I",
            chapterTitle = "One",
            content = "Body",
            currentPage = 3,
            totalPages = 6
        )
        assertEquals(50, book.progressPercent)

        val zeroTotal = book.copy(currentPage = 5, totalPages = 0)
        assertEquals(100, zeroTotal.progressPercent)
    }

    @Test
    fun defaultSettings_matchDesignSystemSpecAndHonestTelemetry() {
        val defaults = PaperSettings()
        assertEquals(PaperTone.CREAM, defaults.paperTone)
        assertEquals(DitheringStrength.MEDIUM, defaults.ditheringStrength)
        assertEquals(RefreshStyle.PAGE_TURN_ONLY, defaults.refreshStyle)
        assertEquals(18, defaults.fontSizePt)
        assertEquals(ReaderMargins.BALANCED, defaults.margins)
        assertTrue(defaults.systemOverlayEnabled)
        assertEquals(0, defaults.totalPaperMinutes)
        assertFalse(defaults.hasRealMeasurement)
    }

    @Test
    fun paperSettings_computesMeasuredDrainOnlyAfterThreshold() {
        val measured = PaperSettings(totalPaperMinutes = 120, totalMeasuredDropPct = 10f)
        assertTrue(measured.hasRealMeasurement)
        assertEquals(5.0f, measured.effectivePaperDrainPctPerHour, 0.01f)
    }

    @Test
    fun togglingPaperMode_preservesSystemOverlayPreference() {
        val disabledFilter = PaperSettings(paperModeEnabled = true, systemOverlayEnabled = false)
        val afterDisable = disabledFilter.copy(paperModeEnabled = false)
        val afterReEnable = afterDisable.copy(paperModeEnabled = true)
        assertEquals(false, afterReEnable.systemOverlayEnabled)
    }

    @Test
    fun pdfColorMatrix_mapsWhiteAndBlackToExactPaperTones() {
        fun applyMatrix(m: FloatArray, r: Int, g: Int, b: Int): Triple<Int, Int, Int> {
            val outR = (m[0] * r + m[1] * g + m[2] * b + m[4]).roundToInt()
            val outG = (m[5] * r + m[6] * g + m[7] * b + m[9]).roundToInt()
            val outB = (m[10] * r + m[11] * g + m[12] * b + m[14]).roundToInt()
            return Triple(outR, outG, outB)
        }

        val cream = PaperColorMath.pdfColorMatrixValues(PaperTone.CREAM)
        assertEquals(Triple(244, 240, 230), applyMatrix(cream, 255, 255, 255))
        assertEquals(Triple(26, 26, 26), applyMatrix(cream, 0, 0, 0))

        val night = PaperColorMath.pdfColorMatrixValues(PaperTone.NIGHT_INK)
        assertEquals(Triple(26, 26, 26), applyMatrix(night, 255, 255, 255))
        assertEquals(Triple(244, 240, 230), applyMatrix(night, 0, 0, 0))
    }

    @Test
    fun pdfBookFormat_preservesPageCountProgress() {
        val pdfBook = BookItem(
            id = "pdf_1",
            title = "Spec",
            author = "PDF · 20 pages",
            chapterLabel = "PDF",
            chapterTitle = "Spec",
            content = "",
            currentPage = 5,
            totalPages = 20,
            format = BookFormat.PDF,
            pdfFilePath = "/tmp/spec.pdf"
        )
        assertEquals(25, pdfBook.progressPercent)
    }

    @Test
    fun themePalettes_meetWcagAA_uiComponentBorderContrast() {
        fun relLum(argb: Int): Double {
            fun chan(c: Int): Double {
                val v = c / 255.0
                return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
            }
            val r = chan((argb shr 16) and 0xFF)
            val g = chan((argb shr 8) and 0xFF)
            val b = chan(argb and 0xFF)
            return 0.2126 * r + 0.7152 * g + 0.0722 * b
        }

        fun contrast(c1: Int, c2: Int): Double {
            val l1 = relLum(c1)
            val l2 = relLum(c2)
            return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
        }

        listOf(PaperCreamColors, PaperGreyColors, PaperNightColors).forEach { palette ->
            val bg = (palette.surface.value shr 32).toInt()
            val borderVar = (palette.outlineVariant.value shr 32).toInt()
            val mutedText = (palette.onSurfaceVariant.value shr 32).toInt()
            assertTrue(contrast(bg, borderVar) >= 3.0)
            assertTrue(contrast(bg, mutedText) >= 4.5)
        }
    }

    @Test
    fun powerSaverToggle_switchesToNightInkAndRestoresPreviousTone() {
        val initial = PaperSettings(paperTone = PaperTone.GREY, paperModeEnabled = false)
        val enabled = initial.withPowerSaverToggled(true)
        assertTrue(enabled.powerSaverEnabled)
        assertTrue(enabled.paperModeEnabled)
        assertEquals(PaperTone.NIGHT_INK, enabled.paperTone)
        assertEquals(PaperTone.GREY, enabled.powerSaverPreviousTone)

        val disabled = enabled.withPowerSaverToggled(false)
        assertFalse(disabled.powerSaverEnabled)
        assertEquals(PaperTone.GREY, disabled.paperTone)
        assertEquals(null, disabled.powerSaverPreviousTone)
    }

    @Test
    fun powerSaverAllowedApps_enforcesMaximumOfSixApps() {
        var settings = PaperSettings()
        for (i in 1..8) {
            settings = settings.withPowerSaverAppToggled("com.example.app$i")
        }
        assertEquals(6, settings.powerSaverAllowedPackages.size)
        assertFalse("com.example.app7" in settings.powerSaverAllowedPackages)

        settings = settings.withPowerSaverAppToggled("com.example.app2")
        assertEquals(5, settings.powerSaverAllowedPackages.size)
        settings = settings.withPowerSaverAppToggled("com.example.app7")
        assertEquals(6, settings.powerSaverAllowedPackages.size)
        assertTrue("com.example.app7" in settings.powerSaverAllowedPackages)
    }

    @Test
    fun weatherParser_parsesOpenMeteoResponseAndRainHeadline() {
        val sampleJson = """
            {
              "current": {
                "temperature_2m": 54.4,
                "weather_code": 0,
                "wind_speed_10m": 3.2
              },
              "daily": {
                "time": ["2026-12-11", "2026-12-12", "2026-12-13"],
                "weather_code": [0, 2, 61],
                "temperature_2m_max": [71.1, 66.0, 58.2],
                "temperature_2m_min": [51.4, 49.0, 44.8],
                "precipitation_probability_max": [0, 15, 80]
              }
            }
        """.trimIndent()

        val snapshot = WeatherParser.parseOpenMeteoResponse(
            jsonString = sampleJson,
            cityName = "Turtle Bay",
            latitude = 40.75,
            longitude = -73.96,
            useFahrenheit = true,
            updatedLabel = "Updated 7:30 AM"
        )

        assertEquals("Turtle Bay", snapshot.cityName)
        assertEquals(54, snapshot.currentTemp)
        assertEquals(71, snapshot.highTemp)
        assertEquals(51, snapshot.lowTemp)
        assertEquals(3, snapshot.windSpeed)
        assertEquals("Clear", snapshot.conditionLabel)
        assertEquals(WeatherIconType.SUN, snapshot.iconType)
        assertEquals("Rain in 2d", snapshot.upcomingHeadline)
        assertEquals(WeatherIconType.RAIN, snapshot.upcomingIcon)
        assertEquals(3, snapshot.daily.size)
    }

    @Test
    fun calendarGridHelper_buildsMondayFirstMonthGridAndParsesTimes() {
        val cells = CalendarGridHelper.buildMonthGrid(year = 2026, monthZeroBased = 9) // October 2026
        assertTrue(cells.size in listOf(35, 42))
        val octCells = cells.filter { it.inCurrentMonth }
        assertEquals(31, octCells.size)
        assertEquals("2026-10-01", octCells.first().dateIso)
        assertEquals("2026-10-31", octCells.last().dateIso)

        assertEquals(11 * 60 + 30, CalendarGridHelper.parseTimeMinutes("11:30 AM"))
        assertEquals(17 * 60 + 30, CalendarGridHelper.parseTimeMinutes("5:30 PM"))
        assertEquals(0, CalendarGridHelper.parseTimeMinutes("12:00 AM"))
    }

    @Test
    fun clockFormatHelper_formatsTimeStopwatchCountdownAndDialAngles() {
        assertEquals("12:05" to "AM", ClockFormatHelper.formatTime12h(0, 5))
        assertEquals("7:30" to "PM", ClockFormatHelper.formatTime12h(19, 30))
        assertEquals("01:23.45", ClockFormatHelper.formatStopwatch(83_456L))
        assertEquals("15:00", ClockFormatHelper.formatCountdown(900))
        assertEquals("1:05:09", ClockFormatHelper.formatCountdown(3909))

        val (hourDeg, minDeg) = ClockFormatHelper.computeHandAngles(hour24 = 3, minute = 30, second = 0)
        assertEquals(105f, hourDeg, 0.01f)
        assertEquals(180f, minDeg, 0.01f)
    }
}
