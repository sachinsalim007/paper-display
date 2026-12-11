package com.paper.reader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.ReaderMargins
import com.paper.reader.data.ReaderTypeface
import com.paper.reader.ui.components.PaperDiscreteSlider
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperSwitch
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlin.math.roundToInt

@Composable
fun ReaderMenuOverlay(
    settings: PaperSettings,
    isPdf: Boolean,
    currentPage: Int,
    totalPages: Int,
    onJumpToPage: (Int) -> Unit,
    onUpdateSettings: ((PaperSettings) -> PaperSettings) -> Unit,
    onAddNote: () -> Unit,
    onBackToLibrary: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalPaperColors.current

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Bottom
    ) {
        // Dimmed tap area above sheet
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(colors.surface.copy(alpha = 0.65f))
                .paperClickable(
                    role = Role.Button,
                    contentDescription = "Close reader menu",
                    onClick = onDismiss
                )
        )

        // Minimal Reader Menu Sheet
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(1.dp, colors.outline, RoundedCornerShape(0.dp))
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Display & Type",
                    style = PaperType.headlineSm,
                    color = colors.onSurface
                )
                PaperIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close reader menu",
                    onClick = onDismiss
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

            // Quick Page Jump (especially useful for multi-page PDFs)
            if (totalPages > 1) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Page", style = PaperType.labelLg, color = colors.onSurface)
                        Text(
                            text = "$currentPage / $totalPages",
                            style = PaperType.metricMono,
                            color = colors.onSurfaceVariant
                        )
                    }
                    PaperDiscreteSlider(
                        value = currentPage.toFloat(),
                        valueRange = 1f..totalPages.toFloat(),
                        steps = 0,
                        contentDescription = "Jump to page",
                        onValueChange = { v -> onJumpToPage(v.roundToInt()) }
                    )
                }
            }

            // Text-only typography controls (hidden for fixed-layout PDFs)
            if (!isPdf) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Font size",
                        style = PaperType.labelLg,
                        color = colors.onSurface
                    )
                    val canDecrease = settings.fontSizePt > 14
                    val canIncrease = settings.fontSizePt < 28
                    Row(
                        modifier = Modifier
                            .height(IntrinsicSize.Min)
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp)),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(min = 48.dp)
                                .heightIn(min = 48.dp)
                                .paperClickable(
                                    enabled = canDecrease,
                                    role = Role.Button,
                                    contentDescription = "Decrease font size"
                                ) {
                                    onUpdateSettings { it.copy(fontSizePt = (it.fontSizePt - 1).coerceAtLeast(14)) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A-",
                                style = PaperType.bodyMd,
                                color = if (canDecrease) colors.onSurface else colors.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(colors.outline)
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${settings.fontSizePt} pt",
                                style = PaperType.metricMono,
                                color = colors.onSurface
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .background(colors.outline)
                        )
                        Box(
                            modifier = Modifier
                                .widthIn(min = 48.dp)
                                .heightIn(min = 48.dp)
                                .paperClickable(
                                    enabled = canIncrease,
                                    role = Role.Button,
                                    contentDescription = "Increase font size"
                                ) {
                                    onUpdateSettings { it.copy(fontSizePt = (it.fontSizePt + 1).coerceAtMost(28)) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "A+",
                                style = PaperType.titleMd,
                                color = if (canIncrease) colors.onSurface else colors.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Typeface", style = PaperType.labelLg, color = colors.onSurface)
                    SegmentedThreeRow(
                        options = ReaderTypeface.entries,
                        selected = settings.typeface,
                        labelFor = { it.label },
                        onSelect = { tf -> onUpdateSettings { it.copy(typeface = tf) } }
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(text = "Margins", style = PaperType.labelLg, color = colors.onSurface)
                    SegmentedThreeRow(
                        options = ReaderMargins.entries,
                        selected = settings.margins,
                        labelFor = { it.label },
                        onSelect = { m -> onUpdateSettings { it.copy(margins = m) } }
                    )
                }
            }

            // Brightness Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Brightness", style = PaperType.labelLg, color = colors.onSurface)
                    Text(
                        text = "${settings.brightnessPercent}%",
                        style = PaperType.metricMono,
                        color = colors.onSurfaceVariant
                    )
                }
                PaperDiscreteSlider(
                    value = settings.brightnessPercent.toFloat(),
                    valueRange = 15f..100f,
                    steps = 0,
                    contentDescription = "Brightness",
                    onValueChange = { v ->
                        onUpdateSettings { it.copy(brightnessPercent = v.roundToInt()) }
                    }
                )
            }

            // Warmth Slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Warmth", style = PaperType.labelLg, color = colors.onSurface)
                    Text(
                        text = "${settings.warmthPercent}%",
                        style = PaperType.metricMono,
                        color = colors.onSurfaceVariant
                    )
                }
                PaperDiscreteSlider(
                    value = settings.warmthPercent.toFloat(),
                    valueRange = 0f..100f,
                    steps = 0,
                    contentDescription = "Warmth",
                    onValueChange = { v ->
                        onUpdateSettings { it.copy(warmthPercent = v.roundToInt()) }
                    }
                )
            }

            // Paper Mode Toggle + Actions
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "Paper Mode", style = PaperType.titleMd, color = colors.onSurface)
                PaperSwitch(
                    checked = settings.paperModeEnabled,
                    label = "Paper Mode",
                    onCheckedChange = { enabled ->
                        onUpdateSettings { it.copy(paperModeEnabled = enabled) }
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PaperSecondaryButton(
                    text = "Add note",
                    onClick = onAddNote,
                    modifier = Modifier.weight(1f)
                )
                PaperSecondaryButton(
                    text = "Back to library",
                    onClick = onBackToLibrary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun <T> SegmentedThreeRow(
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (T) -> Unit
) {
    val colors = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
    ) {
        options.forEachIndexed { idx, item ->
            if (idx > 0) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(colors.outline)
                )
            }
            val isSelected = item == selected
            val label = labelFor(item)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .background(if (isSelected) colors.primary else colors.surface)
                    .paperClickable(
                        role = Role.RadioButton,
                        contentDescription = "$label${if (isSelected) " selected" else ""}",
                        onClick = { onSelect(item) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = PaperType.bodyMd,
                    color = if (isSelected) colors.onPrimary else colors.onSurface
                )
            }
        }
    }
}
