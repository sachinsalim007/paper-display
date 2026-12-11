package com.paper.reader.data

object PaperColorMath {

    private const val LUMA_R = 0.299f
    private const val LUMA_G = 0.587f
    private const val LUMA_B = 0.114f

    /**
     * Builds a 4x5 row-major ColorMatrix float array that converts any colored PDF page
     * into monochrome ink mapped onto the selected PaperTone surface.
     *
     * Output channel formula: ink + (bg - ink) * luminance
     */
    fun pdfColorMatrixValues(tone: PaperTone): FloatArray {
        val (bgR, bgG, bgB, inkR, inkG, inkB) = when (tone) {
            PaperTone.CREAM -> floatArrayOf(244f, 240f, 230f, 26f, 26f, 26f)
            PaperTone.GREY -> floatArrayOf(229f, 226f, 225f, 26f, 26f, 26f)
            PaperTone.NIGHT_INK -> floatArrayOf(26f, 26f, 26f, 244f, 240f, 230f)
        }

        val scaleR = (bgR - inkR) / 255f
        val scaleG = (bgG - inkG) / 255f
        val scaleB = (bgB - inkB) / 255f

        return floatArrayOf(
            scaleR * LUMA_R, scaleR * LUMA_G, scaleR * LUMA_B, 0f, inkR,
            scaleG * LUMA_R, scaleG * LUMA_G, scaleG * LUMA_B, 0f, inkG,
            scaleB * LUMA_R, scaleB * LUMA_G, scaleB * LUMA_B, 0f, inkB,
            0f, 0f, 0f, 1f, 0f
        )
    }

    private operator fun FloatArray.component6(): Float = this[5]
}
