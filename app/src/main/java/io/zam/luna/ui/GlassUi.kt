package io.zam.luna.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import io.zam.luna.data.settings.AppThemeMode
import io.zam.luna.data.settings.DynamicPalette
import io.zam.luna.data.settings.Settings
import io.zam.luna.ui.theme.LunaHairline

fun lunaRootBackgroundColor(amoledMode: Boolean): Color =
    if (amoledMode) Color.Black else Color(0xFF0B0B0F)

fun lunaSurfaceContainerColor(amoledMode: Boolean, themeMode: AppThemeMode): Color = when {
    themeMode == AppThemeMode.FROSTED && amoledMode -> Color(0xFF0C0E14)
    themeMode == AppThemeMode.FROSTED -> Color(0xFF171A24)
    amoledMode -> Color(0xFF08080B)
    else -> Color(0xFF16171E)
}

fun lunaGlassStyle(
    blurRadius: Dp,
    dimAlpha: Float,
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    amoledMode: Boolean = true
): HazeBlurStyle {
    val frosted = themeMode == AppThemeMode.FROSTED
    val effectiveRadius = if (frosted) blurRadius.coerceAtLeast(18.dp) else blurRadius
    val dim = if (frosted) {
        (dimAlpha * 0.45f).coerceIn(0.18f, 0.46f)
    } else {
        dimAlpha.coerceIn(0.30f, 0.85f)
    }
    val baseColor = when {
        frosted && amoledMode -> Color(0xFF121622)
        frosted -> Color(0xFF1E2330)
        amoledMode -> Color(0xFF070709)
        else -> Color(0xFF141418)
    }
    return HazeBlurStyle {
        blurEnabled(effectiveRadius > 0.dp)
        blurRadius(effectiveRadius)
        noiseFactor(if (frosted) 0.14f else 0.08f)
        backgroundColor(baseColor.copy(alpha = dim))
    }
}

@Composable
fun Modifier.lunaFrosted(
    hazeState: HazeState,
    blurRadius: Dp,
    dimAlpha: Float,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    amoledMode: Boolean = true
): Modifier {
    val frosted = themeMode == AppThemeMode.FROSTED
    val overlayColor = when {
        frosted -> Color.White.copy(alpha = 0.07f)
        amoledMode -> Color.Black.copy(alpha = (dimAlpha * 0.62f).coerceIn(0.26f, 0.68f))
        else -> Color(0xFF141418).copy(alpha = (dimAlpha * 0.55f).coerceIn(0.18f, 0.55f))
    }
    val borderModifier = if (frosted) {
        Modifier.border(
            BorderStroke(
                1.dp,
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = 0.34f),
                        Color.White.copy(alpha = 0.10f)
                    )
                )
            ),
            shape
        )
    } else {
        Modifier.border(BorderStroke(1.dp, LunaHairline), shape)
    }
    return this
        .clip(shape)
        .hazeBlur(
            input = dev.chrisbanes.haze.HazeInput.Backdrop(hazeState),
            style = lunaGlassStyle(blurRadius, dimAlpha, themeMode, amoledMode)
        )
        .background(overlayColor)
        .then(borderModifier)
}

@Composable
fun Modifier.lunaBarSurface(
    hazeState: HazeState,
    blurRadius: Dp,
    dimAlpha: Float,
    themeMode: AppThemeMode,
    amoledMode: Boolean,
    incognito: Boolean,
    shape: RoundedCornerShape = RoundedCornerShape(30.dp)
): Modifier {
    if (themeMode == AppThemeMode.FROSTED && !incognito) {
        return this.lunaFrosted(
            hazeState = hazeState,
            blurRadius = blurRadius,
            dimAlpha = dimAlpha,
            shape = shape,
            themeMode = AppThemeMode.FROSTED,
            amoledMode = amoledMode
        )
    }
    val base = when {
        incognito && themeMode == AppThemeMode.FROSTED -> Color(0xFF201830).copy(alpha = 0.86f)
        incognito -> Color(0xFF140F20).copy(alpha = 0.94f)
        amoledMode -> Color(0xFF07070A).copy(alpha = 0.94f)
        else -> Color(0xFF141418).copy(alpha = 0.90f)
    }
    val borderBrush = if (themeMode == AppThemeMode.FROSTED) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.10f)))
    } else {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.14f)))
    }
    return this
        .clip(shape)
        .background(base)
        .border(BorderStroke(1.dp, borderBrush), shape)
}

@Composable
fun GlassCard(
    hazeState: HazeState,
    settings: Settings,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .lunaFrosted(
                hazeState = hazeState,
                blurRadius = settings.blurStrength.dp,
                dimAlpha = settings.dimStrength,
                shape = shape,
                themeMode = settings.themeMode,
                amoledMode = settings.amoledMode
            )
            .padding(14.dp)
    ) {
        content()
    }
}

@Composable
fun GlassRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val base = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = base.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = Color.White)
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.68f))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun HairlineDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(LunaHairline)
    )
}

