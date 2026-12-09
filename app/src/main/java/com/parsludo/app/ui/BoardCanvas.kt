package com.parsludo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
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

/** Which centre triangle belongs to which seat. */
private val homeTriangles = mapOf(
    PlayerColor.RED to 3,     // left
    PlayerColor.GREEN to 0,   // top
    PlayerColor.YELLOW to 1,  // right
    PlayerColor.BLUE to 2     // bottom
)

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
                val reach = cell * 0.66f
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

    // Outer carved wooden frame.
    drawRoundRect(
        brush = Brush.linearGradient(
            colors = listOf(Palette.WoodLight, Palette.Wood, Palette.WoodDeep),
            start = Offset.Zero,
            end = Offset(boardSide, boardSide)
        ),
        cornerRadius = CornerRadius(cell * 0.65f)
    )
    drawRoundRect(
        color = Palette.GoldDeep,
        cornerRadius = CornerRadius(cell * 0.65f),
        style = Stroke(width = cell * 0.10f)
    )
    drawRoundRect(
        color = Palette.Gold.copy(alpha = 0.85f),
        topLeft = Offset(cell * 0.07f, cell * 0.07f),
        size = Size(boardSide - cell * 0.14f, boardSide - cell * 0.14f),
        cornerRadius = CornerRadius(cell * 0.58f),
        style = Stroke(width = cell * 0.025f)
    )

    val innerInset = cell * 0.18f
    val innerPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = innerInset,
                top = innerInset,
                right = boardSide - innerInset,
                bottom = boardSide - innerInset,
                cornerRadius = CornerRadius(cell * 0.5f)
            )
        )
    }

    clipPath(innerPath) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Palette.Cream, Palette.CreamDeep),
                start = Offset(0f, 0f),
                end = Offset(boardSide, boardSide)
            ),
            size = Size(boardSide, boardSide)
        )
        drawYards(cell)
        drawRing(cell)
        drawHomeColumns(cell)
        drawCentre(cell)
    }

    drawPieces(game, animation, progress, playable, pulse, cell)
}

/** A 6x6 quarter with a carved medallion and four empty slots. */
private fun DrawScope.drawYards(cell: Float) {
    yards.forEach { yard ->
        val inset = cell * 0.18f
        val left = yard.col * cell + inset
        val top = yard.row * cell + inset
        val side = cell * 6f - inset * 2f
        val color = Palette.of(yard.color)
        val radius = CornerRadius(cell * 0.62f)

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(color.copy(alpha = 0.34f), color.copy(alpha = 0.14f)),
                start = Offset(left, top),
                end = Offset(left + side, top + side)
            ),
            topLeft = Offset(left, top),
            size = Size(side, side),
            cornerRadius = radius
        )
        drawRoundRect(
            color = Palette.GoldDeep.copy(alpha = 0.75f),
            topLeft = Offset(left, top),
            size = Size(side, side),
            cornerRadius = radius,
            style = Stroke(width = cell * 0.035f)
        )

        // Carved medallion.
        val centre = Offset(left + side / 2f, top + side / 2f)
        drawCircle(
            color = color.copy(alpha = 0.16f),
            radius = side * 0.39f,
            center = centre
        )
        drawCircle(
            color = color.copy(alpha = 0.45f),
            radius = side * 0.39f,
            center = centre,
            style = Stroke(width = cell * 0.05f)
        )
        drawCircle(
            color = Palette.Gold.copy(alpha = 0.35f),
            radius = side * 0.31f,
            center = centre,
            style = Stroke(width = cell * 0.022f)
        )
        repeat(12) { index ->
            rotate(degrees = index * 30f, pivot = centre) {
                drawCircle(
                    color = color.copy(alpha = 0.30f),
                    radius = cell * 0.045f,
                    center = Offset(centre.x, centre.y - side * 0.35f)
                )
            }
        }

        Board.yardCells(yard.color).forEach { slot ->
            val slotCentre = Offset((slot.col + 0.5f) * cell, (slot.row + 0.5f) * cell)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.30f), Color.Black.copy(alpha = 0.12f)),
                    center = slotCentre,
                    radius = cell * 0.40f
                ),
                radius = cell * 0.40f,
                center = slotCentre
            )
            drawCircle(
                color = Palette.Gold.copy(alpha = 0.55f),
                radius = cell * 0.40f,
                center = slotCentre,
                style = Stroke(width = cell * 0.035f)
            )
        }
    }
}

