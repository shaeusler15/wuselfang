package com.github.shaeusler15.wuselfang.core

import kotlin.math.atan2
import kotlin.math.exp

/**
 * Kamera pro Spieler (v0.9.0, Simons Idee nach slither.io):
 * „Totale“ zeigt die ganze Arena wie bisher, „Nah dran“
 * zoomt auf die eigene Figur und fährt sanft mit – gerade
 * auf kleinen Displays sind die Figuren dann groß.
 *
 * Nur lokale Ansicht: Simulation und Protokoll bleiben
 * unverändert, jeder Spieler stellt es für sich ein.
 * Reine Logik, damit Transformationen testbar sind;
 * gezeichnet wird in ui/GameScreen.kt (ArenaCanvas).
 */
enum class CameraMode(val label: String, val emoji: String) {
    TOTAL("Totale", "🗺️"),
    CLOSE("Nah dran", "🔍"),
    /** 2,5D-Schrägansicht (v0.10.0): Arena gekippt. */
    TILT("Schräg", "📐"),
    /** Echtes 3D (v0.11.0): Kamera hinter der eigenen Figur. */
    THREE_D("3D", "🧊");

    val displayName: String get() = "$label $emoji"

    /** Knopf im Spiel schaltet reihum durch alle Ansichten. */
    fun toggled(): CameraMode = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Standard bleibt die Totale (bisheriges Spiel). */
        val DEFAULT = TOTAL

        /** Unbekannter/fehlender Wert fällt auf die Totale. */
        fun fromStored(name: String?): CameraMode =
            entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

/**
 * Sichtbarer Welt-Ausschnitt: [center] ist die Weltposition
 * in der Bildschirmmitte, [viewRadius] der Welt-Radius, der
 * auf die kleinere Bildschirmseite passt (wie bisher bei
 * der Totale: Basis-Feldradius).
 */
data class CameraView(
    val center: Vec2,
    val viewRadius: Double,
    val screenWidthPx: Double,
    val screenHeightPx: Double
) {
    /** Pixel pro Welt-Einheit. */
    val scale: Double
        get() {
            val minSide = minOf(screenWidthPx, screenHeightPx)
            return (minSide / 2.0) / (viewRadius * 1.02)
        }

    /** Welt → Bildschirm-Pixel. */
    fun worldToScreen(pos: Vec2): Vec2 = Vec2(
        screenWidthPx / 2.0 + (pos.x - center.x) * scale,
        screenHeightPx / 2.0 + (pos.y - center.y) * scale
    )

    /** Bildschirm-Pixel → Welt (Umkehrung, für Touch). */
    fun screenToWorld(screenPos: Vec2): Vec2 {
        val safeScale = scale.coerceAtLeast(1e-9)
        return Vec2(
            center.x + (screenPos.x - screenWidthPx / 2.0) / safeScale,
            center.y + (screenPos.y - screenHeightPx / 2.0) / safeScale
        )
    }

    /** Ist ein Welt-Punkt im Bild (mit Rand in Pixeln)? */
    fun isVisible(pos: Vec2, marginPx: Double = 0.0): Boolean {
        val px = worldToScreen(pos)
        return px.x >= -marginPx &&
            px.x <= screenWidthPx + marginPx &&
            px.y >= -marginPx &&
            px.y <= screenHeightPx + marginPx
    }
}

/** Rand-Pfeil zu einem Ziel außerhalb des Bildes. */
data class EdgeIndicator(
    /** Bildschirm-Position des Pfeils (am Rand, mit Abstand). */
    val screenPos: Vec2,
    /** Richtung zum Ziel in Radiant (0 = rechts, y nach unten). */
    val angleRad: Double
)

object CameraLogic {

    /**
     * Sicht-Radius im Nah-dran-Modus: deutlich näher als die
     * Totale, wächst leicht mit der Arena, damit man bei
     * vielen Spielern nicht blind ist. 2 Spieler (Radius 39)
     * → 28, 6 Spieler (67) → 30, 12 Spieler (95) → 43.
     */
    fun closeViewRadius(baseFieldRadius: Double): Double =
        (baseFieldRadius * 0.45).coerceIn(28.0, 48.0)

    /** Ausschnitt für einen Modus (Totale = Feldmitte). */
    fun viewFor(
        mode: CameraMode,
        ownPos: Vec2,
        baseFieldRadius: Double,
        screenWidthPx: Double,
        screenHeightPx: Double
    ): CameraView = when (mode) {
        CameraMode.TOTAL -> CameraView(
            Vec2.ZERO, baseFieldRadius.coerceAtLeast(1.0),
            screenWidthPx, screenHeightPx
        )
        CameraMode.CLOSE -> CameraView(
            ownPos, closeViewRadius(baseFieldRadius),
            screenWidthPx, screenHeightPx
        )
        // Schräg zeigt wie die Totale die ganze Arena, nur
        // gekippt projiziert (siehe TiltProjection).
        CameraMode.TILT -> CameraView(
            Vec2.ZERO, baseFieldRadius.coerceAtLeast(1.0),
            screenWidthPx, screenHeightPx
        )
        // 3D hat eigene Projektion (core/ThreeD.kt); die
        // 2D-Sicht dient nur Minimap/Rand-Pfeilen.
        CameraMode.THREE_D -> CameraView(
            ownPos, closeViewRadius(baseFieldRadius),
            screenWidthPx, screenHeightPx
        )
    }

