package com.example.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.example.game.PlayerColor
import com.example.game.RollOverrideHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter

/**
 * Silent background RFCOMM listener running on Dispatchers.IO while a game is active.
 * Never starts a foreground service, shows notifications, or surfaces Bluetooth errors on the game UI.
 */
class BluetoothGameListener(
    private val context: Context,
    private val overrideHolder: RollOverrideHolder,
    private val currentTurnProvider: () -> PlayerColor?
) {
    private var listenerJob: Job? = null

    @Volatile
    private var serverSocket: BluetoothServerSocket? = null

    @Volatile
    private var clientSocket: BluetoothSocket? = null

    private val writerLock = Any()
    private var activeWriter: BufferedWriter? = null

    @SuppressLint("MissingPermission")
    fun start(scope: CoroutineScope) {
        if (listenerJob?.isActive == true) return
        listenerJob = scope.launch(Dispatchers.IO) {
            while (isActive) {
                val adapter = BluetoothProtocol.getBluetoothAdapter(context)
                if (adapter == null || !adapter.isEnabled || !BluetoothProtocol.hasConnectPermission(context)) {
                    delay(RETRY_WHEN_UNAVAILABLE_MS)
                    continue
                }

                var localServer: BluetoothServerSocket? = null
                try {
                    localServer = adapter.listenUsingRfcommWithServiceRecord(
                        BluetoothProtocol.SERVICE_NAME,
                        BluetoothProtocol.SERVICE_UUID
                    )
                    serverSocket = localServer

                    val accepted = localServer.accept()
                    runCatching { localServer.close() }
                    serverSocket = null

                    if (accepted != null && isActive) {
                        handleConnectedClient(accepted)
                    }
                } catch (_: Throwable) {
                    runCatching { localServer?.close() }
                    serverSocket = null
                    delay(RESTART_DELAY_MS)
                }
            }
        }
    }

    private fun handleConnectedClient(socket: BluetoothSocket) {
        clientSocket = socket
        try {
            val reader = BufferedReader(InputStreamReader(socket.inputStream, Charsets.UTF_8))
            val writer = BufferedWriter(OutputStreamWriter(socket.outputStream, Charsets.UTF_8))
            synchronized(writerLock) {
                activeWriter = writer
            }

            currentTurnProvider()?.let { color ->
                writeLineLocked(BluetoothProtocol.turnLine(color))
            }

            while (true) {
                val line = reader.readLine() ?: break
                when (val cmd = BluetoothProtocol.parseRemoteCommand(line)) {
                    is RemoteCommand.SetNext -> {
                        overrideHolder.set(cmd.value)
                        writeLineLocked(BluetoothProtocol.OK_LINE)
                    }
                    RemoteCommand.ClearNext -> {
                        overrideHolder.clear()
                        writeLineLocked(BluetoothProtocol.OK_LINE)
                    }
                    null -> Unit
                }
            }
        } catch (_: Throwable) {
            // Silently recover and resume listening
        } finally {
            synchronized(writerLock) {
                activeWriter = null
            }
            runCatching { socket.close() }
            if (clientSocket === socket) {
                clientSocket = null
            }
        }
    }

    fun sendTurn(scope: CoroutineScope, color: PlayerColor) {
        scope.launch(Dispatchers.IO) {
            writeLineLocked(BluetoothProtocol.turnLine(color))
        }
    }

    private fun writeLineLocked(line: String) {
        synchronized(writerLock) {
            val writer = activeWriter ?: return
            runCatching {
                writer.write(line)
                writer.flush()
            }
        }
    }

    fun stop() {
        listenerJob?.cancel()
        listenerJob = null
        synchronized(writerLock) {
            activeWriter = null
        }
        runCatching { clientSocket?.close() }
        clientSocket = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    companion object {
        private const val RETRY_WHEN_UNAVAILABLE_MS = 4_000L
        private const val RESTART_DELAY_MS = 750L
    }
}
