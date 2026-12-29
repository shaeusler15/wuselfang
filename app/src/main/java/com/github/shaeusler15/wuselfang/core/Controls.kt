package com.github.shaeusler15.wuselfang.core

import kotlin.math.hypot
import kotlin.math.pow

/**
 * Steuerung (v0.7.1, Simons Entscheidung „Floating Joystick +
 * Wisch-Dash bauen“).
 *
 * - [ControlMode.FLOATING] ist der neue Standard: Daumen irgendwo
 *   auf die untere Bildschirmhälfte legen, der Joystick entsteht
 *   dort, Ziehen bewegt analog, Loslassen = stehen. Ein schneller
 *   Wisch mit dem Steuer-Daumen löst den Dash (Flitz) in
 *   Wischrichtung aus; der Dash-Button bleibt zusätzlich.
 * - [ControlMode.FIXED] ist das bisherige Verhalten: fester
 *   Joystick links/rechts plus Feld-Touch als Alternative.
 *   Die alte Feld-Touch-Steuerung geht im Floating-Modus im
 *   Floating Joystick auf (dort ist das ganze Feld Steuerzone)
 *   und bleibt nur im festen Modus bestehen.
 *
 * Der Input-Vektor und der Dash gehen wie bisher ins Protokoll,
 * Multiplayer (Client/Host/Training) bleibt unverändert.
 */
enum class ControlMode { FLOATING, FIXED }

data class ControlSettings(
    val mode: ControlMode = ControlMode.FLOATING,
    /** 0.6 = gemütlich (viel Weg), 1.6 = flott (wenig Weg). */
    val sensitivity: Float = 1.0f
) {
    fun sanitized(): ControlSettings = copy(
        sensitivity = sensitivity.coerceIn(
            MIN_SENSITIVITY, MAX_SENSITIVITY
        )
    )

    companion object {
        const val MIN_SENSITIVITY = 0.6f
        const val MAX_SENSITIVITY = 1.6f

        /** Aus gespeicherten Werten; kaputt/fehlend = Standard. */
        fun fromStored(modeName: String?, sensitivity: Float):
            ControlSettings = ControlSettings(
            mode = ControlMode.entries.firstOrNull {
                it.name == modeName
            } ?: ControlMode.FLOATING,
            sensitivity = sensitivity
        ).sanitized()
    }
}

/**
 * Welcher Input zählt: Joystick (floating oder fest) schlägt
 * Feld-Touch, solange er nennenswert ausgelenkt ist. Vorher an
 * vier Stellen in der UI dupliziert (Refactoring v0.7.1).
 */
fun preferredInput(joystick: Vec2, arenaTouch: Vec2): Vec2 =
    if (joystick.length > 0.05) joystick else arenaTouch

/**
 * Joystick-Hinweisfläche zu Rundenbeginn (v0.7.2, Simons
 * Feedback): Wer das Floating-Konzept nicht kennt, sieht erst
 * eine dezente Joystick-Fläche in der Daumenzone. Sobald der
 * Daumen einmal aufgesetzt hat, verschwindet sie für den Rest
 * der Runde. Im festen Modus gibt es sie nicht (dort steht der
 * Joystick ohnehin fest da).
 */
object JoystickHintLogic {
    fun shouldShow(mode: ControlMode, hasTouchedThisRound: Boolean):
        Boolean = mode == ControlMode.FLOATING && !hasTouchedThisRound
}

/**
 * Effekt-Vorschau im Editor (v0.7.2): Antippen eines Effekts
 * spielt sofort Animation + Sound – auch erneutes Antippen
 * desselben Effekts. Darum zählt jeder Tipp den Trigger hoch,
 * unabhängig davon, ob sich die Auswahl geändert hat.
 */
object EffectPreviewLogic {
    fun triggerOnSelect(currentTrigger: Int): Int = currentTrigger + 1
}

