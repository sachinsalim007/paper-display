package com.paper.reader.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.paper.reader.R
import com.paper.reader.data.CoverMotif
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlin.math.roundToInt

enum class PaperTab(val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, Icons.Outlined.Home),
    LIBRARY(R.string.tab_books, Icons.AutoMirrored.Outlined.MenuBook),
    NOTES(R.string.tab_notes, Icons.Outlined.EditNote),
    PAPER_PROOF(R.string.tab_proof, Icons.Outlined.BarChart),
    SETTINGS(R.string.tab_settings, Icons.Outlined.Tune)
}

@Composable
fun Modifier.paperClickable(
    enabled: Boolean = true,
    role: Role? = null,
    contentDescription: String? = null,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val semanticMod = if (contentDescription != null) {
        this.semantics { this.contentDescription = contentDescription }
    } else {
        this
    }
    return semanticMod.clickable(
        interactionSource = interactionSource,
        indication = null, // 0ms instant e-ink interaction — no ripple animation
        enabled = enabled,
        role = role,
        onClick = onClick
    )
}

@Composable
fun PaperPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalPaperColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (enabled) colors.primary else colors.surfaceContainer)
            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
            .paperClickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = PaperType.labelLg,
            color = if (enabled) colors.onPrimary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PaperSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = LocalPaperColors.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(if (enabled) colors.surface else colors.surfaceContainer)
            .border(1.dp, if (enabled) colors.outline else colors.outlineVariant, RoundedCornerShape(2.dp))
            .paperClickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = PaperType.labelLg,
            color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PaperIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val colors = LocalPaperColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(2.dp))
            .background(colors.surface)
            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
            .paperClickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.onSurface,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun PaperSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val interactionSource = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .semantics {
                if (label != null) contentDescription = label
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .width(48.dp)
                .height(28.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (checked) colors.primary else colors.surface)
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                .padding(3.dp),
            horizontalArrangement = if (checked) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(if (checked) colors.onPrimary else colors.outline, RoundedCornerShape(1.dp))
            )
        }
    }
}

/**
 * Custom flat e-ink slider: 2dp hairline ink track and crisp 18dp paper thumb with 2dp outline.
 * Replaces Material3 Slider so there are zero rounded track pills, shadows, or glow halos.
 */
@Composable
fun PaperDiscreteSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null
) {
    val colors = LocalPaperColors.current
    var widthPx by remember { mutableIntStateOf(1) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val clamped = value.coerceIn(valueRange.start, valueRange.endInclusive)
    val fraction = ((clamped - valueRange.start) / span).coerceIn(0f, 1f)

    fun snapValue(rawFraction: Float): Float {
        val raw = valueRange.start + rawFraction.coerceIn(0f, 1f) * span
        return if (steps > 0) {
            val stepCount = steps + 1
            val stepSize = span / stepCount
            val snappedIdx = ((raw - valueRange.start) / stepSize).roundToInt().coerceIn(0, stepCount)
            valueRange.start + snappedIdx * stepSize
        } else {
            raw
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, valueRange, steps)
                setProgress { target ->
                    onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                    true
                }
            }
            .pointerInput(valueRange, steps) {
                detectTapGestures { offset ->
                    val thumbPad = 9.dp.toPx()
                    val usable = (widthPx - thumbPad * 2).coerceAtLeast(1f)
                    val f = (offset.x - thumbPad) / usable
                    onValueChange(snapValue(f))
                }
            }
            .pointerInput(valueRange, steps) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val thumbPad = 9.dp.toPx()
                    val usable = (widthPx - thumbPad * 2).coerceAtLeast(1f)
                    val f = (change.position.x - thumbPad) / usable
                    onValueChange(snapValue(f))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
        ) {
            val thumbRadius = 9.dp.toPx()
            val trackStart = thumbRadius
            val trackEnd = (size.width - thumbRadius).coerceAtLeast(trackStart + 1f)
            val centerY = size.height / 2f
            val thumbX = trackStart + (trackEnd - trackStart) * fraction

            drawLine(
                color = colors.outlineVariant,
                start = Offset(trackStart, centerY),
                end = Offset(trackEnd, centerY),
                strokeWidth = 2.dp.toPx()
            )
            drawLine(
                color = colors.outline,
                start = Offset(trackStart, centerY),
                end = Offset(thumbX, centerY),
                strokeWidth = 2.dp.toPx()
            )
            if (steps > 0) {
                val stepCount = steps + 1
                for (i in 0..stepCount) {
                    val tickX = trackStart + (trackEnd - trackStart) * (i.toFloat() / stepCount)
                    drawLine(
                        color = colors.outline,
                        start = Offset(tickX, centerY - 4.dp.toPx()),
                        end = Offset(tickX, centerY + 4.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
            drawCircle(
                color = colors.surface,
                radius = thumbRadius,
                center = Offset(thumbX, centerY)
            )
            drawCircle(
                color = colors.outline,
                radius = thumbRadius,
                center = Offset(thumbX, centerY),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
fun PaperTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: () -> Unit = {},
    contentDescription: String? = null
) {
    val colors = LocalPaperColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (minLines > 1) 88.dp else 48.dp)
            .background(colors.surfaceLowest)
            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = if (minLines > 1) Alignment.Top else Alignment.CenterVertically
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(modifier = Modifier.weight(1f)) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = PaperType.bodyMd,
                    color = colors.onSurfaceVariant
                )
            }
            BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = PaperType.bodyMd.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.onSurface),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction() },
                onGo = { onImeAction() },
                onSearch = { onImeAction() }
            ),
            modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun PaperProgressBar(
    progressFraction: Float,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val clamped = progressFraction.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .background(colors.outlineVariant)
            .semantics {
                this.contentDescription = contentDescription
                progressBarRangeInfo = ProgressBarRangeInfo(clamped, 0f..1f)
            }
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = clamped)
                    .height(4.dp)
                    .background(colors.primary)
            )
        }
    }
}

