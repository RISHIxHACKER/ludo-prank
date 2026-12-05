package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.PlayerColor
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
fun PlayerSelectionScreen(
    selectedPlayerCount: Int,
    activeColors: List<PlayerColor>,
    playerNames: Map<PlayerColor, String>,
    soundEnabled: Boolean,
    onSelectPlayerCount: (Int) -> Unit,
    onPlayerNameChange: (PlayerColor, String) -> Unit,
    onStartGame: () -> Unit,
    onToggleSound: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    LudoTabletopBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("select_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = PureWhite
                    )
                }
                Text(
                    text = stringResource(R.string.select_players_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = SoftCreamText,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                )
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("select_sound_button")
                ) {
                    Icon(
                        imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        contentDescription = stringResource(R.string.cd_sound_toggle),
                        tint = if (soundEnabled) AccentGold else MutedBlueText
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 480.dp)
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.select_players_count_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MutedBlueText
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Large 2 / 3 / 4 Player Selector Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlayerCountOption(
                            count = 2,
                            label = stringResource(R.string.players_2),
                            selected = selectedPlayerCount == 2,
                            onClick = { onSelectPlayerCount(2) },
                            modifier = Modifier.weight(1f)
                        )
                        PlayerCountOption(
                            count = 3,
                            label = stringResource(R.string.players_3),
                            selected = selectedPlayerCount == 3,
                            onClick = { onSelectPlayerCount(3) },
                            modifier = Modifier.weight(1f)
                        )
                        PlayerCountOption(
                            count = 4,
                            label = stringResource(R.string.players_4),
                            selected = selectedPlayerCount == 4,
                            onClick = { onSelectPlayerCount(4) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = stringResource(R.string.player_names_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MutedBlueText
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        activeColors.forEachIndexed { idx, color ->
                            PlayerColorNameCard(
                                color = color,
                                name = playerNames[color].orEmpty(),
                                isLast = idx == activeColors.lastIndex,
                                onNameChange = { onPlayerNameChange(color, it) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // Bottom Start Game CTA
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                LudoGameButton(
                    text = stringResource(R.string.start_game),
                    icon = Icons.Filled.PlayArrow,
                    topColor = LudoGreen,
                    bottomColor = LudoGreenDark,
                    contentColor = PureWhite,
                    onClick = onStartGame,
                    modifier = Modifier.widthIn(max = 480.dp),
                    testTagName = "start_game_button"
                )
            }
        }
    }
}

@Composable
private fun PlayerCountOption(
    count: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    val bgBrush = if (selected) {
        Brush.verticalGradient(listOf(AccentGold, AccentGoldDark))
    } else {
        Brush.verticalGradient(listOf(TableCardSurface, TableCardSurface))
    }
    val borderColor = if (selected) PureWhite.copy(alpha = 0.7f) else TableCardBorder
    val textColor = if (selected) TableNavyDeep else SoftCreamText

    Column(
        modifier = modifier
            .clip(shape)
            .background(bgBrush)
            .border(width = if (selected) 2.dp else 1.5.dp, color = borderColor, shape = shape)
            .clickable(onClick = onClick)
            .testTag("player_count_$count")
            .padding(vertical = 16.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = textColor
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.9f),
            maxLines = 1
        )
    }
}

@Composable
private fun PlayerColorNameCard(
    color: PlayerColor,
    name: String,
    isLast: Boolean,
    onNameChange: (String) -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    val colorLabel = when (color) {
        PlayerColor.RED -> stringResource(R.string.color_red)
        PlayerColor.GREEN -> stringResource(R.string.color_green)
        PlayerColor.YELLOW -> stringResource(R.string.color_yellow)
        PlayerColor.BLUE -> stringResource(R.string.color_blue)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(TableCardSurface)
            .border(width = 1.8.dp, color = color.primaryColor().copy(alpha = 0.85f), shape = shape)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Glossy color pawn badge
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(PureWhite)
                .padding(3.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(color.lightColor(), color.primaryColor(), color.darkColor())
                    )
                )
        )

        Spacer(modifier = Modifier.width(12.dp))

        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            singleLine = true,
            label = {
                Text(
                    text = colorLabel,
                    color = color.lightColor()
                )
            },
            placeholder = {
                Text(
                    text = stringResource(R.string.player_name_hint),
                    color = MutedBlueText.copy(alpha = 0.7f)
                )
            },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = if (isLast) ImeAction.Done else ImeAction.Next
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = PureWhite,
                unfocusedTextColor = SoftCreamText,
                focusedBorderColor = color.primaryColor(),
                unfocusedBorderColor = TableCardBorder,
                cursorColor = AccentGold
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1f)
                .testTag("player_name_input_${color.name.lowercase()}")
        )
    }
}
