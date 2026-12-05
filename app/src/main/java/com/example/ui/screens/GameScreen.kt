package com.example.ui.screens

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.game.DiceBounds
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.Player
import com.example.game.PlayerColor
import com.example.game.TurnEvent
import com.example.ui.components.LudoBoardCanvas
import com.example.ui.components.LudoDice
import com.example.ui.components.LudoGameButton
import com.example.ui.components.LudoTabletopBackground
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDark
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoBlueDark
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoRedDark
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCreamText
import com.example.ui.theme.TableCardBorder
import com.example.ui.theme.TableCardSurface
import com.example.ui.theme.TableNavyDeep
import com.example.ui.theme.TableNavyMid
import com.example.ui.theme.darkColor
import com.example.ui.theme.lightColor
import com.example.ui.theme.primaryColor
import com.example.viewmodel.CaptureReturnAnimation
import com.example.viewmodel.TokenPathAnimation

@Composable
fun GameScreen(
    gameState: GameState,
    diceTargetValue: Int,
    diceRollTrigger: Int,
    isDiceRolling: Boolean,
    activePathAnimation: TokenPathAnimation?,
    activeCaptureAnimations: List<CaptureReturnAnimation>,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    isPaused: Boolean,
    showExitConfirm: Boolean,
    onDiceTapped: (Float, Float, DiceBounds) -> Unit,
    onTokenTapped: (PlayerColor, Int) -> Unit,
    onStepSound: () -> Unit,
    onPauseClick: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onHowToPlayClick: () -> Unit,
    onRequestExitConfirm: () -> Unit,
    onDismissExitConfirm: () -> Unit,
    onConfirmExit: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Keep screen awake during active game
    DisposableEffect(context) {
        val window = (context as? Activity)?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Android back button asks "Exit game?" confirmation
    BackHandler {
        when {
            showExitConfirm -> onDismissExitConfirm()
            isPaused -> onResumeClick()
            else -> onRequestExitConfirm()
        }
    }

    val activeColor = gameState.currentPlayer.color
    val canTapDice = gameState.phase == GamePhase.WAITING_FOR_ROLL &&
        !isDiceRolling &&
        !isPaused &&
        !showExitConfirm

    LudoTabletopBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Pause + Live Turn Status + Sound Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPauseClick,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(TableCardSurface)
                        .border(1.dp, TableCardBorder, CircleShape)
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Pause,
                        contentDescription = stringResource(R.string.cd_pause),
                        tint = PureWhite
                    )
                }

                TurnStatusPill(
                    gameState = gameState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                )

                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(TableCardSurface)
                        .border(1.dp, TableCardBorder, CircleShape)
                        .testTag("game_sound_button")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = if (soundEnabled) AccentGold else MutedBlueText
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.45f))

            // Top Corner Players: Red (Top-Left) & Green (Top-Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerCornerPanel(
                    color = PlayerColor.RED,
                    player = gameState.playerByColor(PlayerColor.RED),
                    finishedCount = gameState.finishedCount(PlayerColor.RED),
                    rank = gameState.rankOf(PlayerColor.RED),
                    isActive = activeColor == PlayerColor.RED && gameState.phase != GamePhase.GAME_OVER,
                    alignRight = false,
                    diceTargetValue = diceTargetValue,
                    diceRollTrigger = diceRollTrigger,
                    isDiceRolling = isDiceRolling,
                    canTapDice = canTapDice && activeColor == PlayerColor.RED,
                    onDiceTapped = onDiceTapped,
                    modifier = Modifier.weight(1f)
                )
                PlayerCornerPanel(
                    color = PlayerColor.GREEN,
                    player = gameState.playerByColor(PlayerColor.GREEN),
                    finishedCount = gameState.finishedCount(PlayerColor.GREEN),
                    rank = gameState.rankOf(PlayerColor.GREEN),
                    isActive = activeColor == PlayerColor.GREEN && gameState.phase != GamePhase.GAME_OVER,
                    alignRight = true,
                    diceTargetValue = diceTargetValue,
                    diceRollTrigger = diceRollTrigger,
                    isDiceRolling = isDiceRolling,
                    canTapDice = canTapDice && activeColor == PlayerColor.GREEN,
                    onDiceTapped = onDiceTapped,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Center Square Cached Ludo Board
            LudoBoardCanvas(
                gameState = gameState,
                activePathAnimation = activePathAnimation,
                activeCaptureAnimations = activeCaptureAnimations,
                onTokenTapped = onTokenTapped,
                onStepSound = onStepSound,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Corner Players: Blue (Bottom-Left) & Yellow (Bottom-Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerCornerPanel(
                    color = PlayerColor.BLUE,
                    player = gameState.playerByColor(PlayerColor.BLUE),
                    finishedCount = gameState.finishedCount(PlayerColor.BLUE),
                    rank = gameState.rankOf(PlayerColor.BLUE),
                    isActive = activeColor == PlayerColor.BLUE && gameState.phase != GamePhase.GAME_OVER,
                    alignRight = false,
                    diceTargetValue = diceTargetValue,
                    diceRollTrigger = diceRollTrigger,
                    isDiceRolling = isDiceRolling,
                    canTapDice = canTapDice && activeColor == PlayerColor.BLUE,
                    onDiceTapped = onDiceTapped,
                    modifier = Modifier.weight(1f)
                )
                PlayerCornerPanel(
                    color = PlayerColor.YELLOW,
                    player = gameState.playerByColor(PlayerColor.YELLOW),
                    finishedCount = gameState.finishedCount(PlayerColor.YELLOW),
                    rank = gameState.rankOf(PlayerColor.YELLOW),
                    isActive = activeColor == PlayerColor.YELLOW && gameState.phase != GamePhase.GAME_OVER,
                    alignRight = true,
                    diceTargetValue = diceTargetValue,
                    diceRollTrigger = diceRollTrigger,
                    isDiceRolling = isDiceRolling,
                    canTapDice = canTapDice && activeColor == PlayerColor.YELLOW,
                    onDiceTapped = onDiceTapped,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.weight(0.55f))
        }

        if (isPaused) {
            PauseMenuDialog(
                soundEnabled = soundEnabled,
                vibrationEnabled = vibrationEnabled,
                onToggleSound = onToggleSound,
                onToggleVibration = onToggleVibration,
                onHowToPlay = {
                    onResumeClick()
                    onHowToPlayClick()
                },
                onResume = onResumeClick,
                onRestart = onRestartClick,
                onExit = onConfirmExit
            )
        }

        if (showExitConfirm) {
            AlertDialog(
                onDismissRequest = onDismissExitConfirm,
                containerColor = TableCardSurface,
                titleContentColor = AccentGold,
                textContentColor = SoftCreamText,
                title = {
                    Text(
                        text = stringResource(R.string.exit_confirm_title),
                        style = MaterialTheme.typography.headlineMedium
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.exit_confirm_message),
                        style = MaterialTheme.typography.bodyLarge
                    )
                },
                confirmButton = {
                    Button(
                        onClick = onConfirmExit,
                        colors = ButtonDefaults.buttonColors(containerColor = LudoRed),
                        modifier = Modifier.testTag("exit_confirm_yes")
                    ) {
                        Text(text = stringResource(R.string.exit_confirm_leave), color = PureWhite)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = onDismissExitConfirm,
                        modifier = Modifier.testTag("exit_confirm_stay")
                    ) {
                        Text(text = stringResource(R.string.exit_confirm_stay), color = AccentGold)
                    }
                }
            )
        }
    }
}

