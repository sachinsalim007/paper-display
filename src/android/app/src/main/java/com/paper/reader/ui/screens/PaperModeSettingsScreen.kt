package com.paper.reader.ui.screens

import android.os.Build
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.RadioButtonChecked
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.reader.data.DitheringStrength
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.PaperTone
import com.paper.reader.data.RefreshStyle
import com.paper.reader.ui.components.PaperDiscreteSlider
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperSwitch
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun PaperModeSettingsScreen(
    settings: PaperSettings,
    overlayPermissionGranted: Boolean,
    writeSecureSettingsGranted: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onPinQuickTile: ((Boolean) -> Unit) -> Unit,
    onOpenColorCorrection: () -> Unit,
    onCopyAdbCommand: () -> Unit,
    onRestoreNormalDisplay: () -> Unit,
    onViewHomeScreen: () -> Unit,
    onViewControlMenu: () -> Unit,
    onUpdateSettings: ((PaperSettings) -> PaperSettings) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var adbCopied by remember { mutableStateOf(false) }
    var tileFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(adbCopied) {
        if (adbCopied) {
            delay(2_500L)
            adbCopied = false
        }
    }

    LaunchedEffect(tileFeedback) {
        if (tileFeedback != null) {
            delay(3_500L)
            tileFeedback = null
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Display & Brightness",
                style = PaperType.headlineLgMobile,
                color = colors.onSurface,
                modifier = Modifier.weight(1f)
            )
            PaperSecondaryButton(
                text = if (settings.paperModeEnabled) "Disable" else "Enable",
                onClick = {
                    onUpdateSettings { it.copy(paperModeEnabled = !it.paperModeEnabled) }
                }
            )
        }
        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Master Paper Mode & System Overlay Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .background(colors.surfaceLowest)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(text = "Enable Paper Mode", style = PaperType.titleMd, color = colors.onSurface)
                        Text(
                            text = "Applies paper tone, calm page turns, and glare reduction.",
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                    PaperSwitch(
                        checked = settings.paperModeEnabled,
                        label = "Enable Paper Mode",
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(paperModeEnabled = enabled) }
                        }
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(text = "System display filter", style = PaperType.titleMd, color = colors.onSurface)
                        Text(
                            text = if (overlayPermissionGranted) {
                                "Draws matte paper veil over external apps."
                            } else {
                                "Grant Display Over Other Apps to filter external apps."
                            },
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                    if (overlayPermissionGranted) {
                        PaperSwitch(
                            checked = settings.systemOverlayEnabled,
                            label = "System display filter",
                            onCheckedChange = { enabled ->
                                onUpdateSettings { it.copy(systemOverlayEnabled = enabled) }
                            }
                        )
                    } else {
                        PaperSecondaryButton(
                            text = "Allow",
                            onClick = onRequestOverlayPermission
                        )
                    }
                }
            }

            // Paper Tone Selector
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Paper tone", style = PaperType.labelLg, color = colors.onSurface)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ToneCard(
                        tone = PaperTone.CREAM,
                        bg = Color(0xFFF4F0E6),
                        fg = Color(0xFF1A1A1A),
                        selected = settings.paperTone == PaperTone.CREAM,
                        onClick = { onUpdateSettings { it.copy(paperTone = PaperTone.CREAM) } },
                        modifier = Modifier.weight(1f)
                    )
                    ToneCard(
                        tone = PaperTone.GREY,
                        bg = Color(0xFFE5E2E1),
                        fg = Color(0xFF1A1A1A),
                        selected = settings.paperTone == PaperTone.GREY,
                        onClick = { onUpdateSettings { it.copy(paperTone = PaperTone.GREY) } },
                        modifier = Modifier.weight(1f)
                    )
                    ToneCard(
                        tone = PaperTone.NIGHT_INK,
                        bg = Color(0xFF1A1A1A),
                        fg = Color(0xFFF4F0E6),
                        selected = settings.paperTone == PaperTone.NIGHT_INK,
                        onClick = { onUpdateSettings { it.copy(paperTone = PaperTone.NIGHT_INK) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Dithering Strength
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "Dithering strength", style = PaperType.labelLg, color = colors.onSurface)
                    Text(
                        text = settings.ditheringStrength.label,
                        style = PaperType.metricMono,
                        color = colors.onSurfaceVariant
                    )
                }
                PaperDiscreteSlider(
                    value = settings.ditheringStrength.level.toFloat(),
                    valueRange = 1f..3f,
                    steps = 1,
                    contentDescription = "Dithering strength",
                    onValueChange = { raw ->
                        val strength = when (raw.roundToInt()) {
                            1 -> DitheringStrength.SUBTLE
                            3 -> DitheringStrength.CRISP
                            else -> DitheringStrength.MEDIUM
                        }
                        onUpdateSettings { it.copy(ditheringStrength = strength) }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Subtle", style = PaperType.labelMd, color = colors.onSurfaceVariant)
                    Text("Medium", style = PaperType.labelMd, color = colors.onSurfaceVariant)
                    Text("Crisp", style = PaperType.labelMd, color = colors.onSurfaceVariant)
                }
            }

            // Filter Brightness & Warmth Controls
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .background(colors.surfaceLowest)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "Filter brightness", style = PaperType.labelLg, color = colors.onSurface)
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
                        contentDescription = "Filter brightness",
                        onValueChange = { v ->
                            onUpdateSettings { it.copy(brightnessPercent = v.roundToInt()) }
                        }
                    )
                }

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
            }

            // Refresh Style
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(text = "Refresh style", style = PaperType.labelLg, color = colors.onSurface)
                RefreshStyle.entries.forEach { style ->
                    val selected = settings.refreshStyle == style
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (selected) colors.surfaceLowest else colors.surface)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.outline else colors.outlineVariant,
                                shape = RoundedCornerShape(2.dp)
                            )
                            .paperClickable(
                                role = Role.RadioButton,
                                contentDescription = "${style.label}${if (selected) " selected" else ""}"
                            ) { onUpdateSettings { it.copy(refreshStyle = style) } }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(text = style.label, style = PaperType.titleMd, color = colors.onSurface)
                            Text(text = style.subtitle, style = PaperType.bodyMd, color = colors.onSurfaceVariant)
                        }
                        Icon(
                            imageVector = if (selected) Icons.Outlined.RadioButtonChecked else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Quick Settings Tile + Full-Phone Kindle Setup
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .background(colors.surfaceLowest)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Full-phone Kindle display",
                    style = PaperType.labelLg,
                    color = colors.onSurface
                )
                Text(
                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        "1. Pin the \"Paper Mode\" tile to Quick Settings to toggle the full-screen paper veil from any app."
                    } else {
                        "1. Swipe down to open Quick Settings, tap Edit, and drag the \"Paper Mode\" tile into your active tiles."
                    },
                    style = PaperType.bodyMd,
                    color = colors.onSurfaceVariant
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    PaperSecondaryButton(
                        text = "Add Quick Settings Tile",
                        onClick = {
                            onPinQuickTile { added ->
                                tileFeedback = if (added) {
                                    "Paper Mode tile is in Quick Settings."
                                } else {
                                    "Tile prompt dismissed — you can also add it via Quick Settings Edit."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (tileFeedback != null) {
                        Text(
                            text = tileFeedback ?: "",
                            style = PaperType.labelMd,
                            color = colors.onSurface
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                Text(
                    text = if (writeSecureSettingsGranted) {
                        "2. Auto black-and-white & 0ms animations: Enabled (WRITE_SECURE_SETTINGS granted)."
                    } else {
                        "2. External apps render their own colors until you enable Android's Color Correction or grant WRITE_SECURE_SETTINGS once via ADB."
                    },
                    style = PaperType.bodyMd,
                    color = colors.onSurfaceVariant
                )

                if (!writeSecureSettingsGranted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Color Correction",
                            onClick = onOpenColorCorrection,
                            modifier = Modifier.weight(1f)
                        )
                        PaperSecondaryButton(
                            text = if (adbCopied) "ADB Copied" else "Copy ADB Cmd",
                            onClick = {
                                onCopyAdbCommand()
                                adbCopied = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                PaperSecondaryButton(
                    text = "Restore Normal Display (Reset All)",
                    onClick = onRestoreNormalDisplay,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Honest scope list
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "What this mode applies", style = PaperType.labelLg, color = colors.onSurface)
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                ChangeRow("Inside Paper: Cream, Grey, or Night Ink with 0ms transitions")
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                ChangeRow(
                    if (overlayPermissionGranted && settings.systemOverlayEnabled) {
                        "External apps: Matte paper veil & grain active"
                    } else {
                        "External apps: Grant overlay filter to soften external screens"
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                ChangeRow(
                    if (writeSecureSettingsGranted) {
                        "System-wide GPU monochrome & 0ms animations active"
                    } else {
                        "System-wide monochrome requires Color Correction or ADB grant"
                    }
                )
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                ChangeRow("Reader window requests lower refresh rate while reading")
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            }

            // Bottom Quick Jump Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PaperSecondaryButton(
                    text = "View Home Screen",
                    onClick = onViewHomeScreen,
                    modifier = Modifier.weight(1f)
                )
                Box(modifier = Modifier.weight(1f)) {
                    PaperPrimaryButton(
                        text = "View Control Menu",
                        onClick = onViewControlMenu
                    )
                }
            }
        }
    }
}

@Composable
private fun ToneCard(
    tone: PaperTone,
    bg: Color,
    fg: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier
            .heightIn(min = 88.dp)
            .background(bg)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = colors.outline,
                shape = RoundedCornerShape(2.dp)
            )
            .then(
                if (selected) Modifier.padding(2.dp).border(1.dp, fg, RoundedCornerShape(1.dp)) else Modifier
            )
            .paperClickable(
                role = Role.RadioButton,
                contentDescription = "${tone.label} tone${if (selected) " selected" else ""}",
                onClick = onClick
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
        } else {
            Spacer(modifier = Modifier.size(18.dp))
        }
        Text(text = tone.label, style = PaperType.labelLg, color = fg)
    }
}

@Composable
private fun ChangeRow(description: String) {
    val colors = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "—", style = PaperType.metricMono, color = colors.onSurfaceVariant)
        Text(text = description, style = PaperType.bodyMd, color = colors.onSurface)
    }
}
