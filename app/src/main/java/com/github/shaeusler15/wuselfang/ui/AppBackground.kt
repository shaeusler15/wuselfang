package com.github.shaeusler15.wuselfang.ui

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animierte Hintergründe statt Creme (v0.7.5, alle vier
 * wählbar): per Canvas gezeichnet, keine Bilddateien –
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
     * Kontinuierliche Position im Haus-Panorama 0..3
     * (v0.15.0): Bühne, Ankleide, Sammelzimmer,
     * Schaltzentrale nebeneinander, gemeinsame
     * Bodenlinie, Türbögen dazwischen. Null = fester Raum.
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
    val animate = settings.animated && !reduced && systemScale > 0f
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
        // Haus-Panorama (v0.15.0, Simon): alle Räume ein
        // zusammenhängendes Bild, Hintergrund-Offset an
        // den Swipe-Fortschritt gekoppelt – man geht
        // durchs Haus statt zu überblenden.
        val position = roomPosition
            ?: RoomKind.entries.indexOf(room).toFloat()
        Canvas(modifier = modifier) {
            val veil = if (reduced) 0.55f else 0.05f
            RoomKind.entries.forEachIndexed { index, kind ->
                val offset = (index - position) * size.width
                if (kotlin.math.abs(offset) < size.width) {
                    translate(left = offset) {
                        drawRoom(kind, timeSec, veil)
                    }
                }
            }
            // Türbögen an den Raumgrenzen (Übergänge).
            for (boundary in 1..3) {
                val x = (boundary - position) * size.width
                if (x > -size.width * 0.1f &&
                    x < size.width * 1.1f
                ) {
                    drawDoorArch(x)
                }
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

/** Kleine Vorschau eines Themas für die Auswahl-Chips. */
@Composable
fun BackgroundPreview(
    theme: BackgroundTheme,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (theme == BackgroundTheme.ROOMS) {
            drawRoom(RoomKind.STAGE, timeSec = 14f, veilAlpha = 0f)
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
 * Eigene Raum-Zeichnung je Menüseite, inspiriert von den
 * Magic-Sort-Screenshots (Bühne, Sammlung, Werkstatt),
 * aber komplett selbst gezeichnet. Wände bleiben hell
 * genug für dunkle Tinte auf leicht transparenten Karten;
 * dunkle Akzente (Vorhang, Holz) sitzen an den Rändern.
 */
private fun DrawScope.drawRoom(
    room: RoomKind,
    timeSec: Float,
    veilAlpha: Float
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    val wall = when (room) {
        RoomKind.STAGE -> listOf(
            Color(0xFFF9DFC9), Color(0xFFF3C6B8)
        )
        RoomKind.DRESSING -> listOf(
            Color(0xFFEAF6EC), Color(0xFFD8EDDC)
        )
        RoomKind.COLLECTION -> listOf(
            Color(0xFFE3EEFA), Color(0xFFCFE0F2)
        )
        RoomKind.WORKSHOP -> listOf(
            Color(0xFFF7E8CC), Color(0xFFEDD6AC)
        )
    }
    sky(wall)
    // Wandmuster: dezente Punkte/Sterne wie Tapete.
    for (i in 0 until 40) {
        val x = frac(sin(i * 149.3f) * 27183.1f) * w
        val y = frac(sin(i * 83.9f) * 15431.7f) * h * 0.72f
        drawCircle(
            color = Color.White.copy(alpha = 0.20f),
            radius = minOf(w, h) * 0.008f + 1.5f,
            center = Offset(x, y)
        )
    }
    when (room) {
        RoomKind.STAGE -> drawStageRoom(timeSec)
        RoomKind.DRESSING -> drawDressingRoom(timeSec)
        RoomKind.COLLECTION -> drawCollectionRoom(timeSec)
        RoomKind.WORKSHOP -> drawWorkshopRoom(timeSec)
    }
    drawWoodFloor()
    if (veilAlpha > 0f) {
        drawRect(
            color = Color(0xFFFFF9EC).copy(alpha = veilAlpha),
            size = size
        )
    }
}

/** Holzboden unten mit Dielen + Fußleiste (alle Räume). */
private fun DrawScope.drawWoodFloor() {
    val w = size.width
    val h = size.height
    val floorTop = h * 0.80f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color(0xFFC98B5E), Color(0xFFA96F45)),
            startY = floorTop, endY = h
        ),
        topLeft = Offset(0f, floorTop),
        size = Size(w, h - floorTop)
    )
    drawRect(
        color = Color(0xFF8A5A38),
        topLeft = Offset(0f, floorTop - h * 0.012f),
        size = Size(w, h * 0.012f)
    )
    for (i in 1..5) {
        val x = w * i / 6f
        drawLine(
            color = Color(0xFF8A5A38).copy(alpha = 0.45f),
            start = Offset(x, floorTop),
            end = Offset(x - w * 0.04f, h),
            strokeWidth = 2f
        )
    }
    // Weicher Teppich/Lichtfleck in der Mitte.
    drawOval(
        color = Color(0xFFFFE3B3).copy(alpha = 0.35f),
        topLeft = Offset(w * 0.22f, h * 0.84f),
        size = Size(w * 0.56f, h * 0.11f)
    )
}

/** Bühne: Vorhang links/rechts, Lichterkette, Spotlicht. */
private fun DrawScope.drawStageRoom(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Spotlicht-Kegel von oben.
    val cone = Path().apply {
        moveTo(w * 0.42f, 0f)
        lineTo(w * 0.58f, 0f)
        lineTo(w * 0.82f, h * 0.82f)
        lineTo(w * 0.18f, h * 0.82f)
        close()
    }
    drawPath(
        cone, color = Color(0xFFFFF3B0).copy(alpha = 0.28f)
    )
    // Vorhang-Seiten mit Falten.
    for (side in 0..1) {
        val x0 = if (side == 0) 0f else w * 0.86f
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF9E3B4E), Color(0xFFC2556B)),
                startX = x0, endX = x0 + w * 0.14f
            ),
            topLeft = Offset(x0, 0f),
            size = Size(w * 0.14f, h * 0.84f)
        )
        for (i in 1..3) {
            drawLine(
                color = Color(0xFF7C2A3C).copy(alpha = 0.6f),
                start = Offset(x0 + w * 0.14f * i / 4f, 0f),
                end = Offset(x0 + w * 0.14f * i / 4f, h * 0.84f),
                strokeWidth = 3f
            )
        }
    }
    // Volant oben + Lichterkette (funkelt leicht).
    drawRect(
        color = Color(0xFF9E3B4E),
        size = Size(w, h * 0.045f)
    )
    for (i in 0 until 9) {
        val x = w * (0.08f + i * 0.105f)
        val sag = sin(i / 8f * PI.toFloat()) * h * 0.02f
        val twinkle = 0.65f + 0.35f *
            sin(timeSec * 2.2f + i * 1.4f)
        drawCircle(
            color = Color(0xFFFFD93D).copy(alpha = twinkle),
            radius = minOf(w, h) * 0.012f + 2f,
            center = Offset(x, h * 0.065f + sag)
        )
    }
}

