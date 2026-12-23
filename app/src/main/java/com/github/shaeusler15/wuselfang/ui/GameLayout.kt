package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.ControlMode
import com.github.shaeusler15.wuselfang.core.ControlSettings
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.data.JoystickSide

/**
 * Spiel-Layout, Mobile First (v0.7.3, docs/LAYOUT.md).
 *
 * MOBILE (Handy hoch): HUD oben nur Anzeige, Arena in der
 * Mitte, Joystick/Dash unten in den Daumenzonen.
 * LANDSCAPE (Handy quer) und LARGE quer: Arena volle Höhe,
 * HUD kompakt als Overlay oben (nur Anzeige), Joystick/
 * Flitz als Overlay in den unteren Ecken – links und rechts
 * unten sind die Daumen. Abbrechen/Verlassen sitzt als
 * kleine Pille unten in der Mitte zwischen den Daumen,
 * nicht oben im HUD.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameLayout(
    joystickSide: JoystickSide,
    joystickValue: MutableState<Vec2>,
    dashReady: Boolean,
    dashRemainingSeconds: Double,
    onDash: () -> Unit,
    hud: @Composable () -> Unit,
    pills: @Composable () -> Unit,
    hintText: String,
    hintAlert: Boolean,
    controls: ControlSettings = ControlSettings(),
    onSwipeDash: (Vec2) -> Unit = {},
    /** Neue Runde = neuer Schlüssel (Joystick-Hinweis, v0.7.2). */
    roundKey: Any = Unit,
    /** Abbrechen/Verlassen: kleine Pille unten in der Mitte. */
    exitLabel: String? = null,
    onExit: (() -> Unit)? = null,
    arena: @Composable BoxScope.() -> Unit
) {
    val floating = controls.mode == ControlMode.FLOATING
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth.value.toInt()
        val heightDp = maxHeight.value.toInt()
        val landscape = ResponsiveLogic.isLandscape(widthDp, heightDp)

        if (!landscape) {
          Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                hud()
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) { pills() }
                HintBox(hintText, hintAlert)
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    arena()
                }
                if (!floating) {
                    ControlsRow(
                        joystickSide, joystickValue,
                        dashReady, dashRemainingSeconds, onDash,
                        controls.sensitivity, onSwipeDash
                    )
                }
            }
            if (floating) {
                FloatingJoystickLayer(
                    value = joystickValue,
                    sensitivity = controls.sensitivity,
                    onSwipeDash = onSwipeDash,
                    hintOnLeft = joystickSide == JoystickSide.LEFT,
                    roundKey = roundKey
                )
                // Dash-Button über der Steuer-Ebene, Ecke
                // gegenüber der gespeicherten Joystick-Seite.
                Box(
                    modifier = Modifier
                        .align(
                            if (joystickSide == JoystickSide.LEFT) {
                                Alignment.BottomEnd
                            } else {
                                Alignment.BottomStart
                            }
                        )
                        .padding(
                            start = 14.dp, end = 14.dp,
                            bottom = 34.dp
                        )
                ) {
                    DashButton(
                        ready = dashReady,
                        remainingSeconds = dashRemainingSeconds,
                        onDash = onDash
                    )
                }
            }
            ExitPill(exitLabel, onExit)
          }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                arena()
                if (floating) {
                    FloatingJoystickLayer(
                        value = joystickValue,
                        sensitivity = controls.sensitivity,
                        onSwipeDash = onSwipeDash,
                        hintOnLeft =
                            joystickSide == JoystickSide.LEFT,
                        roundKey = roundKey
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    hud()
                    FlowRow(
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        pills()
                        HintPill(hintText, hintAlert)
                    }
                }
                // Daumenzonen: Joystick/Dash in den unteren Ecken.
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 14.dp, bottom = 10.dp)
                ) {
                    if (!floating &&
                        joystickSide == JoystickSide.LEFT
                    ) {
                        Joystick(
                            value = joystickValue,
                            sensitivity = controls.sensitivity,
                            onSwipeDash = onSwipeDash
                        )
                    } else if (joystickSide ==
                        JoystickSide.RIGHT
                    ) {
                        DashButton(
                            ready = dashReady,
                            remainingSeconds = dashRemainingSeconds,
                            onDash = onDash
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 14.dp, bottom = 10.dp)
                ) {
                    if (joystickSide == JoystickSide.LEFT) {
                        DashButton(
                            ready = dashReady,
                            remainingSeconds = dashRemainingSeconds,
                            onDash = onDash
                        )
                    } else if (!floating) {
                        Joystick(
                            value = joystickValue,
                            sensitivity = controls.sensitivity,
                            onSwipeDash = onSwipeDash
                        )
                    }
                }
                ExitPill(exitLabel, onExit)
            }
        }
    }
}

/** Abbrechen/Verlassen unten in der Mitte zwischen den Daumen. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.ExitPill(
    exitLabel: String?,
    onExit: (() -> Unit)?
) {
    if (exitLabel != null && onExit != null) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.85f))
        ) {
            TextButton(onClick = onExit) { Text(exitLabel) }
        }
    }
}

@Composable
private fun HintBox(hintText: String, hintAlert: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (hintAlert) Color(0xFFFFE0E0) else Color(0xFFEAF7E3)
            )
            .padding(vertical = 8.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            hintText, fontSize = 17.sp, fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2F2F)
        )
    }
}

@Composable
private fun HintPill(hintText: String, hintAlert: Boolean) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (hintAlert) Color(0xFFFFE0E0) else Color(0xFFEAF7E3)
            )
            .padding(vertical = 5.dp, horizontal = 12.dp)
    ) {
        Text(
            hintText, fontSize = 15.sp, fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2F2F)
        )
    }
}

@Composable
private fun ControlsRow(
    joystickSide: JoystickSide,
    joystickValue: MutableState<Vec2>,
    dashReady: Boolean,
    dashRemainingSeconds: Double,
    onDash: () -> Unit,
    sensitivity: Float,
    onSwipeDash: (Vec2) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (joystickSide == JoystickSide.LEFT) {
            Joystick(
                value = joystickValue,
                sensitivity = sensitivity,
                onSwipeDash = onSwipeDash
            )
            Spacer(modifier = Modifier.weight(1f))
            DashButton(
                ready = dashReady,
                remainingSeconds = dashRemainingSeconds,
                onDash = onDash
            )
        } else {
            DashButton(
                ready = dashReady,
                remainingSeconds = dashRemainingSeconds,
                onDash = onDash
            )
            Spacer(modifier = Modifier.weight(1f))
            Joystick(
                value = joystickValue,
                sensitivity = sensitivity,
                onSwipeDash = onSwipeDash
            )
        }
    }
}

/** HUD-Zeile, die auf schmalen Displays umbricht statt abzuschneiden. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HudFlow(content: @Composable () -> Unit) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) { content() }
}
