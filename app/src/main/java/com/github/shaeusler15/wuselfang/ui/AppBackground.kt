package com.github.shaeusler15.wuselfang.ui

import android.graphics.BitmapFactory
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import com.github.shaeusler15.wuselfang.core.BackgroundSettings
import com.github.shaeusler15.wuselfang.core.BackgroundTheme
import com.github.shaeusler15.wuselfang.core.RoomKind
import com.github.shaeusler15.wuselfang.core.RoomAssetCamera
import com.github.shaeusler15.wuselfang.core.RoomParallax
import com.github.shaeusler15.wuselfang.core.SeasonalAtmosphere
import com.github.shaeusler15.wuselfang.core.SeasonalAtmosphereLogic
import androidx.compose.ui.geometry.Rect
import java.util.Calendar
import com.github.shaeusler15.wuselfang.R
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animierte Hintergründe statt Creme (v0.7.5, alle vier
 * wählbar): per Canvas gezeichnet (Räume seit v0.17.0
 * als freigegebenes Kinderzimmer-Bild, docs/ASSETS.md) –
 * Farbverlauf-Himmel, Sonne/Mond, Silhouetten (Hügel,
 * Berge, Dünen), langsam driftende Wolken, dezent
 * Vögel/Sterne. Ruhig und hell, damit Karten, Kopfzeile
 * und Text klar lesbar bleiben.
 *
 * Animation nur im Vordergrund (Frame-Schleife, ~20 fps
 * gedrosselt), abschaltbar in den Einstellungen und
 * respektiert die System-Animationsskala (0 = aus).
 * Im Spiel ([reduced]) steht das Bild still und liegt
 * unter einem hellen Schleier – Arena bleibt Fokus.
 */
@Composable
fun AppBackground(
    settings: BackgroundSettings,
    reduced: Boolean,
    modifier: Modifier = Modifier,
    /** Raum beim Räume-Hintergrund (v0.14.0). */
    room: RoomKind = RoomKind.STAGE,
    /**
     * Kontinuierliche Inhalts-Position im Kinderzimmer
     * 0..3 (v0.16.1): Kuschel-, Ankleide-, Regal- und
     * Spielecke desselben Raums nebeneinander, gleiche
     * Wand/Boden/Girlande. Der Hintergrund folgt mit
     * Parallax nur 75 % dieser Strecke (v0.17.0,
     * [RoomParallax]). Null = fester Bereich.
     */
    roomPosition: Float? = null
) {
    val context = LocalContext.current
    val systemScale = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        )
    }
    var timeSec by remember { mutableFloatStateOf(0f) }
    // Seasonal window atmosphere (v0.23.0): simulated
    // from the local date/time, no internet needed.
    val atmosphere = remember { currentSeasonalAtmosphere() }
    val animate = settings.animated && !reduced &&
        systemScale > 0f && !LocalReducedMotion.current
    LaunchedEffect(animate) {
        if (!animate) return@LaunchedEffect
        var startMs = -1L
        var lastMs = 0L
        while (true) {
            withFrameMillis { frameMs ->
                if (startMs < 0L) startMs = frameMs
                if (frameMs - lastMs >= 50L) {
                    lastMs = frameMs
                    timeSec = (frameMs - startMs) / 1000f *
                        systemScale.coerceIn(0.2f, 2f)
                }
            }
        }
    }
    if (settings.theme == BackgroundTheme.ROOMS) {
        // Kinderzimmer-Panorama (v0.17.0, Simons
        // freigegebenes Bild): Blick aus oberer Raumecke
        // schräg nach unten, EIN Raum mit vier Bereichen
        // links nach rechts – Bett/Fenster (Home),
        // Schrank/Spiegel (Wusel), Bücherregal (Album),
        // Spielkonsole/Zahnräder (Optionen). Tabs fahren
        // als Kamera-Schwenk durchs Panorama (Ausschnitt
        // je Bereich, Parallax-Fortschritt 75 %, siehe
        // RoomAssetCamera). Canvas bleibt nur Fallback,
        // falls das Asset technisch nicht lädt.
        val position = roomPosition
            ?: RoomKind.entries.indexOf(room).toFloat()
        val bitmap = rememberRoomBitmap()
        Canvas(modifier = modifier) {
            val veil = if (reduced) 0.55f else 0.05f
            if (bitmap != null) {
                drawRoomAsset(bitmap, position, veil, atmosphere, timeSec)
            } else {
                RoomKind.entries.forEachIndexed { index, kind ->
                    val offset = RoomParallax.roomOffsetPx(
                        index, position, size.width
                    )
                    if (kotlin.math.abs(offset) < size.width) {
                        translate(left = offset) {
                            drawRoom(kind, timeSec, veil)
                        }
                    }
                }
                // Canvas fallback window (cozy corner).
                val offset = RoomParallax.roomOffsetPx(
                    0, position, size.width
                )
                drawSeasonalAtmosphere(
                    atmosphere, timeSec,
                    Rect(
                        offset + size.width * 0.065f,
                        size.height * 0.135f,
                        offset + size.width * 0.375f,
                        size.height * 0.445f
                    )
                )
            }
        }
        return
    }
    Canvas(modifier = modifier) {
        drawBackgroundTheme(
            theme = settings.theme,
            timeSec = timeSec,
            veilAlpha = if (reduced) 0.52f else 0.12f,
            silhouetteAlpha = if (reduced) 0.45f else 1f
        )
    }
}

