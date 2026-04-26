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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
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

private enum class AppScreen(val title: String) {
    HOME("主页"),
    SETTINGS("设置"),
}

private data class HomeAction(
    val title: String,
    val subtitle: String,
    val command: ControlCommand,
    val containerColor: Color,
    val contentColor: Color,
)

@Composable
private fun BleCentralApp() {
    val context = LocalContext.current
    val bleManager = remember { EspBleCentralManager(context.applicationContext) }
    val permissions = remember { requiredBlePermissions() }
    val permissionStateText = remember { mutableStateOf("") }
    var payloadInput by rememberSaveable { mutableStateOf("hello") }
    var inputMode by rememberSaveable { mutableStateOf(InputMode.TEXT) }
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }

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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ScreenSwitcher(
                    currentScreen = currentScreen,
                    onScreenSelected = { currentScreen = it }
                )

                when (currentScreen) {
                    AppScreen.HOME -> HomeDashboard(
                        modifier = Modifier.fillMaxSize(),
                        uiState = bleManager.uiState,
                        onConnect = { bleManager.startScan() },
                        onDisconnect = { bleManager.disconnect() },
                        onSendCommand = { command -> bleManager.sendCommand(command) },
                        permissionsGranted = hasAllPermissions(context, permissions),
                        bluetoothEnabled = isBluetoothEnabled(context),
                        permissionStateText = permissionStateText.value,
                        onRequestPermissions = {
                            permissionLauncher.launch(permissions.toTypedArray())
                        },
                        onEnableBluetooth = {
                            val intent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
                            enableBluetoothLauncher.launch(intent)
                        }
                    )

                    AppScreen.SETTINGS -> SettingsScreen(
                        modifier = Modifier.fillMaxSize(),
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
                        onScan = { bleManager.startScan() },
                        onDisconnect = { bleManager.disconnect() },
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
    }
}

@Composable
private fun ScreenSwitcher(
    currentScreen: AppScreen,
    onScreenSelected: (AppScreen) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AppScreen.entries.forEach { screen ->
            val selected = screen == currentScreen
            Button(
                onClick = { onScreenSelected(screen) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                ),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = if (selected) 4.dp else 0.dp
                )
            ) {
                Text(screen.title)
            }
        }
    }
}

@Composable
private fun HomeDashboard(
    modifier: Modifier = Modifier,
    uiState: BleUiState,
    permissionsGranted: Boolean,
    bluetoothEnabled: Boolean,
    permissionStateText: String,
    onRequestPermissions: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSendCommand: (ControlCommand) -> Unit,
) {
    val actions = listOf(
        HomeAction("启动", "发送 A1", ControlCommand.START, Color(0xFF2E7D32), Color.White),
        HomeAction("停止", "发送 A2", ControlCommand.STOP, Color(0xFFC62828), Color.White),
        HomeAction("重启", "发送 A3", ControlCommand.RESTART, Color(0xFFF9A825), Color.White),
        HomeAction("自检", "发送 A4", ControlCommand.SELF_CHECK, Color(0xFF0277BD), Color.White),
    )

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .background(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFF3FAF1),
                                Color(0xFFDDEEDC),
                                Color(0xFFC6E0C2)
                            )
                        )
                    )
                    .padding(24.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    StatusBadge(
                        text = when {
                            !permissionsGranted -> "等待权限"
                            !bluetoothEnabled -> "蓝牙未开启"
                            uiState.canWrite -> "设备已就绪"
                            uiState.isConnecting -> "连接中"
                            uiState.isScanning -> "扫描中"
                            uiState.isConnected -> "已连接，等待就绪"
                            else -> "待连接"
                        }
                    )
                    Text(
                        text = "叶菜洁净化处理包装机控制面板",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF18321D)
                    )
                    Text(
                        text = "面向现场操作的快捷控制页。连接设备后，可直接发送启动、停止、重启、自检单字节指令。",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF33523B)
                    )
                    Text(
                        text = "设备：${uiState.deviceLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF2B4631)
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "当前状态：${uiState.connectionState}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "通知回传：${uiState.lastStatusNotification}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "最近操作：${uiState.lastWriteSummary}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "系统提示：${uiState.message}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (!permissionsGranted || !bluetoothEnabled) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "连接准备",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (permissionStateText.isNotBlank()) {
                        Text(permissionStateText)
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
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onConnect,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    enabled = !uiState.isBusy
                ) {
                    Text(if (uiState.isScanning) "扫描中..." else "扫描并连接")
                }
                OutlinedButton(
                    onClick = onDisconnect,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    enabled = uiState.isConnected || uiState.isConnecting
                ) {
                    Text("断开连接")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            actions.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { action ->
                        ActionCard(
                            modifier = Modifier.weight(1f),
                            title = action.title,
                            subtitle = action.subtitle,
                            containerColor = action.containerColor,
                            contentColor = action.contentColor,
                            enabled = uiState.isConnected && uiState.canWrite,
                            onClick = { onSendCommand(action.command) }
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    containerColor: Color,
    contentColor: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(144.dp),
        shape = RoundedCornerShape(26.dp),
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.42f),
            disabledContentColor = contentColor.copy(alpha = 0.72f)
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(contentColor.copy(alpha = 0.85f))
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.White.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2E7D32))
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF204226)
            )
        }
    }
}

