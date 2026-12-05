package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.BoardLayout
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.GridCell
import com.example.game.GridPoint
import com.example.game.PlayerColor
import com.example.game.Token
import com.example.game.YARD_PROGRESS
import com.example.ui.theme.AccentGold
import com.example.ui.theme.BoardCellBorder
import com.example.ui.theme.BoardCream
import com.example.ui.theme.BoardFrameGold
import com.example.ui.theme.BoardFrameWood
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SafeStarColor
import com.example.ui.theme.TableNavyDeep
import com.example.ui.theme.darkColor
import com.example.ui.theme.lightColor
import com.example.ui.theme.primaryColor
import com.example.viewmodel.CaptureReturnAnimation
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.TokenPathAnimation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Immutable
private data class TokenLayoutSlot(
    val token: Token,
    val gridPoint: GridPoint,
    val baseScale: Float,
    val isLegal: Boolean
)

@Immutable
private data class CellStackBadge(
    val cellCol: Int,
    val cellRow: Int,
    val count: Int
)

/**
 * Lag-free two-layer 60fps Ludo board:
 * 1) StaticBoardLayer draws the entire board ONCE into a cached ImageBitmap via drawWithCache.
 * 2) DynamicTokensLayer isolates every token with key(), caches its glossy pawn Brush in drawWithCache,
 *    and animates multi-cell hops & capture returns strictly inside Animatable + graphicsLayer.
 */