/** The 52 shared cells, drawn as rounded ivory tiles. */
private fun DrawScope.drawRing(cell: Float) {
    Board.ring.forEachIndexed { index, ringCell ->
        val startOfSeat = index % 13 == 0
        val seat = PlayerColor.of(index / 13)
        val topLeft = Offset(ringCell.col * cell + cell * 0.05f, ringCell.row * cell + cell * 0.05f)
        val side = cell * 0.90f
        val radius = CornerRadius(cell * 0.22f)

        val fill = if (startOfSeat) {
            Brush.linearGradient(
                colors = listOf(Palette.of(seat).copy(alpha = 0.75f), Palette.of(seat).copy(alpha = 0.50f)),
                start = topLeft,
                end = Offset(topLeft.x + side, topLeft.y + side)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(Color.White, Palette.CreamCell),
                start = topLeft,
                end = Offset(topLeft.x + side, topLeft.y + side)
            )
        }

        drawRoundRect(brush = fill, topLeft = topLeft, size = Size(side, side), cornerRadius = radius)
        drawRoundRect(
            color = Palette.GoldDeep.copy(alpha = if (startOfSeat) 0.85f else 0.32f),
            topLeft = topLeft,
            size = Size(side, side),
            cornerRadius = radius,
            style = Stroke(width = cell * 0.026f)
        )

        if (startOfSeat) {
            drawEntryArrow(ringCell, index, cell, seat)
        } else {
            drawCircle(
                color = Palette.GoldDeep.copy(alpha = 0.16f),
                radius = cell * 0.09f,
                center = Offset((ringCell.col + 0.5f) * cell, (ringCell.row + 0.5f) * cell)
            )
        }
    }
}

/** Small chevron on a start cell, pointing the way the pieces travel. */
private fun DrawScope.drawEntryArrow(cell: Cell, ringIndex: Int, cellSize: Float, seat: PlayerColor) {
    val next = Board.ring[(ringIndex + 1) % Board.RING_LENGTH]
    val dx = (next.col - cell.col).toFloat()
    val dy = (next.row - cell.row).toFloat()
    val length = if (dx != 0f && dy != 0f) 0.7f else 1f
    val angleDeg = kotlin.math.atan2(dy, dx) * 180f / PI.toFloat()
    val centre = Offset((cell.col + 0.5f) * cellSize, (cell.row + 0.5f) * cellSize)
    val reach = cellSize * 0.24f * length

    rotate(degrees = angleDeg, pivot = centre) {
        val arrow = Path().apply {
            moveTo(centre.x + reach, centre.y)
            lineTo(centre.x - reach * 0.35f, centre.y - reach * 0.85f)
            lineTo(centre.x + reach * 0.05f, centre.y)
            lineTo(centre.x - reach * 0.35f, centre.y + reach * 0.85f)
            close()
        }
        drawPath(arrow, Color.White.copy(alpha = 0.92f))
    }
}

/** Coloured lanes that lead a seat from the ring to the centre. */
private fun DrawScope.drawHomeColumns(cell: Float) {
    PlayerColor.entries.forEach { color ->
        Board.homeColumn(color).forEachIndexed { index, homeCell ->
            val alpha = (0.22f + index * 0.10f).coerceAtMost(0.82f)
            val topLeft = Offset(homeCell.col * cell + cell * 0.05f, homeCell.row * cell + cell * 0.05f)
            val side = cell * 0.90f
            val radius = CornerRadius(cell * 0.22f)

            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Palette.of(color).copy(alpha = alpha),
                        Palette.of(color).copy(alpha = (alpha * 0.65f))
                    ),
                    start = topLeft,
                    end = Offset(topLeft.x + side, topLeft.y + side)
                ),
                topLeft = topLeft,
                size = Size(side, side),
                cornerRadius = radius
            )
            drawRoundRect(
                color = Palette.GoldDeep.copy(alpha = 0.40f),
                topLeft = topLeft,
                size = Size(side, side),
                cornerRadius = radius,
                style = Stroke(width = cell * 0.024f)
            )
        }
    }
}

