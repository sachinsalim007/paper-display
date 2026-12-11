package com.paper.reader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.reader.data.PaperSettings
import com.paper.reader.system.SystemDisplayController.BatterySnapshot
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlin.math.roundToInt

@Composable
fun PaperProofScreen(
    settings: PaperSettings,
    batterySnapshot: BatterySnapshot,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val normalDrain = settings.baselineDrainPctPerHourNormal.coerceAtLeast(1f)
    val paperDrain = settings.effectivePaperDrainPctPerHour
    val maxScale = maxOf(normalDrain, paperDrain, 10f) * 1.15f
    val savingsPct = (((normalDrain - paperDrain) / normalDrain) * 100f)
        .roundToInt()
        .coerceIn(0, 95)
    val hoursRead = settings.totalPaperMinutes / 60f
    val hasRealMeasurement = settings.hasRealMeasurement

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
    ) {
        // Editorial Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "TELEMETRY & BATTERY",
                    style = PaperType.microUppercase,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = "Paper Proof",
                    style = PaperType.editorialHero,
                    color = colors.onSurface
                )
            }
            Text(
                text = if (hasRealMeasurement) "MEASURED" else "ESTIMATED",
                style = PaperType.microUppercase,
                color = colors.onSurfaceVariant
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
            // Hero Savings Metric (honest distinction between estimate vs measured)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (hasRealMeasurement) {
                        "$savingsPct% less battery per hour"
                    } else if (settings.totalPaperMinutes > 0) {
                        "${settings.totalPaperMinutes} min in Paper Mode"
                    } else {
                        "No Paper sessions yet"
                    },
                    style = PaperType.displayLgMobile,
                    color = colors.onSurface
                )
                Text(
                    text = if (hasRealMeasurement) {
                        "Measured across ${String.format("%.1f", hoursRead)} hours on battery vs typical color baseline."
                    } else {
                        "Need at least 30 minutes of discharging use in Paper Mode to replace baseline estimates with your device's measured drain."
                    },
                    style = PaperType.bodyMd,
                    color = colors.onSurfaceVariant
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = colors.outlineVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            // Two Monochrome Bar Charts (dynamic scale, never clamped at 10%)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (hasRealMeasurement) "Battery drain per hour" else "Estimated drain reference",
                        style = PaperType.labelLg,
                        color = colors.onSurface
                    )
                    Text(
                        text = "% / hr",
                        style = PaperType.metricMono,
                        color = colors.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .background(colors.surfaceLowest)
                        .padding(20.dp)
                        .semantics {
                            contentDescription = "Normal baseline ${String.format("%.1f", normalDrain)} percent per hour versus Paper Mode ${String.format("%.1f", paperDrain)} percent per hour"
                        },
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    DrainBarColumn(
                        label = "Typical color",
                        valueText = "${String.format("%.1f", normalDrain)}%",
                        fraction = (normalDrain / maxScale).coerceIn(0.08f, 1f),
                        filled = false,
                        modifier = Modifier.weight(1f)
                    )
                    DrainBarColumn(
                        label = if (hasRealMeasurement) "Paper (Measured)" else "Paper (Target)",
                        valueText = "${String.format("%.1f", paperDrain)}%",
                        fraction = (paperDrain / maxScale).coerceIn(0.08f, 1f),
                        filled = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Active Power-Saving Factors (descriptive, non-fabricated)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Active energy factors",
                    style = PaperType.labelLg,
                    color = colors.onSurface
                )
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                FactorRow("Reader refresh preference", settings.refreshStyle.label)
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                FactorRow("Active Paper tone", settings.paperTone.label)
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                FactorRow("Filter brightness", "${settings.brightnessPercent}%")
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            }

            // Live Hardware Telemetry Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .background(colors.surfaceLowest)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Live device telemetry",
                    style = PaperType.labelLg,
                    color = colors.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Battery level",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = if (batterySnapshot.levelPercent >= 0) "${batterySnapshot.levelPercent}%" else "—",
                        style = PaperType.metricMono,
                        color = colors.onSurface
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Power state",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = if (batterySnapshot.isCharging) "Charging" else "On battery",
                        style = PaperType.metricMono,
                        color = colors.onSurface
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Instantaneous current",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = "${batterySnapshot.currentMa.roundToInt()} mA",
                        style = PaperType.metricMono,
                        color = colors.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun DrainBarColumn(
    label: String,
    valueText: String,
    fraction: Float,
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = valueText,
            style = PaperType.metricMono,
            color = colors.onSurface
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .border(1.dp, colors.outline)
                .background(colors.surface)
                .padding(4.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(fraction = fraction)
                    .background(if (filled) colors.primary else colors.surfaceHigh)
                    .then(if (!filled) Modifier.border(1.dp, colors.outline) else Modifier)
            )
        }
        Text(
            text = label,
            style = PaperType.labelMd,
            color = if (filled) colors.onSurface else colors.onSurfaceVariant
        )
    }
}

@Composable
private fun FactorRow(label: String, value: String) {
    val colors = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = PaperType.bodyMd, color = colors.onSurface)
        Text(text = value, style = PaperType.metricMono, color = colors.onSurface)
    }
}
