package com.github.shaeusler15.wuselfang.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import com.github.shaeusler15.wuselfang.core.DayPart
import com.github.shaeusler15.wuselfang.core.Season
import com.github.shaeusler15.wuselfang.core.SeasonalAtmosphere
import com.github.shaeusler15.wuselfang.core.SeasonalHoliday
import com.github.shaeusler15.wuselfang.core.WindowWeather
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Seasonal atmosphere overlay for the children's room
 * panorama (v0.23.0): weather and time of day outside
 * the window, cute birds in spring/summer, Christmas
 * lights / Easter eggs in season. Everything is drawn
 * with soft alpha over the panorama, subtle and cozy,
 * and it follows the same clock as the background:
 * when animations or reduced motion are off, timeSec
 * stays still and the scene is a calm still picture.
 * Date logic: core/SeasonalAtmosphere.kt.
 */

/** Window glass area in panorama image fractions. */
internal val PANORAMA_WINDOW = Rect(0.010f, 0.090f, 0.105f, 0.410f)

internal fun DrawScope.drawSeasonalAtmosphere(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    windowRect: Rect?
) {
    // Cozy room tint by time of day, very subtle so the
    // cards and text above stay readable.
    val tint = when (atmosphere.dayPart) {
        DayPart.NIGHT -> Color(0xFF2B3A67) to 0.16f
        DayPart.DUSK -> Color(0xFFFF9E5E) to 0.10f
        DayPart.DAWN -> Color(0xFFFFC4A3) to 0.08f
        DayPart.DAY -> Color.Transparent to 0f
    }
    if (tint.second > 0f) {
        drawRect(color = tint.first.copy(alpha = tint.second), size = size)
    }
    if (windowRect != null &&
        windowRect.right > 0f && windowRect.left < size.width &&
        windowRect.bottom > 0f && windowRect.top < size.height
    ) {
        drawWindowScene(atmosphere, timeSec, windowRect)
        drawWindowSillDecoration(atmosphere, timeSec, windowRect)
    }
    when (atmosphere.holiday) {
        SeasonalHoliday.CHRISTMAS -> drawChristmasLights(timeSec)
        SeasonalHoliday.EASTER -> drawEasterGarland(timeSec)
        SeasonalHoliday.NONE -> Unit
    }
}

