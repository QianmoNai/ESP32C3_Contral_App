# ESP32C3_contral

ESP32C3_contral is an Android control panel for an ESP32-C3 BLE device. The app is named `叶菜处理机` and is designed for controlling a leafy vegetable cleaning and packaging machine from a phone or tablet.

## Features

- Scan for and connect to the target BLE device named `ESP-C3-ESPNOW`.
- Show connection, notification, and recent write status in the main dashboard.
- Send quick control commands for start, stop, restart, and self-check.
- Send custom payloads in UTF-8 text mode or raw hexadecimal mode.
- Request required Bluetooth permissions and prompt the user to enable Bluetooth.

## Tech Stack

- Kotlin
- Jetpack Compose
- Material 3
- Android Gradle Plugin 9.1.0
- Kotlin Compose plugin 2.2.10

## Requirements

- Android Studio with a recent Android SDK installation
- JDK 11 or newer
- Android device with BLE support
- Target ESP32-C3 BLE peripheral advertising as `ESP-C3-ESPNOW`

The app currently uses `minSdk = 36`, `targetSdk = 36`, and `compileSdk = 36.1`.

## Build

Open this repository in Android Studio and let Gradle sync the project.

You can also build from the command line:

```powershell
.\gradlew.bat assembleDebug
```

Install the debug APK from:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## BLE Protocol

The app looks for the following BLE service and characteristics:

| Item | UUID |
| --- | --- |
| Service | `01001050-4a72-65b0-8a45-10817a6bee24` |
| Status notification characteristic | `02001050-4a72-65b0-8a45-10817a6bee24` |
| Write characteristic | `03001050-4a72-65b0-8a45-10817a6bee24` |
| CCCD descriptor | `00002902-0000-1000-8000-00805f9b34fb` |

Quick command bytes:

| Action | Byte |
| --- | --- |
| Start | `A1` |
| Stop | `A2` |
| Restart | `A3` |
| Self-check | `A4` |

## Project Structure

```text
app/src/main/java/com/example/esp32c3_contral/
  MainActivity.kt             Compose UI and screen flow
  EspBleCentralManager.kt     BLE scanning, connection, notification, and write logic
  ui/theme/                   Compose theme files
```

## Notes

- `local.properties`, Gradle caches, IDE files, generated build outputs, ZIP archives, and the local Arduino project folder are intentionally ignored by Git.
- Bluetooth permissions are requested at runtime before scanning.
- Hex mode accepts values such as `01 02 FF`, `0102FF`, or `0x01 0x02 0xFF`.