/** Ankleide: Spiegel mit Lämpchen, Kleiderstange, Teppich. */
private fun DrawScope.drawDressingRoom(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Großer Bogen-Spiegel links.
    val mirrorW = w * 0.34f
    val mirrorH = h * 0.52f
    val mx = w * 0.07f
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
    for (i in 0 until 6) {
        val y = my + mirrorH * (0.12f + i * 0.15f)
        val twinkle = 0.7f + 0.3f *
            sin(timeSec * 2.6f + i * 1.1f)
        drawCircle(
            Color(0xFFFFD93D).copy(alpha = twinkle),
            minOf(w, h) * 0.010f + 2f,
            Offset(mx + w * 0.012f, y)
        )
        drawCircle(
            Color(0xFFFFD93D).copy(alpha = twinkle),
            minOf(w, h) * 0.010f + 2f,
            Offset(mx + mirrorW - w * 0.012f, y)
        )
    }
    // Kleiderstange rechts mit bunten Kleidern/Hüten.
    val rackY = h * 0.22f
    drawLine(
        Color(0xFF8A5A38), Offset(w * 0.58f, rackY),
        Offset(w * 0.95f, rackY), strokeWidth = 5f
    )
    drawLine(
        Color(0xFF8A5A38), Offset(w * 0.60f, rackY),
        Offset(w * 0.60f, h * 0.68f), strokeWidth = 5f
    )
    drawLine(
        Color(0xFF8A5A38), Offset(w * 0.93f, rackY),
        Offset(w * 0.93f, h * 0.68f), strokeWidth = 5f
    )
    val dressColors = listOf(
        Color(0xFFFF8FA3), Color(0xFF7FC98F),
        Color(0xFFFFB84D), Color(0xFF8EC9E8)
    )
    dressColors.forEachIndexed { i, color ->
        val x = w * (0.63f + i * 0.085f)
        val dress = Path().apply {
            moveTo(x, rackY + h * 0.02f)
            lineTo(x + w * 0.035f, rackY + h * 0.16f)
            lineTo(x - w * 0.035f, rackY + h * 0.16f)
            close()
        }
        drawPath(dress, color.copy(alpha = 0.9f))
    }
}

