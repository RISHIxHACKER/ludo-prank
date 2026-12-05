package com.example.game

const val YARD_PROGRESS = -1
const val MAX_TRACK_PROGRESS = 50
const val FINISHED_PROGRESS = 56
const val TOKENS_PER_PLAYER = 4
const val OUTER_TRACK_LENGTH = 52

enum class PlayerColor(
    val startTrackIndex: Int,
    val defaultName: String
) {
    RED(startTrackIndex = 0, defaultName = "Red"),
    GREEN(startTrackIndex = 13, defaultName = "Green"),
    YELLOW(startTrackIndex = 26, defaultName = "Yellow"),
    BLUE(startTrackIndex = 39, defaultName = "Blue")
}

data class Player(
    val color: PlayerColor,
    val name: String
)

data class Token(
    val color: PlayerColor,
    val id: Int,
    val progress: Int = YARD_PROGRESS
) {
    val stableKey: Int
        get() = color.ordinal * TOKENS_PER_PLAYER + id

    val isInYard: Boolean
        get() = progress == YARD_PROGRESS

    val isFinished: Boolean
        get() = progress == FINISHED_PROGRESS

    val isOnOuterTrack: Boolean
        get() = progress in 0..MAX_TRACK_PROGRESS

    val isInHomeColumn: Boolean
        get() = progress in (MAX_TRACK_PROGRESS + 1) until FINISHED_PROGRESS

    val globalTrackIndex: Int?
        get() = if (isOnOuterTrack) {
            (color.startTrackIndex + progress) % OUTER_TRACK_LENGTH
        } else {
            null
        }
}

enum class GamePhase {
    WAITING_FOR_ROLL,
    ROLLING,
    WAITING_FOR_MOVE,
    ANIMATING_MOVE,
    GAME_OVER
}

enum class TurnEvent {
    NEED_ROLL,
    PICK_TOKEN,
    NO_LEGAL_MOVES,
    THREE_SIXES,
    EXTRA_TURN_SIX,
    CAPTURED_BONUS,
    HOME_BONUS
}

data class CapturedTokenInfo(
    val color: PlayerColor,
    val tokenId: Int,
    val fromProgress: Int
)

data class GameState(
    val players: List<Player>,
    val tokens: List<Token>,
    val currentPlayerIndex: Int = 0,
    val diceValue: Int = 1,
    val hasRolledThisTurn: Boolean = false,
    val consecutiveSixes: Int = 0,
    val phase: GamePhase = GamePhase.WAITING_FOR_ROLL,
    val legalTokenIds: List<Int> = emptyList(),
    val rankings: List<PlayerColor> = emptyList(),
    val winner: PlayerColor? = null,
    val turnEvent: TurnEvent = TurnEvent.NEED_ROLL
) {
    val currentPlayer: Player
        get() = players[currentPlayerIndex]

    fun tokensFor(color: PlayerColor): List<Token> =
        tokens.filter { it.color == color }

    fun finishedCount(color: PlayerColor): Int =
        tokens.count { it.color == color && it.isFinished }

    fun playerByColor(color: PlayerColor): Player? =
        players.firstOrNull { it.color == color }

    fun rankOf(color: PlayerColor): Int? {
        val idx = rankings.indexOf(color)
        return if (idx >= 0) idx + 1 else null
    }
}

data class RollResult(
    val newState: GameState,
    val diceValue: Int,
    val legalTokenIds: List<Int>,
    val threeSixesBust: Boolean,
    val noLegalMoves: Boolean
)

data class MoveResult(
    val newState: GameState,
    val movedTokenColor: PlayerColor,
    val movedTokenId: Int,
    val pathProgressSteps: List<Int>,
    val capturedTokens: List<CapturedTokenInfo>,
    val reachedHome: Boolean,
    val playerFinishedRank: Int?,
    val matchCompleted: Boolean,
    val extraTurn: Boolean
)
