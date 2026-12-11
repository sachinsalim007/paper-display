package com.paper.reader.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.paper.reader.R
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

@Composable
fun SetupWizardScreen(
    overlayPermissionGranted: Boolean,
    onRequestOverlayPermission: () -> Unit,
    onCompleteSetup: (enablePaperMode: Boolean) -> Unit
) {
    val colors = LocalPaperColors.current
    var step by rememberSaveable { mutableIntStateOf(1) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Step Progress Header
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step $step of 3",
                    style = PaperType.metricMono,
                    color = colors.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .paperClickable(
                            role = Role.Button,
                            contentDescription = stringResource(R.string.action_skip)
                        ) { onCompleteSetup(false) }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        style = PaperType.labelLg,
                        color = colors.onSurfaceVariant
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "Setup progress step $step of 3"
                        progressBarRangeInfo = ProgressBarRangeInfo(step.toFloat(), 1f..3f, 1)
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (i in 1..3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .background(if (i <= step) colors.primary else colors.outlineVariant)
                    )
                }
            }
        }

        // Step Body
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.Center
        ) {
            WizardIllustration(
                step = step,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            )
            Spacer(modifier = Modifier.height(24.dp))

            when (step) {
                1 -> {
                    Text(
                        text = "Turn your phone into quiet paper",
                        style = PaperType.headlineLgMobile,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Paper Mode replaces glowing feeds with a calm home launcher, matte paper tones, and glare-softening filters.",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                }
                2 -> {
                    Text(
                        text = "Allow the system display filter",
                        style = PaperType.headlineLgMobile,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Grant display overlay permission once so Paper can soften browsers and external apps. You can turn this off anytime.",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline)
                            .background(colors.surfaceLowest)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (overlayPermissionGranted) "Overlay permission granted" else "Overlay permission needed",
                            style = PaperType.bodyMd,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (!overlayPermissionGranted) {
                            PaperSecondaryButton(
                                text = "Grant",
                                onClick = onRequestOverlayPermission
                            )
                        } else {
                            Text(
                                text = "Ready",
                                style = PaperType.metricMono,
                                color = colors.onSurfaceVariant
                            )
                        }
                    }
                }
                else -> {
                    Text(
                        text = "Set reading to page turns",
                        style = PaperType.headlineLgMobile,
                        color = colors.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Reading views stay still between page turns and request a lower display refresh rate while you read.",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        // Primary CTA
        val buttonLabel = when (step) {
            1 -> "Continue to step 2"
            2 -> if (overlayPermissionGranted) "Continue to step 3" else "Allow display filter"
            else -> "Enable Paper Mode"
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PaperPrimaryButton(
                text = buttonLabel,
                onClick = {
                    when (step) {
                        1 -> step = 2
                        2 -> {
                            if (!overlayPermissionGranted) {
                                onRequestOverlayPermission()
                            } else {
                                step = 3
                            }
                        }
                        else -> onCompleteSetup(true)
                    }
                }
            )
            if (step == 2 && !overlayPermissionGranted) {
                PaperSecondaryButton(
                    text = "Continue without overlay",
                    onClick = { step = 3 },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun WizardIllustration(
    step: Int,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val desc = when (step) {
        1 -> "Minimalist ink line illustration of a phone beside an open book"
        2 -> "Minimalist ink line illustration of layered paper filters"
        else -> "Minimalist ink line illustration of a desk lamp and closed book"
    }
    Box(
        modifier = modifier
            .background(colors.surfaceLowest)
            .border(1.dp, colors.outline)
            .padding(24.dp)
            .semantics { contentDescription = desc }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val ink = colors.onSurface
            val muted = colors.outlineVariant
            val stroke = 1.6.dp.toPx()

            when (step) {
                1 -> {
                    drawRect(
                        color = ink,
                        topLeft = Offset(size.width * 0.14f, size.height * 0.18f),
                        size = Size(size.width * 0.24f, size.height * 0.64f),
                        style = Stroke(stroke)
                    )
                    drawLine(ink, Offset(size.width * 0.19f, size.height * 0.34f), Offset(size.width * 0.33f, size.height * 0.34f), stroke)
                    drawLine(muted, Offset(size.width * 0.19f, size.height * 0.44f), Offset(size.width * 0.33f, size.height * 0.44f), stroke)
                    drawLine(muted, Offset(size.width * 0.19f, size.height * 0.54f), Offset(size.width * 0.29f, size.height * 0.54f), stroke)

                    drawRect(
                        color = ink,
                        topLeft = Offset(size.width * 0.48f, size.height * 0.22f),
                        size = Size(size.width * 0.38f, size.height * 0.56f),
                        style = Stroke(stroke)
                    )
                    drawLine(ink, Offset(size.width * 0.67f, size.height * 0.22f), Offset(size.width * 0.67f, size.height * 0.78f), stroke)
                    for (i in 0..3) {
                        val y = size.height * (0.34f + i * 0.09f)
                        drawLine(muted, Offset(size.width * 0.52f, y), Offset(size.width * 0.63f, y), stroke)
                        drawLine(muted, Offset(size.width * 0.71f, y), Offset(size.width * 0.82f, y), stroke)
                    }
                }
                2 -> {
                    drawRect(
                        color = muted,
                        topLeft = Offset(size.width * 0.22f, size.height * 0.14f),
                        size = Size(size.width * 0.44f, size.height * 0.62f),
                        style = Stroke(stroke)
                    )
                    drawRect(
                        color = ink,
                        topLeft = Offset(size.width * 0.34f, size.height * 0.24f),
                        size = Size(size.width * 0.44f, size.height * 0.62f),
                        style = Stroke(stroke)
                    )
                    drawLine(ink, Offset(size.width * 0.42f, size.height * 0.44f), Offset(size.width * 0.70f, size.height * 0.44f), stroke)
                    drawLine(muted, Offset(size.width * 0.42f, size.height * 0.54f), Offset(size.width * 0.64f, size.height * 0.54f), stroke)
                }
                else -> {
                    drawRect(
                        color = ink,
                        topLeft = Offset(size.width * 0.22f, size.height * 0.66f),
                        size = Size(size.width * 0.32f, size.height * 0.14f),
                        style = Stroke(stroke)
                    )
                    drawRect(
                        color = ink,
                        topLeft = Offset(size.width * 0.58f, size.height * 0.22f),
                        size = Size(size.width * 0.22f, size.height * 0.14f),
                        style = Stroke(stroke)
                    )
                    drawLine(ink, Offset(size.width * 0.69f, size.height * 0.36f), Offset(size.width * 0.69f, size.height * 0.80f), stroke)
                    drawLine(ink, Offset(size.width * 0.57f, size.height * 0.80f), Offset(size.width * 0.81f, size.height * 0.80f), stroke)
                }
            }
        }
    }
}
