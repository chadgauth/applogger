# AppLogger - LSPosed Development Tool

**Real-time app activity logger for reverse engineering and module development**

## Features

- 🔴 **Live Activity Logging** - Toggle logging on/off with floating overlay
- 🌐 **Network Traffic** - Captures HTTP/HTTPS requests and responses
- 🖱️ **UI Interactions** - Logs clicks, text input, and view interactions  
- 🔧 **Method Calls** - Hook and log method invocations
- 📤 **Export Logs** - Export detailed logs to Downloads folder
- 🎯 **Per-App** - Works on any app you hook with LSPosed

## What It Does

AppLogger adds a floating button to any hooked app. Tap it to start/stop logging:

- **Activity Lifecycle** - onCreate, onResume, onPause events
- **Network Requests** - URLs, methods, response codes, timing
- **UI Events** - Button clicks, text input, view IDs
- **Method Calls** - Class names, method names, arguments
- **File I/O** - Read/write operations (coming soon)
- **Intents** - Activity launches, broadcasts (coming soon)

Perfect for:
- Understanding how apps work internally
- Finding API endpoints for custom modules
- Identifying hooks for LSPosed modules
- Debugging your own hooks
- Learning Android development

## Installation

### Requirements
- Android 8.0+ (API 26+)
- LSPosed Framework
- Root access (APatch/KernelSU/Magisk)

### Steps

1. Build the APK (see Building below) or download from Releases
2. Install APK: `adb install app-release.apk`
3. Open LSPosed Manager
4. Enable AppLogger module
5. Select target apps to hook
6. Reboot or force stop target apps
7. Grant "Draw over other apps" permission when prompted
8. Launch target app - floating button appears

## Usage

### Basic Logging

1. Tap the green 📝 button to expand controls
2. Tap "Start Logging" - button turns red
3. Use the app normally
4. Tap "Stop Logging" when done
5. Tap "Export" to save logs to Downloads

### Log Format

```
[2026-02-21 15:30:45.123] [LIFECYCLE] [main]
Activity Created: com.example.app.MainActivity

[2026-02-21 15:30:45.456] [NETWORK] [OkHttp]
GET https://api.example.com/data [234ms]
  Response: {"status":"ok","data":[...]}

[2026-02-21 15:30:46.789] [UI] [main]
CLICK → Button#login_button [Login]

[2026-02-21 15:30:47.012] [METHOD] [main]
com.example.app.LoginManager.authenticate(username, password)
```

### Tips

- **Minimize noise**: Stop logging when not actively testing
- **Export regularly**: Logs are kept in memory only
- **Filter by category**: Search exported logs for NETWORK, UI, METHOD, etc.
- **Drag the button**: Long press and drag to reposition overlay

## Building

### Prerequisites

```bash
brew install gradle
# Or install Android Studio
```

### Build APK

```bash
cd applogger
gradle wrapper --gradle-version 8.2
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release-unsigned.apk`

### Sign APK (Optional)

```bash
# Generate keystore
keytool -genkey -v -keystore release.keystore -alias applogger -keyalg RSA -keysize 2048 -validity 10000

# Sign
jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 -keystore release.keystore app-release-unsigned.apk applogger

# Verify
jarsigner -verify -verbose -certs app-release-unsigned.apk
```

## Development

### Project Structure

```
app/src/main/java/com/chadgauth/applogger/
├── MainHook.java          # Entry point, hooks Application class
├── LogManager.java        # Manages log storage and export
├── LoggerOverlay.java     # Floating UI controls
├── NetworkLogger.java     # HTTP/OkHttp hooks
├── UILogger.java          # View/click/input hooks
└── MethodLogger.java      # Method invocation hooks
```

### Adding New Hooks

```java
// In MainHook.handleLoadPackage()
CustomLogger.hookCustomStuff(lpparam, logManager);

// Create CustomLogger.java
public class CustomLogger {
    public static void hookCustomStuff(XC_LoadPackage.LoadPackageParam lpparam, LogManager manager) {
        XposedHelpers.findAndHookMethod("com.example.TargetClass", lpparam.classLoader,
            "targetMethod", String.class, new XC_MethodHook() {
                @Override
                protected void beforeHookedMethod(MethodHookParam param) {
                    if (manager.isLogging()) {
                        manager.log("CUSTOM", "Hooked: " + param.args[0]);
                    }
                }
            });
    }
}
```

## Troubleshooting

**Overlay not showing:**
- Grant "Draw over other apps" permission in Settings
- Check LSPosed scope includes the target app
- Force stop and restart the target app

**No logs captured:**
- Tap "Start Logging" button (should turn red)
- Check logcat: `adb logcat -s AppLogger`
- Verify hooks aren't crashing the app

**Export failed:**
- Grant Storage permissions in Settings
- Check available storage space
- Logs export to: `/sdcard/Download/applogger_*.txt`

**App crashes:**
- Method hooking can be aggressive
- Check logcat for stack traces
- Disable MethodLogger hooks if needed

## Privacy & Safety

- **All data stays local** - logs are never uploaded
- **Memory only** - logs cleared on app restart
- **Export on demand** - user controls when/what to save
- **No telemetry** - zero network activity from module itself

⚠️ **Use responsibly**: Only log apps you own or have permission to analyze.

## Roadmap

- [ ] File I/O logging
- [ ] Intent/broadcast logging
- [ ] SQL query logging
- [ ] Shared preferences monitoring
- [ ] Custom hook profiles per app
- [ ] Real-time filter/search in overlay
- [ ] Auto-export threshold
- [ ] Dark mode overlay

## Credits

- Built with [LSPosed](https://github.com/LSPosed/LSPosed)
- Inspired by [EdXposed](https://github.com/ElderDrivers/EdXposed)
- Network hooks based on [OkHttp](https://github.com/square/okhttp)

## License

MIT License - do whatever you want with it.

---

**Made for Pixel 9a • Android 16 • APatch**

For issues or feature requests: [GitHub Issues](https://github.com/chadgauth/applogger/issues)
