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
import com.github.shaeusler15.wuselfang.core.WindowGlassLogic
import com.github.shaeusler15.wuselfang.core.WindowWeather
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Seasonal atmosphere overlay for every room variant
 * (v0.23.0, glass pane v0.24.0 after Simon found the
 * effect too digital and blunt and missed the pane):
 * weather and time of day outside a real glass window
 * with reflections, condensation, frost ferns and
 * raindrops on the glass, warm light spilling over the
 * sill, cute detailed birds in spring/summer, and
 * Christmas lights / Easter eggs in season. Soft,
 * layered and cozy instead of flat shapes; it follows
 * the background clock, so with animations or reduced
 * motion off the scene is a calm still picture.
 * Date logic: core/SeasonalAtmosphere.kt, glass state:
 * core/WindowGlass.kt.
 */

/** Window glass area in panorama image fractions. */
internal val PANORAMA_WINDOW = Rect(0.010f, 0.090f, 0.105f, 0.410f)

/**
 * Window glass of the winter-morning picture
 * (v0.25.0) in image fractions: the big window above
 * the sill where the Wusel sit (docs/ASSETS.md).
 */
internal val WINTER_MORNING_WINDOW =
    Rect(0.399f, 0.0f, 0.943f, 0.680f)

/**
 * Large integrated windows of the final event
 * panoramas (v0.25.1, Simon approved 2027-01-02):
 * Easter centre window; Christmas main window
 * (its smaller left window stays purely painted).
 */
internal val EASTER_WINDOW =
    Rect(0.397f, 0.052f, 0.612f, 0.452f)
internal val CHRISTMAS_WINDOW =
    Rect(0.335f, 0.046f, 0.502f, 0.442f)

internal fun DrawScope.drawSeasonalAtmosphere(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    windowRect: Rect?,
    /**
     * Painted picture window (winter morning): the
     * outside is already painted, so only weather
     * particles and the glass pane go over it instead
     * of repainting sky, hills and tree in cartoon
     * shapes over the picture.
     */
    paintedWindow: Boolean = false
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
        if (paintedWindow) {
            drawPaintedWindowAtmosphere(
                atmosphere, timeSec, windowRect
            )
            drawLightSpill(atmosphere, windowRect)
        } else {
            drawWindowScene(atmosphere, timeSec, windowRect)
            drawLightSpill(atmosphere, windowRect)
            drawWindowSillDecoration(
                atmosphere, timeSec, windowRect
            )
        }
    }
    when (atmosphere.holiday) {
        SeasonalHoliday.CHRISTMAS -> drawChristmasLights(timeSec)
        SeasonalHoliday.EASTER -> drawEasterGarland(timeSec)
        SeasonalHoliday.NONE -> Unit
    }
}

/**
 * Seasonal glass over a painted window: falling
 * snow/rain/fog, autumn leaves or spring petals and
 * the real glass pane (reflections, condensation,
 * frost, raindrops) - the painted village, Wusel on
 * the sill and the bird stay untouched underneath.
 */
private fun DrawScope.drawPaintedWindowAtmosphere(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    rect: Rect
) {
    clipRect(
        left = rect.left, top = rect.top,
        right = rect.right, bottom = rect.bottom
    ) {
        when (atmosphere.weather) {
            WindowWeather.RAIN -> drawRain(timeSec, rect)
            WindowWeather.SNOW -> drawSnow(timeSec, rect)
            WindowWeather.FOG -> drawFog(timeSec, rect)
            else -> Unit
        }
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
        drawPaintedWindowLife(atmosphere, timeSec, rect)
        drawGlassPane(atmosphere, timeSec, rect)
    }
}

/**
 * Life outside a painted/photo-like window, kept
 * deliberately photographic and subtle (Simon
 * 2027-01-02: real like the picture, not digital):
 * no cartoon scenery or birds are repainted over
 * the village. Only depth cues a real view has -
 * slow cloud-light drift, distant soft bird
 * silhouettes far away in spring/summer daytime,
 * warm window-light breathing at dusk/night and
 * a faint sun/moon glow - all low-alpha, blurred
 * by layered gradients, clipped to the glass.
 */
