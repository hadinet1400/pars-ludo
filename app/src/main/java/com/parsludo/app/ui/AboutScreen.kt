package com.parsludo.app.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.parsludo.app.BuildConfig
import com.parsludo.app.R
import com.parsludo.app.game.GameViewModel
import com.parsludo.app.game.Screen
import com.parsludo.app.ui.theme.Palette

@Composable
fun AboutScreen(vm: GameViewModel) {
    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ScreenHeader(
                title = stringResource(R.string.about_title),
                onBack = { vm.go(Screen.MENU) }
            )

            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp)
            ) {
                Column(
                    Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.mipmap.ic_launcher),
                        contentDescription = null,
                        modifier = Modifier
                            .size(78.dp)
                            .clip(RoundedCornerShape(20.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelMedium,
                        color = Palette.Muted
                    )
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.about_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.Cream.copy(alpha = 0.85f)
                )

                Spacer(Modifier.height(22.dp))
                Text(
                    text = stringResource(R.string.about_rules_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Palette.GoldLight
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.about_rules_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.Cream.copy(alpha = 0.9f)
                )

                Spacer(Modifier.height(26.dp))
                Text(
                    text = stringResource(R.string.about_made_with),
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.Muted
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}
