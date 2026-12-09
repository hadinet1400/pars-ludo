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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.parsludo.app.ui.theme.Palette
import kotlinx.coroutines.delay
import kotlin.random.Random

@Composable
fun DiceView(
    value: Int?,
    rollKey: Long,
    modifier: Modifier = Modifier,
    size: Dp = 66.dp,
    onClick: (() -> Unit)? = null
) {
    var face by remember { mutableIntStateOf(value ?: 1) }
    var rolling by remember { mutableStateOf(false) }

    LaunchedEffect(rollKey) {
        if (value == null) return@LaunchedEffect
        rolling = true
        val started = System.currentTimeMillis()
        while (System.currentTimeMillis() - started < 380) {
            face = Random.nextInt(1, 7)
            delay(55)
        }
        face = value
        rolling = false
    }

    val scale by animateFloatAsState(
        targetValue = if (rolling) 1.10f else 1f,
        animationSpec = tween(140),
        label = "diceScale"
    )
    val tilt by animateFloatAsState(
        targetValue = if (rolling) 16f else 0f,
        animationSpec = tween(140),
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
        val inset = side * 0.04f
        val bodySize = side - inset * 2
        val radius = bodySize * 0.24f

        drawRoundRect(
            color = Color.Black.copy(alpha = 0.28f),
            topLeft = Offset(inset, inset + side * 0.05f),
            size = Size(bodySize, bodySize),
            cornerRadius = CornerRadius(radius)
        )
        drawRoundRect(
            color = Palette.Cream,
            topLeft = Offset(inset, inset),
            size = Size(bodySize, bodySize),
            cornerRadius = CornerRadius(radius)
        )
        drawRoundRect(
            color = Palette.Gold.copy(alpha = 0.85f),
            topLeft = Offset(inset, inset),
            size = Size(bodySize, bodySize),
            cornerRadius = CornerRadius(radius),
            style = Stroke(width = side * 0.035f)
        )

        val pipRadius = bodySize * 0.075f
        val a = bodySize * 0.26f
        val b = bodySize * 0.5f
        val positions = when (face.coerceIn(1, 6)) {
            1 -> listOf(b to b)
            2 -> listOf(a to a, (bodySize - a) to (bodySize - a))
            3 -> listOf(a to a, b to b, (bodySize - a) to (bodySize - a))
            4 -> listOf(
                a to a,
                (bodySize - a) to a,
                a to (bodySize - a),
                (bodySize - a) to (bodySize - a)
            )
            5 -> listOf(
                a to a,
                (bodySize - a) to a,
                b to b,
                a to (bodySize - a),
                (bodySize - a) to (bodySize - a)
            )
            else -> listOf(
                a to a,
                a to b,
                a to (bodySize - a),
                (bodySize - a) to a,
                (bodySize - a) to b,
                (bodySize - a) to (bodySize - a)
            )
        }
        val pipColor = if (value == null) Palette.Muted.copy(alpha = 0.5f) else Palette.Ink
        positions.forEach { (px, py) ->
            drawCircle(
                color = pipColor,
                radius = pipRadius,
                center = Offset(inset + px, inset + py)
            )
        }
    }
}