private fun DrawScope.drawPaintedWindowLife(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    rect: Rect
) {
    // Slow cloud light: broad soft bright/dim bands
    // drifting across the painted landscape.
    val drift = frac(timeSec * 0.011f)
    for (band in 0 until 2) {
        val cx = rect.left + rect.width *
            (frac(drift + band * 0.55f) * 1.5f - 0.25f)
        drawOval(
            brush = Brush.radialGradient(
                listOf(
                    Color.White.copy(alpha = 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, rect.top + rect.height * 0.30f),
                radius = rect.width * 0.55f
            ),
            topLeft = Offset(
                cx - rect.width * 0.55f,
                rect.top - rect.height * 0.25f
            ),
            size = Size(rect.width * 1.1f, rect.height * 1.1f)
        )
    }
    // Distant birds: tiny soft silhouettes with a
    // slow wingbeat, far enough to read as real
    // birds over the village, never cartoon figures.
    if (atmosphere.birds) {
        for (i in 0 until 3) {
            val progress = frac(i * 0.37f + timeSec * 0.016f)
            val cx = rect.left +
                (progress * 1.2f - 0.1f) * rect.width
            val cy = rect.top + rect.height *
                (0.16f + i * 0.07f) +
                sin(timeSec * 0.7f + i * 2f) *
                rect.height * 0.008f
            val wing = rect.width * (0.018f + i * 0.004f)
            val flap = sin(timeSec * 3.2f + i * 1.7f) *
                wing * 0.45f
            val ink = Color(0xFF4A4038).copy(alpha = 0.52f)
            drawLine(
                ink, Offset(cx - wing, cy + flap),
                Offset(cx, cy), strokeWidth = wing * 0.14f,
                cap = androidx.compose.ui.graphics
                    .StrokeCap.Round
            )
            drawLine(
                ink, Offset(cx, cy),
                Offset(cx + wing, cy + flap),
                strokeWidth = wing * 0.14f,
                cap = androidx.compose.ui.graphics
                    .StrokeCap.Round
            )
        }
    }
    // Village lights breathe very slightly after
    // dark; by day a faint warm sun glow instead.
    val glowAlpha = when (atmosphere.dayPart) {
        DayPart.NIGHT, DayPart.DUSK ->
            0.10f + 0.03f * sin(timeSec * 0.8f)
        DayPart.DAWN -> 0.12f
        DayPart.DAY -> 0.06f
    }
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.Transparent,
                Color(0xFFFFC98A).copy(alpha = glowAlpha)
            ),
            startY = rect.top + rect.height * 0.45f,
            endY = rect.bottom
        ),
        topLeft = rect.topLeft, size = rect.size
    )
    // Living village (v0.25.2, Simon missed movement
    // in the winter-morning window): chimney smoke
    // wisps rising and dissolving, warm windows
    // twinkling softly, and a slow mist band drifting
    // over the rooftops. All soft and photographic,
    // never cartoon shapes over the painting.
    for (chimney in 0 until 3) {
        val baseX = rect.left + rect.width *
            (0.24f + chimney * 0.27f)
        val baseY = rect.top + rect.height * 0.62f
        for (puff in 0 until 4) {
            val t = frac(timeSec * 0.045f + puff * 0.25f +
                chimney * 0.17f)
            val cx = baseX + sin(
                timeSec * 0.5f + puff * 1.4f + chimney
            ) * rect.width * 0.012f +
                t * rect.width * 0.05f
            val cy = baseY - t * rect.height * 0.30f
            val r = rect.width * (0.016f + t * 0.045f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color.White.copy(
                            alpha = 0.20f * (1f - t)
                        ),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy), radius = r
                ),
                radius = r, center = Offset(cx, cy)
            )
        }
    }
    // Twinkling village windows in the lower half.
    val lightAlpha = when (atmosphere.dayPart) {
        DayPart.NIGHT -> 0.85f
        DayPart.DUSK, DayPart.DAWN -> 0.65f
        DayPart.DAY -> 0.28f
    }
    for (i in 0 until 14) {
        val lx = rect.left + rect.width *
            (0.08f + frac(sin(i * 127.1f) * 311.7f) * 0.84f)
        val ly = rect.top + rect.height *
            (0.58f + frac(sin(i * 74.7f) * 197.3f) * 0.34f)
        val twinkle = 0.55f + 0.45f *
            sin(timeSec * (1.1f + i * 0.13f) + i * 2.1f)
        val r = rect.width * 0.006f + 1.2f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color(0xFFFFD9A0).copy(
                        alpha = lightAlpha * twinkle
                    ),
                    Color.Transparent
                ),
                center = Offset(lx, ly), radius = r * 4f
            ),
            radius = r * 4f, center = Offset(lx, ly)
        )
        drawCircle(
            color = Color(0xFFFFE9C4).copy(
                alpha = lightAlpha * twinkle
            ),
            radius = r, center = Offset(lx, ly)
        )
    }
    // Slow mist drifting over the village.
    val mistX = rect.left + rect.width *
        (frac(timeSec * 0.006f) * 1.6f - 0.3f)
    drawOval(
        brush = Brush.radialGradient(
            listOf(
                Color.White.copy(alpha = 0.13f),
                Color.Transparent
            ),
            center = Offset(
                mistX, rect.top + rect.height * 0.72f
            ),
            radius = rect.width * 0.55f
        ),
        topLeft = Offset(
            mistX - rect.width * 0.55f,
            rect.top + rect.height * 0.52f
        ),
        size = Size(rect.width * 1.1f, rect.height * 0.42f)
    )
    // Snow sparkles glinting in the winter light.
    if (atmosphere.season == Season.WINTER &&
        atmosphere.dayPart != DayPart.NIGHT
    ) {
        for (i in 0 until 18) {
            val sx = rect.left + rect.width *
                frac(sin(i * 91.3f) * 271.9f)
            val sy = rect.top + rect.height *
                (0.62f + frac(sin(i * 53.7f) * 173.1f) *
                    0.36f)
            val glint = kotlin.math.max(
                0f, sin(timeSec * 2.2f + i * 1.9f)
            )
            if (glint > 0.55f) {
                drawCircle(
                    color = Color.White.copy(
                        alpha = (glint - 0.55f) * 1.4f
                    ),
                    radius = rect.width * 0.004f + 1f,
                    center = Offset(sx, sy)
                )
            }
        }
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
        // Distant soft hills for depth, hazier than the
        // near ground.
        val farHill = Path().apply {
            moveTo(rect.left, rect.bottom)
            lineTo(rect.left, rect.bottom - rect.height * 0.34f)
            quadraticBezierTo(
                rect.left + rect.width * 0.35f,
                rect.bottom - rect.height * 0.46f,
                rect.center.x,
                rect.bottom - rect.height * 0.36f
            )
            quadraticBezierTo(
                rect.left + rect.width * 0.78f,
                rect.bottom - rect.height * 0.27f,
                rect.right,
                rect.bottom - rect.height * 0.38f
            )
            lineTo(rect.right, rect.bottom)
            close()
        }
        drawPath(
            farHill,
            color = ground.copy(alpha = 0.35f)
        )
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
        // Cute village in the same style as the room
        // (v0.25.2, Simon): tiny houses with warm
        // windows, a picket fence and flowers, so the
        // outside looks as lovely as the inside.
        drawCuteVillage(atmosphere, timeSec, rect)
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
                drawWindowSun(timeSec, rect)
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
        // The pane itself, over the outside scene:
        // reflections, condensation, frost, raindrops.
        drawGlassPane(atmosphere, timeSec, rect)
    }
    drawWindowFrame(atmosphere, rect)
}

