package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.DiceBounds
import com.example.ui.theme.AccentGold
import com.example.ui.theme.DicePipNavy
import com.example.ui.theme.LudoRed
import com.example.ui.theme.PureWhite
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-performance 60fps Ludo dice:
 * - Reacts immediately on touch down.
 * - Caches dice cube Brush & strokes via drawWithCache (zero per-frame allocations).
 * - Runs a single Animatable (0f -> 1f over 600ms) driving GPU rotation, scale, and face swaps
 *   with zero recompositions.
 * - Only runs idle glow animation when canTap && !isRolling.
 */
@Composable
fun LudoDice(
    targetValue: Int,
    rollTrigger: Int,
    isRolling: Boolean,
    canTap: Boolean,
    accentColor: Color,
    onTapDice: (touchX: Float, touchY: Float, bounds: DiceBounds) -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    testTagName: String = "dice_button"
) {
    val tumbleProgress = remember { Animatable(1f) }
    val interactionSource = remember { MutableInteractionSource() }
    val scope = rememberCoroutineScope()
    val diceDescription = stringResource(R.string.cd_dice)
    val latestOnTap by rememberUpdatedState(onTapDice)

    val rollFaces = remember(rollTrigger, targetValue) {
        IntArray(8) { idx ->
            if (idx == 7) targetValue.coerceIn(1, 6)
            else ((targetValue + idx * 2 + Random.nextInt(1, 5)) % 6) + 1
        }
    }

    LaunchedEffect(rollTrigger) {
        if (rollTrigger > 0) {
            tumbleProgress.snapTo(0f)
            tumbleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = GameViewModel.DICE_ROLL_DURATION_MS.toInt(),
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    val glowState = if (canTap && !isRolling) {
        val pulseTransition = rememberInfiniteTransition(label = "dice_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.95f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 720, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dice_glow_alpha"
        )
    } else {
        null
    }

    val shape = RoundedCornerShape(16.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .indication(interactionSource = interactionSource, indication = ripple(bounded = true))
            .semantics {
                contentDescription = diceDescription
                role = Role.Button
            }
            .testTag(testTagName)
            .pointerInput(canTap) {
                if (!canTap) return@pointerInput
                val touchW = this@pointerInput.size.width.toFloat()
                val touchH = this@pointerInput.size.height.toFloat()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val tapPos = down.position
                    down.consume()

                    val centerPress = PressInteraction.Press(Offset(touchW / 2f, touchH / 2f))
                    scope.launch { interactionSource.emit(centerPress) }

                    latestOnTap(
                        tapPos.x,
                        tapPos.y,
                        DiceBounds(left = 0f, top = 0f, width = touchW, height = touchH)
                    )

                    val up = waitForUpOrCancellation()
                    scope.launch {
                        interactionSource.emit(
                            if (up != null) PressInteraction.Release(centerPress)
                            else PressInteraction.Cancel(centerPress)
                        )
                    }
                }
            }
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = tumbleProgress.value
                    rotationZ = if (p < 1f) p * 360f else 0f
                    val pop = if (p < 1f) 1f + sin(p * PI).toFloat() * 0.18f else 1f
                    scaleX = pop
                    scaleY = pop
                }
                .drawWithCache {
                    val inset = this.size.minDimension * 0.08f
                    val bodySize = this.size.minDimension - inset * 2f
                    val corner = CornerRadius(bodySize * 0.22f, bodySize * 0.22f)
                    val glowCorner = CornerRadius(bodySize * 0.26f, bodySize * 0.26f)
                    val glowTopLeft = Offset(inset * 0.35f, inset * 0.35f)
                    val glowSize = Size(this.size.width - inset * 0.7f, this.size.height - inset * 0.7f)
                    val glowStroke = Stroke(width = this.size.minDimension * 0.06f)
                    val rimStroke = Stroke(width = 2.2f)
                    val bodyTopLeft = Offset(inset, inset)
                    val shadowTopLeft = Offset(inset + 2f, inset + 3.5f)
                    val bodyRectSize = Size(bodySize, bodySize)
                    val cubeBrush = Brush.linearGradient(
                        colors = listOf(PureWhite, Color(0xFFF3F6FC), Color(0xFFDCE4F2)),
                        start = bodyTopLeft,
                        end = Offset(inset + bodySize, inset + bodySize)
                    )
                    val rimColor = if (canTap) accentColor.copy(alpha = 0.6f) else Color(0xFFC5CFE0)

                    onDrawBehind {
                        if (glowState != null) {
                            drawRoundRect(
                                color = AccentGold.copy(alpha = glowState.value),
                                topLeft = glowTopLeft,
                                size = glowSize,
                                cornerRadius = glowCorner,
                                style = glowStroke
                            )
                        }

                        drawRoundRect(
                            color = Color.Black.copy(alpha = 0.26f),
                            topLeft = shadowTopLeft,
                            size = bodyRectSize,
                            cornerRadius = corner
                        )

                        drawRoundRect(
                            brush = cubeBrush,
                            topLeft = bodyTopLeft,
                            size = bodyRectSize,
                            cornerRadius = corner
                        )

                        drawRoundRect(
                            color = rimColor,
                            topLeft = bodyTopLeft,
                            size = bodyRectSize,
                            cornerRadius = corner,
                            style = rimStroke
                        )

                        val p = tumbleProgress.value
                        val displayFace = if (p < 0.99f) {
                            rollFaces[(p * 7.99f).toInt().coerceIn(0, 7)]
                        } else {
                            targetValue.coerceIn(1, 6)
                        }

                        drawDicePips(
                            value = displayFace,
                            origin = bodyTopLeft,
                            cubeSize = bodySize
                        )
                    }
                }
        )
    }
}

private fun DrawScope.drawDicePips(
    value: Int,
    origin: Offset,
    cubeSize: Float
) {
    val low = 0.27f
    val mid = 0.50f
    val high = 0.73f
    val pipRadius = if (value == 1) cubeSize * 0.125f else cubeSize * 0.092f
    val pipColor = if (value == 1 || value == 6) LudoRed else DicePipNavy

    fun pip(fx: Float, fy: Float) {
        val cx = origin.x + fx * cubeSize
        val cy = origin.y + fy * cubeSize
        drawCircle(color = pipColor, radius = pipRadius, center = Offset(cx, cy))
        drawCircle(
            color = PureWhite.copy(alpha = 0.32f),
            radius = pipRadius * 0.30f,
            center = Offset(cx - pipRadius * 0.24f, cy - pipRadius * 0.24f)
        )
    }

    when (value) {
        1 -> pip(mid, mid)
        2 -> {
            pip(low, low); pip(high, high)
        }
        3 -> {
            pip(low, low); pip(mid, mid); pip(high, high)
        }
        4 -> {
            pip(low, low); pip(high, low); pip(low, high); pip(high, high)
        }
        5 -> {
            pip(low, low); pip(high, low); pip(mid, mid); pip(low, high); pip(high, high)
        }
        else -> {
            pip(low, low); pip(high, low)
            pip(low, mid); pip(high, mid)
            pip(low, high); pip(high, high)
        }
    }
}
