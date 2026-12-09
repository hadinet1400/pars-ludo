package com.parsludo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardTest {

    @Test
    fun ringHas52CellsAndIsAClosedLoop() {
        assertEquals(52, Board.ring.size)
        assertEquals(52, Board.ring.distinct().size)
        var diagonalTurns = 0
        Board.ring.forEachIndexed { index, cell ->
            val next = Board.ring[(index + 1) % Board.ring.size]
            val steps = kotlin.math.abs(cell.row - next.row) + kotlin.math.abs(cell.col - next.col)
            assertTrue("Ring breaks between $cell and $next", steps in 1..2)
            if (steps == 2) diagonalTurns++
        }
        // The classic board turns diagonally at the four inner corners.
        assertEquals(4, diagonalTurns)
    }

    @Test
    fun seatsAreSymmetric() {
        val expectedStarts = mapOf(
            PlayerColor.RED to Cell(6, 1),
            PlayerColor.GREEN to Cell(1, 8),
            PlayerColor.YELLOW to Cell(8, 13),
            PlayerColor.BLUE to Cell(13, 6)
        )
        expectedStarts.forEach { (color, cell) ->
            assertEquals(cell, Board.ring[Board.startIndex(color)])
            assertEquals(cell, Board.cellOf(color, 0))
        }
        assertEquals(listOf(0, 13, 26, 39), PlayerColor.entries.map { Board.startIndex(it) })
    }

    @Test
    fun homeColumnStartsRightAfterTheEntryCell() {
        PlayerColor.entries.forEach { color ->
            val entry = Board.ring[Board.entryIndex(color)]
            val firstHome = Board.homeCell(color, 0)
            assertTrue("$color entry $entry does not touch $firstHome", Board.areAdjacent(entry, firstHome))

            // 50 ring steps then six home steps is the full route.
            assertEquals(entry, Board.cellOf(color, 50))
            assertEquals(firstHome, Board.cellOf(color, 51))
            assertEquals(Board.homeCell(color, 3), Board.cellOf(color, 54))
            assertEquals(Board.homeCell(color, 3), Board.cellOf(color, 55))
        }
    }

    @Test
    fun everyProgressHasAUniqueCellInsideTheColumn() {
        PlayerColor.entries.forEach { color ->
            val homeCells = (51..54).map { Board.cellOf(color, it) }
            assertEquals(4, homeCells.distinct().size)
            val ringCells = (0..50).map { Board.cellOf(color, it) }
            assertEquals(51, ringCells.distinct().size)
        }
    }

    @Test
    fun everySeatHasItsOwnStartCell() {
        val starts = PlayerColor.entries.map { Board.ringIndex(it, 0) }
        assertEquals(4, starts.distinct().size)
    }

    @Test
    fun yardsHaveFourDistinctCells() {
        PlayerColor.entries.forEach { color ->
            assertEquals(4, Board.yardCells(color).distinct().size)
        }
    }
}