/**
 * Tiny cute village outside the children's-room
 * window (v0.25.2): rounded houses in the room's
 * warm palette, glowing windows after dark, chimney
 * smoke, a picket fence and flower dots in spring
 * and summer. Same soft style as the room itself.
 */
private fun DrawScope.drawCuteVillage(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    rect: Rect
) {
    val groundY = rect.bottom - rect.height * 0.13f
    val houses = listOf(
        Triple(0.52f, 0.20f, Color(0xFFFFE3C2)),
        Triple(0.74f, 0.16f, Color(0xFFF7D9E3)),
        Triple(0.90f, 0.13f, Color(0xFFDCEFDC))
    )
    houses.forEachIndexed { index, (fx, fw, wall) ->
        val hx = rect.left + rect.width * fx
        val hw = rect.width * fw
        val hh = rect.height * (0.17f - index * 0.02f)
        val hy = groundY - hh
        // Chimney with a soft smoke curl.
        drawRect(
            color = Color(0xFFB08968),
            topLeft = Offset(hx + hw * 0.68f, hy - hh * 0.34f),
            size = Size(hw * 0.16f, hh * 0.40f)
        )
        for (puff in 0 until 3) {
            val t = frac(timeSec * 0.07f + puff * 0.33f +
                index * 0.21f)
            drawCircle(
                color = Color.White.copy(
                    alpha = 0.35f * (1f - t)
                ),
                radius = hw * (0.07f + t * 0.13f),
                center = Offset(
                    hx + hw * 0.76f + t * hw * 0.22f,
                    hy - hh * 0.40f - t * hh * 0.55f
                )
            )
        }
        // Rounded house body and roof.
        drawRoundRect(
            color = wall,
            topLeft = Offset(hx, hy),
            size = Size(hw, hh),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(hw * 0.10f, hw * 0.10f)
        )
        val roof = Path().apply {
            moveTo(hx - hw * 0.10f, hy + hh * 0.06f)
            quadraticBezierTo(
                hx + hw * 0.5f, hy - hh * 0.52f,
                hx + hw * 1.10f, hy + hh * 0.06f
            )
            close()
        }
        drawPath(
            roof,
            color = when (index) {
                0 -> Color(0xFFE07840)
                1 -> Color(0xFFC96F96)
                else -> Color(0xFF7FB069)
            }
        )
        if (atmosphere.season == Season.WINTER) {
            drawOval(
                color = Color.White.copy(alpha = 0.92f),
                topLeft = Offset(
                    hx + hw * 0.08f, hy - hh * 0.34f
                ),
                size = Size(hw * 0.84f, hh * 0.30f)
            )
        }
        // Door and glowing windows.
        drawRoundRect(
            color = Color(0xFF8A5A38),
            topLeft = Offset(
                hx + hw * 0.40f, hy + hh * 0.45f
            ),
            size = Size(hw * 0.22f, hh * 0.55f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(hw * 0.10f, hw * 0.10f)
        )
        val glow = when (atmosphere.dayPart) {
            DayPart.NIGHT -> 0.95f
            DayPart.DUSK, DayPart.DAWN -> 0.80f
            DayPart.DAY -> 0.35f
        }
        for (side in 0..1) {
            val wx = hx + hw * (0.12f + side * 0.62f)
            val wy = hy + hh * 0.30f
            val twinkle = 0.75f + 0.25f * sin(
                timeSec * 1.6f + index * 2f + side
            )
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        Color(0xFFFFD9A0).copy(
                            alpha = glow * twinkle * 0.7f
                        ),
                        Color.Transparent
                    ),
                    center = Offset(wx, wy),
                    radius = hw * 0.22f
                ),
                radius = hw * 0.22f,
                center = Offset(wx, wy)
            )
            drawRoundRect(
                color = Color(0xFFFFE9C4).copy(alpha = glow),
                topLeft = Offset(wx - hw * 0.07f, wy - hh * 0.11f),
                size = Size(hw * 0.14f, hh * 0.22f),
                cornerRadius = androidx.compose.ui.geometry
                    .CornerRadius(3f, 3f)
            )
        }
    }
    // Picket fence along the garden.
    val fenceY = rect.bottom - rect.height * 0.085f
    drawRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(rect.left, fenceY + rect.height * 0.018f),
        size = Size(rect.width, rect.height * 0.012f)
    )
    for (i in 0 until 16) {
        val fx = rect.left + rect.width * (0.02f + i * 0.062f)
        drawRoundRect(
            color = Color(0xFFE8CBA8),
            topLeft = Offset(fx, fenceY),
            size = Size(
                rect.width * 0.022f, rect.height * 0.055f
            ),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(3f, 3f)
        )
    }
    // Flowers and grass tufts in the warm seasons.
    if (atmosphere.season == Season.SPRING ||
        atmosphere.season == Season.SUMMER
    ) {
        val flowerColors = listOf(
            Color(0xFFE58BB1), Color(0xFFF2C14E),
            Color(0xFFFFFFFF), Color(0xFFFF8FA3)
        )
        for (i in 0 until 22) {
            val fx = rect.left + rect.width *
                frac(sin(i * 67.3f) * 191.7f)
            val fy = rect.bottom - rect.height *
                (0.02f + frac(sin(i * 41.9f) * 149.3f) * 0.07f)
            val sway = sin(timeSec * 1.8f + i) *
                rect.width * 0.004f
            drawLine(
                color = Color(0xFF5E9E5A),
                start = Offset(fx, fy + rect.height * 0.03f),
                end = Offset(fx + sway, fy),
                strokeWidth = 2f
            )
            drawCircle(
                color = flowerColors[i % flowerColors.size],
                radius = rect.width * 0.012f + 1.5f,
                center = Offset(fx + sway, fy)
            )
            drawCircle(
                color = Color(0xFFFFE9C4),
                radius = rect.width * 0.005f + 0.8f,
                center = Offset(fx + sway, fy)
            )
        }
    }
}

