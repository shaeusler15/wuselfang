package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Echtes 3D als vierte Kamera-Ansicht (v0.11.0, Simons
 * Entscheidung): Kein Engine-Wechsel, kein zweites Spiel –
 * eigener kleiner 3D-Renderer (Software, Canvas) über
 * derselben Simulation/demselben Protokoll. Hier steht die
 * reine Kamera-/Projektions-Mathe, gezeichnet wird in
 * ui/ThreeDArena.kt.
 *
 * Welt: x/y wie in der 2D-Simulation, z = Höhe.
 * Kamera schwebt hinter/über der eigenen Figur und folgt
 * sanft ihrer Laufrichtung (Heading wird geglättet, damit
 * es nicht ruckelt oder schwindelig macht).
 */
data class Vec3(val x: Double, val y: Double, val z: Double) {
    operator fun plus(other: Vec3): Vec3 =
        Vec3(x + other.x, y + other.y, z + other.z)

    operator fun minus(other: Vec3): Vec3 =
        Vec3(x - other.x, y - other.y, z - other.z)

    operator fun times(factor: Double): Vec3 =
        Vec3(x * factor, y * factor, z * factor)

    val length: Double get() = sqrt(x * x + y * y + z * z)

    fun normalized(): Vec3 {
        val len = length
        return if (len < 1e-9) Vec3(0.0, 1.0, 0.0) else this * (1.0 / len)
    }

    fun dot(other: Vec3): Double =
        x * other.x + y * other.y + z * other.z

    fun cross(other: Vec3): Vec3 = Vec3(
        y * other.z - z * other.y,
        z * other.x - x * other.z,
        x * other.y - y * other.x
    )
}

/** Projizierter Punkt: Bildschirm-Pixel + Tiefe + Maßstab. */
data class Projected(
    val screen: Vec2,
    /** Abstand vor der Kamera (größer = weiter weg). */
    val depth: Double,
    /** Pixel pro Welt-Einheit an dieser Tiefe. */
    val scale: Double,
    val visible: Boolean
)

class ThreeDCamera(
    val eye: Vec3,
    val target: Vec3,
    val screenWidthPx: Double,
    val screenHeightPx: Double,
    /** Brennweite in Pixeln (größer = engeres Sichtfeld). */
    val focalPx: Double = screenHeightPx * 0.9
) {
    private val forward: Vec3 = (target - eye).normalized()
    private val right: Vec3 =
        forward.cross(Vec3(0.0, 0.0, 1.0)).normalized()
    private val up: Vec3 = right.cross(forward).normalized()

    /** Welt-Punkt → Bildschirm (Perspektive). */
    fun project(point: Vec3): Projected {
        val relative = point - eye
        val depth = relative.dot(forward)
        if (depth < 0.5) {
            return Projected(Vec2.ZERO, depth, 0.0, visible = false)
        }
        val scale = focalPx / depth
        val screenX = screenWidthPx / 2.0 +
            relative.dot(right) * scale
        val screenY = screenHeightPx / 2.0 -
            relative.dot(up) * scale
        val margin = screenWidthPx * 0.6
        val visible = screenX >= -margin &&
            screenX <= screenWidthPx + margin &&
            screenY >= -margin &&
            screenY <= screenHeightPx + margin
        return Projected(
            Vec2(screenX, screenY), depth, scale, visible
        )
    }
}

object ThreeDLogic {

    /** Kamera-Abstand hinter der eigenen Figur. */
    const val CAMERA_DISTANCE = 48.0

    /** Kamera-Höhe über dem Boden. */
    const val CAMERA_HEIGHT = 36.0

    /** Blickpunkt etwas vor der eigenen Figur. */
    const val LOOK_AHEAD = 14.0

    /**
     * Heading (Laufrichtung als Winkel) sanft nachziehen:
     * kürzester Drehweg, exponentielle Glättung, kein Ruckeln.
     */
    fun smoothHeading(
        currentRad: Double,
        targetRad: Double,
        dtSeconds: Double
    ): Double {
        var diff = (targetRad - currentRad) % (2.0 * Math.PI)
        if (diff > Math.PI) diff -= 2.0 * Math.PI
        if (diff < -Math.PI) diff += 2.0 * Math.PI
        val dt = dtSeconds.coerceIn(0.0, 0.1)
        val alpha = 1.0 - kotlin.math.exp(-dt * 3.5)
        return currentRad + diff * alpha
    }

    /** Kamera hinter/über der Figur, Blick nach vorne. */
    fun cameraFor(
        ownPos: Vec2,
        headingRad: Double,
        screenWidthPx: Double,
        screenHeightPx: Double
    ): ThreeDCamera {
        val dirX = cos(headingRad)
        val dirY = sin(headingRad)
        val eye = Vec3(
            ownPos.x - dirX * CAMERA_DISTANCE,
            ownPos.y - dirY * CAMERA_DISTANCE,
            CAMERA_HEIGHT
        )
        val target = Vec3(
            ownPos.x + dirX * LOOK_AHEAD,
            ownPos.y + dirY * LOOK_AHEAD,
            2.0
        )
        return ThreeDCamera(
            eye, target, screenWidthPx, screenHeightPx
        )
    }

    /**
     * Maler-Sortierung: Weiter Entferntes zuerst zeichnen.
     * Gibt Indizes in Zeichen-Reihenfolge zurück.
     */
    fun painterOrder(depths: List<Double>): List<Int> =
        depths.indices.sortedByDescending { depths[it] }
}
