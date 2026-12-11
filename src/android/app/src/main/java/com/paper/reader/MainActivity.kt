package com.paper.reader

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.paper.reader.data.BookItem
import com.paper.reader.data.CalendarGridHelper
import com.paper.reader.data.ClockRepository
import com.paper.reader.data.EssentialApps
import com.paper.reader.data.InstalledApp
import com.paper.reader.data.InstalledAppsRepository
import com.paper.reader.data.PaperAlarm
import com.paper.reader.data.PaperCalendarEvent
import com.paper.reader.data.PaperMessageThread
import com.paper.reader.data.PaperNote
import com.paper.reader.data.PaperSettings
import com.paper.reader.data.PaperTone
import com.paper.reader.data.WeatherRepository
import com.paper.reader.data.WeatherSnapshot
import com.paper.reader.data.WorldClockCity
import com.paper.reader.system.PaperOverlayService
import com.paper.reader.system.PowerSaverGuardService
import com.paper.reader.system.SystemDisplayController
import com.paper.reader.ui.components.PaperBottomBar
import com.paper.reader.ui.components.PaperTab
import com.paper.reader.ui.screens.LibraryScreen
import com.paper.reader.ui.screens.NotesScreen
import com.paper.reader.ui.screens.PaperBrowserScreen
import com.paper.reader.ui.screens.PaperCalendarScreen
import com.paper.reader.ui.screens.PaperClockScreen
import com.paper.reader.ui.screens.PaperControlCenterScreen
import com.paper.reader.ui.screens.PaperHomeScreen
import com.paper.reader.ui.screens.PaperLockScreen
import com.paper.reader.ui.screens.PaperMessagesScreen
import com.paper.reader.ui.screens.PaperModeSettingsScreen
import com.paper.reader.ui.screens.PaperOsSettingsScreen
import com.paper.reader.ui.screens.PaperProofScreen
import com.paper.reader.ui.screens.PaperWeatherScreen
import com.paper.reader.ui.screens.ReaderScreen
import com.paper.reader.ui.screens.SetupWizardScreen
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var overlayPermissionGranted by mutableStateOf(false)
    private var writeSecureSettingsGranted by mutableStateOf(false)
    private var usageAccessGranted by mutableStateOf(false)
    private var locationPermissionGranted by mutableStateOf(false)
    private var calendarPermissionGranted by mutableStateOf(false)
    private var smsPermissionGranted by mutableStateOf(false)
    private var systemBatterySaverActive by mutableStateOf(false)
    private var blockedPackageFromGuard by mutableStateOf<String?>(null)
    private var torchOn by mutableStateOf(false)
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        refreshPermissionFlags()
        captureBlockedPackage(intent)

        val app = application as PaperApplication

        setContent {
            val settings by app.preferences.settings.collectAsState()
            val books by app.bookRepository.books.collectAsState()
            val notes by app.bookRepository.notes.collectAsState()
            val calendarEvents by app.calendarRepository.events.collectAsState()
            val messageThreads by app.messagesRepository.threads.collectAsState()
            val alarms by app.clockRepository.alarms.collectAsState()
            val activeBookId by app.bookRepository.activeBookId.collectAsState()
            val activeBook = books.firstOrNull { it.id == activeBookId } ?: books.first()

            var installedApps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
            val essentialApps = remember(installedApps) {
                InstalledAppsRepository.resolveEssentialApps(this@MainActivity, installedApps)
            }
            var controlState by remember {
                mutableStateOf(SystemDisplayController.readSystemControlState(this@MainActivity))
            }
            var weatherSnapshot by remember {
                mutableStateOf(app.weatherRepository.loadCachedWeather())
            }
            var isImporting by remember { mutableStateOf(false) }
            var importError by remember { mutableStateOf<String?>(null) }

            val blockedNotice = remember(blockedPackageFromGuard, installedApps) {
                blockedPackageFromGuard?.let { pkg ->
                    val label = installedApps.firstOrNull { it.packageName == pkg }?.label ?: pkg
                    "Restricted in Power Saver: $label"
                }
            }

            LaunchedEffect(resumeTick) {
                installedApps = InstalledAppsRepository.loadLaunchableApps(this@MainActivity)
                controlState = SystemDisplayController.readSystemControlState(this@MainActivity)
                if (calendarPermissionGranted) {
                    app.calendarRepository.syncDeviceCalendar()
                }
                if (smsPermissionGranted) {
                    app.messagesRepository.syncDeviceSms()
                }
            }

            LaunchedEffect(Unit) {
                while (true) {
                    delay(5_000L)
                    controlState = SystemDisplayController.readSystemControlState(this@MainActivity)
                }
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            val calendarPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                calendarPermissionGranted = granted
                if (granted) {
                    app.calendarRepository.syncDeviceCalendar()
                }
            }

            val smsPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                smsPermissionGranted = granted
                if (granted) {
                    app.messagesRepository.syncDeviceSms()
                }
            }

            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                locationPermissionGranted = granted
                if (granted) {
                    lifecycleScope.launch {
                        val deviceLoc = app.weatherRepository.resolveDeviceLocation()
                        if (deviceLoc != null) {
                            val (city, lat, lon) = deviceLoc
                            app.weatherRepository.fetchLiveWeather(
                                city = city,
                                lat = lat,
                                lon = lon,
                                useFahrenheit = app.weatherRepository.loadUseFahrenheit()
                            ).onSuccess { fresh ->
                                weatherSnapshot = fresh
                            }
                        }
                    }
                }
            }

            // Refresh live weather in background so Home tile & Weather screen stay dynamic
            LaunchedEffect(resumeTick, locationPermissionGranted) {
                val (savedCity, savedLat, savedLon) = app.weatherRepository.loadSavedLocation()
                val targetLoc = if (locationPermissionGranted && savedCity == "Dubai") {
                    app.weatherRepository.resolveDeviceLocation() ?: Triple(savedCity, savedLat, savedLon)
                } else {
                    Triple(savedCity, savedLat, savedLon)
                }
                app.weatherRepository.fetchLiveWeather(
                    city = targetLoc.first,
                    lat = targetLoc.second,
                    lon = targetLoc.third,
                    useFahrenheit = app.weatherRepository.loadUseFahrenheit()
                ).onSuccess { fresh ->
                    weatherSnapshot = fresh
                }
            }

            val homeLauncherRequest = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) {
                controlState = SystemDisplayController.readSystemControlState(this@MainActivity)
            }

            val activeThemeTone = if (settings.paperModeEnabled) settings.paperTone else PaperTone.CREAM

            // Sync Android status/navigation bar icon polarity for Cream/Grey vs Night Ink
            LaunchedEffect(activeThemeTone) {
                val controller = WindowInsetsControllerCompat(window, window.decorView)
                val useLightIcons = activeThemeTone == PaperTone.NIGHT_INK
                controller.isAppearanceLightStatusBars = !useLightIcons
                controller.isAppearanceLightNavigationBars = !useLightIcons
            }

            LaunchedEffect(
                settings.paperModeEnabled,
                settings.systemOverlayEnabled,
                settings.powerSaverEnabled,
                settings.paperTone,
                settings.ditheringStrength,
                settings.brightnessPercent,
                settings.warmthPercent
            ) {
                if ((settings.paperModeEnabled && settings.systemOverlayEnabled || settings.powerSaverEnabled) &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                SystemDisplayController.syncSystemMode(this@MainActivity, settings)
                SystemDisplayController.applyWindowRefreshPreference(this@MainActivity, settings)
                SystemDisplayController.applyWindowBrightness(this@MainActivity, settings.brightnessPercent)
            }

            // Measure real discharging session minutes and battery % drop while Paper Mode is active
            LaunchedEffect(settings.paperModeEnabled) {
                if (settings.paperModeEnabled) {
                    var lastSnap = SystemDisplayController.readBatterySnapshot(this@MainActivity)
                    while (true) {
                        delay(60_000L)
                        val currentSnap = SystemDisplayController.readBatterySnapshot(this@MainActivity)
                        val dropPct = if (!lastSnap.isCharging && !currentSnap.isCharging &&
                            lastSnap.levelPercent > 0 && currentSnap.levelPercent > 0 &&
                            lastSnap.levelPercent >= currentSnap.levelPercent
                        ) {
                            (lastSnap.levelPercent - currentSnap.levelPercent).toFloat()
                        } else {
                            0f
                        }
                        lastSnap = currentSnap
                        app.preferences.update {
                            it.copy(
                                totalPaperMinutes = it.totalPaperMinutes + 1,
                                totalMeasuredDropPct = it.totalMeasuredDropPct + dropPct
                            )
                        }
                    }
                }
            }

            val importLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    }
                    val displayName = resolveDisplayName(uri)
                    val mimeType = contentResolver.getType(uri)
                    isImporting = true
                    importError = null
                    lifecycleScope.launch {
                        val imported = app.bookRepository.importDocument(uri, displayName, mimeType)
                        isImporting = false
                        if (imported == null) {
                            importError = "Could not import \"${displayName ?: "file"}\". Supported formats: .pdf, .txt, .md."
                        }
                    }
                }
            }

            PaperTheme(tone = activeThemeTone) {
                PaperAppRoot(
                    settings = settings,
                    controlState = controlState,
                    installedApps = installedApps,
                    essentialApps = essentialApps,
                    torchOn = torchOn,
                    overlayPermissionGranted = overlayPermissionGranted,
                    writeSecureSettingsGranted = writeSecureSettingsGranted,
                    usageAccessGranted = usageAccessGranted,
                    locationPermissionGranted = locationPermissionGranted,
                    calendarPermissionGranted = calendarPermissionGranted,
                    smsPermissionGranted = smsPermissionGranted,
                    systemBatterySaverActive = systemBatterySaverActive,
                    weatherRepository = app.weatherRepository,
                    weatherSnapshot = weatherSnapshot,
                    onWeatherSnapshotUpdated = { weatherSnapshot = it },
                    onRequestLocationPermission = {
                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                    onRequestCalendarSync = {
                        if (calendarPermissionGranted) {
                            app.calendarRepository.syncDeviceCalendar()
                        } else {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        }
                    },
                    onRequestSmsSync = {
                        if (smsPermissionGranted) {
                            app.messagesRepository.syncDeviceSms()
                        } else {
                            smsPermissionLauncher.launch(Manifest.permission.READ_SMS)
                        }
                    },
                    blockedNotice = blockedNotice,
                    onDismissBlockedNotice = { blockedPackageFromGuard = null },
                    books = books,
                    activeBook = activeBook,
                    notes = notes,
                    calendarEvents = calendarEvents,
                    nextCalendarEvent = app.calendarRepository.nextUpcomingEvent(),
                    messageThreads = messageThreads,
                    alarms = alarms,
                    worldCities = app.clockRepository.worldCities,
                    isImporting = isImporting,
                    importError = importError,
                    onDismissImportError = { importError = null },
                    onLaunchApp = { pkg ->
                        InstalledAppsRepository.launchApp(this@MainActivity, pkg)
                    },
                    onToggleTorch = {
                        torchOn = SystemDisplayController.toggleFlashlight(this@MainActivity, torchOn)
                    },
                    onToggleQuietHours = {
                        SystemDisplayController.toggleQuietHours(this@MainActivity)
                        controlState = SystemDisplayController.readSystemControlState(this@MainActivity)
                    },
                    onOpenInternetPanel = { SystemDisplayController.openInternetPanel(this@MainActivity) },
                    onOpenBluetoothSettings = { SystemDisplayController.openBluetoothSettings(this@MainActivity) },
                    onOpenAirplaneSettings = { SystemDisplayController.openAirplaneSettings(this@MainActivity) },
                    onOpenNotifications = { SystemDisplayController.openNotificationSettings(this@MainActivity) },
                    onOpenSoundSettings = { SystemDisplayController.openSoundSettings(this@MainActivity) },
                    onMediaKey = { keyCode ->
                        SystemDisplayController.dispatchMediaKey(this@MainActivity, keyCode)
                        controlState = SystemDisplayController.readSystemControlState(this@MainActivity)
                    },
                    onVolumeChange = { pct ->
                        SystemDisplayController.setMediaVolumePercent(this@MainActivity, pct)
                        controlState = controlState.copy(volumePercent = pct)
                    },
                    onSetDefaultHome = {
                        homeLauncherRequest.launch(
                            SystemDisplayController.createSetHomeLauncherIntent(this@MainActivity)
                        )
                    },
                    onRestoreStockHome = {
                        SystemDisplayController.openHomeLauncherSettings(this@MainActivity)
                    },
                    onRequestOverlayPermission = {
                        SystemDisplayController.openOverlayPermissionSettings(this@MainActivity)
                    },
                    onPinQuickTile = { onResult ->
                        SystemDisplayController.requestAddQuickSettingsTile(this@MainActivity, onResult)
                    },
                    onOpenColorCorrection = {
                        SystemDisplayController.openColorCorrectionSettings(this@MainActivity)
                    },
                    onCopyAdbCommand = {
                        val cb = getSystemService(ClipboardManager::class.java)
                        cb?.setPrimaryClip(
                            ClipData.newPlainText(
                                "Paper ADB Command",
                                SystemDisplayController.ADB_MONOCHROME_COMMAND
                            )
                        )
                    },
                    onRestoreNormalDisplay = {
                        app.preferences.update {
                            it.withPowerSaverToggled(false)
                                .copy(paperModeEnabled = false, systemOverlayEnabled = false)
                        }
                        SystemDisplayController.forceRestoreNormalDisplay(this@MainActivity)
                    },
                    onOpenUsageAccess = { SystemDisplayController.openUsageAccessSettings(this@MainActivity) },
                    onOpenSystemBatterySaver = { SystemDisplayController.openBatterySaverSettings(this@MainActivity) },
                    onUpdateSettings = { transform ->
                        app.preferences.update(transform)
                    },
                    onSelectBook = { bookId ->
                        app.bookRepository.selectBook(bookId)
                    },
                    onJumpBookPage = { bookId, page ->
                        val targetBook = books.firstOrNull { it.id == bookId }
                        if (targetBook != null) {
                            app.bookRepository.selectBook(bookId)
                            app.bookRepository.updateBookProgress(bookId, page, targetBook.totalPages)
                        }
                    },
                    onUpdateBookProgress = { bookId, page, total ->
                        app.bookRepository.updateBookProgress(bookId, page, total)
                    },
                    onImportBook = {
                        importLauncher.launch(arrayOf("application/pdf", "text/plain", "text/markdown", "text/*"))
                    },
                    onDeleteBook = { bookId ->
                        app.bookRepository.deleteBook(bookId)
                    },
                    onSaveNote = { book, page, text ->
                        app.bookRepository.addNote(book, page, text)
                    },
                    onAddQuickNote = { title, body ->
                        app.bookRepository.addQuickNote(text = body, title = title)?.id
                    },
                    onUpdateNoteContent = { noteId, title, text, header ->
                        app.bookRepository.updateNoteContent(noteId, title, text, header)
                    },
                    onToggleChecklistItem = { noteId, itemId ->
                        app.bookRepository.toggleChecklistItem(noteId, itemId)
                    },
                    onAddChecklistItem = { noteId, text ->
                        app.bookRepository.addChecklistItem(noteId, text)
                    },
                    onShareNote = { text ->
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        }
                        runCatching {
                            startActivity(Intent.createChooser(sendIntent, "Share note"))
                        }
                    },
                    onAddCalendarEvent = { title, loc, dateIso, timeLabel ->
                        app.calendarRepository.addEvent(title, loc, dateIso, timeLabel)
                    },
                    onDeleteCalendarEvent = { eventId ->
                        app.calendarRepository.deleteEvent(eventId)
                    },
                    onMarkThreadRead = { threadId ->
                        app.messagesRepository.markThreadRead(threadId)
                    },
                    onToggleThreadArchive = { threadId ->
                        app.messagesRepository.toggleArchive(threadId)
                    },
                    onSendThreadReply = { threadId, text ->
                        app.messagesRepository.sendReply(threadId, text)
                    },
                    onStartNewThread = { recipient, text ->
                        app.messagesRepository.startNewThread(recipient, text)?.id
                    },
                    onLaunchSmsAppTo = { address, body ->
                        val uri = Uri.parse("smsto:${Uri.encode(address)}")
                        val smsIntent = Intent(Intent.ACTION_SENDTO, uri).apply {
                            if (body.isNotBlank()) putExtra("sms_body", body)
                        }
                        runCatching { startActivity(smsIntent) }
                    },
                    onToggleAlarm = { alarmId, enabled ->
                        app.clockRepository.toggleAlarm(alarmId, enabled)
                    },
                    onAddAlarm = { h, m, label, days ->
                        app.clockRepository.addAlarm(h, m, label, days)
                    },
                    onDeleteAlarm = { alarmId ->
                        app.clockRepository.deleteAlarm(alarmId)
                    },
                    onSyncAlarmToSystem = { alarm ->
                        app.clockRepository.launchSystemSetAlarm(alarm)
                    },
                    onSyncTimerToSystem = { seconds, label ->
                        app.clockRepository.launchSystemSetTimer(seconds, label)
                    },
                    onDeleteNote = { noteId ->
                        app.bookRepository.deleteNote(noteId)
                    },
                    readBatterySnapshot = {
                        SystemDisplayController.readBatterySnapshot(this@MainActivity)
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureBlockedPackage(intent)
    }

    override fun onResume() {
        super.onResume()
        PaperOverlayService.setAppInForeground(true)
        refreshPermissionFlags()
        resumeTick++
        val app = application as PaperApplication
        SystemDisplayController.syncSystemMode(this, app.preferences.settings.value)
    }

    override fun onPause() {
        PaperOverlayService.setAppInForeground(false)
        super.onPause()
    }

    private fun captureBlockedPackage(intent: Intent?) {
        val pkg = intent?.getStringExtra(PowerSaverGuardService.EXTRA_BLOCKED_PACKAGE)
        if (!pkg.isNullOrBlank()) {
            blockedPackageFromGuard = pkg
        }
    }

    private fun refreshPermissionFlags() {
        overlayPermissionGranted = SystemDisplayController.canDrawOverlays(this)
        writeSecureSettingsGranted = SystemDisplayController.hasWriteSecureSettings(this)
        usageAccessGranted = SystemDisplayController.hasUsageStatsPermission(this)
        locationPermissionGranted = checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        calendarPermissionGranted = checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
        smsPermissionGranted = checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED
        systemBatterySaverActive = SystemDisplayController.isSystemPowerSaveMode(this)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, null, null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) cursor.getString(idx) else null
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            cursor?.close()
        }
    }
}