/** Panorama-Asset einmalig laden (2048x973 WebP). */
@Composable
private fun rememberRoomBitmap(): ImageBitmap? {
    val context = LocalContext.current
    return remember {
        try {
            BitmapFactory.decodeResource(
                context.resources, R.drawable.kinderzimmer
            )?.asImageBitmap()
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Kinderzimmer-Bild als Hintergrund: Ausschnitt folgt
 * der Tab-Position (Parallax-Schwenk), heller Schleier
 * für Text-Lesbarkeit unter transparenten Karten.
 */
private fun DrawScope.drawRoomAsset(
    bitmap: ImageBitmap,
    pagePosition: Float,
    veilAlpha: Float,
    atmosphere: SeasonalAtmosphere? = null,
    timeSec: Float = 0f
) {
    if (size.width <= 0f || size.height <= 0f) return
    val crop = RoomAssetCamera.cropForPage(
        pagePosition = pagePosition,
        viewportAspect = size.width / size.height,
        imageAspect = bitmap.width.toFloat() / bitmap.height
    )
    drawImage(
        image = bitmap,
        srcOffset = IntOffset(
            (crop.left * bitmap.width).toInt(),
            (crop.top * bitmap.height).toInt()
        ),
        srcSize = IntSize(
            (crop.width * bitmap.width).toInt().coerceAtLeast(1),
            (crop.height * bitmap.height).toInt().coerceAtLeast(1)
        ),
        dstSize = IntSize(
            size.width.toInt().coerceAtLeast(1),
            size.height.toInt().coerceAtLeast(1)
        )
    )
    if (atmosphere != null) {
        // Map the panorama window glass into screen space
        // through the same crop, so weather/birds/decor
        // sit exactly in the window while panning.
        val windowRect = Rect(
            left = (PANORAMA_WINDOW.left - crop.left) /
                crop.width * size.width,
            top = (PANORAMA_WINDOW.top - crop.top) /
                crop.height * size.height,
            right = (PANORAMA_WINDOW.right - crop.left) /
                crop.width * size.width,
            bottom = (PANORAMA_WINDOW.bottom - crop.top) /
                crop.height * size.height
        )
        drawSeasonalAtmosphere(atmosphere, timeSec, windowRect)
    }
    if (veilAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF9EC).copy(alpha = veilAlpha),
            size = size
        )
    }
}

/** Current local date/time as seasonal atmosphere. */
private fun currentSeasonalAtmosphere(): SeasonalAtmosphere {
    val now = Calendar.getInstance()
    return SeasonalAtmosphereLogic.forDateTime(
        year = now.get(Calendar.YEAR),
        month = now.get(Calendar.MONTH) + 1,
        day = now.get(Calendar.DAY_OF_MONTH),
        hour = now.get(Calendar.HOUR_OF_DAY)
    )
}

/** Kleine Vorschau eines Themas für die Auswahl-Chips. */
@Composable
fun BackgroundPreview(
    theme: BackgroundTheme,
    modifier: Modifier = Modifier
) {
    val bitmap = if (theme == BackgroundTheme.ROOMS) {
        rememberRoomBitmap()
    } else {
        null
    }
    Canvas(modifier = modifier) {
        if (theme == BackgroundTheme.ROOMS) {
            if (bitmap != null) {
                drawRoomAsset(
                    bitmap, pagePosition = 0f, veilAlpha = 0f,
                    atmosphere = currentSeasonalAtmosphere(),
                    timeSec = 14f
                )
            } else {
                drawRoom(RoomKind.STAGE, timeSec = 14f, veilAlpha = 0f)
            }
        } else {
            drawBackgroundTheme(
                theme = theme,
                timeSec = 14f,
                veilAlpha = 0.04f,
                silhouetteAlpha = 1f
            )
        }
    }
}

private fun DrawScope.drawBackgroundTheme(
    theme: BackgroundTheme,
    timeSec: Float,
    veilAlpha: Float,
    silhouetteAlpha: Float
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    when (theme) {
        BackgroundTheme.SUNSET -> {
            sky(
                listOf(
                    Color(0xFFFFE7C7), Color(0xFFFFCDB4),
                    Color(0xFFF6B8C1)
                )
            )
            sun(
                center = Offset(w * 0.72f, h * 0.60f),
                radius = minOf(w, h) * 0.13f,
                color = Color(0xFFFFB84D)
            )
            clouds(timeSec, alpha = 0.55f)
            birds(timeSec, Color(0xFF6D597A))
            hillLayer(0.78f, 0.045f, Color(0xFFB56576), 0.4f, silhouetteAlpha)
            hillLayer(0.88f, 0.035f, Color(0xFF6D597A), 2.1f, silhouetteAlpha)
        }
        BackgroundTheme.MOUNTAINS -> {
            sky(
                listOf(
                    Color(0xFFCFE7FF), Color(0xFFEFF6FF),
                    Color(0xFFFFF3D6)
                )
            )
            moon(Offset(w * 0.82f, h * 0.14f), minOf(w, h) * 0.055f)
            stars(timeSec)
            clouds(timeSec, alpha = 0.7f)
            mountainLayer(0.72f, Color(0xFF7FA8C9), 0, silhouetteAlpha)
            mountainLayer(0.86f, Color(0xFF4E7CA1), 3, silhouetteAlpha)
            pines(silhouetteAlpha)
        }
        BackgroundTheme.DESERT -> {
            sky(
                listOf(
                    Color(0xFFFFF3D6), Color(0xFFFFE3B3),
                    Color(0xFFFFD9A0)
                )
            )
            sun(
                center = Offset(w * 0.20f, h * 0.16f),
                radius = minOf(w, h) * 0.09f,
                color = Color(0xFFFFC94D)
            )
            clouds(timeSec, alpha = 0.5f)
            birds(timeSec, Color(0xFF9C6644))
            hillLayer(0.76f, 0.06f, Color(0xFFEFC27F), 1.2f, silhouetteAlpha)
            hillLayer(0.88f, 0.045f, Color(0xFFE0A458), 3.4f, silhouetteAlpha)
            cactus(Offset(w * 0.12f, h * 0.94f), h * 0.13f, silhouetteAlpha)
            cactus(Offset(w * 0.90f, h * 0.97f), h * 0.10f, silhouetteAlpha)
        }
        BackgroundTheme.ROOMS -> drawRoom(
            RoomKind.STAGE, timeSec, veilAlpha
        )
        BackgroundTheme.MEADOW -> {
            sky(
                listOf(
                    Color(0xFFFFF9EC), Color(0xFFF2F9E4),
                    Color(0xFFE3F4DC)
                )
            )
            sun(
                center = Offset(w * 0.84f, h * 0.13f),
                radius = minOf(w, h) * 0.08f,
                color = Color(0xFFFFD93D)
            )
            clouds(timeSec, alpha = 0.8f)
            birds(timeSec, Color(0xFF57A773))
            hillLayer(0.78f, 0.04f, Color(0xFFB8E4C0), 0.9f, silhouetteAlpha)
            hillLayer(0.89f, 0.03f, Color(0xFF7FC98F), 2.8f, silhouetteAlpha)
            flowers(silhouetteAlpha)
        }
    }
    // Heller Schleier für Lesbarkeit (im Spiel stärker).
    if (veilAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF9EC).copy(alpha = veilAlpha),
            size = size
        )
    }
}

