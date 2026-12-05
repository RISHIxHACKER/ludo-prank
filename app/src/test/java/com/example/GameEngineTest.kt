package com.example

import com.example.game.BoardLayout
import com.example.game.DiceBounds
import com.example.game.FINISHED_PROGRESS
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.Player
import com.example.game.PlayerColor
import com.example.game.REMOTE_OVERRIDE_EXPIRY_MS
import com.example.game.RollOverrideHolder
import com.example.game.YARD_PROGRESS
import com.example.game.rollDice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.random.Random

class GameEngineTest {

    private lateinit var engine: GameEngine
    private val twoPlayers = listOf(
        Player(PlayerColor.RED, "Red"),
        Player(PlayerColor.YELLOW, "Yellow")
    )
    private val threePlayers = listOf(
        Player(PlayerColor.RED, "Red"),
        Player(PlayerColor.GREEN, "Green"),
        Player(PlayerColor.YELLOW, "Yellow")
    )

    @Before
    fun setUp() {
        engine = GameEngine()
    }

    @Test
    fun tokenLeavesYardOnlyOnSix() {
        val initial = engine.createNewGame(twoPlayers)

        for (roll in 1..5) {
            val result = engine.applyRoll(initial, roll)
            assertTrue("No token should leave yard on $roll", result.legalTokenIds.isEmpty())
            assertTrue(result.noLegalMoves)
        }

        val rollSix = engine.applyRoll(initial, 6)
        assertEquals(listOf(0, 1, 2, 3), rollSix.legalTokenIds)
        assertFalse(rollSix.noLegalMoves)

        val move = engine.applyMove(rollSix.newState, tokenId = 0)
        val movedRed = move.newState.tokensFor(PlayerColor.RED).first { it.id == 0 }
        assertEquals(0, movedRed.progress)
        assertTrue("Rolling 6 should award an extra turn", move.extraTurn)
        assertEquals(0, move.newState.currentPlayerIndex)
    }

    @Test
    fun landingOnOpponentOnNonSafeCellCapturesAndAwardsBonusTurn() {
        val base = engine.createNewGame(twoPlayers)
        // Red starts at global 0 -> progress 3 is global 3 (non-safe).
        // Yellow starts at global 26 -> progress 29 is (26 + 29) % 52 = 3.
        val tokens = base.tokens.map { token ->
            when {
                token.color == PlayerColor.RED && token.id == 0 -> token.copy(progress = 1)
                token.color == PlayerColor.YELLOW && token.id == 0 -> token.copy(progress = 29)
                else -> token
            }
        }
        val state = base.copy(tokens = tokens, currentPlayerIndex = 0)

        val roll = engine.applyRoll(state, 2)
        val move = engine.applyMove(roll.newState, tokenId = 0)

        assertEquals(1, move.capturedTokens.size)
        assertEquals(PlayerColor.YELLOW, move.capturedTokens[0].color)
        assertEquals(0, move.capturedTokens[0].tokenId)
        assertEquals(29, move.capturedTokens[0].fromProgress)

        val yellowToken = move.newState.tokensFor(PlayerColor.YELLOW).first { it.id == 0 }
        assertEquals(YARD_PROGRESS, yellowToken.progress)
        assertTrue("Capture should grant bonus turn", move.extraTurn)
        assertEquals(0, move.newState.currentPlayerIndex)
    }

    @Test
    fun safeStarAndStartCellsPreventCapture() {
        val base = engine.createNewGame(twoPlayers)
        // Star safe cell at global track index 8
        val starTokens = base.tokens.map { token ->
            when {
                token.color == PlayerColor.RED && token.id == 0 -> token.copy(progress = 5)
                token.color == PlayerColor.YELLOW && token.id == 0 -> token.copy(progress = 34)
                else -> token
            }
        }
        val starState = base.copy(tokens = starTokens, currentPlayerIndex = 0)
        val starRoll = engine.applyRoll(starState, 3)
        val starMove = engine.applyMove(starRoll.newState, tokenId = 0)

        assertTrue("Star cell must be safe from capture", starMove.capturedTokens.isEmpty())
        val yellowOnStar = starMove.newState.tokensFor(PlayerColor.YELLOW).first { it.id == 0 }
        assertEquals(34, yellowOnStar.progress)

        // Start safe cell at global track index 26 (Yellow start)
        val startTokens = base.tokens.map { token ->
            when {
                token.color == PlayerColor.RED && token.id == 0 -> token.copy(progress = 24)
                token.color == PlayerColor.YELLOW && token.id == 0 -> token.copy(progress = 0)
                else -> token
            }
        }
        val startState = base.copy(tokens = startTokens, currentPlayerIndex = 0)
        val startRoll = engine.applyRoll(startState, 2)
        val startMove = engine.applyMove(startRoll.newState, tokenId = 0)

        assertTrue("Opponent start cell must be safe from capture", startMove.capturedTokens.isEmpty())
        val yellowOnStart = startMove.newState.tokensFor(PlayerColor.YELLOW).first { it.id == 0 }
        assertEquals(0, yellowOnStart.progress)
    }

