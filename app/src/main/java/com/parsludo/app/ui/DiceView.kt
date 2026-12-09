package com.parsludo.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.parsludo.app.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.random.Random

/**
 * A chunky ivory die: beveled body, shaded pips and a short tumble while the
 * result is being decided, so the roll reads clearly instead of flashing.
 */
@Composable
fun DiceView(
    value: Int?,
    rollKey: Long,
    modifier: Modifier = Modifier,
    size: Dp = 76.dp,
    onClick: (() -> Unit)? = null
) {
    var face by remember { mutableIntStateOf(value ?: 6) }
    var rolling by remember { mutableStateOf(false) }

    LaunchedEffect(rollKey) {
        if (value == null) return@LaunchedEffect
        rolling = true
        val started = System.currentTimeMillis()
        while (System.currentTimeMillis() - started < 420) {
            face = Random.nextInt(1, 7)
            delay(60)
        }
        face = value
        rolling = false
    }

    val scale by animateFloatAsState(
        targetValue = if (rolling) 1.12f else 1f,
        animationSpec = tween(160),
        label = "diceScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (rolling) -18f else 0f,
        animationSpec = tween(160),
        label = "diceTilt"
    )

    val clickModifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = tilt
            }
            .then(clickModifier)
    ) {
        val side = this.size.minDimension
        val inset = side * 0.06f
        val body = side - inset * 2
        val radius = CornerRadius(body * 0.26f)

        // Contact shadow.
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(side / 2f, side * 0.86f),
                radius = side * 0.6f
            ),
            topLeft = Offset(inset - side * 0.02f, inset + side * 0.09f),
            size = Size(body + side * 0.04f, body),
            cornerRadius = radius
        )

        // Beveled ivory body.
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFFDF6), Color(0xFFF3E4C2), Color(0xFFD9C09A)),
                start = Offset(inset, inset),
                end = Offset(inset + body, inset + body)
            ),
            topLeft = Offset(inset, inset),
            size = Size(body, body),
            cornerRadius = radius
        )
        // Inner bevel light on the top-left edge.
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.85f), Color.Transparent),
                start = Offset(inset, inset),
                end = Offset(inset + body * 0.7f, inset + body * 0.7f)
            ),
            topLeft = Offset(inset + body * 0.05f, inset + body * 0.05f),
            size = Size(body * 0.9f, body * 0.9f),
            cornerRadius = CornerRadius(body * 0.20f),
            style = Stroke(width = body * 0.045f)
        )
        drawRoundRect(
            color = Palette.GoldDeep.copy(alpha = 0.75f),
            topLeft = Offset(inset, inset),
            size = Size(body, body),
            cornerRadius = radius,
            style = Stroke(width = body * 0.035f)
        )

        val pipRadius = body * 0.088f
        val near = body * 0.26f
        val mid = body * 0.5f
        val far = body * 0.74f
        val positions = when (face.coerceIn(1, 6)) {
            1 -> listOf(mid to mid)
            2 -> listOf(near to near, far to far)
            3 -> listOf(near to near, mid to mid, far to far)
            4 -> listOf(near to near, far to near, near to far, far to far)
            5 -> listOf(near to near, far to near, mid to mid, near to far, far to far)
            else -> listOf(near to near, near to mid, near to far, far to near, far to mid, far to far)
        }
        val pipColor = if (value == null) Palette.Muted.copy(alpha = 0.35f) else Palette.Ink

        positions.forEach { (px, py) ->
            val centre = Offset(inset + px, inset + py)
            drawCircle(
                color = Color.Black.copy(alpha = 0.25f),
                radius = pipRadius * 0.95f,
                center = Offset(centre.x, centre.y + pipRadius * 0.18f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF3A2A18), pipColor),
                    center = Offset(centre.x - pipRadius * 0.3f, centre.y - pipRadius * 0.3f),
                    radius = pipRadius * 2f
                ),
                radius = pipRadius,
                center = centre
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = pipRadius * 0.32f,
                center = Offset(centre.x - pipRadius * 0.32f, centre.y - pipRadius * 0.32f)
            )
        }

        // A tiny engraved corner mark keeps the die from looking empty.
        rotate(degrees = 0f, pivot = Offset(inset, inset)) {
            val corner = Path().apply {
                moveTo(inset + body * 0.10f, inset + body * 0.04f)
                lineTo(inset + body * 0.04f, inset + body * 0.04f)
                lineTo(inset + body * 0.04f, inset + body * 0.10f)
            }
            drawPath(corner, Palette.GoldDeep.copy(alpha = 0.5f), style = Stroke(width = body * 0.02f))
        }
    }
}
