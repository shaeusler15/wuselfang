package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.CATCH_EFFECT_PARTICLES
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.EffectFrame
import com.github.shaeusler15.wuselfang.core.EffectParticle
import com.github.shaeusler15.wuselfang.core.ParticleShape
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.core.catchEffectDurationSeconds
import com.github.shaeusler15.wuselfang.core.STONE_FREEZE_DURATION_SECONDS
import com.github.shaeusler15.wuselfang.core.catchEffectFrame
import com.github.shaeusler15.wuselfang.core.stoneFreezeFrame
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ein laufender Fang-Effekt in der Arena. [pos] ist die Position des
 * Gefangenen (Weltkoordinaten), [effect] gehört dem Fänger (bei
 * Befreiung dem Befreier, dann mit weniger Partikeln), [targetId]
 * ist die Figur, die wackelt/gedrückt wird.
 */
data class ActiveCatchEffect(
    val pos: Vec2,
    val effect: CatchEffect,
    /** Startzeit auf der Effekt-Uhr der jeweiligen Ansicht. */
    val startSeconds: Double,
    val particleCount: Int = CATCH_EFFECT_PARTICLES,
    val targetId: Int = -1,
    /** Versteinern: Stein-Animation statt Fang-Effekt. */
    val stoneFreeze: Boolean = false
) {
    val durationSeconds: Double
        get() = if (stoneFreeze) {
            STONE_FREEZE_DURATION_SECONDS
        } else {
            catchEffectDurationSeconds(effect.emojiIndex)
        }

    fun progress(nowSeconds: Double): Double =
        (nowSeconds - startSeconds) / durationSeconds

    fun isDone(nowSeconds: Double): Boolean = progress(nowSeconds) >= 1.0

    fun frame(nowSeconds: Double): EffectFrame =
        if (stoneFreeze) {
            stoneFreezeFrame(progress(nowSeconds))
        } else {
            catchEffectFrame(
                effect.emojiIndex, progress(nowSeconds), particleCount
            )
        }
}

/** Alle laufenden Effekte (Emojis + Formen) über die Arena zeichnen. */
fun DrawScope.drawCatchEffects(
    effects: List<ActiveCatchEffect>,
    nowSeconds: Double,
    playerPx: Float,
    fontSizeSp: Float,
    textMeasurer: TextMeasurer,
    toPx: (Vec2) -> Offset
) {
    effects.forEach { active ->
        val frame = active.frame(nowSeconds)
        if (frame.particles.isEmpty()) return@forEach
        val center = toPx(active.pos)
        frame.particles.forEach { particle ->
            drawEffectParticle(
                particle, center, playerPx, fontSizeSp, textMeasurer
            )
        }
    }
}

private fun DrawScope.drawEffectParticle(
    particle: EffectParticle,
    center: Offset,
    playerPx: Float,
    fontSizeSp: Float,
    textMeasurer: TextMeasurer
) {
    val alpha = particle.alpha.toFloat().coerceIn(0f, 1f)
    if (alpha <= 0.01f) return
    val pos = Offset(
        center.x + particle.offset.x.toFloat() * playerPx,
        center.y + particle.offset.y.toFloat() * playerPx
    )
    val color = Color(particle.colorArgb).copy(alpha = alpha)
    val radius = particle.scale.toFloat() * playerPx
    when (particle.shape) {
        ParticleShape.TEXT -> {
            val isWord = particle.text.length > 2 &&
                particle.text.all { it.isLetter() || it == '!' }
            val style = TextStyle(
                fontSize = (fontSizeSp * particle.scale.toFloat()).sp,
                fontWeight = if (isWord) FontWeight.ExtraBold else FontWeight.Normal,
                color = if (isWord) Color(0xFFE63946) else Color.Unspecified
            )
            val layout = textMeasurer.measure(AnnotatedString(particle.text), style)
            val topLeft = Offset(
                pos.x - layout.size.width / 2f,
                pos.y - layout.size.height / 2f
            )
            if (particle.rotationDeg != 0.0) {
                rotate(particle.rotationDeg.toFloat(), pos) {
                    drawText(layout, topLeft = topLeft, alpha = alpha)
                }
            } else {
                drawText(layout, topLeft = topLeft, alpha = alpha)
            }
        }

        ParticleShape.CIRCLE -> drawCircle(color, radius, pos)

        ParticleShape.RING -> drawCircle(
            color = color,
            radius = radius,
            center = pos,
            style = Stroke(width = particle.strokeFactor.toFloat() * playerPx)
        )

        ParticleShape.RECT -> rotate(particle.rotationDeg.toFloat(), pos) {
            drawRoundRect(
                color = color,
                topLeft = Offset(pos.x - radius * 0.55f, pos.y - radius * 0.32f),
                size = Size(radius * 1.1f, radius * 0.64f),
                cornerRadius = CornerRadius(radius * 0.16f, radius * 0.16f)
            )
        }

        ParticleShape.LINE -> drawLine(
            color = color,
            start = pos,
            end = Offset(
                center.x + particle.endOffset.x.toFloat() * playerPx,
                center.y + particle.endOffset.y.toFloat() * playerPx
            ),
            strokeWidth = particle.strokeFactor.toFloat() * playerPx,
            cap = StrokeCap.Round
        )

        ParticleShape.ARC -> drawArc(
            color = color,
            startAngle = particle.arcStartDeg.toFloat(),
            sweepAngle = particle.arcSweepDeg.toFloat(),
            useCenter = false,
            topLeft = Offset(pos.x - radius, pos.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(
                width = particle.strokeFactor.toFloat() * playerPx,
                cap = StrokeCap.Round
            )
        )

        ParticleShape.STARBURST -> {
            val path = Path()
            val spikes = 12
            for (i in 0 until spikes * 2) {
                val angle = i * Math.PI / spikes +
                    Math.toRadians(particle.rotationDeg)
                val r = if (i % 2 == 0) radius else radius * 0.62f
                val x = pos.x + (cos(angle) * r).toFloat()
                val y = pos.y + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color)
        }
    }
}

/**
 * Vorschau im Editor: spielt die echte Signatur-Animation einmal
 * über der Figur ab, sobald sich [trigger] ändert.
 */
@Composable
fun CatchEffectPreview(
    effect: CatchEffect,
    trigger: Int,
    modifier: Modifier = Modifier
) {
    var progress by remember { mutableDoubleStateOf(1.0) }
    LaunchedEffect(trigger) {
        if (trigger <= 0) return@LaunchedEffect
        val duration = catchEffectDurationSeconds(effect.emojiIndex)
        var startNanos = 0L
        progress = 0.0
        while (progress < 1.0) {
            withFrameNanos { frame ->
                if (startNanos == 0L) startNanos = frame
                progress = ((frame - startNanos) / 1_000_000_000.0) / duration
            }
        }
        progress = 1.0
    }
    val density = LocalDensity.current.density
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val frame = catchEffectFrame(effect.emojiIndex, progress)
        if (frame.particles.isEmpty()) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val radiusPx = size.minDimension * 0.21f
        frame.particles.forEach { particle ->
            drawEffectParticle(
                particle = particle,
                center = center,
                playerPx = radiusPx,
                fontSizeSp = radiusPx / density * 0.95f,
                textMeasurer = measurer
            )
        }
    }
}