/**
 * The glass pane (v0.24.0): a slight blue-green tint,
 * two soft diagonal reflection bands that drift almost
 * imperceptibly, a bright specular streak, inner edge
 * shadow so the pane sits in the frame, fogged corners
 * with condensation droplets in the cold, frost ferns
 * in winter, and raindrops with runnels while it rains.
 * After dark the warm room mirrors in the glass.
 */
private fun DrawScope.drawGlassPane(
    atmosphere: SeasonalAtmosphere,
    timeSec: Float,
    rect: Rect
) {
    val glass = WindowGlassLogic.forAtmosphere(atmosphere)
    // Faint glass tint over everything outside.
    drawRect(
        color = Color(0xFFBFE3E8).copy(alpha = 0.10f),
        topLeft = rect.topLeft, size = rect.size
    )
    // Diagonal reflection bands, soft edges, slow drift.
    val drift = sin(timeSec * 0.05f) * rect.width * 0.03f
    val bandAlpha = 0.16f * glass.reflection
    for (band in 0 until 2) {
        val offsetX = rect.left + rect.width *
            (0.08f + band * 0.30f) + drift
        val bandW = rect.width * (0.20f - band * 0.07f)
        val path = Path().apply {
            moveTo(offsetX, rect.bottom)
            lineTo(offsetX + bandW, rect.bottom)
            lineTo(offsetX + bandW + rect.width * 0.42f, rect.top)
            lineTo(offsetX + rect.width * 0.42f, rect.top)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.horizontalGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = bandAlpha),
                    Color.Transparent
                ),
                startX = offsetX,
                endX = offsetX + bandW + rect.width * 0.42f
            )
        )
    }
    // Specular streak near the top-left corner.
    drawLine(
        color = Color.White.copy(
            alpha = 0.35f * glass.reflection
        ),
        start = Offset(
            rect.left + rect.width * 0.10f,
            rect.top + rect.height * 0.30f
        ),
        end = Offset(
            rect.left + rect.width * 0.34f,
            rect.top + rect.height * 0.06f
        ),
        strokeWidth = (rect.width * 0.018f).coerceAtLeast(1.5f),
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    // Warm room mirrored after dark: a soft lamp glow
    // and its little shade silhouette in the pane.
    if (glass.warmReflection) {
        val lamp = Offset(
            rect.left + rect.width * 0.78f,
            rect.top + rect.height * 0.62f
        )
        drawCircle(
            color = Color(0xFFFFC98A).copy(alpha = 0.20f),
            radius = rect.width * 0.30f, center = lamp
        )
        drawCircle(
            color = Color(0xFFFFE3B3).copy(alpha = 0.28f),
            radius = rect.width * 0.15f, center = lamp
        )
        val shade = Path().apply {
            moveTo(lamp.x - rect.width * 0.09f, lamp.y)
            lineTo(lamp.x + rect.width * 0.09f, lamp.y)
            lineTo(
                lamp.x + rect.width * 0.055f,
                lamp.y - rect.height * 0.09f
            )
            lineTo(
                lamp.x - rect.width * 0.055f,
                lamp.y - rect.height * 0.09f
            )
            close()
        }
        drawPath(
            shade,
            color = Color(0xFFFFF3D6).copy(alpha = 0.35f)
        )
    }
    if (glass.condensation > 0f) {
        drawCondensation(glass.condensation, rect)
    }
    if (glass.frost) {
        drawFrostFerns(rect)
    }
    if (glass.raindrops) {
        drawRaindropsOnGlass(timeSec, rect)
    }
    // Inner edge shadow: the pane sits deep in the frame.
    val edge = rect.width * 0.05f
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(
                Color(0xFF4A3826).copy(alpha = 0.22f),
                Color.Transparent
            ),
            startX = rect.left, endX = rect.left + edge
        ),
        topLeft = rect.topLeft, size = Size(edge, rect.height)
    )
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(
                Color.Transparent,
                Color(0xFF4A3826).copy(alpha = 0.22f)
            ),
            startX = rect.right - edge, endX = rect.right
        ),
        topLeft = Offset(rect.right - edge, rect.top),
        size = Size(edge, rect.height)
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color(0xFF4A3826).copy(alpha = 0.20f),
                Color.Transparent
            ),
            startY = rect.top, endY = rect.top + edge
        ),
        topLeft = rect.topLeft, size = Size(rect.width, edge)
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.Transparent,
                Color(0xFF4A3826).copy(alpha = 0.24f)
            ),
            startY = rect.bottom - edge, endY = rect.bottom
        ),
        topLeft = Offset(rect.left, rect.bottom - edge),
        size = Size(rect.width, edge)
    )
}