/** Ein Berührpunkt mit Zeitstempel für die Wisch-Erkennung. */
data class TouchSample(val timeMs: Long, val x: Float, val y: Float)

object ControlLogic {

    /** Kleine Totzone gegen Zittern (Anteil des Joystick-Radius). */
    const val DEAD_ZONE = 0.12

    /** Kurven-Exponent > 1: fein bei wenig Ausschlag. */
    const val CURVE_EXPONENT = 1.35

    /**
     * Joystick vector from thumb offset (px) and radius (px).
     *
     * Sensitivity statement (v0.21.0): the intention was
     * "higher sensitivity = less travel for full speed, lower
     * sensitivity = more travel and finer control". The old
     * implementation multiplied the deflection by the
     * sensitivity before the curve, so at low sensitivity the
     * visual edge of the joystick only reached about 44% speed
     * (0.6 sensitivity) and full speed was unreachable, because
     * the knob cannot travel past its visual edge. Only the
     * fastest setting felt as expected.
     *
     * Fix and recommendation: keep sensitivity as a curve /
     * reach setting, never as a speed cap. The curve value at
     * the visual edge is normalized to exactly 1 for every
     * sensitivity, so the edge always means full speed. High
     * sensitivity still reaches full speed before the edge;
     * low sensitivity stays finer in the middle and only
     * reaches full speed at the edge.
     */
    fun joystickVector(
        dx: Double,
        dy: Double,
        radiusPx: Double,
        sensitivity: Float = 1.0f
    ): Vec2 {
        if (radiusPx <= 0.0) return Vec2.ZERO
        val sens = sensitivity.toDouble().coerceIn(
            ControlSettings.MIN_SENSITIVITY.toDouble(),
            ControlSettings.MAX_SENSITIVITY.toDouble()
        )
        fun curve(raw: Double): Double {
            if (raw <= DEAD_ZONE) return 0.0
            val scaled = ((raw - DEAD_ZONE) / (1.0 - DEAD_ZONE))
                .coerceIn(0.0, 1.0)
            return scaled.pow(CURVE_EXPONENT)
        }
        val length = hypot(dx, dy)
        if (length == 0.0) return Vec2.ZERO
        val deflection = length / radiusPx
        val edgeValue = curve(sens)
        val strength = if (edgeValue > 0.0) {
            (curve(deflection * sens) / edgeValue)
                .coerceIn(0.0, 1.0)
        } else {
            0.0
        }
        if (strength <= 0.0) return Vec2.ZERO
        return Vec2(dx / length * strength, dy / length * strength)
    }

    /**
     * Wisch-Erkennung als reine Funktion: Ein schneller Wisch ist
     * eine Bewegung, die im kurzen Zeitfenster am Ende der
     * Berührung genug Strecke mit genug Geschwindigkeit zurücklegt.
     * Normales Steuern (langsam ziehen, Richtung wechseln) bleibt
     * unter den Schwellen und löst keinen Dash aus.
     *
     * Schwellen kommen in px bzw. px/s von der UI (dort aus dp
     * umgerechnet), damit die Logik display-unabhängig testbar ist.
     * Rückgabe: normierte Wischrichtung oder null.
     */
    fun detectSwipe(
        samples: List<TouchSample>,
        minDistancePx: Float,
        minVelocityPxPerSec: Float,
        windowMs: Long = 180
    ): Vec2? {
        if (samples.size < 2) return null
        val last = samples.last()
        val windowStart = samples.firstOrNull {
            last.timeMs - it.timeMs <= windowMs
        } ?: return null
        val dtMs = last.timeMs - windowStart.timeMs
        if (dtMs <= 0) return null
        val dx = (last.x - windowStart.x).toDouble()
        val dy = (last.y - windowStart.y).toDouble()
        val distance = hypot(dx, dy)
        if (distance < minDistancePx) return null
        val velocity = distance / (dtMs / 1000.0)
        if (velocity < minVelocityPxPerSec) return null
        return Vec2(dx / distance, dy / distance)
    }
}
