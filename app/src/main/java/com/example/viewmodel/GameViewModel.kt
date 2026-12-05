package com.example.viewmodel

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LudoApplication
import com.example.audio.HapticsManager
import com.example.audio.SoundManager
import com.example.bluetooth.BluetoothGameListener
import com.example.bluetooth.BluetoothRemoteClient
import com.example.bluetooth.RemoteConnectionStatus
import com.example.bluetooth.RemoteUiState
import com.example.data.GamePersistence
import com.example.game.DiceBounds
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.Player
import com.example.game.PlayerColor
import com.example.game.RollOverrideHolder
import com.example.game.rollDice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppScreen {
    SPLASH,
    HOME,
    PLAYER_SELECTION,
    GAME,
    WINNER,
    HOW_TO_PLAY,
    REMOTE
}

/**
 * Single immutable animation descriptor for an entire multi-cell token hop path.
 * Emitted ONCE per move so the moving pawn animates all steps locally on its GPU graphicsLayer
 * without recomposing the board or screen between steps.
 */
@Immutable
data class TokenPathAnimation(
    val color: PlayerColor,
    val tokenId: Int,
    val startProgress: Int,
    val steps: List<Int>,
    val animKey: Int
)

@Immutable
data class CaptureReturnAnimation(
    val color: PlayerColor,
    val tokenId: Int,
    val fromProgress: Int,
    val animKey: Int
)

