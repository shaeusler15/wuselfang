package com.github.shaeusler15.wuselfang.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.testTag
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.WuselRunLogic
import kotlin.math.abs
import kotlin.math.sin

/**
 * Cute dash between Home and Wusel (v0.25.2, Simon):
 * both tabs show the own Wusel, so on switching a
 * duplicate briefly appears, races across with fast
 * little feet, dust puffs and ghost copies, and takes
 * its place on the other side with a landing squash
 * and sparkles. [trigger] counts up per run,
 * [direction] is +1 (Home to Wusel) or -1 (back).
 * On wide screens both places are visible side by
 * side, so the runner crosses from the left half to
 * the right half (or back).
 */
@Composable
fun WuselRunOverlay(
    figure: FigureConfig,
    trigger: Int,
    direction: Int,
    wide: Boolean,
    modifier: Modifier = Modifier
) {
    if (trigger <= 0) return
    val progress = remember(trigger) { Animatable(0f) }
    LaunchedEffect(trigger) {
        progress.snapTo(0f)
        progress.animateTo(
            1f,
            tween(durationMillis = WuselRunLogic.DURATION_MS)
        )
    }
    val p = progress.value
    if (p >= 1f) return
    Canvas(modifier = modifier.testTag("wusel_run")) {
        val eased = WuselRunLogic.eased(p)
        // Start and landing spots: the Wusel stage on
        // Home and the preview on the Wusel tab.
        val startX = size.width * if (wide) 0.25f else 0.30f
        val endX = size.width * if (wide) 0.75f else 0.70f
        val fromX = if (direction > 0) startX else endX
        val toX = if (direction > 0) endX else startX
        val baseY = size.height * 0.34f
        val radius = (size.minDimension * 0.085f)
            .coerceIn(34f, 86f)
        fun runnerAt(t: Float): Offset {
            val x = fromX + (toX - fromX) * t
            // Bouncy little hops along the way.
            val hop = abs(sin(t * Math.PI.toFloat() * 5f)) *
                radius * 0.16f
            val arc = sin(t * Math.PI.toFloat()) *
                size.height * 0.035f
            return Offset(x, baseY - hop - arc)
        }
        val ghost = WuselRunLogic.ghostAlpha(p)
        // Dust puffs at the feet.
        for (i in 0 until 5) {
            val t = (eased - i * 0.045f).coerceAtLeast(0f)
            val pos = runnerAt(t)
            val puff = radius * (0.16f + i * 0.05f)
            drawCircle(
                color = Color(0xFFE8DCC8).copy(
                    alpha = ghost * (0.55f - i * 0.09f)
                ),
                radius = puff,
                center = Offset(
                    pos.x - direction * radius * 0.7f,
                    pos.y + radius * 1.05f
                )
            )
        }
        // Ghost copies: briefly seen twice (and thrice).
        for (i in 2 downTo 1) {
            val t = (eased - i * 0.07f).coerceAtLeast(0f)
            if (t <= 0f) continue
            drawFigure(
                figure = figure,
                center = runnerAt(t),
                radius = radius,
                wobble = sin(p * 40f + i).toFloat() * 0.6f,
                alpha = ghost * (0.30f - i * 0.09f),
                runPhase = WuselRunLogic.footPhase(p),
                runDirection = direction
            )
        }
        // The runner itself, leaning into the dash.
        val center = runnerAt(eased)
        val squash = WuselRunLogic.landingSquash(p)
        rotate(
            degrees = direction * 9f * (1f - p),
            pivot = center
        ) {
            scale(
                scaleX = 1f + squash,
                scaleY = 1f - squash,
                pivot = Offset(center.x, center.y + radius)
            ) {
                drawFigure(
                    figure = figure,
                    center = center,
                    radius = radius,
                    wobble = sin(p * 44f).toFloat() * 0.7f,
                    alpha = 0.98f,
                    runPhase = WuselRunLogic.footPhase(p),
                    runDirection = direction
                )
            }
        }
        // Speed lines behind the runner.
        for (i in 0 until 3) {
            val y = center.y - radius * (0.5f - i * 0.45f)
            val len = radius * (0.9f - i * 0.18f) * ghost
            drawLine(
                color = Color(0xFFB08968).copy(
                    alpha = ghost * 0.45f
                ),
                start = Offset(
                    center.x - direction * radius * 1.25f, y
                ),
                end = Offset(
                    center.x - direction *
                        (radius * 1.25f + len), y
                ),
                strokeWidth = radius * 0.06f,
                cap = androidx.compose.ui.graphics
                    .StrokeCap.Round
            )
        }
        // Landing sparkles and a heart.
        if (p > 0.82f) {
            val land = (p - 0.82f) / 0.18f
            for (i in 0 until 6) {
                val angle = i / 6f * 2f * Math.PI.toFloat()
                val dist = radius * (0.7f + land * 0.9f)
                drawCircle(
                    color = Color(0xFFF2C14E).copy(
                        alpha = (1f - land) * 0.9f
                    ),
                    radius = radius * 0.07f,
                    center = Offset(
                        toX + kotlin.math.cos(angle) * dist,
                        baseY - radius * 0.4f +
                            sin(angle) * dist * 0.6f
                    )
                )
            }
            drawOval(
                color = Color(0xFFFF8FA3).copy(
                    alpha = (1f - land) * 0.95f
                ),
                topLeft = Offset(
                    toX - radius * 0.16f,
                    baseY - radius * (1.75f + land * 0.5f)
                ),
                size = Size(radius * 0.32f, radius * 0.30f)
            )
        }
    }
}
