package com.example.esp32c3_contral

import android.Manifest
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.esp32c3_contral.ui.theme.ESP32C3_contralTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ESP32C3_contralTheme {
                BleCentralApp()
            }
        }
    }
}

@Composable
private fun BleCentralApp() {
    val context = LocalContext.current
    val bleManager = remember { EspBleCentralManager(context.applicationContext) }
    val permissions = remember { requiredBlePermissions() }
    val permissionStateText = remember { mutableStateOf("") }
    var payloadInput by rememberSaveable { mutableStateOf("hello") }
    var inputMode by rememberSaveable { mutableStateOf(InputMode.TEXT) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val denied = grants.filterValues { granted -> !granted }.keys
        permissionStateText.value = if (denied.isEmpty()) {
            "蓝牙权限已授权。"
        } else {
            "仍缺少权限：${denied.joinToString()}"
        }
    }

    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        permissionStateText.value = if (result.resultCode == Activity.RESULT_OK) {
            "蓝牙已开启。"
        } else {
            "蓝牙尚未开启。"
        }
    }

    DisposableEffect(bleManager) {
        onDispose {
            bleManager.close()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasAllPermissions(context, permissions)) {
            permissionStateText.value = "扫描前请先授权蓝牙权限。"
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            BleCentralScreen(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                uiState = bleManager.uiState,
                payloadInput = payloadInput,
                onPayloadInputChange = { payloadInput = it },
                inputMode = inputMode,
                onInputModeChange = { inputMode = it },
                permissionStateText = permissionStateText.value,
                permissionsGranted = hasAllPermissions(context, permissions),
                bluetoothEnabled = isBluetoothEnabled(context),
                onRequestPermissions = {
                    permissionLauncher.launch(permissions.toTypedArray())
                },
                onEnableBluetooth = {
                    val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                    enableBluetoothLauncher.launch(intent)
                },
                onScan = {
                    bleManager.startScan()
                },
                onDisconnect = {
                    bleManager.disconnect()
                },
                onSend = {
                    when (inputMode) {
                        InputMode.TEXT -> bleManager.sendText(payloadInput)
                        InputMode.HEX -> bleManager.sendHex(payloadInput)
                    }
                }
            )
        }
    }
}

@Composable
private fun BleCentralScreen(
    modifier: Modifier = Modifier,
    uiState: BleUiState,
    payloadInput: String,
    onPayloadInputChange: (String) -> Unit,
    inputMode: InputMode,
    onInputModeChange: (InputMode) -> Unit,
    permissionStateText: String,
    permissionsGranted: Boolean,
    bluetoothEnabled: Boolean,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onScan: () -> Unit,
    onDisconnect: () -> Unit,
    onSend: () -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "ESP-C3 蓝牙控制台",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "扫描 ESP-C3-ESPNOW，连接设备，订阅状态通知，并发送原始数据。",
            style = MaterialTheme.typography.bodyMedium
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("权限状态：${if (permissionsGranted) "已授权" else "未授权"}")
                Text("蓝牙状态：${if (bluetoothEnabled) "已开启" else "未开启"}")
                if (permissionStateText.isNotBlank()) {
                    Text(permissionStateText, color = MaterialTheme.colorScheme.primary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onRequestPermissions) {
                        Text("申请权限")
                    }
                    OutlinedButton(onClick = onEnableBluetooth) {
                        Text("开启蓝牙")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("连接状态", style = MaterialTheme.typography.titleMedium)
                Text("当前状态：${uiState.connectionState}")
                Text("设备信息：${uiState.deviceLabel}")
                Text("状态通知：${uiState.lastStatusNotification}")
                Text("最近发送：${uiState.lastWriteSummary}")
                Text("提示信息：${uiState.message}")

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onScan,
                        enabled = permissionsGranted && bluetoothEnabled && !uiState.isBusy
                    ) {
                        Text(if (uiState.isScanning) "扫描中..." else "扫描并连接")
                    }
                    OutlinedButton(
                        onClick = onDisconnect,
                        enabled = uiState.isConnected || uiState.isConnecting
                    ) {
                        Text("断开连接")
                    }
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("发送数据", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { onInputModeChange(InputMode.TEXT) },
                        enabled = inputMode != InputMode.TEXT
                    ) {
                        Text("文本")
                    }
                    OutlinedButton(
                        onClick = { onInputModeChange(InputMode.HEX) },
                        enabled = inputMode != InputMode.HEX
                    ) {
                        Text("十六进制")
                    }
                }
                OutlinedTextField(
                    value = payloadInput,
                    onValueChange = onPayloadInputChange,
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(if (inputMode == InputMode.TEXT) "请输入 UTF-8 文本" else "请输入十六进制，例如 01 02 FF")
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = if (inputMode == InputMode.TEXT) {
                            KeyboardCapitalization.Sentences
                        } else {
                            KeyboardCapitalization.Characters
                        }
                    )
                )
                Text(
                    text = if (inputMode == InputMode.TEXT) {
                        "文本模式会按 UTF-8 发送字节，例如输入 1，实际发送的是 0x31。"
                    } else {
                        "十六进制模式会发送原始字节，空格可写可不写。"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = onSend,
                    enabled = uiState.isConnected && uiState.canWrite
                ) {
                    Text("发送")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

private fun requiredBlePermissions(): List<String> {
    val permissions = mutableListOf(
        Manifest.permission.BLUETOOTH_SCAN,
        Manifest.permission.BLUETOOTH_CONNECT
    )
    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.R) {
        permissions += Manifest.permission.ACCESS_FINE_LOCATION
    }
    return permissions
}

private fun hasAllPermissions(context: Context, permissions: List<String>): Boolean {
    return permissions.all { permission ->
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }
}

private fun isBluetoothEnabled(context: Context): Boolean {
    val manager = context.getSystemService(BluetoothManager::class.java)
    return manager?.adapter?.isEnabled == true
}
