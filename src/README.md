# Application Source (`src/`)

## Android App (`src/android/`)

Native Kotlin + Jetpack Compose implementation of **Paper — E-Ink Reading System** (`com.paper.reader`).

### Key Capabilities
- **System-Wide Paper Mode Overlay (`PaperOverlayService` + `PaperOverlayView`):** Draws a touch-transparent warm-paper tint (`Cream`, `Grey`, `Night Ink`), flicker-safe luminance attenuation, and tiled monochrome paper-grain dithering across all apps.
- **Quick Settings Tile (`PaperTileService`):** One-tap "Paper Mode" toggle from Android's Quick Settings shade.
- **Optional Hardware Monochrome Hook (`SystemDisplayController`):** When `WRITE_SECURE_SETTINGS` is granted via ADB (`adb shell pm grant com.paper.reader android.permission.WRITE_SECURE_SETTINGS`), Paper Mode also enables system-wide grayscale and 0ms animations.
- **Zero-Motion Paginated Reader & Library:** Implements all Stitch screens (`SetupWizard`, `Library`, `Reader`, `ReaderMenuOverlay`, `Notes`, `PaperProof`, and `PaperModeSettings`), native `.pdf` page rendering with paper-tone color mapping & pinch-to-zoom, `.txt`/`.md` import, and live `BatteryManager` telemetry.

### Build & Install
```powershell
$env:JAVA_HOME = "C:\Users\sachi\.jdks\jbr-21.0.11"
$env:ANDROID_HOME = "C:\Users\sachi\AppData\Local\Android\Sdk"
Set-Location "e:\AI-practiseWorkshop\Paper display\src\android"
& "C:\Users\sachi\.gradle\wrapper\dists\gradle-8.11.1-bin\bpt9gzteqjrbo1mjrsomdt32c\gradle-8.11.1\bin\gradle.bat" testDebugUnitTest assembleDebug --no-daemon
```

Install the built APK onto a connected Android phone (with USB Debugging enabled):
```powershell
adb install -r app\build\outputs\apk\debug\app-debug.apk
```
