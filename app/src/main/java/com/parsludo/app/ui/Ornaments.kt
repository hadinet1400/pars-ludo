package com.parsludo.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.parsludo.app.ui.theme.Palette
import kotlin.math.sin
import kotlin.random.Random

/** Dark carved wood with grain and a soft vignette, like a real manch table. */
@Composable
fun WoodBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Palette.Wood, Palette.WoodDeep, Palette.WoodBlack)
                ),
                size = size
            )
            drawGrain()
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                    center = Offset(size.width / 2f, size.height * 0.42f),
                    radius = size.maxDimension * 0.78f
                ),
                size = size
            )
        }
        content()
    }
}

private fun DrawScope.drawGrain() {
    val random = Random(7)
    val strands = 90
    for (index in 0 until strands) {
        val x = random.nextFloat() * size.width
        val sway = 6f + random.nextFloat() * 26f
        val path = Path()
        path.moveTo(x, 0f)
        var y = 0f
        while (y < size.height) {
            val nextY = y + size.height / 7f
            val wobble = sin((index + y / 90f)) * sway
            path.quadraticBezierTo(x + wobble, y + size.height / 14f, x + wobble * 0.4f, nextY)
            y = nextY
        }
        val dark = index % 3 != 0
        drawPath(
            path = path,
            color = if (dark) Color.Black.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.022f),
            style = Stroke(width = 1.2f + random.nextFloat() * 2.4f)
        )
    }
}

/** Gold framed plaque used for titles, like the carved headers of the board. */
@Composable
fun OrnatePlate(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (subtitle == null) 54.dp else 68.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) { drawPlate() }
        androidx.compose.foundation.layout.Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Palette.GoldLight,
                textAlign = TextAlign.Center
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Palette.Cream.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private fun DrawScope.drawPlate() {
    val inset = 2f
    val height = size.height - inset * 2
    val notch = height * 0.34f
    val path = Path().apply {
        moveTo(notch, inset)
        lineTo(size.width - notch, inset)
        lineTo(size.width - inset, inset + height / 2f)
        lineTo(size.width - notch, inset + height)
        lineTo(notch, inset + height)
        lineTo(inset, inset + height / 2f)
        close()
    }

    drawPath(
        path = path,
        brush = Brush.verticalGradient(listOf(Palette.WoodLight, Palette.Panel, Palette.WoodDeep))
    )
    drawPath(path = path, color = Palette.GoldDeep, style = Stroke(width = height * 0.07f))
    drawPath(path = path, color = Palette.Gold, style = Stroke(width = height * 0.035f))

    val diamond = height * 0.10f
    listOf(notch * 0.55f, size.width - notch * 0.55f).forEach { cx ->
        val cy = inset + height / 2f
        val shape = Path().apply {
            moveTo(cx, cy - diamond)
            lineTo(cx + diamond, cy)
            lineTo(cx, cy + diamond)
            lineTo(cx - diamond, cy)
            close()
        }
        drawPath(shape, Palette.Gold.copy(alpha = 0.9f))
    }
}

/** Recessed wooden panel that groups controls. */
@Composable
fun WoodPanel(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(listOf(Palette.PanelLight, Palette.Panel)),
                shape = RoundedCornerShape(18.dp)
            )
            .border(1.4.dp, Palette.GoldDeep.copy(alpha = 0.75f), RoundedCornerShape(18.dp))
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun GoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Int = 56
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Palette.Gold,
            contentColor = Color(0xFF2A1B05),
            disabledContainerColor = Palette.Gold.copy(alpha = 0.28f),
            disabledContentColor = Color(0xFF2A1B05).copy(alpha = 0.45f)
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .border(
                width = 1.4.dp,
                color = Palette.GoldDeep.copy(alpha = if (enabled) 0.95f else 0.3f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
fun WoodButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Int = 56
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Palette.Panel.copy(alpha = 0.55f),
            contentColor = Palette.Cream,
            disabledContentColor = Palette.Muted.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(height.dp)
            .border(
                width = 1.2.dp,
                color = Palette.GoldDeep.copy(alpha = if (enabled) 0.8f else 0.25f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}
