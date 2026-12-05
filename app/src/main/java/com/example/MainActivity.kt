package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.SettingsDialog
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowToPlayScreen
import com.example.ui.screens.PlayerSelectionScreen
import com.example.ui.screens.RemoteScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WinnerScreen
import com.example.ui.theme.LudoTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            LudoTheme {
                LudoApp()
            }
        }
    }
}

@Composable
private fun LudoApp(
    viewModel: GameViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val remoteState by viewModel.remoteUiState.collectAsStateWithLifecycle()

    Crossfade(
        targetState = uiState.currentScreen,
        animationSpec = tween(durationMillis = 240),
        label = "screen_transition"
    ) { screen ->
        when (screen) {
            AppScreen.SPLASH -> {
                SplashScreen()
            }
            AppScreen.HOME -> {
                HomeScreen(
                    soundEnabled = uiState.soundEnabled,
                    hasSavedGame = uiState.hasSavedGame,
                    onPlayWithFriends = viewModel::openPlayerSelection,
                    onResumeGame = viewModel::resumeSavedGame,
                    onToggleSound = viewModel::toggleSound,
                    onOpenSettings = { viewModel.setSettingsDialogVisible(true) },
                    onOpenHowToPlay = viewModel::openHowToPlay,
                    onOpenRemote = viewModel::openRemoteScreen
                )
            }
            AppScreen.PLAYER_SELECTION -> {
                PlayerSelectionScreen(
                    selectedPlayerCount = uiState.selectedPlayerCount,
                    activeColors = uiState.activeSelectionColors,
                    playerNames = uiState.playerNames,
                    soundEnabled = uiState.soundEnabled,
                    onSelectPlayerCount = viewModel::selectPlayerCount,
                    onPlayerNameChange = viewModel::updatePlayerName,
                    onStartGame = viewModel::startNewGame,
                    onToggleSound = viewModel::toggleSound,
                    onBack = viewModel::navigateHome
                )
            }
            AppScreen.GAME -> {
                val gameState = uiState.gameState
                if (gameState != null) {
                    GameScreen(
                        gameState = gameState,
                        diceTargetValue = uiState.diceTargetValue,
                        diceRollTrigger = uiState.diceRollTrigger,
                        isDiceRolling = uiState.isDiceRolling,
                        activePathAnimation = uiState.activePathAnimation,
                        activeCaptureAnimations = uiState.activeCaptureAnimations,
                        soundEnabled = uiState.soundEnabled,
                        vibrationEnabled = uiState.vibrationEnabled,
                        isPaused = uiState.isPaused,
                        showExitConfirm = uiState.showExitConfirmDialog,
                        onDiceTapped = viewModel::onDiceTapped,
                        onTokenTapped = viewModel::onTokenTapped,
                        onStepSound = viewModel::playTokenStepSound,
                        onPauseClick = { viewModel.setPaused(true) },
                        onResumeClick = { viewModel.setPaused(false) },
                        onRestartClick = viewModel::restartCurrentGame,
                        onHowToPlayClick = viewModel::openHowToPlay,
                        onRequestExitConfirm = { viewModel.setExitConfirmDialogVisible(true) },
                        onDismissExitConfirm = { viewModel.setExitConfirmDialogVisible(false) },
                        onConfirmExit = viewModel::navigateHome,
                        onToggleSound = viewModel::toggleSound,
                        onToggleVibration = viewModel::toggleVibration
                    )
                } else {
                    HomeScreen(
                        soundEnabled = uiState.soundEnabled,
                        hasSavedGame = uiState.hasSavedGame,
                        onPlayWithFriends = viewModel::openPlayerSelection,
                        onResumeGame = viewModel::resumeSavedGame,
                        onToggleSound = viewModel::toggleSound,
                        onOpenSettings = { viewModel.setSettingsDialogVisible(true) },
                        onOpenHowToPlay = viewModel::openHowToPlay,
                        onOpenRemote = viewModel::openRemoteScreen
                    )
                }
            }
            AppScreen.WINNER -> {
                val gameState = uiState.gameState
                if (gameState != null) {
                    WinnerScreen(
                        gameState = gameState,
                        onPlayAgain = viewModel::restartCurrentGame,
                        onHome = viewModel::navigateHome
                    )
                } else {
                    HomeScreen(
                        soundEnabled = uiState.soundEnabled,
                        hasSavedGame = uiState.hasSavedGame,
                        onPlayWithFriends = viewModel::openPlayerSelection,
                        onResumeGame = viewModel::resumeSavedGame,
                        onToggleSound = viewModel::toggleSound,
                        onOpenSettings = { viewModel.setSettingsDialogVisible(true) },
                        onOpenHowToPlay = viewModel::openHowToPlay,
                        onOpenRemote = viewModel::openRemoteScreen
                    )
                }
            }
            AppScreen.HOW_TO_PLAY -> {
                HowToPlayScreen(onBack = viewModel::closeHowToPlay)
            }
            AppScreen.REMOTE -> {
                RemoteScreen(
                    remoteState = remoteState,
                    onRefreshDevices = viewModel::refreshRemotePairedDevices,
                    onConnectDevice = viewModel::connectRemoteDevice,
                    onDisconnect = viewModel::disconnectRemoteDevice,
                    onSendNumber = viewModel::sendRemoteNumber,
                    onSendNormal = viewModel::sendRemoteNormal,
                    onBack = viewModel::closeRemoteScreen
                )
            }
        }
    }

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            soundEnabled = uiState.soundEnabled,
            vibrationEnabled = uiState.vibrationEnabled,
            onToggleSound = viewModel::toggleSound,
            onToggleVibration = viewModel::toggleVibration,
            onDismiss = { viewModel.setSettingsDialogVisible(false) }
        )
    }
}