private fun DrawScope.sky(colors: List<Color>) {
    drawRect(
        brush = Brush.verticalGradient(
            colors = colors,
            startY = 0f,
            endY = size.height
        ),
        size = size
    )
}

private fun DrawScope.sun(center: Offset, radius: Float, color: Color) {
    drawCircle(
        color = color.copy(alpha = 0.22f),
        radius = radius * 1.9f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = 0.35f),
        radius = radius * 1.35f,
        center = center
    )
    drawCircle(color = color, radius = radius, center = center)
}

private fun DrawScope.moon(center: Offset, radius: Float) {
    drawCircle(
        color = Color(0xFFFFF3B0).copy(alpha = 0.35f),
        radius = radius * 1.7f,
        center = center
    )
    drawCircle(
        color = Color(0xFFFFEFA3), radius = radius, center = center
    )
    drawCircle(
        color = Color(0xFFCFE7FF),
        radius = radius * 0.82f,
        center = center + Offset(radius * 0.55f, -radius * 0.25f)
    )
}

/** Langsam driftende Wolken (deterministisch platziert). */
private fun DrawScope.clouds(timeSec: Float, alpha: Float) {
    val w = size.width
    val h = size.height
    val seeds = listOf(
        Triple(0.12f, 0.10f, 1.0f),
        Triple(0.55f, 0.06f, 0.7f),
        Triple(0.85f, 0.20f, 0.85f),
        Triple(0.35f, 0.26f, 0.55f)
    )
    for ((index, seed) in seeds.withIndex()) {
        val drift = (seed.first + timeSec * 0.004f * (index + 1)) % 1.3f
        val cx = (drift - 0.15f) * w
        val cy = seed.second * h
        val s = minOf(w, h) * 0.09f * seed.third
        val color = Color.White.copy(alpha = alpha)
        drawOval(
            color = color,
            topLeft = Offset(cx - s * 1.5f, cy - s * 0.45f),
            size = Size(s * 3f, s * 0.9f)
        )
        drawOval(
            color = color,
            topLeft = Offset(cx - s * 0.8f, cy - s * 0.85f),
            size = Size(s * 1.7f, s * 1.1f)
        )
        drawOval(
            color = color,
            topLeft = Offset(cx + s * 0.1f, cy - s * 0.7f),
            size = Size(s * 1.5f, s * 1.0f)
        )
    }
}

/** Dezente Vögel: kleine Bögen, ziehen langsam durchs Bild. */
private fun DrawScope.birds(timeSec: Float, color: Color) {
    val w = size.width
    val h = size.height
    for (i in 0 until 4) {
        val progress = (i * 0.27f + timeSec * 0.008f) % 1.25f
        val cx = (progress - 0.12f) * w
        val cy = h * (0.14f + i * 0.05f) +
            sin(timeSec * 1.4f + i * 1.7f) * h * 0.006f
        val s = minOf(w, h) * 0.018f
        val flap = sin(timeSec * 6f + i * 2f) * s * 0.45f
        val path = Path().apply {
            moveTo(cx - s, cy + flap)
            quadraticBezierTo(cx - s * 0.4f, cy - s * 0.7f, cx, cy)
            quadraticBezierTo(cx + s * 0.4f, cy - s * 0.7f, cx + s, cy + flap)
        }
        drawPath(
            path = path,
            color = color.copy(alpha = 0.55f),
            style = Stroke(width = s * 0.22f)
        )
    }
}

