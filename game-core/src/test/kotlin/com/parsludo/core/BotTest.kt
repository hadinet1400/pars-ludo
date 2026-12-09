package com.parsludo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BotTest {

    private fun engine(vararg rolls: Int) = GameEngine(RuleSet.IRANIAN, FixedDice(*rolls))

    @Test
    fun botTakesTheFinishingMove() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, Board.FINISHED - 1),
            Piece(1, PlayerColor.RED, 10),
            Piece(4, PlayerColor.BLUE, 10)
        )
        val state = GameState(
            seats = listOf(PlayerColor.RED, PlayerColor.BLUE),
            pieces = pieces,
            current = 0,
            phase = Phase.AWAITING_MOVE,
            dice = 1,
            sixesInRow = 0,
            turn = 1,
            winners = emptyList()
        )
        val moves = engine().legalMoves(state)
        val choice = Bot(BotLevel.HARD, 7L).chooseMove(state, moves)
        assertNotNull(choice)
        assertEquals(0, choice!!.pieceId)
    }

    @Test
    fun botPrefersACaptureOverACalmStep() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 10),
            Piece(1, PlayerColor.RED, 30),
            Piece(4, PlayerColor.BLUE, 24) // ring 11
        )
        // red 10 + 1 -> ring 11 captures blue
        val state = GameState(
            seats = listOf(PlayerColor.RED, PlayerColor.BLUE),
            pieces = pieces,
            current = 0,
            phase = Phase.AWAITING_MOVE,
            dice = 1,
            sixesInRow = 0,
            turn = 1,
            winners = emptyList()
        )
        assertEquals(11, Board.ringIndex(PlayerColor.BLUE, 24))
        val moves = engine().legalMoves(state)
        val choice = Bot(BotLevel.HARD, 11L).chooseMove(state, moves)
        assertEquals(0, choice!!.pieceId)
        assertEquals(1, choice.captures.size)
    }

    @Test
    fun botNeverReturnsAnIllegalMove() {
        repeat(50) { index ->
            val engine = GameEngine(RuleSet.IRANIAN, SeededDice(index.toLong()))
            var state = engine.newGame(PlayerColor.entries)
            var guard = 0
            while (state.phase != Phase.GAME_OVER && guard++ < 5000) {
                state = if (state.phase == Phase.AWAITING_ROLL) {
                    engine.roll(state)
                } else {
                    val moves = engine.legalMoves(state)
                    val choice = Bot(BotLevel.HARD, index.toLong()).chooseMove(state, moves)
                    assertNotNull(choice)
                    engine.apply(state, choice!!.pieceId)
                }
            }
        }
    }
}
