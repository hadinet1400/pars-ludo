package com.parsludo.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.parsludo.app.R
import com.parsludo.app.game.GameViewModel
import com.parsludo.app.game.Screen
import com.parsludo.app.game.SeatConfig
import com.parsludo.app.game.UiState
import com.parsludo.app.ui.theme.Palette
import com.parsludo.core.BotLevel

@Composable
fun SetupScreen(ui: UiState, vm: GameViewModel) {
    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ScreenHeader(
                title = stringResource(R.string.setup_title),
                onBack = { vm.go(Screen.MENU) }
            )

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                SectionTitle(stringResource(R.string.setup_players))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    (2..4).forEach { count ->
                        ChoiceChip(
                            label = count.uiDigits(),
                            selected = ui.setupSeats.size == count,
                            onClick = { vm.setPlayerCount(count) }
                        )
                    }
                }

                Spacer(Modifier.height(22.dp))
                ui.setupSeats.forEach { seat ->
                    SeatRow(seat = seat, onToggle = { vm.toggleSeat(seat.color) })
                    Spacer(Modifier.height(10.dp))
                }

                Spacer(Modifier.height(14.dp))
                SectionTitle(stringResource(R.string.setup_difficulty))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    BotLevel.entries.forEach { level ->
                        ChoiceChip(
                            label = stringResource(difficultyRes(level)),
                            selected = ui.setupDifficulty == level,
                            onClick = { vm.setSetupDifficulty(level) }
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.setup_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.Muted
                )
                Spacer(Modifier.height(12.dp))
            }

            Button(
                onClick = vm::startGame,
                enabled = ui.setupSeats.size >= 2,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Palette.Gold,
                    contentColor = Color(0xFF241C05)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .height(56.dp)
            ) {
                Text(stringResource(R.string.setup_start), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = Palette.GoldLight,
        modifier = Modifier.padding(bottom = 10.dp)
    )
}

@Composable
private fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            labelColor = Palette.Cream,
            selectedContainerColor = Palette.Gold,
            selectedLabelColor = Color(0xFF241C05)
        )
    )
}

@Composable
private fun SeatRow(seat: SeatConfig, onToggle: () -> Unit) {
    Surface(
        color = Color.White.copy(alpha = 0.06f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ColorDot(seat.color)
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(
                    R.string.setup_seat,
                    stringResource(colorNameRes(seat.color))
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = Palette.Cream,
                modifier = Modifier.weight(1f)
            )
            ChoiceChip(
                label = stringResource(R.string.setup_human),
                selected = !seat.isBot,
                onClick = { if (seat.isBot) onToggle() }
            )
            Spacer(Modifier.width(6.dp))
            ChoiceChip(
                label = stringResource(R.string.setup_bot),
                selected = seat.isBot,
                onClick = { if (!seat.isBot) onToggle() }
            )
        }
    }
}

private fun difficultyRes(level: BotLevel): Int = when (level) {
    BotLevel.EASY -> R.string.difficulty_easy
    BotLevel.MEDIUM -> R.string.difficulty_medium
    BotLevel.HARD -> R.string.difficulty_hard
}