/** Fogged corners with tiny condensation droplets. */
private fun DrawScope.drawCondensation(
    amount: Float,
    rect: Rect
) {
    val corners = listOf(
        rect.topLeft, Offset(rect.right, rect.top),
        Offset(rect.left, rect.bottom),
        Offset(rect.right, rect.bottom)
    )
    for (corner in corners) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f * amount),
                    Color.Transparent
                ),
                center = corner,
                radius = rect.width * 0.55f
            ),
            radius = rect.width * 0.55f,
            center = corner
        )
    }
    // Droplets gather near the edges, each with a
    // bright top-left sparkle so it reads as water.
    for (i in 0 until 34) {
        val edgeBias = frac(sin(i * 91.7f) * 711.3f)
        val along = frac(sin(i * 149.3f) * 27183.1f)
        val nearLeft = i % 2 == 0
        val x = if (nearLeft) {
            rect.left + edgeBias * edgeBias * rect.width * 0.30f
        } else {
            rect.right - edgeBias * edgeBias * rect.width * 0.30f
        }
        val y = rect.top + along * rect.height
        val r = rect.width * (0.008f + (i % 3) * 0.005f) + 0.8f
        drawCircle(
            color = Color.White.copy(alpha = 0.35f * amount),
            radius = r, center = Offset(x, y)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.8f * amount),
            radius = r * 0.35f,
            center = Offset(x - r * 0.3f, y - r * 0.3f)
        )
    }
    // One clear wiped arc, as if a finger drew in the fog.
    drawArc(
        color = Color.White.copy(alpha = 0.10f * amount),
        startAngle = 200f, sweepAngle = 120f,
        useCenter = false,
        topLeft = Offset(
            rect.center.x - rect.width * 0.22f,
            rect.center.y - rect.height * 0.16f
        ),
        size = Size(rect.width * 0.44f, rect.height * 0.32f),
        style = Stroke(
            width = (rect.width * 0.05f).coerceAtLeast(3f),
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    )
}

/** Frost ferns creeping in from the lower corners. */
private fun DrawScope.drawFrostFerns(rect: Rect) {
    val color = Color.White.copy(alpha = 0.75f)
    val corners = listOf(
        Offset(rect.left, rect.bottom) to 1f,
        Offset(rect.right, rect.bottom) to -1f,
        Offset(rect.left, rect.top) to 1f
    )
    for ((corner, dirX) in corners) {
        val dirY = if (corner.y > rect.center.y) -1f else 1f
        for (stem in 0 until 5) {
            val angle = (0.25f + stem * 0.28f)
            val length = rect.width * (0.34f - stem * 0.035f)
            val end = Offset(
                corner.x + dirX * cos(angle) * length,
                corner.y + dirY * sin(angle) * length * 0.8f
            )
            drawLine(
                color = color, start = corner, end = end,
                strokeWidth = 1.4f,
                cap = androidx.compose.ui.graphics
                    .StrokeCap.Round
            )
            // Little side fronds along each stem.
            for (step in 1..4) {
                val t = step / 5f
                val base = Offset(
                    corner.x + (end.x - corner.x) * t,
                    corner.y + (end.y - corner.y) * t
                )
                val frond = length * 0.16f * (1f - t * 0.6f)
                for (side in -1..1 step 2) {
                    drawLine(
                        color = color.copy(alpha = 0.55f),
                        start = base,
                        end = Offset(
                            base.x + dirX * frond * 0.7f,
                            base.y + side * frond * 0.7f
                        ),
                        strokeWidth = 1f,
                        cap = androidx.compose.ui.graphics
                            .StrokeCap.Round
                    )
                }
            }
        }
    }
}

/** Raindrops on the pane, some running down in trails. */
private fun DrawScope.drawRaindropsOnGlass(
    timeSec: Float,
    rect: Rect
) {
    for (i in 0 until 30) {
        val seedX = frac(sin(i * 149.3f) * 27183.1f)
        val seedY = frac(sin(i * 83.9f) * 15431.7f)
        val x = rect.left + seedX * rect.width
        val y = rect.top + seedY * rect.height
        val r = rect.width * (0.012f + (i % 4) * 0.006f) + 1f
        // Soft shadow under the drop, bright sparkle on top.
        drawCircle(
            color = Color(0xFF5B7A8C).copy(alpha = 0.35f),
            radius = r, center = Offset(x + r * 0.25f, y + r * 0.35f)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.45f),
            radius = r, center = Offset(x, y)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.9f),
            radius = r * 0.32f,
            center = Offset(x - r * 0.3f, y - r * 0.35f)
        )
    }
    // A few drops run down, leaving a fading trail.
    for (i in 0 until 5) {
        val seedX = frac(sin(i * 211.3f) * 9182.7f)
        val run = frac(seedX * 3f + timeSec * 0.03f * (1 + i % 3))
        val x = rect.left + (0.12f + seedX * 0.76f) * rect.width
        val y = rect.top + run * rect.height * 0.92f
        val r = rect.width * 0.02f + 1.2f
        drawLine(
            color = Color.White.copy(alpha = 0.30f),
            start = Offset(x, y - rect.height * 0.14f),
            end = Offset(x, y),
            strokeWidth = r * 0.8f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.55f),
            radius = r, center = Offset(x, y)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.95f),
            radius = r * 0.32f,
            center = Offset(x - r * 0.3f, y - r * 0.35f)
        )
    }
}

