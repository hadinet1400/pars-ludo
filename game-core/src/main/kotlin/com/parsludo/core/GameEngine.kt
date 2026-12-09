package com.parsludo.core

/**
 * Pure, deterministic state machine for Iranian manch.
 *
 * The UI only calls [newGame], [roll] and [apply]; every rule lives here so the
 * same code can run inside the Android app, inside unit tests and, later, on a
 * server that referees online matches.
 */
class GameEngine(
    val rules: RuleSet = RuleSet.IRANIAN,
    val dice: Dice = SeededDice()
) {

    fun newGame(seats: List<PlayerColor>): GameState {
        require(seats.size in 2..4) { "A game needs 2 to 4 seats" }
        require(seats.distinct().size == seats.size) { "Seat colours must be unique" }
        val perPlayer = rules.piecesPerPlayer.coerceIn(1, 4)
        val pieces = seats.flatMap { color ->
            (0 until perPlayer).map { slot -> Piece(color.index * 4 + slot, color, Board.YARD) }
        }
        return GameState(
            seats = seats,
            pieces = pieces,
            current = 0,
            phase = Phase.AWAITING_ROLL,
            dice = null,
            sixesInRow = 0,
            turn = 1,
            winners = emptyList()
        )
    }

    fun canRoll(state: GameState): Boolean = state.phase == Phase.AWAITING_ROLL

    /** Every move the current seat may legally make with the current roll. */
    fun legalMoves(state: GameState): List<Move> {
        val value = state.dice ?: return emptyList()
        if (state.phase != Phase.AWAITING_MOVE) return emptyList()
        val color = state.currentColor
        val moves = ArrayList<Move>(4)
        for (piece in state.piecesOf(color)) {
            if (piece.isHome) continue
            if (piece.isInYard) {
                if (value != rules.exitRoll) continue
                buildMove(state, piece, 0)?.let(moves::add)
            } else {
                var target = piece.progress + value
                if (target > Board.FINISHED) {
                    if (rules.exactFinishRequired) continue
                    target = Board.FINISHED
                }
                buildMove(state, piece, target)?.let(moves::add)
            }
        }
        return moves
    }

    fun playablePieceIds(state: GameState): Set<Int> = legalMoves(state).map { it.pieceId }.toSet()

    /**
     * Rolls for the current seat. Handles the three-sixes penalty and the
     * "no legal move" pass automatically, so the result is always a state that
     * is ready for the next decision.
     */
    fun roll(state: GameState): GameState {
        require(state.phase == Phase.AWAITING_ROLL) { "The engine is not waiting for a roll" }
        val value = dice.roll()
        val sixes = if (value == 6) state.sixesInRow + 1 else 0
        val rolled = state.copy(dice = value, events = listOf(GameEvent.Rolled(value)))

        if (value == rules.exitRoll && rules.threeSixesForfeitTurn && sixes >= 3) {
            val next = nextSeat(state, state.current)
            return rolled.copy(
                sixesInRow = 0,
                current = next,
                phase = Phase.AWAITING_ROLL,
                turn = state.turn + 1,
                events = listOf(GameEvent.Rolled(value), GameEvent.ThreeSixes, GameEvent.TurnChanged(state.seats[next]))
            )
        }

        val probe = rolled.copy(sixesInRow = sixes, phase = Phase.AWAITING_MOVE)
        if (legalMoves(probe).isNotEmpty()) return probe

        // Nothing can move: the turn simply passes, even when a six was rolled.
        val next = nextSeat(state, state.current)
        return rolled.copy(
            sixesInRow = 0,
            current = next,
            phase = Phase.AWAITING_ROLL,
            turn = state.turn + 1,
            events = rolled.events + GameEvent.NoMoves + GameEvent.TurnChanged(state.seats[next])
        )
    }

    /** Plays one legal move. Illegal or unknown piece ids leave the state untouched. */
    fun apply(state: GameState, pieceId: Int): GameState {
        if (state.phase != Phase.AWAITING_MOVE) return state
        val move = legalMoves(state).firstOrNull { it.pieceId == pieceId } ?: return state
        val color = state.currentColor

        val updated = state.pieces.map { piece ->
            when {
                piece.id == pieceId -> piece.copy(progress = move.to)
                piece.id in move.captures -> piece.copy(progress = Board.YARD)
                else -> piece
            }
        }

        val events = ArrayList<GameEvent>(4)
        events += GameEvent.Moved(color, pieceId, move.from, move.to)
        if (move.captures.isNotEmpty()) {
            events += GameEvent.Captured(color, move.captures.map { state.piece(it).color })
        }
        if (move.finishes) events += GameEvent.FinishedPiece(color)

        val allHome = updated.filter { it.color == color }.all { it.isHome }
        var winners = state.winners
        var current = state.current
        var sixes = state.sixesInRow
        var phase = Phase.AWAITING_ROLL
        var turn = state.turn

        if (allHome) {
            winners = winners + color
            val remaining = state.seats.count { it !in winners }
            if (rules.endOnFirstWinner || remaining <= 1) {
                phase = Phase.GAME_OVER
                events += GameEvent.GameOver(winners)
            } else {
                current = nextSeat(state, state.current)
                sixes = 0
                turn += 1
                events += GameEvent.TurnChanged(state.seats[current])
            }
        } else {
            val extraTurn = (state.dice == rules.exitRoll && rules.extraTurnOnSix) ||
                (move.captures.isNotEmpty() && rules.extraTurnOnCapture)
            if (!extraTurn) {
                current = nextSeat(state, state.current)
                sixes = 0
                turn += 1
                events += GameEvent.TurnChanged(state.seats[current])
            }
        }

        return state.copy(
            pieces = updated,
            current = current,
            phase = phase,
            sixesInRow = sixes,
            turn = turn,
            winners = winners,
            events = events
        )
    }

    private fun buildMove(state: GameState, piece: Piece, target: Int): Move? {
        val color = piece.color
        var safeLanding = false
        val captures = ArrayList<Int>(2)

        if (target in 0..Board.LAST_RING_STEP) {
            val ringIndex = Board.ringIndex(color, target)
            safeLanding = Board.isSafeRingIndex(ringIndex)

            val ownOnTarget = state.pieces.any {
                it.color == color && it.isOnRing && it.progress == target
            }
            if (ownOnTarget && !rules.allowStacking) return null

            val enemies = state.pieces.filter {
                it.color != color && it.isOnRing && Board.ringIndex(it.color, it.progress) == ringIndex
            }
            // Two pieces of one colour hold the cell: nobody may enter it, so
            // the only choices are staying put or passing the turn.
            if (rules.blockWithTwoPieces && enemies.size >= 2) return null

            val protectedBySafeCell = safeLanding && rules.safeCellsPreventCapture
            if (enemies.isNotEmpty() && !protectedBySafeCell) {
                enemies.forEach { captures += it.id }
            }
        }

        return Move(
            pieceId = piece.id,
            color = color,
            from = piece.progress,
            to = target,
            entersBoard = piece.isInYard,
            finishes = target >= Board.FINISHED,
            captures = captures,
            landsOnSafeCell = safeLanding
        )
    }

    private fun nextSeat(state: GameState, from: Int): Int {
        var index = from
        repeat(state.seats.size) {
            index = (index + 1) % state.seats.size
            val color = state.seats[index]
            if (rules.endOnFirstWinner || color !in state.winners) return index
        }
        return from
    }
}