    @Test
    fun exactRollRequiredToReachCenterHomeAndWin() {
        val base = engine.createNewGame(twoPlayers)
        val nearWinTokens = base.tokens.map { token ->
            when {
                token.color == PlayerColor.RED && token.id in 0..2 -> token.copy(progress = FINISHED_PROGRESS)
                token.color == PlayerColor.RED && token.id == 3 -> token.copy(progress = FINISHED_PROGRESS - 2)
                else -> token
            }
        }
        val state = base.copy(tokens = nearWinTokens, currentPlayerIndex = 0)

        val overshoot = engine.applyRoll(state, 3)
        assertTrue(overshoot.legalTokenIds.isEmpty())
        assertTrue(overshoot.noLegalMoves)

        val exactRoll = engine.applyRoll(state, 2)
        assertEquals(listOf(3), exactRoll.legalTokenIds)
        val winningMove = engine.applyMove(exactRoll.newState, tokenId = 3)

        assertTrue(winningMove.reachedHome)
        assertTrue(winningMove.matchCompleted)
        assertEquals(1, winningMove.playerFinishedRank)
        assertEquals(PlayerColor.RED, winningMove.newState.winner)
        assertEquals(listOf(PlayerColor.RED, PlayerColor.YELLOW), winningMove.newState.rankings)
        assertEquals(GamePhase.GAME_OVER, winningMove.newState.phase)
    }

    @Test
    fun threeSixesInARowEndsTurnWithNoMove() {
        val initial = engine.createNewGame(twoPlayers)

        val roll1 = engine.applyRoll(initial, 6)
        assertFalse(roll1.threeSixesBust)
        val move1 = engine.applyMove(roll1.newState, 0)
        assertEquals(0, move1.newState.currentPlayerIndex)
        assertEquals(1, move1.newState.consecutiveSixes)

        val roll2 = engine.applyRoll(move1.newState, 6)
        assertFalse(roll2.threeSixesBust)
        val move2 = engine.applyMove(roll2.newState, 0)
        assertEquals(0, move2.newState.currentPlayerIndex)
        assertEquals(2, move2.newState.consecutiveSixes)

        val roll3 = engine.applyRoll(move2.newState, 6)
        assertTrue(roll3.threeSixesBust)
        assertTrue(roll3.legalTokenIds.isEmpty())
        assertEquals(0, roll3.newState.consecutiveSixes)

        val passed = engine.passTurn(roll3.newState)
        assertEquals(1, passed.currentPlayerIndex)
        assertEquals(GamePhase.WAITING_FOR_ROLL, passed.phase)
    }