@Composable
fun PaperBottomBar(
    selectedTab: PaperTab,
    onSelectTab: (PaperTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
    ) {
        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
        ) {
            PaperTab.entries.forEach { tab ->
                val isSelected = tab == selectedTab
                val labelText = stringResource(tab.labelRes)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 60.dp)
                        .paperClickable(
                            role = Role.Tab,
                            contentDescription = labelText
                        ) { onSelectTab(tab) }
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(colors.outline)
                                .align(Alignment.TopCenter)
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = labelText,
                            style = PaperType.labelMd,
                            color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Monochrome ink-line book cover art matching the Muji-meets-Kindle aesthetic.
 */
@Composable
fun MonochromeBookCover(
    motif: CoverMotif,
    title: String,
    badgeLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Box(
        modifier = modifier
            .background(colors.surfaceLowest)
            .border(1.dp, colors.outline, RoundedCornerShape(0.dp))
            .padding(12.dp)
            .semantics { contentDescription = "$title cover" }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val ink = colors.onSurface
            val muted = colors.outlineVariant
            val stroke = 1.5.dp.toPx()

            when (motif) {
                CoverMotif.HORIZON -> {
                    drawLine(ink, Offset(0f, size.height * 0.62f), Offset(size.width, size.height * 0.62f), stroke)
                    drawLine(muted, Offset(0f, size.height * 0.70f), Offset(size.width * 0.72f, size.height * 0.70f), stroke)
                    drawCircle(
                        color = ink,
                        radius = size.minDimension * 0.14f,
                        center = Offset(size.width * 0.30f, size.height * 0.42f),
                        style = Stroke(stroke)
                    )
                }
                CoverMotif.LEAF -> {
                    drawLine(ink, Offset(size.width * 0.25f, size.height * 0.80f), Offset(size.width * 0.75f, size.height * 0.22f), stroke)
                    drawOval(
                        color = ink,
                        topLeft = Offset(size.width * 0.28f, size.height * 0.28f),
                        size = Size(size.width * 0.44f, size.height * 0.44f),
                        style = Stroke(stroke)
                    )
                }
                CoverMotif.GRID -> {
                    for (i in 1..3) {
                        val y = size.height * (0.28f + i * 0.14f)
                        drawLine(if (i == 2) ink else muted, Offset(0f, y), Offset(size.width, y), stroke)
                    }
                    for (i in 1..2) {
                        val x = size.width * (i * 0.33f)
                        drawLine(muted, Offset(x, size.height * 0.28f), Offset(x, size.height * 0.78f), stroke)
                    }
                }
                CoverMotif.LAMP -> {
                    drawRect(
                        color = ink,
                        topLeft = Offset(size.width * 0.25f, size.height * 0.30f),
                        size = Size(size.width * 0.50f, size.height * 0.22f),
                        style = Stroke(stroke)
                    )
                    drawLine(ink, Offset(size.width * 0.50f, size.height * 0.52f), Offset(size.width * 0.50f, size.height * 0.82f), stroke)
                    drawLine(ink, Offset(size.width * 0.30f, size.height * 0.82f), Offset(size.width * 0.70f, size.height * 0.82f), stroke)
                }
            }
        }
        if (badgeLabel != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .background(colors.surface)
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = badgeLabel,
                    style = PaperType.metricMono,
                    color = colors.onSurface
                )
            }
        }
        Spacer(modifier = Modifier)
    }
}

/**
 * Minimalist rectangular "PAPER MODE" status pill shown across editorial Paper screens.
 */
@Composable
fun PaperModePill(
    paperModeEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .paperClickable(
                role = Role.Button,
                contentDescription = if (paperModeEnabled) {
                    "Paper Mode on, open controls"
                } else {
                    "Paper Mode off, open controls"
                },
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(2.dp))
                .background(colors.surfaceLowest)
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(modifier = Modifier.size(6.dp)) {
                if (paperModeEnabled) {
                    drawCircle(color = colors.onSurface)
                } else {
                    drawCircle(color = colors.onSurface, style = Stroke(width = 1.2.dp.toPx()))
                }
            }
            Text(
                text = if (paperModeEnabled) "PAPER MODE" else "PAPER OFF",
                style = PaperType.microUppercase,
                color = colors.onSurface,
                maxLines = 1
            )
        }
    }
}

/**
 * Shared editorial screen header: uppercase eyebrow + Paper Mode pill, large Serif title + optional trailing action.
 */
@Composable
fun PaperEditorialHeader(
    eyebrow: String,
    title: String,
    paperModeEnabled: Boolean,
    onPaperModeClick: () -> Unit,
    modifier: Modifier = Modifier,
    backLabel: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (backLabel != null && onBack != null) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = "Back to $backLabel",
                            onClick = onBack
                        )
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "← $backLabel",
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = eyebrow.uppercase(),
                    style = PaperType.microUppercase,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
            }
            PaperModePill(
                paperModeEnabled = paperModeEnabled,
                onClick = onPaperModeClick
            )
        }

        if (backLabel != null) {
            Text(
                text = eyebrow.uppercase(),
                style = PaperType.microUppercase,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = PaperType.editorialHero,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (trailing != null) {
                trailing()
            }
        }
    }
}