/** Sammelzimmer: Regal mit Karten/Büchern, Tisch, Lampe. */
private fun DrawScope.drawCollectionRoom(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Regal rechts mit drei Böden.
    val shelfX = w * 0.56f
    val shelfW = w * 0.38f
    drawRoundRect(
        color = Color(0xFF8A5A38).copy(alpha = 0.9f),
        topLeft = Offset(shelfX, h * 0.12f),
        size = Size(shelfW, h * 0.56f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(14f, 14f)
    )
    val cardColors = listOf(
        Color(0xFFFFD93D), Color(0xFFFF8FA3),
        Color(0xFF7FC98F), Color(0xFF8EC9E8),
        Color(0xFFC39BD3)
    )
    for (row in 0 until 3) {
        val y = h * (0.16f + row * 0.18f)
        drawRect(
            color = Color(0xFF6E452A),
            topLeft = Offset(shelfX, y + h * 0.13f),
            size = Size(shelfW, h * 0.015f)
        )
        for (i in 0 until 4) {
            drawRoundRect(
                color = cardColors[(row * 4 + i) % 5]
                    .copy(alpha = 0.92f),
                topLeft = Offset(
                    shelfX + shelfW * (0.06f + i * 0.24f), y
                ),
                size = Size(shelfW * 0.18f, h * 0.13f),
                cornerRadius = androidx.compose.ui.geometry
                    .CornerRadius(8f, 8f)
            )
        }
    }
    // Bilderrahmen links an der Wand.
    drawRoundRect(
        color = Color(0xFFB08968),
        topLeft = Offset(w * 0.06f, h * 0.16f),
        size = Size(w * 0.30f, h * 0.24f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = Color(0xFFFFF6E8),
        topLeft = Offset(w * 0.08f, h * 0.18f),
        size = Size(w * 0.26f, h * 0.20f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(8f, 8f)
    )
    sun(
        center = Offset(w * 0.21f, h * 0.26f),
        radius = minOf(w, h) * 0.035f,
        color = Color(0xFFFFB84D)
    )
    hillLayer(0.36f, 0.015f, Color(0xFF7FC98F), 1f, 0.9f)
    // Lampe mit warmem Schein.
    val glow = 0.20f + 0.05f * sin(timeSec * 1.8f)
    drawCircle(
        Color(0xFFFFD93D).copy(alpha = glow),
        minOf(w, h) * 0.16f, Offset(w * 0.16f, h * 0.58f)
    )
    drawLine(
        Color(0xFF8A5A38), Offset(w * 0.16f, h * 0.60f),
        Offset(w * 0.16f, h * 0.80f), strokeWidth = 5f
    )
    val shade = Path().apply {
        moveTo(w * 0.11f, h * 0.60f)
        lineTo(w * 0.21f, h * 0.60f)
        lineTo(w * 0.19f, h * 0.52f)
        lineTo(w * 0.13f, h * 0.52f)
        close()
    }
    drawPath(shade, Color(0xFFFFB84D))
}

/** Schaltzentrale (Optionen): Schaltpult, Hebel, Lichter, Zahnräder – spannend statt Büro. */
private fun DrawScope.drawWorkshopRoom(timeSec: Float) {
    val w = size.width
    val h = size.height
    // Lochwand rechts.
    val boardX = w * 0.54f
    val boardW = w * 0.40f
    drawRoundRect(
        color = Color(0xFFC9A227).copy(alpha = 0.55f),
        topLeft = Offset(boardX, h * 0.14f),
        size = Size(boardW, h * 0.42f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(14f, 14f)
    )
    for (row in 0 until 6) {
        for (col in 0 until 7) {
            drawCircle(
                Color(0xFF8A5A38).copy(alpha = 0.5f),
                2.5f,
                Offset(
                    boardX + boardW * (0.08f + col * 0.14f),
                    h * (0.18f + row * 0.065f)
                )
            )
        }
    }
    // Werkzeug-Silhouetten (abstrakt, freundlich).
    drawRoundRect(
        color = Color(0xFF5D8AA8),
        topLeft = Offset(boardX + boardW * 0.14f, h * 0.20f),
        size = Size(boardW * 0.07f, h * 0.20f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(8f, 8f)
    )
    drawCircle(
        Color(0xFF5D8AA8), minOf(w, h) * 0.028f,
        Offset(boardX + boardW * 0.175f, h * 0.20f)
    )
    drawRoundRect(
        color = Color(0xFFE07A5F),
        topLeft = Offset(boardX + boardW * 0.42f, h * 0.22f),
        size = Size(boardW * 0.16f, h * 0.05f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(8f, 8f)
    )
    drawRoundRect(
        color = Color(0xFF8A5A38),
        topLeft = Offset(boardX + boardW * 0.48f, h * 0.27f),
        size = Size(boardW * 0.05f, h * 0.14f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(8f, 8f)
    )
    // Zahnräder links (drehen sich langsam mit).
    gear(Offset(w * 0.18f, h * 0.28f), minOf(w, h) * 0.09f,
        timeSec * 0.25f, Color(0xFFB08968))
    gear(Offset(w * 0.34f, h * 0.42f), minOf(w, h) * 0.065f,
        -timeSec * 0.35f, Color(0xFF7FA8C9))
    // Schaltpult mit bunten Knöpfen unten links.
    drawRoundRect(
        color = Color(0xFF7A5C48).copy(alpha = 0.92f),
        topLeft = Offset(w * 0.06f, h * 0.62f),
        size = Size(w * 0.38f, h * 0.16f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(16f, 16f)
    )
    val buttonColors = listOf(
        Color(0xFFFF8FA3), Color(0xFFFFD93D),
        Color(0xFF7FC98F), Color(0xFF8EC9E8)
    )
    buttonColors.forEachIndexed { i, color ->
        val blink = 0.75f + 0.25f *
            sin(timeSec * 2.4f + i * 1.6f)
        drawCircle(
            color.copy(alpha = blink),
            minOf(w, h) * 0.022f + 2f,
            Offset(w * (0.12f + i * 0.085f), h * 0.68f)
        )
    }
    // Große Hebel mit roten Knäufen (Schaltzentrale).
    for (i in 0..1) {
        val baseX = w * (0.16f + i * 0.16f)
        val tilt = sin(timeSec * 0.7f + i * 2.1f) * w * 0.02f
        drawLine(
            Color(0xFF5D5348),
            Offset(baseX, h * 0.62f),
            Offset(baseX + tilt, h * 0.50f),
            strokeWidth = 7f
        )
        drawCircle(
            Color(0xFFE4572E), minOf(w, h) * 0.028f + 3f,
            Offset(baseX + tilt, h * 0.49f)
        )
    }
    // Lichterreihe oben wie eine Anzeigetafel.
    for (i in 0 until 7) {
        val on = sin(timeSec * 3f + i * 1.3f) > 0f
        drawCircle(
            if (on) Color(0xFF7FC98F) else Color(0xFFFFD93D),
            minOf(w, h) * 0.014f + 2f,
            Offset(w * (0.10f + i * 0.13f), h * 0.08f)
        )
    }
    // Rundinstrumente mit Zeigern.
    for (i in 0..1) {
        val center = Offset(w * (0.66f + i * 0.18f), h * 0.68f)
        val radius = minOf(w, h) * 0.055f
        drawCircle(Color(0xFFFFF6E8), radius, center)
        drawCircle(
            Color(0xFF5D5348), radius, center,
            style = Stroke(width = 3f)
        )
        val angle = sin(timeSec * 0.9f + i * 1.7f) * 0.9f
        drawLine(
            Color(0xFFE4572E), center,
            Offset(
                center.x + sin(angle) * radius * 0.8f,
                center.y - kotlin.math.cos(angle) *
                    radius * 0.8f
            ),
            strokeWidth = 3.5f
        )
    }
    drawRoundRect(
        color = Color(0xFFFFF6E8).copy(alpha = 0.9f),
        topLeft = Offset(w * 0.10f, h * 0.72f),
        size = Size(w * 0.30f, h * 0.035f),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(8f, 8f)
    )
}

/** Einfaches Zahnrad für die Werkstatt. */
private fun DrawScope.gear(
    center: Offset,
    radius: Float,
    angle: Float,
    color: Color
) {
    for (i in 0 until 8) {
        val a = angle + i * PI.toFloat() / 4f
        drawCircle(
            color.copy(alpha = 0.85f),
            radius * 0.28f,
            center + Offset(
                kotlin.math.cos(a) * radius,
                sin(a) * radius
            )
        )
    }
    drawCircle(color.copy(alpha = 0.9f), radius, center)
    drawCircle(
        Color(0xFFF7E8CC), radius * 0.42f, center
    )
}

/**
 * Türbogen an einer Raumgrenze des Haus-Panoramas
 * (v0.15.0): Holzrahmen mit Bogen, Bodenlinie läuft
 * darunter durch – Übergang statt harter Kante.
 */
private fun DrawScope.drawDoorArch(centerX: Float) {
    val w = size.width
    val h = size.height
    val doorW = w * 0.16f
    val doorTop = h * 0.30f
    val floorTop = h * 0.80f
    // Öffnung (heller Durchgang).
    drawRoundRect(
        color = Color(0xFFFFF3D6).copy(alpha = 0.55f),
        topLeft = Offset(centerX - doorW / 2f, doorTop),
        size = Size(doorW, floorTop - doorTop),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(doorW / 2f, doorW / 2f)
    )
    // Rahmen.
    drawRoundRect(
        color = Color(0xFF8A5A38),
        topLeft = Offset(centerX - doorW / 2f, doorTop),
        size = Size(doorW, floorTop - doorTop),
        cornerRadius = androidx.compose.ui.geometry
            .CornerRadius(doorW / 2f, doorW / 2f),
        style = Stroke(width = w * 0.012f + 3f)
    )
    // Kleine Lampe über der Tür.
    drawCircle(
        Color(0xFFFFD93D).copy(alpha = 0.9f),
        minOf(w, h) * 0.012f + 2f,
        Offset(centerX, doorTop - h * 0.035f)
    )
}
