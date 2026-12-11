package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.reader.data.BookItem
import com.paper.reader.data.EssentialApps
import com.paper.reader.data.InstalledApp
import com.paper.reader.data.InstalledAppsRepository
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.WeatherSnapshot
import com.paper.reader.system.SystemDisplayController.SystemControlState
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperModePill
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private sealed interface HomeTileAction {
    data class LaunchPackage(val app: InstalledApp) : HomeTileAction
    data object OpenBooks : HomeTileAction
    data object OpenMessages : HomeTileAction
    data object OpenNotes : HomeTileAction
    data object OpenCalendar : HomeTileAction
    data object OpenWeather : HomeTileAction
    data object OpenClock : HomeTileAction
    data object OpenSettings : HomeTileAction
    data object OpenAllApps : HomeTileAction
}

private data class HomeTileModel(
    val label: String,
    val fallbackIcon: ImageVector,
    val appIcon: InstalledApp? = null,
    val isDarkHeroTile: Boolean = false,
    val action: HomeTileAction
)

@Composable
fun PaperHomeScreen(
    settings: PaperSettings,
    controlState: SystemControlState,
    installedApps: List<InstalledApp>,
    essentialApps: EssentialApps,
    activeBook: BookItem,
    weatherSnapshot: WeatherSnapshot?,
    writeSecureSettingsGranted: Boolean,
    usageAccessGranted: Boolean,
    systemBatterySaverActive: Boolean,
    blockedNotice: String?,
    onDismissBlockedNotice: () -> Unit,
    onLaunchApp: (String) -> Boolean,
    onOpenBrowser: () -> Unit,
    onContinueReading: () -> Unit,
    onOpenBooks: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenClock: () -> Unit,
    onOpenLockScreen: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenSystemBatterySaver: () -> Unit,
    onTogglePowerSaverApp: (String) -> Unit,
    onClearPowerSaverApps: () -> Unit,
    onExitPowerSaver: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    var allAppsOpen by rememberSaveable { mutableStateOf(false) }
    var powerSaverPickerOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var launchFeedback by remember { mutableStateOf<String?>(null) }

    if (settings.powerSaverEnabled) {
        Box(modifier = modifier.fillMaxSize()) {
            PowerSaverHomeContent(
                settings = settings,
                controlState = controlState,
                installedApps = installedApps,
                essentialApps = essentialApps,
                usageAccessGranted = usageAccessGranted,
                systemBatterySaverActive = systemBatterySaverActive,
                blockedNotice = blockedNotice,
                onDismissBlockedNotice = onDismissBlockedNotice,
                onLaunchApp = onLaunchApp,
                onOpenSettings = onOpenSettings,
                onOpenUsageAccess = onOpenUsageAccess,
                onOpenSystemBatterySaver = onOpenSystemBatterySaver,
                onOpenAppPicker = { powerSaverPickerOpen = true },
                onExitPowerSaver = onExitPowerSaver
            )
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
        return
    }

    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    LaunchedEffect(launchFeedback) {
        if (launchFeedback != null) {
            delay(2_500L)
            launchFeedback = null
        }
    }

    val dateUpper = remember(now) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault())
            .format(now)
            .uppercase(Locale.getDefault())
    }

    val monochromeFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply { setToSaturation(0f) }
        )
    }

    val visibleApps = remember(installedApps, settings.pausedPackages) {
        installedApps.filterNot { it.packageName in settings.pausedPackages }
    }

    val gridTiles = remember(visibleApps) {
        buildEditorialHomeTiles(visibleApps)
    }

    val dockPhone = remember(visibleApps) {
        InstalledAppsRepository.findBestMatch(visibleApps, listOf("dialer", "phone", "contacts"))
    }
    val dockMail = remember(visibleApps) {
        InstalledAppsRepository.findBestMatch(visibleApps, listOf("gmail", "mail", "outlook"))
    }
    val dockCamera = remember(visibleApps) {
        InstalledAppsRepository.findBestMatch(visibleApps, listOf("camera"))
    }

    fun tryLaunch(pkg: String, label: String) {
        if (!onLaunchApp(pkg)) {
            launchFeedback = "Unable to open $label"
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Editorial Header: DATE + Lock button + • PAPER MODE + "Today"
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = dateUpper,
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .paperClickable(
                                    role = Role.Button,
                                    contentDescription = "Open Paper Lock Screen",
                                    onClick = onOpenLockScreen
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        PaperModePill(
                            paperModeEnabled = settings.paperModeEnabled,
                            onClick = onOpenControls
                        )
                    }
                }

                Text(
                    text = "Today",
                    style = PaperType.editorialHero,
                    color = colors.onSurface
                )
            }

            // Continue Reading Banner Card (Mini cover + title + progress + arrow)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceLowest)
                    .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                    .paperClickable(
                        role = Role.Button,
                        contentDescription = "Continue reading ${activeBook.title}",
                        onClick = onContinueReading
                    )
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniBookCoverThumb(title = activeBook.title)

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "CONTINUE READING",
                        style = PaperType.microUppercase,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = activeBook.title,
                        style = PaperType.editorialTitle,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeBook.chapterLabel} · ${activeBook.progressPercent}% read",
                        style = PaperType.labelMd,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = colors.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Clean 2x4 Editorial App Grid
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "Apps",
                        style = PaperType.headlineLgMobile,
                        color = colors.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .paperClickable(
                                role = Role.Button,
                                contentDescription = "Open all ${visibleApps.size} installed apps",
                                onClick = { allAppsOpen = true }
                            ),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Text(
                            text = "01 / 01 · ALL (${visibleApps.size})",
                            style = PaperType.microUppercase,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    gridTiles.chunked(4).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                HomeAppTile(
                                    tile = tile,
                                    weatherSnapshot = weatherSnapshot,
                                    monochromeFilter = monochromeFilter,
                                    onClick = {
                                        when (val action = tile.action) {
                                            is HomeTileAction.LaunchPackage -> tryLaunch(action.app.packageName, action.app.label)
                                            HomeTileAction.OpenBooks -> onOpenBooks()
                                            HomeTileAction.OpenMessages -> onOpenMessages()
                                            HomeTileAction.OpenNotes -> onOpenNotes()
                                            HomeTileAction.OpenCalendar -> onOpenCalendar()
                                            HomeTileAction.OpenWeather -> onOpenWeather()
                                            HomeTileAction.OpenClock -> onOpenClock()
                                            HomeTileAction.OpenSettings -> onOpenSettings()
                                            HomeTileAction.OpenAllApps -> allAppsOpen = true
                                        }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(4 - rowTiles.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Subtle Feedback or True Monochrome Tip
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (launchFeedback != null) {
                    Text(
                        text = launchFeedback ?: "",
                        style = PaperType.labelMd,
                        color = colors.onSurface,
                        modifier = Modifier
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLow)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                } else if (settings.paperModeEnabled && !writeSecureSettingsGranted) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .border(1.dp, colors.outlineVariant, RoundedCornerShape(2.dp))
                            .background(colors.surfaceLowest)
                            .paperClickable(
                                role = Role.Button,
                                onClick = onOpenDisplaySettings
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "External apps show color · Tap for True Monochrome",
                            style = PaperType.labelMd,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Bottom 4-Icon Monochrome Dock in Rounded Frame
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(12.dp))
                        .background(colors.surfaceLowest, RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DockIconButton(
                        icon = Icons.Outlined.Call,
                        app = dockPhone,
                        label = "Phone",
                        monochromeFilter = monochromeFilter,
                        onClick = {
                            if (dockPhone != null) tryLaunch(dockPhone.packageName, dockPhone.label) else allAppsOpen = true
                        }
                    )
                    DockIconButton(
                        icon = Icons.Outlined.Language,
                        app = null,
                        label = "Paper Browser",
                        monochromeFilter = monochromeFilter,
                        onClick = onOpenBrowser
                    )
                    DockIconButton(
                        icon = Icons.Outlined.MailOutline,
                        app = dockMail,
                        label = "Mail",
                        monochromeFilter = monochromeFilter,
                        onClick = {
                            if (dockMail != null) tryLaunch(dockMail.packageName, dockMail.label) else onOpenMessages()
                        }
                    )
                    DockIconButton(
                        icon = Icons.Outlined.PhotoCamera,
                        app = dockCamera,
                        label = "Camera",
                        monochromeFilter = monochromeFilter,
                        onClick = {
                            if (dockCamera != null) tryLaunch(dockCamera.packageName, dockCamera.label) else allAppsOpen = true
                        }
                    )
                }
            }
        }

        // All Apps & Search Drawer
        if (allAppsOpen) {
            BackHandler {
                allAppsOpen = false
                searchQuery = ""
            }

            val filtered = if (searchQuery.isBlank()) {
                visibleApps
            } else {
                visibleApps.filter { it.label.contains(searchQuery, ignoreCase = true) }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All Apps",
                        style = PaperType.editorialHero,
                        color = colors.onSurface
                    )
                    PaperIconButton(
                        icon = Icons.Outlined.Close,
                        contentDescription = "Close all apps",
                        onClick = {
                            allAppsOpen = false
                            searchQuery = ""
                        }
                    )
                }

                PaperTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Search installed apps...",
                    contentDescription = "Search installed apps"
                )

                val pausedCount = settings.pausedPackages.size
                if (pausedCount > 0) {
                    val noun = if (pausedCount == 1) "app" else "apps"
                    Text(
                        text = "$pausedCount distracting $noun hidden in Focus & App Limits.",
                        style = PaperType.labelMd,
                        color = colors.onSurfaceVariant
                    )
                }

                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                if (visibleApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = if (installedApps.isEmpty()) "Loading installed apps..." else "All apps are currently hidden in Focus & App Limits.",
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "No installed apps match \"$searchQuery\".",
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .paperClickable(role = Role.Button) {
                                        allAppsOpen = false
                                        tryLaunch(app.packageName, app.label)
                                    }
                                    .padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(colors.surfaceLowest)
                                        .border(1.dp, colors.outline, RoundedCornerShape(8.dp))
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
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniBookCoverThumb(title: String) {
    val colors = LocalPaperColors.current
    Column(
        modifier = Modifier
            .width(38.dp)
            .height(52.dp)
            .background(colors.surfaceLow)
            .border(1.dp, colors.outline, RoundedCornerShape(1.dp))
            .padding(4.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.take(12),
            style = PaperType.labelMd.copy(fontSize = 7.sp, lineHeight = 8.sp),
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Clip
        )
        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
        Text(
            text = "PAPER",
            style = PaperType.microUppercase.copy(fontSize = 6.sp, lineHeight = 7.sp),
            color = colors.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun HomeAppTile(
    tile: HomeTileModel,
    weatherSnapshot: WeatherSnapshot?,
    monochromeFilter: ColorFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val weatherSuffix = if (tile.action is HomeTileAction.OpenWeather && weatherSnapshot != null) {
        ", ${weatherSnapshot.currentTemp}° ${weatherSnapshot.conditionLabel}"
    } else {
        ""
    }
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .paperClickable(
                role = Role.Button,
                contentDescription = "${tile.label}$weatherSuffix",
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val bg = if (tile.isDarkHeroTile) colors.primary else colors.surfaceLowest
        val iconTint = if (tile.isDarkHeroTile) colors.onPrimary else colors.onSurface

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(bg, RoundedCornerShape(10.dp))
                .border(1.dp, colors.outline, RoundedCornerShape(10.dp))
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            if (tile.action is HomeTileAction.OpenWeather && weatherSnapshot != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    KindleWeatherGlyph(
                        iconType = weatherSnapshot.iconType,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "${weatherSnapshot.currentTemp}°",
                        style = PaperType.metricMono.copy(fontSize = 13.sp),
                        color = colors.onSurface,
                        maxLines = 1
                    )
                }
            } else {
                val bmp = tile.appIcon?.iconBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        colorFilter = monochromeFilter,
                        modifier = Modifier.fillMaxSize(0.76f)
                    )
                } else {
                    Icon(
                        imageVector = tile.fallbackIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.fillMaxSize(0.60f)
                    )
                }
            }
        }
        Text(
            text = tile.label,
            style = PaperType.labelMd,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    app: InstalledApp?,
    label: String,
    monochromeFilter: ColorFilter,
    onClick: () -> Unit
) {
    val colors = LocalPaperColors.current
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.surface, RoundedCornerShape(10.dp))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(10.dp))
            .paperClickable(role = Role.Button, contentDescription = label, onClick = onClick)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val bmp = app?.iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                colorFilter = monochromeFilter,
                modifier = Modifier.fillMaxSize(0.84f)
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

private fun buildEditorialHomeTiles(apps: List<InstalledApp>): List<HomeTileModel> {
    val usedPackages = mutableSetOf<String>()
    fun pickApp(keywords: List<String>): InstalledApp? {
        val found = apps.firstOrNull { app ->
            app.packageName !in usedPackages &&
                keywords.any { kw ->
                    app.packageName.contains(kw, ignoreCase = true) ||
                        app.label.contains(kw, ignoreCase = true)
                }
        }
        if (found != null) usedPackages.add(found.packageName)
        return found
    }

    fun pickOrNextRealApp(keywords: List<String>, fallbackIcon: ImageVector, fallbackTitle: String): HomeTileModel {
        val matched = pickApp(keywords) ?: apps.firstOrNull { it.packageName !in usedPackages }?.also {
            usedPackages.add(it.packageName)
        }
        return if (matched != null) {
            HomeTileModel(
                label = matched.label,
                fallbackIcon = fallbackIcon,
                appIcon = matched,
                action = HomeTileAction.LaunchPackage(matched)
            )
        } else {
            HomeTileModel(
                label = fallbackTitle,
                fallbackIcon = fallbackIcon,
                action = HomeTileAction.OpenAllApps
            )
        }
    }

    return listOf(
        HomeTileModel(
            label = "Paper",
            fallbackIcon = Icons.AutoMirrored.Outlined.MenuBook,
            isDarkHeroTile = true,
            action = HomeTileAction.OpenBooks
        ),
        HomeTileModel(
            label = "Messages",
            fallbackIcon = Icons.AutoMirrored.Outlined.Message,
            action = HomeTileAction.OpenMessages
        ),
        HomeTileModel(
            label = "Notes",
            fallbackIcon = Icons.Outlined.EditNote,
            action = HomeTileAction.OpenNotes
        ),
        HomeTileModel(
            label = "Calendar",
            fallbackIcon = Icons.Outlined.CalendarToday,
            action = HomeTileAction.OpenCalendar
        ),
        HomeTileModel(
            label = "Weather",
            fallbackIcon = Icons.Outlined.WbSunny,
            action = HomeTileAction.OpenWeather
        ),
        pickOrNextRealApp(listOf("photos", "gallery"), Icons.Outlined.PhotoLibrary, "Photos"),
        HomeTileModel(
            label = "Clock",
            fallbackIcon = Icons.Outlined.AccessTime,
            action = HomeTileAction.OpenClock
        ),
        HomeTileModel(
            label = "Settings",
            fallbackIcon = Icons.Outlined.Settings,
            action = HomeTileAction.OpenSettings
        )
    )
}
