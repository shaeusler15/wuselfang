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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.CATCH_EFFECT_DURATION_SECONDS
import com.github.shaeusler15.wuselfang.core.CATCH_EFFECT_PARTICLES
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.core.catchParticles

/**
 * Ein laufender Fang-Effekt in der Arena. [pos] ist die Position des
 * Gefangenen (Weltkoordinaten), [effect] gehört dem Fänger (bei
 * Befreiung dem Befreier, dann mit weniger Partikeln).
 */
data class ActiveCatchEffect(
    val pos: Vec2,
    val effect: CatchEffect,
    /** Startzeit auf der Effekt-Uhr der jeweiligen Ansicht. */
    val startSeconds: Double,
    val particleCount: Int = CATCH_EFFECT_PARTICLES
) {
    fun isDone(nowSeconds: Double): Boolean =
        nowSeconds - startSeconds >= CATCH_EFFECT_DURATION_SECONDS
}

/** Alle laufenden Effekte als Emojis über die Arena zeichnen. */
fun DrawScope.drawCatchEffects(
    effects: List<ActiveCatchEffect>,
    nowSeconds: Double,
    playerPx: Float,
    fontSizeSp: Float,
    textMeasurer: TextMeasurer,
    toPx: (Vec2) -> Offset
) {
    effects.forEach { active ->
        val progress = (nowSeconds - active.startSeconds) /
            CATCH_EFFECT_DURATION_SECONDS
        val particles = catchParticles(
            active.effect.style, progress, active.particleCount
        )
        if (particles.isEmpty()) return@forEach
        val center = toPx(active.pos)
        particles.forEach { particle ->
            val style = TextStyle(
                fontSize = (fontSizeSp * particle.scale.toFloat()).sp
            )
            val layout = textMeasurer.measure(
                AnnotatedString(active.effect.emoji), style
            )
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    center.x + particle.offset.x.toFloat() * playerPx -
                        layout.size.width / 2f,
                    center.y + particle.offset.y.toFloat() * playerPx -
                        layout.size.height / 2f
                ),
                alpha = particle.alpha.toFloat()
            )
        }
    }
}

/**
 * Vorschau im Editor: spielt den Effekt einmal über der Figur ab,
 * sobald sich [trigger] ändert (Button „Effekt zeigen“).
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
        var startNanos = 0L
        progress = 0.0
        while (progress < 1.0) {
            withFrameNanos { frame ->
                if (startNanos == 0L) startNanos = frame
                progress = ((frame - startNanos) / 1_000_000_000.0) /
                    CATCH_EFFECT_DURATION_SECONDS
            }
        }
        progress = 1.0
    }
    val density = LocalDensity.current.density
    val measurer = rememberTextMeasurer()
    Canvas(modifier = modifier) {
        val particles = catchParticles(effect.style, progress)
        if (particles.isEmpty()) return@Canvas
        val center = Offset(size.width / 2f, size.height / 2f)
        val radiusPx = size.minDimension * 0.24f
        particles.forEach { particle ->
            val style = TextStyle(
                fontSize = (radiusPx / density * 0.85f *
                    particle.scale.toFloat()).sp
            )
            val layout = measurer.measure(AnnotatedString(effect.emoji), style)
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    center.x + particle.offset.x.toFloat() * radiusPx -
                        layout.size.width / 2f,
                    center.y + particle.offset.y.toFloat() * radiusPx -
                        layout.size.height / 2f
                ),
                alpha = particle.alpha.toFloat()
            )
        }
    }
}