/**
 * Frame with depth: outer drop shadow on the wall,
 * wooden frame with light top edge and dark inner
 * bevel, cross bars with highlight, and a sill with
 * its own shadow (snow piled on it in winter).
 */
private fun DrawScope.drawWindowFrame(
    atmosphere: SeasonalAtmosphere,
    rect: Rect
) {
    val frameW = (rect.width * 0.07f).coerceAtLeast(3f)
    // Drop shadow of the whole window on the wall.
    drawRoundRect(
        color = Color(0xFF5B4632).copy(alpha = 0.20f),
        topLeft = Offset(
            rect.left - frameW + rect.width * 0.02f,
            rect.top - frameW + rect.height * 0.025f
        ),
        size = Size(
            rect.width + frameW * 2f,
            rect.height + frameW * 2f
        ),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(frameW * 0.8f, frameW * 0.8f)
    )
    // Wooden frame.
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(rect.left - frameW, rect.top - frameW),
        size = Size(
            rect.width + frameW * 2f,
            rect.height + frameW * 2f
        ),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(frameW * 0.7f, frameW * 0.7f),
        style = Stroke(width = frameW)
    )
    // Light catching the top and left frame edges.
    drawLine(
        color = Color(0xFFE8CBA8).copy(alpha = 0.9f),
        start = Offset(rect.left - frameW, rect.top - frameW),
        end = Offset(rect.right + frameW, rect.top - frameW),
        strokeWidth = frameW * 0.35f
    )
    drawLine(
        color = Color(0xFFE8CBA8).copy(alpha = 0.6f),
        start = Offset(rect.left - frameW, rect.top - frameW),
        end = Offset(rect.left - frameW, rect.bottom + frameW),
        strokeWidth = frameW * 0.35f
    )
    // Cross bars with a highlight on one side.
    val barW = (rect.width * 0.045f).coerceAtLeast(2f)
    val bar = Color(0xFFB08968)
    drawRect(
        color = bar,
        topLeft = Offset(rect.center.x - barW / 2f, rect.top),
        size = Size(barW, rect.height)
    )
    drawRect(
        color = Color(0xFFE8CBA8).copy(alpha = 0.8f),
        topLeft = Offset(rect.center.x - barW / 2f, rect.top),
        size = Size(barW * 0.35f, rect.height)
    )
    drawRect(
        color = bar,
        topLeft = Offset(rect.left, rect.center.y - barW / 2f),
        size = Size(rect.width, barW)
    )
    drawRect(
        color = Color(0xFFE8CBA8).copy(alpha = 0.8f),
        topLeft = Offset(rect.left, rect.center.y - barW / 2f),
        size = Size(rect.width, barW * 0.35f)
    )
    // Little brass handle on the right bar.
    val handle = Offset(
        rect.center.x + barW * 1.1f, rect.center.y
    )
    drawCircle(
        color = Color(0xFF8A5A38), radius = barW * 0.55f,
        center = handle
    )
    drawLine(
        color = Color(0xFFC9A227),
        start = handle,
        end = handle + Offset(barW * 0.4f, barW * 1.5f),
        strokeWidth = barW * 0.45f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    // Sill: board, front edge, shadow below.
    val sillY = rect.bottom + frameW
    val sillH = (rect.height * 0.035f).coerceAtLeast(3f)
    drawRect(
        color = Color(0xFF5B4632).copy(alpha = 0.18f),
        topLeft = Offset(
            rect.left - frameW * 1.5f, sillY + sillH
        ),
        size = Size(rect.width + frameW * 3f, sillH * 0.9f)
    )
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(rect.left - frameW * 1.6f, sillY),
        size = Size(rect.width + frameW * 3.2f, sillH),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(sillH * 0.4f, sillH * 0.4f)
    )
    drawLine(
        color = Color(0xFFE8CBA8).copy(alpha = 0.9f),
        start = Offset(rect.left - frameW * 1.6f, sillY),
        end = Offset(rect.right + frameW * 1.6f, sillY),
        strokeWidth = sillH * 0.3f
    )
    // Snow piled on the sill in winter.
    if (WindowGlassLogic.forAtmosphere(atmosphere)
            .snowOnSill
    ) {
        for (i in 0 until 5) {
            val cx = rect.left + rect.width *
                (0.08f + i * 0.21f)
            drawOval(
                color = Color.White.copy(alpha = 0.95f),
                topLeft = Offset(
                    cx - rect.width * 0.13f,
                    sillY - sillH * 0.75f
                ),
                size = Size(rect.width * 0.26f, sillH * 1.1f)
            )
        }
    }
}

/**
 * Light spilling from the window into the room: a warm
 * trapezoid under the sill in the evening, cool daylight
 * by day, moonlight at night. Very soft, so cards and
 * text above stay readable.
 */
