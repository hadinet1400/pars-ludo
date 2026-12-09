package com.parsludo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import com.parsludo.app.game.MoveAnimation
import com.parsludo.app.ui.theme.Palette
import com.parsludo.core.Board
import com.parsludo.core.Cell
import com.parsludo.core.GameState
import com.parsludo.core.Piece
import com.parsludo.core.PlayerColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

private data class PlacedPiece(
    val piece: Piece,
    val x: Float,
    val y: Float,
    val radius: Float
)

private data class Yard(val color: PlayerColor, val row: Int, val col: Int)

private val yards = listOf(
    Yard(PlayerColor.RED, 0, 0),
    Yard(PlayerColor.GREEN, 0, 9),
    Yard(PlayerColor.YELLOW, 9, 9),
    Yard(PlayerColor.BLUE, 9, 0)
)

private val starIndices = setOf(8, 21, 34, 47)

@Composable
fun BoardCanvas(
    game: GameState,
    playable: Set<Int>,
    animation: MoveAnimation?,
    animationProgress: Float,
    pulse: Float,
    onPieceClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier.pointerInput(game, playable, animation?.token) {
            detectTapGestures { offset ->
                val cell = size.width / Board.SIZE.toFloat()
                val pieces = computePieces(game, animation, animationProgress, cell)
                val hit = pieces
                    .asSequence()
                    .filter { it.piece.id != animation?.pieceId }
                    .minByOrNull { placed ->
                        val dx = placed.x - offset.x
                        val dy = placed.y - offset.y
                        dx * dx + dy * dy
                    } ?: return@detectTapGestures

                val dx = hit.x - offset.x
                val dy = hit.y - offset.y
                val reach = cell * 0.62f
                if (dx * dx + dy * dy <= reach * reach) onPieceClick(hit.piece.id)
            }
        }
    ) {
        drawBoard(game, animation, animationProgress, playable, pulse)
    }
}

private fun DrawScope.drawBoard(
    game: GameState,
    animation: MoveAnimation?,
    progress: Float,
    playable: Set<Int>,
    pulse: Float
) {
    val cell = size.minDimension / Board.SIZE
    val boardSide = cell * Board.SIZE
    val boardPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = boardSide,
                bottom = boardSide,
                cornerRadius = CornerRadius(cell * 0.55f)
            )
        )
    }

    clipPath(boardPath) {
        drawRect(Palette.Cream, size = Size(boardSide, boardSide))
        drawYards(cell)
        drawRing(cell)
        drawCenter(cell)
        drawHomeColumns(cell)
    }

    drawPath(
        path = boardPath,
        color = Palette.Gold.copy(alpha = 0.45f),
        style = Stroke(width = cell * 0.07f)
    )

    drawPieces(game, animation, progress, playable, pulse, cell)
}

private fun DrawScope.drawYards(cell: Float) {
    yards.forEach { yard ->
        val inset = cell * 0.24f
        val topLeft = Offset(yard.col * cell + inset, yard.row * cell + inset)
        val side = cell * 6f - inset * 2f
        val color = Palette.of(yard.color)

        drawRoundRect(
            color = color.copy(alpha = 0.22f),
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = CornerRadius(cell * 0.55f)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.55f),
            topLeft = Offset(topLeft.x + cell * 0.6f, topLeft.y + cell * 0.6f),
            size = Size(side - cell * 1.2f, side - cell * 1.2f),
            cornerRadius = CornerRadius(cell * 0.4f)
        )

        Board.yardCells(yard.color).forEach { slot ->
            val center = Offset((slot.col + 0.5f) * cell, (slot.row + 0.5f) * cell)
            drawCircle(
                color = color.copy(alpha = 0.10f),
                radius = cell * 0.36f,
                center = center
            )
            drawCircle(
                color = color.copy(alpha = 0.55f),
                radius = cell * 0.36f,
                center = center,
                style = Stroke(width = cell * 0.07f)
            )
        }
    }
}

private fun DrawScope.drawRing(cell: Float) {
    Board.ring.forEachIndexed { index, ringCell ->
        val topLeft = Offset(ringCell.col * cell, ringCell.row * cell)
        val isStart = index % 13 == 0
        val fill = if (isStart) {
            Palette.of(PlayerColor.of(index / 13)).copy(alpha = 0.55f)
        } else {
            Palette.CreamCell
        }

        drawRect(fill, topLeft = topLeft, size = Size(cell, cell))
        drawRect(
            color = Palette.Line,
            topLeft = topLeft,
            size = Size(cell, cell),
            style = Stroke(width = cell * 0.035f)
        )

        if (index in starIndices) {
            drawStar(
                center = Offset((ringCell.col + 0.5f) * cell, (ringCell.row + 0.5f) * cell),
                radius = cell * 0.26f,
                color = Palette.Gold.copy(alpha = 0.85f)
            )
        }
    }
}

