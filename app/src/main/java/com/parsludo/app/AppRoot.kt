package com.parsludo.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parsludo.app.game.GameViewModel
import com.parsludo.app.game.LanViewModel
import com.parsludo.app.game.Screen
import com.parsludo.app.ui.AboutScreen
import com.parsludo.app.ui.GameScreen
import com.parsludo.app.ui.HostLobbyScreen
import com.parsludo.app.ui.JoinScreen
import com.parsludo.app.ui.LanErrorDialog
import com.parsludo.app.ui.LanHomeScreen
import com.parsludo.app.ui.MenuScreen
import com.parsludo.app.ui.SettingsScreen
import com.parsludo.app.ui.SetupScreen
import com.parsludo.app.ui.theme.ParsLudoTheme
import com.parsludo.core.Phase

@Composable
fun AppRoot(
    gameVm: GameViewModel = viewModel(),
    lanVm: LanViewModel = viewModel()
) {
    val ui by gameVm.ui.collectAsStateWithLifecycle()
    val lan by lanVm.ui.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        lanVm.onState = { state, color ->
            if (gameVm.ui.value.screen != Screen.GAME) {
                lanVm.activeServer?.let { gameVm.attachOnlineServer(it, color) }
                lanVm.activeClient?.let { gameVm.attachOnlineClient(it, color) }
                gameVm.onLeaveOnline = { lanVm.leave() }
                gameVm.enterOnlineGame(state, color)
            } else {
                gameVm.applyOnlineState(state, color)
            }
        }
    }

    BackHandler(enabled = ui.screen != Screen.MENU) {
        val finished = ui.game?.phase == Phase.GAME_OVER
        when {
            ui.showExitDialog -> gameVm.cancelExit()
            finished -> gameVm.leaveGame()
            ui.screen == Screen.GAME -> gameVm.requestExit()
            ui.screen == Screen.LAN_HOST -> {
                lanVm.stopHost()
                gameVm.go(Screen.LAN_HOME)
            }
            ui.screen == Screen.LAN_JOIN -> {
                lanVm.stopScan()
                gameVm.go(Screen.LAN_HOME)
            }
            ui.screen == Screen.LAN_HOME -> gameVm.go(Screen.MENU)
            else -> gameVm.go(Screen.MENU)
        }
    }

    ParsLudoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when (ui.screen) {
                Screen.MENU -> MenuScreen(ui, gameVm, lanVm)
                Screen.SETUP -> SetupScreen(ui, gameVm)
                Screen.GAME -> GameScreen(ui, gameVm)
                Screen.SETTINGS -> SettingsScreen(ui, gameVm)
                Screen.ABOUT -> AboutScreen(gameVm)
                Screen.LAN_HOME -> LanHomeScreen(
                    lan = lan,
                    vm = lanVm,
                    onBack = { gameVm.go(Screen.MENU) },
                    onNavigate = { gameVm.go(it) }
                )
                Screen.LAN_HOST -> HostLobbyScreen(
                    lan = lan,
                    vm = lanVm,
                    onBack = { gameVm.go(Screen.LAN_HOME) }
                )
                Screen.LAN_JOIN -> JoinScreen(
                    lan = lan,
                    vm = lanVm,
                    onBack = { gameVm.go(Screen.LAN_HOME) }
                )
            }
        }

        LanErrorDialog(error = lan.error, onDismiss = lanVm::dismissError)
    }
}
