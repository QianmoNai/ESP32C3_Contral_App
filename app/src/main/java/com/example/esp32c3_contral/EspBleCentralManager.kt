package com.example.esp32c3_contral

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothStatusCodes
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.UUID

data class BleUiState(
    val isScanning: Boolean = false,
    val isConnecting: Boolean = false,
    val isConnected: Boolean = false,
    val canWrite: Boolean = false,
    val deviceLabel: String = "未连接设备",
    val connectionState: String = "空闲",
    val lastStatusNotification: String = "暂未收到通知",
    val lastWriteSummary: String = "尚未发送数据",
    val message: String = "准备就绪",
) {
    val isBusy: Boolean
        get() = isScanning || isConnecting
}

enum class InputMode {
    TEXT,
    HEX,
}

enum class ControlCommand(
    val label: String,
    val byteValue: Byte,
) {
    START("启动", 0xA1.toByte()),
    STOP("停止", 0xA2.toByte()),
    RESTART("重启", 0xA3.toByte()),
    SELF_CHECK("自检", 0xA4.toByte()),
}

class EspBleCentralManager(
    private val context: Context,
) {
    var uiState by mutableStateOf(BleUiState())
        private set

    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val mainHandler = Handler(Looper.getMainLooper())

    private var scanner: BluetoothLeScanner? = null
    private var scanCallback: ScanCallback? = null
    private var bluetoothGatt: BluetoothGatt? = null
    private var statusCharacteristic: BluetoothGattCharacteristic? = null
    private var writeCharacteristic: BluetoothGattCharacteristic? = null

    @SuppressLint("MissingPermission")
    fun startScan() {
        val adapter = bluetoothAdapter
        if (adapter == null) {
            updateState(message = "当前设备不支持 BLE。")
            return
        }
        if (!adapter.isEnabled) {
            updateState(message = "请先开启蓝牙。")
            return
        }

        stopScan()
        disconnect(clearMessage = false)

        scanner = adapter.bluetoothLeScanner
        if (scanner == null) {
            updateState(message = "无法获取蓝牙扫描器。")
            return
        }

        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                if (matchesTarget(result)) {
                    stopScan()
                    connect(result.device)
                }
            }

            override fun onScanFailed(errorCode: Int) {
                updateState(
                    isScanning = false,
                    connectionState = "扫描失败",
                    message = "扫描失败，错误码：$errorCode。"
                )
            }
        }
        scanCallback = callback

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        scanner?.startScan(null, settings, callback)
        updateState(
            isScanning = true,
            connectionState = "扫描中",
            message = "正在查找 ESP-C3-ESPNOW..."
        )
    }

    @SuppressLint("MissingPermission")
    fun disconnect(clearMessage: Boolean = true) {
        stopScan()
        bluetoothGatt?.close()
        bluetoothGatt = null
        statusCharacteristic = null
        writeCharacteristic = null
        uiState = BleUiState(
            message = if (clearMessage) "已断开连接。" else uiState.message
        )
    }

    @SuppressLint("MissingPermission")
    fun close() {
        stopScan()
        bluetoothGatt?.close()
        bluetoothGatt = null
    }

    fun sendText(text: String) {
        if (text.isBlank()) {
            updateState(message = "发送前请输入文本内容。")
            return
        }
        sendBytes(text.toByteArray(StandardCharsets.UTF_8), "文本")
    }

    fun sendHex(rawHex: String) {
        val bytes = parseHex(rawHex)
        if (bytes == null) {
            updateState(message = "十六进制模式只接受类似 01 02 FF 的输入。")
            return
        }
        if (bytes.isEmpty()) {
            updateState(message = "请至少输入 1 个字节再发送。")
            return
        }
        sendBytes(bytes, "十六进制")
    }

    fun sendCommand(command: ControlCommand) {
        sendBytes(byteArrayOf(command.byteValue), "${command.label}指令")
    }

    @SuppressLint("MissingPermission")
    private fun connect(device: BluetoothDevice) {
        updateState(
            isConnecting = true,
            connectionState = "连接中",
            deviceLabel = formatDevice(device),
            message = "正在连接 ${formatDevice(device)}..."
        )
        bluetoothGatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            mainHandler.post {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    updateState(
                        isConnecting = false,
                        isConnected = false,
                        connectionState = "连接失败",
                        message = "连接异常，状态码：$status。"
                    )
                    gatt.close()
                    return@post
                }

                when (newState) {
                    BluetoothGatt.STATE_CONNECTED -> {
                        bluetoothGatt = gatt
                        updateState(
                            isConnecting = false,
                            isConnected = true,
                            connectionState = "已连接",
                            message = "连接成功，正在发现服务..."
                        )
                        gatt.discoverServices()
                    }

                    BluetoothGatt.STATE_DISCONNECTED -> {
                        disconnect(clearMessage = false)
                        updateState(
                            connectionState = "已断开",
                            message = "外设已断开连接。"
                        )
                    }
                }
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            mainHandler.post {
                if (status != BluetoothGatt.GATT_SUCCESS) {
                    updateState(
                        connectionState = "服务发现失败",
                        message = "发现服务失败，状态码：$status。"
                    )
                    return@post
                }

                val service = gatt.getService(SERVICE_UUID)
                val statusChar = service?.getCharacteristic(STATUS_UUID)
                val writeChar = service?.getCharacteristic(WRITE_UUID)

                if (service == null || statusChar == null || writeChar == null) {
                    updateState(
                        canWrite = false,
                        connectionState = "服务缺失",
                        message = "未找到目标 BLE 服务或特征。"
                    )
                    return@post
                }

                statusCharacteristic = statusChar
                writeCharacteristic = writeChar
                enableNotifications(gatt, statusChar)
            }
        }

        override fun onDescriptorWrite(
            gatt: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int,
        ) {
            mainHandler.post {
                if (descriptor.uuid == CCCD_UUID) {
                    updateState(
                        canWrite = status == BluetoothGatt.GATT_SUCCESS,
                        connectionState = if (status == BluetoothGatt.GATT_SUCCESS) {
                            "已就绪"
                        } else {
                            "通知订阅失败"
                        },
                        message = if (status == BluetoothGatt.GATT_SUCCESS) {
                            "通知已开启，可以发送数据。"
                        } else {
                            "写入 CCCD 失败，状态码：$status。"
                        }
                    )
                }
            }
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            handleStatusUpdate(characteristic, value)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
        ) {
            val value = characteristic.value ?: return
            handleStatusUpdate(characteristic, value)
        }

        override fun onCharacteristicWrite(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            status: Int,
        ) {
            mainHandler.post {
                if (characteristic.uuid == WRITE_UUID && status != BluetoothGatt.GATT_SUCCESS) {
                    updateState(
                        message = "写入失败，状态码：$status。",
                        lastWriteSummary = "写入请求失败"
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun enableNotifications(
        gatt: BluetoothGatt,
        characteristic: BluetoothGattCharacteristic,
    ) {
        val notificationSet = gatt.setCharacteristicNotification(characteristic, true)
        if (!notificationSet) {
            updateState(
                connectionState = "通知订阅失败",
                message = "启用通知失败。"
            )
            return
        }

        val descriptor = characteristic.getDescriptor(CCCD_UUID)
        if (descriptor == null) {
            updateState(
                connectionState = "通知订阅失败",
                message = "未找到 CCCD 描述符。"
            )
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        } else {
            @Suppress("DEPRECATION")
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            gatt.writeDescriptor(descriptor)
        }

        updateState(message = "正在开启通知...")
    }

    @SuppressLint("MissingPermission")
    private fun sendBytes(data: ByteArray, mode: String) {
        val gatt = bluetoothGatt
        val characteristic = writeCharacteristic

        if (gatt == null || characteristic == null || !uiState.canWrite) {
            updateState(message = "请先连接设备并完成服务发现。")
            return
        }

        characteristic.writeType = BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
        val success = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(
                characteristic,
                data,
                BluetoothGattCharacteristic.WRITE_TYPE_NO_RESPONSE
            ) == BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = data
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }

        if (success) {
            updateState(
                lastWriteSummary = "$mode ${bytesToHex(data)}",
                message = "写入请求已发送。"
            )
        } else {
            updateState(
                lastWriteSummary = "$mode ${bytesToHex(data)}",
                message = "写入请求被系统拒绝。"
            )
        }
    }

    private fun handleStatusUpdate(
        characteristic: BluetoothGattCharacteristic,
        value: ByteArray,
    ) {
        if (characteristic.uuid != STATUS_UUID) {
            return
        }

        val text = String(value, StandardCharsets.UTF_8)
        mainHandler.post {
            updateState(
                lastStatusNotification = text,
                message = "已收到状态通知。"
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopScan() {
        val activeScanner = scanner
        val activeCallback = scanCallback
        if (activeScanner != null && activeCallback != null) {
            activeScanner.stopScan(activeCallback)
        }
        scanner = null
        scanCallback = null
        updateState(isScanning = false)
    }

    private fun matchesTarget(result: ScanResult): Boolean {
        val advertisedName = result.scanRecord?.deviceName
        val deviceName = result.device.name
        val serviceUuids = result.scanRecord?.serviceUuids.orEmpty()

        return advertisedName == TARGET_DEVICE_NAME ||
            deviceName == TARGET_DEVICE_NAME ||
            serviceUuids.any { uuid -> uuid.uuid == SERVICE_UUID }
    }

    private fun updateState(
        isScanning: Boolean = uiState.isScanning,
        isConnecting: Boolean = uiState.isConnecting,
        isConnected: Boolean = uiState.isConnected,
        canWrite: Boolean = uiState.canWrite,
        deviceLabel: String = uiState.deviceLabel,
        connectionState: String = uiState.connectionState,
        lastStatusNotification: String = uiState.lastStatusNotification,
        lastWriteSummary: String = uiState.lastWriteSummary,
        message: String = uiState.message,
    ) {
        uiState = uiState.copy(
            isScanning = isScanning,
            isConnecting = isConnecting,
            isConnected = isConnected,
            canWrite = canWrite,
            deviceLabel = deviceLabel,
            connectionState = connectionState,
            lastStatusNotification = lastStatusNotification,
            lastWriteSummary = lastWriteSummary,
            message = message
        )
    }

    private fun formatDevice(device: BluetoothDevice): String {
        val name = device.name ?: TARGET_DEVICE_NAME
        return "$name (${device.address})"
    }

    private fun parseHex(input: String): ByteArray? {
        val normalized = input
            .replace(",", "")
            .replace("0x", "", ignoreCase = true)
            .replace(Regex("\\s+"), "")
            .trim()

        if (normalized.isEmpty()) {
            return ByteArray(0)
        }
        if (normalized.length % 2 != 0) {
            return null
        }

        return try {
            normalized.chunked(2)
                .map { token -> token.toInt(16).toByte() }
                .toByteArray()
        } catch (_: IllegalArgumentException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    private fun bytesToHex(data: ByteArray): String {
        return data.joinToString(" ") { byte ->
            String.format(Locale.US, "%02X", byte.toInt() and 0xFF)
        }
    }

    companion object {
        private const val TARGET_DEVICE_NAME = "ESP-C3-ESPNOW"

        private val SERVICE_UUID = UUID.fromString("01001050-4a72-65b0-8a45-10817a6bee24")
        private val STATUS_UUID = UUID.fromString("02001050-4a72-65b0-8a45-10817a6bee24")
        private val WRITE_UUID = UUID.fromString("03001050-4a72-65b0-8a45-10817a6bee24")
        private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    }
}