@Composable
fun LudoBoardCanvas(
    gameState: GameState,
    activePathAnimation: TokenPathAnimation?,
    activeCaptureAnimations: List<CaptureReturnAnimation>,
    onTokenTapped: (PlayerColor, Int) -> Unit,
    onStepSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val boardShape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(boardShape)
            .background(BoardFrameWood)
            .border(width = 3.dp, color = BoardFrameGold, shape = boardShape)
            .padding(5.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(BoardCream)
            .testTag("ludo_board_canvas")
    ) {
        // Layer 1: Static board rendered ONCE and cached as an ImageBitmap
        StaticBoardLayer(modifier = Modifier.fillMaxSize())

        // Layer 2: Tokens only (GPU-accelerated graphicsLayer + cached pawn brushes)
        DynamicTokensLayer(
            gameState = gameState,
            activePathAnimation = activePathAnimation,
            activeCaptureAnimations = activeCaptureAnimations,
            onTokenTapped = onTokenTapped,
            onStepSound = onStepSound,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun StaticBoardLayer(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier.drawWithCache {
            val widthPx = size.width.roundToInt().coerceAtLeast(1)
            val heightPx = size.height.roundToInt().coerceAtLeast(1)
            val cachedBitmap = ImageBitmap(widthPx, heightPx)
            val offscreenCanvas = androidx.compose.ui.graphics.Canvas(cachedBitmap)
            val drawScope = CanvasDrawScope()

            drawScope.draw(
                density = this,
                layoutDirection = layoutDirection,
                canvas = offscreenCanvas,
                size = Size(widthPx.toFloat(), heightPx.toFloat())
            ) {
                val cellSize = size.width / BoardLayout.GRID_SIZE.toFloat()
                drawRect(color = BoardCream, size = size)
                drawTrackCells(cellSize)
                PlayerColor.entries.forEach { color ->
                    drawCornerYard(color, cellSize)
                }
                drawCenterHomeTriangles(cellSize)
                drawRect(
                    color = BoardCellBorder,
                    size = size,
                    style = Stroke(width = 2.5f)
                )
            }

            onDrawBehind {
                drawImage(
                    image = cachedBitmap,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt())
                )
            }
        }
    )
}

@Composable
private fun DynamicTokensLayer(
    gameState: GameState,
    activePathAnimation: TokenPathAnimation?,
    activeCaptureAnimations: List<CaptureReturnAnimation>,
    onTokenTapped: (PlayerColor, Int) -> Unit,
    onStepSound: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnTokenTapped by rememberUpdatedState(onTokenTapped)

    val layoutData = remember(
        gameState.tokens,
        gameState.phase,
        gameState.legalTokenIds,
        gameState.currentPlayerIndex
    ) {
        computeTokenSlotsAndBadges(gameState)
    }
    val latestSlots by rememberUpdatedState(layoutData.first)
    val latestPhase by rememberUpdatedState(gameState.phase)

    BoxWithConstraints(
        modifier = modifier.pointerInput(Unit) {
            detectTapGestures { tapOffset ->
                if (latestPhase != GamePhase.WAITING_FOR_MOVE) return@detectTapGestures
                val cellSize = size.width / BoardLayout.GRID_SIZE.toFloat()
                val tapCol = tapOffset.x / cellSize
                val tapRow = tapOffset.y / cellSize

                var bestSlot: TokenLayoutSlot? = null
                var bestDist = Double.MAX_VALUE
                for (slot in latestSlots) {
                    if (!slot.isLegal) continue
                    val d = hypot(
                        (slot.gridPoint.col - tapCol).toDouble(),
                        (slot.gridPoint.row - tapRow).toDouble()
                    )
                    if (d < bestDist) {
                        bestDist = d
                        bestSlot = slot
                    }
                }
                if (bestSlot != null && bestDist <= 1.05) {
                    latestOnTokenTapped(bestSlot.token.color, bestSlot.token.id)
                }
            }
        }
    ) {
        val density = LocalDensity.current
        val boardPx = with(density) { maxWidth.toPx() }
        val cellPx = boardPx / BoardLayout.GRID_SIZE.toFloat()
        val pawnBoxDp = with(density) { (cellPx * 1.15f).toDp() }

        layoutData.first.forEach { slot ->
            key(slot.token.stableKey) {
                val pathAnim = if (
                    activePathAnimation != null &&
                    activePathAnimation.color == slot.token.color &&
                    activePathAnimation.tokenId == slot.token.id
                ) activePathAnimation else null

                val captureAnim = activeCaptureAnimations.firstOrNull {
                    it.color == slot.token.color && it.tokenId == slot.token.id
                }

                AnimatedBoardPawn(
                    slot = slot,
                    cellPx = cellPx,
                    pawnBoxDp = pawnBoxDp,
                    pathAnim = pathAnim,
                    captureAnim = captureAnim,
                    onStepSound = onStepSound
                )
            }
        }

        layoutData.second.forEach { badge ->
            key(badge.cellCol * 100 + badge.cellRow) {
                val badgePx = cellPx * 0.44f
                val badgeDp = with(density) { badgePx.toDp() }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(badgeDp)
                        .graphicsLayer {
                            translationX = (badge.cellCol + 0.62f) * cellPx
                            translationY = (badge.cellRow + 0.02f) * cellPx
                        }
                        .clip(CircleShape)
                        .background(TableNavyDeep)
                        .border(1.dp, AccentGold, CircleShape)
                ) {
                    Text(
                        text = badge.count.toString(),
                        color = PureWhite,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedBoardPawn(
    slot: TokenLayoutSlot,
    cellPx: Float,
    pawnBoxDp: Dp,
    pathAnim: TokenPathAnimation?,
    captureAnim: CaptureReturnAnimation?,
    onStepSound: () -> Unit
) {
    val latestOnStepSound by rememberUpdatedState(onStepSound)
    val stepProgress = remember { Animatable(0f) }
    val captureProgress = remember { Animatable(0f) }
    val currentSegmentFrom = remember { mutableIntStateOf(slot.token.progress) }
    val currentSegmentTo = remember { mutableIntStateOf(slot.token.progress) }

    // Animate ALL steps of the move inside this single token's coroutine (0 board recompositions!)
    LaunchedEffect(pathAnim?.animKey) {
        if (pathAnim != null && pathAnim.steps.isNotEmpty()) {
            var prev = pathAnim.startProgress
            for (next in pathAnim.steps) {
                currentSegmentFrom.intValue = prev
                currentSegmentTo.intValue = next
                stepProgress.snapTo(0f)
                latestOnStepSound()
                stepProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = GameViewModel.STEP_ANIMATION_MS.toInt(),
                        easing = FastOutSlowInEasing
                    )
                )
                prev = next
            }
        } else {
            stepProgress.snapTo(0f)
        }
    }

    LaunchedEffect(captureAnim?.animKey) {
        if (captureAnim != null) {
            captureProgress.snapTo(0f)
            captureProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = GameViewModel.CAPTURE_RETURN_DURATION_MS.toInt(),
                    easing = FastOutSlowInEasing
                )
            )
        } else {
            captureProgress.snapTo(0f)
        }
    }

    // Only run pulsing transition on legal selectable tokens (never when idle or animating)
    val shouldPulse = slot.isLegal && pathAnim == null && captureAnim == null
    val pulseState = if (shouldPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "pawn_pulse_${slot.token.stableKey}")
        pulseTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 680, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pawn_pulse_val"
        )
    } else {
        null
    }

    val color = slot.token.color
    val lightCol = remember(color) { color.lightColor() }
    val primaryCol = remember(color) { color.primaryColor() }
    val darkCol = remember(color) { color.darkColor() }

    Spacer(
        modifier = Modifier
            .size(pawnBoxDp)
            .graphicsLayer {
                val halfBox = size.width * 0.5f
                val targetCol: Float
                val targetRow: Float
                var hopPx = 0f
                var dynScale = slot.baseScale

                when {
                    pathAnim != null -> {
                        val t = stepProgress.value
                        val fromPt = BoardLayout.tokenGridPoint(color, slot.token.id, currentSegmentFrom.intValue)
                        val toPt = BoardLayout.tokenGridPoint(color, slot.token.id, currentSegmentTo.intValue)
                        targetCol = fromPt.col + (toPt.col - fromPt.col) * t
                        targetRow = fromPt.row + (toPt.row - fromPt.row) * t
                        hopPx = sin(t * PI).toFloat() * cellPx * 0.50f
                        dynScale = 1.08f
                    }
                    captureAnim != null -> {
                        val t = captureProgress.value
                        val fromPt = BoardLayout.tokenGridPoint(color, slot.token.id, captureAnim.fromProgress)
                        val toPt = BoardLayout.tokenGridPoint(color, slot.token.id, YARD_PROGRESS)
                        targetCol = fromPt.col + (toPt.col - fromPt.col) * t
                        targetRow = fromPt.row + (toPt.row - fromPt.row) * t
                        hopPx = sin(t * PI).toFloat() * cellPx * 0.85f
                        dynScale = 0.95f
                    }
                    else -> {
                        targetCol = slot.gridPoint.col
                        targetRow = slot.gridPoint.row
                        if (pulseState != null) {
                            dynScale = slot.baseScale * (1f + pulseState.value * 0.11f)
                        }
                    }
                }

                translationX = targetCol * cellPx - halfBox
                translationY = targetRow * cellPx - halfBox - hopPx
                scaleX = dynScale
                scaleY = dynScale
            }
            // Cache glossy pawn Brush & geometry once per size -> zero allocations in draw!
            .drawWithCache {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val radius = size.minDimension * 0.34f
                val bodyRadius = radius * 0.84f
                val shadowCenter = Offset(center.x + 1.5f, center.y + 3f)
                val highlightCenter = Offset(center.x - bodyRadius * 0.32f, center.y - bodyRadius * 0.34f)
                val bodyBrush = Brush.radialGradient(
                    colors = listOf(lightCol, primaryCol, darkCol),
                    center = Offset(center.x - bodyRadius * 0.30f, center.y - bodyRadius * 0.32f),
                    radius = bodyRadius * 1.38f
                )
                val haloStroke = Stroke(width = size.minDimension * 0.075f)
                val innerRingStroke = Stroke(width = radius * 0.11f)

                onDrawBehind {
                    if (pulseState != null) {
                        val pulse = pulseState.value
                        drawCircle(
                            color = AccentGold.copy(alpha = 0.34f + pulse * 0.32f),
                            radius = radius * (1.28f + pulse * 0.22f),
                            center = center
                        )
                        drawCircle(
                            color = AccentGold.copy(alpha = 0.92f),
                            radius = radius * 1.14f,
                            center = center,
                            style = haloStroke
                        )
                    }

                    drawCircle(
                        color = Color.Black.copy(alpha = 0.28f),
                        radius = radius * 0.95f,
                        center = shadowCenter
                    )
                    drawCircle(color = PureWhite, radius = radius, center = center)
                    drawCircle(brush = bodyBrush, radius = bodyRadius, center = center)
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.78f),
                        radius = bodyRadius * 0.44f,
                        center = center,
                        style = innerRingStroke
                    )
                    drawCircle(
                        color = PureWhite.copy(alpha = 0.65f),
                        radius = bodyRadius * 0.23f,
                        center = highlightCenter
                    )
                }
            }
    )
}

