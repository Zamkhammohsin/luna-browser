package io.zam.luna.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.zam.luna.data.settings.ClockFont
import io.zam.luna.data.settings.ClockStyle
import io.zam.luna.data.settings.Settings
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun ClockWidget(
    time: LocalDateTime,
    settings: Settings,
    fontFamily: FontFamily,
    widgetColor: Color,
    isCompact: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val clickableMod = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    val scale = (if (isCompact) 0.72f else settings.widgetScale).coerceIn(0.60f, 1.35f)
    val dayFull = time.format(DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH))
    val dayUpper = dayFull.uppercase(Locale.ENGLISH)
    val dayShort = time.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
    val dateUpper = time.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
    val dateDayMonth = time.format(DateTimeFormatter.ofPattern("dd MMMM", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
    val dateDayMonthYear = time.format(DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
    val clock12 = time.format(DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)).uppercase(Locale.ENGLISH)
    val hourText = time.format(DateTimeFormatter.ofPattern("hh", Locale.ENGLISH))
    val minuteText = time.format(DateTimeFormatter.ofPattern("mm", Locale.ENGLISH))
    val greeting = when (time.hour) {
        in 5..11 -> "GOOD\nMORNING"
        in 12..16 -> "GOOD\nAFTERNOON"
        in 17..20 -> "GOOD\nEVENING"
        else -> "GOOD\nNIGHT"
    }
    val weatherLine = settings.weatherCachedSummary.ifBlank {
        if (settings.weatherCity.isNotBlank()) settings.weatherCity else "Clear · Tap Settings to set city"
    }

    val useAnuratiGlyphs = settings.clockFont == ClockFont.ANURATI || settings.clockStyle == ClockStyle.ANURATI
    val contrastShadow = Shadow(
        color = Color.Black.copy(alpha = 0.78f),
        offset = Offset(0f, 3f),
        blurRadius = 12f
    )

    Box(
        modifier = clickableMod
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.44f),
                        Color.Black.copy(alpha = 0.16f),
                        Color.Transparent
                    )
                )
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalTextStyle provides LocalTextStyle.current.copy(shadow = contrastShadow)
        ) {
            when (settings.clockStyle) {
        ClockStyle.ANURATI -> Column(
            modifier = clickableMod,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (settings.widgetShowDay) {
                if (useAnuratiGlyphs) {
                    AnuratiDisplayText(
                        text = dayUpper,
                        color = widgetColor,
                        glyphHeight = (36f * scale).dp,
                        strokeWidth = 6.2f * scale
                    )
                } else {
                    Text(
                        text = dayUpper,
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (32f * scale).sp,
                        letterSpacing = 7.sp,
                        color = widgetColor
                    )
                }
                Spacer(Modifier.height((8f * scale).dp))
            }
            if (settings.widgetShowCalendar) {
                Text(
                    text = dateUpper,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = (13f * scale).sp,
                    letterSpacing = 4.sp,
                    color = widgetColor.copy(alpha = 0.88f)
                )
                Spacer(Modifier.height((6f * scale).dp))
            }
            if (settings.widgetShowClock) {
                Text(
                    text = "- $clock12 -",
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (18f * scale).sp,
                    letterSpacing = 2.5.sp,
                    color = widgetColor
                )
            }
            if (settings.widgetShowWeather) {
                Spacer(Modifier.height((8f * scale).dp))
                WeatherBadge(weatherLine, widgetColor, fontFamily, scale)
            }
        }

        ClockStyle.ZEN_VERTICAL -> Column(
            modifier = clickableMod,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                Modifier
                    .width(1.5.dp)
                    .height((34f * scale).dp)
                    .background(widgetColor.copy(alpha = 0.72f))
            )
            Spacer(Modifier.height((10f * scale).dp))
            Text(
                text = greeting,
                fontFamily = fontFamily,
                fontSize = (11f * scale).sp,
                letterSpacing = 2.8.sp,
                lineHeight = (16f * scale).sp,
                color = widgetColor.copy(alpha = 0.86f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (settings.widgetShowDay) {
                Spacer(Modifier.height((10f * scale).dp))
                AnuratiDisplayText(
                    text = dayShort,
                    color = widgetColor,
                    glyphHeight = (38f * scale).dp,
                    strokeWidth = 7f * scale
                )
            }
            if (settings.widgetShowCalendar) {
                Spacer(Modifier.height((10f * scale).dp))
                Text(
                    text = dateDayMonth,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = (12f * scale).sp,
                    letterSpacing = 3.sp,
                    color = widgetColor.copy(alpha = 0.90f)
                )
            }
            if (settings.widgetShowClock) {
                Spacer(Modifier.height((4f * scale).dp))
                Text(
                    text = clock12,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = (12f * scale).sp,
                    letterSpacing = 2.sp,
                    color = widgetColor.copy(alpha = 0.82f)
                )
            }
            if (settings.widgetShowWeather) {
                Spacer(Modifier.height((8f * scale).dp))
                WeatherBadge(weatherLine, widgetColor, fontFamily, scale)
            }
            Spacer(Modifier.height((10f * scale).dp))
            Box(
                Modifier
                    .width(1.5.dp)
                    .height((34f * scale).dp)
                    .background(widgetColor.copy(alpha = 0.72f))
            )
        }

        ClockStyle.LAYERED_SCRIPT -> Column(
            modifier = clickableMod,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (settings.widgetShowClock) {
                    Text(
                        text = "$hourText.$minuteText ${if (time.hour < 12) "AM" else "PM"}",
                        fontFamily = FontFamily.SansSerif,
                        fontWeight = FontWeight.Light,
                        fontSize = (46f * scale).sp,
                        letterSpacing = 1.sp,
                        color = widgetColor.copy(alpha = 0.24f)
                    )
                }
                if (settings.widgetShowDay) {
                    Text(
                        text = dayFull,
                        fontFamily = FontFamily.Cursive,
                        fontWeight = FontWeight.Bold,
                        fontSize = (36f * scale).sp,
                        color = widgetColor
                    )
                }
            }
            Spacer(Modifier.height((6f * scale).dp))
            Box(
                Modifier
                    .width((72f * scale).dp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(widgetColor.copy(alpha = 0.55f))
            )
            if (settings.widgetShowCalendar) {
                Spacer(Modifier.height((8f * scale).dp))
                Text(
                    text = dateDayMonthYear,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (12f * scale).sp,
                    letterSpacing = 2.5.sp,
                    color = widgetColor.copy(alpha = 0.85f)
                )
            }
            if (settings.widgetShowWeather) {
                Spacer(Modifier.height((8f * scale).dp))
                WeatherBadge(weatherLine, widgetColor, fontFamily, scale)
            }
        }

        ClockStyle.CLASSIC -> Column(
            modifier = clickableMod,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (settings.widgetShowClock) {
                Text(
                    text = time.format(DateTimeFormatter.ofPattern("h:mm")),
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = (58f * scale).sp,
                    letterSpacing = (-1.5).sp,
                    color = widgetColor
                )
            }
            if (settings.widgetShowDay || settings.widgetShowCalendar) {
                val label = listOfNotNull(
                    dayFull.takeIf { settings.widgetShowDay },
                    dateDayMonth.takeIf { settings.widgetShowCalendar }
                ).joinToString(", ")
                Text(
                    text = label,
                    fontFamily = fontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = widgetColor.copy(alpha = 0.78f)
                )
            }
            if (settings.widgetShowWeather) {
                Spacer(Modifier.height((8f * scale).dp))
                WeatherBadge(weatherLine, widgetColor, fontFamily, scale)
            }
        }

        ClockStyle.STACKED -> Column(
            modifier = clickableMod,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (settings.widgetShowClock) {
                Text(
                    text = hourText,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (52f * scale).sp,
                    lineHeight = (50f * scale).sp,
                    color = Color.White
                )
                Text(
                    text = minuteText,
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = (52f * scale).sp,
                    lineHeight = (50f * scale).sp,
                    color = widgetColor
                )
            }
            if (settings.widgetShowDay || settings.widgetShowCalendar) {
                Spacer(Modifier.height(4.dp))
                val label = listOfNotNull(
                    dayShort.takeIf { settings.widgetShowDay },
                    dateDayMonth.takeIf { settings.widgetShowCalendar }
                ).joinToString(" · ")
                Text(
                    text = label,
                    fontFamily = fontFamily,
                    fontSize = (11f * scale).sp,
                    letterSpacing = 1.6.sp,
                    color = widgetColor.copy(alpha = 0.78f)
                )
            }
            if (settings.widgetShowWeather) {
                Spacer(Modifier.height(8.dp))
                WeatherBadge(weatherLine, widgetColor, fontFamily, scale)
            }
        }

        ClockStyle.COMPACT -> Row(
            modifier = clickableMod
                .clip(RoundedCornerShape(999.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(BorderStroke(1.dp, widgetColor.copy(alpha = 0.24f)), RoundedCornerShape(999.dp))
                .padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (settings.widgetShowClock) {
                Text(
                    text = time.format(DateTimeFormatter.ofPattern("h:mm")),
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (22f * scale).sp,
                    color = Color.White
                )
            }
            if (settings.widgetShowDay || settings.widgetShowCalendar) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarToday, null, tint = widgetColor, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = listOfNotNull(
                            dayShort.takeIf { settings.widgetShowDay },
                            dateDayMonth.takeIf { settings.widgetShowCalendar }
                        ).joinToString(" "),
                        fontFamily = fontFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = widgetColor
                    )
                }
            }
            if (settings.widgetShowWeather) {
                Text(
                    text = weatherLine.substringBefore(" · "),
                    fontFamily = fontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }
    }
        }
    }
}

