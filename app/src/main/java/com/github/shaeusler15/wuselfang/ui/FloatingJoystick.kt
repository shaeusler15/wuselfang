package com.github.shaeusler15.wuselfang.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.github.shaeusler15.wuselfang.core.ControlLogic
import com.github.shaeusler15.wuselfang.core.ControlMode
import com.github.shaeusler15.wuselfang.core.JoystickHintLogic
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
 *
 * Zu Rundenbeginn zeigt eine dezente Joystick-Fläche in der
 * Daumenzone, wo der Daumen hin darf (v0.7.2, Simons Feedback:
 * intuitiver für Neulinge). Beim ersten Aufsetzen geht sie in
 * den echten Joystick an der Daumenposition über und bleibt
 * für den Rest der Runde weg.
 */
@Composable
fun FloatingJoystickLayer(
    value: MutableState<Vec2>,
    sensitivity: Float,
    onSwipeDash: (Vec2) -> Unit,
    modifier: Modifier = Modifier,
    /** Hinweisfläche links (true) oder rechts in der Daumenzone. */
    hintOnLeft: Boolean = false,
    /** Neue Runde = neuer Schlüssel, Hinweis darf wieder zeigen. */
    roundKey: Any = Unit,
    /** Abstand unten, damit der Hinweis nichts überlappt. */
    hintBottomPadding: androidx.compose.ui.unit.Dp = 30.dp,
    compact: Boolean = false
) {
    var hasTouched by remember(roundKey) { mutableStateOf(false) }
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
                        hasTouched = true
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
        if (JoystickHintLogic.shouldShow(
                ControlMode.FLOATING, hasTouched
            )
        ) {
            JoystickHintArea(
                compact = compact,
                modifier = Modifier
                    .align(
                        if (hintOnLeft) {
                            Alignment.BottomStart
                        } else {
                            Alignment.BottomEnd
                        }
                    )
                    .padding(
                        start = 16.dp, end = 16.dp,
                        bottom = hintBottomPadding
                    )
            )
        }
    }
}

/**
 * Dezente Joystick-Fläche als Starthilfe: Basis-Kreis mit Knopf
 * wie der echte Joystick, nur transparenter und sanft pulsierend,
 * dazu ein kurzer Hinweis. Fängt keine Berührungen ab – der
 * Daumen darf direkt hier (oder überall unten) aufsetzen.
 */
@Composable
private fun JoystickHintArea(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val transition = rememberInfiniteTransition(label = "joystickHint")
    val pulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "joystickHintAlpha"
    )
    Column(
        modifier = modifier.alpha(pulse),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Text über dem Kreis, damit unten nichts überlappt
        // (v0.7.4: Hinweis vs. Abbrechen-Pille).
        Text(
            text = if (compact) {
                "👍 Ziehen"
            } else {
                "👍 Daumen hierher & ziehen"
            },
            fontSize = if (compact) 12.sp else 14.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2E7D4F),
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
        Box(
            modifier = Modifier
                .size(if (compact) 76.dp else 92.dp)
                .clip(CircleShape)
                .background(Color(0xFFD8F3DC).copy(alpha = 0.55f))
                .border(
                    3.dp, Color(0xFF8FD694).copy(alpha = 0.8f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 34.dp else 42.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.85f))
                    .border(
                        3.dp, Color(0xFF2E7D4F).copy(alpha = 0.7f),
                        CircleShape
                    )
            )
        }
    }
}