/** Subtil funkelnde Sterne im oberen Bereich (Berge). */
private fun DrawScope.stars(timeSec: Float) {
    val w = size.width
    val h = size.height
    for (i in 0 until 26) {
        val x = frac(sin(i * 127.1f) * 43758.5f) * w
        val y = frac(sin(i * 311.7f) * 12543.2f) * h * 0.38f
        val twinkle = 0.35f +
            0.3f * (0.5f + 0.5f * sin(timeSec * 1.6f + i * 1.3f))
        drawCircle(
            color = Color.White.copy(alpha = twinkle),
            radius = minOf(w, h) * 0.004f + 1f,
            center = Offset(x, y)
        )
    }
}

private fun frac(value: Float): Float = value - kotlin.math.floor(value)

/** Sanfte Hügel-/Dünen-Silhouette am unteren Rand. */
private fun DrawScope.hillLayer(
    baseFraction: Float,
    ampFraction: Float,
    color: Color,
    phase: Float,
    alpha: Float
) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(0f, h)
        val steps = 24
        for (i in 0..steps) {
            val x = w * i / steps
            val y = h * baseFraction +
                sin(i.toFloat() / steps * PI.toFloat() * 2f + phase) *
                h * ampFraction
            if (i == 0) lineTo(x, y) else lineTo(x, y)
        }
        lineTo(w, h)
        close()
    }
    drawPath(path = path, color = color.copy(alpha = alpha))
}

/** Berg-Silhouette mit Schneekappen. */
private fun DrawScope.mountainLayer(
    baseFraction: Float,
    color: Color,
    seed: Int,
    alpha: Float
) {
    val w = size.width
    val h = size.height
    val peaks = 5
    val path = Path().apply {
        moveTo(0f, h)
        lineTo(0f, h * (baseFraction + 0.06f))
        for (i in 0 until peaks) {
            val peakX = w * (i + 0.5f) / peaks
            val peakY = h * (baseFraction -
                0.10f - 0.05f * frac(sin((i + seed) * 57.3f) * 913.7f))
            val valleyX = w * (i + 1f) / peaks
            lineTo(peakX, peakY)
            lineTo(valleyX, h * (baseFraction + 0.05f))
        }
        lineTo(w, h)
        close()
    }
    drawPath(path = path, color = color.copy(alpha = alpha))
    // Schneekappen auf den Spitzen.
    for (i in 0 until peaks) {
        val peakX = w * (i + 0.5f) / peaks
        val peakY = h * (baseFraction -
            0.10f - 0.05f * frac(sin((i + seed) * 57.3f) * 913.7f))
        val capW = w / peaks * 0.16f
        val capH = h * 0.035f
        val cap = Path().apply {
            moveTo(peakX - capW, peakY + capH)
            lineTo(peakX, peakY)
            lineTo(peakX + capW, peakY + capH)
            lineTo(peakX + capW * 0.4f, peakY + capH * 0.7f)
            lineTo(peakX, peakY + capH * 1.05f)
            lineTo(peakX - capW * 0.4f, peakY + capH * 0.7f)
            close()
        }
        drawPath(
            path = cap,
            color = Color.White.copy(alpha = 0.9f * alpha)
        )
    }
}

/** Kleine Tannen-Silhouetten unten (Berge). */
private fun DrawScope.pines(alpha: Float) {
    val w = size.width
    val h = size.height
    val color = Color(0xFF2E5E4E).copy(alpha = alpha)
    for (i in 0 until 7) {
        val x = w * (0.04f + i * 0.15f)
        val treeH = h * (0.05f + 0.02f * frac(sin(i * 91.7f) * 711.3f))
        val baseY = h * 0.995f
        for (tier in 0 until 3) {
            val tierW = treeH * (0.55f - tier * 0.13f)
            val tierY = baseY - treeH * (0.35f + tier * 0.3f)
            val path = Path().apply {
                moveTo(x - tierW / 2f, tierY)
                lineTo(x, tierY - treeH * 0.42f)
                lineTo(x + tierW / 2f, tierY)
                close()
            }
            drawPath(path = path, color = color)
        }
    }
}

/** Kaktus-Silhouette (Wüste). */
private fun DrawScope.cactus(
    base: Offset,
    height: Float,
    alpha: Float
) {
    val color = Color(0xFF3E7C4F).copy(alpha = alpha)
    val trunkW = height * 0.16f
    drawRoundRect(
        color = color,
        topLeft = Offset(base.x - trunkW / 2f, base.y - height),
        size = Size(trunkW, height),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
            trunkW / 2f, trunkW / 2f
        )
    )
    // Arme links und rechts.
    val armW = height * 0.11f
    drawRoundRect(
        color = color,
        topLeft = Offset(
            base.x - trunkW / 2f - armW * 1.5f,
            base.y - height * 0.72f
        ),
        size = Size(armW, height * 0.34f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
            armW / 2f, armW / 2f
        )
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(
            base.x - trunkW / 2f - armW * 1.5f,
            base.y - height * 0.48f
        ),
        size = Size(armW * 1.6f, armW),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
            armW / 2f, armW / 2f
        )
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(
            base.x + trunkW / 2f + armW * 0.5f,
            base.y - height * 0.82f
        ),
        size = Size(armW, height * 0.36f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
            armW / 2f, armW / 2f
        )
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(
            base.x + trunkW / 2f - armW * 0.1f,
            base.y - height * 0.56f
        ),
        size = Size(armW * 1.6f, armW),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
            armW / 2f, armW / 2f
        )
    )
}