private fun DrawScope.drawLightSpill(
    atmosphere: SeasonalAtmosphere,
    rect: Rect
) {
    val (color, alpha) = when (atmosphere.dayPart) {
        DayPart.DAY -> Color(0xFFFFF3C4) to 0.16f
        DayPart.DAWN -> Color(0xFFFFD9B0) to 0.20f
        DayPart.DUSK -> Color(0xFFFFB27D) to 0.24f
        DayPart.NIGHT -> Color(0xFFB9CBE8) to 0.12f
    }
    val top = rect.bottom + rect.height * 0.04f
    val bottom = (rect.bottom + rect.height * 0.85f)
        .coerceAtMost(size.height)
    if (bottom <= top) return
    val spread = rect.width * 0.35f
    val path = Path().apply {
        moveTo(rect.left, top)
        lineTo(rect.right, top)
        lineTo(rect.right + spread, bottom)
        lineTo(rect.left - spread, bottom)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.verticalGradient(
            listOf(
                color.copy(alpha = alpha),
                Color.Transparent
            ),
            startY = top, endY = bottom
        )
    )
    // Bright pool right under the sill.
    drawOval(
        brush = Brush.radialGradient(
            listOf(
                color.copy(alpha = alpha * 1.2f),
                Color.Transparent
            ),
            center = Offset(rect.center.x, top),
            radius = rect.width * 0.75f
        ),
        topLeft = Offset(
            rect.center.x - rect.width * 0.75f,
            top - rect.height * 0.10f
        ),
        size = Size(rect.width * 1.5f, rect.height * 0.42f)
    )
}

private fun DrawScope.drawOutsideTree(
    atmosphere: SeasonalAtmosphere,
    rect: Rect
) {
    val trunkX = rect.left + rect.width * 0.24f
    val baseY = rect.bottom - rect.height * 0.10f
    val treeH = rect.height * 0.42f
    // Soft shadow the tree casts on the ground.
    drawOval(
        color = Color(0xFF3E5E3A).copy(alpha = 0.20f),
        topLeft = Offset(
            trunkX - rect.width * 0.05f,
            baseY - rect.height * 0.018f
        ),
        size = Size(rect.width * 0.34f, rect.height * 0.045f)
    )
    // Tapered trunk with a branch and bark shading.
    val trunk = Path().apply {
        moveTo(trunkX - rect.width * 0.022f, baseY)
        lineTo(
            trunkX - rect.width * 0.010f,
            baseY - treeH * 0.52f
        )
        lineTo(
            trunkX + rect.width * 0.010f,
            baseY - treeH * 0.52f
        )
        lineTo(trunkX + rect.width * 0.022f, baseY)
        close()
    }
    drawPath(trunk, color = Color(0xFF8A5A38))
    drawLine(
        color = Color(0xFF6E4527),
        start = Offset(trunkX, baseY - treeH * 0.34f),
        end = Offset(
            trunkX + rect.width * 0.10f,
            baseY - treeH * 0.58f
        ),
        strokeWidth = rect.width * 0.016f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round
    )
    val crown = when (atmosphere.season) {
        Season.SPRING -> Color(0xFFA8E063)
        Season.SUMMER -> Color(0xFF57A773)
        Season.AUTUMN -> Color(0xFFE07840)
        Season.WINTER -> Color(0xFFB9D2E4)
    }
    val crownDark = when (atmosphere.season) {
        Season.SPRING -> Color(0xFF7FB069)
        Season.SUMMER -> Color(0xFF3E7C4F)
        Season.AUTUMN -> Color(0xFFC65D3B)
        Season.WINTER -> Color(0xFF8FB3CC)
    }
    val crownCenter = Offset(trunkX, baseY - treeH * 0.72f)
    val r = rect.width * 0.17f
    // Layered foliage clusters: dark underlayer, main
    // crown, sunlit top - reads round instead of flat.
    val clusters = listOf(
        Triple(0f, 0.18f, 1.0f),
        Triple(-0.68f, 0.42f, 0.72f),
        Triple(0.68f, 0.42f, 0.72f),
        Triple(-0.38f, -0.30f, 0.78f),
        Triple(0.38f, -0.30f, 0.78f),
        Triple(0f, -0.52f, 0.72f)
    )
    for ((dx, dy, scale) in clusters) {
        drawCircle(
            crownDark.copy(alpha = 0.9f), r * scale,
            crownCenter + Offset(r * dx, r * dy + r * 0.10f)
        )
    }
    for ((dx, dy, scale) in clusters) {
        drawCircle(
            crown.copy(alpha = 0.95f), r * scale * 0.92f,
            crownCenter + Offset(r * dx, r * dy)
        )
    }
    // Sunlit sparkle on the upper-left foliage.
    drawCircle(
        Color.White.copy(alpha = 0.20f), r * 0.55f,
        crownCenter + Offset(-r * 0.35f, -r * 0.45f)
    )
    when (atmosphere.season) {
        Season.SPRING -> {
            // Blossom clusters with tiny darker hearts.
            for (i in 0 until 9) {
                val angle = i * 2.4f
                val center = crownCenter + Offset(
                    cos(angle) * r * 0.78f,
                    sin(angle) * r * 0.62f
                )
                drawCircle(
                    color = Color(0xFFFFC7D9),
                    radius = r * 0.15f, center = center
                )
                drawCircle(
                    color = Color(0xFFE58BB1),
                    radius = r * 0.06f, center = center
                )
            }
        }
        Season.SUMMER -> {
            // Little red apples hiding in the leaves.
            for (i in 0 until 6) {
                val angle = i * 1.9f + 0.6f
                val center = crownCenter + Offset(
                    cos(angle) * r * 0.72f,
                    sin(angle) * r * 0.58f
                )
                drawCircle(
                    color = Color(0xFFE63946),
                    radius = r * 0.10f, center = center
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.7f),
                    radius = r * 0.035f,
                    center = center - Offset(r * 0.03f, r * 0.03f)
                )
            }
        }
        Season.AUTUMN -> {
            // Golden leaf clusters among the orange.
            for (i in 0 until 8) {
                val angle = i * 2.1f
                drawCircle(
                    color = Color(0xFFF2C14E).copy(alpha = 0.85f),
                    radius = r * 0.16f,
                    center = crownCenter + Offset(
                        cos(angle) * r * 0.75f,
                        sin(angle) * r * 0.60f
                    )
                )
            }
        }
        Season.WINTER -> {
            // Snow caps resting on top of the crown.
            for ((dx, dy, scale) in clusters) {
                drawOval(
                    color = Color.White.copy(alpha = 0.95f),
                    topLeft = crownCenter + Offset(
                        r * dx - r * scale * 0.62f,
                        r * dy - r * scale * 0.92f
                    ),
                    size = Size(
                        r * scale * 1.24f, r * scale * 0.42f
                    )
                )
            }
        }
    }
}

