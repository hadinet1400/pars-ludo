package com.parsludo.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.parsludo.app.R
import com.parsludo.app.game.GameViewModel
import com.parsludo.app.game.UiState
import com.parsludo.app.ui.theme.Palette
import com.parsludo.core.GameState
import com.parsludo.core.Phase
import kotlinx.coroutines.delay

@Composable
fun GameScreen(ui: UiState, vm: GameViewModel) {
    val game = ui.game ?: return
    val config = ui.config ?: return
    val animation = ui.animation
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(animation?.token) {
        if (animation == null) {
            animProgress.snapTo(0f)
            return@LaunchedEffect
        }
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(animation.durationMs, easing = LinearEasing)
        )
        vm.finishAnimation(animation.token)
    }

    val infinite = rememberInfiniteTransition(label = "pulse")
    val pulse by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(620), RepeatMode.Reverse),
        label = "pulseValue"
    )

    val playable = remember(ui.moves) { ui.moves.map { it.pieceId }.toSet() }

    LaunchedEffect(ui.moves.map { it.pieceId }, ui.animation?.token, game.phase) {
        if (ui.animation == null &&
            game.phase == Phase.AWAITING_MOVE &&
            ui.currentIsHuman &&
            ui.moves.size == 1
        ) {
            delay(420)
            vm.selectPiece(ui.moves.first().pieceId)
        }
    }

    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            GameTopBar(game, ui.online, ui.myColor, onMenu = vm::requestExit)
            PlayerStrip(game, config.seats.map { it.color })

            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                val side = minOf(maxWidth, maxHeight)
                BoardCanvas(
                    game = game,
                    playable = playable,
                    animation = animation,
                    animationProgress = animProgress.value,
                    pulse = pulse,
                    onPieceClick = vm::selectPiece,
                    modifier = Modifier
                        .size(side)
                        .align(Alignment.Center)
                )
            }

            GameControls(ui, vm)
        }

        NoticeBar(
            notice = ui.notice,
            onDismiss = vm::dismissNotice,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp)
        )

        if (ui.showExitDialog) {
            AlertDialog(
                onDismissRequest = vm::cancelExit,
                title = { Text(stringResource(R.string.game_exit_title)) },
                text = { Text(stringResource(R.string.game_exit_message)) },
                confirmButton = {
                    TextButton(onClick = vm::leaveGame) {
                        Text(stringResource(R.string.game_exit_save))
                    }
                },
                dismissButton = {
                    TextButton(onClick = vm::cancelExit) {
                        Text(stringResource(R.string.game_cancel))
                    }
                }
            )
        }

        if (game.phase == Phase.GAME_OVER) {
            GameOverDialog(game, vm)
        }
    }
}

@Composable
private fun GameTopBar(
    game: GameState,
    online: Boolean,
    myColor: com.parsludo.core.PlayerColor?,
    onMenu: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMenu) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = stringResource(R.string.game_menu),
                tint = Palette.Cream
            )
        }
        Text(
            text = stringResource(
                R.string.game_turn_of,
                stringResource(colorNameRes(game.currentColor))
            ),
            style = MaterialTheme.typography.titleSmall,
            color = Palette.of(game.currentColor),
            modifier = Modifier.weight(1f)
        )
        if (online) {
            Surface(
                color = Palette.Gold.copy(alpha = 0.18f),
                shape = RoundedCornerShape(50),
                modifier = Modifier.padding(end = 6.dp)
            ) {
                Row(
                    Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(7.dp)
                            .background(Palette.Green, RoundedCornerShape(50))
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (myColor != null) {
                            stringResource(R.string.game_online_you, stringResource(colorNameRes(myColor)))
                        } else {
                            stringResource(R.string.game_online)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Palette.Cream
                    )
                }
            }
        }
        Text(
            text = stringResource(R.string.game_round, game.turn.uiDigits()),
            style = MaterialTheme.typography.labelSmall,
            color = Palette.Muted,
            modifier = Modifier.padding(end = 14.dp)
        )
    }
}

@Composable
private fun PlayerStrip(game: GameState, seats: List<com.parsludo.core.PlayerColor>) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        seats.forEach { color ->
            val active = game.currentColor == color
            val total = game.piecesOf(color).size
            Surface(
                color = if (active) Palette.of(color).copy(alpha = 0.26f) else Color.White.copy(alpha = 0.05f),
                border = if (active) BorderStroke(1.4.dp, Palette.of(color)) else null,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(colorNameRes(color)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) Palette.Cream else Palette.Cream.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                    Text(
                        text = "${game.homeCount(color).uiDigits()}/${total.uiDigits()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Palette.of(color),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun GameControls(ui: UiState, vm: GameViewModel) {
    val game = ui.game ?: return
    val canRoll = game.phase == Phase.AWAITING_ROLL &&
        ui.currentIsHuman &&
        ui.animation == null &&
        !ui.botThinking

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        DiceView(
            value = game.dice,
            rollKey = ui.diceKey,
            onClick = if (canRoll) vm::roll else null
        )

        Column(Modifier.weight(1f)) {
            when {
                game.phase == Phase.GAME_OVER -> Unit
                ui.botThinking -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Palette.Gold
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.game_bot_thinking),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Cream
                    )
                }
                game.phase == Phase.AWAITING_ROLL && ui.currentIsHuman -> Button(
                    onClick = vm::roll,
                    enabled = canRoll,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Palette.Gold,
                        contentColor = Color(0xFF241C05)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Text(stringResource(R.string.game_roll), style = MaterialTheme.typography.titleMedium)
                }
                game.phase == Phase.AWAITING_MOVE && ui.currentIsHuman -> Text(
                    text = stringResource(R.string.game_pick_piece),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Palette.GoldLight
                )
                else -> Text(
                    text = stringResource(R.string.game_your_turn),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.Muted
                )
            }
        }
    }
}

@Composable
private fun GameOverDialog(game: GameState, vm: GameViewModel) {
    val names = game.winners.map { stringResource(colorNameRes(it)) }
    AlertDialog(
        onDismissRequest = {},
        title = { Text(stringResource(R.string.game_over_title)) },
        text = { Text(stringResource(R.string.game_over_message, names.joinToString("، "))) },
        confirmButton = {
            TextButton(onClick = vm::restart) {
                Text(stringResource(R.string.game_play_again))
            }
        },
        dismissButton = {
            TextButton(onClick = vm::leaveGame) {
                Text(stringResource(R.string.game_main_menu))
            }
        }
    )
}
