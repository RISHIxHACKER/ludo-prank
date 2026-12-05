package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.bluetooth.BluetoothProtocol
import com.example.bluetooth.PairedDeviceInfo
import com.example.bluetooth.RemoteConnectionStatus
import com.example.bluetooth.RemoteError
import com.example.bluetooth.RemoteUiState
import com.example.game.PlayerColor
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.PureWhite
import com.example.ui.theme.onColor
import com.example.ui.theme.primaryColor

private val RemoteDarkBg = Color(0xFF0A0D12)
private val RemoteDarkCard = Color(0xFF161B24)
private val RemoteDarkBorder = Color(0xFF2B3445)
private val RemoteMutedText = Color(0xFF9AA5B8)

@Composable
fun RemoteScreen(
    remoteState: RemoteUiState,
    onRefreshDevices: (autoConnect: Boolean) -> Unit,
    onConnectDevice: (address: String, name: String) -> Unit,
    onDisconnect: () -> Unit,
    onSendNumber: (Int) -> Unit,
    onSendNormal: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var showDevicePicker by remember { mutableStateOf(false) }

    // Keep screen awake while Remote screen is open
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results.values.all { it }
        if (granted) {
            onRefreshDevices(true)
        } else {
            onRefreshDevices(false)
        }
    }

    LaunchedEffect(Unit) {
        val required = BluetoothProtocol.requiredRuntimePermissions()
        if (required.isNotEmpty() && !BluetoothProtocol.hasConnectPermission(context)) {
            permissionLauncher.launch(required)
        } else {
            onRefreshDevices(true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(RemoteDarkBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        // Minimal dark header with Back & Connect/Disconnect
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("remote_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = PureWhite
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.remote_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )
                val statusText = when (remoteState.status) {
                    RemoteConnectionStatus.CONNECTED ->
                        stringResource(R.string.remote_status_connected, remoteState.connectedDeviceName.orEmpty())
                    RemoteConnectionStatus.CONNECTING ->
                        stringResource(R.string.remote_status_connecting, remoteState.connectedDeviceName.orEmpty())
                    RemoteConnectionStatus.DISCONNECTED ->
                        stringResource(R.string.remote_status_disconnected)
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (remoteState.status == RemoteConnectionStatus.CONNECTED) LudoGreen else RemoteMutedText
                )
            }

            if (remoteState.status == RemoteConnectionStatus.CONNECTED) {
                Button(
                    onClick = onDisconnect,
                    colors = ButtonDefaults.buttonColors(containerColor = LudoRed),
                    modifier = Modifier.testTag("remote_disconnect_button")
                ) {
                    Text(text = stringResource(R.string.remote_disconnect), color = PureWhite)
                }
            } else {
                Button(
                    onClick = {
                        val required = BluetoothProtocol.requiredRuntimePermissions()
                        if (required.isNotEmpty() && !BluetoothProtocol.hasConnectPermission(context)) {
                            permissionLauncher.launch(required)
                        } else {
                            onRefreshDevices(false)
                            showDevicePicker = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RemoteDarkCard),
                    modifier = Modifier
                        .border(1.dp, RemoteDarkBorder, RoundedCornerShape(24.dp))
                        .testTag("remote_connect_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bluetooth,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.remote_connect), color = PureWhite)
                }
            }
        }

        // Bluetooth error banner (shown ONLY on Remote screen)
        if (remoteState.error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            val errorText = when (remoteState.error) {
                RemoteError.UNSUPPORTED -> stringResource(R.string.remote_error_bt_unsupported)
                RemoteError.BLUETOOTH_OFF -> stringResource(R.string.remote_error_bt_off)
                RemoteError.PERMISSION_DENIED -> stringResource(R.string.remote_error_permission_denied)
                RemoteError.CONNECTION_FAILED -> stringResource(R.string.remote_error_connection_failed)
                RemoteError.CONNECTION_LOST -> stringResource(R.string.remote_error_connection_lost)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF2D161A))
                    .border(1.dp, LudoRed.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                Text(text = errorText, color = PureWhite, style = MaterialTheme.typography.bodyMedium)
                if (remoteState.error == RemoteError.PERMISSION_DENIED) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val required = BluetoothProtocol.requiredRuntimePermissions()
                            if (required.isNotEmpty()) permissionLauncher.launch(required)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LudoRed)
                    ) {
                        Text(text = stringResource(R.string.remote_grant_permission), color = PureWhite)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Large colored Turn Banner from game phone
        val turnColor = remoteState.activeTurnColor
        val bannerBg = turnColor?.primaryColor() ?: RemoteDarkCard
        val bannerFg = turnColor?.onColor() ?: RemoteMutedText
        val bannerLabel = if (turnColor != null) {
            val colorName = when (turnColor) {
                PlayerColor.RED -> stringResource(R.string.color_red)
                PlayerColor.GREEN -> stringResource(R.string.color_green)
                PlayerColor.YELLOW -> stringResource(R.string.color_yellow)
                PlayerColor.BLUE -> stringResource(R.string.color_blue)
            }
            stringResource(R.string.remote_turn_banner, colorName.uppercase())
        } else {
            stringResource(R.string.remote_turn_waiting)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bannerBg)
                .border(2.dp, if (turnColor != null) PureWhite.copy(alpha = 0.25f) else RemoteDarkBorder, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = bannerLabel,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.2.sp
                    ),
                    color = bannerFg
                )
                if (!remoteState.lastSentLabel.isNullOrBlank()) {
                    Text(
                        text = stringResource(R.string.remote_last_ack, remoteState.lastSentLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = bannerFg.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Big tactile 1..6 number pad (2 columns x 3 rows)
        val isConnected = remoteState.status == RemoteConnectionStatus.CONNECTED
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            for (row in 0 until 3) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    for (col in 0 until 2) {
                        val number = row * 2 + col + 1
                        RemotePadButton(
                            label = number.toString(),
                            enabled = isConnected,
                            onClick = { onSendNumber(number) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                            testTagName = "remote_btn_$number"
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Full-width Normal button
        RemotePadButton(
            label = stringResource(R.string.remote_normal),
            enabled = isConnected,
            onClick = onSendNormal,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            testTagName = "remote_btn_normal"
        )
    }

    if (showDevicePicker) {
        PairedDevicePickerDialog(
            devices = remoteState.pairedDevices,
            onSelect = { device ->
                showDevicePicker = false
                onConnectDevice(device.address, device.name)
            },
            onDismiss = { showDevicePicker = false }
        )
    }
}

@Composable
private fun RemotePadButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagName: String
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) RemoteDarkCard else Color(0xFF10131A))
            .border(
                width = 1.5.dp,
                color = if (enabled) Color(0xFF42516B) else RemoteDarkBorder.copy(alpha = 0.4f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (enabled) PureWhite else RemoteMutedText.copy(alpha = 0.4f)
        )
    }
}

@Composable
private fun PairedDevicePickerDialog(
    devices: List<PairedDeviceInfo>,
    onSelect: (PairedDeviceInfo) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RemoteDarkCard,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.5.dp, RemoteDarkBorder, RoundedCornerShape(20.dp))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.remote_pick_device),
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite
                )

                if (devices.isEmpty()) {
                    Text(
                        text = stringResource(R.string.remote_no_paired_devices),
                        style = MaterialTheme.typography.bodyMedium,
                        color = RemoteMutedText,
                        textAlign = TextAlign.Start
                    )
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(260.dp)
                    ) {
                        items(devices, key = { it.address }) { device ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RemoteDarkBg)
                                    .border(1.dp, RemoteDarkBorder, RoundedCornerShape(12.dp))
                                    .clickable { onSelect(device) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BluetoothConnected,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = device.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = PureWhite
                                    )
                                    Text(
                                        text = device.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RemoteMutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