@Composable
private fun SettingsScreen(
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
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "设置",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "这里保留蓝牙连接、权限处理和手动发送能力，便于调试与维护。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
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

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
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

        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("手动发送", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ModeChip(
                        selected = inputMode == InputMode.TEXT,
                        text = "文本",
                        onClick = { onInputModeChange(InputMode.TEXT) }
                    )
                    ModeChip(
                        selected = inputMode == InputMode.HEX,
                        text = "十六进制",
                        onClick = { onInputModeChange(InputMode.HEX) }
                    )
                }
                OutlinedTextField(
                    value = payloadInput,
                    onValueChange = onPayloadInputChange,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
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
                    enabled = uiState.isConnected && uiState.canWrite,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("发送")
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ModeChip(
    selected: Boolean,
    text: String,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    val backgroundColor = if (selected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
    } else {
        Color.Transparent
    }
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = backgroundColor,
            contentColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    ) {
        Text(text)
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

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeDashboardPreview() {
    ESP32C3_contralTheme {
        HomeDashboard(
            uiState = BleUiState(
                isConnected = true,
                canWrite = true,
                deviceLabel = "ESP-C3-ESPNOW (00:11:22:33:44:55)",
                connectionState = "已就绪",
                lastStatusNotification = "未自检",
                lastWriteSummary = "启动指令 A1",
                message = "通知已开启，可以发送数据。"
            ),
            permissionsGranted = true,
            bluetoothEnabled = true,
            permissionStateText = "",
            onRequestPermissions = {},
            onEnableBluetooth = {},
            onConnect = {},
            onDisconnect = {},
            onSendCommand = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SettingsScreenPreview() {
    ESP32C3_contralTheme {
        SettingsScreen(
            uiState = BleUiState(
                isConnected = true,
                canWrite = true,
                deviceLabel = "ESP-C3-ESPNOW (00:11:22:33:44:55)",
                connectionState = "已连接",
                lastStatusNotification = "未自检",
                lastWriteSummary = "尚未发送数据",
                message = "准备就绪"
            ),
            payloadInput = "01 02 FF",
            onPayloadInputChange = {},
            inputMode = InputMode.HEX,
            onInputModeChange = {},
            permissionStateText = "",
            permissionsGranted = true,
            bluetoothEnabled = true,
            onRequestPermissions = {},
            onEnableBluetooth = {},
            onScan = {},
            onDisconnect = {},
            onSend = {}
        )
    }
}
