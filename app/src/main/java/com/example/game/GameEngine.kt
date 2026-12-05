package com.example.game

/**
 * Pure Kotlin Ludo rules engine with zero Android dependencies.
 * Supports 2-4 players, automatic skipping of finished players, and 1st/2nd/3rd podium rankings.
 */
class GameEngine {

    fun activeColorsForPlayerCount(playerCount: Int): List<PlayerColor> = when (playerCount) {
        2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
        3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
        else -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE)
    }

    fun createNewGame(players: List<Player>): GameState {
        require(players.size in 2..4) { "Ludo supports 2 to 4 players." }
        val tokens = players.flatMap { player ->
            (0 until TOKENS_PER_PLAYER).map { tokenId ->
                Token(color = player.color, id = tokenId, progress = YARD_PROGRESS)
            }
        }
        return GameState(
            players = players,
            tokens = tokens,
            currentPlayerIndex = 0,
            diceValue = 1,
            hasRolledThisTurn = false,
            consecutiveSixes = 0,
            phase = GamePhase.WAITING_FOR_ROLL,
            legalTokenIds = emptyList(),
            rankings = emptyList(),
            winner = null,
            turnEvent = TurnEvent.NEED_ROLL
        )
    }

    fun legalMoves(state: GameState, diceValue: Int): List<Int> {
        require(diceValue in 1..6) { "Dice value must be between 1 and 6." }
        val activeColor = state.currentPlayer.color
        if (activeColor in state.rankings) return emptyList()
        return state.tokensFor(activeColor)
            .filter { canTokenMove(it, diceValue) }
            .map { it.id }
    }

    fun canTokenMove(token: Token, diceValue: Int): Boolean {
        if (token.isFinished) return false
        if (token.isInYard) return diceValue == 6
        return token.progress + diceValue <= FINISHED_PROGRESS
    }

    fun applyRoll(state: GameState, diceValue: Int): RollResult {
        require(diceValue in 1..6) { "Dice value must be between 1 and 6." }
        val updatedSixes = if (diceValue == 6) state.consecutiveSixes + 1 else 0

        if (updatedSixes >= 3) {
            val bustState = state.copy(
                diceValue = diceValue,
                hasRolledThisTurn = true,
                consecutiveSixes = 0,
                phase = GamePhase.WAITING_FOR_ROLL,
                legalTokenIds = emptyList(),
                turnEvent = TurnEvent.THREE_SIXES
            )
            return RollResult(
                newState = bustState,
                diceValue = diceValue,
                legalTokenIds = emptyList(),
                threeSixesBust = true,
                noLegalMoves = false
            )
        }

        val legalIds = legalMoves(state, diceValue)
        if (legalIds.isEmpty()) {
            val noMoveState = state.copy(
                diceValue = diceValue,
                hasRolledThisTurn = true,
                consecutiveSixes = 0,
                phase = GamePhase.WAITING_FOR_ROLL,
                legalTokenIds = emptyList(),
                turnEvent = TurnEvent.NO_LEGAL_MOVES
            )
            return RollResult(
                newState = noMoveState,
                diceValue = diceValue,
                legalTokenIds = emptyList(),
                threeSixesBust = false,
                noLegalMoves = true
            )
        }

        val moveWaitState = state.copy(
            diceValue = diceValue,
            hasRolledThisTurn = true,
            consecutiveSixes = updatedSixes,
            phase = GamePhase.WAITING_FOR_MOVE,
            legalTokenIds = legalIds,
            turnEvent = TurnEvent.PICK_TOKEN
        )
        return RollResult(
            newState = moveWaitState,
            diceValue = diceValue,
            legalTokenIds = legalIds,
            threeSixesBust = false,
            noLegalMoves = false
        )
    }

    fun passTurn(state: GameState): GameState {
        if (state.phase == GamePhase.GAME_OVER) return state
        val nextIndex = findNextUnfinishedPlayerIndex(
            players = state.players,
            currentIndex = state.currentPlayerIndex,
            rankings = state.rankings
        )
        return state.copy(
            currentPlayerIndex = nextIndex,
            hasRolledThisTurn = false,
            consecutiveSixes = 0,
            phase = GamePhase.WAITING_FOR_ROLL,
            legalTokenIds = emptyList(),
            turnEvent = TurnEvent.NEED_ROLL
        )
    }

    fun applyMove(state: GameState, tokenId: Int): MoveResult {
        val activeColor = state.currentPlayer.color
        val diceValue = state.diceValue
        val token = state.tokens.firstOrNull { it.color == activeColor && it.id == tokenId }
            ?: throw IllegalArgumentException("Token $tokenId not found for $activeColor")

        require(canTokenMove(token, diceValue)) {
            "Token $tokenId for $activeColor cannot move with dice value $diceValue"
        }

        val targetProgress = if (token.isInYard) 0 else token.progress + diceValue
        val pathSteps = if (token.isInYard) {
            listOf(0)
        } else {
            ((token.progress + 1)..targetProgress).toList()
        }

        val movedToken = token.copy(progress = targetProgress)
        val landedTrackIndex = movedToken.globalTrackIndex
        val canCaptureHere = landedTrackIndex != null && !BoardLayout.isSafeTrackIndex(landedTrackIndex)

        val captured = mutableListOf<CapturedTokenInfo>()
        val updatedTokens = state.tokens.map { current ->
            when {
                current.color == activeColor && current.id == tokenId -> movedToken
                canCaptureHere &&
                    current.color != activeColor &&
                    current.globalTrackIndex == landedTrackIndex -> {
                    captured.add(
                        CapturedTokenInfo(
                            color = current.color,
                            tokenId = current.id,
                            fromProgress = current.progress
                        )
                    )
                    current.copy(progress = YARD_PROGRESS)
                }
                else -> current
            }
        }

        val reachedHome = targetProgress == FINISHED_PROGRESS
        val playerJustCompletedAll = updatedTokens
            .filter { it.color == activeColor }
            .all { it.isFinished } && activeColor !in state.rankings

        var updatedRankings = if (playerJustCompletedAll) {
            state.rankings + activeColor
        } else {
            state.rankings
        }
        val playerFinishedRank = if (playerJustCompletedAll) updatedRankings.size else null

        val unfinishedColors = state.players.map { it.color }.filter { it !in updatedRankings }
        val matchCompleted = unfinishedColors.size <= 1
        if (matchCompleted && unfinishedColors.size == 1) {
            updatedRankings = updatedRankings + unfinishedColors.first()
        }

        val rolledSix = diceValue == 6
        val extraTurn = !matchCompleted &&
            !playerJustCompletedAll &&
            (rolledSix || captured.isNotEmpty() || reachedHome)

        val nextPlayerIndex = when {
            matchCompleted -> state.currentPlayerIndex
            extraTurn -> state.currentPlayerIndex
            else -> findNextUnfinishedPlayerIndex(
                players = state.players,
                currentIndex = state.currentPlayerIndex,
                rankings = updatedRankings
            )
        }

        val nextSixes = when {
            matchCompleted || playerJustCompletedAll -> 0
            extraTurn && rolledSix -> state.consecutiveSixes
            else -> 0
        }

        val nextEvent = when {
            matchCompleted -> TurnEvent.NEED_ROLL
            playerJustCompletedAll -> TurnEvent.NEED_ROLL
            captured.isNotEmpty() -> TurnEvent.CAPTURED_BONUS
            reachedHome -> TurnEvent.HOME_BONUS
            rolledSix -> TurnEvent.EXTRA_TURN_SIX
            else -> TurnEvent.NEED_ROLL
        }

        val winnerColor = updatedRankings.firstOrNull()

        val newState = state.copy(
            tokens = updatedTokens,
            currentPlayerIndex = nextPlayerIndex,
            hasRolledThisTurn = false,
            consecutiveSixes = nextSixes,
            phase = if (matchCompleted) GamePhase.GAME_OVER else GamePhase.WAITING_FOR_ROLL,
            legalTokenIds = emptyList(),
            rankings = updatedRankings,
            winner = winnerColor,
            turnEvent = nextEvent
        )

        return MoveResult(
            newState = newState,
            movedTokenColor = activeColor,
            movedTokenId = tokenId,
            pathProgressSteps = pathSteps,
            capturedTokens = captured,
            reachedHome = reachedHome,
            playerFinishedRank = playerFinishedRank,
            matchCompleted = matchCompleted,
            extraTurn = extraTurn
        )
    }

    private fun findNextUnfinishedPlayerIndex(
        players: List<Player>,
        currentIndex: Int,
        rankings: List<PlayerColor>
    ): Int {
        val count = players.size
        for (offset in 1..count) {
            val idx = (currentIndex + offset) % count
            if (players[idx].color !in rankings) {
                return idx
            }
        }
        return currentIndex
    }
}