/** Blumenpunkte auf der Wiese. */
private fun DrawScope.flowers(alpha: Float) {
    val w = size.width
    val h = size.height
    val colors = listOf(
        Color(0xFFFF8FA3), Color(0xFFFFD93D), Color.White,
        Color(0xFFC39BD3)
    )
    for (i in 0 until 34) {
        val x = frac(sin(i * 149.3f) * 27183.1f) * w
        val y = h * (0.90f + frac(sin(i * 83.9f) * 15431.7f) * 0.09f)
        drawCircle(
            color = colors[i % colors.size].copy(alpha = 0.85f * alpha),
            radius = minOf(w, h) * 0.006f + 1.5f,
            center = Offset(x, y)
        )
    }
}

// ---------- Räume (v0.14.0) ----------

/**
 * EIN gemütliches Kinderzimmer (v0.16.1, Simon war mit den
 * getrennten Räumen total unzufrieden): gleiche Wandfarbe,
 * gleicher Holzboden, gleiches Fensterlicht und eine
 * durchgehende Girlande über alle vier Bereiche – man
 * wischt durch denselben Raum, nicht durch ein Haus.
 * Home = Kuschel-Ecke (Fenster, Bett, Teppich, Lampe,
 * Spielsachen), Wusel = Ankleide-/Spiegel-Ecke,
 * Album = Sammel-/Bücherregal-Ecke, Optionen =
 * Schaltzentrale als Spielecke im selben Zimmer.
 * Keine Bühne, keine Türbögen, keine getrennten Räume.
 * Wände bleiben hell genug für dunkle Tinte auf leicht
 * transparenten Karten; Möbel sitzen an Rändern/unten.
 */
private fun DrawScope.drawRoom(
    room: RoomKind,
    timeSec: Float,
    veilAlpha: Float
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    // Gleiche warme Wand in jedem Bereich.
    sky(listOf(Color(0xFFFDF0DC), Color(0xFFF7DFC2)))
    // Tapeten-Sterne, in jedem Bereich gleiches Muster.
    for (i in 0 until 36) {
        val x = frac(sin(i * 149.3f) * 27183.1f) * w
        val y = frac(sin(i * 83.9f) * 15431.7f) * h * 0.68f
        drawCircle(
            color = Color(0xFFF2C14E).copy(alpha = 0.22f),
            radius = minOf(w, h) * 0.007f + 1.5f,
            center = Offset(x, y)
        )
    }
    // Fensterlicht von links oben, überall gleich.
    drawRect(
        brush = Brush.linearGradient(
            listOf(
                Color(0xFFFFF3C4).copy(alpha = 0.35f),
                Color.Transparent
            ),
            start = Offset(0f, 0f),
            end = Offset(w * 0.9f, h * 0.8f)
        ),
        size = size
    )
    when (room) {
        RoomKind.STAGE -> drawCozyCorner(timeSec)
        RoomKind.DRESSING -> drawDressingCorner(timeSec)
        RoomKind.COLLECTION -> drawShelfCorner(timeSec)
        RoomKind.WORKSHOP -> drawPlayControlCorner(timeSec)
    }
    drawWoodFloor()
    drawGarland(timeSec)
    if (veilAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF9EC).copy(alpha = veilAlpha),
            size = size
        )
    }
}

/** Girlande oben, läuft über alle Bereiche weiter. */
private fun DrawScope.drawGarland(timeSec: Float) {
    val w = size.width
    val h = size.height
    val colors = listOf(
        Color(0xFFE07840), Color(0xFF7FB069),
        Color(0xFFF2C14E), Color(0xFF6BA8C9),
        Color(0xFFE58BB1)
    )
    for (i in 0 until 10) {
        val x = w * (0.03f + i * 0.105f)
        val sag = sin(i / 9f * PI.toFloat()) * h * 0.018f
        val sway = sin(timeSec * 1.4f + i) * 2f
        val flag = Path().apply {
            moveTo(x, h * 0.02f + sag)
            lineTo(x + w * 0.07f, h * 0.02f + sag)
            lineTo(x + w * 0.035f + sway, h * 0.075f + sag)
            close()
        }
        drawPath(flag, color = colors[i % colors.size]
            .copy(alpha = 0.85f))
    }
}

/** Holzboden unten mit Dielen + Fußleiste (ein Raum). */
private fun DrawScope.drawWoodFloor() {
    val w = size.width
    val h = size.height
    val floorTop = h * 0.80f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFD9A066), Color(0xFFB97F4C)),
            startY = floorTop, endY = h
        ),
        topLeft = Offset(0f, floorTop),
        size = Size(w, h - floorTop)
    )
    drawRect(
        color = Color(0xFF9C6B3F),
        topLeft = Offset(0f, floorTop - h * 0.012f),
        size = Size(w, h * 0.012f)
    )
    for (i in 1..5) {
        val x = w * i / 6f
        drawLine(
            color = Color(0xFF9C6B3F).copy(alpha = 0.4f),
            start = Offset(x, floorTop),
            end = Offset(x - w * 0.04f, h),
            strokeWidth = 2f
        )
    }
}

