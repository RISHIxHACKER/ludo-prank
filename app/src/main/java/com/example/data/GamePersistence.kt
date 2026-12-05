package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.Player
import com.example.game.PlayerColor
import com.example.game.Token
import com.example.game.TurnEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val Context.ludoDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ludo_offline_state"
)

data class SavedRemoteDevice(
    val address: String,
    val name: String
)

class GamePersistence(private val context: Context) {

    private val soundEnabledKey = booleanPreferencesKey("sound_enabled")
    private val vibrationEnabledKey = booleanPreferencesKey("vibration_enabled")
    private val savedGameKey = stringPreferencesKey("saved_game_json")
    private val lastRemoteAddressKey = stringPreferencesKey("last_remote_address")
    private val lastRemoteNameKey = stringPreferencesKey("last_remote_name")

    val soundEnabledFlow: Flow<Boolean> = context.ludoDataStore.data.map { prefs ->
        prefs[soundEnabledKey] ?: true
    }

    val vibrationEnabledFlow: Flow<Boolean> = context.ludoDataStore.data.map { prefs ->
        prefs[vibrationEnabledKey] ?: true
    }

    val hasSavedGameFlow: Flow<Boolean> = context.ludoDataStore.data.map { prefs ->
        !prefs[savedGameKey].isNullOrBlank()
    }

    suspend fun setSoundEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.ludoDataStore.edit { prefs ->
            prefs[soundEnabledKey] = enabled
        }
    }

    suspend fun setVibrationEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        context.ludoDataStore.edit { prefs ->
            prefs[vibrationEnabledKey] = enabled
        }
    }

    suspend fun saveLastRemoteDevice(address: String, name: String) = withContext(Dispatchers.IO) {
        context.ludoDataStore.edit { prefs ->
            prefs[lastRemoteAddressKey] = address
            prefs[lastRemoteNameKey] = name
        }
    }

    suspend fun loadLastRemoteDevice(): SavedRemoteDevice? = withContext(Dispatchers.IO) {
        val prefs = context.ludoDataStore.data.first()
        val address = prefs[lastRemoteAddressKey] ?: return@withContext null
        val name = prefs[lastRemoteNameKey] ?: address
        SavedRemoteDevice(address = address, name = name)
    }

    suspend fun saveGameState(state: GameState) = withContext(Dispatchers.IO) {
        val json = serializeGameState(state)
        context.ludoDataStore.edit { prefs ->
            prefs[savedGameKey] = json
        }
    }

    suspend fun loadGameState(): GameState? = withContext(Dispatchers.IO) {
        val raw = context.ludoDataStore.data.first()[savedGameKey] ?: return@withContext null
        runCatching { deserializeGameState(raw) }.getOrNull()
    }

    suspend fun clearSavedGame() = withContext(Dispatchers.IO) {
        context.ludoDataStore.edit { prefs ->
            prefs.remove(savedGameKey)
        }
    }

    private fun serializeGameState(state: GameState): String {
        val root = JSONObject()
        val playersArray = JSONArray()
        state.players.forEach { player ->
            playersArray.put(
                JSONObject().apply {
                    put("color", player.color.name)
                    put("name", player.name)
                }
            )
        }
        val tokensArray = JSONArray()
        state.tokens.forEach { token ->
            tokensArray.put(
                JSONObject().apply {
                    put("color", token.color.name)
                    put("id", token.id)
                    put("progress", token.progress)
                }
            )
        }
        val legalArray = JSONArray()
        state.legalTokenIds.forEach { legalArray.put(it) }

        val rankingsArray = JSONArray()
        state.rankings.forEach { rankingsArray.put(it.name) }

        val safePhase = when (state.phase) {
            GamePhase.ROLLING, GamePhase.ANIMATING_MOVE -> GamePhase.WAITING_FOR_ROLL
            else -> state.phase
        }

        root.put("players", playersArray)
        root.put("tokens", tokensArray)
        root.put("currentPlayerIndex", state.currentPlayerIndex)
        root.put("diceValue", state.diceValue)
        root.put("hasRolledThisTurn", state.hasRolledThisTurn && safePhase == GamePhase.WAITING_FOR_MOVE)
        root.put("consecutiveSixes", state.consecutiveSixes)
        root.put("phase", safePhase.name)
        root.put("legalTokenIds", if (safePhase == GamePhase.WAITING_FOR_MOVE) legalArray else JSONArray())
        root.put("rankings", rankingsArray)
        root.put("winner", state.winner?.name ?: JSONObject.NULL)
        root.put("turnEvent", state.turnEvent.name)
        return root.toString()
    }

    private fun deserializeGameState(raw: String): GameState? {
        val root = JSONObject(raw)
        val playersArray = root.getJSONArray("players")
        val players = mutableListOf<Player>()
        for (i in 0 until playersArray.length()) {
            val obj = playersArray.getJSONObject(i)
            players.add(
                Player(
                    color = PlayerColor.valueOf(obj.getString("color")),
                    name = obj.getString("name")
                )
            )
        }
        if (players.size !in 2..4) return null

        val tokensArray = root.getJSONArray("tokens")
        val tokens = mutableListOf<Token>()
        for (i in 0 until tokensArray.length()) {
            val obj = tokensArray.getJSONObject(i)
            tokens.add(
                Token(
                    color = PlayerColor.valueOf(obj.getString("color")),
                    id = obj.getInt("id"),
                    progress = obj.getInt("progress")
                )
            )
        }

        val legalArray = root.optJSONArray("legalTokenIds") ?: JSONArray()
        val legalIds = mutableListOf<Int>()
        for (i in 0 until legalArray.length()) {
            legalIds.add(legalArray.getInt(i))
        }

        val rankingsArray = root.optJSONArray("rankings") ?: JSONArray()
        val rankings = mutableListOf<PlayerColor>()
        for (i in 0 until rankingsArray.length()) {
            runCatching { PlayerColor.valueOf(rankingsArray.getString(i)) }.getOrNull()?.let {
                rankings.add(it)
            }
        }

        val winnerStr = root.optString("winner", "")
        val winner = if (winnerStr.isNotEmpty() && winnerStr != "null") {
            runCatching { PlayerColor.valueOf(winnerStr) }.getOrNull()
        } else {
            null
        }

        return GameState(
            players = players,
            tokens = tokens,
            currentPlayerIndex = root.getInt("currentPlayerIndex").coerceIn(0, players.lastIndex),
            diceValue = root.optInt("diceValue", 1).coerceIn(1, 6),
            hasRolledThisTurn = root.optBoolean("hasRolledThisTurn", false),
            consecutiveSixes = root.optInt("consecutiveSixes", 0).coerceIn(0, 2),
            phase = runCatching { GamePhase.valueOf(root.getString("phase")) }
                .getOrDefault(GamePhase.WAITING_FOR_ROLL),
            legalTokenIds = legalIds,
            rankings = rankings,
            winner = winner,
            turnEvent = runCatching { TurnEvent.valueOf(root.optString("turnEvent", TurnEvent.NEED_ROLL.name)) }
                .getOrDefault(TurnEvent.NEED_ROLL)
        )
    }
}