private object Routes {
    const val WIZARD = "wizard"
    const val HOME = "home"
    const val CONTROL_CENTER = "control_center"
    const val OS_SETTINGS = "os_settings"
    const val DISPLAY_SETTINGS = "display_settings"
    const val LIBRARY = "library"
    const val NOTES = "notes"
    const val PROOF = "proof"
    const val READER = "reader"
    const val BROWSER = "browser"
    const val WEATHER = "weather"
    const val LOCK_SCREEN = "lock_screen"
    const val MESSAGES = "messages"
    const val CALENDAR = "calendar"
    const val CLOCK = "clock"
}

@Composable
private fun PaperAppRoot(
    settings: PaperSettings,
    controlState: SystemDisplayController.SystemControlState,
    installedApps: List<InstalledApp>,
    essentialApps: EssentialApps,
    torchOn: Boolean,
    overlayPermissionGranted: Boolean,
    writeSecureSettingsGranted: Boolean,
    usageAccessGranted: Boolean,
    locationPermissionGranted: Boolean,
    calendarPermissionGranted: Boolean,
    smsPermissionGranted: Boolean,
    systemBatterySaverActive: Boolean,
    weatherRepository: WeatherRepository,
    weatherSnapshot: WeatherSnapshot?,
    onWeatherSnapshotUpdated: (WeatherSnapshot) -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestCalendarSync: () -> Unit,
    onRequestSmsSync: () -> Unit,
    blockedNotice: String?,
    onDismissBlockedNotice: () -> Unit,
    books: List<BookItem>,
    activeBook: BookItem,
    notes: List<PaperNote>,
    calendarEvents: List<PaperCalendarEvent>,
    nextCalendarEvent: PaperCalendarEvent?,
    messageThreads: List<PaperMessageThread>,
    alarms: List<PaperAlarm>,
    worldCities: List<WorldClockCity>,
    isImporting: Boolean,
    importError: String?,
    onDismissImportError: () -> Unit,
    onLaunchApp: (String) -> Boolean,
    onToggleTorch: () -> Unit,
    onToggleQuietHours: () -> Unit,
    onOpenInternetPanel: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenAirplaneSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSoundSettings: () -> Unit,
    onMediaKey: (Int) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onSetDefaultHome: () -> Unit,
    onRestoreStockHome: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onPinQuickTile: ((Boolean) -> Unit) -> Unit,
    onOpenColorCorrection: () -> Unit,
    onCopyAdbCommand: () -> Unit,
    onRestoreNormalDisplay: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenSystemBatterySaver: () -> Unit,
    onUpdateSettings: ((PaperSettings) -> PaperSettings) -> Unit,
    onSelectBook: (String) -> Unit,
    onJumpBookPage: (String, Int) -> Unit,
    onUpdateBookProgress: (String, Int, Int) -> Unit,
    onImportBook: () -> Unit,
    onDeleteBook: (String) -> Unit,
    onSaveNote: (BookItem, Int, String) -> Unit,
    onAddQuickNote: (String, String) -> String?,
    onUpdateNoteContent: (String, String, String, String) -> Unit,
    onToggleChecklistItem: (String, String) -> Unit,
    onAddChecklistItem: (String, String) -> Unit,
    onShareNote: (String) -> Unit,
    onAddCalendarEvent: (String, String, String, String) -> Unit,
    onDeleteCalendarEvent: (String) -> Unit,
    onMarkThreadRead: (String) -> Unit,
    onToggleThreadArchive: (String) -> Unit,
    onSendThreadReply: (String, String) -> Unit,
    onStartNewThread: (String, String) -> String?,
    onLaunchSmsAppTo: (String, String) -> Unit,
    onToggleAlarm: (String, Boolean) -> Unit,
    onAddAlarm: (Int, Int, String, String) -> Unit,
    onDeleteAlarm: (String) -> Unit,
    onSyncAlarmToSystem: (PaperAlarm) -> Unit,
    onSyncTimerToSystem: (Int, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    readBatterySnapshot: () -> SystemDisplayController.BatterySnapshot
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val colors = LocalPaperColors.current

    val startRoute = remember {
        if (settings.onboardingCompleted) Routes.HOME else Routes.WIZARD
    }

    val showBottomBar = currentRoute in setOf(
        Routes.LIBRARY,
        Routes.NOTES,
        Routes.PROOF,
        Routes.OS_SETTINGS,
        Routes.DISPLAY_SETTINGS
    )

    val selectedTab = when (currentRoute) {
        Routes.LIBRARY -> PaperTab.LIBRARY
        Routes.NOTES -> PaperTab.NOTES
        Routes.PROOF -> PaperTab.PAPER_PROOF
        Routes.OS_SETTINGS, Routes.DISPLAY_SETTINGS -> PaperTab.SETTINGS
        else -> PaperTab.HOME
    }

    fun togglePaperMode() {
        onUpdateSettings { it.copy(paperModeEnabled = !it.paperModeEnabled) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .navigationBarsPadding()
    ) {
        NavHost(
            navController = navController,
            startDestination = startRoute,
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
            modifier = Modifier
                .weight(1f)
                .then(if (showBottomBar) Modifier.statusBarsPadding() else Modifier)
        ) {
            composable(Routes.WIZARD) {
                SetupWizardScreen(
                    overlayPermissionGranted = overlayPermissionGranted,
                    onRequestOverlayPermission = onRequestOverlayPermission,
                    onCompleteSetup = { enablePaper ->
                        onUpdateSettings {
                            it.copy(
                                onboardingCompleted = true,
                                paperModeEnabled = enablePaper
                            )
                        }
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.WIZARD) { inclusive = true }
                        }
                    }
                )
            }

            composable(Routes.HOME) {
                PaperHomeScreen(
                    settings = settings,
                    controlState = controlState,
                    installedApps = installedApps,
                    essentialApps = essentialApps,
                    activeBook = activeBook,
                    weatherSnapshot = weatherSnapshot,
                    writeSecureSettingsGranted = writeSecureSettingsGranted,
                    usageAccessGranted = usageAccessGranted,
                    systemBatterySaverActive = systemBatterySaverActive,
                    blockedNotice = blockedNotice,
                    onDismissBlockedNotice = onDismissBlockedNotice,
                    onLaunchApp = onLaunchApp,
                    onOpenBrowser = { navController.navigate(Routes.BROWSER) },
                    onContinueReading = {
                        onSelectBook(activeBook.id)
                        navController.navigate(Routes.READER)
                    },
                    onOpenBooks = { navController.navigate(Routes.LIBRARY) },
                    onOpenMessages = { navController.navigate(Routes.MESSAGES) },
                    onOpenNotes = { navController.navigate(Routes.NOTES) },
                    onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                    onOpenWeather = { navController.navigate(Routes.WEATHER) },
                    onOpenClock = { navController.navigate(Routes.CLOCK) },
                    onOpenLockScreen = { navController.navigate(Routes.LOCK_SCREEN) },
                    onOpenControls = { navController.navigate(Routes.CONTROL_CENTER) },
                    onOpenSettings = { navController.navigate(Routes.OS_SETTINGS) },
                    onOpenDisplaySettings = { navController.navigate(Routes.DISPLAY_SETTINGS) },
                    onOpenUsageAccess = onOpenUsageAccess,
                    onOpenSystemBatterySaver = onOpenSystemBatterySaver,
                    onTogglePowerSaverApp = { pkg ->
                        onUpdateSettings { it.withPowerSaverAppToggled(pkg) }
                    },
                    onClearPowerSaverApps = {
                        onUpdateSettings { it.copy(powerSaverAllowedPackages = emptyList()) }
                    },
                    onExitPowerSaver = {
                        onUpdateSettings { it.withPowerSaverToggled(false) }
                    }
                )
            }

            composable(Routes.BROWSER) {
                PaperBrowserScreen(
                    settings = settings,
                    onClose = { navController.popBackStack() }
                )
            }

            composable(Routes.WEATHER) {
                PaperWeatherScreen(
                    weatherRepository = weatherRepository,
                    cachedSnapshot = weatherSnapshot,
                    locationPermissionGranted = locationPermissionGranted,
                    onRequestLocationPermission = onRequestLocationPermission,
                    onSnapshotUpdated = onWeatherSnapshotUpdated,
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CLOCK) {
                val phoneClockApp = remember(installedApps) {
                    InstalledAppsRepository.findBestMatch(installedApps, listOf("clock", "deskclock"))
                }
                PaperClockScreen(
                    settings = settings,
                    alarms = alarms,
                    worldCities = worldCities,
                    onToggleAlarm = onToggleAlarm,
                    onAddAlarm = onAddAlarm,
                    onDeleteAlarm = onDeleteAlarm,
                    onSyncAlarmToSystem = onSyncAlarmToSystem,
                    onSyncTimerToSystem = onSyncTimerToSystem,
                    onOpenPhoneClockApp = {
                        if (phoneClockApp != null) onLaunchApp(phoneClockApp.packageName)
                    },
                    onOpenControls = { navController.navigate(Routes.CONTROL_CENTER) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.LOCK_SCREEN) {
                val cameraApp = remember(installedApps) {
                    InstalledAppsRepository.findBestMatch(installedApps, listOf("camera"))
                }
                PaperLockScreen(
                    settings = settings,
                    nextEvent = nextCalendarEvent,
                    torchOn = torchOn,
                    onToggleTorch = onToggleTorch,
                    onOpenCamera = {
                        if (cameraApp != null) onLaunchApp(cameraApp.packageName)
                    },
                    onOpenControls = { navController.navigate(Routes.CONTROL_CENTER) },
                    onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                    onUnlock = { navController.popBackStack() }
                )
            }

            composable(Routes.MESSAGES) {
                val stockMessagesApp = remember(installedApps) {
                    InstalledAppsRepository.findBestMatch(
                        installedApps,
                        listOf("messaging", "messages", "sms")
                    )
                }
                PaperMessagesScreen(
                    settings = settings,
                    threads = messageThreads,
                    smsPermissionGranted = smsPermissionGranted,
                    onRequestSmsSync = onRequestSmsSync,
                    onOpenStockMessages = {
                        if (stockMessagesApp != null) onLaunchApp(stockMessagesApp.packageName)
                    },
                    onMarkThreadRead = onMarkThreadRead,
                    onToggleArchive = onToggleThreadArchive,
                    onSendReply = onSendThreadReply,
                    onStartNewThread = onStartNewThread,
                    onLaunchSmsAppTo = onLaunchSmsAppTo,
                    onOpenControls = { navController.navigate(Routes.CONTROL_CENTER) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CALENDAR) {
                PaperCalendarScreen(
                    settings = settings,
                    events = calendarEvents,
                    calendarPermissionGranted = calendarPermissionGranted,
                    onRequestCalendarSync = onRequestCalendarSync,
                    onAddEvent = onAddCalendarEvent,
                    onDeleteEvent = onDeleteCalendarEvent,
                    onOpenControls = { navController.navigate(Routes.CONTROL_CENTER) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.CONTROL_CENTER) {
                PaperControlCenterScreen(
                    settings = settings,
                    controlState = controlState,
                    torchOn = torchOn,
                    onToggleTorch = onToggleTorch,
                    onToggleQuietHours = onToggleQuietHours,
                    onOpenInternetPanel = onOpenInternetPanel,
                    onOpenBluetoothSettings = onOpenBluetoothSettings,
                    onOpenAirplaneSettings = onOpenAirplaneSettings,
                    onMediaKey = onMediaKey,
                    onVolumeChange = onVolumeChange,
                    onUpdateSettings = onUpdateSettings,
                    onOpenHome = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    },
                    onOpenAllSettings = { navController.navigate(Routes.OS_SETTINGS) },
                    onOpenDisplaySettings = { navController.navigate(Routes.DISPLAY_SETTINGS) },
                    onOpenLockScreen = { navController.navigate(Routes.LOCK_SCREEN) },
                    onClose = { navController.popBackStack() }
                )
            }

            composable(Routes.OS_SETTINGS) {
                PaperOsSettingsScreen(
                    settings = settings,
                    controlState = controlState,
                    installedApps = installedApps,
                    essentialApps = essentialApps,
                    usageAccessGranted = usageAccessGranted,
                    systemBatterySaverActive = systemBatterySaverActive,
                    onBack = { navController.popBackStack() },
                    onTogglePaperMode = { togglePaperMode() },
                    onTogglePowerSaver = { enabled ->
                        onUpdateSettings { it.withPowerSaverToggled(enabled) }
                    },
                    onTogglePowerSaverApp = { pkg ->
                        onUpdateSettings { it.withPowerSaverAppToggled(pkg) }
                    },
                    onClearPowerSaverApps = {
                        onUpdateSettings { it.copy(powerSaverAllowedPackages = emptyList()) }
                    },
                    onOpenUsageAccess = onOpenUsageAccess,
                    onOpenSystemBatterySaver = onOpenSystemBatterySaver,
                    onOpenDisplaySettings = { navController.navigate(Routes.DISPLAY_SETTINGS) },
                    onOpenNotifications = onOpenNotifications,
                    onOpenSoundSettings = onOpenSoundSettings,
                    onOpenBatteryProof = { navController.navigate(Routes.PROOF) },
                    onOpenNetwork = onOpenInternetPanel,
                    onSetDefaultHome = onSetDefaultHome,
                    onRestoreStockHome = onRestoreStockHome,
                    onUpdatePausedApps = { nextPaused ->
                        onUpdateSettings { it.copy(pausedPackages = nextPaused) }
                    }
                )
            }

            composable(Routes.DISPLAY_SETTINGS) {
                PaperModeSettingsScreen(
                    settings = settings,
                    overlayPermissionGranted = overlayPermissionGranted,
                    writeSecureSettingsGranted = writeSecureSettingsGranted,
                    onRequestOverlayPermission = onRequestOverlayPermission,
                    onPinQuickTile = onPinQuickTile,
                    onOpenColorCorrection = onOpenColorCorrection,
                    onCopyAdbCommand = onCopyAdbCommand,
                    onRestoreNormalDisplay = onRestoreNormalDisplay,
                    onViewHomeScreen = {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                        }
                    },
                    onViewControlMenu = { navController.navigate(Routes.CONTROL_CENTER) },
                    onUpdateSettings = onUpdateSettings
                )
            }

            composable(Routes.LIBRARY) {
                LibraryScreen(
                    books = books,
                    activeBook = activeBook,
                    paperModeEnabled = settings.paperModeEnabled,
                    isImporting = isImporting,
                    importError = importError,
                    onDismissImportError = onDismissImportError,
                    onTogglePaperMode = { togglePaperMode() },
                    onOpenBook = { book ->
                        onSelectBook(book.id)
                        navController.navigate(Routes.READER)
                    },
                    onImportBook = onImportBook,
                    onDeleteBook = onDeleteBook
                )
            }

            composable(Routes.NOTES) {
                val installedNotesApp = remember(installedApps) {
                    InstalledAppsRepository.findBestMatch(
                        installedApps,
                        listOf(
                            "com.samsung.android.app.notes",
                            "com.google.android.keep",
                            "com.microsoft.office.onenote",
                            "notion.id",
                            "simplenote",
                            "colornote",
                            "notes",
                            "memo"
                        )
                    )
                }
                NotesScreen(
                    notes = notes,
                    paperModeEnabled = settings.paperModeEnabled,
                    onOpenControls = { navController.navigate(Routes.CONTROL_CENTER) },
                    installedNotesApp = installedNotesApp,
                    onOpenInstalledNotesApp = installedNotesApp?.let { app ->
                        { onLaunchApp(app.packageName) }
                    },
                    onShareNote = onShareNote,
                    onAddQuickNote = onAddQuickNote,
                    onUpdateNoteContent = onUpdateNoteContent,
                    onToggleChecklistItem = onToggleChecklistItem,
                    onAddChecklistItem = onAddChecklistItem,
                    onOpenNoteLocation = { bookId, page ->
                        if (books.any { it.id == bookId }) {
                            onJumpBookPage(bookId, page)
                            navController.navigate(Routes.READER)
                        }
                    },
                    onDeleteNote = onDeleteNote
                )
            }

            composable(Routes.PROOF) {
                var snapshot by remember { mutableStateOf(readBatterySnapshot()) }
                LaunchedEffect(Unit) {
                    while (true) {
                        snapshot = readBatterySnapshot()
                        delay(5_000L)
                    }
                }
                PaperProofScreen(
                    settings = settings,
                    batterySnapshot = snapshot
                )
            }

            composable(Routes.READER) {
                ReaderScreen(
                    book = activeBook,
                    settings = settings,
                    onUpdateSettings = onUpdateSettings,
                    onUpdateProgress = { page, total ->
                        onUpdateBookProgress(activeBook.id, page, total)
                    },
                    onSaveNote = { page, text ->
                        onSaveNote(activeBook, page, text)
                    },
                    onBackToLibrary = {
                        navController.popBackStack()
                    }
                )
            }
        }

        if (showBottomBar) {
            PaperBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    val target = when (tab) {
                        PaperTab.HOME -> Routes.HOME
                        PaperTab.LIBRARY -> Routes.LIBRARY
                        PaperTab.NOTES -> Routes.NOTES
                        PaperTab.PAPER_PROOF -> Routes.PROOF
                        PaperTab.SETTINGS -> Routes.OS_SETTINGS
                    }
                    if (target == Routes.HOME) {
                        navController.navigate(Routes.HOME) {
                            popUpTo(Routes.HOME) { inclusive = true }
                            launchSingleTop = true
                        }
                    } else if (currentRoute != target) {
                        navController.navigate(target) {
                            popUpTo(Routes.HOME) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            )
        }
    }
}
