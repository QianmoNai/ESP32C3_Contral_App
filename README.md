# ESP32C3_contral

`ESP32C3_contral` 是一个用于连接 ESP32-C3 BLE 设备的 Android 控制面板应用。应用名称为 `叶菜处理机`，主要用于通过手机或平板控制叶菜洁净化处理包装机。

## 功能特点

- 扫描并连接目标 BLE 设备 `ESP-C3-ESPNOW`。
- 在主页显示连接状态、通知回传和最近一次写入结果。
- 提供启动、停止、重启、自检四个快捷控制按钮。
- 支持手动发送 UTF-8 文本数据。
- 支持手动发送原始十六进制字节数据。
- 自动处理蓝牙权限申请和蓝牙开启提示。

## 技术栈

- Kotlin
- Jetpack Compose
- Material 3
- Android Gradle Plugin 9.1.0
- Kotlin Compose plugin 2.2.10

## 环境要求

- Android Studio
- JDK 11 或更高版本
- 支持 BLE 的 Android 设备
- 广播名称为 `ESP-C3-ESPNOW` 的 ESP32-C3 BLE 外设

当前项目配置：

| 配置项 | 版本 |
| --- | --- |
| `minSdk` | 36 |
| `targetSdk` | 36 |
| `compileSdk` | 36.1 |

## 构建方式

使用 Android Studio 打开本仓库，等待 Gradle 同步完成后即可运行。

也可以在命令行执行：

```powershell
.\gradlew.bat assembleDebug
```

调试包生成位置：

```text
app/build/outputs/apk/debug/app-debug.apk
```

## BLE 协议说明

应用会查找以下 BLE 服务和特征：

| 项目 | UUID |
| --- | --- |
| 服务 UUID | `01001050-4a72-65b0-8a45-10817a6bee24` |
| 状态通知特征 | `02001050-4a72-65b0-8a45-10817a6bee24` |
| 写入特征 | `03001050-4a72-65b0-8a45-10817a6bee24` |
| CCCD 描述符 | `00002902-0000-1000-8000-00805f9b34fb` |

快捷控制指令：

| 操作 | 发送字节 |
| --- | --- |
| 启动 | `A1` |
| 停止 | `A2` |
| 重启 | `A3` |
| 自检 | `A4` |

## 项目结构

```text
app/src/main/java/com/example/esp32c3_contral/
  MainActivity.kt             Compose 界面和页面流程
  EspBleCentralManager.kt     BLE 扫描、连接、通知订阅和写入逻辑
  ui/theme/                   Compose 主题文件
```

## 使用说明

1. 打开应用后，先授予蓝牙相关权限。
2. 确认手机或平板蓝牙已开启。
3. 点击 `扫描并连接`，应用会查找 `ESP-C3-ESPNOW` 设备。
4. 连接成功并完成服务发现后，可以使用主页快捷按钮发送控制指令。
5. 如需调试，可进入设置页手动发送文本或十六进制数据。

## 备注

- `local.properties`、Gradle 缓存、IDE 配置、构建产物、ZIP 压缩包和本地 Arduino 项目目录不会提交到 Git。
- 十六进制输入支持 `01 02 FF`、`0102FF` 或 `0x01 0x02 0xFF` 等格式。
- 如果扫描不到设备，请确认 ESP32-C3 正在广播目标名称或目标服务 UUID。
