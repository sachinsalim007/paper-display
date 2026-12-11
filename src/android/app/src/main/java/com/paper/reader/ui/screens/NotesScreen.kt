package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.reader.data.BookRepository
import com.paper.reader.data.InstalledApp
import com.paper.reader.data.PaperNote
import com.paper.reader.ui.components.PaperEditorialHeader
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

@Composable
fun NotesScreen(
    notes: List<PaperNote>,
    paperModeEnabled: Boolean = true,
    onOpenControls: () -> Unit = {},
    installedNotesApp: InstalledApp? = null,
    onOpenInstalledNotesApp: (() -> Unit)? = null,
    onShareNote: ((String) -> Unit)? = null,
    onAddQuickNote: ((title: String, body: String) -> String?)? = null,
    onUpdateNoteContent: ((noteId: String, title: String, text: String, checklistHeader: String) -> Unit)? = null,
    onToggleChecklistItem: ((noteId: String, itemId: String) -> Unit)? = null,
    onAddChecklistItem: ((noteId: String, text: String) -> Unit)? = null,
    onOpenNoteLocation: (bookId: String, pageNumber: Int) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var showIndexList by rememberSaveable { mutableStateOf(false) }
    var selectedNoteId by rememberSaveable { mutableStateOf(notes.firstOrNull()?.id) }
    var showNewNoteModal by rememberSaveable { mutableStateOf(false) }
    var showEditModal by rememberSaveable { mutableStateOf(false) }
    var showChecklistModal by rememberSaveable { mutableStateOf(false) }
    var showMoreMenu by rememberSaveable { mutableStateOf(false) }
    var useLargeSerif by rememberSaveable { mutableStateOf(true) }

    var draftTitle by rememberSaveable { mutableStateOf("") }
    var draftBody by rememberSaveable { mutableStateOf("") }
    var draftChecklistHeader by rememberSaveable { mutableStateOf("") }
    var newChecklistText by rememberSaveable { mutableStateOf("") }

    val activeNote = notes.firstOrNull { it.id == selectedNoteId } ?: notes.firstOrNull()

    BackHandler(enabled = showNewNoteModal || showEditModal || showChecklistModal || showMoreMenu || (!showIndexList && notes.isNotEmpty())) {
        when {
            showNewNoteModal -> showNewNoteModal = false
            showEditModal -> showEditModal = false
            showChecklistModal -> showChecklistModal = false
            showMoreMenu -> showMoreMenu = false
            !showIndexList -> showIndexList = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        if (showIndexList || activeNote == null) {
            // Notes Directory / List View
            Column(modifier = Modifier.fillMaxSize()) {
                PaperEditorialHeader(
                    eyebrow = "PERSONAL NOTEBOOK",
                    title = "Notes",
                    paperModeEnabled = paperModeEnabled,
                    onPaperModeClick = onOpenControls,
                    trailing = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (installedNotesApp != null && onOpenInstalledNotesApp != null) {
                                PaperSecondaryButton(
                                    text = installedNotesApp.label,
                                    onClick = onOpenInstalledNotesApp
                                )
                            }
                            if (onAddQuickNote != null) {
                                PaperIconButton(
                                    icon = Icons.Outlined.Add,
                                    contentDescription = "New note",
                                    onClick = {
                                        draftTitle = ""
                                        draftBody = ""
                                        showNewNoteModal = true
                                    }
                                )
                            }
                        }
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (notes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No notes yet",
                                style = PaperType.headlineSm,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Tap + above to start a personal notebook page, or save a highlight while reading a book.",
                                style = PaperType.bodyMd,
                                color = colors.onSurfaceVariant
                            )
                        }
                    } else {
                        notes.forEach { note ->
                            val displayTitle = note.title.ifBlank { note.bookTitle }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(colors.surfaceLowest)
                                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                                    .paperClickable(
                                        role = Role.Button,
                                        contentDescription = "Open note $displayTitle",
                                        onClick = {
                                            selectedNoteId = note.id
                                            showIndexList = false
                                        }
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${note.notebookLabel} · ${note.createdAtLabel}",
                                        style = PaperType.microUppercase,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                                    )
                                    PaperIconButton(
                                        icon = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete note",
                                        onClick = { onDeleteNote(note.id) }
                                    )
                                }
                                Text(
                                    text = displayTitle,
                                    style = PaperType.editorialTitle,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (note.text.isNotBlank()) {
                                    Text(
                                        text = note.text,
                                        style = PaperType.bodyMd,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (note.checklist.isNotEmpty()) {
                                    val doneCount = note.checklist.count { it.checked }
                                    Text(
                                        text = "$doneCount/${note.checklist.size} checklist items completed",
                                        style = PaperType.labelMd,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Single Editorial Notebook View (matches reference Screen 4)
            val bodyStyle = if (useLargeSerif) {
                PaperType.bodyMd.copy(
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    lineHeight = 26.sp
                )
            } else {
                PaperType.bodyMd.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 15.sp,
                    lineHeight = 23.sp
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                PaperEditorialHeader(
                    eyebrow = activeNote.notebookLabel.ifBlank { "PERSONAL NOTEBOOK" },
                    title = activeNote.bookTitle.ifBlank { "Reading notes" },
                    paperModeEnabled = paperModeEnabled,
                    onPaperModeClick = onOpenControls,
                    backLabel = "NOTES",
                    onBack = { showIndexList = true },
                    trailing = {
                        PaperIconButton(
                            icon = Icons.Outlined.Share,
                            contentDescription = "Share note",
                            onClick = {
                                val titleLine = activeNote.title.ifBlank { activeNote.bookTitle }
                                val chkLines = activeNote.checklist.joinToString("\n") { item ->
                                    "${if (item.checked) "[x]" else "[ ]"} ${item.text}"
                                }
                                val payload = listOf(titleLine, activeNote.text, chkLines)
                                    .filter { it.isNotBlank() }
                                    .joinToString("\n\n")
                                onShareNote?.invoke(payload)
                            }
                        )
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = colors.outline)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = activeNote.createdAtLabel,
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant
                    )

                    Text(
                        text = activeNote.title.ifBlank { activeNote.bookTitle },
                        style = PaperType.editorialHero.copy(fontSize = 28.sp, lineHeight = 34.sp),
                        color = colors.onSurface
                    )

                    if (activeNote.text.isNotBlank()) {
                        Text(
                            text = activeNote.text,
                            style = bodyStyle,
                            color = colors.onSurface
                        )
                    }

                    if (activeNote.bookId != BookRepository.QUICK_NOTE_BOOK_ID) {
                        PaperSecondaryButton(
                            text = "Jump to ${activeNote.bookTitle} · p. ${activeNote.pageNumber}",
                            onClick = { onOpenNoteLocation(activeNote.bookId, activeNote.pageNumber) }
                        )
                    }

                    if (activeNote.checklist.isNotEmpty()) {
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(
                            text = activeNote.checklistHeader.ifBlank { "FOR THE WEEKEND" }.uppercase(),
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                        activeNote.checklist.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .paperClickable(
                                        role = Role.Checkbox,
                                        contentDescription = "${if (item.checked) "Checked" else "Unchecked"}: ${item.text}",
                                        onClick = { onToggleChecklistItem?.invoke(activeNote.id, item.id) }
                                    )
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(if (item.checked) colors.primary else colors.surfaceLowest)
                                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.checked) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = colors.onPrimary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = item.text,
                                    style = bodyStyle.copy(
                                        fontSize = 15.sp,
                                        textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.checked) colors.onSurfaceVariant else colors.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        }
                    }
                }

                // Bottom Notebook Action Bar: Checklist | Aa Format | More
                HorizontalDivider(thickness = 1.dp, color = colors.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    NotesToolButton(
                        icon = Icons.Outlined.CheckBox,
                        label = "Checklist",
                        onClick = {
                            newChecklistText = ""
                            showChecklistModal = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                    NotesToolButton(
                        icon = Icons.Outlined.TextFields,
                        label = if (useLargeSerif) "Aa Serif" else "Aa Sans",
                        onClick = { useLargeSerif = !useLargeSerif },
                        modifier = Modifier.weight(1f)
                    )
                    NotesToolButton(
                        icon = Icons.Outlined.MoreHoriz,
                        label = "More",
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // New Note Modal
        if (showNewNoteModal && onAddQuickNote != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.97f))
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "New notebook page", style = PaperType.headlineSm, color = colors.onSurface)
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Cancel",
                            onClick = { showNewNoteModal = false }
                        )
                    }
                    PaperTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        placeholder = "Title (e.g., Morning thoughts)"
                    )
                    PaperTextField(
                        value = draftBody,
                        onValueChange = { draftBody = it },
                        placeholder = "Write on paper..."
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = { showNewNoteModal = false },
                            modifier = Modifier.weight(1f)
                        )
                        PaperPrimaryButton(
                            text = "Save",
                            enabled = draftTitle.trim().isNotEmpty() || draftBody.trim().isNotEmpty(),
                            onClick = {
                                val createdId = onAddQuickNote(draftTitle, draftBody)
                                draftTitle = ""
                                draftBody = ""
                                showNewNoteModal = false
                                if (createdId != null) {
                                    selectedNoteId = createdId
                                    showIndexList = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Add Checklist Item Modal
        if (showChecklistModal && activeNote != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.97f))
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Add checklist item", style = PaperType.headlineSm, color = colors.onSurface)
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Cancel",
                            onClick = { showChecklistModal = false }
                        )
                    }
                    PaperTextField(
                        value = newChecklistText,
                        onValueChange = { newChecklistText = it },
                        placeholder = "e.g., Copy a passage into notebook"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = { showChecklistModal = false },
                            modifier = Modifier.weight(1f)
                        )
                        PaperPrimaryButton(
                            text = "Add item",
                            enabled = newChecklistText.trim().isNotEmpty(),
                            onClick = {
                                onAddChecklistItem?.invoke(activeNote.id, newChecklistText)
                                newChecklistText = ""
                                showChecklistModal = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Edit Active Note Modal
        if (showEditModal && activeNote != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.97f))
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Edit page", style = PaperType.headlineSm, color = colors.onSurface)
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Cancel",
                            onClick = { showEditModal = false }
                        )
                    }
                    PaperTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        placeholder = "Note title"
                    )
                    PaperTextField(
                        value = draftBody,
                        onValueChange = { draftBody = it },
                        placeholder = "Note body"
                    )
                    PaperTextField(
                        value = draftChecklistHeader,
                        onValueChange = { draftChecklistHeader = it },
                        placeholder = "Checklist heading (optional)"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = { showEditModal = false },
                            modifier = Modifier.weight(1f)
                        )
                        PaperPrimaryButton(
                            text = "Save",
                            onClick = {
                                onUpdateNoteContent?.invoke(
                                    activeNote.id,
                                    draftTitle,
                                    draftBody,
                                    draftChecklistHeader
                                )
                                showEditModal = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // More Actions Sheet
        if (showMoreMenu && activeNote != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.96f))
                    .padding(24.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceLowest)
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Notebook options", style = PaperType.headlineSm, color = colors.onSurface)
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Close options",
                            onClick = { showMoreMenu = false }
                        )
                    }
                    if (onUpdateNoteContent != null) {
                        PaperSecondaryButton(
                            text = "Edit title & prose",
                            onClick = {
                                draftTitle = activeNote.title.ifBlank { activeNote.bookTitle }
                                draftBody = activeNote.text
                                draftChecklistHeader = activeNote.checklistHeader
                                showMoreMenu = false
                                showEditModal = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (onAddQuickNote != null) {
                        PaperSecondaryButton(
                            text = "Create new note",
                            onClick = {
                                draftTitle = ""
                                draftBody = ""
                                showMoreMenu = false
                                showNewNoteModal = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (installedNotesApp != null && onOpenInstalledNotesApp != null) {
                        PaperSecondaryButton(
                            text = "Open ${installedNotesApp.label}",
                            onClick = {
                                showMoreMenu = false
                                onOpenInstalledNotesApp()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PaperSecondaryButton(
                        text = "Delete this note",
                        onClick = {
                            val deletingId = activeNote.id
                            showMoreMenu = false
                            onDeleteNote(deletingId)
                            showIndexList = true
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .paperClickable(role = Role.Button, contentDescription = label, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = PaperType.labelMd,
            color = colors.onSurface
        )
    }
}