private fun computeTokenSlotsAndBadges(
    state: GameState
): Pair<List<TokenLayoutSlot>, List<CellStackBadge>> {
    val activeColor = state.currentPlayer.color
    val legalSet = if (state.phase == GamePhase.WAITING_FOR_MOVE) {
        state.legalTokenIds.toSet()
    } else {
        emptySet()
    }

    val cellGroups = HashMap<Int, MutableList<Token>>(16)
    for (token in state.tokens) {
        if (!token.isInYard && !token.isFinished) {
            val pt = BoardLayout.tokenGridPoint(token.color, token.id, token.progress)
            val cellKey = pt.col.toInt() * 100 + pt.row.toInt()
            cellGroups.getOrPut(cellKey) { ArrayList(4) }.add(token)
        }
    }

    val badges = ArrayList<CellStackBadge>(4)
    for ((cellKey, group) in cellGroups) {
        if (group.size > 2) {
            badges.add(CellStackBadge(cellCol = cellKey / 100, cellRow = cellKey % 100, count = group.size))
        }
    }

    val slots = state.tokens.map { token ->
        val isLegal = token.color == activeColor && token.id in legalSet
        val basePt = BoardLayout.tokenGridPoint(token.color, token.id, token.progress)
        when {
            token.isInYard -> TokenLayoutSlot(
                token = token,
                gridPoint = basePt,
                baseScale = 1.10f,
                isLegal = isLegal
            )
            token.isFinished -> TokenLayoutSlot(
                token = token,
                gridPoint = basePt,
                baseScale = 0.70f,
                isLegal = false
            )
            else -> {
                val cellKey = basePt.col.toInt() * 100 + basePt.row.toInt()
                val group = cellGroups[cellKey]
                val count = group?.size ?: 1
                if (count <= 1) {
                    TokenLayoutSlot(
                        token = token,
                        gridPoint = basePt,
                        baseScale = 1.0f,
                        isLegal = isLegal
                    )
                } else {
                    val idx = group!!.indexOfFirst { it.stableKey == token.stableKey }.coerceAtLeast(0)
                    val offset = BoardLayout.sharedCellOffset(idx, count)
                    val scale = if (count == 2) 0.78f else 0.70f
                    TokenLayoutSlot(
                        token = token,
                        gridPoint = GridPoint(basePt.col + offset.col, basePt.row + offset.row),
                        baseScale = scale,
                        isLegal = isLegal
                    )
                }
            }
        }
    }

    return slots.sortedBy { it.isLegal } to badges
}

