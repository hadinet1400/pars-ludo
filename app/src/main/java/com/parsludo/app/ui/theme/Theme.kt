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

object Palette {
    val Gold = Color(0xFFC9A227)
    val GoldLight = Color(0xFFE7C65B)
    val Cream = Color(0xFFFDF6E3)
    val CreamCell = Color(0xFFFFFCF2)
    val CreamDeep = Color(0xFFF0E3C6)
    val Line = Color(0xFFD9C9A6)
    val Felt = Color(0xFF16302B)
    val FeltDeep = Color(0xFF0C1A17)
    val Ink = Color(0xFF1C1A14)
    val Muted = Color(0xFF9A8F73)

    val Red = Color(0xFFE05252)
    val Green = Color(0xFF3FA45B)
    val Yellow = Color(0xFFEFC13B)
    val Blue = Color(0xFF3B82D6)

    fun of(color: PlayerColor): Color = when (color) {
        PlayerColor.RED -> Red
        PlayerColor.GREEN -> Green
        PlayerColor.YELLOW -> Yellow
        PlayerColor.BLUE -> Blue
    }
}

private val DarkColors = darkColorScheme(
    primary = Palette.Gold,
    onPrimary = Color(0xFF241C05),
    primaryContainer = Color(0xFF3C2F0B),
    onPrimaryContainer = Palette.GoldLight,
    secondary = Palette.GoldLight,
    onSecondary = Color(0xFF241C05),
    background = Palette.FeltDeep,
    onBackground = Color(0xFFF4EBD6),
    surface = Color(0xFF16241F),
    onSurface = Color(0xFFF4EBD6),
    surfaceVariant = Color(0xFF25352E),
    onSurfaceVariant = Color(0xFFC8BFA8),
    outline = Color(0xFF5B5443),
    error = Color(0xFFFFB4AB)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF8A6A14),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6E3AE),
    onPrimaryContainer = Color(0xFF2A2005),
    secondary = Color(0xFF4B6B4F),
    onSecondary = Color.White,
    background = Color(0xFFFBF6EA),
    onBackground = Color(0xFF231F17),
    surface = Color(0xFFFFFDF7),
    onSurface = Color(0xFF231F17),
    surfaceVariant = Color(0xFFF0E7D2),
    onSurfaceVariant = Color(0xFF6B6250),
    outline = Color(0xFFB9AC8F),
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
