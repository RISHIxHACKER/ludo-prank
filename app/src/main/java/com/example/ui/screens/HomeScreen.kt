package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.LudoEmblemArtwork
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
import kotlinx.coroutines.withTimeoutOrNull

const val HIDDEN_REMOTE_HOLD_MS = 3_000L

@Composable
fun HomeScreen(
    soundEnabled: Boolean,
    hasSavedGame: Boolean,
    onPlayWithFriends: () -> Unit,
    onResumeGame: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHowToPlay: () -> Unit,
    onOpenRemote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnOpenRemote by rememberUpdatedState(onOpenRemote)

    LudoTabletopBackground(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.55f))

            LudoEmblemArtwork(size = 160.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // 3-second continuous press on title opens hidden Remote mode (zero visible hint)
            ColorfulLudoWordmark(
                fontSizeSp = 54,
                modifier = Modifier
                    .testTag("home_ludo_title")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val releasedEarly = withTimeoutOrNull(HIDDEN_REMOTE_HOLD_MS) {
                                waitForUpOrCancellation()
                                true
                            }
                            if (releasedEarly == null) {
                                latestOnOpenRemote()
                            }
                        }
                    }
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.splash_tagline),
                style = MaterialTheme.typography.titleMedium,
                color = MutedBlueText
            )

            Spacer(modifier = Modifier.weight(0.75f))

            Column(
                modifier = Modifier.widthIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                LudoGameButton(
                    text = stringResource(R.string.home_play_with_friends),
                    subtitle = stringResource(R.string.home_play_subtitle),
                    icon = Icons.Filled.Groups,
                    topColor = AccentGold,
                    bottomColor = AccentGoldDark,
                    contentColor = TableNavyDeep,
                    onClick = onPlayWithFriends,
                    testTagName = "home_play_friends_button"
                )

                if (hasSavedGame) {
                    LudoGameButton(
                        text = stringResource(R.string.home_resume_game),
                        icon = Icons.Filled.PlayArrow,
                        topColor = LudoGreen,
                        bottomColor = LudoGreenDark,
                        contentColor = PureWhite,
                        onClick = onResumeGame,
                        testTagName = "home_resume_game_button"
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HomeUtilityPill(
                        icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                        label = stringResource(if (soundEnabled) R.string.home_sound_on else R.string.home_sound_off),
                        iconTint = if (soundEnabled) AccentGold else MutedBlueText,
                        onClick = onToggleSound,
                        testTagName = "home_sound_toggle",
                        modifier = Modifier.weight(1f)
                    )
                    HomeUtilityPill(
                        icon = Icons.AutoMirrored.Filled.HelpOutline,
                        label = stringResource(R.string.home_how_to_play),
                        iconTint = AccentGold,
                        onClick = onOpenHowToPlay,
                        testTagName = "home_how_to_play_button",
                        modifier = Modifier.weight(1f)
                    )
                }

                HomeUtilityPill(
                    icon = Icons.Filled.Settings,
                    label = stringResource(R.string.home_settings),
                    iconTint = AccentGold,
                    onClick = onOpenSettings,
                    testTagName = "home_settings_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.weight(0.6f))
        }
    }
}

@Composable
private fun HomeUtilityPill(
    icon: ImageVector,
    label: String,
    iconTint: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(TableCardSurface)
            .border(width = 1.5.dp, color = TableCardBorder, shape = shape)
            .clickable(onClick = onClick)
            .testTag(testTagName)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = SoftCreamText,
            maxLines = 1
        )
    }
}
