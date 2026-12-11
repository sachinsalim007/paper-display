package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.paper.reader.data.EssentialApps
import com.paper.reader.data.InstalledApp
import com.paper.reader.data.PaperSettings
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType

@Composable
fun PowerSaverAppPickerModal(
    installedApps: List<InstalledApp>,
    essentialApps: EssentialApps,
    selectedPackages: List<String>,
    onTogglePackage: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var searchQuery by rememberSaveable { mutableStateOf("") }

    BackHandler(onBack = onDismiss)

    val monochromeFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    }

    val eligibleApps = remember(installedApps, essentialApps) {
        installedApps.filterNot { it.packageName in essentialApps.essentialPackages }
    }

    val filtered = if (searchQuery.isBlank()) {
        eligibleApps
    } else {
        eligibleApps.filter { it.label.contains(searchQuery, ignoreCase = true) }
    }

    val limitReached = selectedPackages.size >= PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Allowed Apps (${selectedPackages.size}/${PaperSettings.MAX_POWER_SAVER_CUSTOM_APPS})",
                    style = PaperType.headlineSm,
                    color = colors.onSurface
                )
                Text(
                    text = "Phone, Messages, Camera, and Settings are always active.",
                    style = PaperType.bodyMd,
                    color = colors.onSurfaceVariant
                )
            }
            PaperIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "Close allowed apps picker",
                onClick = onDismiss
            )
        }

        PaperTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = "Search apps to allow...",
            contentDescription = "Search apps to allow in Power Saver"
        )

        if (selectedPackages.isNotEmpty()) {
            PaperSecondaryButton(
                text = "Clear selected (${selectedPackages.size})",
                onClick = onClearAll,
                modifier = Modifier.fillMaxWidth()
            )
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(filtered, key = { it.packageName }) { app ->
                val isSelected = app.packageName in selectedPackages
                val canToggle = isSelected || !limitReached
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .toggleable(
                            value = isSelected,
                            enabled = canToggle,
                            role = Role.Checkbox,
                            onValueChange = { onTogglePackage(app.packageName) }
                        )
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(colors.surfaceLowest)
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = app.iconBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = null,
                                colorFilter = monochromeFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Apps,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Text(
                        text = app.label,
                        style = PaperType.bodyMd,
                        color = if (canToggle) colors.onSurface else colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!isSelected && limitReached) {
                        Text(
                            text = "Max 6",
                            style = PaperType.metricMono,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .background(if (isSelected) colors.primary else colors.surface)
                                .border(1.dp, colors.outline, RoundedCornerShape(2.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            }
        }
    }
}