    @Test
    fun threePlayerGameContinuesAfterFirstPlaceAndSkipsFinishedPlayers() {
        val base = engine.createNewGame(threePlayers)
        val tokens = base.tokens.map { token ->
            when {
                token.color == PlayerColor.RED && token.id in 0..2 -> token.copy(progress = FINISHED_PROGRESS)
                token.color == PlayerColor.RED && token.id == 3 -> token.copy(progress = FINISHED_PROGRESS - 1)
                token.color == PlayerColor.GREEN && token.id in 0..2 -> token.copy(progress = FINISHED_PROGRESS)
                token.color == PlayerColor.GREEN && token.id == 3 -> token.copy(progress = FINISHED_PROGRESS - 1)
                token.color == PlayerColor.YELLOW && token.id == 0 -> token.copy(progress = 0)
                else -> token
            }
        }
        val state = base.copy(tokens = tokens, currentPlayerIndex = 0)

        // Red finishes 1st -> match continues, turn goes to Green (index 1)
        val redRoll = engine.applyRoll(state, 1)
        val redMove = engine.applyMove(redRoll.newState, 3)
        assertFalse("3-player game should continue for 2nd/3rd place", redMove.matchCompleted)
        assertEquals(1, redMove.playerFinishedRank)
        assertEquals(listOf(PlayerColor.RED), redMove.newState.rankings)
        assertEquals(1, redMove.newState.currentPlayerIndex)

        // Passing from Yellow (index 2) skips finished Red (index 0) and lands on Green (index 1)
        val yellowTurn = redMove.newState.copy(currentPlayerIndex = 2)
        val afterYellowPass = engine.passTurn(yellowTurn)
        assertEquals("Finished Red must be skipped", 1, afterYellowPass.currentPlayerIndex)

        // Green finishes 2nd -> only Yellow remains, match completes with full 1st/2nd/3rd rankings
        val greenRoll = engine.applyRoll(afterYellowPass, 1)
        val greenMove = engine.applyMove(greenRoll.newState, 3)
        assertTrue(greenMove.matchCompleted)
        assertEquals(2, greenMove.playerFinishedRank)
        assertEquals(
            listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW),
            greenMove.newState.rankings
        )
        assertEquals(GamePhase.GAME_OVER, greenMove.newState.phase)
    }

    @Test
    fun boardLayoutHas52UniqueOuterTrackCellsAndPrecomputedPoints() {
        assertEquals(52, BoardLayout.OUTER_TRACK.size)
        assertEquals(52, BoardLayout.OUTER_TRACK.toSet().size)
        assertEquals(8, BoardLayout.SAFE_TRACK_INDICES.size)
        PlayerColor.entries.forEach { color ->
            assertEquals(5, BoardLayout.homeColumnCells(color).size)
            for (progress in YARD_PROGRESS..FINISHED_PROGRESS) {
                val pt = BoardLayout.tokenGridPoint(color, 0, progress)
                assertTrue(pt.col in 0f..15f)
                assertTrue(pt.row in 0f..15f)
            }
        }
    }

    @Test
    fun diceRollerPriorityOverrideThenTouchZoneThenRandomAndExpiry() {
        val bounds = DiceBounds(left = 0f, top = 0f, width = 100f, height = 100f)
        val holder = RollOverrideHolder(expiryMs = REMOTE_OVERRIDE_EXPIRY_MS)

        // 1) Override takes priority even over bottom-left touch zone, and is one-shot
        holder.set(value = 3, nowMs = 1_000L)
        val firstRoll = rollDice(
            touchX = 10f,
            touchY = 90f,
            diceBounds = bounds,
            overrideHolder = holder,
            nowMs = 2_000L,
            random = Random(42)
        )
        assertEquals(3, firstRoll)
        assertNull("Override must be cleared after single use", holder.consume(2_001L))

        // 2) Override expires after 60 seconds
        holder.set(value = 5, nowMs = 1_000L)
        assertNull(holder.consume(nowMs = 1_000L + REMOTE_OVERRIDE_EXPIRY_MS + 1L))

        // 3) Center taps stay near uniform
        val rngNormal = Random(12345)
        var centerSixes = 0
        repeat(1000) {
            val v = rollDice(50f, 50f, bounds, overrideHolder = null, random = rngNormal)
            assertTrue(v in 1..6)
            if (v == 6) centerSixes++
        }
        assertTrue("Center taps should be near uniform, got $centerSixes", centerSixes in 110..230)

        // 4) Corner taps boost 6s when enabled, and stay uniform when disabled
        val rngBoost = Random(12345)
        var cornerSixes = 0
        repeat(1000) {
            val v = rollDice(10f, 90f, bounds, overrideHolder = null, touchBoostEnabled = true, random = rngBoost)
            if (v == 6) cornerSixes++
        }
        assertTrue("Corner taps should boost 6s without 100% determinism, got $cornerSixes", cornerSixes in 650..850)

        val rngDisabled = Random(12345)
        var disabledCornerSixes = 0
        repeat(1000) {
            val v = rollDice(10f, 90f, bounds, overrideHolder = null, touchBoostEnabled = false, random = rngDisabled)
            if (v == 6) disabledCornerSixes++
        }
        assertTrue("Disabled touch boost should stay uniform, got $disabledCornerSixes", disabledCornerSixes in 110..230)
    }
}