@Composable
private fun TurnStatusPill(
    gameState: GameState,
    modifier: Modifier = Modifier
) {
    val active = gameState.currentPlayer
    val statusText = when (gameState.turnEvent) {
        TurnEvent.PICK_TOKEN -> stringResource(R.string.turn_move_prompt, active.name, gameState.diceValue)
        TurnEvent.NO_LEGAL_MOVES -> stringResource(R.string.turn_no_moves, active.name, gameState.diceValue)
        TurnEvent.THREE_SIXES -> stringResource(R.string.turn_three_sixes, active.name)
        TurnEvent.EXTRA_TURN_SIX -> "${active.name} — ${stringResource(R.string.turn_extra_six)}"
        TurnEvent.CAPTURED_BONUS -> "${active.name} — ${stringResource(R.string.turn_captured)}"
        TurnEvent.HOME_BONUS -> "${active.name} — ${stringResource(R.string.turn_home_reached)}"
        TurnEvent.NEED_ROLL -> stringResource(R.string.turn_roll_prompt, active.name)
    }

    val shape = RoundedCornerShape(50)
    Row(
        modifier = modifier
            .clip(shape)
            .background(TableCardSurface)
            .border(width = 1.5.dp, color = active.color.primaryColor(), shape = shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(CircleShape)
                .background(active.color.primaryColor())
                .border(1.5.dp, PureWhite, CircleShape)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = SoftCreamText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayerCornerPanel(
    color: PlayerColor,
    player: Player?,
    finishedCount: Int,
    rank: Int?,
    isActive: Boolean,
    alignRight: Boolean,
    diceTargetValue: Int,
    diceRollTrigger: Int,
    isDiceRolling: Boolean,
    canTapDice: Boolean,
    onDiceTapped: (Float, Float, DiceBounds) -> Unit,
    modifier: Modifier = Modifier
) {
    if (player == null) {
        Box(
            modifier = modifier
                .height(78.dp)
                .alpha(0.22f)
                .clip(RoundedCornerShape(16.dp))
                .background(TableCardSurface)
                .border(1.dp, TableCardBorder, RoundedCornerShape(16.dp))
        )
        return
    }

    val glowAlpha: Float
    val arrowBounce: Float
    if (isActive) {
        val pulseTransition = rememberInfiniteTransition(label = "turn_glow_${color.name}")
        val animatedGlow by pulseTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 700, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
        val animatedArrow by pulseTransition.animateFloat(
            initialValue = -2.5f,
            targetValue = 2.5f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 550, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "arrow_bounce"
        )
        glowAlpha = animatedGlow
        arrowBounce = animatedArrow
    } else {
        glowAlpha = 1f
        arrowBounce = 0f
    }

    val shape = RoundedCornerShape(16.dp)
    val borderColor = when {
        rank != null -> AccentGold.copy(alpha = 0.7f)
        isActive -> AccentGold.copy(alpha = glowAlpha)
        else -> color.primaryColor().copy(alpha = 0.45f)
    }
    val borderWidth = if (isActive) 2.5.dp else 1.2.dp

    Row(
        modifier = modifier
            .height(78.dp)
            .clip(shape)
            .background(
                if (isActive) {
                    Brush.horizontalGradient(
                        listOf(color.darkColor().copy(alpha = 0.58f), TableCardSurface)
                    )
                } else {
                    Brush.horizontalGradient(listOf(TableCardSurface, TableCardSurface))
                }
            )
            .border(width = borderWidth, color = borderColor, shape = shape)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (alignRight) Arrangement.End else Arrangement.Start
    ) {
        val infoBlock: @Composable () -> Unit = {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (!alignRight) PlayerPawnDot(color = color)
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isActive) PureWhite else SoftCreamText.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (alignRight) PlayerPawnDot(color = color)
                }

                Spacer(modifier = Modifier.height(3.dp))

                if (isActive) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!alignRight) {
                            Text(
                                text = "▶",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGold,
                                modifier = Modifier.offset(x = arrowBounce.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.your_turn_label),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = AccentGold,
                            maxLines = 1
                        )
                        if (alignRight) {
                            Text(
                                text = "◀",
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGold,
                                modifier = Modifier.offset(x = (-arrowBounce).dp)
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.home_count_format, finishedCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedBlueText
                    )
                }
            }
        }

        val diceSlot: @Composable () -> Unit = {
            Box(
                modifier = Modifier.size(62.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    rank != null -> {
                        val rankText = when (rank) {
                            1 -> stringResource(R.string.rank_1st)
                            2 -> stringResource(R.string.rank_2nd)
                            3 -> stringResource(R.string.rank_3rd)
                            else -> stringResource(R.string.rank_4th)
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(AccentGold.copy(alpha = 0.2f))
                                .border(1.5.dp, AccentGold, RoundedCornerShape(14.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = AccentGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = rankText,
                                style = MaterialTheme.typography.labelSmall,
                                color = AccentGold
                            )
                        }
                    }
                    isActive -> {
                        LudoDice(
                            targetValue = diceTargetValue,
                            rollTrigger = diceRollTrigger,
                            isRolling = isDiceRolling,
                            canTap = canTapDice,
                            accentColor = color.primaryColor(),
                            onTapDice = onDiceTapped,
                            size = 60.dp,
                            testTagName = "dice_${color.name.lowercase()}"
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(TableNavyMid.copy(alpha = 0.7f))
                                .border(
                                    width = 1.dp,
                                    color = color.primaryColor().copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                        )
                    }
                }
            }
        }

        if (alignRight) {
            diceSlot()
            Spacer(modifier = Modifier.width(6.dp))
            infoBlock()
        } else {
            infoBlock()
            Spacer(modifier = Modifier.width(6.dp))
            diceSlot()
        }
    }
}

@Composable
private fun PlayerPawnDot(color: PlayerColor) {
    Box(
        modifier = Modifier
            .size(13.dp)
            .clip(CircleShape)
            .background(PureWhite)
            .padding(2.dp)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(color.lightColor(), color.primaryColor(), color.darkColor())
                )
            )
    )
}