@Composable
private fun WeatherBadge(summary: String, color: Color, fontFamily: FontFamily, scale: Float) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.46f))
            .border(BorderStroke(1.dp, color.copy(alpha = 0.34f)), RoundedCornerShape(999.dp))
            .padding(horizontal = 11.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.WbSunny,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size((13f * scale).dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = summary,
            fontFamily = fontFamily,
            fontSize = (11f * scale).sp,
            color = Color.White.copy(alpha = 0.88f)
        )
    }
}

@Composable
fun AnuratiDisplayText(
    text: String,
    color: Color,
    glyphHeight: Dp,
    strokeWidth: Float = 6f,
    modifier: Modifier = Modifier
) {
    val clean = text.uppercase(Locale.ENGLISH)
    val glyphWidth = glyphHeight * 0.72f
    val gap = glyphHeight * 0.34f
    val totalWidth = if (clean.isEmpty()) 0.dp else (glyphWidth * clean.length) + (gap * (clean.length - 1))

    Canvas(modifier = modifier.size(width = totalWidth, height = glyphHeight)) {
        val h = size.height
        val gw = glyphWidth.toPx()
        val sp = gap.toPx()
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt, join = StrokeJoin.Miter)
        clean.forEachIndexed { idx, ch ->
            val ox = idx * (gw + sp)
            drawAnuratiGlyph(ch, ox, gw, h, color, stroke)
        }
    }
}

