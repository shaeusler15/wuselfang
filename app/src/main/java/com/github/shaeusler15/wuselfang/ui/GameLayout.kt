package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.ControlMode
import com.github.shaeusler15.wuselfang.core.ControlSettings
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.data.JoystickSide

/**
 * Spiel-Layout, Mobile First (docs/LAYOUT.md), v0.7.4 nach
 * Simons Screenshot-Feedback:
 *
 * - Kompakte Kopfzeile oben (eine Zeile: Restzeit, Platz,
 *   Modus/Modifier klein integriert, Eltern-Timer falls
 *   aktiv; darunter dezent der Rollen-Hinweis) statt
 *   gestapelter Pillen-Zeilen + großem Banner. Den Abstand
 *   zur Statusleiste hält die Safe Area an der Wurzel.
 * - Arena maximal groß (ResponsiveLogic.arenaDiameterDp):
 *   Hochformat fast volle Breite, direkt unter der
 *   Kopfzeile ausgerichtet (nicht vertikal mittig), unten
 *   bleibt die Daumenzone für Steuerung/Abbrechen frei.
 *   Querformat/Foldable: kleinere Seite maximal, Kopfzeile
 *   und Steuerung als halbtransparentes Overlay in den
 *   Ecken, damit kein Spielfeld-Abschnitt verdeckt wird.
 * - Unten überlappt nichts: Joystick-Hinweis/Flitz in den
 *   Ecken über der Abbrechen-Pille in der Mitte.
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
    /** Eltern-Timer „⏰ 12:34“, falls im Eltern-Modus aktiv. */
    parentTimerText: String? = null,
    parentTimerAlert: Boolean = false,
    /** Kamera pro Spieler (v0.9.0), im Spiel umschaltbar. */
    cameraMode: CameraMode = CameraMode.DEFAULT,
    onToggleCamera: (() -> Unit)? = null,
    arena: @Composable BoxScope.() -> Unit
) {
    val floating = controls.mode == ControlMode.FLOATING
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth.value.toInt()
        val heightDp = maxHeight.value.toInt()
        val landscape = ResponsiveLogic.isLandscape(widthDp, heightDp)
        val diameter = ResponsiveLogic.arenaDiameterDp(
            widthDp, heightDp, landscape
        ).dp

        if (!landscape) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    GameHeader(
                        hud = hud,
                        pills = pills,
                        hintText = hintText,
                        hintAlert = hintAlert,
                        parentTimerText = parentTimerText,
                        parentTimerAlert = parentTimerAlert,
                        modifier = Modifier.padding(
                            start = 12.dp, end = 12.dp, top = 6.dp
                        )
                    )
                    // Arena direkt unter der Kopfzeile, fast
                    // randlos; der Rest unten ist Daumenzone.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(modifier = Modifier.size(diameter)) {
                            arena()
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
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
                        roundKey = roundKey,
                        // Über der Abbrechen-Pille, kein Überlappen.
                        hintBottomPadding = 64.dp
                    )
                    // Dash-Button über der Steuer-Ebene, Ecke
                    // gegenüber der Joystick-Seite, ebenfalls
                    // über der Abbrechen-Pille.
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
                                start = 16.dp, end = 16.dp,
                                bottom = 64.dp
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
                CameraPill(cameraMode, onToggleCamera)
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                // Arena maximal, mittig; Overlays halbtransparent.
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(diameter)
                ) {
                    arena()
                }
                if (floating) {
                    FloatingJoystickLayer(
                        value = joystickValue,
                        sensitivity = controls.sensitivity,
                        onSwipeDash = onSwipeDash,
                        hintOnLeft =
                            joystickSide == JoystickSide.LEFT,
                        roundKey = roundKey,
                        hintBottomPadding = 12.dp
                    )
                }
                // Kompakte Kopfzeile als Overlay oben, dezent
                // durchscheinend, damit die Arena sichtbar bleibt.
                GameHeader(
                    hud = hud,
                    pills = pills,
                    hintText = hintText,
                    hintAlert = hintAlert,
                    parentTimerText = parentTimerText,
                    parentTimerAlert = parentTimerAlert,
                    overlay = true,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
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
                CameraPill(cameraMode, onToggleCamera)
            }
        }
    }
}

/**
 * Kompakte Spiel-Kopfzeile (v0.7.4): eine Zeile mit Restzeit,
 * Platz, Modus/Modifier (klein integriert) und Eltern-Timer,
 * darunter dezent der Rollen-Hinweis als schmale Zeile statt
 * großem Banner-Block. Im Querformat als halbtransparentes
 * Overlay über der Arena.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameHeader(
    hud: @Composable () -> Unit,
    pills: @Composable () -> Unit,
    hintText: String,
    hintAlert: Boolean,
    parentTimerText: String?,
    parentTimerAlert: Boolean,
    overlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (overlay) {
                    Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                } else {
                    Modifier
                }
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            hud()
            pills()
            if (parentTimerText != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (parentTimerAlert) {
                                Color(0xFFF9DEDC)
                            } else {
                                Color(0xFFEAF7E3)
                            }
                        )
                        .border(
                            1.5.dp,
                            if (parentTimerAlert) {
                                Color(0xFFF2B8B5)
                            } else {
                                Color(0xFFB8E4C0)
                            },
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        parentTimerText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF3B2F2F)
                    )
                }
            }
        }
        // Rollen-Hinweis dezent als schmale Zeile.
        Text(
            hintText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = if (hintAlert) {
                Color(0xFFB3261E)
            } else {
                Color(0xFF2E7D4F)
            },
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (hintAlert) {
                        Color(0xFFFFE0E0).copy(alpha = 0.85f)
                    } else {
                        Color(0xFFEAF7E3).copy(alpha = 0.85f)
                    }
                )
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Kamera-Knopf (v0.9.0): klein, Daumen-nah über der
 * Abbrechen-Pille unten in der Mitte, schaltet zwischen
 * Totale und Nah dran um. Liegt über der Steuer-Ebene,
 * damit der Floating Joystick ihn nicht schluckt.
 */
@Composable
private fun BoxScope.CameraPill(
    cameraMode: CameraMode,
    onToggleCamera: (() -> Unit)?
) {
    if (onToggleCamera == null) return
    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .border(
                1.5.dp, Color(0xFFB8E4C0), RoundedCornerShape(16.dp)
            )
    ) {
        TextButton(onClick = onToggleCamera) {
            Text(
                "Kamera: ${cameraMode.displayName}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D4F)
            )
        }
    }
}

/** Abbrechen/Verlassen unten in der Mitte zwischen den Daumen. */
@Composable
private fun BoxScope.ExitPill(
    exitLabel: String?,
    onExit: (() -> Unit)?
) {
    if (exitLabel != null && onExit != null) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.9f))
        ) {
            TextButton(onClick = onExit) { Text(exitLabel) }
        }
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
            .padding(start = 16.dp, end = 16.dp, bottom = 56.dp),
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