@Composable
private fun PauseMenuDialog(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleVibration: () -> Unit,
    onHowToPlay: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    Dialog(onDismissRequest = onResume) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = TableCardSurface,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, AccentGold.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.pause_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = AccentGold
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TableNavyMid)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            tint = if (soundEnabled) AccentGold else MutedBlueText
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.pause_sound),
                            style = MaterialTheme.typography.titleMedium,
                            color = SoftCreamText
                        )
                    }
                    Switch(
                        checked = soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = LudoGreen
                        ),
                        modifier = Modifier.testTag("pause_sound_switch")
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(TableNavyMid)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Vibration,
                            contentDescription = null,
                            tint = if (vibrationEnabled) AccentGold else MutedBlueText
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.pause_vibration),
                            style = MaterialTheme.typography.titleMedium,
                            color = SoftCreamText
                        )
                    }
                    Switch(
                        checked = vibrationEnabled,
                        onCheckedChange = { onToggleVibration() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = LudoGreen
                        ),
                        modifier = Modifier.testTag("pause_vibration_switch")
                    )
                }

                LudoGameButton(
                    text = stringResource(R.string.pause_resume),
                    icon = Icons.Filled.PlayArrow,
                    topColor = LudoGreen,
                    bottomColor = LudoGreenDark,
                    contentColor = PureWhite,
                    onClick = onResume,
                    testTagName = "pause_resume_button"
                )

                LudoGameButton(
                    text = stringResource(R.string.home_how_to_play),
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    topColor = AccentGold,
                    bottomColor = AccentGoldDark,
                    contentColor = TableNavyDeep,
                    onClick = onHowToPlay,
                    testTagName = "pause_rules_button"
                )

                LudoGameButton(
                    text = stringResource(R.string.pause_restart),
                    icon = Icons.Filled.Refresh,
                    topColor = LudoBlue,
                    bottomColor = LudoBlueDark,
                    contentColor = PureWhite,
                    onClick = onRestart,
                    testTagName = "pause_restart_button"
                )

                LudoGameButton(
                    text = stringResource(R.string.pause_exit),
                    icon = Icons.AutoMirrored.Filled.ExitToApp,
                    topColor = LudoRed,
                    bottomColor = LudoRedDark,
                    contentColor = PureWhite,
                    onClick = onExit,
                    testTagName = "pause_exit_button"
                )
            }
        }
    }
}