private fun DrawScope.drawTrackCells(cellSize: Float) {
    val startCellColorMap = PlayerColor.entries.associate { color ->
        BoardLayout.startCell(color) to color
    }
    val starCells = BoardLayout.STAR_TRACK_INDICES.map { BoardLayout.OUTER_TRACK[it] }.toSet()

    BoardLayout.OUTER_TRACK.forEach { cell ->
        val startOwner = startCellColorMap[cell]
        val fillColor = startOwner?.primaryColor() ?: PureWhite
        drawBoardCell(cell, cellSize, fillColor)

        if (startOwner != null) {
            drawFivePointStar(
                center = Offset((cell.col + 0.5f) * cellSize, (cell.row + 0.5f) * cellSize),
                outerRadius = cellSize * 0.30f,
                color = if (startOwner == PlayerColor.YELLOW) Color(0x993E2F00) else PureWhite.copy(alpha = 0.88f),
                filled = false
            )
        } else if (cell in starCells) {
            drawFivePointStar(
                center = Offset((cell.col + 0.5f) * cellSize, (cell.row + 0.5f) * cellSize),
                outerRadius = cellSize * 0.34f,
                color = SafeStarColor,
                filled = true
            )
        }
    }

    PlayerColor.entries.forEach { owner ->
        BoardLayout.homeColumnCells(owner).forEach { cell ->
            drawBoardCell(cell, cellSize, owner.primaryColor())
        }
    }

    drawEntryArrow(GridCell(0, 7), cellSize, PlayerColor.RED.primaryColor(), angleDeg = 0f)
    drawEntryArrow(GridCell(7, 0), cellSize, PlayerColor.GREEN.primaryColor(), angleDeg = 90f)
    drawEntryArrow(GridCell(14, 7), cellSize, PlayerColor.YELLOW.primaryColor(), angleDeg = 180f)
    drawEntryArrow(GridCell(7, 14), cellSize, PlayerColor.BLUE.primaryColor(), angleDeg = 270f)
}

