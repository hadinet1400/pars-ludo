package com.parsludo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private fun state(
        seats: List<PlayerColor> = listOf(PlayerColor.RED, PlayerColor.BLUE),
        pieces: List<Piece> = seats.flatMap { c -> (0 until 4).map { Piece(c.index * 4 + it, c, Board.YARD) } },
        dice: Int? = null,
        current: Int = 0,
        phase: Phase = Phase.AWAITING_MOVE,
        sixes: Int = 0
    ) = GameState(seats, pieces, current, phase, dice, sixes, 1, emptyList())

    private fun engine(vararg rolls: Int, rules: RuleSet = RuleSet.IRANIAN) =
        GameEngine(rules, FixedDice(*rolls))

    @Test
    fun pieceLeavesYardOnlyWithSix() {
        val engine = engine(6)
        val s = state(dice = 5)
        assertTrue(engine.legalMoves(s).isEmpty())

        val withSix = s.copy(dice = 6)
        val moves = engine.legalMoves(withSix)
        assertEquals(4, moves.size)
        assertTrue(moves.all { it.entersBoard && it.to == 0 })
    }

    @Test
    fun rollingASixGrantsAnotherRoll() {
        val engine = engine(6)
        var s = engine.newGame(listOf(PlayerColor.RED, PlayerColor.BLUE))
        s = engine.roll(s)
        assertEquals(Phase.AWAITING_MOVE, s.phase)
        s = engine.apply(s, PlayerColor.RED.index * 4)
        assertEquals(Phase.AWAITING_ROLL, s.phase)
        assertEquals(0, s.current)
        assertEquals(1, s.sixesInRow)
    }

    @Test
    fun exactRollIsRequiredToFinish() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, Board.FINISHED - 2),
            Piece(4, PlayerColor.BLUE, Board.YARD),
            Piece(5, PlayerColor.BLUE, Board.YARD),
            Piece(6, PlayerColor.BLUE, Board.YARD),
            Piece(7, PlayerColor.BLUE, Board.YARD)
        )
        val s = state(pieces = pieces, dice = 3)
        assertTrue(engine().legalMoves(s).isEmpty())

        val exact = s.copy(dice = 2)
        val moves = engine().legalMoves(exact)
        assertEquals(1, moves.size)
        assertTrue(moves.single().finishes)
        assertEquals(Board.FINISHED, moves.single().to)
    }

    @Test
    fun captureSendsEnemyHomeAndGrantsAnotherRoll() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 1),
            Piece(1, PlayerColor.RED, Board.YARD),
            Piece(2, PlayerColor.RED, Board.YARD),
            Piece(3, PlayerColor.RED, Board.YARD),
            Piece(4, PlayerColor.BLUE, 16) // same ring cell as red progress 3
        )
        val s = state(pieces = pieces, dice = 2)
        assertEquals(3, Board.ringIndex(PlayerColor.RED, 3))
        assertEquals(3, Board.ringIndex(PlayerColor.BLUE, 16))

        val engine = engine()
        val move = engine.legalMoves(s).single { it.pieceId == 0 }
        assertEquals(listOf(4), move.captures)

        val after = engine.apply(s, 0)
        assertEquals(Board.YARD, after.piece(4).progress)
        assertEquals(3, after.piece(0).progress)
        assertEquals(0, after.current)
        assertEquals(Phase.AWAITING_ROLL, after.phase)
    }

    @Test
    fun starCellsAreNotProtectedByDefault() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 6),
            Piece(4, PlayerColor.BLUE, 21) // blue 21 -> ring 8, a star cell
        )
        assertEquals(8, Board.ringIndex(PlayerColor.RED, 8))
        assertEquals(8, Board.ringIndex(PlayerColor.BLUE, 21))

        val s = state(pieces = pieces, dice = 2)
        val engine = engine()
        val move = engine.legalMoves(s).single { it.pieceId == 0 }
        assertEquals(listOf(4), move.captures)

        val after = engine.apply(s, 0)
        assertEquals(Board.YARD, after.piece(4).progress)
    }

    @Test
    fun protectionCanStillBeEnabledExplicitly() {
        val rules = RuleSet.IRANIAN.copy(safeCellsPreventCapture = true)
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 6),
            Piece(4, PlayerColor.BLUE, 21)
        )
        val s = state(pieces = pieces, dice = 2)
        val move = GameEngine(rules, FixedDice()).legalMoves(s).single { it.pieceId == 0 }
        assertTrue(move.captures.isEmpty())
    }

    @Test
    fun threeSixesForfeitTheTurn() {
        val engine = engine(6)
        val s = state(
            dice = null,
            phase = Phase.AWAITING_ROLL,
            sixes = 2
        )
        val after = engine.roll(s)
        assertEquals(1, after.current)
        assertEquals(0, after.sixesInRow)
        assertTrue(after.events.any { it is GameEvent.ThreeSixes })
    }

    @Test
    fun rollingWithoutMovesPassesTheTurn() {
        val engine = engine(2)
        val s = state(phase = Phase.AWAITING_ROLL)
        val after = engine.roll(s)
        assertEquals(1, after.current)
        assertEquals(Phase.AWAITING_ROLL, after.phase)
        assertTrue(after.events.any { it is GameEvent.NoMoves })
    }

    @Test
    fun firstPlayerHomeWinsTheGame() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, Board.FINISHED - 1),
            Piece(1, PlayerColor.RED, Board.FINISHED),
            Piece(2, PlayerColor.RED, Board.FINISHED),
            Piece(3, PlayerColor.RED, Board.FINISHED),
            Piece(4, PlayerColor.BLUE, 10)
        )
        val s = state(pieces = pieces, dice = 1)
        val after = engine().apply(s, 0)
        assertEquals(Phase.GAME_OVER, after.phase)
        assertEquals(listOf(PlayerColor.RED), after.winners)
        assertTrue(after.events.any { it is GameEvent.GameOver })
    }

    @Test
    fun twoEnemyPiecesCloseTheCell() {
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 5),
            Piece(1, PlayerColor.RED, Board.YARD),
            Piece(2, PlayerColor.RED, Board.YARD),
            Piece(3, PlayerColor.RED, Board.YARD),
            Piece(4, PlayerColor.BLUE, 21),
            Piece(5, PlayerColor.BLUE, 21)
        )
        assertEquals(8, Board.ringIndex(PlayerColor.RED, 8))
        assertEquals(8, Board.ringIndex(PlayerColor.BLUE, 21))

        val s = state(pieces = pieces, dice = 3)
        assertTrue("a held cell must be closed", engine().legalMoves(s).isEmpty())

        val open = RuleSet.IRANIAN.copy(blockWithTwoPieces = false)
        assertEquals(1, GameEngine(open, FixedDice()).legalMoves(s).size)
    }

    @Test
    fun stackingCanBeDisabled() {
        val rules = RuleSet.IRANIAN.copy(allowStacking = false)
        val pieces = listOf(
            Piece(0, PlayerColor.RED, 5),
            Piece(1, PlayerColor.RED, 3)
        )
        val s = state(pieces = pieces, dice = 2)
        val moves = GameEngine(rules, FixedDice()).legalMoves(s)
        assertTrue(moves.none { it.pieceId == 1 })
    }

    @Test
    fun illegalPieceIdDoesNotChangeState() {
        val s = state(dice = 6)
        val engine = engine()
        val after = engine.apply(s, 999)
        assertEquals(s, after)
    }

    @Test
    fun codecRoundTrips() {
        var s = engine(6, 3, 5).newGame(listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.BLUE))
        val gameEngine = engine(6)
        s = gameEngine.roll(s)
        s = gameEngine.apply(s, gameEngine.legalMoves(s).first().pieceId)

        val decoded = GameCodec.decode(GameCodec.encode(s))
        assertNotNull(decoded)
        assertEquals(s.copy(events = emptyList()), decoded)
    }

    @Test
    fun corruptedSaveReturnsNull() {
        assertNull(GameCodec.decode(""))
        assertNull(GameCodec.decode("v1|nonsense"))
        assertNull(GameCodec.decode("v1|RED,BLUE|0|AWAITING_ROLL|0|0|1||x"))
    }

    @Test
    fun randomGamesAlwaysTerminateWithAValidState() {
        repeat(200) { gameIndex ->
            val seats = when (gameIndex % 3) {
                0 -> listOf(PlayerColor.RED, PlayerColor.BLUE)
                1 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.BLUE)
                else -> PlayerColor.entries
            }
            val engine = GameEngine(RuleSet.IRANIAN, SeededDice(gameIndex.toLong()))
            var s = engine.newGame(seats)
            var steps = 0
            while (s.phase != Phase.GAME_OVER && steps < 20_000) {
                steps++
                s = when (s.phase) {
                    Phase.AWAITING_ROLL -> engine.roll(s)
                    Phase.AWAITING_MOVE -> {
                        val moves = engine.legalMoves(s)
                        assertTrue("AWAITING_MOVE without legal moves", moves.isNotEmpty())
                        engine.apply(s, moves[(steps * 31) % moves.size].pieceId)
                    }
                    Phase.GAME_OVER -> s
                }
                s.pieces.forEach { piece ->
                    assertTrue(piece.progress in -1..Board.FINISHED)
                    assertTrue(piece.color in seats)
                }
                assertEquals(seats.size, s.pieces.map { it.color }.distinct().size)
            }
            assertEquals("Game $gameIndex did not finish", Phase.GAME_OVER, s.phase)
            assertFalse(s.winners.isEmpty())
        }
    }
}
