package com.parsludo.app.game

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.parsludo.app.R
import com.parsludo.app.audio.Sfx
import com.parsludo.app.audio.SoundFx
import com.parsludo.app.data.Prefs
import com.parsludo.core.Board
import com.parsludo.core.Bot
import com.parsludo.core.BotLevel
import com.parsludo.core.Cell
import com.parsludo.core.GameCodec
import com.parsludo.core.GameEngine
import com.parsludo.core.GameEvent
import com.parsludo.core.GameState
import com.parsludo.core.Move
import com.parsludo.core.Phase
import com.parsludo.core.PlayerColor
import com.parsludo.core.RuleSet
import com.parsludo.core.SeededDice
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = Prefs(app)
    private val sound = SoundFx(app)
    private val vibrator = app.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    private val _ui = MutableStateFlow(
        UiState(
            settings = prefs.settings,
            hasSavedGame = prefs.savedGame != null
        )
    )
    val ui: StateFlow<UiState> = _ui.asStateFlow()

    private var engine: GameEngine? = null
    private var bot: Bot? = null
    private var botJob: Job? = null
    private var animationToken = 0L
    private var noticeToken = 0L

    init {
        sound.enabled = prefs.settings.sound
    }

    override fun onCleared() {
        botJob?.cancel()
        sound.release()
        super.onCleared()
    }

    // ---------------------------------------------------------------- navigation

    fun go(screen: Screen) {
        _ui.update { it.copy(screen = screen) }
    }

    fun openSetup() {
        _ui.update {
            it.copy(
                screen = Screen.SETUP,
                setupSeats = defaultSeats(it.setupSeats.size.coerceIn(2, 4))
            )
        }
    }

    fun setPlayerCount(count: Int) {
        val clamped = count.coerceIn(2, 4)
        _ui.update { state ->
            val existing = state.setupSeats.associateBy { it.color }
            state.copy(
                setupSeats = seatsForCount(clamped).map { color ->
                    existing[color] ?: SeatConfig(color, isBot = color != PlayerColor.RED)
                }
            )
        }
    }

    fun toggleSeat(color: PlayerColor) {
        _ui.update { state ->
            state.copy(
                setupSeats = state.setupSeats.map {
                    if (it.color == color) it.copy(isBot = !it.isBot) else it
                }
            )
        }
    }

    fun setSetupDifficulty(level: BotLevel) {
        _ui.update { it.copy(setupDifficulty = level) }
    }

    fun startGame() {
        val state = _ui.value
        if (state.setupSeats.size < 2) return
        launchGame(GameConfig(state.setupSeats, state.setupDifficulty))
    }

    private fun launchGame(config: GameConfig) {
        botJob?.cancel()
        val newEngine = GameEngine(RuleSet.IRANIAN, SeededDice())
        engine = newEngine
        bot = Bot(config.difficulty, System.nanoTime())
        val game = newEngine.newGame(config.seats.map { it.color })
        prefs.clearSavedGame()
        _ui.update {
            it.copy(
                screen = Screen.GAME,
                game = game,
                config = config,
                moves = newEngine.legalMoves(game),
                animation = null,
                botThinking = false,
                hasSavedGame = false,
                showExitDialog = false
            )
        }
        maybeStartBotLoop()
    }

    // ------------------------------------------------------------------- actions

    fun roll() {
        if (_ui.value.animation != null) return
        rollInternal()
        maybeStartBotLoop()
    }

    private fun rollInternal() {
        val eng = engine ?: return
        val state = _ui.value
        val game = state.game ?: return
        if (game.phase != Phase.AWAITING_ROLL) return

        val next = eng.roll(game)
        sound.play(Sfx.ROLL)
        vibrate(12)
        _ui.update {
            it.copy(
                game = next,
                moves = eng.legalMoves(next),
                diceKey = state.diceKey + 1,
                animation = null
            )
        }
        reactTo(next, game)
        persist(next)
    }

    fun selectPiece(pieceId: Int) {
        val state = _ui.value
        if (state.animation != null) return
        // Only the seat that is on turn may move, and only while it is human.
        if (!state.currentIsHuman) return
        val move = state.moves.firstOrNull { it.pieceId == pieceId } ?: return
        playMove(move)
    }

    private fun playMove(move: Move) {
        val eng = engine ?: return
        val state = _ui.value
        val before = state.game ?: return
        if (before.phase != Phase.AWAITING_MOVE) return

        val after = eng.apply(before, move.pieceId)
        if (after === before) return

        animationToken += 1
        val cells = pathCells(move)
        val perStep = if (state.settings.fast) 55 else 105
        val duration = (perStep * cells.size).coerceIn(160, if (state.settings.fast) 700 else 1150)
        val animation = MoveAnimation(animationToken, move.pieceId, move.color, cells, duration)

        _ui.update {
            it.copy(
                game = after,
                moves = eng.legalMoves(after),
                animation = animation
            )
        }
        sound.play(Sfx.STEP)
        vibrate(10)
        reactTo(after, before)
        persist(after)

        viewModelScope.launch {
            delay(duration.toLong() + 700)
            finishAnimation(animation.token)
        }
    }

    fun finishAnimation(token: Long) {
        if (_ui.value.animation?.token != token) return
        _ui.update { it.copy(animation = null) }
        maybeStartBotLoop()
    }

    private fun maybeStartBotLoop() {
        botJob?.cancel()
        botJob = viewModelScope.launch {
            while (true) {
                val state = _ui.value
                val game = state.game ?: return@launch
                val config = state.config ?: return@launch
                if (game.phase == Phase.GAME_OVER) {
                    _ui.update { it.copy(botThinking = false) }
                    return@launch
                }
                val seat = config.seats.firstOrNull { it.color == game.currentColor } ?: return@launch
                if (!seat.isBot) {
                    _ui.update { it.copy(botThinking = false) }
                    return@launch
                }
                if (state.animation != null) {
                    delay(70)
                    continue
                }

                _ui.update { it.copy(botThinking = true) }
                delay(if (game.phase == Phase.AWAITING_ROLL) 520 else 430)

                val fresh = _ui.value
                val current = fresh.game ?: return@launch
                if (fresh.animation != null || current.phase == Phase.GAME_OVER) continue

                when (current.phase) {
                    Phase.AWAITING_ROLL -> rollInternal()
                    Phase.AWAITING_MOVE -> {
                        val choice = bot?.chooseMove(current, fresh.moves)
                        if (choice == null) return@launch
                        playMove(choice)
                    }
                    Phase.GAME_OVER -> return@launch
                }
                _ui.update { it.copy(botThinking = false) }
                delay(90)
            }
        }
    }

    // ---------------------------------------------------------------- save / load

    private fun persist(state: GameState) {
        if (state.phase == Phase.GAME_OVER) {
            prefs.clearSavedGame()
            _ui.update { it.copy(hasSavedGame = false) }
            return
        }
        val config = _ui.value.config ?: return
        prefs.savedGame = GameCodec.encode(state)
        prefs.savedConfig = encodeConfig(config)
        _ui.update { it.copy(hasSavedGame = true) }
    }

    fun resumeGame() {
        val encoded = prefs.savedGame
        val state = encoded?.let(GameCodec::decode)
        if (state == null) {
            prefs.clearSavedGame()
            _ui.update { it.copy(hasSavedGame = false) }
            return
        }
        val config = decodeConfig(prefs.savedConfig, state.seats)
        botJob?.cancel()
        val newEngine = GameEngine(RuleSet.IRANIAN, SeededDice())
        engine = newEngine
        bot = Bot(config.difficulty, System.nanoTime())
        _ui.update {
            it.copy(
                screen = Screen.GAME,
                game = state,
                config = config,
                moves = newEngine.legalMoves(state),
                animation = null,
                botThinking = false,
                hasSavedGame = true,
                notice = Notice(R.string.saved_game_restored, ++noticeToken)
            )
        }
        maybeStartBotLoop()
    }

    fun requestExit() = _ui.update { it.copy(showExitDialog = true) }

    fun cancelExit() = _ui.update { it.copy(showExitDialog = false) }

    fun leaveGame() {
        botJob?.cancel()
        val state = _ui.value.game
        if (state != null && state.phase != Phase.GAME_OVER) persist(state)
        _ui.update {
            it.copy(
                screen = Screen.MENU,
                game = null,
                moves = emptyList(),
                config = null,
                animation = null,
                botThinking = false,
                showExitDialog = false
            )
        }
    }

    fun restart() {
        val config = _ui.value.config ?: return
        launchGame(config)
    }

    // ------------------------------------------------------------------ settings

    fun setSound(enabled: Boolean) {
        val settings = _ui.value.settings.copy(sound = enabled)
        prefs.settings = settings
        sound.enabled = enabled
        _ui.update { it.copy(settings = settings) }
    }

    fun setVibration(enabled: Boolean) {
        val settings = _ui.value.settings.copy(vibration = enabled)
        prefs.settings = settings
        _ui.update { it.copy(settings = settings) }
    }

    fun setFast(enabled: Boolean) {
        val settings = _ui.value.settings.copy(fast = enabled)
        prefs.settings = settings
        _ui.update { it.copy(settings = settings) }
    }

    fun dismissNotice() {
        _ui.update { it.copy(notice = null) }
    }

    // ------------------------------------------------------------------- helpers

    private fun pathCells(move: Move): List<Cell> {
        val slot = move.pieceId % 4
        return when {
            move.entersBoard -> listOf(Board.cellOf(move.color, 0, slot))
            move.to <= move.from -> listOf(Board.cellOf(move.color, move.to, slot))
            else -> (move.from..move.to).map { Board.cellOf(move.color, it, slot) }
        }
    }

    private fun reactTo(after: GameState, before: GameState) {
        after.events.forEach { event ->
            when (event) {
                is GameEvent.Captured -> {
                    sound.play(Sfx.CAPTURE)
                    vibrate(30)
                    notice(R.string.game_captured)
                }
                is GameEvent.FinishedPiece -> {
                    sound.play(Sfx.HOME)
                    vibrate(20)
                    notice(R.string.game_piece_home)
                }
                GameEvent.ThreeSixes -> {
                    sound.play(Sfx.LOSE_TURN)
                    vibrate(45)
                    notice(R.string.game_three_sixes)
                }
                GameEvent.NoMoves -> notice(R.string.game_no_moves)
                is GameEvent.GameOver -> sound.play(Sfx.WIN)
                else -> Unit
            }
        }

        val sixAgain = after.dice == 6 &&
            after.current == before.current &&
            after.phase == Phase.AWAITING_ROLL &&
            after.events.any { it is GameEvent.NoMoves }.not()
        if (sixAgain) notice(R.string.game_six_again)
    }

    private fun notice(resId: Int) {
        noticeToken += 1
        _ui.update { it.copy(notice = Notice(resId, noticeToken)) }
    }

    private fun vibrate(ms: Long) {
        if (!_ui.value.settings.vibration) return
        val vibrator = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }

    private fun encodeConfig(config: GameConfig): String =
        config.difficulty.name + "#" + config.seats.joinToString(",") {
            "${it.color.name}:${if (it.isBot) 1 else 0}"
        }

    private fun decodeConfig(raw: String?, seats: List<PlayerColor>): GameConfig {
        val fallback = GameConfig(
            seats.mapIndexed { index, color -> SeatConfig(color, isBot = index > 0) },
            BotLevel.MEDIUM
        )
        if (raw.isNullOrBlank()) return fallback
        return runCatching {
            val parts = raw.split('#')
            val level = BotLevel.valueOf(parts[0])
            val bots = parts[1].split(',').filter { it.isNotBlank() }.associate {
                val (color, flag) = it.split(':')
                PlayerColor.valueOf(color) to (flag == "1")
            }
            GameConfig(seats.map { SeatConfig(it, bots[it] ?: false) }, level)
        }.getOrDefault(fallback)
    }
}