private fun DrawScope.drawBoardCell(cell: GridCell, cellSize: Float, fillColor: Color) {
    val topLeft = Offset(cell.col * cellSize, cell.row * cellSize)
    val cellBox = Size(cellSize, cellSize)
    drawRect(color = fillColor, topLeft = topLeft, size = cellBox)
    drawRect(
        color = BoardCellBorder,
        topLeft = topLeft,
        size = cellBox,
        style = Stroke(width = 1.4f)
    )
}

private fun DrawScope.drawCornerYard(color: PlayerColor, cellSize: Float) {
    val origin = BoardLayout.yardOrigin(color)
    val ox = origin.col * cellSize
    val oy = origin.row * cellSize
    val yardSize = 6f * cellSize

    drawRect(
        brush = Brush.linearGradient(
            colors = listOf(color.primaryColor(), color.darkColor().copy(alpha = 0.88f)),
            start = Offset(ox, oy),
            end = Offset(ox + yardSize, oy + yardSize)
        ),
        topLeft = Offset(ox, oy),
        size = Size(yardSize, yardSize)
    )
    drawRect(
        color = BoardCellBorder,
        topLeft = Offset(ox, oy),
        size = Size(yardSize, yardSize),
        style = Stroke(width = 1.8f)
    )

    val innerPad = cellSize * 0.92f
    val innerSize = yardSize - innerPad * 2f
    val innerCorner = CornerRadius(cellSize * 0.45f, cellSize * 0.45f)

    drawRoundRect(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(ox + innerPad, oy + innerPad + 2.5f),
        size = Size(innerSize, innerSize),
        cornerRadius = innerCorner
    )
    drawRoundRect(
        color = PureWhite,
        topLeft = Offset(ox + innerPad, oy + innerPad),
        size = Size(innerSize, innerSize),
        cornerRadius = innerCorner
    )

    val slotRadius = cellSize * 0.56f
    BoardLayout.yardSlotPositions(color).forEach { slot ->
        val center = Offset(slot.col * cellSize, slot.row * cellSize)
        drawCircle(
            color = color.primaryColor().copy(alpha = 0.16f),
            radius = slotRadius,
            center = center
        )
        drawCircle(
            color = color.primaryColor(),
            radius = slotRadius,
            center = center,
            style = Stroke(width = cellSize * 0.11f)
        )
    }
}

