package com.parsludo.core

/** Seat colour. The index decides the start cell and the home column. */
enum class PlayerColor(val index: Int) {
    RED(0), GREEN(1), YELLOW(2), BLUE(3);

    companion object {
        fun of(index: Int): PlayerColor = entries[index % entries.size]
    }
}

/**
 * A board coordinate on the 15x15 grid. Row 0 is the top edge.
 */
data class Cell(val row: Int, val col: Int)

/**
 * One piece. [progress] is the distance travelled:
 *  -1        still in the yard,
 *  0..50     on the shared ring (0 is the player's own start cell),
 *  51..55    inside the player's private home column,
 *  56        home (finished).
 */
data class Piece(val id: Int, val color: PlayerColor, val progress: Int) {
    val isHome: Boolean get() = progress >= Board.FINISHED
    val isInYard: Boolean get() = progress < 0
    val isOnRing: Boolean get() = progress in 0..50
    val slot: Int get() = id % 4
}

enum class Phase { AWAITING_ROLL, AWAITING_MOVE, GAME_OVER }

/**
 * A legal move for the piece that is currently allowed to move.
 */
data class Move(
    val pieceId: Int,
    val color: PlayerColor,
    val from: Int,
    val to: Int,
    val entersBoard: Boolean,
    val finishes: Boolean,
    val captures: List<Int>,
    val landsOnSafeCell: Boolean
)

sealed interface GameEvent {
    data class Rolled(val value: Int) : GameEvent
    data object NoMoves : GameEvent
    data object ThreeSixes : GameEvent
    data class Moved(val color: PlayerColor, val pieceId: Int, val from: Int, val to: Int) : GameEvent
    data class Captured(val by: PlayerColor, val victims: List<PlayerColor>) : GameEvent
    data class FinishedPiece(val color: PlayerColor) : GameEvent
    data class TurnChanged(val color: PlayerColor) : GameEvent
    data class GameOver(val winners: List<PlayerColor>) : GameEvent
}

/**
 * Complete, immutable snapshot of a game. Everything needed to resume a saved
 * game lives here; dice randomness lives in the engine.
 */
data class GameState(
    val seats: List<PlayerColor>,
    val pieces: List<Piece>,
    val current: Int,
    val phase: Phase,
    val dice: Int?,
    val sixesInRow: Int,
    val turn: Int,
    val winners: List<PlayerColor>,
    val events: List<GameEvent> = emptyList()
) {
    val currentColor: PlayerColor get() = seats[current]

    fun piecesOf(color: PlayerColor): List<Piece> = pieces.filter { it.color == color }

    fun piece(id: Int): Piece = pieces.first { it.id == id }

    fun homeCount(color: PlayerColor): Int = piecesOf(color).count { it.isHome }

    fun isWinner(color: PlayerColor): Boolean = winners.contains(color)
}
