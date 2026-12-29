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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.CameraMode
import com.github.shaeusler15.wuselfang.core.ThreeDControlMode
import com.github.shaeusler15.wuselfang.core.ControlMode
import com.github.shaeusler15.wuselfang.core.ControlSettings
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.core.WarmPalette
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
 * - Unten nur Steuerung (v0.12.4, Papas Handy/kleine
 *   Auflösung): Kamera + Abbrechen sind kleine Icon-Knöpfe
 *   in der Kopfzeile statt gestapelter Pillen unten in der
 *   Mitte, Flitz/Hinweis kompakt – die Joystick-Fläche in
 *   der unteren Hälfte bleibt maximal frei.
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
    threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    onCycleThreeDControl: (() -> Unit)? = null,
    onLookDrag: (Double) -> Unit = {},
    arena: @Composable BoxScope.() -> Unit
) {
    val floating = controls.mode == ControlMode.FLOATING
    val twoThumbs = cameraMode == CameraMode.THREE_D &&
        threeDControlMode == ThreeDControlMode.TWO_THUMBS
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val widthDp = maxWidth.value.toInt()
        val heightDp = maxHeight.value.toInt()
        val landscape = ResponsiveLogic.isLandscape(widthDp, heightDp)
        val compact = ResponsiveLogic.compactGameHud(
            widthDp, heightDp, LocalDensity.current.fontScale
        )
        val diameter = ResponsiveLogic.arenaDiameterDp(
            widthDp, heightDp, landscape
        ).dp

        if (!landscape) {
            // Close-button fix (v0.21.0): the header used to sit
            // under the full-screen floating joystick layer,
            // whose awaitFirstDown consumed the tap before the
            // close/camera buttons underneath could click.
            // The header is now drawn after (above) that layer,
            // like in landscape; a measured spacer keeps the
            // arena below it. Non-button header areas have no
            // pointer input, so steering still passes through.
            val density = LocalDensity.current
            var headerHeight by remember {
                mutableStateOf(96.dp)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(
                        modifier = Modifier.height(
                            headerHeight + 4.dp
                        )
                    )
                    // Arena direkt unter der Kopfzeile, fast
                    // randlos; der Rest unten ist Daumenzone.
                    // Arena füllt den Platz zwischen Kopfzeile
                    // und Daumenzone (v0.18.5, Rechteck).
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(
                                start = 4.dp, end = 4.dp,
                                top = 2.dp, bottom = 132.dp
                            )
                    ) {
                        arena()
                    }
                    if (!floating) {
                        ControlsRow(
                            joystickSide, joystickValue,
                            dashReady, dashRemainingSeconds, onDash,
                            controls.sensitivity, onSwipeDash,
                            compact = compact
                        )
                    }
                }
                if (twoThumbs || floating) {
                    if (twoThumbs) {
                        TwoThumbLayer(
                            value = joystickValue,
                            sensitivity = controls.sensitivity,
                            onSwipeDash = onSwipeDash,
                            onLookDrag = onLookDrag,
                            roundKey = roundKey,
                            compact = compact
                        )
                    } else {
                        FloatingJoystickLayer(
                            value = joystickValue,
                            sensitivity = controls.sensitivity,
                            onSwipeDash = onSwipeDash,
                            hintOnLeft =
                                joystickSide == JoystickSide.LEFT,
                            roundKey = roundKey,
                            hintBottomPadding = 14.dp,
                            compact = compact
                        )
                    }
                    // Dash-Button über der Steuer-Ebene, Ecke
                    // gegenüber der Joystick-Seite.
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
                                start = 12.dp, end = 12.dp,
                                bottom = 14.dp
                            )
                    ) {
                        DashButton(
                            ready = dashReady,
                            remainingSeconds = dashRemainingSeconds,
                            onDash = onDash,
                            compact = compact
                        )
                    }
                }
                GameHeader(
                    hud = hud,
                    pills = pills,
                    hintText = hintText,
                    hintAlert = hintAlert,
                    parentTimerText = parentTimerText,
                    parentTimerAlert = parentTimerAlert,
                    compact = compact,
                    cameraMode = cameraMode,
                    onToggleCamera = onToggleCamera,
                    threeDControlMode = threeDControlMode,
                    onCycleThreeDControl =
                        onCycleThreeDControl,
                    exitLabel = exitLabel,
                    onExit = onExit,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(
                            start = 8.dp, end = 8.dp, top = 4.dp
                        )
                        .onSizeChanged { size ->
                            headerHeight = with(density) {
                                size.height.toDp()
                            }
                        }
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                // Arena maximal, mittig; Overlays halbtransparent.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                ) {
                    arena()
                }
                if (twoThumbs) {
                    TwoThumbLayer(
                        value = joystickValue,
                        sensitivity = controls.sensitivity,
                        onSwipeDash = onSwipeDash,
                        onLookDrag = onLookDrag,
                        roundKey = roundKey,
                        compact = compact
                    )
                } else if (floating) {
                    FloatingJoystickLayer(
                        value = joystickValue,
                        sensitivity = controls.sensitivity,
                        onSwipeDash = onSwipeDash,
                        hintOnLeft =
                            joystickSide == JoystickSide.LEFT,
                        roundKey = roundKey,
                        hintBottomPadding = 10.dp,
                        compact = compact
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
                    compact = compact,
                    cameraMode = cameraMode,
                    onToggleCamera = onToggleCamera,
                    threeDControlMode = threeDControlMode,
                    onCycleThreeDControl = onCycleThreeDControl,
                    exitLabel = exitLabel,
                    onExit = onExit,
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
                            modifier = Modifier.size(
                                if (compact) 104.dp else 120.dp
                            ),
                            sensitivity = controls.sensitivity,
                            onSwipeDash = onSwipeDash
                        )
                    } else if (joystickSide ==
                        JoystickSide.RIGHT
                    ) {
                        DashButton(
                            ready = dashReady,
                            remainingSeconds = dashRemainingSeconds,
                            onDash = onDash,
                            compact = compact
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
                            onDash = onDash,
                            compact = compact
                        )
                    } else if (!floating) {
                        Joystick(
                            value = joystickValue,
                            modifier = Modifier.size(
                                if (compact) 104.dp else 120.dp
                            ),
                            sensitivity = controls.sensitivity,
                            onSwipeDash = onSwipeDash
                        )
                    }
                }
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
    compact: Boolean = false,
    cameraMode: CameraMode = CameraMode.DEFAULT,
    onToggleCamera: (() -> Unit)? = null,
    threeDControlMode: ThreeDControlMode =
        ThreeDControlMode.DEFAULT,
    onCycleThreeDControl: (() -> Unit)? = null,
    exitLabel: String? = null,
    onExit: (() -> Unit)? = null,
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
                        .background(Color.White.copy(alpha = WarmPalette.SURFACE_ALPHA))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                } else {
                    Modifier
                }
            ),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            // Top-aligned so the camera/close buttons keep
            // a fixed position even when the pills wrap to
            // more rows during a round.
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
        // The 3D-control button sits at the far left, not
        // between camera and close: it only appears in 3D
        // mode, and inserting it next to the camera used to
        // shift the camera button left by one button width.
        // Repeated taps on the same spot then hit the
        // 3D-control button instead, so the camera seemed
        // stuck in 3D instead of cycling on endlessly.
        // At the far left it only shrinks the pill row;
        // camera and close stay anchored at the right edge.
        if (cameraMode == CameraMode.THREE_D &&
            onCycleThreeDControl != null
        ) {
            HeaderIconButton(
                text = threeDControlMode.emoji,
                description = "3D-Steuerung: " +
                    threeDControlMode.displayName,
                tag = "three_d_control_button",
                onClick = onCycleThreeDControl
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f)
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
        // Kamera + Abbrechen als Icon-Knöpfe oben (v0.12.4):
        // unten bleibt die Joystick-Fläche frei.
        if (onToggleCamera != null) {
            HeaderIconButton(
                text = cameraMode.emoji,
                description = "Kamera: ${cameraMode.displayName}",
                tag = "camera_button",
                onClick = onToggleCamera
            )
        }
        if (exitLabel != null && onExit != null) {
            HeaderIconButton(
                text = "✕",
                description = exitLabel,
                tag = "exit_button",
                onClick = onExit
            )
        }
        }
        // Rollen-Hinweis dezent als schmale Zeile.
        Text(
            hintText,
            fontSize = if (compact) 13.sp else 15.sp,
            fontWeight = FontWeight.Bold,
            color = if (hintAlert) {
                Color(0xFFB3261E)
            } else {
                Color(0xFF2E7D4F)
            },
            textAlign = TextAlign.Center,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(
                    if (hintAlert) {
                        Color(0xFFFFE0E0).copy(alpha = WarmPalette.SURFACE_ALPHA)
                    } else {
                        Color(0xFFEAF7E3).copy(alpha = WarmPalette.SURFACE_ALPHA)
                    }
                )
                .padding(
                    horizontal = 8.dp,
                    vertical = if (compact) 2.dp else 3.dp
                )
        )
    }
}

