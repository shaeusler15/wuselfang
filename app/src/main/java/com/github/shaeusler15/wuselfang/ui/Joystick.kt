package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.github.shaeusler15.wuselfang.core.Vec2
import kotlin.math.min

/**
 * Analoger Joystick: leicht drücken = schleichen, voll drücken = rennen.
 * Schreibt den Vektor (-1..1) in [value].
 *
 * Bewusst als ein einziges Element mit Canvas-Zeichnung gebaut (keine
 * Kind-Elemente), damit Berührungen garantiert hier ankommen. Reagiert
 * sofort auf Berührung, auch bei Tippen + Halten in eine Richtung.
 */
@Composable
fun Joystick(value: MutableState<Vec2>, modifier: Modifier = Modifier) {
    var knob by remember { mutableStateOf(Offset.Zero) }
    var touched by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(152.dp)
            .pointerInput(Unit) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxOffset = min(size.width, size.height) / 2f * 0.62f

                fun update(position: Offset) {
                    val delta = position - center
                    val length = delta.getDistance()
                    val clamped = if (length > maxOffset && length > 0f) {
                        delta * (maxOffset / length)
                    } else {
                        delta
                    }
                    knob = clamped
                    value.value = Vec2(
                        (clamped.x / maxOffset).toDouble(),
                        (clamped.y / maxOffset).toDouble()
                    )
                }

                fun reset() {
                    knob = Offset.Zero
                    touched = false
                    value.value = Vec2.ZERO
                }

                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown()
                        down.consume()
                        touched = true
                        update(down.position)
                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                pressed = false
                            } else {
                                change.consume()
                                update(change.position)
                            }
                        }
                        reset()
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.size(152.dp)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f
            // Basis
            drawCircle(
                color = if (touched) Color(0xFFD8F3DC) else Color(0xFFEAF7E3),
                radius = radius - 2f,
                center = center
            )
            drawCircle(
                color = Color(0xFF8FD694),
                radius = radius - 3f,
                center = center,
                style = Stroke(width = 6f)
            )
            // Mittelpunkt-Markierung
            drawCircle(Color(0xFFB8E4C0), radius = 14f, center = center)
            // Knopf
            val knobCenter = center + knob
            drawCircle(Color.White, radius = radius * 0.42f, center = knobCenter)
            drawCircle(
                color = if (touched) Color(0xFF2E7D4F) else Color(0xFF57A773),
                radius = radius * 0.42f,
                center = knobCenter,
                style = Stroke(width = 6f)
            )
        }
    }
}
