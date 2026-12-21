package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin

/**
 * Partikel-Logik für den Fang-Effekt (Simons Wunsch, 2026-12-21):
 * Reine Funktion ohne Compose/Android, damit per Unit-Test prüfbar.
 * Die UI zeichnet an den zurückgegebenen Positionen das Emoji des
 * Fängers. Kein Einfluss auf die Simulation.
 *
 * Koordinaten: [offset] relativ zum Effekt-Zentrum, in Einheiten des
 * Figurenradius; y wächst nach unten (Bildschirm), Aufsteigen heißt
 * also negatives y.
 */
data class CatchParticle(
    val offset: Vec2,
    /** 0 = unsichtbar, 1 = voll sichtbar. */
    val alpha: Double,
    /** Größenfaktor relativ zur Basis-Emoji-Größe. */
    val scale: Double
)

/** Wie lange ein Fang-Effekt sichtbar ist. */
const val CATCH_EFFECT_DURATION_SECONDS = 1.3

/** Standard-Partikelzahl bei einem Fang (Befreiung: weniger). */
const val CATCH_EFFECT_PARTICLES = 10
const val FREED_EFFECT_PARTICLES = 6

/**
 * Partikel eines Effekts zum Fortschritt [progress] (0 = Fangmoment,
 * 1 = Ende). Außerhalb von 0..1 (exklusiv am Ende) leer, damit die
 * UI abgelaufene Effekte einfach wegwerfen kann. Deterministisch:
 * gleiche Eingaben ergeben immer dasselbe Bild.
 */
fun catchParticles(
    style: CatchEffectStyle,
    progress: Double,
    count: Int = CATCH_EFFECT_PARTICLES
): List<CatchParticle> {
    if (progress < 0.0 || progress >= 1.0 || count <= 0) return emptyList()
    val t = progress
    // Schnell einblenden, am Ende sanft ausfaden.
    val fadeIn = (t / 0.08).coerceAtMost(1.0)
    val fadeOut = ((1.0 - t) / 0.35).coerceAtMost(1.0)
    val alpha = (fadeIn * fadeOut).coerceIn(0.0, 1.0)

    return List(count) { index ->
        // Goldener Winkel: gleichmäßig verteilt, aber nicht langweilig
        // symmetrisch; pro Partikel leicht andere Geschwindigkeit.
        val baseAngle = index * 2.39996322972865332
        val speedFactor = 0.75 + (index % 4) * 0.16
        when (style) {
            CatchEffectStyle.RISE -> {
                // Aufsteigen wie Luftballons: nach oben (negatives y),
                // leicht seitlich verteilt und sanft hin- und herwiegend.
                val spreadX = cos(baseAngle) * 0.85
                val sway = sin(t * 6.0 + index * 1.7) * 0.22
                CatchParticle(
                    offset = Vec2(
                        x = spreadX * (0.35 + t * 0.55) + sway * t,
                        y = -0.25 - t * 2.5 * speedFactor
                    ),
                    alpha = alpha,
                    scale = 0.75 + t * 0.55
                )
            }

            CatchEffectStyle.BURST -> {
                // Platzen: von der Mitte nach außen, erst schnell,
                // dann langsamer (Ease-out), leicht nach unten sinkend.
                val eased = 1.0 - (1.0 - t) * (1.0 - t)
                val dist = (0.25 + eased * 2.1) * speedFactor
                CatchParticle(
                    offset = Vec2(
                        x = cos(baseAngle) * dist,
                        y = sin(baseAngle) * dist + t * t * 0.7
                    ),
                    alpha = alpha,
                    scale = 1.15 - t * 0.45
                )
            }

            CatchEffectStyle.SPIRAL -> {
                // Kreiseln: Spirale nach außen und dabei nach oben.
                val angle = baseAngle + t * 4.6
                val dist = (0.3 + t * 1.55) * speedFactor
                CatchParticle(
                    offset = Vec2(
                        x = cos(angle) * dist,
                        y = sin(angle) * dist * 0.62 - t * 1.15
                    ),
                    alpha = alpha,
                    scale = 0.8 + t * 0.5
                )
            }
        }
    }
}