private fun DrawScope.drawCenterHomeTriangles(cellSize: Float) {
    val left = 6f * cellSize
    val top = 6f * cellSize
    val right = 9f * cellSize
    val bottom = 9f * cellSize
    val cx = 7.5f * cellSize
    val cy = 7.5f * cellSize

    drawHomeTriangle(Offset(left, top), Offset(left, bottom), Offset(cx, cy), PlayerColor.RED.primaryColor())
    drawHomeTriangle(Offset(left, top), Offset(right, top), Offset(cx, cy), PlayerColor.GREEN.primaryColor())
    drawHomeTriangle(Offset(right, top), Offset(right, bottom), Offset(cx, cy), PlayerColor.YELLOW.primaryColor())
    drawHomeTriangle(Offset(left, bottom), Offset(right, bottom), Offset(cx, cy), PlayerColor.BLUE.primaryColor())

    drawRect(
        color = BoardCellBorder,
        topLeft = Offset(left, top),
        size = Size(3f * cellSize, 3f * cellSize),
        style = Stroke(width = 2f)
    )

    drawCircle(
        color = PureWhite.copy(alpha = 0.90f),
        radius = cellSize * 0.34f,
        center = Offset(cx, cy)
    )
    drawFivePointStar(
        center = Offset(cx, cy),
        outerRadius = cellSize * 0.25f,
        color = AccentGold,
        filled = true
    )
}

private fun DrawScope.drawHomeTriangle(p1: Offset, p2: Offset, apex: Offset, color: Color) {
    val path = Path().apply {
        moveTo(p1.x, p1.y)
        lineTo(p2.x, p2.y)
        lineTo(apex.x, apex.y)
        close()
    }
    drawPath(path = path, color = color)
    drawPath(path = path, color = PureWhite.copy(alpha = 0.7f), style = Stroke(width = 1.6f))
}

private fun DrawScope.drawFivePointStar(
    center: Offset,
    outerRadius: Float,
    color: Color,
    filled: Boolean
) {
    val innerRadius = outerRadius * 0.44f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val angleRad = Math.toRadians((i * 36.0) - 90.0)
        val x = center.x + (r * cos(angleRad)).toFloat()
        val y = center.y + (r * sin(angleRad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    if (filled) {
        drawPath(path = path, color = color)
    } else {
        drawPath(path = path, color = color, style = Stroke(width = outerRadius * 0.22f))
    }
}

private fun DrawScope.drawEntryArrow(cell: GridCell, cellSize: Float, color: Color, angleDeg: Float) {
    val cx = (cell.col + 0.5f) * cellSize
    val cy = (cell.row + 0.5f) * cellSize
    val r = cellSize * 0.24f
    val rad = Math.toRadians(angleDeg.toDouble())
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()

    fun rot(x: Float, y: Float): Offset = Offset(
        cx + x * cosA - y * sinA,
        cy + x * sinA + y * cosA
    )

    val path = Path().apply {
        val tip = rot(r, 0f)
        val topWing = rot(-r * 0.65f, -r * 0.75f)
        val tail = rot(-r * 0.25f, 0f)
        val bottomWing = rot(-r * 0.65f, r * 0.75f)
        moveTo(tip.x, tip.y)
        lineTo(topWing.x, topWing.y)
        lineTo(tail.x, tail.y)
        lineTo(bottomWing.x, bottomWing.y)
        close()
    }
    drawPath(path = path, color = color.copy(alpha = 0.85f))
}