/**
 * Kleiner runder Icon-Knopf in der Kopfzeile (v0.12.4):
 * Kamera wechseln / Abbrechen, 48 dp Touch-Ziel, nimmt
 * unten keine Joystick-Fläche weg.
 */
@Composable
private fun HeaderIconButton(
    text: String,
    description: String,
    tag: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = WarmPalette.BUTTON_ALPHA))
            .border(1.5.dp, Color(0xFFB8E4C0), CircleShape)
            .clickable { onClick() }
            .testTag(tag)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, fontSize = 24.sp)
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
    onSwipeDash: (Vec2) -> Unit,
    compact: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (joystickSide == JoystickSide.LEFT) {
            Joystick(
                value = joystickValue,
                modifier = Modifier.size(
                    if (compact) 104.dp else 120.dp
                ),
                sensitivity = sensitivity,
                onSwipeDash = onSwipeDash
            )
            Spacer(modifier = Modifier.weight(1f))
            DashButton(
                ready = dashReady,
                remainingSeconds = dashRemainingSeconds,
                onDash = onDash,
                compact = compact
            )
        } else {
            DashButton(
                ready = dashReady,
                remainingSeconds = dashRemainingSeconds,
                onDash = onDash,
                compact = compact
            )
            Spacer(modifier = Modifier.weight(1f))
            Joystick(
                value = joystickValue,
                modifier = Modifier.size(
                    if (compact) 104.dp else 120.dp
                ),
                sensitivity = sensitivity,
                onSwipeDash = onSwipeDash
            )
        }
    }
}