private fun DrawScope.drawWindowScene(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    rect: Rect
) {
    clipRect(
        left = rect.left, top = rect.top,
        right = rect.right, bottom = rect.bottom
    ) {
        // Sky by time of day and weather.
        val skyColors = when (atmosphere.dayPart) {
            DayPart.NIGHT -> listOf(
                Color(0xFF1D2A52), Color(0xFF33477D)
            )
            DayPart.DAWN -> listOf(
                Color(0xFFFFD9B0), Color(0xFFFFEFD6)
            )
            DayPart.DUSK -> listOf(
                Color(0xFFFFB27D), Color(0xFFFFD9A8)
            )
            DayPart.DAY -> when (atmosphere.weather) {
                WindowWeather.CLEAR -> listOf(
                    Color(0xFF9FD8F5), Color(0xFFE3F6FF)
                )
                WindowWeather.SNOW -> listOf(
                    Color(0xFFC9DCEC), Color(0xFFF2F7FC)
                )
                else -> listOf(
                    Color(0xFFB9CBD8), Color(0xFFE6EEF2)
                )
            }
        }
        drawRect(
            brush = Brush.verticalGradient(
                skyColors, startY = rect.top, endY = rect.bottom
            ),
            topLeft = rect.topLeft,
            size = rect.size
        )
        // Seasonal ground / tree line at the bottom.
        val ground = when (atmosphere.season) {
            Season.SPRING -> Color(0xFF8FD694)
            Season.SUMMER -> Color(0xFF6FCF7E)
            Season.AUTUMN -> Color(0xFFE8A15C)
            Season.WINTER -> Color(0xFFF7FBFF)
        }
        val groundTop = rect.bottom - rect.height * 0.20f
        val hill = Path().apply {
            moveTo(rect.left, rect.bottom)
            lineTo(rect.left, groundTop + rect.height * 0.04f)
            quadraticBezierTo(
                rect.center.x, groundTop - rect.height * 0.05f,
                rect.right, groundTop + rect.height * 0.03f
            )
            lineTo(rect.right, rect.bottom)
            close()
        }
        drawPath(hill, color = ground.copy(alpha = 0.9f))
        // A little tree outside, dressed by season.
        drawOutsideTree(atmosphere, rect)
        when (atmosphere.dayPart) {
            DayPart.NIGHT -> {
                drawStarsInWindow(timeSec, rect)
                drawMoonInWindow(rect)
            }
            DayPart.DAWN, DayPart.DUSK -> drawLowSun(rect)
            DayPart.DAY -> if (
                atmosphere.weather == WindowWeather.CLEAR ||
                atmosphere.weather == WindowWeather.CLOUDY
            ) {
                drawWindowSun(rect)
            }
        }
        if (atmosphere.weather == WindowWeather.CLOUDY ||
            atmosphere.weather == WindowWeather.RAIN ||
            atmosphere.weather == WindowWeather.SNOW
        ) {
            drawWindowClouds(timeSec, rect, atmosphere.weather)
        }
        when (atmosphere.weather) {
            WindowWeather.RAIN -> drawRain(timeSec, rect)
            WindowWeather.SNOW -> drawSnow(timeSec, rect)
            WindowWeather.FOG -> drawFog(timeSec, rect)
            else -> Unit
        }
        // Falling leaves in autumn, petals in spring.
        if (atmosphere.season == Season.AUTUMN &&
            atmosphere.weather != WindowWeather.RAIN
        ) {
            drawFallingLeaves(timeSec, rect)
        }
        if (atmosphere.season == Season.SPRING &&
            atmosphere.weather == WindowWeather.CLEAR
        ) {
            drawPetals(timeSec, rect)
        }
        if (atmosphere.birds) {
            drawCuteBirds(timeSec, rect)
        }
        // Soft glass sheen so it still reads as a window.
        drawRect(
            brush = Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                start = rect.topLeft,
                end = Offset(rect.center.x, rect.bottom)
            ),
            topLeft = rect.topLeft,
            size = rect.size
        )
    }
    // Window cross bars back on top of the scene.
    val bar = Color(0xFFB08968)
    val barW = (rect.width * 0.045f).coerceAtLeast(2f)
    drawRect(
        color = bar,
        topLeft = Offset(rect.center.x - barW / 2f, rect.top),
        size = Size(barW, rect.height)
    )
    drawRect(
        color = bar,
        topLeft = Offset(rect.left, rect.center.y - barW / 2f),
        size = Size(rect.width, barW)
    )
}

private fun DrawScope.drawOutsideTree(
    atmosphere: SeasonalAtmosphere,
    rect: Rect
) {
    val trunkX = rect.left + rect.width * 0.24f
    val baseY = rect.bottom - rect.height * 0.10f
    val treeH = rect.height * 0.42f
    drawRect(
        color = Color(0xFF8A5A38),
        topLeft = Offset(trunkX - rect.width * 0.018f, baseY - treeH * 0.45f),
        size = Size(rect.width * 0.036f, treeH * 0.45f)
    )
    val crown = when (atmosphere.season) {
        Season.SPRING -> Color(0xFFA8E063)
        Season.SUMMER -> Color(0xFF57A773)
        Season.AUTUMN -> Color(0xFFE07840)
        Season.WINTER -> Color(0xFFDCEBF5)
    }
    val crownCenter = Offset(trunkX, baseY - treeH * 0.72f)
    val r = rect.width * 0.17f
    drawCircle(crown.copy(alpha = 0.95f), r, crownCenter)
    drawCircle(
        crown.copy(alpha = 0.9f), r * 0.72f,
        crownCenter + Offset(-r * 0.65f, r * 0.35f)
    )
    drawCircle(
        crown.copy(alpha = 0.9f), r * 0.72f,
        crownCenter + Offset(r * 0.65f, r * 0.35f)
    )
    if (atmosphere.season == Season.SPRING) {
        // Blossom dots.
        for (i in 0 until 7) {
            val angle = i * 2.4f
            drawCircle(
                color = Color(0xFFFFC7D9),
                radius = r * 0.14f,
                center = crownCenter + Offset(
                    cos(angle) * r * 0.7f, sin(angle) * r * 0.55f
                )
            )
        }
    }
}

private fun DrawScope.drawWindowSun(rect: Rect) {
    val center = Offset(
        rect.left + rect.width * 0.74f,
        rect.top + rect.height * 0.20f
    )
    val r = rect.width * 0.13f
    drawCircle(Color(0xFFFFD93D).copy(alpha = 0.30f), r * 1.8f, center)
    drawCircle(Color(0xFFFFD93D), r, center)
}