/** Four coloured triangles with a golden medallion, plus the home slots. */
private fun DrawScope.drawCentre(cell: Float) {
    val left = 6f * cell
    val top = 6f * cell
    val side = 3f * cell
    val mid = Offset(left + side / 2f, top + side / 2f)

    fun triangle(color: PlayerColor, a: Offset, b: Offset) {
        val path = Path().apply {
            moveTo(a.x, a.y)
            lineTo(b.x, b.y)
            lineTo(mid.x, mid.y)
            close()
        }
        drawPath(path, Palette.of(color).copy(alpha = 0.85f))
        drawPath(
            path = path,
            color = Palette.of(color).copy(alpha = 0.35f),
            style = Stroke(width = cell * 0.05f)
        )
    }

    triangle(PlayerColor.GREEN, Offset(left, top), Offset(left + side, top))
    triangle(PlayerColor.YELLOW, Offset(left + side, top), Offset(left + side, top + side))
    triangle(PlayerColor.BLUE, Offset(left + side, top + side), Offset(left, top + side))
    triangle(PlayerColor.RED, Offset(left, top + side), Offset(left, top))

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Palette.GoldLight, Palette.GoldDeep),
            center = mid,
            radius = cell * 0.42f
        ),
        radius = cell * 0.40f,
        center = mid
    )
    drawCircle(color = Palette.GoldDeep, radius = cell * 0.40f, center = mid, style = Stroke(cell * 0.045f))
    drawCircle(color = Palette.Cream, radius = cell * 0.25f, center = mid, style = Stroke(cell * 0.025f))

    // Small compass rose inside the medallion.
    repeat(8) { index ->
        rotate(degrees = index * 45f, pivot = mid) {
            drawRoundRect(
                color = Palette.GoldShadow.copy(alpha = 0.42f),
                topLeft = Offset(mid.x - cell * 0.028f, mid.y - cell * 0.235f),
                size = Size(cell * 0.056f, cell * 0.13f),
                cornerRadius = CornerRadius(cell * 0.035f)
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
        drawPiece(placed, isPlayable = placed.piece.id in playable, pulse = pulse, cell = cell)
    }
}

private fun DrawScope.drawPiece(placed: PlacedPiece, isPlayable: Boolean, pulse: Float, cell: Float) {
    val color = Palette.of(placed.piece.color)
    val radius = placed.radius
    val centre = Offset(placed.x, placed.y)

    if (isPlayable) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Palette.Gold.copy(alpha = 0.55f * (0.55f + pulse * 0.45f)), Color.Transparent),
                center = centre,
                radius = radius * 1.9f
            ),
            radius = radius * 1.9f,
            center = centre
        )
        drawCircle(
            color = Palette.GoldLight.copy(alpha = 0.55f + 0.35f * pulse),
            radius = radius * 1.38f,
            center = centre,
            style = Stroke(width = cell * 0.05f)
        )
    }

    // Base shadow.
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.Black.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(centre.x, centre.y + radius * 0.62f),
            radius = radius * 1.25f
        ),
        topLeft = Offset(centre.x - radius * 3.0f, centre.y + radius * 0.03f),
        size = Size(radius * 6.0f, radius * 2.4f)
    )

    // Body with a soft top-left light.
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.55f),
                color.copy(alpha = 0.98f),
                color.copy(alpha = 0.80f)
            ),
            center = Offset(centre.x - radius * 0.32f, centre.y - radius * 0.36f),
            radius = radius * 1.7f
        ),
        radius = radius,
        center = centre
    )
    drawCircle(
        color = Palette.GoldLight.copy(alpha = 0.75f),
        radius = radius,
        center = centre,
        style = Stroke(width = radius * 0.16f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.80f),
        radius = radius * 0.62f,
        center = centre,
        style = Stroke(width = radius * 0.13f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.62f),
        radius = radius * 0.30f,
        center = Offset(centre.x - radius * 0.26f, centre.y - radius * 0.30f)
    )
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
        if (piece.isHome) return@forEach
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
            3 -> listOf(-0.16f to -0.13f, 0.16f to -0.13f, 0f to 0.19f)
            else -> listOf(-0.16f to -0.16f, 0.16f to -0.16f, -0.16f to 0.16f, 0.16f to 0.16f)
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

    // Finished pieces sit in their own triangle, one distinct spot per piece.
    game.pieces.filter { it.isHome }.forEach { piece ->
        if (animation != null && piece.id == animation.pieceId) return@forEach
        val spot = homeSlotPoint(piece.color, piece.slot, cell)
        result += PlacedPiece(
            piece = piece,
            x = spot.x,
            y = spot.y,
            radius = cell * 0.16f
        )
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
                sin(t * PI).toFloat() * cell * 0.15f

            result += PlacedPiece(
                piece = game.piece(animation.pieceId),
                x = x,
                y = y,
                radius = 0.38f * cell
            )
        }
    }

    return result
}

/** Pixel position of a finished piece inside its own centre triangle. */
private fun homeSlotPoint(color: PlayerColor, slot: Int, cell: Float): Offset {
    val triangle = homeTriangles[color] ?: 0
    val (cx, cy) = when (triangle) {
        0 -> 7.5f to (7.5f - 0.95f)
        1 -> (7.5f + 0.95f) to 7.5f
        2 -> 7.5f to (7.5f + 0.95f)
        else -> (7.5f - 0.95f) to 7.5f
    }
    val index = slot.coerceIn(0, 3)
    val spread = if (triangle % 2 == 0) 0.34f to 0.26f else 0.26f to 0.34f
    val dx = (index % 2 - 0.5f) * spread.first
    val dy = (index / 2 - 0.5f) * spread.second
    return Offset((cx + dx) * cell, (cy + dy) * cell)
}
