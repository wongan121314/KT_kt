# MAJOR
- Renamed `ktClipboard()` to `KtClipboardManager` for clearer and more consistent naming.
- Renamed `ktNotification()` to `ktNotificationManager()` to better reflect its role as a notification management API.

# MINOR
- Added `setOnClickListener(pendingIntent)` to `KtNotificationManager`, allowing users to define an action when a notification is clicked.
- Added new Android system manager wrappers:
  - `ktBluetoothAdapter()` – Bluetooth adapter management.
  - `ktWifiManager()` – Wi-Fi state and information.
  - `ktAudioManager()` – audio streams, volume and audio modes.
  - `ktBatteryManager()` – battery information and status.
  - `ktSensorManager()` – device sensors and sensor listeners.
  - `ktLocationManager()` – location providers and location updates.
  - `ktActivityManager()` – application and system memory information.
  - `ktNotificationManager()` – notification creation and management.
  - `KtClipboardManager()` – clipboard content and operations.
  - `ktVibratorManager()` – device vibration hardware management.
  - `KtCameraManager()` – camera discovery and information.
- Added `KtCamera` for camera preview, photo capture and video recording.
- Added `ktTextureView()` and `ktSurfaceView()` for easier creation of camera preview surfaces.
- Added generic View layout dimension extensions:
  - `setLayHeight(height)` – sets a view's layout height.
  - `getLayHeight()` – retrieves the current layout height.
  - `setLayWidth(width)` – sets a view's layout width.
  - `getLayWidth()` – retrieves the current layout width.
- Added `ktTorch()` for independent flashlight control without opening a camera preview. This is separate from the camera flash functionality provided by `KtCamera`.

# UPDATE
- Enhanced `ktNotificationManager()` with additional notification capabilities:
  - `isForeground` – supports displaying notifications for foreground services.
  - `isHeadsUp` – enables heads-up notification requests.
  - `setCustomView()` – sets a custom collapsed notification layout.
  - `setExtraCustomView()` – sets a custom expanded notification layout.
  - `show()` – displays the configured notification.


# NOTE
    androidx.activity:activity-ktx:1.12.3
    androidx.constraintlayout:constraintlayout:2.2.2
    io.ktor:ktor-server-core:3.3.3
    io.ktor:ktor-server-cio:3.3.3
    io.ktor:ktor-client-cio:3.3.3
    io.ktor:ktor-client-core:3.3.3
---
# TODOS
    - ~~unify ktIntent and ktPendingIntent~~
    - update Docs to current version
    - add listeners from sensors e.g setOnTiltListerner etc 
    - add listeners to more classes like ktLocationManager,ktBatteryManager
    - ~~combine ktPending/intents in one file~~
    - ~~combine KtHttpServer and Client~~




"C:\Program Files\Microvirt\MEmu\adb.exe" devices
"C:\Program Files\Microvirt\MEmu\adb.exe" logcat -C
"C:\Program Files\Microvirt\MEmu\adb.exe" logcat -v time > "%USERPROFILE%\Desktop\ktcamera-crash.txt"