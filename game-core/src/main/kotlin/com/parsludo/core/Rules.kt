package com.parsludo.core

/**
 * Rules of the game. Defaults follow the competitive Iranian variant used by
 * the popular mobile tables: no protected cells at all, so a piece standing
 * anywhere on the ring can be sent home; exiting needs a six, a capture or a
 * six gives another roll, three sixes in a row lose the turn, and the last step
 * must be exact. A player wins as soon as all four pieces are home.
 */
data class RuleSet(
    val exitRoll: Int = 6,
    val extraTurnOnSix: Boolean = true,
    val extraTurnOnCapture: Boolean = true,
    val threeSixesForfeitTurn: Boolean = true,
    val exactFinishRequired: Boolean = true,
    /** Legacy switch: when false (default) no cell is protected. */
    val safeCellsPreventCapture: Boolean = false,
    val allowStacking: Boolean = true,
    /** Two pieces on one cell block every other piece from entering it. */
    val blockWithTwoPieces: Boolean = true,
    val endOnFirstWinner: Boolean = true,
    val piecesPerPlayer: Int = 4
) {
    companion object {
        /** Classic Iranian manch. */
        val IRANIAN = RuleSet()

        /** Fast two-piece variant, handy for short online matches. */
        val QUICK = RuleSet(piecesPerPlayer = 2, endOnFirstWinner = true)
    }
}
