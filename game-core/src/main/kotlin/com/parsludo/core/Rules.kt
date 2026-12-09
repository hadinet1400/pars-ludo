package com.parsludo.core

/**
 * Iranian manch rules. The defaults follow the classic Iranian game:
 * exit with a six, a six grants another roll, capturing sends the opponent
 * back to the yard and grants another roll, three sixes in a row lose the turn,
 * and the last step must be exact.
 */
data class RuleSet(
    val exitRoll: Int = 6,
    val extraTurnOnSix: Boolean = true,
    val extraTurnOnCapture: Boolean = true,
    val threeSixesForfeitTurn: Boolean = true,
    val exactFinishRequired: Boolean = true,
    val safeCellsPreventCapture: Boolean = true,
    val allowStacking: Boolean = true,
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