/** Runder Teppich auf dem Boden. */
private fun DrawScope.drawRug(color: Color) {
    val w = size.width
    val h = size.height
    drawOval(
        color = color.copy(alpha = 0.75f),
        topLeft = Offset(w * 0.16f, h * 0.835f),
        size = Size(w * 0.68f, h * 0.125f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.26f, h * 0.855f),
        size = Size(w * 0.48f, h * 0.085f)
    )
}

/** Bilderrahmen an der Wand. */
private fun DrawScope.drawPicture(
    x: Float, y: Float, pw: Float, ph: Float, inner: Color
) {
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(x, y),
        size = Size(pw, ph),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(6f, 6f)
    )
    drawRect(
        color = inner,
        topLeft = Offset(x + pw * 0.08f, y + ph * 0.08f),
        size = Size(pw * 0.84f, ph * 0.84f)
    )
    drawCircle(
        color = Color(0xFFF2C14E),
        radius = pw * 0.14f,
        center = Offset(x + pw * 0.32f, y + ph * 0.34f)
    )
    val hill = Path().apply {
        moveTo(x + pw * 0.08f, y + ph * 0.92f)
        quadraticBezierTo(
            x + pw * 0.45f, y + ph * 0.45f,
            x + pw * 0.92f, y + ph * 0.92f
        )
        close()
    }
    drawPath(hill, color = Color(0xFF7FB069).copy(alpha = 0.8f))
}

