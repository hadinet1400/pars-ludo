package com.parsludo.app.game

import com.parsludo.app.data.AppSettings
import com.parsludo.core.BotLevel
import com.parsludo.core.Cell
import com.parsludo.core.GameState
import com.parsludo.core.Move
import com.parsludo.core.PlayerColor

enum class Screen { MENU, SETUP, GAME, SETTINGS, ABOUT, LAN_HOME, LAN_HOST, LAN_JOIN }

data class SeatConfig(val color: PlayerColor, val isBot: Boolean)

data class GameConfig(val seats: List<SeatConfig>, val difficulty: BotLevel)

/** Visual walk of a single move. [cells] includes the starting cell. */
data class MoveAnimation(
    val token: Long,
    val pieceId: Int,
    val color: PlayerColor,
    val cells: List<Cell>,
    val durationMs: Int
)

data class Notice(val textRes: Int, val token: Long)

data class UiState(
    val screen: Screen = Screen.MENU,
    val game: GameState? = null,
    val moves: List<Move> = emptyList(),
    val config: GameConfig? = null,
    val animation: MoveAnimation? = null,
    val diceKey: Long = 0L,
    val hasSavedGame: Boolean = false,
    val botThinking: Boolean = false,
    val notice: Notice? = null,
    val settings: AppSettings = AppSettings(),
    val setupSeats: List<SeatConfig> = defaultSeats(4),
    val setupDifficulty: BotLevel = BotLevel.MEDIUM,
    val showExitDialog: Boolean = false,
    val online: Boolean = false,
    val myColor: PlayerColor? = null,
    val onlineNotice: Int? = null
) {
    val currentIsHuman: Boolean
        get() {
            val state = game ?: return false
            if (online) return state.currentColor == myColor
            val cfg = config ?: return false
            return cfg.seats.firstOrNull { it.color == state.currentColor }?.isBot == false
        }

    val isMyTurn: Boolean get() = game != null && currentIsHuman
}

fun seatsForCount(count: Int): List<PlayerColor> = when (count) {
    2 -> listOf(PlayerColor.RED, PlayerColor.YELLOW)
    3 -> listOf(PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW)
    else -> PlayerColor.entries.toList()
}

fun defaultSeats(count: Int): List<SeatConfig> =
    seatsForCount(count).mapIndexed { index, color -> SeatConfig(color, isBot = index > 0) }