private fun DrawScope.drawAnuratiGlyph(
    ch: Char,
    ox: Float,
    w: Float,
    h: Float,
    color: Color,
    stroke: Stroke
) {
    fun p(x: Float, y: Float) = Offset(ox + x * w, y * h)
    val path = Path()
    when (ch) {
        'A' -> {
            // Broken-stroke geometric A matching Anurati (left leg + apex + right leg + inner dot)
            path.moveTo(p(0.08f, 0.96f).x, p(0.08f, 0.96f).y)
            path.lineTo(p(0.50f, 0.06f).x, p(0.50f, 0.06f).y)
            path.lineTo(p(0.92f, 0.96f).x, p(0.92f, 0.96f).y)
            drawPath(path, color, style = stroke)
            drawLine(color, p(0.35f, 0.68f), p(0.65f, 0.68f), strokeWidth = stroke.width)
        }
        'D' -> {
            // Open-left curved D
            path.moveTo(p(0.22f, 0.08f).x, p(0.22f, 0.08f).y)
            path.lineTo(p(0.56f, 0.08f).x, p(0.56f, 0.08f).y)
            path.cubicTo(
                p(0.98f, 0.08f).x, p(0.98f, 0.08f).y,
                p(0.98f, 0.92f).x, p(0.98f, 0.92f).y,
                p(0.56f, 0.92f).x, p(0.56f, 0.92f).y
            )
            path.lineTo(p(0.14f, 0.92f).x, p(0.14f, 0.92f).y)
            drawPath(path, color, style = stroke)
        }
        'E' -> {
            drawLine(color, p(0.16f, 0.08f), p(0.88f, 0.08f), strokeWidth = stroke.width)
            drawLine(color, p(0.16f, 0.50f), p(0.76f, 0.50f), strokeWidth = stroke.width)
            drawLine(color, p(0.16f, 0.92f), p(0.88f, 0.92f), strokeWidth = stroke.width)
        }
        'F' -> {
            drawLine(color, p(0.18f, 0.08f), p(0.86f, 0.08f), strokeWidth = stroke.width)
            drawLine(color, p(0.18f, 0.50f), p(0.74f, 0.50f), strokeWidth = stroke.width)
            drawLine(color, p(0.18f, 0.50f), p(0.18f, 0.94f), strokeWidth = stroke.width)
        }
        'H' -> {
            drawLine(color, p(0.14f, 0.06f), p(0.14f, 0.94f), strokeWidth = stroke.width)
            drawLine(color, p(0.86f, 0.06f), p(0.86f, 0.94f), strokeWidth = stroke.width)
            drawLine(color, p(0.14f, 0.50f), p(0.56f, 0.50f), strokeWidth = stroke.width)
        }
        'I' -> {
            drawLine(color, p(0.24f, 0.08f), p(0.76f, 0.08f), strokeWidth = stroke.width)
            drawLine(color, p(0.50f, 0.24f), p(0.50f, 0.92f), strokeWidth = stroke.width)
            drawLine(color, p(0.24f, 0.92f), p(0.76f, 0.92f), strokeWidth = stroke.width)
        }
        'M' -> {
            path.moveTo(p(0.08f, 0.94f).x, p(0.08f, 0.94f).y)
            path.lineTo(p(0.08f, 0.12f).x, p(0.08f, 0.12f).y)
            path.lineTo(p(0.50f, 0.58f).x, p(0.50f, 0.58f).y)
            path.lineTo(p(0.92f, 0.12f).x, p(0.92f, 0.12f).y)
            path.lineTo(p(0.92f, 0.94f).x, p(0.92f, 0.94f).y)
            drawPath(path, color, style = stroke)
        }
        'N' -> {
            drawLine(color, p(0.14f, 0.94f), p(0.14f, 0.08f), strokeWidth = stroke.width)
            drawLine(color, p(0.14f, 0.08f), p(0.86f, 0.92f), strokeWidth = stroke.width)
            drawLine(color, p(0.86f, 0.72f), p(0.86f, 0.06f), strokeWidth = stroke.width)
        }
        'O' -> {
            path.moveTo(p(0.50f, 0.08f).x, p(0.50f, 0.08f).y)
            path.cubicTo(
                p(0.98f, 0.08f).x, p(0.98f, 0.08f).y,
                p(0.98f, 0.92f).x, p(0.98f, 0.92f).y,
                p(0.50f, 0.92f).x, p(0.50f, 0.92f).y
            )
            path.cubicTo(
                p(0.06f, 0.92f).x, p(0.06f, 0.92f).y,
                p(0.06f, 0.24f).x, p(0.06f, 0.24f).y,
                p(0.32f, 0.12f).x, p(0.32f, 0.12f).y
            )
            drawPath(path, color, style = stroke)
        }
        'R' -> {
            path.moveTo(p(0.16f, 0.08f).x, p(0.16f, 0.08f).y)
            path.lineTo(p(0.62f, 0.08f).x, p(0.62f, 0.08f).y)
            path.cubicTo(
                p(0.94f, 0.08f).x, p(0.94f, 0.08f).y,
                p(0.94f, 0.52f).x, p(0.94f, 0.52f).y,
                p(0.56f, 0.52f).x, p(0.56f, 0.52f).y
            )
            path.lineTo(p(0.28f, 0.52f).x, p(0.28f, 0.52f).y)
            path.lineTo(p(0.84f, 0.94f).x, p(0.84f, 0.94f).y)
            drawPath(path, color, style = stroke)
            drawLine(color, p(0.16f, 0.58f), p(0.16f, 0.94f), strokeWidth = stroke.width)
        }
        'S' -> {
            path.moveTo(p(0.84f, 0.16f).x, p(0.84f, 0.16f).y)
            path.cubicTo(
                p(0.16f, 0.02f).x, p(0.16f, 0.02f).y,
                p(0.14f, 0.48f).x, p(0.14f, 0.48f).y,
                p(0.52f, 0.50f).x, p(0.52f, 0.50f).y
            )
            path.cubicTo(
                p(0.92f, 0.52f).x, p(0.92f, 0.52f).y,
                p(0.88f, 0.96f).x, p(0.88f, 0.96f).y,
                p(0.16f, 0.88f).x, p(0.16f, 0.88f).y
            )
            drawPath(path, color, style = stroke)
        }
        'T' -> {
            drawLine(color, p(0.08f, 0.08f), p(0.92f, 0.08f), strokeWidth = stroke.width)
            drawLine(color, p(0.50f, 0.28f), p(0.50f, 0.94f), strokeWidth = stroke.width)
        }
        'U' -> {
            path.moveTo(p(0.14f, 0.08f).x, p(0.14f, 0.08f).y)
            path.lineTo(p(0.14f, 0.62f).x, p(0.14f, 0.62f).y)
            path.cubicTo(
                p(0.14f, 0.96f).x, p(0.14f, 0.96f).y,
                p(0.86f, 0.96f).x, p(0.86f, 0.96f).y,
                p(0.86f, 0.62f).x, p(0.86f, 0.62f).y
            )
            path.lineTo(p(0.86f, 0.08f).x, p(0.86f, 0.08f).y)
            drawPath(path, color, style = stroke)
        }
        'W' -> {
            path.moveTo(p(0.06f, 0.08f).x, p(0.08f, 0.08f).y)
            path.lineTo(p(0.28f, 0.92f).x, p(0.28f, 0.92f).y)
            path.lineTo(p(0.50f, 0.42f).x, p(0.50f, 0.42f).y)
            path.lineTo(p(0.72f, 0.92f).x, p(0.72f, 0.92f).y)
            path.lineTo(p(0.94f, 0.08f).x, p(0.94f, 0.08f).y)
            drawPath(path, color, style = stroke)
        }
        'Y' -> {
            drawLine(color, p(0.12f, 0.08f), p(0.50f, 0.54f), strokeWidth = stroke.width)
            drawLine(color, p(0.88f, 0.08f), p(0.32f, 0.94f), strokeWidth = stroke.width)
        }
        ' ' -> Unit
        else -> {
            // Clean geometric fallback for remaining letters (B, C, G, J, K, L, P, Q, V, X, Z)
            when (ch) {
                'B' -> {
                    drawLine(color, p(0.18f, 0.08f), p(0.18f, 0.92f), strokeWidth = stroke.width)
                    path.moveTo(p(0.18f, 0.08f).x, p(0.18f, 0.08f).y)
                    path.cubicTo(p(0.88f, 0.08f).x, p(0.88f, 0.08f).y, p(0.88f, 0.48f).x, p(0.88f, 0.48f).y, p(0.26f, 0.48f).x, p(0.26f, 0.48f).y)
                    path.cubicTo(p(0.94f, 0.48f).x, p(0.94f, 0.48f).y, p(0.94f, 0.92f).x, p(0.94f, 0.92f).y, p(0.18f, 0.92f).x, p(0.18f, 0.92f).y)
                    drawPath(path, color, style = stroke)
                }
                'C' -> {
                    path.moveTo(p(0.84f, 0.16f).x, p(0.84f, 0.16f).y)
                    path.cubicTo(p(0.10f, 0.04f).x, p(0.10f, 0.04f).y, p(0.10f, 0.96f).x, p(0.10f, 0.96f).y, p(0.84f, 0.84f).x, p(0.84f, 0.84f).y)
                    drawPath(path, color, style = stroke)
                }
                'G' -> {
                    path.moveTo(p(0.84f, 0.16f).x, p(0.84f, 0.16f).y)
                    path.cubicTo(p(0.10f, 0.04f).x, p(0.10f, 0.04f).y, p(0.10f, 0.96f).x, p(0.10f, 0.96f).y, p(0.86f, 0.84f).x, p(0.86f, 0.84f).y)
                    path.lineTo(p(0.86f, 0.54f).x, p(0.86f, 0.54f).y)
                    path.lineTo(p(0.52f, 0.54f).x, p(0.52f, 0.54f).y)
                    drawPath(path, color, style = stroke)
                }
                'L' -> {
                    drawLine(color, p(0.18f, 0.08f), p(0.18f, 0.92f), strokeWidth = stroke.width)
                    drawLine(color, p(0.18f, 0.92f), p(0.86f, 0.92f), strokeWidth = stroke.width)
                }
                'P' -> {
                    drawLine(color, p(0.18f, 0.08f), p(0.18f, 0.94f), strokeWidth = stroke.width)
                    path.moveTo(p(0.18f, 0.08f).x, p(0.18f, 0.08f).y)
                    path.cubicTo(p(0.92f, 0.08f).x, p(0.92f, 0.08f).y, p(0.92f, 0.54f).x, p(0.92f, 0.54f).y, p(0.32f, 0.54f).x, p(0.32f, 0.54f).y)
                    drawPath(path, color, style = stroke)
                }
                else -> {
                    drawLine(color, p(0.16f, 0.08f), p(0.84f, 0.92f), strokeWidth = stroke.width)
                    drawLine(color, p(0.84f, 0.08f), p(0.16f, 0.92f), strokeWidth = stroke.width)
                }
            }
        }
    }
}
