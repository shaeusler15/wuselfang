package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import com.github.shaeusler15.wuselfang.core.Personality
import com.github.shaeusler15.wuselfang.core.PersonalityLogic
import com.github.shaeusler15.wuselfang.core.TrickStyle
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.figureBounds
import com.github.shaeusler15.wuselfang.core.fitFigure
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Lebendiger Wusel in 3D-Anmutung (v0.15.0): drehbar per
 * Finger (federt sanft zurück und schaut einen wieder an),
 * ruhiges Atmen, Blinzeln, Ohrenwackeln über den
 * Körper-Wackel, Blick folgt dem Finger, Streicheln macht
 * schläfrig-glücklich, langes Streicheln löst den
 * Lieblingstrick aus. Steht direkt im Raum (Bodenschatten),
 * ohne eigene Karte dahinter.
 *
 * [figure] ist allein das Aussehen, [personality] steuert
 * hier nur die Trick-Animation (Bewegung) – nie Ohren,
 * Schnauze oder sonstige Optik (Korrektur 2026-12-25).
 */
@Composable
fun WuselStage(
    figure: FigureConfig,
    personality: Personality = Personality.DEFAULT,
    modifier: Modifier = Modifier,
    /** Zähler hochzählen = Lieblingstrick zeigen. */
    trickTrigger: Int = 0,
    onTap: () -> Unit = {},
    onPetHappy: () -> Unit = {},
    onTrick: () -> Unit = {}
) {
    var yaw by remember { mutableDoubleStateOf(0.0) }
    var dragging by remember { mutableStateOf(false) }
    var gaze by remember { mutableStateOf(Offset.Zero) }
    var sleepy by remember { mutableStateOf(false) }
    var timeSec by remember { mutableDoubleStateOf(0.0) }
    var trickStart by remember { mutableDoubleStateOf(-10.0) }
    val onTapState = rememberUpdatedState(onTap)
    val onPetState = rememberUpdatedState(onPetHappy)
    val onTrickState = rememberUpdatedState(onTrick)

    LaunchedEffect(trickTrigger) {
        if (trickTrigger > 0) trickStart = timeSec
    }
    val animationsEnabled = rememberAnimationsEnabled()
    LaunchedEffect(animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { frame ->
                val dt = if (last == 0L) {
                    0.016
                } else {
                    ((frame - last) / 1_000_000_000.0)
                        .coerceIn(0.0, 0.05)
                }
                last = frame
                timeSec += dt
                if (!dragging) {
                    // Sanft zurückfedern und einen anschauen.
                    yaw += (0.0 - yaw) * (1.0 - kotlin.math.exp(-dt * 3.2))
                    if (abs(yaw) < 0.001) yaw = 0.0
                    gaze = Offset(
                        gaze.x * 0.92f, gaze.y * 0.92f
                    )
                }
            }
        }
    }

    Canvas(
        modifier = modifier.pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val down = awaitFirstDown()
                    down.consume()
                    dragging = true
                    var lastPos = down.position
                    var stroke = 0.0
                    var petFired = false
                    var trickFired = false
                    var pressed = true
                    while (pressed) {
                        val event = awaitPointerEvent()
                        val change = event.changes
                            .firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            pressed = false
                        } else {
                            change.consume()
                            val delta = change.position - lastPos
                            lastPos = change.position
                            // Drehen: Wisch links/rechts.
                            yaw = (yaw + delta.x * 0.008)
                                .coerceIn(-1.25, 1.25)
                            // Blick folgt dem Finger.
                            gaze = Offset(
                                ((change.position.x / size.width) - 0.5f)
                                    .coerceIn(-0.5f, 0.5f),
                                ((change.position.y / size.height) - 0.5f)
                                    .coerceIn(-0.5f, 0.5f)
                            )
                            // Streicheln: Wisch-Strecke zählen.
                            stroke += delta.getDistance()
                            when (PersonalityLogic.petLevel(stroke)) {
                                PersonalityLogic.PetLevel.HAPPY ->
                                    if (!petFired) {
                                        petFired = true
                                        sleepy = true
                                        onPetState.value()
                                    }
                                PersonalityLogic.PetLevel.TRICK ->
                                    if (!trickFired) {
                                        trickFired = true
                                        trickStart = timeSec
                                        onTrickState.value()
                                    }
                                PersonalityLogic.PetLevel.NONE -> Unit
                            }
                        }
                    }
                    dragging = false
                    sleepy = false
                    // Kurzer Tipp ohne Strecke = Antippen.
                    if (stroke < 24.0) onTapState.value()
                }
            }
        }
    ) {
        val fit = fitFigure(
            figureBounds(figure), size.width, size.height,
            paddingFraction = 0.10f
        )
        val breathe = 1.0 + sin(timeSec * 1.7) * 0.018
        val blink = (timeSec % 3.7) > 3.55 || sleepy
        val trickT = ((timeSec - trickStart) / 0.9)
            .coerceIn(0.0, 1.0)
        val trickActive = timeSec - trickStart < 0.9
        val hop = if (trickActive) {
            abs(sin(trickT * Math.PI)) * fit.radius * 0.55f
        } else {
            abs(sin(timeSec * 2.1)) * fit.radius * 0.05f
        }
        // Trick-Animation je Persönlichkeit: nur Bewegung,
        // das Aussehen bleibt die konfigurierte Gestalt.
        val spin = if (trickActive) {
            when (personality.trickStyle) {
                TrickStyle.SPIN -> (trickT * 360.0).toFloat()
                TrickStyle.SWAY ->
                    (sin(trickT * Math.PI * 2) * 24.0).toFloat()
                TrickStyle.BOUNCE ->
                    (sin(trickT * Math.PI * 2) * 10.0).toFloat()
            }
        } else {
            0f
        }
        val center = Offset(
            fit.centerX + gaze.x * fit.radius * 0.35f,
            fit.centerY - hop.toFloat()
        )
        // Bodenschatten: verankert den Wusel im Raum.
        val shadowWidth = fit.radius * 1.55f *
            (1f - (hop / (fit.radius * 2.2f)).toFloat()
                .coerceIn(0f, 0.35f))
        drawOval(
            color = Color.Black.copy(alpha = 0.20f),
            topLeft = Offset(
                fit.centerX - shadowWidth / 2f,
                fit.centerY + fit.radius * 1.02f
            ),
            size = Size(shadowWidth, fit.radius * 0.30f)
        )
        val scaleX = cos(yaw).toFloat().coerceAtLeast(0.38f)
        val faceShift = (sin(yaw) * fit.radius * 0.30).toFloat()
        translate(left = faceShift, top = 0f) {
            scale(
                scaleX = scaleX,
                scaleY = breathe.toFloat(),
                pivot = center
            ) {
                rotate(degrees = spin, pivot = center) {
                    drawFigure(
                        figure = if (blink) {
                            figure.copy(eyes = Eyes.SLEEPY)
                        } else {
                            figure
                        },
                        center = center,
                        radius = fit.radius,
                        wobble = sin(timeSec * 2.1).toFloat() * 0.5f
                    )
                }
            }
        }
        if (sleepy) {
            // Schlaf-Herzchen über dem Kopf.
            drawCircle(
                Color(0xFFFF8FA3).copy(alpha = 0.9f),
                fit.radius * 0.10f,
                Offset(
                    center.x + fit.radius * 0.55f,
                    center.y - fit.radius * 1.25f
                )
            )
        }
    }
}
