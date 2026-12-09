package com.parsludo.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.parsludo.app.BuildConfig
import com.parsludo.app.R
import com.parsludo.app.game.GameViewModel
import com.parsludo.app.game.Screen
import com.parsludo.app.game.UiState
import com.parsludo.app.ui.theme.Palette

@Composable
fun MenuScreen(ui: UiState, vm: GameViewModel) {
    FeltBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(0.8f))

            Image(
                painter = painterResource(R.mipmap.ic_launcher),
                contentDescription = null,
                modifier = Modifier
                    .size(108.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(18.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall,
                color = Palette.Gold,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCEC3A6)
            )

            Spacer(Modifier.height(38.dp))

            MenuButton(
                text = stringResource(R.string.menu_new_game),
                icon = Icons.Filled.PlayArrow,
                primary = true,
                onClick = vm::openSetup
            )
            Spacer(Modifier.height(12.dp))
            MenuButton(
                text = stringResource(R.string.menu_continue),
                icon = Icons.Filled.Refresh,
                primary = false,
                enabled = ui.hasSavedGame,
                onClick = vm::resumeGame
            )
            Spacer(Modifier.height(12.dp))
            MenuButton(
                text = stringResource(R.string.menu_settings),
                icon = Icons.Filled.Settings,
                primary = false,
                onClick = { vm.go(Screen.SETTINGS) }
            )
            Spacer(Modifier.height(12.dp))
            MenuButton(
                text = stringResource(R.string.menu_about),
                icon = Icons.Filled.Info,
                primary = false,
                onClick = { vm.go(Screen.ABOUT) }
            )

            Spacer(Modifier.weight(1f))
            Text(
                text = "v" + BuildConfig.VERSION_NAME,
                style = MaterialTheme.typography.labelSmall,
                color = Palette.Muted
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MenuButton(
    text: String,
    icon: ImageVector,
    primary: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val content: @Composable () -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }

    if (primary) {
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Palette.Gold,
                contentColor = Color(0xFF241C05),
                disabledContainerColor = Palette.Gold.copy(alpha = 0.3f),
                disabledContentColor = Color(0xFF241C05).copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) { content() }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            border = BorderStroke(1.2.dp, Palette.Gold.copy(alpha = if (enabled) 0.55f else 0.18f)),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = Palette.Cream,
                disabledContentColor = Palette.Muted.copy(alpha = 0.6f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) { content() }
    }
}