@Immutable
data class LudoUiState(
    val currentScreen: AppScreen = AppScreen.SPLASH,
    val returnScreenFromRules: AppScreen = AppScreen.HOME,
    val selectedPlayerCount: Int = 4,
    val playerNames: Map<PlayerColor, String> = mapOf(
        PlayerColor.RED to "Red",
        PlayerColor.GREEN to "Green",
        PlayerColor.YELLOW to "Yellow",
        PlayerColor.BLUE to "Blue"
    ),
    val gameState: GameState? = null,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val hasSavedGame: Boolean = false,
    val isPaused: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showExitConfirmDialog: Boolean = false,
    val diceTargetValue: Int = 1,
    val isDiceRolling: Boolean = false,
    val diceRollTrigger: Int = 0,
    val activePathAnimation: TokenPathAnimation? = null,
    val activeCaptureAnimations: List<CaptureReturnAnimation> = emptyList()
) {
    val activeSelectionColors: List<PlayerColor>
        get() = when (selectedPlayerCount) {
            2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
            3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
            else -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
        }
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val engine = GameEngine()
    private val persistence = GamePersistence(application.applicationContext)
    private val soundManager: SoundManager = (application as? LudoApplication)?.soundManager
        ?: SoundManager(application.applicationContext)
    private val hapticsManager: HapticsManager = (application as? LudoApplication)?.hapticsManager
        ?: HapticsManager(application.applicationContext)
    private val overrideHolder = RollOverrideHolder()

    private val bluetoothListener = BluetoothGameListener(
        context = application.applicationContext,
        overrideHolder = overrideHolder,
        currentTurnProvider = { _uiState.value.gameState?.currentPlayer?.color }
    )
    private val remoteClient = BluetoothRemoteClient(application.applicationContext)

    private val _uiState = MutableStateFlow(LudoUiState())
    val uiState: StateFlow<LudoUiState> = _uiState.asStateFlow()

    val remoteUiState: StateFlow<RemoteUiState> = remoteClient.state

    private var actionJob: Job? = null
    private var pathAnimCounter: Int = 0
    private var captureCounter: Int = 0

    init {
        viewModelScope.launch {
            persistence.soundEnabledFlow.collectLatest { enabled ->
                soundManager.isSoundEnabled = enabled
                _uiState.update { it.copy(soundEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            persistence.vibrationEnabledFlow.collectLatest { enabled ->
                hapticsManager.isVibrationEnabled = enabled
                _uiState.update { it.copy(vibrationEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            persistence.hasSavedGameFlow.collectLatest { hasSaved ->
                _uiState.update { it.copy(hasSavedGame = hasSaved) }
            }
        }
        viewModelScope.launch {
            var lastAck = 0
            remoteClient.state.collectLatest { remoteState ->
                if (remoteState.ackCounter > lastAck) {
                    lastAck = remoteState.ackCounter
                    hapticsManager.vibrateRemoteAck()
                }
            }
        }
        viewModelScope.launch {
            delay(SPLASH_DURATION_MS)
            _uiState.update { state ->
                if (state.currentScreen == AppScreen.SPLASH) {
                    state.copy(currentScreen = AppScreen.HOME)
                } else {
                    state
                }
            }
        }
    }

    fun playTokenStepSound() {
        soundManager.playTokenStep()
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundManager.isSoundEnabled = next
        _uiState.update { it.copy(soundEnabled = next) }
        viewModelScope.launch {
            persistence.setSoundEnabled(next)
        }
    }

    fun toggleVibration() {
        val next = !_uiState.value.vibrationEnabled
        hapticsManager.isVibrationEnabled = next
        _uiState.update { it.copy(vibrationEnabled = next) }
        viewModelScope.launch {
            persistence.setVibrationEnabled(next)
        }
    }

    fun setSettingsDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = visible) }
    }

    fun setExitConfirmDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showExitConfirmDialog = visible) }
    }

    fun openHowToPlay() {
        _uiState.update { state ->
            state.copy(
                returnScreenFromRules = state.currentScreen,
                currentScreen = AppScreen.HOW_TO_PLAY
            )
        }
    }

    fun closeHowToPlay() {
        _uiState.update { state ->
            state.copy(currentScreen = state.returnScreenFromRules)
        }
    }

    fun openPlayerSelection() {
        _uiState.update { it.copy(currentScreen = AppScreen.PLAYER_SELECTION) }
    }

    fun openRemoteScreen() {
        bluetoothListener.stop()
        _uiState.update { it.copy(currentScreen = AppScreen.REMOTE) }
        val ready = remoteClient.refreshPairedDevices()
        if (ready && remoteClient.state.value.status == RemoteConnectionStatus.DISCONNECTED) {
            viewModelScope.launch {
                val saved = persistence.loadLastRemoteDevice()
                if (saved != null) {
                    val paired = remoteClient.state.value.pairedDevices
                    if (paired.any { it.address == saved.address }) {
                        remoteClient.connect(viewModelScope, saved.address, saved.name)
                    }
                }
            }
        }
    }

    fun closeRemoteScreen() {
        remoteClient.disconnect(clearError = true)
        _uiState.update { it.copy(currentScreen = AppScreen.HOME) }
    }

    fun refreshRemotePairedDevices(autoConnectRemembered: Boolean = false) {
        val ready = remoteClient.refreshPairedDevices()
        if (ready && autoConnectRemembered && remoteClient.state.value.status == RemoteConnectionStatus.DISCONNECTED) {
            viewModelScope.launch {
                val saved = persistence.loadLastRemoteDevice()
                if (saved != null && remoteClient.state.value.pairedDevices.any { it.address == saved.address }) {
                    remoteClient.connect(viewModelScope, saved.address, saved.name)
                }
            }
        }
    }

    fun connectRemoteDevice(address: String, name: String) {
        viewModelScope.launch {
            persistence.saveLastRemoteDevice(address, name)
        }
        remoteClient.connect(viewModelScope, address, name)
    }

    fun disconnectRemoteDevice() {
        remoteClient.disconnect(clearError = true)
    }

    fun sendRemoteNumber(value: Int) {
        hapticsManager.vibrateRemotePress()
        remoteClient.sendNextRoll(viewModelScope, value)
    }

    fun sendRemoteNormal() {
        hapticsManager.vibrateRemotePress()
        remoteClient.sendNormal(viewModelScope)
    }

    fun navigateHome() {
        cancelRunningAction()
        bluetoothListener.stop()
        overrideHolder.clear()
        val currentGame = _uiState.value.gameState
        if (currentGame != null && currentGame.phase != GamePhase.GAME_OVER) {
            viewModelScope.launch {
                persistence.saveGameState(currentGame)
            }
        }
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.HOME,
                isPaused = false,
                showExitConfirmDialog = false,
                isDiceRolling = false,
                activePathAnimation = null,
                activeCaptureAnimations = emptyList()
            )
        }
    }

    fun selectPlayerCount(count: Int) {
        if (count !in 2..4) return
        _uiState.update { it.copy(selectedPlayerCount = count) }
    }

    fun updatePlayerName(color: PlayerColor, name: String) {
        val trimmed = name.take(14)
        _uiState.update { state ->
            state.copy(playerNames = state.playerNames + (color to trimmed))
        }
    }

    fun startNewGame() {
        cancelRunningAction()
        overrideHolder.clear()
        val current = _uiState.value
        val colors = engine.activeColorsForPlayerCount(current.selectedPlayerCount)
        val players = colors.map { color ->
            val raw = current.playerNames[color]?.trim().orEmpty()
            Player(color = color, name = raw.ifEmpty { color.defaultName })
        }
        val freshGame = engine.createNewGame(players)
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAME,
                gameState = freshGame,
                isPaused = false,
                showExitConfirmDialog = false,
                diceTargetValue = 1,
                isDiceRolling = false,
                activePathAnimation = null,
                activeCaptureAnimations = emptyList()
            )
        }
        bluetoothListener.start(viewModelScope)
        bluetoothListener.sendTurn(viewModelScope, freshGame.currentPlayer.color)
        viewModelScope.launch {
            persistence.saveGameState(freshGame)
        }
    }

    fun resumeSavedGame() {
        cancelRunningAction()
        overrideHolder.clear()
        viewModelScope.launch {
            val saved = persistence.loadGameState()
            if (saved != null && saved.phase != GamePhase.GAME_OVER) {
                _uiState.update {
                    it.copy(
                        currentScreen = AppScreen.GAME,
                        gameState = saved,
                        selectedPlayerCount = saved.players.size,
                        playerNames = it.playerNames + saved.players.associate { p -> p.color to p.name },
                        isPaused = false,
                        showExitConfirmDialog = false,
                        diceTargetValue = saved.diceValue,
                        isDiceRolling = false,
                        activePathAnimation = null,
                        activeCaptureAnimations = emptyList()
                    )
                }
                bluetoothListener.start(viewModelScope)
                bluetoothListener.sendTurn(viewModelScope, saved.currentPlayer.color)
            } else {
                persistence.clearSavedGame()
                openPlayerSelection()
            }
        }
    }

    fun restartCurrentGame() {
        val players = _uiState.value.gameState?.players ?: return
        cancelRunningAction()
        overrideHolder.clear()
        val freshGame = engine.createNewGame(players)
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.GAME,
                gameState = freshGame,
                isPaused = false,
                showExitConfirmDialog = false,
                diceTargetValue = 1,
                isDiceRolling = false,
                activePathAnimation = null,
                activeCaptureAnimations = emptyList()
            )
        }
        bluetoothListener.start(viewModelScope)
        bluetoothListener.sendTurn(viewModelScope, freshGame.currentPlayer.color)
        viewModelScope.launch {
            persistence.saveGameState(freshGame)
        }
    }

    fun setPaused(paused: Boolean) {
        _uiState.update { it.copy(isPaused = paused) }
    }

    fun onDiceTapped(touchX: Float, touchY: Float, diceBounds: DiceBounds) {
        val snapshot = _uiState.value
        val state = snapshot.gameState ?: return
        if (snapshot.isPaused || snapshot.showExitConfirmDialog || snapshot.isDiceRolling || actionJob?.isActive == true) return
        if (state.phase != GamePhase.WAITING_FOR_ROLL || state.phase == GamePhase.GAME_OVER) return

        val finalRoll = rollDice(
            touchX = touchX,
            touchY = touchY,
            diceBounds = diceBounds,
            overrideHolder = overrideHolder
        )

        actionJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    gameState = state.copy(phase = GamePhase.ROLLING),
                    diceTargetValue = finalRoll,
                    isDiceRolling = true,
                    diceRollTrigger = it.diceRollTrigger + 1
                )
            }
            soundManager.playDiceRoll()
            hapticsManager.vibrateDiceRoll()

            delay(DICE_ROLL_DURATION_MS)

            val rollResult = engine.applyRoll(state, finalRoll)
            _uiState.update {
                it.copy(
                    gameState = rollResult.newState,
                    diceTargetValue = finalRoll,
                    isDiceRolling = false
                )
            }

            when {
                rollResult.threeSixesBust || rollResult.noLegalMoves -> {
                    delay(AUTO_PASS_DELAY_MS)
                    val latest = _uiState.value.gameState ?: return@launch
                    if (latest.phase != GamePhase.GAME_OVER) {
                        val passed = engine.passTurn(latest)
                        _uiState.update { it.copy(gameState = passed) }
                        bluetoothListener.sendTurn(viewModelScope, passed.currentPlayer.color)
                        persistence.saveGameState(passed)
                    }
                }
                rollResult.legalTokenIds.size == 1 -> {
                    delay(SINGLE_TOKEN_AUTO_MOVE_DELAY_MS)
                    val onlyTokenId = rollResult.legalTokenIds.first()
                    executeTokenMove(rollResult.newState, rollResult.newState.currentPlayer.color, onlyTokenId)
                }
            }
        }
    }

    fun onTokenTapped(color: PlayerColor, tokenId: Int) {
        val snapshot = _uiState.value
        val state = snapshot.gameState ?: return
        if (snapshot.isPaused || snapshot.showExitConfirmDialog || actionJob?.isActive == true) return
        if (state.phase != GamePhase.WAITING_FOR_MOVE) return
        if (state.currentPlayer.color != color) return
        if (tokenId !in state.legalTokenIds) return

        actionJob = viewModelScope.launch {
            executeTokenMove(state, color, tokenId)
        }
    }

    private suspend fun executeTokenMove(
        state: GameState,
        color: PlayerColor,
        tokenId: Int
    ) {
        val startToken = state.tokens.firstOrNull { it.color == color && it.id == tokenId } ?: return
        val moveResult = engine.applyMove(state, tokenId)
        val previousTurnColor = state.currentPlayer.color

        pathAnimCounter += 1
        val pathAnim = TokenPathAnimation(
            color = color,
            tokenId = tokenId,
            startProgress = startToken.progress,
            steps = moveResult.pathProgressSteps,
            animKey = pathAnimCounter
        )

        // Single state emission for the entire multi-cell hop sequence (zero mid-move recompositions)
        _uiState.update {
            it.copy(
                gameState = state.copy(
                    phase = GamePhase.ANIMATING_MOVE,
                    legalTokenIds = emptyList()
                ),
                activePathAnimation = pathAnim
            )
        }

        delay(STEP_ANIMATION_MS * moveResult.pathProgressSteps.size + 16L)

        // Apply landed token position and animate any captured opponent returning to yard
        if (moveResult.capturedTokens.isNotEmpty()) {
            soundManager.playCapture()
            hapticsManager.vibrateCapture()
            val landedOnlyTokens = state.tokens.map { t ->
                if (t.color == color && t.id == tokenId) {
                    t.copy(progress = moveResult.pathProgressSteps.last())
                } else {
                    t
                }
            }
            val captureAnims = moveResult.capturedTokens.map { cap ->
                captureCounter += 1
                CaptureReturnAnimation(
                    color = cap.color,
                    tokenId = cap.tokenId,
                    fromProgress = cap.fromProgress,
                    animKey = captureCounter
                )
            }
            _uiState.update {
                it.copy(
                    gameState = it.gameState?.copy(tokens = landedOnlyTokens),
                    activePathAnimation = null,
                    activeCaptureAnimations = captureAnims
                )
            }
            delay(CAPTURE_RETURN_DURATION_MS + 16L)
        }

        _uiState.update {
            it.copy(
                activePathAnimation = null,
                activeCaptureAnimations = emptyList(),
                gameState = moveResult.newState
            )
        }

        if (moveResult.newState.currentPlayer.color != previousTurnColor && !moveResult.matchCompleted) {
            bluetoothListener.sendTurn(viewModelScope, moveResult.newState.currentPlayer.color)
        }

        when {
            moveResult.matchCompleted -> {
                soundManager.playWin()
                hapticsManager.vibrateWin()
                bluetoothListener.stop()
                persistence.clearSavedGame()
                delay(WIN_TRANSITION_DELAY_MS)
                _uiState.update { it.copy(currentScreen = AppScreen.WINNER) }
            }
            moveResult.reachedHome -> {
                soundManager.playHome()
                hapticsManager.vibrateHome()
                persistence.saveGameState(moveResult.newState)
            }
            else -> {
                persistence.saveGameState(moveResult.newState)
            }
        }
    }

    private fun cancelRunningAction() {
        actionJob?.cancel()
        actionJob = null
    }

    override fun onCleared() {
        super.onCleared()
        bluetoothListener.stop()
        remoteClient.disconnect(clearError = true)
    }

    companion object {
        private const val SPLASH_DURATION_MS = 2000L
        const val DICE_ROLL_DURATION_MS = 600L
        const val STEP_ANIMATION_MS = 155L
        const val CAPTURE_RETURN_DURATION_MS = 340L
        private const val SINGLE_TOKEN_AUTO_MOVE_DELAY_MS = 240L
        private const val AUTO_PASS_DELAY_MS = 900L
        private const val WIN_TRANSITION_DELAY_MS = 550L
    }
}
