package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.BookFormat
import com.paper.reader.data.BookItem
import com.paper.reader.ui.components.MonochromeBookCover
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperModePill
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperProgressBar
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

@Composable
fun LibraryScreen(
    books: List<BookItem>,
    activeBook: BookItem,
    paperModeEnabled: Boolean,
    isImporting: Boolean,
    importError: String?,
    onDismissImportError: () -> Unit,
    onTogglePaperMode: () -> Unit,
    onOpenBook: (BookItem) -> Unit,
    onImportBook: () -> Unit,
    onDeleteBook: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteBook by remember { mutableStateOf<BookItem?>(null) }

    if (searchOpen) {
        BackHandler {
            searchOpen = false
            searchQuery = ""
        }
    }

    val filteredBooks = if (searchQuery.isBlank()) {
        books
    } else {
        books.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.author.contains(searchQuery, ignoreCase = true)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Editorial Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "LIBRARY",
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = "Books",
                        style = PaperType.editorialHero,
                        color = colors.onSurface
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PaperModePill(
                        paperModeEnabled = paperModeEnabled,
                        onClick = onTogglePaperMode
                    )
                    PaperIconButton(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Import PDF, text, or markdown file",
                        onClick = {
                            if (searchOpen) {
                                searchOpen = false
                                searchQuery = ""
                            }
                            onImportBook()
                        }
                    )
                    PaperIconButton(
                        icon = if (searchOpen) Icons.Outlined.Close else Icons.Outlined.Search,
                        contentDescription = if (searchOpen) "Close search" else "Search library",
                        onClick = {
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        }
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                if (isImporting) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLowest)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = "Importing document into library...",
                            style = PaperType.metricMono,
                            color = colors.onSurface
                        )
                    }
                }

                if (importError != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLow)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = importError,
                            style = PaperType.bodyMd,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Dismiss error",
                            onClick = onDismissImportError
                        )
                    }
                }

                if (searchOpen) {
                    PaperTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Filter books or authors...",
                        contentDescription = "Filter books or authors"
                    )
                }

                // Continue Reading Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceLowest)
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Continue reading ${activeBook.title}, ${activeBook.progressPercent}% complete",
                            onClick = { onOpenBook(activeBook) }
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Continue reading",
                            style = PaperType.labelMd,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "${activeBook.progressPercent}%",
                            style = PaperType.metricMono,
                            color = colors.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeBook.title,
                                style = PaperType.headlineSm,
                                color = colors.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${activeBook.author} · ${activeBook.chapterLabel}",
                                style = PaperType.bodyMd,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    PaperProgressBar(
                        progressFraction = activeBook.progressPercent / 100f,
                        contentDescription = "Reading progress ${activeBook.progressPercent}%",
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // Your shelf 2-column grid
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "Your shelf",
                            style = PaperType.labelLg,
                            color = colors.onSurface
                        )
                        val countLabel = if (filteredBooks.size == 1) "1 item" else "${filteredBooks.size} items"
                        Text(
                            text = countLabel,
                            style = PaperType.metricMono,
                            color = colors.onSurfaceVariant
                        )
                    }

                    val rows = filteredBooks.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(24.dp)
                            ) {
                                pair.forEach { book ->
                                    BookGridCard(
                                        book = book,
                                        onClick = { onOpenBook(book) },
                                        onDeleteClick = if (!book.isBuiltInSample) {
                                            { pendingDeleteBook = book }
                                        } else {
                                            null
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    if (filteredBooks.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "No matching items on your shelf.",
                                style = PaperType.bodyMd,
                                color = colors.onSurfaceVariant
                            )
                            PaperSecondaryButton(
                                text = "Import .pdf, .txt, or .md file",
                                onClick = onImportBook,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Delete Confirmation Dialog for Imported Books/PDFs
        val targetDelete = pendingDeleteBook
        if (targetDelete != null) {
            BackHandler { pendingDeleteBook = null }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.90f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceLowest)
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Remove from shelf?", style = PaperType.headlineSm, color = colors.onSurface)
                    Text(
                        text = "\"${targetDelete.title}\" will be removed from Paper's library.",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = { pendingDeleteBook = null },
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            PaperPrimaryButton(
                                text = "Remove",
                                onClick = {
                                    onDeleteBook(targetDelete.id)
                                    pendingDeleteBook = null
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookGridCard(
    book: BookItem,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier.paperClickable(
            role = Role.Button,
            contentDescription = "${book.title} by ${book.author}",
            onClick = onClick
        ),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            MonochromeBookCover(
                motif = book.coverMotif,
                title = book.title,
                badgeLabel = if (book.format == BookFormat.PDF) "PDF" else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
            )
            if (onDeleteClick != null) {
                PaperIconButton(
                    icon = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${book.title}",
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = book.title,
                style = PaperType.titleMd,
                color = colors.onSurface,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = book.author,
                style = PaperType.labelMd,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
