package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.github.shaeusler15.wuselfang.core.ControlLogic
import com.github.shaeusler15.wuselfang.core.TouchSample
import com.github.shaeusler15.wuselfang.core.Vec2

/**
 * Floating Joystick (v0.7.1, neuer Standard): Daumen irgendwo auf
 * die untere Bildschirmhälfte legen – der Joystick entsteht dort,
 * Ziehen bewegt die Figur analog (Richtung + Stärke, Totzone und
 * sanfte Kurve aus [ControlLogic]), Loslassen = stehen.
 * Funktioniert einhändig links/rechts, Hoch-/Querformat und auf
 * dem Foldable auf- wie zugeklappt.
 *
 * Ein schneller Wisch mit dem Steuer-Daumen löst den Dash in
 * Wischrichtung aus ([onSwipeDash], einmal pro Berührung); der
 * Dash-Button bleibt zusätzlich bestehen und liegt über dieser
 * Ebene. Berührungen in der oberen Hälfte (HUD/Buttons) werden
 * nicht angefasst.
 */
@Composable
fun FloatingJoystickLayer(
    value: MutableState<Vec2>,
    sensitivity: Float,
    onSwipeDash: (Vec2) -> Unit,
    modifier: Modifier = Modifier
) {
    var origin by remember { mutableStateOf<Offset?>(null) }
    var current by remember { mutableStateOf(Offset.Zero) }
    val sensitivityState = rememberUpdatedState(sensitivity)
    val onSwipeDashState = rememberUpdatedState(onSwipeDash)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                val radiusPx = 64.dp.toPx()
                val minSwipeDistancePx = 64.dp.toPx()
                val minSwipeVelocityPx = 750.dp.toPx()
                awaitPointerEventScope {
                    while (true) {
                        val down = awaitFirstDown()
                        // Nur untere Bildschirmhälfte ist Steuerzone;
                        // oben gehören HUD und Buttons hin.
                        if (down.position.y < size.height * 0.42f) {
                            var pressed = true
                            while (pressed) {
                                val event = awaitPointerEvent()
                                val change = event.changes
                                    .firstOrNull { it.id == down.id }
                                if (change == null || !change.pressed) {
                                    pressed = false
                                }
                            }
                            continue
                        }
                        down.consume()
                        var base = down.position
                        origin = base
                        current = down.position
                        value.value = Vec2.ZERO
                        val samples = mutableListOf(
                            TouchSample(
                                down.uptimeMillis,
                                down.position.x, down.position.y
                            )
                        )
                        var swipeFired = false
                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes
                                .firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                pressed = false
                            } else {
                                change.consume()
                                current = change.position
                                samples += TouchSample(
                                    change.uptimeMillis,
                                    change.position.x,
                                    change.position.y
                                )
                                samples.removeAll {
                                    change.uptimeMillis - it.timeMs > 300
                                }
                                if (!swipeFired) {
                                    val swipe = ControlLogic
                                        .detectSwipe(
                                            samples,
                                            minSwipeDistancePx,
                                            minSwipeVelocityPx
                                        )
                                    if (swipe != null) {
                                        swipeFired = true
                                        onSwipeDashState.value(swipe)
                                        // Joystick am Daumen neu
                                        // verankern, damit das Steuern
                                        // danach ruhig weitergeht.
                                        base = change.position
                                        origin = base
                                        samples.clear()
                                    }
                                }
                                val delta = change.position - base
                                value.value = ControlLogic
                                    .joystickVector(
                                        delta.x.toDouble(),
                                        delta.y.toDouble(),
                                        radiusPx.toDouble(),
                                        sensitivityState.value
                                    )
                            }
                        }
                        origin = null
                        value.value = Vec2.ZERO
                    }
                }
            }
    ) {
        val base = origin
        if (base != null) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = 64.dp.toPx()
                drawCircle(
                    color = Color(0xFFD8F3DC).copy(alpha = 0.75f),
                    radius = radius,
                    center = base
                )
                drawCircle(
                    color = Color(0xFF8FD694),
                    radius = radius - 3f,
                    center = base,
                    style = Stroke(width = 6f)
                )
                val delta = current - base
                val length = delta.getDistance()
                val maxOffset = radius * 0.62f
                val knob = if (length > maxOffset && length > 0f) {
                    base + delta * (maxOffset / length)
                } else {
                    current
                }
                drawCircle(
                    Color.White.copy(alpha = 0.95f),
                    radius = radius * 0.42f,
                    center = knob
                )
                drawCircle(
                    color = Color(0xFF2E7D4F),
                    radius = radius * 0.42f,
                    center = knob,
                    style = Stroke(width = 6f)
                )
            }
        }
    }
}
