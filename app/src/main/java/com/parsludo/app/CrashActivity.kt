package com.parsludo.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parsludo.app.ui.GoldButton
import com.parsludo.app.ui.WoodButton
import com.parsludo.app.ui.theme.Palette
import com.parsludo.app.ui.theme.ParsLudoTheme

/**
 * Shown on the next launch after a crash. It lets the player read and share the
 * exact stack trace, so a problem can be fixed without guessing.
 */
class CrashActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val trace = ParsLudoApp.readCrash(application)
        setContent {
            ParsLudoTheme {
                CrashScreen(
                    trace = trace,
                    onContinue = {
                        ParsLudoApp.clearCrash(application)
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        )
                        finish()
                    },
                    onShare = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.crash_subject))
                            putExtra(Intent.EXTRA_TEXT, trace)
                        }
                        runCatching { startActivity(Intent.createChooser(intent, getString(R.string.crash_share))) }
                    }
                )
            }
        }
    }
}

@Composable
private fun CrashScreen(trace: String, onContinue: () -> Unit, onShare: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize(), color = Palette.WoodDeep) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            Text(
                text = androidx.compose.ui.res.stringResource(R.string.crash_title),
                style = MaterialTheme.typography.titleLarge,
                color = Palette.Gold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = androidx.compose.ui.res.stringResource(R.string.crash_body),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.Cream.copy(alpha = 0.8f)
            )
            Spacer(Modifier.height(12.dp))

            val remembered = remember(trace) { trace.ifBlank { "no trace" } }
            androidx.compose.foundation.layout.Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = remembered,
                    color = Palette.Cream.copy(alpha = 0.9f),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp)
                )
            }

            Spacer(Modifier.height(12.dp))
            GoldButton(text = androidx.compose.ui.res.stringResource(R.string.crash_share), onClick = onShare, height = 48)
            Spacer(Modifier.height(8.dp))
            WoodButton(text = androidx.compose.ui.res.stringResource(R.string.crash_continue), onClick = onContinue, height = 48)
        }
    }
}
