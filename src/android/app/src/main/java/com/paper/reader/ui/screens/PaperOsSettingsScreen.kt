package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.EssentialApps
import com.paper.reader.data.InstalledApp
import com.paper.reader.data.PaperSettings
import com.paper.reader.system.SystemDisplayController.SystemControlState
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperPrimaryButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperSwitch
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

@Composable
fun PaperOsSettingsScreen(
    settings: PaperSettings,
    controlState: SystemControlState,
    installedApps: List<InstalledApp>,
    essentialApps: EssentialApps,
    usageAccessGranted: Boolean,
    systemBatterySaverActive: Boolean,
    onBack: () -> Unit,
    onTogglePaperMode: () -> Unit,
    onTogglePowerSaver: (Boolean) -> Unit,
    onTogglePowerSaverApp: (String) -> Unit,
    onClearPowerSaverApps: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenSystemBatterySaver: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onOpenBatteryProof: () -> Unit,
    onOpenNetwork: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onRestoreStockHome: () -> Unit,
    onUpdatePausedApps: (Set<String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var focusPickerOpen by rememberSaveable { mutableStateOf(false) }
    var powerSaverPickerOpen by rememberSaveable { mutableStateOf(false) }
    var focusSearchQuery by rememberSaveable { mutableStateOf("") }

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
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PaperIconButton(
                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "SYSTEM PREFERENCES",
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = "Settings",
                        style = PaperType.editorialHero,
                        color = colors.onSurface
                    )
                }
            }
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Paper OS Status Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .background(colors.surfaceLowest)
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(text = "Paper OS", style = PaperType.headlineSm, color = colors.onSurface)
                        Text(
                            text = if (settings.paperModeEnabled) {
                                "Paper Mode is enabled across your phone"
                            } else {
                                "Paper Mode is disabled"
                            },
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                    PaperSecondaryButton(
                        text = if (settings.paperModeEnabled) "Disable" else "Enable",
                        onClick = onTogglePaperMode
                    )
                }

                // Default Home Launcher Setup Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .background(colors.surfaceLowest)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(text = "Paper Home Screen", style = PaperType.titleMd, color = colors.onSurface)
                    Text(
                        text = if (controlState.isDefaultHome) {
                            "Paper is set as your default phone Home launcher."
                        } else {
                            "Set Paper as your phone's Home app so pressing Home opens the monochrome launcher instead of your stock icons."
                        },
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    if (!controlState.isDefaultHome) {
                        PaperPrimaryButton(
                            text = "Set as Paper Home Screen",
                            onClick = onSetDefaultHome
                        )
                    } else {
                        PaperSecondaryButton(
                            text = "Switch Back to Stock Home",
                            onClick = onRestoreStockHome,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Experience Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Experience", style = PaperType.labelLg, color = colors.onSurfaceVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLowest)
                    ) {
                        SettingsNavRow(
                            title = "Display & Paper Mode",
                            subtitle = "${settings.paperTone.label} tone · ${settings.refreshStyle.label}",
                            onClick = onOpenDisplaySettings
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        SettingsNavRow(
                            title = "App Notifications",
                            subtitle = "Manage Paper notification & status",
                            onClick = onOpenNotifications
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        SettingsNavRow(
                            title = "Sound & Do Not Disturb",
                            subtitle = "Open Android sound & vibration controls",
                            onClick = onOpenSoundSettings
                        )
                    }
                }

                // System & Power Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "System & Power", style = PaperType.labelLg, color = colors.onSurfaceVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLowest)
                    ) {
                        val proofSub = if (settings.totalPaperMinutes > 0) {
                            "${settings.totalPaperMinutes} min tracked · View power telemetry"
                        } else {
                            "View live battery & reading telemetry"
                        }
                        SettingsNavRow(
                            title = "Battery & Paper Proof",
                            subtitle = proofSub,
                            onClick = onOpenBatteryProof
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        SettingsNavRow(
                            title = "Network & Connections",
                            subtitle = "Wi-Fi ${if (controlState.wifiConnected) "On" else "Off"} · Bluetooth ${if (controlState.bluetoothEnabled) "On" else "Off"}",
                            onClick = onOpenNetwork
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        val hiddenCount = settings.pausedPackages.size
                        val hiddenNoun = if (hiddenCount == 1) "app" else "apps"
                        SettingsNavRow(
                            title = "Focus & App Limits",
                            subtitle = "$hiddenCount distracting $hiddenNoun hidden from Paper Home",
                            onClick = { focusPickerOpen = true }
                        )
                    }
                }

                // Ultra Power Saver Section
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Power Saver Mode", style = PaperType.labelLg, color = colors.onSurfaceVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLowest)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(text = "Ultra Power Saver", style = PaperType.titleMd, color = colors.onSurface)
                                Text(
                                    text = "Switches to Night Ink and restricts phone to Phone, Messages, Camera, Settings + ${settings.powerSaverAllowedPackages.size}/${PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS} apps.",
                                    style = PaperType.bodyMd,
                                    color = colors.onSurfaceVariant
                                )
                            }
                            PaperSwitch(
                                checked = settings.powerSaverEnabled,
                                label = "Ultra Power Saver",
                                onCheckedChange = onTogglePowerSaver
                            )
                        }

                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                        PaperSecondaryButton(
                            text = "Select allowed apps (${settings.powerSaverAllowedPackages.size}/${PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS})",
                            onClick = { powerSaverPickerOpen = true },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PaperSecondaryButton(
                                text = if (usageAccessGranted) "Usage Guard: On" else "Allow App Guard",
                                onClick = onOpenUsageAccess,
                                modifier = Modifier.weight(1f)
                            )
                            PaperSecondaryButton(
                                text = if (systemBatterySaverActive) "OS Saver: On" else "OS Battery Saver",
                                onClick = onOpenSystemBatterySaver,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Focus & App Limits Picker
        if (focusPickerOpen) {
            BackHandler {
                focusPickerOpen = false
                focusSearchQuery = ""
            }

            val filteredApps = if (focusSearchQuery.isBlank()) {
                installedApps
            } else {
                installedApps.filter { it.label.contains(focusSearchQuery, ignoreCase = true) }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Focus & App Limits", style = PaperType.headlineSm, color = colors.onSurface)
                        Text(
                            text = "Hide selected apps from Paper Home & All Apps",
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                    PaperIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close focus picker",
                        onClick = {
                            focusPickerOpen = false
                            focusSearchQuery = ""
                        }
                    )
                }

                PaperTextField(
                    value = focusSearchQuery,
                    onValueChange = { focusSearchQuery = it },
                    placeholder = "Filter apps...",
                    contentDescription = "Filter installed apps"
                )

                if (settings.pausedPackages.isNotEmpty()) {
                    PaperSecondaryButton(
                        text = "Unhide all (${settings.pausedPackages.size})",
                        onClick = { onUpdatePausedApps(emptySet()) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        val isPaused = app.packageName in settings.pausedPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .toggleable(
                                    value = isPaused,
                                    role = Role.Checkbox,
                                    onValueChange = { checked ->
                                        val next = if (checked) {
                                            settings.pausedPackages + app.packageName
                                        } else {
                                            settings.pausedPackages - app.packageName
                                        }
                                        onUpdatePausedApps(next)
                                    }
                                )
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = app.label,
                                style = PaperType.bodyMd,
                                color = if (isPaused) colors.onSurfaceVariant else colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .background(if (isPaused) colors.primary else colors.surface)
                                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isPaused) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = colors.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                    }
                }
            }
        }

        if (powerSaverPickerOpen) {
            PowerSaverAppPickerModal(
                installedApps = installedApps,
                essentialApps = essentialApps,
                selectedPackages = settings.powerSaverAllowedPackages,
                onTogglePackage = onTogglePowerSaverApp,
                onClearAll = onClearPowerSaverApps,
                onDismiss = { powerSaverPickerOpen = false }
            )
        }
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalPaperColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 60.dp)
            .paperClickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = PaperType.titleMd, color = colors.onSurface)
            Text(text = subtitle, style = PaperType.bodyMd, color = colors.onSurfaceVariant)
        }
        Icon(
            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}
