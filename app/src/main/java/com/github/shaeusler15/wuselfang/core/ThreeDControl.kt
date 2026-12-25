package com.github.shaeusler15.wuselfang.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * 3D-Steuerung (v0.15.0, Simons Feedback): Die Kamera
 * schwenkte zu schnell und unberechenbar, und der Joystick
 * wirkte weltfest statt relativ zur Blickrichtung.
 * Jetzt gibt es vier wählbare Arten (siehe
 * docs/3D-STEUERUNG.md), Standard ist „Ruhig“.
 *
 * In allen Arten gilt: Joystick hoch = von der Kamera weg
 * (Bildschirm-oben), Joystick rechts = Bildschirm-rechts.
 * Die Eingabe wird dafür in Weltkoordinaten gedreht
 * ([screenInputToWorld]); Dash/Wisch-Dash nutzen dieselbe
 * Drehung, damit alles vorhersehbar bleibt.
 */
enum class ThreeDControlMode(
    val label: String,
    val emoji: String,
    val description: String
) {
    CALM(
        "Ruhig", "🧭",
        "Kamera folgt der Laufrichtung ganz sanft"
    ),
    FIXED(
        "Fest", "🗺️",
        "Kamera bleibt fest, wie die Totale in 3D"
    ),
    FREE(
        "Frei", "🎥",
        "Mit Wisch auf der Arena Kamera drehen"
    ),
    TWO_THUMBS(
        "Zwei Daumen", "🎮",
        "Links laufen, rechts gucken – wie PUBG"
    );

    val displayName: String get() = "$label $emoji"

    /** Schnellwechsel im Spiel schaltet reihum weiter. */
    fun toggled(): ThreeDControlMode =
        entries[(ordinal + 1) % entries.size]

    companion object {
        val DEFAULT = CALM

        fun fromStored(name: String?): ThreeDControlMode =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

object ThreeDControlLogic {

    /** Feste Blickrichtung (Bildschirm-oben = Welt-Norden). */
    const val FIXED_HEADING_RAD = -Math.PI / 2.0

    /**
     * Ruhig: starke Dämpfung. Zeitkonstante der
     * exponentiellen Glättung (1/s) – klein = träge/ruhig.
     * Vorher 3,5 (zu schnell, Simons Feedback).
     */
    const val CALM_DAMPING_PER_SECOND = 1.1

    /** Ruhig: maximale Drehgeschwindigkeit (~63°/s). */
    const val CALM_MAX_TURN_RAD_PER_SECOND = 1.1

    /**
     * Ruhig: Totzone – kleine Richtungsänderungen drehen
     * die Kamera gar nicht (kein Zittern beim Zickzack).
     */
    const val CALM_DEAD_ZONE_RAD = 0.14

    /** Unter dieser Geschwindigkeit bleibt die Kamera stehen. */
    const val MIN_SPEED_FOR_TURN = 3.0

    /** Frei/Zwei Daumen: Radiant pro gewischtem Pixel. */
    const val LOOK_RAD_PER_PX = 0.005

    /** Kürzester Drehweg von [fromRad] nach [toRad]. */
    fun angleDiff(fromRad: Double, toRad: Double): Double {
        var diff = (toRad - fromRad) % (2.0 * Math.PI)
        if (diff > Math.PI) diff -= 2.0 * Math.PI
        if (diff < -Math.PI) diff += 2.0 * Math.PI
        return diff
    }

    /**
     * Ruhige Kamera: folgt der Laufrichtung stark gedämpft,
     * mit Totzone und begrenzter Drehgeschwindigkeit, damit
     * Richtungswechsel nie ruckartig schwenken.
     */
    fun calmHeading(
        currentRad: Double,
        targetRad: Double,
        dtSeconds: Double
    ): Double {
        val diff = angleDiff(currentRad, targetRad)
        if (abs(diff) <= CALM_DEAD_ZONE_RAD) return currentRad
        val dt = dtSeconds.coerceIn(0.0, 0.1)
        if (dt <= 0.0) return currentRad
        val alpha = 1.0 - exp(-dt * CALM_DAMPING_PER_SECOND)
        val wanted = diff * alpha
        val maxStep = CALM_MAX_TURN_RAD_PER_SECOND * dt
        return currentRad + wanted.coerceIn(-maxStep, maxStep)
    }

    /**
     * Blickrichtung je Modus: Fest = immer Norden,
     * Frei/Zwei Daumen = vom Finger gesetzter Winkel,
     * Ruhig = gedämpft hinter der Laufrichtung her.
     */
    fun headingFor(
        mode: ThreeDControlMode,
        currentRad: Double,
        velocity: Vec2,
        dtSeconds: Double
    ): Double = when (mode) {
        ThreeDControlMode.FIXED -> FIXED_HEADING_RAD
        ThreeDControlMode.FREE,
        ThreeDControlMode.TWO_THUMBS -> currentRad
        ThreeDControlMode.CALM ->
            if (velocity.length <= MIN_SPEED_FOR_TURN) {
                currentRad
            } else {
                calmHeading(
                    currentRad,
                    kotlin.math.atan2(velocity.y, velocity.x),
                    dtSeconds
                )
            }
    }

    /**
     * Bildschirm-Eingabe (Joystick/Feld-Touch/Wisch, x =
     * rechts, y = unten) in Welt-Eingabe drehen, relativ
     * zur Blickrichtung [headingRad]. Bei fester Kamera
     * (Norden) ist das die Identität – wie in 2D.
     */
    fun screenInputToWorld(
        input: Vec2,
        headingRad: Double
    ): Vec2 {
        val forward = Vec2(cos(headingRad), sin(headingRad))
        val right = Vec2(-sin(headingRad), cos(headingRad))
        return right * input.x + forward * (-input.y)
    }

    /**
     * Frei/Zwei Daumen: Wisch nach rechts dreht den Blick
     * nach rechts (wie PUBG), Wisch nach links nach links.
     */
    fun yawAfterDrag(
        currentRad: Double,
        dragXPx: Double
    ): Double = currentRad + dragXPx * LOOK_RAD_PER_PX

    /**
     * Zwei Daumen: Welche Bildschirmhälfte gehört welchem
     * Daumen? Links = Laufen, rechts = Gucken. Die Mitte
     * gehört dem Gucken (rechter Daumen darf großzügig sein).
     */
    fun isMoveSide(xPx: Double, widthPx: Double): Boolean =
        widthPx > 0.0 && xPx < widthPx / 2.0
}
