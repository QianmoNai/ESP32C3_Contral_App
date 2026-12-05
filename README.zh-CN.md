[English](README.md) | **简体中文**

> [README.md](README.md) 是 GitHub 默认首页。本文件是完整的中文总览。

# ESP32C3_Contral_App

`ESP32C3_contral` 是一个用于连接 ESP32-C3 BLE 设备的 Android 控制面板应用。应用名称为 `叶菜处理机`，主要用于通过手机或平板控制叶菜洁净化处理包装机。

GitHub 仓库名是 `ESP32C3_Contral_App`。拼写 **Contral** 与 Gradle 工程名 `ESP32C3_contral`、应用 id `com.example.esp32c3_contral` 一致。应用内主页标题为 `叶菜洁净化处理包装机控制面板`，界面文案为中文。

## 功能特点

- 扫描并连接目标 BLE 设备 `ESP-C3-ESPNOW`。广播中包含下方服务 UUID 的设备也会被接受。
- 在主页显示连接状态、通知回传和最近一次写入结果。
- 提供启动、停止、重启、自检四个快捷控制按钮。
- 支持在设置页手动发送 UTF-8 文本数据。
- 支持在设置页手动发送原始十六进制字节数据。
- 提供蓝牙权限申请和蓝牙开启提示。这些操作需要点按按钮，应用启动时不会自行弹出。

## 技术栈

- Kotlin
- Jetpack Compose
- Material 3
- Android Gradle Plugin 9.1.0
- Kotlin Compose plugin 2.2.10
- Gradle 9.3.1（Wrapper）

## 环境要求

- Android Studio
- JDK 11 或更高版本（应用模块按 Java 11 编译）
- 支持 BLE 的 Android 设备。`minSdk` 为 36，更低版本的系统无法安装本应用
- 广播名称为 `ESP-C3-ESPNOW`，或广播下方服务 UUID 的 ESP32-C3 BLE 外设

当前项目配置：

| 配置项 | 版本 |
| --- | --- |
| `applicationId` | `com.example.esp32c3_contral` |
| `versionName` | `1.0` |
| `versionCode` | `1` |
| `minSdk` | 36 |
| `targetSdk` | 36 |
| `compileSdk` | 36.1 |

能安装本应用的设备上，运行时申请的权限是 `BLUETOOTH_SCAN` 和 `BLUETOOTH_CONNECT`。清单文件要求 `android.hardware.bluetooth_le`。应用不会要求配对码。

## 构建方式

使用 Android Studio 打开本仓库，等待 Gradle 同步完成后即可运行。

也可以在仓库根目录执行命令行构建。

Windows：

```powershell
.\gradlew.bat assembleDebug
```

Linux 或 macOS：

```bash
./gradlew assembleDebug
```

调试包生成位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## BLE 协议说明

应用作为 BLE 中心设备，查找以下服务和特征：

| 项目 | UUID |
| --- | --- |
| 服务 UUID | `01001050-4a72-65b0-8a45-10817a6bee24` |
| 状态通知特征 | `02001050-4a72-65b0-8a45-10817a6bee24` |
| 写入特征 | `03001050-4a72-65b0-8a45-10817a6bee24` |
| CCCD 描述符 | `00002902-0000-1000-8000-00805f9b34fb` |

找到服务后，应用会写入 CCCD 以开启状态通知。在这次写入成功、界面显示可以发送之前，主页快捷按钮和手动发送保持不可用。写入使用 Write Without Response。通知内容按 UTF-8 文本显示。本仓库没有规定固定的状态字符串格式，应用只显示外设发来的文本。

快捷控制指令为单字节：

| 操作 | 发送字节 | 界面文字 |
| --- | --- | --- |
| 启动 | `A1` | 启动 |
| 停止 | `A2` | 停止 |
| 重启 | `A3` | 重启 |
| 自检 | `A4` | 自检 |

## 界面

**主页** 显示状态标记、设备标题、设备标签（`名称 (地址)`）、连接状态、通知回传、最近一次写入和系统提示，并提供 `扫描并连接`、`断开连接` 和四个快捷按钮。

**设置** 同样提供权限、蓝牙和连接控制，并增加手动发送。默认是文本模式，输入框初始内容为 `hello`。文本按 UTF-8 发送，因此字符 `1` 对应字节 `0x31`，而不是数值 1。十六进制模式发送原始字节。

## 项目结构

```text
app/src/main/java/com/example/esp32c3_contral/
  MainActivity.kt             Compose 界面和页面流程
  EspBleCentralManager.kt     BLE 扫描、连接、通知订阅和写入逻辑
  ui/theme/                   Compose 主题文件
```

## 使用说明

1. 打开应用后，点按 `申请权限`，授予蓝牙相关权限。
2. 如果蓝牙未开启，点按 `开启蓝牙`。
3. 点击 `扫描并连接`，应用会查找名称为 `ESP-C3-ESPNOW` 的设备，或广播上述服务 UUID 的设备。
4. 通知开启且应用提示可以发送后，使用主页快捷按钮发送控制指令。
5. 如需调试，可进入设置页手动发送文本或十六进制数据。

## 备注

- `local.properties`、Gradle 缓存、IDE 配置、构建产物、ZIP 压缩包和本地 `arduino project` 目录不会提交到 Git，也不属于本仓库内容。
- 十六进制输入支持 `01 02 FF`、`0102FF`、`0x01 0x02 0xFF`，以及 `01,02,FF` 这类逗号分隔写法。空格、逗号和 `0x` 前缀会被去掉。剩余内容必须是偶数个十六进制字符，并且至少包含 1 个字节。文本模式下的空白内容会被拒绝。
- 如果扫描不到设备，请确认 ESP32-C3 正在广播目标名称或目标服务 UUID。

---

[English](README.md) · [简体中文](README.zh-CN.md)
