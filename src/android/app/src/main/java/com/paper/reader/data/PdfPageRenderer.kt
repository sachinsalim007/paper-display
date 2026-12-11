package com.paper.reader.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

object PdfPageRenderer {

    private val renderMutex = Mutex()

    suspend fun renderPage(
        filePath: String,
        pageNumberOneBased: Int,
        targetWidthPx: Int = 1280
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        renderMutex.withLock {
            runCatching {
                val file = File(filePath)
                require(file.exists()) { "PDF file not found" }

                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val pageIndex = (pageNumberOneBased - 1).coerceIn(0, (renderer.pageCount - 1).coerceAtLeast(0))
                        renderer.openPage(pageIndex).use { page ->
                            val safeWidth = targetWidthPx.coerceIn(480, 1800)
                            val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
                            val bitmapHeight = (safeWidth * aspect).toInt().coerceIn(480, 2800)

                            val bitmap = Bitmap.createBitmap(safeWidth, bitmapHeight, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bitmap)
                            // Ensure transparent PDF regions render as white paper before tone color mapping
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap
                        }
                    }
                }
            }
        }
    }
}
