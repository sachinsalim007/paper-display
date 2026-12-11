package com.paper.reader.ui.screens

import android.content.Intent
import android.provider.MediaStore
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.EssentialApps
import com.paper.reader.data.InstalledApp
import com.paper.reader.data.InstalledAppsRepository
import com.paper.reader.data.PaperSettings
import com.paper.reader.system.SystemDisplayController.SystemControlState
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

@Composable
fun PowerSaverHomeContent(
    settings: PaperSettings,
    controlState: SystemControlState,
    installedApps: List<InstalledApp>,
    essentialApps: EssentialApps,
    usageAccessGranted: Boolean,
    systemBatterySaverActive: Boolean,
    blockedNotice: String?,
    onDismissBlockedNotice: () -> Unit,
    onLaunchApp: (String) -> Boolean,
    onOpenSettings: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenSystemBatterySaver: () -> Unit,
    onOpenAppPicker: () -> Unit,
    onExitPowerSaver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val context = LocalContext.current

    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val allowedApps = remember(installedApps, settings.powerSaverAllowedPackages) {
        settings.powerSaverAllowedPackages.mapNotNull { pkg ->
            installedApps.firstOrNull { it.packageName == pkg }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Header: Power Saver Title + Battery % + Exit
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Power Saver",
                        style = PaperType.headlineLgMobile,
                        color = colors.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BatteryStd,
                            contentDescription = null,
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${if (controlState.batteryPercent >= 0) "${controlState.batteryPercent}% · " else ""}${allowedApps.size}/${PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS} extra apps",
                            style = PaperType.metricMono,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                PaperSecondaryButton(
                    text = "Exit",
                    onClick = onExitPowerSaver
                )
            }
            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

            if (blockedNotice != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .background(colors.surfaceLowest)
                        .paperClickable(role = Role.Button, onClick = onDismissBlockedNotice)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = blockedNotice,
                        style = PaperType.bodyMd,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "OK",
                        style = PaperType.metricMono,
                        color = colors.onSurfaceVariant
                    )
                }
            }
        }

        // Core Section 1: 4 Always-Available Essentials (Phone, Messages, Camera, Settings)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Essential apps",
                style = PaperType.labelLg,
                color = colors.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PowerSaverTile(
                    label = "Phone",
                    fallbackIcon = Icons.Outlined.Call,
                    app = essentialApps.phone,
                    monochromeFilter = monochromeFilter,
                    onClick = {
                        InstalledAppsRepository.launchEssential(
                            context,
                            essentialApps.phone,
                            Intent.ACTION_DIAL
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                PowerSaverTile(
                    label = "Messages",
                    fallbackIcon = Icons.AutoMirrored.Outlined.Message,
                    app = essentialApps.messages,
                    monochromeFilter = monochromeFilter,
                    onClick = {
                        val pkg = essentialApps.messages?.packageName
                        if (pkg != null) onLaunchApp(pkg)
                    },
                    modifier = Modifier.weight(1f)
                )
                PowerSaverTile(
                    label = "Camera",
                    fallbackIcon = Icons.Outlined.CameraAlt,
                    app = essentialApps.camera,
                    monochromeFilter = monochromeFilter,
                    onClick = {
                        InstalledAppsRepository.launchEssential(
                            context,
                            essentialApps.camera,
                            MediaStore.ACTION_IMAGE_CAPTURE
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                PowerSaverTile(
                    label = "Settings",
                    fallbackIcon = Icons.Outlined.Settings,
                    app = null,
                    monochromeFilter = monochromeFilter,
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Core Section 2: Up to 6 User-Selected Allowed Apps (2 rows x 3 cols)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Allowed apps (${allowedApps.size}/${PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS})",
                    style = PaperType.labelLg,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = "Edit",
                    style = PaperType.labelLg,
                    color = colors.onSurface,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .paperClickable(role = Role.Button, onClick = onOpenAppPicker)
                        .padding(horizontal = 8.dp, vertical = 14.dp)
                )
            }

            val slots = (0 until PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS).map { idx ->
                allowedApps.getOrNull(idx)
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                slots.chunked(3).forEach { rowSlots ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowSlots.forEach { app ->
                            if (app != null) {
                                PowerSaverTile(
                                    label = app.label,
                                    fallbackIcon = Icons.Outlined.Apps,
                                    app = app,
                                    monochromeFilter = monochromeFilter,
                                    onClick = { onLaunchApp(app.packageName) },
                                    modifier = Modifier.weight(1f)
                                )
                            } else {
                                EmptyAllowedSlotTile(
                                    onClick = onOpenAppPicker,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // OS-level Enforcement & Battery Saver Status Strip
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!usageAccessGranted) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .background(colors.surfaceLowest)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Grant Usage Access to block unapproved apps",
                        style = PaperType.bodyMd,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    PaperSecondaryButton(
                        text = "Allow",
                        onClick = onOpenUsageAccess
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                    .background(colors.surfaceLowest)
                    .paperClickable(role = Role.Button, onClick = onOpenSystemBatterySaver)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Android Battery Saver",
                    style = PaperType.bodyMd,
                    color = colors.onSurface
                )
                Text(
                    text = if (systemBatterySaverActive) "Active" else "Off · Open",
                    style = PaperType.metricMono,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PowerSaverTile(
    label: String,
    fallbackIcon: ImageVector,
    app: InstalledApp?,
    monochromeFilter: ColorFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier.paperClickable(
            role = Role.Button,
            contentDescription = label,
            onClick = onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
                .background(colors.surfaceLowest)
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            val bmp = app?.iconBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    colorFilter = monochromeFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(
                    imageVector = fallbackIcon,
                    contentDescription = null,
                    tint = colors.onSurface,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Text(
            text = label,
            style = PaperType.labelMd,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EmptyAllowedSlotTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Column(
        modifier = modifier.paperClickable(
            role = Role.Button,
            contentDescription = "Add allowed app",
            onClick = onClick
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
                .background(colors.surface)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = "Add app",
            style = PaperType.labelMd,
            color = colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}