@Composable
fun DynamicBackdrop(
    palette: DynamicPalette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = when (palette) {
        DynamicPalette.DAWN -> listOf(0xFF211824, 0xFF6E4A5B, 0xFFC8836A, 0xFF14141A)
        DynamicPalette.NOON -> listOf(0xFF07121F, 0xFF1E3A5F, 0xFF5B90B0, 0xFF0B0B0F)
        DynamicPalette.SUNSET -> listOf(0xFF190F1E, 0xFF5B2C46, 0xFFB65D4A, 0xFF0D0B10)
        DynamicPalette.MIDNIGHT -> listOf(0xFF050507, 0xFF10131C, 0xFF1C2130, 0xFF050507)
    }
    val animated = colors.map { hex ->
        animateColorAsState(
            targetValue = Color(hex),
            animationSpec = tween(durationMillis = 900),
            label = "luna-dynamic-${palette.name}"
        ).value
    }
    Box(
        modifier
            .background(Brush.verticalGradient(animated))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        animated[2].copy(alpha = if (enabled) 0.30f else 0.18f),
                        Color.Transparent
                    ),
                    radius = 1100f
                )
            )
    )
}

@Composable
fun ObsidianBackdrop(
    modifier: Modifier = Modifier,
    amoledMode: Boolean = true
) {
    if (amoledMode) {
        Box(modifier.background(Color.Black))
    } else {
        Box(
            modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B0B10),
                            Color(0xFF141720),
                            Color(0xFF0B0B0F)
                        )
                    )
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF2A3142).copy(alpha = 0.35f), Color.Transparent),
                        radius = 900f
                    )
                )
        )
    }
}

@Composable
fun IncognitoBackdrop(
    accent: Color,
    amoledMode: Boolean = true,
    modifier: Modifier = Modifier
) {
    val base = if (amoledMode) Color(0xFF020205) else Color(0xFF090712)
    val mid = if (amoledMode) Color(0xFF090613) else Color(0xFF130D24)
    val rimColor = Color(0xFFD8CCFF)
    Box(
        modifier.background(
            Brush.verticalGradient(
                0f to mid,
                0.42f to base,
                1f to base
            )
        )
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.28f
            val moonR = size.minDimension * 0.19f

            // Soft eclipse corona
            drawCircle(
                brush = Brush.radialGradient(
                    0f to accent.copy(alpha = 0.24f),
                    0.45f to Color(0xFF5B3DF5).copy(alpha = 0.11f),
                    1f to Color.Transparent,
                    center = Offset(cx, cy),
                    radius = moonR * 3.1f
                ),
                radius = moonR * 3.1f,
                center = Offset(cx, cy)
            )

            // Subtle concentric orbital rings
            drawCircle(
                color = rimColor.copy(alpha = 0.06f),
                radius = moonR * 1.95f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = rimColor.copy(alpha = 0.04f),
                radius = moonR * 2.55f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.dp.toPx())
            )

            // Crisp crescent lunar eclipse silhouette
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        rimColor.copy(alpha = 0.26f),
                        accent.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    start = Offset(cx - moonR, cy + moonR * 0.8f),
                    end = Offset(cx + moonR * 0.8f, cy - moonR)
                ),
                radius = moonR,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = base,
                radius = moonR * 0.94f,
                center = Offset(cx + moonR * 0.18f, cy - moonR * 0.14f)
            )
            drawCircle(
                color = rimColor.copy(alpha = 0.12f),
                radius = moonR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )

            // Minimal starlight flecks in upper sky
            val stars = listOf(
                0.16f to 0.12f, 0.83f to 0.10f, 0.24f to 0.24f,
                0.76f to 0.22f, 0.12f to 0.36f, 0.88f to 0.35f,
                0.34f to 0.14f, 0.67f to 0.15f
            )
            stars.forEachIndexed { idx, (sx, sy) ->
                val r = if (idx % 2 == 0) 1.5.dp.toPx() else 1.dp.toPx()
                drawCircle(
                    color = rimColor.copy(alpha = if (idx % 3 == 0) 0.26f else 0.14f),
                    radius = r,
                    center = Offset(size.width * sx, size.height * sy)
                )
            }
        }
    }
}

@Composable
fun AestheticLoadingBar(
    isLoading: Boolean,
    progressPercent: Int,
    accent: WallpaperAccent,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = if (isLoading) (progressPercent / 100f).coerceIn(0.05f, 1f) else 0f,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 320f),
        label = "luna-load-progress"
    )
    if (!isLoading && animatedProgress <= 0.01f) return

    val infinite = rememberInfiniteTransition(label = "luna-load-shimmer")
    val shimmer by infinite.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "luna-shimmer-phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth(0.92f)
            .height(3.5.dp)
            .clip(RoundedCornerShape(999.dp))
    ) {
        drawRect(color = Color.White.copy(alpha = 0.09f))
        val fillWidth = (size.width * animatedProgress).coerceAtLeast(size.height)
        val brush = Brush.horizontalGradient(
            colors = listOf(
                accent.secondary.copy(alpha = 0.75f),
                accent.primary,
                Color.White.copy(alpha = 0.95f),
                accent.primary,
                accent.secondary.copy(alpha = 0.75f)
            ),
            startX = fillWidth * (shimmer - 0.35f),
            endX = fillWidth * (shimmer + 0.35f)
        )
        drawRoundRect(
            brush = brush,
            size = Size(fillWidth, size.height),
            cornerRadius = CornerRadius(size.height, size.height)
        )
    }
}
