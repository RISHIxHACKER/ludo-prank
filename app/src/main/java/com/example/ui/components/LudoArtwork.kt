package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.PlayerColor
import com.example.ui.theme.AccentGold
import com.example.ui.theme.AccentGoldDark
import com.example.ui.theme.DicePipNavy
import com.example.ui.theme.LudoBlue
import com.example.ui.theme.LudoGreen
import com.example.ui.theme.LudoRed
import com.example.ui.theme.LudoYellow
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TableNavyDeep
import com.example.ui.theme.TableNavyLight
import com.example.ui.theme.TableNavyMid
import com.example.ui.theme.darkColor
import com.example.ui.theme.lightColor
import com.example.ui.theme.primaryColor
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun LudoTabletopBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(TableNavyLight, TableNavyMid, TableNavyDeep),
                    radius = 1400f
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val step = 64.dp.toPx()
            val diamondColor = PureWhite.copy(alpha = 0.035f)
            var y = 0f
            while (y < size.height + step) {
                var x = 0f
                while (x < size.width + step) {
                    val path = Path().apply {
                        moveTo(x, y - 10f)
                        lineTo(x + 10f, y)
                        lineTo(x, y + 10f)
                        lineTo(x - 10f, y)
                        close()
                    }
                    drawPath(path = path, color = diamondColor)
                    x += step
                }
                y += step
            }
        }
        content()
    }
}

@Composable
fun LudoEmblemArtwork(
    modifier: Modifier = Modifier,
    size: Dp = 156.dp
) {
    val floatTransition = rememberInfiniteTransition(label = "emblem_float")
    val bob by floatTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_bob"
    )

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension * 0.44f

        // Soft glowing gold backdrop disc
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    AccentGold.copy(alpha = 0.36f),
                    TableNavyLight.copy(alpha = 0.1f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = r * 1.15f
            ),
            radius = r * 1.15f,
            center = Offset(cx, cy)
        )

        // Four corner glossy tokens around central die
        val offsetDist = r * 0.64f
        val tokenR = r * 0.25f
        val corners = listOf(
            PlayerColor.RED to Offset(cx - offsetDist, cy - offsetDist * 0.85f + bob * 0.6f),
            PlayerColor.GREEN to Offset(cx + offsetDist, cy - offsetDist * 0.85f - bob * 0.6f),
            PlayerColor.BLUE to Offset(cx - offsetDist, cy + offsetDist * 0.85f - bob * 0.6f),
            PlayerColor.YELLOW to Offset(cx + offsetDist, cy + offsetDist * 0.85f + bob * 0.6f)
        )
        corners.forEach { (color, center) ->
            drawMiniGlossyToken(center = center, radius = tokenR, color = color)
        }

        // Center tilted glossy white die
        val dieSize = r * 0.96f
        rotate(degrees = -10f + bob * 0.8f, pivot = Offset(cx, cy)) {
            val topLeft = Offset(cx - dieSize / 2f, cy - dieSize / 2f)
            val corner = CornerRadius(dieSize * 0.22f, dieSize * 0.22f)
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.32f),
                topLeft = Offset(topLeft.x + 4f, topLeft.y + 7f),
                size = Size(dieSize, dieSize),
                cornerRadius = corner
            )
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(PureWhite, Color(0xFFE7EEF9)),
                    start = topLeft,
                    end = Offset(topLeft.x + dieSize, topLeft.y + dieSize)
                ),
                topLeft = topLeft,
                size = Size(dieSize, dieSize),
                cornerRadius = corner
            )
            drawRoundRect(
                color = AccentGold,
                topLeft = topLeft,
                size = Size(dieSize, dieSize),
                cornerRadius = corner,
                style = Stroke(width = 3f)
            )
            // Classic 6 pips
            val pipR = dieSize * 0.095f
            listOf(0.27f, 0.73f).forEach { fx ->
                listOf(0.25f, 0.50f, 0.75f).forEach { fy ->
                    drawCircle(
                        color = if (fx < 0.5f) LudoRed else DicePipNavy,
                        radius = pipR,
                        center = Offset(topLeft.x + fx * dieSize, topLeft.y + fy * dieSize)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMiniGlossyToken(
    center: Offset,
    radius: Float,
    color: PlayerColor
) {
    drawCircle(
        color = Color.Black.copy(alpha = 0.30f),
        radius = radius,
        center = Offset(center.x + 2f, center.y + 5f)
    )
    drawCircle(color = PureWhite, radius = radius, center = center)
    val innerR = radius * 0.84f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.lightColor(), color.primaryColor(), color.darkColor()),
            center = Offset(center.x - innerR * 0.3f, center.y - innerR * 0.3f),
            radius = innerR * 1.4f
        ),
        radius = innerR,
        center = center
    )
    drawCircle(
        color = PureWhite.copy(alpha = 0.7f),
        radius = innerR * 0.25f,
        center = Offset(center.x - innerR * 0.3f, center.y - innerR * 0.32f)
    )
}

@Composable
fun LudoGameButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    topColor: Color = AccentGold,
    bottomColor: Color = AccentGoldDark,
    contentColor: Color = TableNavyDeep,
    testTagName: String
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 8.dp, shape = shape)
            .clip(shape)
            .background(bottomColor)
            .padding(bottom = 5.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor)
                )
            )
            .border(width = 1.5.dp, color = PureWhite.copy(alpha = 0.35f), shape = shape)
            .clickable(onClick = onClick)
            .testTag(testTagName)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
            }
            androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = contentColor
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = contentColor.copy(alpha = 0.80f)
                    )
                }
            }
        }
    }
}

private data class ConfettiPiece(
    val startX: Float,
    val startYOffset: Float,
    val speed: Float,
    val swayAmp: Float,
    val swayPhase: Float,
    val width: Float,
    val height: Float,
    val rotationSpeed: Float,
    val color: Color
)

@Composable
fun ConfettiOverlay(
    modifier: Modifier = Modifier
) {
    val pieces = remember {
        val rng = Random(2026)
        val palette = listOf(LudoRed, LudoGreen, LudoYellow, LudoBlue, AccentGold, PureWhite)
        List(58) {
            ConfettiPiece(
                startX = rng.nextFloat(),
                startYOffset = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.85f,
                swayAmp = 14f + rng.nextFloat() * 28f,
                swayPhase = rng.nextFloat() * 6.28f,
                width = 8f + rng.nextFloat() * 10f,
                height = 14f + rng.nextFloat() * 14f,
                rotationSpeed = 120f + rng.nextFloat() * 260f,
                color = palette[rng.nextInt(palette.size)]
            )
        }
    }

    val transition = rememberInfiniteTransition(label = "confetti")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti_progress"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        pieces.forEach { piece ->
            val yFrac = (piece.startYOffset + progress * piece.speed) % 1.15f - 0.1f
            val x = piece.startX * size.width +
                sin(progress * 2.0 * PI + piece.swayPhase).toFloat() * piece.swayAmp
            val y = yFrac * size.height
            val angle = progress * piece.rotationSpeed

            rotate(degrees = angle, pivot = Offset(x, y)) {
                drawRoundRect(
                    color = piece.color.copy(alpha = 0.92f),
                    topLeft = Offset(x - piece.width / 2f, y - piece.height / 2f),
                    size = Size(piece.width, piece.height),
                    cornerRadius = CornerRadius(3f, 3f)
                )
            }
        }
    }
}