/** Home: Kuschel-Ecke mit Fenster, Bett, Lampe, Spielzeug. */
private fun DrawScope.drawCozyCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Fenster links mit Vorhängen und Sonne.
    val winX = w * 0.05f
    val winY = h * 0.12f
    val winW = w * 0.34f
    val winH = h * 0.34f
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(winX, winY),
        size = Size(winW, winH),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(14f, 14f)
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFBFE6F7), Color(0xFFE8F7FF)),
            startY = winY, endY = winY + winH
        ),
        topLeft = Offset(winX + 6f, winY + 6f),
        size = Size(winW - 12f, winH - 12f)
    )
    sun(
        Offset(winX + winW * 0.72f, winY + winH * 0.28f),
        winW * 0.13f, Color(0xFFFFD93D)
    )
    drawLine(
        color = Color(0xFFB08968),
        start = Offset(winX + winW / 2f, winY),
        end = Offset(winX + winW / 2f, winY + winH),
        strokeWidth = 5f
    )
    for (side in 0..1) {
        val cx = if (side == 0) winX - w * 0.015f
        else winX + winW - w * 0.055f
        drawRoundRect(
            color = Color(0xFFE58BB1).copy(alpha = 0.9f),
            topLeft = Offset(cx, winY - h * 0.015f),
            size = Size(w * 0.07f, winH * 1.08f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(10f, 10f)
        )
    }
    // Bilder rechts.
    drawPicture(w * 0.68f, h * 0.14f, w * 0.20f, h * 0.15f,
        Color(0xFFE8F7FF))
    drawPicture(w * 0.80f, h * 0.34f, w * 0.15f, h * 0.11f,
        Color(0xFFFFF3C4))
    // Bett unten links: Rahmen, Matratze, Decke, Kissen.
    val bedY = h * 0.66f
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(w * 0.03f, bedY - h * 0.10f),
        size = Size(w * 0.07f, h * 0.24f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color.White,
        topLeft = Offset(w * 0.06f, bedY),
        size = Size(w * 0.52f, h * 0.075f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFF8FC1A9),
        topLeft = Offset(w * 0.24f, bedY + h * 0.012f),
        size = Size(w * 0.34f, h * 0.085f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFFFFF6E8),
        topLeft = Offset(w * 0.085f, bedY - h * 0.035f),
        size = Size(w * 0.16f, h * 0.055f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(14f, 14f)
    )
    drawRect(
        color = Color(0xFF9C6B3F),
        topLeft = Offset(w * 0.06f, bedY + h * 0.075f),
        size = Size(w * 0.52f, h * 0.03f)
    )
    // Lampe rechts mit warmem Schein.
    val lampX = w * 0.86f
    val glow = 0.20f + 0.04f * sin(timeSec * 2f)
    drawCircle(
        color = Color(0xFFFFE3B3).copy(alpha = glow),
        radius = w * 0.16f,
        center = Offset(lampX, h * 0.58f)
    )
    drawLine(
        color = Color(0xFF8A5A38),
        start = Offset(lampX, h * 0.80f),
        end = Offset(lampX, h * 0.60f),
        strokeWidth = 6f
    )
    val shade = Path().apply {
        moveTo(lampX - w * 0.055f, h * 0.60f)
        lineTo(lampX + w * 0.055f, h * 0.60f)
        lineTo(lampX + w * 0.035f, h * 0.52f)
        lineTo(lampX - w * 0.035f, h * 0.52f)
        close()
    }
    drawPath(shade, color = Color(0xFFF2C14E))
    // Spielsachen: Bauklötze + Ball auf dem Teppich.
    drawRug(Color(0xFFE58BB1))
    val blocks = listOf(
        Triple(0.66f, 0.885f, Color(0xFFE07840)),
        Triple(0.72f, 0.885f, Color(0xFF6BA8C9)),
        Triple(0.69f, 0.845f, Color(0xFF7FB069))
    )
    for ((bx, by, color) in blocks) {
        drawRoundRect(
            color = color,
            topLeft = Offset(w * bx, h * by),
            size = Size(w * 0.055f, h * 0.04f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(5f, 5f)
        )
    }
    drawCircle(
        color = Color(0xFFE63946),
        radius = w * 0.032f,
        center = Offset(w * 0.60f, h * 0.915f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.7f),
        radius = w * 0.011f,
        center = Offset(w * 0.59f, h * 0.905f)
    )
}

/** Wusel: Ankleide-/Spiegel-Ecke im selben Zimmer. */
private fun DrawScope.drawDressingCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Bogen-Spiegel links.
    val mirrorW = w * 0.32f
    val mirrorH = h * 0.52f
    val mx = w * 0.06f
    val my = h * 0.14f
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(mx, my),
        size = Size(mirrorW, mirrorH),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(mirrorW / 2f, mirrorW / 2f)
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFEAF7FF), Color(0xFFCDEBF5)),
            startY = my, endY = my + mirrorH
        ),
        topLeft = Offset(mx + w * 0.02f, my + h * 0.015f),
        size = Size(mirrorW - w * 0.04f, mirrorH - h * 0.03f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(mirrorW / 2f, mirrorW / 2f)
    )
    for (i in 0 until 5) {
        val twinkle = 0.6f + 0.4f *
            sin(timeSec * 2.4f + i * 1.3f)
        drawCircle(
            color = Color(0xFFFFD93D).copy(alpha = twinkle),
            radius = minOf(w, h) * 0.011f + 2f,
            center = Offset(
                mx + mirrorW * (0.08f + i * 0.21f),
                my + h * 0.02f
            )
        )
    }
    // Kleiderschrank rechts, Tür einen Spalt offen.
    val wardX = w * 0.60f
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(wardX, h * 0.16f),
        size = Size(w * 0.34f, h * 0.64f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRect(
        color = Color(0xFF8A5A38),
        topLeft = Offset(wardX + w * 0.165f, h * 0.16f),
        size = Size(4f, h * 0.64f)
    )
    for (side in 0..1) {
        drawCircle(
            color = Color(0xFF8A5A38),
            radius = 6f,
            center = Offset(
                wardX + w * (0.145f + side * 0.05f),
                h * 0.48f
            )
        )
    }
    // Kleiderstange mit bunten Sachen daneben.
    drawLine(
        color = Color(0xFF8A5A38),
        start = Offset(w * 0.44f, h * 0.30f),
        end = Offset(w * 0.58f, h * 0.30f),
        strokeWidth = 5f
    )
    val clothes = listOf(
        Color(0xFFE58BB1), Color(0xFF6BA8C9),
        Color(0xFFF2C14E)
    )
    clothes.forEachIndexed { i, color ->
        val cx = w * (0.455f + i * 0.045f)
        drawRoundRect(
            color = color.copy(alpha = 0.9f),
            topLeft = Offset(cx, h * 0.315f),
            size = Size(w * 0.038f, h * 0.16f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(8f, 8f)
        )
    }
    drawPicture(w * 0.45f, h * 0.13f, w * 0.13f, h * 0.10f,
        Color(0xFFFFF3C4))
    drawRug(Color(0xFF8FC1A9))
}

/** Album: Sammel-/Bücherregal-Ecke im selben Zimmer. */
private fun DrawScope.drawShelfCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Großes Holzregal rechts mit Büchern + Album-Karten.
    val shelfX = w * 0.52f
    val shelfW = w * 0.42f
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(shelfX, h * 0.14f),
        size = Size(shelfW, h * 0.66f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    val bookColors = listOf(
        Color(0xFFE07840), Color(0xFF7FB069),
        Color(0xFF6BA8C9), Color(0xFFE58BB1),
        Color(0xFFF2C14E), Color(0xFF9B7EBD)
    )
    for (row in 0 until 3) {
        val shelfY = h * (0.20f + row * 0.20f)
        for (i in 0 until 6) {
            val bw = shelfW * 0.085f
            val bh = h * (0.11f + (i % 3) * 0.012f)
            drawRoundRect(
                color = bookColors[(i + row * 2) % 6],
                topLeft = Offset(
                    shelfX + shelfW * 0.06f + i * shelfW * 0.105f,
                    shelfY + h * 0.13f - bh
                ),
                size = Size(bw, bh),
                cornerRadius = androidx.compose.ui.geometry
                    .CornerRadius(4f, 4f)
            )
        }
        // Album-Karte am Regalbrett-Ende.
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(
                shelfX + shelfW * 0.74f, shelfY
            ),
            size = Size(shelfW * 0.20f, h * 0.13f),
            cornerRadius = androidx.compose.ui.geometry
                .CornerRadius(6f, 6f)
        )
        drawCircle(
            color = Color(0xFFF2C14E),
            radius = shelfW * 0.045f,
            center = Offset(
                shelfX + shelfW * 0.84f, shelfY + h * 0.05f
            )
        )
        drawRect(
            color = Color(0xFF8A5A38),
            topLeft = Offset(shelfX, shelfY + h * 0.13f),
            size = Size(shelfW, h * 0.018f)
        )
    }
    // Lese-Ecke links: Sitzkissen + Bilder + Lampe.
    drawPicture(w * 0.07f, h * 0.15f, w * 0.20f, h * 0.15f,
        Color(0xFFE8F7FF))
    drawPicture(w * 0.30f, h * 0.20f, w * 0.14f, h * 0.11f,
        Color(0xFFFFF3C4))
    drawOval(
        color = Color(0xFF6BA8C9).copy(alpha = 0.85f),
        topLeft = Offset(w * 0.08f, h * 0.68f),
        size = Size(w * 0.30f, h * 0.13f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.13f, h * 0.70f),
        size = Size(w * 0.20f, h * 0.07f)
    )
    val glow = 0.18f + 0.04f * sin(timeSec * 2f)
    drawCircle(
        color = Color(0xFFFFE3B3).copy(alpha = glow),
        radius = w * 0.13f,
        center = Offset(w * 0.42f, h * 0.55f)
    )
    drawRug(Color(0xFF6BA8C9))
}

