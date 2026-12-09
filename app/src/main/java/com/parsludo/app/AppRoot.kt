package com.parsludo.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parsludo.app.game.GameViewModel
import com.parsludo.app.game.Screen
import com.parsludo.app.ui.AboutScreen
import com.parsludo.app.ui.GameScreen
import com.parsludo.app.ui.MenuScreen
import com.parsludo.app.ui.SettingsScreen
import com.parsludo.app.ui.SetupScreen
import com.parsludo.app.ui.theme.ParsLudoTheme

@Composable
fun AppRoot(vm: GameViewModel = viewModel()) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    BackHandler(enabled = ui.screen != Screen.MENU) {
        val finished = ui.game?.phase == com.parsludo.core.Phase.GAME_OVER
        when {
            ui.showExitDialog -> vm.cancelExit()
            finished -> vm.leaveGame()
            ui.screen == Screen.GAME -> vm.requestExit()
            else -> vm.go(Screen.MENU)
        }
    }

    ParsLudoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when (ui.screen) {
                Screen.MENU -> MenuScreen(ui, vm)
                Screen.SETUP -> SetupScreen(ui, vm)
                Screen.GAME -> GameScreen(ui, vm)
                Screen.SETTINGS -> SettingsScreen(ui, vm)
                Screen.ABOUT -> AboutScreen(vm)
            }
        }
    }
}
