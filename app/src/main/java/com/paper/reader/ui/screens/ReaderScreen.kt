package com.paper.reader.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.reader.data.BookFormat
import com.paper.reader.data.BookItem
import com.paper.reader.data.PaperColorMath
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.PaperTone
import com.paper.reader.data.PdfPageRenderer
import com.paper.reader.data.TextPaginator
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlin.math.roundToInt

@Composable
fun ReaderScreen(
    book: BookItem,
    settings: PaperSettings,
    onUpdateSettings: ((PaperSettings) -> PaperSettings) -> Unit,
    onUpdateProgress: (currentPage: Int, totalPages: Int) -> Unit,
    onSaveNote: (pageNumber: Int, noteText: String) -> Unit,
    onBackToLibrary: () -> Unit
) {
    val colors = LocalPaperColors.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    var menuVisible by rememberSaveable { mutableStateOf(false) }
    var noteDialogOpen by rememberSaveable { mutableStateOf(false) }
    var noteDraft by rememberSaveable { mutableStateOf("") }

    BackHandler(enabled = noteDialogOpen || menuVisible) {
        when {
            noteDialogOpen -> {
                noteDraft = ""
                noteDialogOpen = false
            }
            menuVisible -> menuVisible = false
        }
    }

    val isPdf = book.format == BookFormat.PDF
    val horizontalMargin = settings.margins.horizontalDp.dp
    val activeTone = if (settings.paperModeEnabled) settings.paperTone else PaperTone.CREAM

    val proseStyle = remember(settings.typeface, settings.fontSizePt) {
        TextStyle(
            fontFamily = PaperType.proseFontFamily(settings.typeface),
            fontSize = settings.fontSizePt.sp,
            lineHeight = (settings.fontSizePt * 1.62f).sp,
            textDirection = TextDirection.Content
        )
    }

    var currentPage by rememberSaveable(book.id) {
        mutableIntStateOf(book.currentPage.coerceAtLeast(1))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        val availableWidthPx = with(density) {
            (maxWidth - horizontalMargin * 2).coerceAtLeast(120.dp).toPx().roundToInt()
        }
        // Reserve space for top header (worst-case Page 1 header ~96dp) + bottom footer (~52dp) + vertical padding (40dp)
        val availableProseHeightPx = with(density) {
            (maxHeight - 196.dp).coerceAtLeast(160.dp).toPx().roundToInt()
        }

        val pages = remember(
            book.id,
            book.content,
            book.format,
            proseStyle,
            availableWidthPx,
            availableProseHeightPx
        ) {
            if (isPdf) {
                emptyList()
            } else {
                TextPaginator.paginateMeasured(
                    content = book.content,
                    textMeasurer = textMeasurer,
                    textStyle = proseStyle,
                    maxWidthPx = availableWidthPx,
                    maxHeightPx = availableProseHeightPx
                )
            }
        }

        val totalPageCount = if (isPdf) book.totalPages.coerceAtLeast(1) else pages.size.coerceAtLeast(1)

        LaunchedEffect(book.id, totalPageCount) {
            if (currentPage > totalPageCount) currentPage = totalPageCount
            if (currentPage < 1) currentPage = 1
            onUpdateProgress(currentPage, totalPageCount)
        }

        var pdfBitmap by remember(book.id) { mutableStateOf<Bitmap?>(null) }
        var pdfError by remember(book.id) { mutableStateOf<String?>(null) }
        var pdfReloadNonce by remember(book.id) { mutableIntStateOf(0) }
        var zoomScale by remember(book.id, currentPage) { mutableFloatStateOf(1f) }
        var panOffset by remember(book.id, currentPage) { mutableStateOf(Offset.Zero) }

        if (isPdf) {
            LaunchedEffect(book.id, book.pdfFilePath, currentPage, pdfReloadNonce) {
                val path = book.pdfFilePath
                if (path.isNullOrBlank()) {
                    pdfError = "PDF file path is missing."
                    pdfBitmap = null
                } else {
                    pdfError = null
                    PdfPageRenderer.renderPage(path, currentPage)
                        .onSuccess { bmp -> pdfBitmap = bmp }
                        .onFailure { err -> pdfError = err.message ?: "Unable to render PDF page." }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isPdf) 12.dp else horizontalMargin, vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (isPdf) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .pointerInput(currentPage) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (zoomScale * zoom).coerceIn(1f, 3.5f)
                                zoomScale = nextScale
                                if (nextScale > 1.02f) {
                                    val maxX = size.width * (nextScale - 1f) * 0.5f
                                    val maxY = size.height * (nextScale - 1f) * 0.5f
                                    panOffset = Offset(
                                        x = (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                        y = (panOffset.y + pan.y).coerceIn(-maxY, maxY)
                                    )
                                } else {
                                    panOffset = Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val bmp = pdfBitmap
                    when {
                        pdfError != null -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                                    .background(colors.surfaceLowest)
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Unable to open page $currentPage",
                                    style = PaperType.headlineSm,
                                    color = colors.onSurface
                                )
                                Text(
                                    text = pdfError ?: "This PDF may be password-protected or unreadable.",
                                    style = PaperType.bodyMd,
                                    color = colors.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    PaperSecondaryButton(
                                        text = "Retry",
                                        onClick = { pdfReloadNonce++ },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PaperSecondaryButton(
                                        text = "Library",
                                        onClick = onBackToLibrary,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                        bmp == null -> {
                            Text(
                                text = "Rendering page $currentPage...",
                                style = PaperType.metricMono,
                                color = colors.onSurfaceVariant
                            )
                        }
                        else -> {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "${book.title} page $currentPage",
                                contentScale = ContentScale.Fit,
                                colorFilter = ColorFilter.colorMatrix(
                                    ColorMatrix(PaperColorMath.pdfColorMatrixValues(activeTone))
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer(
                                        scaleX = zoomScale,
                                        scaleY = zoomScale,
                                        translationX = panOffset.x,
                                        translationY = panOffset.y
                                    )
                            )
                        }
                    }

                    if (zoomScale > 1.05f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .heightIn(min = 48.dp)
                                .background(colors.surface)
                                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                                .paperClickable(role = Role.Button, contentDescription = "Reset zoom") {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Reset zoom",
                                style = PaperType.labelMd,
                                color = colors.onSurface
                            )
                        }
                    }
                }
            } else {
                val safePageIndex = (currentPage - 1).coerceIn(0, pages.lastIndex)
                val pageText = pages[safePageIndex]

                Column(modifier = Modifier.weight(1f)) {
                    if (currentPage == 1) {
                        Text(
                            text = book.chapterLabel,
                            style = PaperType.labelMd,
                            color = colors.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = book.chapterTitle,
                            style = PaperType.headlineLgMobile,
                            color = colors.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    } else {
                        Text(
                            text = book.title,
                            style = PaperType.labelMd,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Text(
                        text = pageText,
                        style = proseStyle,
                        color = colors.onSurface
                    )
                }
            }

            // Minimal Bottom Footer (protected against long title collision)
            Column {
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${book.chapterLabel} · ${book.title}",
                        style = PaperType.labelMd,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 12.dp)
                    )
                    Text(
                        text = "$currentPage / $totalPageCount",
                        style = PaperType.metricMono,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        // Tap Zones inset 16dp from horizontal screen edges to minimize Android edge-back conflicts
        if (!menuVisible && !noteDialogOpen && zoomScale <= 1.05f && pdfError == null) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.25f)
                        .fillMaxHeight()
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Previous page"
                        ) {
                            if (currentPage > 1) {
                                currentPage -= 1
                                onUpdateProgress(currentPage, totalPageCount)
                            }
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(0.50f)
                        .fillMaxHeight()
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Open display and type menu"
                        ) {
                            if (!settings.readerTipDismissed) {
                                onUpdateSettings { it.copy(readerTipDismissed = true) }
                            }
                            menuVisible = true
                        }
                )
                Box(
                    modifier = Modifier
                        .weight(0.25f)
                        .fillMaxHeight()
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Next page"
                        ) {
                            if (currentPage < totalPageCount) {
                                currentPage += 1
                                onUpdateProgress(currentPage, totalPageCount)
                            }
                        }
                )
            }
        }

        // First-time tap-zone discoverability strip (auto-dismisses when tapped)
        if (!settings.readerTipDismissed && !menuVisible && !noteDialogOpen) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 24.dp, vertical = 12.dp)
                    .background(colors.surfaceLowest)
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .paperClickable(
                        role = Role.Button,
                        contentDescription = "Dismiss reading tip"
                    ) { onUpdateSettings { it.copy(readerTipDismissed = true) } }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap left or right to turn pages · Center for menu",
                    style = PaperType.labelMd,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "OK",
                    style = PaperType.metricMono,
                    color = colors.onSurface,
                    modifier = Modifier.padding(start = 10.dp)
                )
            }
        }

        // Reader Display & Type Menu Overlay
        if (menuVisible) {
            ReaderMenuOverlay(
                settings = settings,
                isPdf = isPdf,
                currentPage = currentPage,
                totalPages = totalPageCount,
                onJumpToPage = { target ->
                    currentPage = target.coerceIn(1, totalPageCount)
                    onUpdateProgress(currentPage, totalPageCount)
                },
                onUpdateSettings = onUpdateSettings,
                onAddNote = {
                    menuVisible = false
                    noteDialogOpen = true
                },
                onBackToLibrary = onBackToLibrary,
                onDismiss = { menuVisible = false }
            )
        }

        // Quick Note Dialog (Flat 1px paper card + imePadding + matching 48dp buttons)
        if (noteDialogOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.85f))
                    .imePadding()
                    .paperClickable(
                        role = Role.Button,
                        contentDescription = "Dismiss note dialog"
                    ) {
                        noteDraft = ""
                        noteDialogOpen = false
                    }
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceLowest)
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .paperClickable { /* Consume backdrop tap inside dialog */ }
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Add note · p. $currentPage",
                        style = PaperType.headlineSm,
                        color = colors.onSurface
                    )
                    PaperTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        placeholder = "Write a thought or passage note...",
                        singleLine = false,
                        minLines = 3,
                        contentDescription = "Note text"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = {
                                noteDraft = ""
                                noteDialogOpen = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            PaperPrimaryButton(
                                text = "Save note",
                                enabled = noteDraft.isNotBlank(),
                                onClick = {
                                    onSaveNote(currentPage, noteDraft)
                                    noteDraft = ""
                                    noteDialogOpen = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
