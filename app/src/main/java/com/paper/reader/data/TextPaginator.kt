package com.paper.reader.data

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints

object TextPaginator {

    /**
     * Pixel-accurate pagination using Compose TextMeasurer so prose fits the active viewport
     * without clipping across S24 Ultra QHD+, landscape rotation, large system fontScale, or RTL.
     */
    fun paginateMeasured(
        content: String,
        textMeasurer: TextMeasurer,
        textStyle: TextStyle,
        maxWidthPx: Int,
        maxHeightPx: Int
    ): List<String> {
        if (content.isBlank() || maxWidthPx <= 0 || maxHeightPx <= 0) {
            return paginate(content, fontSizePt = 18, marginDp = 24)
        }

        val constraints = Constraints(maxWidth = maxWidthPx)
        fun fits(candidate: String): Boolean {
            val result = textMeasurer.measure(
                text = candidate,
                style = textStyle,
                constraints = constraints
            )
            return result.size.height <= maxHeightPx
        }

        val paragraphs = content.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        if (paragraphs.isEmpty()) return listOf("")

        val pages = mutableListOf<String>()
        val current = StringBuilder()

        for (para in paragraphs) {
            val combined = if (current.isEmpty()) para else "${current}\n\n$para"
            if (fits(combined)) {
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(para)
            } else {
                if (current.isNotEmpty()) {
                    pages.add(current.toString().trim())
                    current.clear()
                }
                if (fits(para)) {
                    current.append(para)
                } else {
                    // Split oversized paragraph cleanly by whitespace tokens
                    val words = para.split(Regex("\\s+")).filter { it.isNotEmpty() }
                    for (word in words) {
                        val candidate = if (current.isEmpty()) word else "${current} $word"
                        if (fits(candidate)) {
                            if (current.isNotEmpty()) current.append(' ')
                            current.append(word)
                        } else {
                            if (current.isNotEmpty()) {
                                pages.add(current.toString().trim())
                                current.clear()
                            }
                            current.append(word)
                        }
                    }
                }
            }
        }

        if (current.isNotEmpty()) {
            pages.add(current.toString().trim())
        }
        return if (pages.isEmpty()) listOf("") else pages
    }

    /**
     * Pure deterministic fallback paginator (used for non-UI contexts and unit tests).
     */
    fun paginate(
        content: String,
        fontSizePt: Int,
        marginDp: Int
    ): List<String> {
        val baseChars = 660f
        val sizeScale = 18f / fontSizePt.coerceIn(10, 36).toFloat()
        val marginScale = when {
            marginDp >= 34 -> 0.84f
            marginDp <= 18 -> 1.12f
            else -> 1.0f
        }
        val maxCharsPerPage = (baseChars * sizeScale * marginScale).toInt().coerceIn(260, 950)

        val paragraphs = content.split("\n\n").map { it.trim() }.filter { it.isNotEmpty() }
        val result = mutableListOf<String>()
        val current = StringBuilder()

        for (para in paragraphs) {
            if (current.isNotEmpty() && current.length + para.length + 2 > maxCharsPerPage) {
                result.add(current.toString().trim())
                current.clear()
            }
            if (para.length > maxCharsPerPage) {
                val words = para.split(Regex("\\s+"))
                for (word in words) {
                    if (current.length + word.length + 1 > maxCharsPerPage && current.isNotEmpty()) {
                        result.add(current.toString().trim())
                        current.clear()
                    }
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(word)
                }
                current.append("\n\n")
            } else {
                if (current.isNotEmpty()) current.append("\n\n")
                current.append(para)
            }
        }
        if (current.isNotEmpty()) {
            result.add(current.toString().trim())
        }
        return if (result.isEmpty()) listOf("") else result
    }
}
