package com.parsludo.core

/**
 * Compact text format used for "resume game". Deliberately dependency free so
 * a save file stays readable and a corrupt save can never crash the app.
 */
object GameCodec {
    private const val VERSION = "v1"
    private const val SEP = '|'

    fun encode(state: GameState): String = buildString {
        append(VERSION).append(SEP)
        append(state.seats.joinToString(",") { it.name }).append(SEP)
        append(state.current).append(SEP)
        append(state.phase.name).append(SEP)
        append(state.dice ?: 0).append(SEP)
        append(state.sixesInRow).append(SEP)
        append(state.turn).append(SEP)
        append(state.winners.joinToString(",") { it.name }).append(SEP)
        append(state.pieces.joinToString(",") { "${it.id}:${it.progress}" })
    }

    fun decode(text: String): GameState? = runCatching {
        val parts = text.split(SEP)
        if (parts.size != 9 || parts[0] != VERSION) return null

        val seats = parts[1].split(',').filter { it.isNotBlank() }.map { PlayerColor.valueOf(it) }
        if (seats.size !in 2..4) return null

        val pieces = parts[8].split(',').filter { it.isNotBlank() }.map { token ->
            val (id, progress) = token.split(':')
            Piece(id.toInt(), PlayerColor.of(id.toInt() / 4), progress.toInt())
        }
        if (pieces.isEmpty()) return null

        GameState(
            seats = seats,
            pieces = pieces,
            current = parts[2].toInt().coerceIn(0, seats.lastIndex),
            phase = Phase.valueOf(parts[3]),
            dice = parts[4].toInt().takeIf { it in 1..6 },
            sixesInRow = parts[5].toInt(),
            turn = parts[6].toInt(),
            winners = parts[7].split(',').filter { it.isNotBlank() }.map { PlayerColor.valueOf(it) }
        )
    }.getOrNull()
}
