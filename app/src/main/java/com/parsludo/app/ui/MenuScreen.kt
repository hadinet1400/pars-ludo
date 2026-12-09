package com.parsludo.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.parsludo.app.BuildConfig
import com.parsludo.app.R
import com.parsludo.app.game.GameViewModel
import com.parsludo.app.game.LanViewModel
import com.parsludo.app.game.Screen
import com.parsludo.app.game.UiState
import com.parsludo.app.ui.theme.Palette

@Composable
fun MenuScreen(ui: UiState, vm: GameViewModel, lanVm: LanViewModel) {
    FeltBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(26.dp))

            Image(
                painter = painterResource(R.mipmap.ic_launcher),
                contentDescription = null,
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(26.dp))
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = Palette.Gold,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.Cream.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(18.dp))
            OrnatePlate(title = stringResource(R.string.menu_title), subtitle = null)
            Spacer(Modifier.height(18.dp))

            GoldButton(
                text = stringResource(R.string.menu_new_game),
                onClick = vm::openSetup,
                height = 60
            )
            Spacer(Modifier.height(10.dp))
            GoldButton(
                text = stringResource(R.string.menu_lan),
                onClick = {
                    vm.go(Screen.LAN_HOME)
                },
                height = 60
            )
            Spacer(Modifier.height(10.dp))
            WoodButton(
                text = stringResource(R.string.menu_continue),
                onClick = vm::resumeGame,
                enabled = ui.hasSavedGame
            )
            Spacer(Modifier.height(10.dp))
            WoodButton(
                text = stringResource(R.string.menu_settings),
                onClick = { vm.go(Screen.SETTINGS) }
            )
            Spacer(Modifier.height(10.dp))
            WoodButton(
                text = stringResource(R.string.menu_about),
                onClick = { vm.go(Screen.ABOUT) }
            )

            Spacer(Modifier.height(16.dp))
            MenuHint(
                icon = painterResource(R.drawable.ic_wifi),
                text = stringResource(R.string.menu_lan_hint)
            )

            Spacer(Modifier.height(20.dp))
            Text(
                text = "v" + BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.labelSmall,
                color = Palette.Muted
            )
            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun MenuHint(icon: androidx.compose.ui.graphics.painter.Painter, text: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = Palette.Gold.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
        Spacer(Modifier.size(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = Palette.Muted
        )
    }
}