private fun DrawScope.drawLowSun(rect: Rect) {
    val center = Offset(
        rect.left + rect.width * 0.70f,
        rect.bottom - rect.height * 0.30f
    )
    val r = rect.width * 0.15f
    drawCircle(Color(0xFFFF9E5E).copy(alpha = 0.35f), r * 1.9f, center)
    drawCircle(Color(0xFFFFB27D), r, center)
}

private fun DrawScope.drawMoonInWindow(rect: Rect) {
    val center = Offset(
        rect.left + rect.width * 0.74f,
        rect.top + rect.height * 0.20f
    )
    val r = rect.width * 0.12f
    drawCircle(Color(0xFFFFEFA3).copy(alpha = 0.30f), r * 1.7f, center)
    drawCircle(Color(0xFFFFEFA3), r, center)
    drawCircle(
        Color(0xFF26355F), r * 0.82f,
        center + Offset(r * 0.55f, -r * 0.25f)
    )
}

private fun DrawScope.drawStarsInWindow(timeSec: Float, rect: Rect) {
    for (i in 0 until 18) {
        val x = rect.left + frac(sin(i * 127.1f) * 43758.5f) * rect.width
        val y = rect.top + frac(sin(i * 311.7f) * 12543.2f) *
            rect.height * 0.55f
        val twinkle = 0.4f + 0.35f *
            (0.5f + 0.5f * sin(timeSec * 1.8f + i * 1.3f))
        drawCircle(
            color = Color.White.copy(alpha = twinkle),
            radius = rect.width * 0.012f + 1f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawWindowClouds(
    timeSec: Float,
    rect: Rect,
    weather: WindowWeather
) {
    val alpha = if (weather == WindowWeather.CLOUDY) 0.75f else 0.9f
    val shade = if (weather == WindowWeather.SNOW) {
        Color.White
    } else {
        Color(0xFFD7E3EC)
    }
    for (i in 0 until 3) {
        val drift = frac(i * 0.37f + timeSec * 0.006f * (i + 1))
        val cx = rect.left + (drift * 1.3f - 0.15f) * rect.width
        val cy = rect.top + rect.height * (0.14f + i * 0.13f)
        val s = rect.width * (0.16f - i * 0.02f)
        val color = shade.copy(alpha = alpha)
        drawOval(
            color, Offset(cx - s * 1.5f, cy - s * 0.4f),
            Size(s * 3f, s * 0.85f)
        )
        drawOval(
            color, Offset(cx - s * 0.8f, cy - s * 0.8f),
            Size(s * 1.7f, s * 1.05f)
        )
        drawOval(
            color, Offset(cx + s * 0.1f, cy - s * 0.65f),
            Size(s * 1.5f, s * 0.95f)
        )
    }
}

private fun DrawScope.drawRain(timeSec: Float, rect: Rect) {
    val color = Color(0xFF7FB3D5).copy(alpha = 0.65f)
    for (i in 0 until 26) {
        val seedX = frac(sin(i * 149.3f) * 27183.1f)
        val speed = 0.55f + frac(sin(i * 83.9f) * 15431.7f) * 0.35f
        val fall = frac(seedX * 7f + timeSec * speed)
        val x = rect.left + seedX * rect.width -
            fall * rect.width * 0.06f
        val y = rect.top + fall * rect.height
        val len = rect.height * 0.055f
        drawLine(
            color = color,
            start = Offset(x, y),
            end = Offset(x - len * 0.25f, y + len),
            strokeWidth = (rect.width * 0.012f).coerceAtLeast(1.2f)
        )
    }
}

private fun DrawScope.drawSnow(timeSec: Float, rect: Rect) {
    for (i in 0 until 30) {
        val seedX = frac(sin(i * 149.3f) * 27183.1f)
        val speed = 0.05f + frac(sin(i * 83.9f) * 15431.7f) * 0.06f
        val fall = frac(seedX * 5f + timeSec * speed)
        val sway = sin(timeSec * 0.9f + i * 1.7f) * rect.width * 0.03f
        val x = rect.left + seedX * rect.width + sway
        val y = rect.top + fall * rect.height
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = rect.width * (0.014f + (i % 3) * 0.006f) + 1f,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawFog(timeSec: Float, rect: Rect) {
    for (i in 0 until 4) {
        val drift = sin(timeSec * 0.12f + i * 1.9f) * rect.width * 0.05f
        val y = rect.top + rect.height * (0.35f + i * 0.16f)
        drawOval(
            color = Color.White.copy(alpha = 0.38f),
            topLeft = Offset(
                rect.left - rect.width * 0.1f + drift,
                y - rect.height * 0.05f
            ),
            size = Size(rect.width * 1.2f, rect.height * 0.10f)
        )
    }
}

private fun DrawScope.drawFallingLeaves(timeSec: Float, rect: Rect) {
    val colors = listOf(
        Color(0xFFE07840), Color(0xFFF2C14E), Color(0xFFC65D3B)
    )
    for (i in 0 until 10) {
        val seedX = frac(sin(i * 149.3f) * 27183.1f)
        val fall = frac(seedX * 3f + timeSec * 0.045f * (1 + i % 3))
        val sway = sin(timeSec * 1.3f + i * 2.1f) * rect.width * 0.06f
        val center = Offset(
            rect.left + seedX * rect.width + sway,
            rect.top + fall * rect.height
        )
        val r = rect.width * 0.028f + 1.5f
        drawOval(
            color = colors[i % colors.size].copy(alpha = 0.9f),
            topLeft = center - Offset(r, r * 0.55f),
            size = Size(r * 2f, r * 1.1f)
        )
    }
}

private fun DrawScope.drawPetals(timeSec: Float, rect: Rect) {
    for (i in 0 until 10) {
        val seedX = frac(sin(i * 149.3f) * 27183.1f)
        val fall = frac(seedX * 3f + timeSec * 0.035f * (1 + i % 3))
        val sway = sin(timeSec * 1.1f + i * 2.3f) * rect.width * 0.05f
        val center = Offset(
            rect.left + seedX * rect.width + sway,
            rect.top + fall * rect.height
        )
        val r = rect.width * 0.022f + 1.2f
        drawOval(
            color = Color(0xFFFFC7D9).copy(alpha = 0.9f),
            topLeft = center - Offset(r, r * 0.6f),
            size = Size(r * 2f, r * 1.2f)
        )
    }
}

/** Cute round birds: two flying slowly, one on the sill. */
private fun DrawScope.drawCuteBirds(timeSec: Float, rect: Rect) {
    val bodyColors = listOf(Color(0xFF6BA8C9), Color(0xFFE58BB1))
    for (i in 0 until 2) {
        val progress = frac(i * 0.45f + timeSec * 0.018f * (i + 1))
        val cx = rect.left + (progress * 1.25f - 0.12f) * rect.width
        val cy = rect.top + rect.height * (0.22f + i * 0.16f) +
            sin(timeSec * 1.6f + i * 2f) * rect.height * 0.015f
        drawBird(
            center = Offset(cx, cy),
            size = rect.width * 0.11f,
            color = bodyColors[i],
            flap = sin(timeSec * 7f + i * 2f)
        )
    }
    // One bird sitting on the sill, gently bobbing.
    val bob = sin(timeSec * 2.2f) * rect.height * 0.006f
    drawBird(
        center = Offset(
            rect.left + rect.width * 0.80f,
            rect.bottom - rect.height * 0.045f + bob
        ),
        size = rect.width * 0.13f,
        color = Color(0xFFF2C14E),
        flap = 0f
    )
}

private fun DrawScope.drawBird(
    center: Offset,
    size: Float,
    color: Color,
    flap: Float
) {
    // Tail.
    val tail = Path().apply {
        moveTo(center.x - size * 0.55f, center.y)
        lineTo(center.x - size * 1.05f, center.y - size * 0.28f)
        lineTo(center.x - size * 0.95f, center.y + size * 0.22f)
        close()
    }
    drawPath(tail, color = color.copy(alpha = 0.85f))
    // Round body and lighter belly.
    drawOval(
        color = color,
        topLeft = center - Offset(size * 0.65f, size * 0.5f),
        size = Size(size * 1.3f, size)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.75f),
        topLeft = center + Offset(-size * 0.15f, -size * 0.05f),
        size = Size(size * 0.75f, size * 0.5f)
    )
    // Wing, flapping while flying.
    val wingY = center.y - size * 0.08f - flap * size * 0.22f
    drawOval(
        color = color.copy(alpha = 0.75f),
        topLeft = Offset(center.x - size * 0.42f, wingY - size * 0.22f),
        size = Size(size * 0.8f, size * 0.45f)
    )
    // Head, eye, cheek and beak.
    val head = center + Offset(size * 0.55f, -size * 0.42f)
    drawCircle(color, size * 0.42f, head)
    drawCircle(
        Color.White, size * 0.16f,
        head + Offset(size * 0.14f, -size * 0.08f)
    )
    drawCircle(
        Color(0xFF3B2F2F), size * 0.09f,
        head + Offset(size * 0.18f, -size * 0.08f)
    )
    drawCircle(
        Color(0xFFFFB3C1).copy(alpha = 0.9f), size * 0.14f,
        head + Offset(size * 0.05f, size * 0.14f)
    )
    val beak = Path().apply {
        moveTo(head.x + size * 0.34f, head.y - size * 0.05f)
        lineTo(head.x + size * 0.62f, head.y + size * 0.05f)
        lineTo(head.x + size * 0.32f, head.y + size * 0.16f)
        close()
    }
    drawPath(beak, color = Color(0xFFF29B38))
}

/** Wreath / eggs / gifts on the window sill. */
private fun DrawScope.drawWindowSillDecoration(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    rect: Rect
) {
    when (atmosphere.holiday) {
        SeasonalHoliday.CHRISTMAS -> {
            // Wreath in the upper window corner.
            val center = Offset(
                rect.left + rect.width * 0.22f,
                rect.top + rect.height * 0.16f
            )
            val r = rect.width * 0.16f
            drawCircle(
                color = Color(0xFF3E7C4F),
                radius = r, center = center,
                style = Stroke(width = r * 0.55f)
            )
            for (i in 0 until 6) {
                val angle = i * PI.toFloat() / 3f
                drawCircle(
                    color = Color(0xFFE63946),
                    radius = r * 0.16f,
                    center = center + Offset(
                        cos(angle) * r, sin(angle) * r
                    )
                )
            }
            // Two little gifts on the sill.
            drawGift(
                Offset(
                    rect.left + rect.width * 0.14f,
                    rect.bottom - rect.height * 0.02f
                ),
                rect.width * 0.16f, Color(0xFFE63946)
            )
            drawGift(
                Offset(
                    rect.left + rect.width * 0.36f,
                    rect.bottom - rect.height * 0.02f
                ),
                rect.width * 0.13f, Color(0xFF6BA8C9)
            )
        }
        SeasonalHoliday.EASTER -> {
            // Painted eggs in a row on the sill.
            val eggColors = listOf(
                Color(0xFFFFC7D9), Color(0xFFB8E4C0),
                Color(0xFFFDE68A), Color(0xFFBFE6F7)
            )
            eggColors.forEachIndexed { i, color ->
                val eggW = rect.width * 0.13f
                val eggH = eggW * 1.3f
                val x = rect.left + rect.width * (0.10f + i * 0.17f)
                val y = rect.bottom - eggH
                drawOval(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(eggW, eggH)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.8f),
                    radius = eggW * 0.14f,
                    center = Offset(x + eggW * 0.5f, y + eggH * 0.42f)
                )
            }
            // A tiny bunny silhouette beside the eggs.
            drawBunny(
                Offset(
                    rect.left + rect.width * 0.86f,
                    rect.bottom - rect.height * 0.01f
                ),
                rect.width * 0.16f, timeSec
            )
        }
        SeasonalHoliday.NONE -> Unit
    }
}

private fun DrawScope.drawGift(
    bottomLeft: Offset,
    boxSize: Float,
    color: Color
) {
    drawRect(
        color = color,
        topLeft = Offset(bottomLeft.x, bottomLeft.y - boxSize),
        size = Size(boxSize, boxSize)
    )
    drawRect(
        color = Color(0xFFF2C14E),
        topLeft = Offset(
            bottomLeft.x + boxSize * 0.42f,
            bottomLeft.y - boxSize
        ),
        size = Size(boxSize * 0.16f, boxSize)
    )
    drawRect(
        color = Color(0xFFF2C14E),
        topLeft = Offset(
            bottomLeft.x,
            bottomLeft.y - boxSize * 0.58f
        ),
        size = Size(boxSize, boxSize * 0.16f)
    )
}

private fun DrawScope.drawBunny(
    bottomCenter: Offset,
    size: Float,
    timeSec: Float
) {
    val color = Color(0xFFF5EFE6)
    val hop = (0.5f + 0.5f * sin(timeSec * 2.4f)) * size * 0.08f
    val base = bottomCenter - Offset(0f, hop)
    // Ears with pink inside.
    for (side in -1..1 step 2) {
        drawOval(
            color = color,
            topLeft = Offset(
                base.x + side * size * 0.22f - size * 0.13f,
                base.y - size * 1.55f
            ),
            size = Size(size * 0.26f, size * 0.75f)
        )
        drawOval(
            color = Color(0xFFFFC7D9),
            topLeft = Offset(
                base.x + side * size * 0.22f - size * 0.07f,
                base.y - size * 1.45f
            ),
            size = Size(size * 0.14f, size * 0.55f)
        )
    }
    // Body and head.
    drawOval(
        color = color,
        topLeft = Offset(base.x - size * 0.5f, base.y - size * 0.75f),
        size = Size(size, size * 0.75f)
    )
    drawCircle(
        color = color, radius = size * 0.38f,
        center = Offset(base.x, base.y - size * 0.85f)
    )
    drawCircle(
        color = Color(0xFF3B2F2F), radius = size * 0.06f,
        center = Offset(base.x + size * 0.14f, base.y - size * 0.9f)
    )
    drawCircle(
        color = Color(0xFFFFB3C1), radius = size * 0.08f,
        center = Offset(base.x + size * 0.26f, base.y - size * 0.78f)
    )
}

/** Twinkling Christmas string lights across the top. */
private fun DrawScope.drawChristmasLights(timeSec: Float) {
    val colors = listOf(
        Color(0xFFE63946), Color(0xFFF2C14E),
        Color(0xFF7FB069), Color(0xFF6BA8C9),
        Color(0xFFE58BB1)
    )
    val count = 14
    var previous: Offset? = null
    for (i in 0 until count) {
        val x = size.width * (0.02f + i * 0.96f / (count - 1))
        val sag = sin(i.toFloat() / (count - 1) * PI.toFloat() * 3f) *
            size.height * 0.012f
        val y = size.height * 0.018f + sag + size.height * 0.012f
        val point = Offset(x, y)
        previous?.let {
            drawLine(
                color = Color(0xFF6B5B4A).copy(alpha = 0.55f),
                start = it, end = point, strokeWidth = 1.6f
            )
        }
        previous = point
        val twinkle = 0.55f + 0.45f *
            (0.5f + 0.5f * sin(timeSec * 2.6f + i * 1.4f))
        val color = colors[i % colors.size]
        drawCircle(
            color = color.copy(alpha = 0.28f * twinkle),
            radius = size.width * 0.020f,
            center = point + Offset(0f, size.height * 0.010f)
        )
        drawCircle(
            color = color.copy(alpha = twinkle),
            radius = size.width * 0.009f + 1.5f,
            center = point + Offset(0f, size.height * 0.010f)
        )
    }
}

/** Pastel Easter egg garland across the top. */
private fun DrawScope.drawEasterGarland(timeSec: Float) {
    val colors = listOf(
        Color(0xFFFFC7D9), Color(0xFFB8E4C0),
        Color(0xFFFDE68A), Color(0xFFBFE6F7),
        Color(0xFFE3CFF5)
    )
    val count = 11
    var previous: Offset? = null
    for (i in 0 until count) {
        val x = size.width * (0.03f + i * 0.94f / (count - 1))
        val sag = sin(i.toFloat() / (count - 1) * PI.toFloat() * 2f) *
            size.height * 0.014f
        val sway = sin(timeSec * 1.2f + i) * 2f
        val point = Offset(x + sway, size.height * 0.022f + sag)
        previous?.let {
            drawLine(
                color = Color(0xFF6B5B4A).copy(alpha = 0.5f),
                start = it, end = point, strokeWidth = 1.6f
            )
        }
        previous = point
        val eggW = size.width * 0.026f
        val eggH = eggW * 1.3f
        drawOval(
            color = colors[i % colors.size].copy(alpha = 0.95f),
            topLeft = point + Offset(-eggW / 2f, 2f),
            size = Size(eggW, eggH)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = eggW * 0.15f,
            center = point + Offset(0f, eggH * 0.45f)
        )
    }
}

private fun frac(value: Float): Float =
    value - kotlin.math.floor(value)
