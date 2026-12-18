package io.zam.luna.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

private fun darkColors(amoled: Boolean) = darkColorScheme(
    primary = Color.White,
    onPrimary = Color(0xFF0A0A0C),
    secondary = Color(0xFFD7D7DB),
    onSecondary = Color(0xFF0A0A0C),
    background = if (amoled) Color.Black else LunaBackground,
    onBackground = Color(0xFFF2F2F3),
    surface = if (amoled) Color(0xFF070709) else LunaSurface,
    onSurface = Color(0xFFF2F2F3),
    surfaceVariant = if (amoled) Color(0xFF0E0E12) else LunaSurfaceElevated,
    onSurfaceVariant = LunaTextSecondary,
    outline = LunaHairline,
    outlineVariant = LunaHairline
)

private fun typographyWithFont(fontFamily: FontFamily): Typography {
    val base = Typography()
    return Typography(
        displayLarge = base.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = base.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = base.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = base.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = base.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = base.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = base.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = base.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = base.titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = base.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = base.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = base.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = base.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = base.labelMedium.copy(fontFamily = fontFamily),
        labelSmall = base.labelSmall.copy(fontFamily = fontFamily)
    )
}

@Composable
fun LunaTheme(
    amoledMode: Boolean = true,
    fontFamily: FontFamily = FontFamily.SansSerif,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = darkColors(amoledMode),
        typography = typographyWithFont(fontFamily),
        content = content
    )
}