private fun DrawScope.drawWindowSun(
    timeSec: Float,
    rect: Rect
) {
    val center = Offset(
        rect.left + rect.width * 0.74f,
        rect.top + rect.height * 0.20f
    )
    val r = rect.width * 0.13f
    // Slowly turning soft rays and a warm halo.
    for (i in 0 until 8) {
        val angle = timeSec * 0.05f + i * PI.toFloat() / 4f
        drawLine(
            color = Color(0xFFFFD93D).copy(alpha = 0.35f),
            start = center + Offset(
                cos(angle) * r * 1.25f, sin(angle) * r * 1.25f
            ),
            end = center + Offset(
                cos(angle) * r * 1.65f, sin(angle) * r * 1.65f
            ),
            strokeWidth = r * 0.16f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFFFFE9A3).copy(alpha = 0.55f),
                Color.Transparent
            ),
            center = center, radius = r * 2.4f
        ),
        radius = r * 2.4f, center = center
    )
    drawCircle(Color(0xFFFFD93D), r, center)
    drawCircle(
        Color(0xFFFFF3C4), r * 0.72f,
        center - Offset(r * 0.18f, r * 0.18f)
    )
}

private fun DrawScope.drawLowSun(rect: Rect) {
    val center = Offset(
        rect.left + rect.width * 0.70f,
        rect.bottom - rect.height * 0.30f
    )
    val r = rect.width * 0.15f
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFFFFB27D).copy(alpha = 0.55f),
                Color.Transparent
            ),
            center = center, radius = r * 2.6f
        ),
        radius = r * 2.6f, center = center
    )
    drawCircle(Color(0xFFFFB27D), r, center)
    drawCircle(
        Color(0xFFFFD9A8), r * 0.7f,
        center - Offset(r * 0.15f, r * 0.15f)
    )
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
    // Craters on the lit crescent.
    for ((dx, dy, scale) in listOf(
        Triple(-0.42f, -0.30f, 0.16f),
        Triple(-0.55f, 0.18f, 0.12f),
        Triple(-0.28f, 0.48f, 0.10f)
    )) {
        drawCircle(
            color = Color(0xFFE8D98A).copy(alpha = 0.8f),
            radius = r * scale,
            center = center + Offset(r * dx, r * dy)
        )
    }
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
        // Shaded underside first, bright lobes on top.
        drawOval(
            Color(0xFFA9BFD0).copy(alpha = alpha * 0.55f),
            Offset(cx - s * 1.4f, cy - s * 0.18f),
            Size(s * 2.8f, s * 0.8f)
        )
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
    // One bird sitting on the sill, gently bobbing,
    // with a soft shadow and tiny feet on the wood.
    val bob = sin(timeSec * 2.2f) * rect.height * 0.006f
    drawOval(
        color = Color(0xFF5B4632).copy(alpha = 0.20f),
        topLeft = Offset(
            rect.left + rect.width * 0.72f,
            rect.bottom - rect.height * 0.012f
        ),
        size = Size(rect.width * 0.17f, rect.height * 0.018f)
    )
    for (foot in -1..1 step 2) {
        drawLine(
            color = Color(0xFFF29B38),
            start = Offset(
                rect.left + rect.width * 0.80f +
                    foot * rect.width * 0.022f,
                rect.bottom - rect.height * 0.018f + bob
            ),
            end = Offset(
                rect.left + rect.width * 0.80f +
                    foot * rect.width * 0.030f,
                rect.bottom - rect.height * 0.002f
            ),
            strokeWidth = rect.width * 0.008f + 1f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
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
    // Wing feather arcs.
    for (feather in 0 until 3) {
        drawArc(
            color = Color.White.copy(alpha = 0.35f),
            startAngle = 15f, sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(
                center.x - size * (0.38f - feather * 0.10f),
                wingY - size * (0.20f - feather * 0.05f)
            ),
            size = Size(
                size * (0.72f - feather * 0.14f),
                size * 0.40f
            ),
            style = Stroke(width = size * 0.045f)
        )
    }
    // Head, eye, cheek and beak.
    val head = center + Offset(size * 0.55f, -size * 0.42f)
    // Two little crest feathers.
    for (crest in 0 until 2) {
        drawLine(
            color = color,
            start = head + Offset(
                -size * 0.08f + crest * size * 0.16f,
                -size * 0.36f
            ),
            end = head + Offset(
                -size * 0.20f + crest * size * 0.20f,
                -size * 0.62f
            ),
            strokeWidth = size * 0.09f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
    }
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
        Color.White, size * 0.035f,
        head + Offset(size * 0.21f, -size * 0.12f)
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
