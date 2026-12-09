package com.parsludo.core

enum class BotLevel { EASY, MEDIUM, HARD }

/**
 * Heuristic bot. It scores every legal move on progress, captures, safety and
 * danger, then adds noise depending on the level. Deliberately cheap: it runs
 * on the main thread budget of a mid-range phone in well under a millisecond.
 */
class Bot(
    val level: BotLevel = BotLevel.MEDIUM,
    seed: Long = System.nanoTime()
) {
    private val rng = SeededDice(seed)

    fun chooseMove(state: GameState, moves: List<Move> = emptyList()): Move? {
        val legal = if (moves.isNotEmpty()) moves else return null
        if (legal.size == 1) return legal.first()

        return when (level) {
            BotLevel.EASY -> if (rng.nextLong().mod(10L) < 3L) best(state, legal) else legal.randomIndex()
            BotLevel.MEDIUM -> best(state, legal, noise = 90.0)
            BotLevel.HARD -> best(state, legal, noise = 0.0)
        }
    }

    private fun List<Move>.randomIndex(): Move = this[(rng.nextLong().mod(size.toLong())).toInt()]

    private fun best(state: GameState, moves: List<Move>, noise: Double = 0.0): Move {
        var bestMove = moves.first()
        var bestScore = Double.NEGATIVE_INFINITY
        for (move in moves) {
            var score = score(state, move)
            if (noise > 0.0) score += (rng.nextLong().mod((noise * 100).toLong()) / 100.0)
            if (score > bestScore) {
                bestScore = score
                bestMove = move
            }
        }
        return bestMove
    }

    fun score(state: GameState, move: Move): Double {
        var score = 0.0

        if (move.finishes) score += 1000.0
        if (move.entersBoard) score += 140.0
        if (move.to in 51..55) score += 35.0
        if (move.landsOnSafeCell) score += 45.0

        score += (move.to - move.from).coerceAtLeast(0) * 1.0

        for (victimId in move.captures) {
            val victim = state.piece(victimId)
            score += 260.0 + victim.progress.coerceAtLeast(0) * 3.0
            if (victim.progress >= 40) score += 150.0
        }

        val dangerBefore = danger(state, move.color, move.from)
        val dangerAfter = danger(state, move.color, move.to)
        score += (dangerBefore - dangerAfter) * 55.0

        // Leaving the yard also frees a piece from being permanently idle.
        if (move.entersBoard) score += dangerAfter * -10.0

        return score
    }

    /** Weighted number of enemy pieces that could capture a piece standing here. */
    fun danger(state: GameState, color: PlayerColor, progress: Int): Double {
        if (progress !in 0..Board.LAST_RING_STEP) return 0.0
        val ringIndex = Board.ringIndex(color, progress)
        if (Board.isSafeRingIndex(ringIndex)) return 0.0

        var total = 0.0
        for (piece in state.pieces) {
            if (piece.color == color || !piece.isOnRing) continue
            val distance = (ringIndex - Board.ringIndex(piece.color, piece.progress) + Board.RING_LENGTH) %
                Board.RING_LENGTH
            if (distance in 1..6) total += (7 - distance) / 6.0
        }
        return total
    }
}
