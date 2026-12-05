package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.example.game.PlayerColor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter

data class PairedDeviceInfo(
    val name: String,
    val address: String
)

enum class RemoteConnectionStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED
}

enum class RemoteError {
    UNSUPPORTED,
    BLUETOOTH_OFF,
    PERMISSION_DENIED,
    CONNECTION_FAILED,
    CONNECTION_LOST
}

data class RemoteUiState(
    val status: RemoteConnectionStatus = RemoteConnectionStatus.DISCONNECTED,
    val pairedDevices: List<PairedDeviceInfo> = emptyList(),
    val connectedDeviceName: String? = null,
    val connectedDeviceAddress: String? = null,
    val activeTurnColor: PlayerColor? = null,
    val error: RemoteError? = null,
    val lastSentLabel: String? = null,
    val ackCounter: Int = 0
)

class BluetoothRemoteClient(
    private val context: Context
) {
    private val _state = MutableStateFlow(RemoteUiState())
    val state: StateFlow<RemoteUiState> = _state.asStateFlow()

    private var connectionJob: Job? = null

    @Volatile
    private var activeSocket: BluetoothSocket? = null

    private val writerLock = Any()
    private var activeWriter: BufferedWriter? = null

    @SuppressLint("MissingPermission")
    fun refreshPairedDevices(): Boolean {
        val adapter = BluetoothProtocol.getBluetoothAdapter(context)
        if (adapter == null) {
            _state.update { it.copy(error = RemoteError.UNSUPPORTED, pairedDevices = emptyList()) }
            return false
        }
        if (!BluetoothProtocol.hasConnectPermission(context)) {
            _state.update { it.copy(error = RemoteError.PERMISSION_DENIED, pairedDevices = emptyList()) }
            return false
        }
        if (!adapter.isEnabled) {
            _state.update { it.copy(error = RemoteError.BLUETOOTH_OFF, pairedDevices = emptyList()) }
            return false
        }

        val devices = runCatching {
            adapter.bondedDevices.orEmpty()
                .map { device ->
                    PairedDeviceInfo(
                        name = device.name?.takeIf { it.isNotBlank() } ?: device.address,
                        address = device.address
                    )
                }
                .sortedBy { it.name.lowercase() }
        }.getOrElse { emptyList() }

        _state.update { it.copy(pairedDevices = devices, error = null) }
        return true
    }

    @SuppressLint("MissingPermission")
    fun connect(scope: CoroutineScope, address: String, deviceName: String) {
        val adapter = BluetoothProtocol.getBluetoothAdapter(context)
        if (adapter == null) {
            _state.update { it.copy(error = RemoteError.UNSUPPORTED) }
            return
        }
        if (!BluetoothProtocol.hasConnectPermission(context)) {
            _state.update { it.copy(error = RemoteError.PERMISSION_DENIED) }
            return
        }
        if (!adapter.isEnabled) {
            _state.update { it.copy(error = RemoteError.BLUETOOTH_OFF) }
            return
        }

        disconnect(clearError = true)

        connectionJob = scope.launch(Dispatchers.IO) {
            _state.update {
                it.copy(
                    status = RemoteConnectionStatus.CONNECTING,
                    connectedDeviceName = deviceName,
                    connectedDeviceAddress = address,
                    error = null
                )
            }

            var socket: BluetoothSocket? = null
            var wasConnected = false
            try {
                val remoteDevice = adapter.getRemoteDevice(address)
                socket = remoteDevice.createRfcommSocketToServiceRecord(BluetoothProtocol.SERVICE_UUID)
                activeSocket = socket
                socket.connect()
                wasConnected = true

                val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
                val writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
                synchronized(writerLock) {
                    activeWriter = writer
                }

                _state.update {
                    it.copy(
                        status = RemoteConnectionStatus.CONNECTED,
                        connectedDeviceName = deviceName,
                        connectedDeviceAddress = address,
                        error = null
                    )
                }

                while (isActive) {
                    val line = reader.readLine() ?: break
                    when (val msg = BluetoothProtocol.parseGameMessage(line)) {
                        is GameMessage.TurnChanged -> {
                            _state.update { it.copy(activeTurnColor = msg.color) }
                        }
                        GameMessage.AckOk -> {
                            _state.update { it.copy(ackCounter = it.ackCounter + 1) }
                        }
                        null -> Unit
                    }
                }

                if (isActive) {
                    _state.update {
                        it.copy(
                            status = RemoteConnectionStatus.DISCONNECTED,
                            error = RemoteError.CONNECTION_LOST
                        )
                    }
                }
            } catch (_: Throwable) {
                if (isActive) {
                    _state.update {
                        it.copy(
                            status = RemoteConnectionStatus.DISCONNECTED,
                            error = if (wasConnected) RemoteError.CONNECTION_LOST else RemoteError.CONNECTION_FAILED
                        )
                    }
                }
            } finally {
                synchronized(writerLock) {
                    activeWriter = null
                }
                runCatching { socket?.close() }
                if (activeSocket === socket) {
                    activeSocket = null
                }
            }
        }
    }

    fun sendNextRoll(scope: CoroutineScope, value: Int) {
        sendLine(scope, BluetoothProtocol.nextRollLine(value), value.toString())
    }

    fun sendNormal(scope: CoroutineScope) {
        sendLine(scope, BluetoothProtocol.NEXT_NORMAL_LINE, "Normal")
    }

    private fun sendLine(scope: CoroutineScope, line: String, label: String) {
        scope.launch(Dispatchers.IO) {
            val sent = synchronized(writerLock) {
                val writer = activeWriter ?: return@synchronized false
                runCatching {
                    writer.write(line)
                    writer.flush()
                    true
                }.getOrDefault(false)
            }
            if (sent) {
                _state.update { it.copy(lastSentLabel = label) }
            } else {
                _state.update {
                    it.copy(
                        status = RemoteConnectionStatus.DISCONNECTED,
                        error = RemoteError.CONNECTION_LOST
                    )
                }
            }
        }
    }

    fun disconnect(clearError: Boolean = true) {
        connectionJob?.cancel()
        connectionJob = null
        synchronized(writerLock) {
            activeWriter = null
        }
        runCatching { activeSocket?.close() }
        activeSocket = null
        _state.update {
            it.copy(
                status = RemoteConnectionStatus.DISCONNECTED,
                error = if (clearError) null else it.error
            )
        }
    }
}