private fun DrawScope.drawCenter(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val side = 3f * cell
    val midX = left + side / 2f
    val midY = top + side / 2f

    fun triangle(color: PlayerColor, a: Offset, b: Offset) {
        val path = Path().apply {
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            lineTo(midX, midY)
            close()
        }
        drawPath(path, Palette.of(color).copy(alpha = 0.78f))
    }

    triangle(PlayerColor.GREEN, Offset(left, top), Offset(left + side, top))
    triangle(PlayerColor.YELLOW, Offset(left + side, top), Offset(left + side, top + side))
    triangle(PlayerColor.BLUE, Offset(left + side, top + side), Offset(left, top + side))
    triangle(PlayerColor.RED, Offset(left, top + side), Offset(left, top))

    drawRect(
        color = Palette.Gold.copy(alpha = 0.5f),
        topLeft = Offset(left, top),
        size = Size(side, side),
        style = Stroke(width = cell * 0.05f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = cell * 0.34f,
        center = Offset(midX, midY)
    )
    drawCircle(
        color = Palette.Gold,
        radius = cell * 0.34f,
        center = Offset(midX, midY),
        style = Stroke(width = cell * 0.06f)
    )
}

private fun DrawScope.drawHomeColumns(cell: Float) {
    PlayerColor.entries.forEach { color ->
        Board.homeColumn(color).forEachIndexed { index, homeCell ->
            val alpha = (0.30f + index * 0.11f).coerceAtMost(0.92f)
            val topLeft = Offset(homeCell.col * cell, homeCell.row * cell)
            drawRect(
                color = Palette.of(color).copy(alpha = alpha),
                topLeft = topLeft,
                size = Size(cell, cell)
            )
            drawRect(
                color = Palette.Line.copy(alpha = 0.8f),
                topLeft = topLeft,
                size = Size(cell, cell),
                style = Stroke(width = cell * 0.03f)
            )
        }
    }
}

private fun DrawScope.drawPieces(
    game: GameState,
    animation: MoveAnimation?,
    progress: Float,
    playable: Set<Int>,
    pulse: Float,
    cell: Float
) {
    computePieces(game, animation, progress, cell).forEach { placed ->
        val color = Palette.of(placed.piece.color)
        val isPlayable = placed.piece.id in playable
        val radius = placed.radius

        if (isPlayable) {
            drawCircle(
                color = Palette.Gold.copy(alpha = 0.35f + 0.35f * pulse),
                radius = radius * (1.28f + 0.08f * pulse),
                center = Offset(placed.x, placed.y)
            )
            drawCircle(
                color = Palette.Gold,
                radius = radius * (1.28f + 0.08f * pulse),
                center = Offset(placed.x, placed.y),
                style = Stroke(width = cell * 0.045f)
            )
        }

        drawCircle(
            color = Color.Black.copy(alpha = 0.22f),
            radius = radius,
            center = Offset(placed.x, placed.y + cell * 0.045f)
        )
        drawCircle(color = color, radius = radius, center = Offset(placed.x, placed.y))
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = radius,
            center = Offset(placed.x, placed.y),
            style = Stroke(width = radius * 0.20f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = radius * 0.28f,
            center = Offset(placed.x - radius * 0.28f, placed.y - radius * 0.30f)
        )
    }
}

private fun computePieces(
    game: GameState,
    animation: MoveAnimation?,
    progress: Float,
    cell: Float
): List<PlacedPiece> {
    val grouped = LinkedHashMap<Cell, MutableList<Piece>>()
    game.pieces.forEach { piece ->
        if (animation != null && piece.id == animation.pieceId) return@forEach
        val cellOfPiece = Board.cellOf(piece.color, piece.progress, piece.slot)
        grouped.getOrPut(cellOfPiece) { mutableListOf() }.add(piece)
    }

    val result = ArrayList<PlacedPiece>(game.pieces.size)

    grouped.forEach { (gridCell, pieces) ->
        val count = pieces.size
        val radiusFactor = when (count) {
            1 -> 0.36f
            2 -> 0.27f
            3 -> 0.23f
            else -> 0.20f
        }
        val offsets = when (count) {
            1 -> listOf(0f to 0f)
            2 -> listOf(-0.17f to 0f, 0.17f to 0f)
            3 -> listOf(-0.16f to -0.14f, 0.16f to -0.14f, 0f to 0.19f)
            else -> listOf(
                -0.16f to -0.16f,
                0.16f to -0.16f,
                -0.16f to 0.16f,
                0.16f to 0.16f
            )
        }
        pieces.forEachIndexed { index, piece ->
            val (dx, dy) = offsets.getOrElse(index) { 0f to 0f }
            result += PlacedPiece(
                piece = piece,
                x = (gridCell.col + 0.5f + dx) * cell,
                y = (gridCell.row + 0.5f + dy) * cell,
                radius = radiusFactor * cell
            )
        }
    }

    if (animation != null) {
        val cells = animation.cells
        if (cells.isNotEmpty()) {
            val steps = (cells.size - 1).coerceAtLeast(0)
            val f = progress.coerceIn(0f, 1f) * steps
            val fromIndex = floor(f).toInt().coerceIn(0, cells.lastIndex)
            val toIndex = (fromIndex + 1).coerceAtMost(cells.lastIndex)
            val t = f - fromIndex
            val from = cells[fromIndex]
            val to = cells[toIndex]
            val x = ((from.col + 0.5f) + (to.col - from.col) * t) * cell
            val y = ((from.row + 0.5f) + (to.row - from.row) * t) * cell -
                sin(t * PI).toFloat() * cell * 0.14f

            result += PlacedPiece(
                piece = game.piece(animation.pieceId),
                x = x,
                y = y,
                radius = 0.36f * cell
            )
        }
    }

    return result
}

private fun DrawScope.drawStar(center: Offset, radius: Float, color: Color) {
    val path = Path()
    val inner = radius * 0.42f
    for (i in 0 until 8) {
        val r = if (i % 2 == 0) radius else inner
        val angle = (-PI / 2.0 + i * PI / 4.0).toFloat()
        val x = center.x + cos(angle) * r
        val y = center.y + sin(angle) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color)
}
