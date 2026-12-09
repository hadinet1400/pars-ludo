package com.parsludo.core

/**
 * Geometry of the board: a 15x15 grid with a 52 cell shared ring, four 4 cell
 * home lanes (one cell per piece) leading into the centre triangles and four
 * 6x6 yards. A piece needs progress 55 (the centre spot) to be home.
 *
 * Ring order (clockwise). Index 0 is the red start cell; every other seat starts
 * 13 cells later, which keeps the four seats perfectly symmetric.
 */
object Board {
    const val SIZE = 15
    const val RING_LENGTH = 52
    const val HOME_LENGTH = 4

    /** progress value of a piece that is still in its yard. */
    const val YARD = -1

    /** progress value of a piece that reached home. */
    const val FINISHED = 55

    /** Last ring progress value; the next step enters the home column. */
    const val LAST_RING_STEP = 50

    val ring: List<Cell> = listOf(
        // left arm, top row, moving right
        Cell(6, 1), Cell(6, 2), Cell(6, 3), Cell(6, 4), Cell(6, 5),
        // top arm, left column, moving up
        Cell(5, 6), Cell(4, 6), Cell(3, 6), Cell(2, 6), Cell(1, 6), Cell(0, 6),
        Cell(0, 7), Cell(0, 8),
        // top arm, right column, moving down
        Cell(1, 8), Cell(2, 8), Cell(3, 8), Cell(4, 8), Cell(5, 8),
        // right arm, top row, moving right
        Cell(6, 9), Cell(6, 10), Cell(6, 11), Cell(6, 12), Cell(6, 13), Cell(6, 14),
        Cell(7, 14), Cell(8, 14),
        // right arm, bottom row, moving left
        Cell(8, 13), Cell(8, 12), Cell(8, 11), Cell(8, 10), Cell(8, 9),
        // bottom arm, right column, moving down
        Cell(9, 8), Cell(10, 8), Cell(11, 8), Cell(12, 8), Cell(13, 8), Cell(14, 8),
        Cell(14, 7), Cell(14, 6),
        // bottom arm, left column, moving up
        Cell(13, 6), Cell(12, 6), Cell(11, 6), Cell(10, 6), Cell(9, 6),
        // left arm, bottom row, moving left
        Cell(8, 5), Cell(8, 4), Cell(8, 3), Cell(8, 2), Cell(8, 1), Cell(8, 0),
        Cell(7, 0), Cell(6, 0)
    )

    /** The eight protected cells: the four start cells and the four star cells. */
    val safeRingIndices: Set<Int> = setOf(0, 13, 26, 39, 8, 21, 34, 47)

    private val homeColumns: Map<PlayerColor, List<Cell>> = mapOf(
        PlayerColor.RED to (1..4).map { Cell(7, it) },
        PlayerColor.GREEN to (1..4).map { Cell(it, 7) },
        PlayerColor.YELLOW to (10..13).reversed().map { Cell(7, it) },
        PlayerColor.BLUE to (10..13).reversed().map { Cell(it, 7) }
    )

    private val yards: Map<PlayerColor, List<Cell>> = mapOf(
        PlayerColor.RED to listOf(Cell(1, 1), Cell(1, 4), Cell(4, 1), Cell(4, 4)),
        PlayerColor.GREEN to listOf(Cell(1, 10), Cell(1, 13), Cell(4, 10), Cell(4, 13)),
        PlayerColor.YELLOW to listOf(Cell(10, 10), Cell(10, 13), Cell(13, 10), Cell(13, 13)),
        PlayerColor.BLUE to listOf(Cell(10, 1), Cell(10, 4), Cell(13, 1), Cell(13, 4))
    )

    fun startIndex(color: PlayerColor): Int = color.index * 13

    /** Ring index reached by a piece of [color] that travelled [progress] steps. */
    fun ringIndex(color: PlayerColor, progress: Int): Int =
        (startIndex(color) + progress) % RING_LENGTH

    /** The ring cell just before the player's home column. */
    fun entryIndex(color: PlayerColor): Int = (startIndex(color) + LAST_RING_STEP) % RING_LENGTH

    fun isSafeRingIndex(index: Int): Boolean = index in safeRingIndices

    fun isSafeProgress(color: PlayerColor, progress: Int): Boolean =
        progress in 0..LAST_RING_STEP && isSafeRingIndex(ringIndex(color, progress))

    fun homeCell(color: PlayerColor, slot: Int): Cell = homeColumns.getValue(color)[slot]

    fun yardCell(color: PlayerColor, slot: Int): Cell = yards.getValue(color)[slot % 4]

    fun yardCells(color: PlayerColor): List<Cell> = yards.getValue(color)

    fun homeColumn(color: PlayerColor): List<Cell> = homeColumns.getValue(color)

    /** Where a piece is drawn on the grid. */
    fun cellOf(color: PlayerColor, progress: Int, slot: Int = 0): Cell = when {
        progress < 0 -> yardCell(color, slot)
        progress <= LAST_RING_STEP -> ring[ringIndex(color, progress)]
        else -> homeCell(color, (progress - 51).coerceIn(0, HOME_LENGTH - 1))
    }

    /** True when the two cells touch (used by tests and by animation paths). */
    fun areAdjacent(a: Cell, b: Cell): Boolean =
        (kotlin.math.abs(a.row - b.row) + kotlin.math.abs(a.col - b.col)) == 1
}
