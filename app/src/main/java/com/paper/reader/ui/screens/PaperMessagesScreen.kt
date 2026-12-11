package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Unarchive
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.PaperMessageThread
import com.paper.reader.data.PaperSettings
import com.paper.reader.ui.components.PaperEditorialHeader
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

private enum class MessagesTab {
    INBOX,
    ARCHIVED
}

@Composable
fun PaperMessagesScreen(
    settings: PaperSettings,
    threads: List<PaperMessageThread>,
    smsPermissionGranted: Boolean,
    onRequestSmsSync: () -> Unit,
    onOpenStockMessages: () -> Unit,
    onMarkThreadRead: (String) -> Unit,
    onToggleArchive: (String) -> Unit,
    onSendReply: (threadId: String, text: String) -> Unit,
    onStartNewThread: (recipient: String, text: String) -> String?,
    onLaunchSmsAppTo: (address: String, body: String) -> Unit,
    onOpenControls: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var activeTab by rememberSaveable { mutableStateOf(MessagesTab.INBOX) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedThreadId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCompose by rememberSaveable { mutableStateOf(false) }
    var composeRecipient by rememberSaveable { mutableStateOf("") }
    var composeBody by rememberSaveable { mutableStateOf("") }
    var replyText by rememberSaveable { mutableStateOf("") }

    val activeThread = threads.firstOrNull { it.id == selectedThreadId }

    BackHandler(enabled = showCompose || activeThread != null) {
        when {
            showCompose -> showCompose = false
            activeThread != null -> selectedThreadId = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (activeThread != null) {
            // Thread Conversation View
            Column(modifier = Modifier.fillMaxSize()) {
                PaperEditorialHeader(
                    eyebrow = if (activeThread.isSmsSynced) "SMS THREAD" else "DIRECT MESSAGE",
                    title = activeThread.sender,
                    paperModeEnabled = settings.paperModeEnabled,
                    onPaperModeClick = onOpenControls,
                    backLabel = "MESSAGES",
                    onBack = { selectedThreadId = null },
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PaperIconButton(
                                icon = if (activeThread.archived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = if (activeThread.archived) "Move to inbox" else "Archive thread",
                                onClick = {
                                    onToggleArchive(activeThread.id)
                                    selectedThreadId = null
                                }
                            )
                        }
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(activeThread.messages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (msg.fromMe) colors.surfaceLow else colors.surfaceLowest)
                                .border(
                                    1.dp,
                                    if (msg.fromMe) colors.outline else colors.outlineVariant,
                                    RoundedCornerShape(2.dp)
                                )
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (msg.fromMe) "YOU" else activeThread.sender.uppercase(),
                                    style = PaperType.microUppercase,
                                    color = colors.onSurfaceVariant
                                )
                                Text(
                                    text = msg.timeLabel,
                                    style = PaperType.labelMd,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Text(
                                text = msg.body,
                                style = PaperType.bodyMd,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = colors.outline)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceLowest)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaperTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        placeholder = "Write a quiet reply...",
                        contentDescription = "Reply message"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Send via SMS app",
                            onClick = {
                                val txt = replyText.trim()
                                if (txt.isNotEmpty()) {
                                    onSendReply(activeThread.id, txt)
                                    replyText = ""
                                }
                                onLaunchSmsAppTo(activeThread.address, txt)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PaperPrimaryButton(
                            text = "Reply",
                            enabled = replyText.trim().isNotEmpty(),
                            onClick = {
                                val txt = replyText.trim()
                                if (txt.isNotEmpty()) {
                                    onSendReply(activeThread.id, txt)
                                    replyText = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            // Inbox / Archived List View
            val tabThreads = threads.filter { it.archived == (activeTab == MessagesTab.ARCHIVED) }
            val filtered = if (searchQuery.isBlank()) {
                tabThreads
            } else {
                tabThreads.filter {
                    it.sender.contains(searchQuery, ignoreCase = true) ||
                        it.preview.contains(searchQuery, ignoreCase = true)
                }
            }
            val unreadCount = tabThreads.count { it.unread }

            Column(modifier = Modifier.fillMaxSize()) {
                PaperEditorialHeader(
                    eyebrow = "COMMUNICATION",
                    title = "Messages",
                    paperModeEnabled = settings.paperModeEnabled,
                    onPaperModeClick = onOpenControls,
                    backLabel = "HOME",
                    onBack = onBack,
                    trailing = {
                        PaperIconButton(
                            icon = Icons.Outlined.Edit,
                            contentDescription = "Compose new message",
                            onClick = { showCompose = true }
                        )
                    }
                )

                // Search bar + optional SMS sync strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PaperTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = "Search messages",
                        leadingIcon = Icons.Outlined.Search,
                        contentDescription = "Search messages"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeTab == MessagesTab.INBOX) "INBOX" else "ARCHIVED",
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = String.format("%02d UNREAD", unreadCount),
                                style = PaperType.microUppercase,
                                color = colors.onSurfaceVariant
                            )
                            Text(
                                text = if (smsPermissionGranted) "SYNC SMS" else "CONNECT SMS",
                                style = PaperType.microUppercase,
                                color = colors.onSurface,
                                modifier = Modifier
                                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                                    .paperClickable(role = Role.Button, onClick = onRequestSmsSync)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.size(8.dp))
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 24.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp)
                                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (activeTab == MessagesTab.ARCHIVED) {
                                        "No archived threads"
                                    } else {
                                        "No messages match"
                                    },
                                    style = PaperType.headlineSm,
                                    color = colors.onSurface
                                )
                                PaperSecondaryButton(
                                    text = "Open Phone Messages App",
                                    onClick = onOpenStockMessages
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { thread ->
                            MessageThreadRow(
                                thread = thread,
                                onClick = {
                                    onMarkThreadRead(thread.id)
                                    selectedThreadId = thread.id
                                }
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        }
                    }
                }

                // Editorial 3-action bottom bar (Inbox | Archived | Compose)
                HorizontalDivider(thickness = 1.dp, color = colors.outline)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surface)
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    MessagesBottomTabItem(
                        icon = Icons.Outlined.Inbox,
                        label = "Inbox",
                        selected = activeTab == MessagesTab.INBOX,
                        onClick = { activeTab = MessagesTab.INBOX },
                        modifier = Modifier.weight(1f)
                    )
                    MessagesBottomTabItem(
                        icon = Icons.Outlined.Archive,
                        label = "Archived",
                        selected = activeTab == MessagesTab.ARCHIVED,
                        onClick = { activeTab = MessagesTab.ARCHIVED },
                        modifier = Modifier.weight(1f)
                    )
                    MessagesBottomTabItem(
                        icon = Icons.Outlined.Edit,
                        label = "Compose",
                        selected = false,
                        onClick = { showCompose = true },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Compose Modal
        if (showCompose) {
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
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "New message",
                            style = PaperType.headlineSm,
                            color = colors.onSurface
                        )
                        PaperIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = "Cancel compose",
                            onClick = { showCompose = false }
                        )
                    }
                    PaperTextField(
                        value = composeRecipient,
                        onValueChange = { composeRecipient = it },
                        placeholder = "Recipient name or phone number"
                    )
                    PaperTextField(
                        value = composeBody,
                        onValueChange = { composeBody = it },
                        placeholder = "Message text..."
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "SMS App",
                            onClick = {
                                onLaunchSmsAppTo(composeRecipient.trim(), composeBody.trim())
                                showCompose = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PaperPrimaryButton(
                            text = "Send",
                            enabled = composeRecipient.trim().isNotEmpty() && composeBody.trim().isNotEmpty(),
                            onClick = {
                                val createdId = onStartNewThread(composeRecipient, composeBody)
                                composeRecipient = ""
                                composeBody = ""
                                showCompose = false
                                if (createdId != null) {
                                    activeTab = MessagesTab.INBOX
                                    selectedThreadId = createdId
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageThreadRow(
    thread: PaperMessageThread,
    onClick: () -> Unit
) {
    val colors = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .paperClickable(
                role = Role.Button,
                contentDescription = "${thread.sender}, ${thread.preview}",
                onClick = onClick
            )
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp)
                .size(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (thread.unread) {
                Canvas(modifier = Modifier.size(6.dp)) {
                    drawCircle(color = colors.onSurface)
                }
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = thread.sender,
                    style = PaperType.editorialTitle,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = thread.timeLabel,
                        style = PaperType.labelMd,
                        color = colors.onSurfaceVariant
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = thread.preview,
                style = PaperType.bodyMd,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MessagesBottomTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .paperClickable(role = Role.Tab, contentDescription = label, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = PaperType.labelMd,
            color = if (selected) colors.onSurface else colors.onSurfaceVariant
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(width = 28.dp, height = 2.dp)
                    .background(colors.onSurface)
            )
        }
    }
}
