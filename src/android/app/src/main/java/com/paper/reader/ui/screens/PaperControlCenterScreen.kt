package com.paper.reader.ui.screens

import android.app.NotificationManager
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.PaperTone
import com.paper.reader.system.SystemDisplayController.SystemControlState
import com.paper.reader.ui.components.PaperDiscreteSlider
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperSwitch
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun PaperControlCenterScreen(
    settings: PaperSettings,
    controlState: SystemControlState,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onToggleQuietHours: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenAirplaneSettings: () -> Unit,
    onMediaKey: (Int) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onUpdateSettings: ((PaperSettings) -> PaperSettings) -> Unit,
    onOpenHome: () -> Unit,
    onOpenAllSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val context = LocalContext.current
    var volumePct by remember { mutableIntStateOf(controlState.volumePercent) }
    var userEditedVolumeAt by remember { mutableStateOf(0L) }
    var dndExplainerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(controlState.volumePercent) {
        if (System.currentTimeMillis() - userEditedVolumeAt > 6_000L) {
            volumePct = controlState.volumePercent
        }
    }

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }
    val headerStamp = remember(now) {
        SimpleDateFormat("HH:mm · EEE d MMM", Locale.getDefault()).format(now)
    }

    fun handleQuietTap() {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (nm != null && !nm.isNotificationPolicyAccessGranted) {
            dndExplainerOpen = true
        } else {
            onToggleQuietHours()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = headerStamp,
                        style = PaperType.metricMono,
                        color = colors.onSurface
                    )
                    Text(
                        text = if (controlState.batteryPercent >= 0) {
                            "${controlState.batteryPercent}% battery · Control Menu"
                        } else {
                            "Control Menu"
                        },
                        style = PaperType.labelMd,
                        color = colors.onSurfaceVariant
                    )
                }
                PaperIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = "Close control center",
                    onClick = onClose
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Connectivity 2x2 + Audio Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlMiniTile(
                                icon = Icons.Outlined.AirplanemodeActive,
                                label = "Airplane",
                                active = controlState.airplaneMode,
                                onClick = onOpenAirplaneSettings,
                                modifier = Modifier.weight(1f)
                            )
                            ControlMiniTile(
                                icon = Icons.Outlined.Wifi,
                                label = "Wi-Fi",
                                active = controlState.wifiConnected,
                                onClick = onOpenInternetPanel,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ControlMiniTile(
                                icon = Icons.Outlined.Bluetooth,
                                label = "Bluetooth",
                                active = controlState.bluetoothEnabled,
                                onClick = onOpenBluetoothSettings,
                                modifier = Modifier.weight(1f)
                            )
                            ControlMiniTile(
                                icon = Icons.Outlined.NotificationsOff,
                                label = "Quiet",
                                active = controlState.quietHoursActive,
                                onClick = ::handleQuietTap,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Media Audio Card
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 136.dp)
                            .background(colors.surfaceLowest)
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(text = "Audio", style = PaperType.labelMd, color = colors.onSurfaceVariant)
                            Text(
                                text = if (controlState.musicActive) "Playing" else "Idle",
                                style = PaperType.titleMd,
                                color = colors.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PaperIconButton(
                                icon = Icons.Outlined.SkipPrevious,
                                contentDescription = "Previous track",
                                onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                                size = 48.dp,
                                modifier = Modifier.weight(1f)
                            )
                            PaperIconButton(
                                icon = if (controlState.musicActive) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (controlState.musicActive) "Pause audio" else "Play audio",
                                onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                                size = 48.dp,
                                modifier = Modifier.weight(1f)
                            )
                            PaperIconButton(
                                icon = Icons.Outlined.SkipNext,
                                contentDescription = "Next track",
                                onClick = { onMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) },
                                size = 48.dp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Master Paper Mode Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (settings.paperModeEnabled) colors.primary else colors.surfaceLowest)
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Paper Mode",
                            style = PaperType.titleMd,
                            color = if (settings.paperModeEnabled) colors.onPrimary else colors.onSurface
                        )
                        Text(
                            text = "${settings.paperTone.label} tone · ${settings.refreshStyle.label}",
                            style = PaperType.labelMd,
                            color = if (settings.paperModeEnabled) colors.onPrimary.copy(alpha = 0.85f) else colors.onSurfaceVariant
                        )
                    }
                    PaperSwitch(
                        checked = settings.paperModeEnabled,
                        label = "Paper Mode",
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.copy(paperModeEnabled = enabled) }
                        }
                    )
                }

                // Ultra Power Saver Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (settings.powerSaverEnabled) colors.primary else colors.surfaceLowest)
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Power Saver Mode",
                            style = PaperType.titleMd,
                            color = if (settings.powerSaverEnabled) colors.onPrimary else colors.onSurface
                        )
                        Text(
                            text = "4 essentials + ${settings.powerSaverAllowedPackages.size}/${PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS} allowed apps",
                            style = PaperType.labelMd,
                            color = if (settings.powerSaverEnabled) colors.onPrimary.copy(alpha = 0.85f) else colors.onSurfaceVariant
                        )
                    }
                    PaperSwitch(
                        checked = settings.powerSaverEnabled,
                        label = "Power Saver Mode",
                        onCheckedChange = { enabled ->
                            onUpdateSettings { it.withPowerSaverToggled(enabled) }
                        }
                    )
                }

                // Quick Paper Tone Strip (with contrast-safe selection indicator)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Paper tone", style = PaperType.labelLg, color = colors.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ToneChip(
                            label = "Cream",
                            bg = Color(0xFFF4F0E6),
                            fg = Color(0xFF1A1A1A),
                            selected = settings.paperTone == PaperTone.CREAM,
                            onClick = { onUpdateSettings { it.copy(paperTone = PaperTone.CREAM) } },
                            modifier = Modifier.weight(1f)
                        )
                        ToneChip(
                            label = "Grey",
                            bg = Color(0xFFE5E2E1),
                            fg = Color(0xFF1A1A1A),
                            selected = settings.paperTone == PaperTone.GREY,
                            onClick = { onUpdateSettings { it.copy(paperTone = PaperTone.GREY) } },
                            modifier = Modifier.weight(1f)
                        )
                        ToneChip(
                            label = "Night Ink",
                            bg = Color(0xFF1A1A1A),
                            fg = Color(0xFFF4F0E6),
                            selected = settings.paperTone == PaperTone.NIGHT_INK,
                            onClick = { onUpdateSettings { it.copy(paperTone = PaperTone.NIGHT_INK) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Brightness, Warmth & Volume Flat Sliders
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .background(colors.surfaceLowest)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ControlSliderRow(
                        label = "Brightness",
                        value = settings.brightnessPercent,
                        valueRange = 15f..100f,
                        onValueChange = { v -> onUpdateSettings { it.copy(brightnessPercent = v) } }
                    )
                    ControlSliderRow(
                        label = "Warmth",
                        value = settings.warmthPercent,
                        valueRange = 0f..100f,
                        onValueChange = { v -> onUpdateSettings { it.copy(warmthPercent = v) } }
                    )
                    ControlSliderRow(
                        label = "Volume",
                        value = volumePct,
                        valueRange = 0f..100f,
                        onValueChange = { v ->
                            userEditedVolumeAt = System.currentTimeMillis()
                            volumePct = v
                            onVolumeChange(v)
                        }
                    )
                }

                // Bottom 4 Hardware Action Tiles (Home, Quiet, Torch, Lock Screen)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ControlActionTile(
                        icon = Icons.Outlined.Home,
                        label = "Home",
                        active = false,
                        isToggle = false,
                        onClick = onOpenHome,
                        modifier = Modifier.weight(1f)
                    )
                    ControlActionTile(
                        icon = Icons.Outlined.NotificationsOff,
                        label = "Quiet",
                        active = controlState.quietHoursActive,
                        isToggle = true,
                        onClick = ::handleQuietTap,
                        modifier = Modifier.weight(1f)
                    )
                    ControlActionTile(
                        icon = if (torchOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                        label = "Torch",
                        active = torchOn,
                        isToggle = true,
                        onClick = onToggleTorch,
                        modifier = Modifier.weight(1f)
                    )
                    ControlActionTile(
                        icon = Icons.Outlined.Lock,
                        label = "Lock",
                        active = false,
                        isToggle = false,
                        onClick = onOpenLockScreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Footer with >= 48dp Touch Targets
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .paperClickable(role = Role.Button, onClick = onOpenDisplaySettings)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Display settings",
                        style = PaperType.labelLg,
                        color = colors.onSurfaceVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .paperClickable(role = Role.Button, onClick = onOpenAllSettings)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "All settings",
                        style = PaperType.labelLg,
                        color = colors.onSurface
                    )
                }
            }
        }

        // DND Access Explainer Modal
        if (dndExplainerOpen) {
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
                    Text(text = "Allow Do Not Disturb Access", style = PaperType.headlineSm, color = colors.onSurface)
                    Text(
                        text = "To toggle Quiet Hours from Paper Control Menu, grant Do Not Disturb access in Android Settings.",
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PaperSecondaryButton(
                            text = "Cancel",
                            onClick = { dndExplainerOpen = false },
                            modifier = Modifier.weight(1f)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            PaperPrimaryButton(
                                text = "Open Settings",
                                onClick = {
                                    dndExplainerOpen = false
                                    onToggleQuietHours()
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
private fun ControlMiniTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val stateText = if (active) "On" else "Off"
    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .background(if (active) colors.primary else colors.surfaceLowest)
            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
            .paperClickable(
                role = Role.Switch,
                contentDescription = "$label $stateText",
                onClick = onClick
            )
            .padding(8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.Start
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) colors.onPrimary else colors.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = stateText,
                style = PaperType.metricMono,
                color = if (active) colors.onPrimary else colors.onSurfaceVariant
            )
        }
        Text(
            text = label,
            style = PaperType.labelMd,
            color = if (active) colors.onPrimary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ControlActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    isToggle: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val stateSuffix = if (isToggle) (if (active) " On" else " Off") else ""
    Column(
        modifier = modifier
            .heightIn(min = 68.dp)
            .background(if (active) colors.primary else colors.surfaceLowest)
            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
            .paperClickable(
                role = if (isToggle) Role.Switch else Role.Button,
                contentDescription = "$label$stateSuffix",
                onClick = onClick
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) colors.onPrimary else colors.onSurface,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = if (isToggle) "$label · ${if (active) "On" else "Off"}" else label,
            style = PaperType.labelMd,
            color = if (active) colors.onPrimary else colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ToneChip(
    label: String,
    bg: Color,
    fg: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .background(bg)
            .border(if (selected) 2.dp else 1.dp, colors.outline, RoundedCornerShape(2.dp))
            .then(
                if (selected) Modifier.padding(2.dp).border(1.dp, fg, RoundedCornerShape(1.dp)) else Modifier
            )
            .paperClickable(
                role = Role.RadioButton,
                contentDescription = "$label tone${if (selected) " selected" else ""}",
                onClick = onClick
            )
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(14.dp).padding(end = 2.dp)
            )
        }
        Text(text = label, style = PaperType.labelLg, color = fg, maxLines = 1)
    }
}

@Composable
private fun ControlSliderRow(
    label: String,
    value: Int,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Int) -> Unit
) {
    val colors = LocalPaperColors.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = PaperType.labelLg, color = colors.onSurface)
            Text(text = "$value%", style = PaperType.metricMono, color = colors.onSurfaceVariant)
        }
        PaperDiscreteSlider(
            value = value.toFloat(),
            valueRange = valueRange,
            steps = 0,
            contentDescription = label,
            onValueChange = { onValueChange(it.roundToInt()) }
        )
    }
}
