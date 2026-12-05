package com.example.bluetooth

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.game.PlayerColor
import java.util.UUID

object BluetoothProtocol {
    const val SERVICE_NAME = "LudoSession"
    val SERVICE_UUID: UUID = UUID.fromString("8a4d2c60-5f3b-4c91-9e72-4a2b7c9d1e05")

    const val NEXT_NORMAL_LINE = "NEXT:NORMAL\n"
    const val OK_LINE = "OK\n"

    fun nextRollLine(value: Int): String = "NEXT:${value.coerceIn(1, 6)}\n"

    fun turnLine(color: PlayerColor): String = "TURN:${color.name}\n"

    fun parseRemoteCommand(rawLine: String): RemoteCommand? {
        val line = rawLine.trim().uppercase()
        if (line == "NEXT:NORMAL") return RemoteCommand.ClearNext
        if (line.startsWith("NEXT:")) {
            val number = line.removePrefix("NEXT:").toIntOrNull()
            if (number != null && number in 1..6) {
                return RemoteCommand.SetNext(number)
            }
        }
        return null
    }

    fun parseGameMessage(rawLine: String): GameMessage? {
        val line = rawLine.trim().uppercase()
        if (line == "OK") return GameMessage.AckOk
        if (line.startsWith("TURN:")) {
            val colorName = line.removePrefix("TURN:")
            val color = runCatching { PlayerColor.valueOf(colorName) }.getOrNull()
            if (color != null) return GameMessage.TurnChanged(color)
        }
        return null
    }

    fun getBluetoothAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    fun hasConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun requiredRuntimePermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.BLUETOOTH_SCAN
            )
        } else {
            emptyArray()
        }
    }
}

sealed interface RemoteCommand {
    data class SetNext(val value: Int) : RemoteCommand
    data object ClearNext : RemoteCommand
}

sealed interface GameMessage {
    data class TurnChanged(val color: PlayerColor) : GameMessage
    data object AckOk : GameMessage
}