    /**
     * Kamera sanft zur eigenen Figur ziehen (exponentielle
     * Glättung, kein Ruckeln). Große Sprünge (Respawn,
     * Moduswechsel, Späteinsteiger) schnappen direkt ans Ziel.
     */
    fun smoothCenter(
        current: Vec2,
        target: Vec2,
        dtSeconds: Double
    ): Vec2 {
        if (current.distanceTo(target) > 35.0) return target
        val dt = dtSeconds.coerceIn(0.0, 0.1)
        val alpha = 1.0 - exp(-dt * 7.0)
        return current + (target - current) * alpha
    }

    /**
     * Rand-Pfeil für ein Ziel außerhalb des Bildes, sonst
     * null. Der Pfeil sitzt [insetPx] vom Bildschirmrand auf
     * der Linie von der Bildmitte zum Ziel.
     */
    fun edgeIndicator(
        view: CameraView,
        target: Vec2,
        insetPx: Double
    ): EdgeIndicator? {
        if (view.isVisible(target)) {
            return null
        }
        val px = view.worldToScreen(target)
        val centerX = view.screenWidthPx / 2.0
        val centerY = view.screenHeightPx / 2.0
        val dx = px.x - centerX
        val dy = px.y - centerY
        if (kotlin.math.abs(dx) < 1e-9 &&
            kotlin.math.abs(dy) < 1e-9
        ) {
            return null
        }
        val maxX = (view.screenWidthPx / 2.0 - insetPx)
            .coerceAtLeast(0.0)
        val maxY = (view.screenHeightPx / 2.0 - insetPx)
            .coerceAtLeast(0.0)
        val scaleX = if (kotlin.math.abs(dx) > 1e-9) {
            maxX / kotlin.math.abs(dx)
        } else {
            Double.MAX_VALUE
        }
        val scaleY = if (kotlin.math.abs(dy) > 1e-9) {
            maxY / kotlin.math.abs(dy)
        } else {
            Double.MAX_VALUE
        }
        val scale = minOf(scaleX, scaleY, 1.0)
        return EdgeIndicator(
            screenPos = Vec2(
                centerX + dx * scale, centerY + dy * scale
            ),
            angleRad = atan2(dy, dx)
        )
    }

    /**
     * Minimap: Welt-Punkt → Position in einem quadratischen
     * Minimap-Kasten (Arena-Kreis füllt den Kasten).
     * Rückgabe als Anteil 0..1 von links/oben.
     */
    fun minimapFraction(pos: Vec2, baseFieldRadius: Double): Vec2 {
        val radius = baseFieldRadius.coerceAtLeast(1.0)
        return Vec2(
            (0.5 + pos.x / (2.0 * radius)).coerceIn(0.0, 1.0),
            (0.5 + pos.y / (2.0 * radius)).coerceIn(0.0, 1.0)
        )
    }
}

/**
 * 2,5D-Schrägansicht (v0.10.0): Die Arena wird wie eine
 * gekippte Wiese projiziert – hinten (negatives y) kleiner
 * und höher im Bild, vorne größer. Reine Projektion, die
 * Simulation bleibt unverändert 2D.
 */
object TiltProjection {

    /** Stauchung der y-Achse (1 = Totale, 0 = flach). */
    const val Y_FACTOR = 0.62

    /**
     * Maßstab für die gekippte Arena: Im Querformat darf die
     * Ellipse breiter werden, weil sie flacher ist.
     */
    fun scale(
        baseFieldRadius: Double,
        screenWidthPx: Double,
        screenHeightPx: Double
    ): Double {
        val radius = baseFieldRadius.coerceAtLeast(1.0) * 1.02
        val byWidth = (screenWidthPx / 2.0) / radius
        val byHeight = (screenHeightPx / 2.0) / (radius * Y_FACTOR)
        return minOf(byWidth, byHeight)
    }

    /** Welt → Bildschirm-Pixel in der Schrägansicht. */
    fun project(
        pos: Vec2,
        screenWidthPx: Double,
        screenHeightPx: Double,
        scale: Double
    ): Vec2 = Vec2(
        screenWidthPx / 2.0 + pos.x * scale,
        screenHeightPx / 2.0 + pos.y * scale * Y_FACTOR
    )

    /** Bildschirm-Pixel → Welt (Umkehrung, für Touch). */
    fun unproject(
        screenPos: Vec2,
        screenWidthPx: Double,
        screenHeightPx: Double,
        scale: Double
    ): Vec2 {
        val safeScale = scale.coerceAtLeast(1e-9)
        return Vec2(
            (screenPos.x - screenWidthPx / 2.0) / safeScale,
            (screenPos.y - screenHeightPx / 2.0) /
                (safeScale * Y_FACTOR)
        )
    }

    /**
     * Tiefen-Maßstab einer Figur: hinten ~0,78×, vorne ~1,13×
     * (linear über den Feldradius, geklemmt).
     */
    fun depthScale(worldY: Double, baseFieldRadius: Double): Double {
        val radius = baseFieldRadius.coerceAtLeast(1.0)
        val t = ((worldY / radius) + 1.0) / 2.0
        return 0.78 + 0.35 * t.coerceIn(0.0, 1.0)
    }
}
