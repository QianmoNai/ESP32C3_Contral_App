**English** | [简体中文](README.zh-CN.md)

> This file is the GitHub landing page. The same overview in Chinese is [README.zh-CN.md](README.zh-CN.md).

# ESP32C3_Contral_App

`ESP32C3_contral` is an Android BLE control panel. The launcher name is `叶菜处理机`. It is used from a phone or tablet to operate a leafy-vegetable cleaning and packaging machine.

The GitHub repository is `ESP32C3_Contral_App`. The spelling **Contral** is the name used in the repository, the Gradle project `ESP32C3_contral`, and the application id `com.example.esp32c3_contral`. The home screen title is `叶菜洁净化处理包装机控制面板`. In-app labels are Chinese.

## Features

- Scan for and connect to the BLE peripheral named `ESP-C3-ESPNOW`. An advertisement that includes the service UUID below is also accepted.
- Show connection state, the latest notification, and the latest write result on the home screen.
- Four shortcut controls: start, stop, restart, and self-check.
- Send a manual UTF-8 text payload from the settings screen.
- Send raw hexadecimal bytes from the settings screen.
- Request Bluetooth permissions and prompt to turn Bluetooth on. Those prompts are buttons; the app does not open them by itself at launch.

## Tech stack

- Kotlin
- Jetpack Compose
- Material 3
- Android Gradle Plugin 9.1.0
- Kotlin Compose plugin 2.2.10
- Gradle 9.3.1 (wrapper)

## Requirements

- Android Studio
- JDK 11 or newer (the app module compiles as Java 11)
- An Android device with BLE. `minSdk` is 36, so older Android releases cannot install this app
- An ESP32-C3 BLE peripheral advertising the name `ESP-C3-ESPNOW` or the service UUID below

Current project settings:

| Setting | Value |
| --- | --- |
| `applicationId` | `com.example.esp32c3_contral` |
| `versionName` | `1.0` |
| `versionCode` | `1` |
| `minSdk` | 36 |
| `targetSdk` | 36 |
| `compileSdk` | 36.1 |

On devices that can install the app, the runtime permissions are `BLUETOOTH_SCAN` and `BLUETOOTH_CONNECT`. The manifest requires the `android.hardware.bluetooth_le` feature. The app does not ask for a pairing passkey.

## Build

Open this repository in Android Studio, wait for Gradle sync, and run the app.

From a command line, at the repository root:

Windows:

```powershell
.\gradlew.bat assembleDebug
```

Linux or macOS:

```bash
./gradlew assembleDebug
```

The debug APK is written to:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## BLE protocol

The app is a BLE central. It looks for this service and these characteristics:

| Item | UUID |
| --- | --- |
| Service | `01001050-4a72-65b0-8a45-10817a6bee24` |
| Status notification characteristic | `02001050-4a72-65b0-8a45-10817a6bee24` |
| Write characteristic | `03001050-4a72-65b0-8a45-10817a6bee24` |
| CCCD descriptor | `00002902-0000-1000-8000-00805f9b34fb` |

After the service is found, the app enables notifications by writing the CCCD. Shortcut buttons and manual send stay disabled until that write succeeds and the home or settings status says the device is ready. Payloads are written with Write Without Response. Notification bytes are shown as UTF-8 text. This repository does not define a fixed status-string format; the app displays the text the peripheral sends.

Quick commands are a single byte:

| Action | Byte | In-app label |
| --- | --- | --- |
| Start | `A1` | 启动 |
| Stop | `A2` | 停止 |
| Restart | `A3` | 重启 |
| Self-check | `A4` | 自检 |

## Screens

**Home (`主页`)** shows a status badge, the machine title, the device label (`name (address)`), connection state, notification text, the last write, and the system message. It has `扫描并连接` and `断开连接`, plus the four command buttons.

**Settings (`设置`)** repeats permission, Bluetooth, and connection controls, and adds manual send. Text mode is the default. The input starts as `hello`. Text is encoded as UTF-8, so the character `1` is the byte `0x31`, not the value 1. Hex mode sends the raw bytes.

## Project structure

```text
app/src/main/java/com/example/esp32c3_contral/
  MainActivity.kt             Compose UI and screen flow
  EspBleCentralManager.kt     BLE scan, connect, notify, and write
  ui/theme/                   Compose theme files
```

## How to use

1. Open the app and grant the Bluetooth permissions with `申请权限`.
2. Turn Bluetooth on if it is off. The screen offers `开启蓝牙` until the adapter is enabled.
3. Tap `扫描并连接`. The app looks for a device named `ESP-C3-ESPNOW`, or for the service UUID above.
4. When notifications are on and the app reports that it can send, use the home shortcut buttons.
5. For debugging, open `设置` and send text or hexadecimal data.

## Notes

- `local.properties`, Gradle caches, IDE files, build outputs, ZIP archives, and a local `arduino project` directory are gitignored. They are not part of this repository.
- Hex input accepts `01 02 FF`, `0102FF`, `0x01 0x02 0xFF`, and comma-separated values such as `01,02,FF`. Spaces, commas, and `0x` prefixes are removed. What remains must be an even number of hexadecimal digits and at least one byte. Blank text is rejected in text mode.
- If the scan finds nothing, confirm the ESP32-C3 is advertising the target name or the target service UUID.

---

[English](README.md) · [简体中文](README.zh-CN.md)
