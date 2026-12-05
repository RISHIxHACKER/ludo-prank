package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.GameState
import com.example.ui.components.ConfettiOverlay
import com.example.ui.components.LudoGameButton
import com.example.ui.components.LudoTabletopBackground
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDark
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoGreenDark
import com.example.ui.theme.MutedBlueText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCreamText
import com.example.ui.theme.TableCardBorder
import com.example.ui.theme.TableCardSurface
import com.example.ui.theme.TableNavyDeep
import com.example.ui.theme.darkColor
import com.example.ui.theme.lightColor
import com.example.ui.theme.primaryColor

@Composable
fun WinnerScreen(
    gameState: GameState,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onHome)

    val winnerColor = gameState.rankings.firstOrNull() ?: gameState.winner ?: gameState.currentPlayer.color
    val winnerPlayer = gameState.playerByColor(winnerColor) ?: gameState.currentPlayer

    val orderedPlayers = buildList {
        gameState.rankings.forEach { color ->
            gameState.playerByColor(color)?.let { add(it) }
        }
        gameState.players
            .filter { p -> p.color !in gameState.rankings }
            .sortedByDescending { gameState.finishedCount(it.color) }
            .forEach { add(it) }
    }

    LudoTabletopBackground(modifier = modifier) {
        ConfettiOverlay()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(118.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    winnerColor.lightColor(),
                                    winnerColor.primaryColor(),
                                    winnerColor.darkColor()
                                )
                            )
                        )
                        .border(width = 4.dp, color = AccentGold, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(62.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.winner_banner),
                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = AccentGold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.winner_congrats, winnerPlayer.name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 1st / 2nd / 3rd / 4th Podium Standings
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(TableCardSurface.copy(alpha = 0.92f))
                        .border(1.5.dp, TableCardBorder, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    orderedPlayers.forEachIndexed { index, player ->
                        val rankLabel = when (index) {
                            0 -> stringResource(R.string.rank_1st)
                            1 -> stringResource(R.string.rank_2nd)
                            2 -> stringResource(R.string.rank_3rd)
                            else -> stringResource(R.string.rank_4th)
                        }
                        val isWinnerRow = index == 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isWinnerRow) player.color.primaryColor().copy(alpha = 0.24f)
                                    else TableNavyDeep.copy(alpha = 0.35f)
                                )
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rankLabel,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (index < 3) AccentGold else MutedBlueText,
                                modifier = Modifier.width(42.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(player.color.primaryColor())
                                    .border(1.5.dp, PureWhite, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = SoftCreamText,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(R.string.home_count_format, gameState.finishedCount(player.color)),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isWinnerRow) AccentGold else MutedBlueText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                LudoGameButton(
                    text = stringResource(R.string.winner_play_again),
                    icon = Icons.Filled.Refresh,
                    topColor = LudoGreen,
                    bottomColor = LudoGreenDark,
                    contentColor = PureWhite,
                    onClick = onPlayAgain,
                    testTagName = "winner_play_again_button"
                )

                Spacer(modifier = Modifier.height(12.dp))

                LudoGameButton(
                    text = stringResource(R.string.winner_home),
                    icon = Icons.Filled.Home,
                    topColor = AccentGold,
                    bottomColor = AccentGoldDark,
                    contentColor = TableNavyDeep,
                    onClick = onHome,
                    testTagName = "winner_home_button"
                )
            }
        }
    }
}
