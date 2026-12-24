package com.github.shaeusler15.wuselfang.ui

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import com.github.shaeusler15.wuselfang.core.BackgroundSettings
import com.github.shaeusler15.wuselfang.core.BackgroundTheme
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
    modifier: Modifier = Modifier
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
        drawBackgroundTheme(
            theme = theme,
            timeSec = 14f,
            veilAlpha = 0.04f,
            silhouetteAlpha = 1f
        )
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
