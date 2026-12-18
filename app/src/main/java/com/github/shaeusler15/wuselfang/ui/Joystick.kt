package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.github.shaeusler15.wuselfang.core.Vec2
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Analoger Joystick: leicht drücken = schleichen, voll drücken = rennen.
 * Schreibt den Vektor (-1..1) in [value].
 */
@Composable
fun Joystick(value: MutableState<Vec2>, modifier: Modifier = Modifier) {
    var knob by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier
            .size(152.dp)
            .clip(CircleShape)
            .background(Color(0xFFEAF7E3))
            .border(3.dp, Color(0xFF8FD694), CircleShape)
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
                    value.value = Vec2.ZERO
                }

                // Direkt auf Berührung reagieren (auch Tippen + Halten in
                // eine Richtung), nicht erst nach Drag-Schwelle.
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown()
                        down.consume()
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
            },
        contentAlignment = Alignment.Center
    ) {
        // Mittelpunkt-Markierung
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(Color(0xFFB8E4C0))
        )
        // Knopf
        Box(
            modifier = Modifier
                .offset { IntOffset(knob.x.roundToInt(), knob.y.roundToInt()) }
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(3.dp, Color(0xFF57A773), CircleShape)
        )
    }
}