/** Optionen: Schaltzentrale als Spielecke im selben Zimmer. */
private fun DrawScope.drawPlayControlCorner(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Holz-Spielpult rechts: Hebel, Knöpfe, Lichter.
    val deskX = w * 0.50f
    val deskY = h * 0.42f
    drawRoundRect(
        color = Color(0xFFC99B6A),
        topLeft = Offset(deskX, deskY),
        size = Size(w * 0.44f, h * 0.38f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(16f, 16f)
    )
    drawRoundRect(
        color = Color(0xFF8FC1A9),
        topLeft = Offset(deskX + w * 0.03f, deskY + h * 0.03f),
        size = Size(w * 0.38f, h * 0.20f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    val lights = listOf(
        Color(0xFFE63946), Color(0xFFF2C14E),
        Color(0xFF7FB069), Color(0xFF6BA8C9)
    )
    lights.forEachIndexed { i, color ->
        val blink = 0.55f + 0.45f *
            sin(timeSec * 3f + i * 1.6f)
        drawCircle(
            color = color.copy(alpha = blink),
            radius = w * 0.022f,
            center = Offset(
                deskX + w * (0.09f + i * 0.085f),
                deskY + h * 0.09f
            )
        )
    }
    // Zwei Hebel mit bunten Knäufen.
    for (i in 0..1) {
        val leverX = deskX + w * (0.13f + i * 0.20f)
        val tilt = sin(timeSec * 1.8f + i * 2f) * w * 0.02f
        drawLine(
            color = Color(0xFF6B5B4A),
            start = Offset(leverX, deskY + h * 0.20f),
            end = Offset(leverX + tilt, deskY + h * 0.10f),
            strokeWidth = 7f,
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )
        drawCircle(
            color = if (i == 0) Color(0xFFE63946)
            else Color(0xFF6BA8C9),
            radius = w * 0.028f,
            center = Offset(leverX + tilt, deskY + h * 0.095f)
        )
    }
    // Zahnräder als Wand-Deko über dem Pult.
    gear(Offset(w * 0.62f, h * 0.24f), w * 0.055f,
        Color(0xFFF2C14E), timeSec * 0.6f)
    gear(Offset(w * 0.76f, h * 0.20f), w * 0.04f,
        Color(0xFFE07840), -timeSec * 0.8f)
    gear(Offset(w * 0.87f, h * 0.27f), w * 0.048f,
        Color(0xFF7FB069), timeSec * 0.5f)
    // Spielecke links: Spielzeugkiste + Bilder.
    drawPicture(w * 0.07f, h * 0.15f, w * 0.18f, h * 0.14f,
        Color(0xFFE8F7FF))
    drawRoundRect(
        color = Color(0xFFE58BB1),
        topLeft = Offset(w * 0.06f, h * 0.66f),
        size = Size(w * 0.34f, h * 0.14f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRect(
        color = Color(0xFFC96F96),
        topLeft = Offset(w * 0.06f, h * 0.66f),
        size = Size(w * 0.34f, h * 0.03f)
    )
    drawCircle(
        color = Color(0xFFF2C14E),
        radius = w * 0.035f,
        center = Offset(w * 0.16f, h * 0.645f)
    )
    drawCircle(
        color = Color(0xFF6BA8C9),
        radius = w * 0.028f,
        center = Offset(w * 0.28f, h * 0.65f)
    )
    drawRug(Color(0xFFF2C14E))
}

/** Zahnrad-Deko (Schaltzentrale als Spielecke). */
private fun DrawScope.gear(
    center: Offset,
    radius: Float,
    color: Color,
    rotation: Float
) {
    for (i in 0 until 8) {
        val angle = rotation + i * PI.toFloat() / 4f
        drawCircle(
            color = color,
            radius = radius * 0.28f,
            center = Offset(
                center.x + kotlin.math.cos(angle) * radius,
                center.y + sin(angle) * radius
            )
        )
    }
    drawCircle(color = color, radius = radius, center = center)
    drawCircle(
        color = Color(0xFFFDF0DC),
        radius = radius * 0.38f,
        center = center
    )
}
