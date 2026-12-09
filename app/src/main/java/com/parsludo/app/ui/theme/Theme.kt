package com.parsludo.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.parsludo.app.R
import com.parsludo.core.PlayerColor

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

/** Warm carved-wood palette taken from the classic Iranian manch tables. */
object Palette {
    val Gold = Color(0xFFE0B44A)
    val GoldLight = Color(0xFFF6DA8C)
    val GoldDeep = Color(0xFFA1741C)
    val GoldShadow = Color(0xFF6B4A0E)

    val Cream = Color(0xFFFDF1D8)
    val CreamCell = Color(0xFFFFF8E9)
    val CreamDeep = Color(0xFFEBD7AE)
    val Line = Color(0xFFD2B78A)
    val Ink = Color(0xFF2A1B10)

    val Wood = Color(0xFF5E3320)
    val WoodLight = Color(0xFF7A452A)
    val WoodDeep = Color(0xFF2E170C)
    val WoodBlack = Color(0xFF1A0C05)
    val Panel = Color(0xFF3A2013)
    val PanelLight = Color(0xFF4A2A19)

    val Banner = Color(0xFFB23127)
    val BannerDeep = Color(0xFF7E1E17)

    val Muted = Color(0xFFB39A72)
    val Shadow = Color(0x66000000)

    val Red = Color(0xFFD8453A)
    val Green = Color(0xFF3E9B57)
    val Yellow = Color(0xFFE8B93C)
    val Blue = Color(0xFF3570B8)

    fun of(color: PlayerColor): Color = when (color) {
        PlayerColor.RED -> Red
        PlayerColor.GREEN -> Green
        PlayerColor.YELLOW -> Yellow
        PlayerColor.BLUE -> Blue
    }
}

private val DarkColors = darkColorScheme(
    primary = Palette.Gold,
    onPrimary = Color(0xFF2A1B05),
    primaryContainer = Color(0xFF4A3410),
    onPrimaryContainer = Palette.GoldLight,
    secondary = Palette.GoldLight,
    onSecondary = Color(0xFF2A1B05),
    background = Palette.WoodDeep,
    onBackground = Color(0xFFF6E7C8),
    surface = Palette.Panel,
    onSurface = Color(0xFFF6E7C8),
    surfaceVariant = Palette.PanelLight,
    onSurfaceVariant = Color(0xFFD8C39B),
    outline = Color(0xFF7A5A33),
    error = Color(0xFFFFB4AB)
)

private val LightColors = lightColorScheme(
    primary = Palette.GoldDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF7E5B6),
    onPrimaryContainer = Color(0xFF2A1B05),
    secondary = Color(0xFF7A452A),
    onSecondary = Color.White,
    background = Color(0xFFFBF2DF),
    onBackground = Color(0xFF2A1B10),
    surface = Color(0xFFFFFBF2),
    onSurface = Color(0xFF2A1B10),
    surfaceVariant = Color(0xFFF1E2C4),
    onSurfaceVariant = Color(0xFF6B5236),
    outline = Color(0xFFB79C6F),
    error = Color(0xFFB3261E)
)

private fun typography(base: Typography): Typography = Typography(
    displayLarge = base.displayLarge.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    displayMedium = base.displayMedium.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    displaySmall = base.displaySmall.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium),
    titleSmall = base.titleSmall.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium),
    bodyLarge = base.bodyLarge.copy(fontFamily = Vazirmatn),
    bodyMedium = base.bodyMedium.copy(fontFamily = Vazirmatn),
    bodySmall = base.bodySmall.copy(fontFamily = Vazirmatn),
    labelLarge = base.labelLarge.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium),
    labelMedium = base.labelMedium.copy(fontFamily = Vazirmatn),
    labelSmall = base.labelSmall.copy(fontFamily = Vazirmatn)
)

@Composable
fun ParsLudoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = typography(Typography()),
        content = content
    )
}
