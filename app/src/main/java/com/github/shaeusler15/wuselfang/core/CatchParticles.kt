package com.github.shaeusler15.wuselfang.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Signatur-Animationen der Fang-Effekte (Simons Wunsch, 2026-12-21):
 * Jedes Emoji hat seine eigene Choreografie – 💣 fällt und explodiert
 * wirklich, 😍/💖 umarmt mit Herzen, 🎉 schießt Konfetti, ❄️ friert
 * ein usw. Reine Funktion ohne Compose/Android, damit per Unit-Test
 * prüfbar; die UI zeichnet nur noch, was hier herauskommt.
 * Kein Einfluss auf die Simulation.
 *
 * Koordinaten: [EffectParticle.offset] relativ zum Effekt-Zentrum
 * (gefangene Figur), in Einheiten des Figurenradius; y wächst nach
 * unten (Bildschirm), Aufsteigen heißt negatives y.
 */
enum class ParticleShape {
    /** Emoji oder Text (z. B. „POW!“). */
    TEXT,

    /** Gefüllter Kreis (Blitz, Glut, Tropfen). */
    CIRCLE,

    /** Ring (Druckwelle, Blase, Herz-Umarmung). */
    RING,

    /** Kleines Rechteck (Konfetti), rotiert über [EffectParticle.rotationDeg]. */
    RECT,

    /** Linie von offset nach endOffset (Schweif, Schnur, Strahl). */
    LINE,

    /** Bogen (Regenbogen, Umarmungs-Arme), Winkel in Grad. */
    ARC,

    /** Zackenstern (Comic-Burst). */
    STARBURST
}

data class EffectParticle(
    val shape: ParticleShape,
    /** Emoji/Text für [ParticleShape.TEXT]. */
    val text: String = "",
    val offset: Vec2 = Vec2.ZERO,
    /** Endpunkt für Linien, relativ zum Zentrum. */
    val endOffset: Vec2 = Vec2.ZERO,
    /** 0 = unsichtbar, 1 = voll sichtbar. */
    val alpha: Double = 1.0,
    /** Größenfaktor relativ zur Basisgröße (Figurenradius). */
    val scale: Double = 1.0,
    val rotationDeg: Double = 0.0,
    /** ARGB-Farbe für Formen (nicht für Emojis). */
    val colorArgb: Long = 0xFFFFB84D,
    /** Strichstärke als Faktor des Figurenradius (Ringe/Linien/Bögen). */
    val strokeFactor: Double = 0.12,
    /** Bogen: Startwinkel und Öffnung in Grad (0 = rechts, 90 = unten). */
    val arcStartDeg: Double = 0.0,
    val arcSweepDeg: Double = 180.0
)

/**
 * Ein Animationsbild: Partikel plus Wirkung auf die gefangene Figur
 * ([squash] = Skalierung, [shakeX] = seitliches Wackeln in Radien,
 * [overlayArgb]/[overlayAlpha] = Farbschleier, z. B. Eisblau).
 */
data class EffectFrame(
    val particles: List<EffectParticle> = emptyList(),
    val squash: Double = 1.0,
    val shakeX: Double = 0.0,
    val overlayArgb: Long = 0xFF6EC6E8,
    val overlayAlpha: Double = 0.0
)

/** Wie lange die Animation eines Effekts läuft (1,2–1,8 s). */
fun catchEffectDurationSeconds(emojiIndex: Int): Double =
    when (emojiIndex) {
        11 -> 1.8 // 💣 Bombe: Fallen + Explosion
        2, 10 -> 1.7 // 💖/😍 Umarmung
        9 -> 1.2 // 💥 Comic-Knall: kurz und knackig
        1 -> 1.6 // 🎉 Konfetti
        6 -> 1.6 // ❄️ Eis
        else -> 1.4
    }

/** Partikel-Budget: Fang = voll, Befreiung = dezenter (weniger). */
const val CATCH_EFFECT_PARTICLES = 14
const val FREED_EFFECT_PARTICLES = 7

private const val GOLDEN_ANGLE = 2.39996322972865332

/** Sanftes Ein-/Ausblenden über den Fortschritt. */
private fun fade(t: Double): Double {
    val fadeIn = (t / 0.07).coerceAtMost(1.0)
    val fadeOut = ((1.0 - t) / 0.3).coerceAtMost(1.0)
    return (fadeIn * fadeOut).coerceIn(0.0, 1.0)
}

private fun easeOut(t: Double): Double = 1.0 - (1.0 - t) * (1.0 - t)

/** Überschwingen für Pop-Effekte (POW!, großes Herz). */
private fun pop(t: Double): Double {
    val x = t.coerceIn(0.0, 1.0)
    return 1.0 + 2.2 * (x - 1.0) * (x - 1.0) * (x - 1.0) +
        1.2 * (x - 1.0) * (x - 1.0)
}

private fun text(
    emoji: String,
    x: Double,
    y: Double,
    alpha: Double,
    scale: Double,
    rotationDeg: Double = 0.0
) = EffectParticle(
    shape = ParticleShape.TEXT, text = emoji,
    offset = Vec2(x, y), alpha = alpha, scale = scale,
    rotationDeg = rotationDeg
)

/**
 * Animationsbild eines Effekts zum Fortschritt [progress]
 * (0 = Fangmoment, 1 = Ende). Außerhalb leer. [particleBudget]
 * begrenzt die Partikelzahl (Befreiung dezenter); die Signatur
 * bleibt erkennbar, weil zuerst die wichtigsten Partikel kommen.
 * Deterministisch: gleiche Eingaben = gleiches Bild.
 */
fun catchEffectFrame(
    emojiIndex: Int,
    progress: Double,
    particleBudget: Int = CATCH_EFFECT_PARTICLES
): EffectFrame {
    if (progress < 0.0 || progress >= 1.0) return EffectFrame()
    val t = progress
    val frame = when (emojiIndex) {
        0 -> starFrame(t, big = false)
        1 -> confettiFrame(t)
        2 -> loveFrame(t, bigEmoji = "💖")
        3 -> bubbleFrame(t)
        4 -> cloverFrame(t)
        5 -> fireFrame(t)
        6 -> iceFrame(t)
        7 -> balloonFrame(t)
        8 -> starFrame(t, big = true)
        9 -> powFrame(t)
        10 -> loveFrame(t, bigEmoji = "😍")
        11 -> bombFrame(t)
        else -> starFrame(t, big = false)
    }
    // Alpha immer in 0..1 halten (Fließkomma-Reste wie -2e-16 bei
    // (1-0,82)/0,18 dürfen nicht nach außen dringen).
    return frame.copy(
        particles = frame.particles
            .take(particleBudget.coerceAtLeast(0))
            .map { it.copy(alpha = it.alpha.coerceIn(0.0, 1.0)) }
    )
}

/** ⭐/🌟 Sterne blitzen, drehen sich, Sternschnuppen mit Schweif. */
private fun starFrame(t: Double, big: Boolean): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    if (big) {
        // Großer Stern pulst über der Figur, Strahlen dahinter.
        val pulse = 1.15 + sin(t * PI * 3.0) * 0.18
        for (i in 0 until 8) {
            val angle = i * PI / 4.0 + t * 0.7
            val inner = 0.9
            val outer = 1.9 + sin(t * PI * 2.0 + i) * 0.25
            particles += EffectParticle(
                shape = ParticleShape.LINE,
                offset = Vec2(cos(angle) * inner, sin(angle) * inner - 0.4),
                endOffset = Vec2(cos(angle) * outer, sin(angle) * outer - 0.4),
                alpha = alpha * 0.8, colorArgb = 0xFFFFD93D,
                strokeFactor = 0.09
            )
        }
        particles += text("🌟", 0.0, -0.4, alpha, pulse * 1.5, sin(t * 5.0) * 14.0)
    }
    // Funkelnde Sterne rundherum, drehend und blinkend.
    for (i in 0 until 8) {
        val angle = i * GOLDEN_ANGLE
        val dist = 0.7 + easeOut(t) * (1.1 + (i % 3) * 0.35)
        val blink = 0.45 + 0.55 * abs(sin(t * 9.0 + i * 1.9))
        particles += text(
            if (i % 3 == 0) "✨" else "⭐",
            cos(angle) * dist,
            sin(angle) * dist * 0.8 - t * 0.7,
            alpha * blink,
            0.55 + blink * 0.5,
            t * 160.0 + i * 40.0
        )
    }
    // Zwei Sternschnuppen diagonal mit Schweif.
    for (i in 0 until 2) {
        val local = ((t * 1.4 + i * 0.45) % 1.0)
        val headX = -2.4 + local * 4.8
        val headY = -2.0 + local * 1.7 + i * 0.9
        particles += EffectParticle(
            shape = ParticleShape.LINE,
            offset = Vec2(headX, headY),
            endOffset = Vec2(headX - 1.1, headY - 0.4),
            alpha = alpha * (1.0 - local) * 0.9,
            colorArgb = 0xFFFFF176, strokeFactor = 0.07
        )
        particles += text("⭐", headX, headY, alpha * (1.0 - local), 0.6)
    }
    return EffectFrame(particles)
}

/** 🎉 Konfetti-Kanone: bunte Rechtecke + Streamer von unten. */
private fun confettiFrame(t: Double): EffectFrame {
    val alpha = fade(t)
    val colors = listOf(
        0xFFFF5D8F, 0xFF4361EE, 0xFFFFD93D, 0xFF57A773, 0xFF9D4EDD, 0xFFFF7043
    )
    val particles = mutableListOf<EffectParticle>()
    particles += text("🎊", 0.0, -0.6 - t * 0.5, alpha, 1.1 + pop(t.coerceAtMost(0.4)) * 0.3)
    // Streamer-Linien, die sich wellen (vor dem Konfetti, damit sie
    // auch bei kleinem Partikel-Budget sichtbar bleiben).
    for (i in 0 until 4) {
        val baseX = -1.2 + i * 0.8
        val wave = sin(t * 8.0 + i * 1.6) * 0.35
        particles += EffectParticle(
            shape = ParticleShape.LINE,
            offset = Vec2(baseX + wave, 0.8 - t * 2.2),
            endOffset = Vec2(baseX - wave, 1.5 - t * 2.2),
            alpha = alpha * 0.85,
            colorArgb = colors[(i + 2) % colors.size],
            strokeFactor = 0.07
        )
    }
    for (i in 0 until 16) {
        val angle = -PI / 2.0 + (i % 8 - 3.5) * 0.22
        val speed = 2.6 + (i % 4) * 0.55
        // Wurfparabel: hoch schießen, dann herunterflattern.
        val x = cos(angle) * speed * t + sin(t * 10.0 + i * 2.1) * 0.18 * t
        val y = 0.9 + sin(angle) * speed * t + 2.4 * t * t
        particles += EffectParticle(
            shape = ParticleShape.RECT,
            offset = Vec2(x, y), alpha = alpha,
            scale = 0.34, rotationDeg = t * 540.0 + i * 47.0,
            colorArgb = colors[i % colors.size]
        )
    }
    return EffectFrame(particles)
}

/**
 * 💖/😍 Liebe: Herz-Ring schließt sich wie eine Umarmung um die
 * Figur, großes Emoji pulst darüber, Herzen steigen wackelnd auf,
 * Glitzer ✨ dazu.
 */
private fun loveFrame(t: Double, bigEmoji: String): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    // Umarmung: zwei Bögen (Arme) schließen sich von den Seiten.
    val hug = easeOut((t / 0.45).coerceAtMost(1.0))
    val hugRadius = 2.1 - hug * 0.85
    particles += EffectParticle(
        shape = ParticleShape.ARC,
        offset = Vec2.ZERO, alpha = alpha * 0.9,
        scale = hugRadius, colorArgb = 0xFFFF5D8F, strokeFactor = 0.16,
        arcStartDeg = 115.0 - hug * 35.0, arcSweepDeg = 95.0 + hug * 55.0
    )
    particles += EffectParticle(
        shape = ParticleShape.ARC,
        offset = Vec2.ZERO, alpha = alpha * 0.9,
        scale = hugRadius, colorArgb = 0xFFFF8FA3, strokeFactor = 0.16,
        arcStartDeg = -65.0 + hug * 35.0, arcSweepDeg = 95.0 + hug * 55.0
    )
    // Großes Herz/😍 pulst über der Figur.
    val pulse = pop((t / 0.35).coerceAtMost(1.0)) *
        (1.0 + sin(t * PI * 4.0) * 0.08)
    particles += text(bigEmoji, 0.0, -1.55, alpha, pulse * 1.35)
    particles += text("✨", -1.3, -1.1 - t * 0.5, alpha, 0.7)
    particles += text("✨", 1.3, -0.8 - t * 0.6, alpha, 0.6)
    // Herzchen-Kreis zieht sich zusammen.
    for (i in 0 until 8) {
        val angle = i * PI / 4.0 + t * 0.55
        val dist = 2.3 - hug * 1.05
        particles += text(
            "💗", cos(angle) * dist, sin(angle) * dist * 0.85,
            alpha, 0.62 + sin(t * 6.0 + i) * 0.1
        )
    }
    // Herzen steigen wackelnd auf.
    for (i in 0 until 6) {
        val local = (t * 1.15 + i * 0.14).coerceAtMost(1.0)
        particles += text(
            if (i % 2 == 0) "💖" else "💕",
            sin(local * 7.0 + i * 2.3) * 0.85,
            0.5 - local * 3.0,
            alpha * (1.0 - local * 0.55),
            0.6 + (i % 3) * 0.14
        )
    }
    // Figur wird sanft gedrückt (Umarmung).
    val squash = 1.0 - sin(hug * PI) * 0.07
    return EffectFrame(particles, squash = squash)
}

/** 🫧 Blasen steigen wackelnd auf und platzen als Ringe. */
private fun bubbleFrame(t: Double): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    for (i in 0 until 10) {
        val local = (t * 1.1 + i * 0.09).coerceAtMost(1.0)
        val x = sin(local * 8.0 + i * 1.8) * 0.75 + (i % 3 - 1) * 0.55
        val y = 0.8 - local * 3.4
        if (local > 0.82) {
            // Platzen: Ring + kleine Tropfen.
            val popT = ((local - 0.82) / 0.18).coerceIn(0.0, 1.0)
            particles += EffectParticle(
                shape = ParticleShape.RING,
                offset = Vec2(x, y), alpha = alpha * (1.0 - popT),
                scale = 0.3 + popT * 0.55, colorArgb = 0xFF6EC6E8,
                strokeFactor = 0.06
            )
            for (d in 0 until 3) {
                val angle = d * GOLDEN_ANGLE + i
                particles += EffectParticle(
                    shape = ParticleShape.CIRCLE,
                    offset = Vec2(
                        x + cos(angle) * popT * 0.55,
                        y + sin(angle) * popT * 0.55
                    ),
                    alpha = alpha * (1.0 - popT), scale = 0.09,
                    colorArgb = 0xFF6EC6E8
                )
            }
        } else {
            particles += text(
                "🫧", x, y, alpha * 0.95,
                0.55 + (i % 4) * 0.16 + sin(local * 10.0 + i) * 0.05
            )
        }
    }
    return EffectFrame(particles)
}

/** 🍀 Kleeblätter wirbeln, Regenbogen-Bogen über der Figur. */
private fun cloverFrame(t: Double): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    // Regenbogen: drei Bögen wachsen über der Figur.
    val rainbow = easeOut((t / 0.5).coerceAtMost(1.0))
    val rainbowColors = listOf(0xFFFF5D8F, 0xFFFFD93D, 0xFF57A773)
    rainbowColors.forEachIndexed { i, color ->
        particles += EffectParticle(
            shape = ParticleShape.ARC,
            offset = Vec2(0.0, 0.55), alpha = alpha * 0.85,
            scale = 1.55 + i * 0.28, colorArgb = color,
            strokeFactor = 0.17,
            arcStartDeg = 180.0, arcSweepDeg = 180.0 * rainbow
        )
    }
    // Kleeblätter wirbeln im Kreis nach oben.
    for (i in 0 until 9) {
        val angle = i * GOLDEN_ANGLE + t * 5.2
        val dist = 0.55 + t * 1.25
        particles += text(
            "🍀", cos(angle) * dist,
            sin(angle) * dist * 0.55 - t * 1.5,
            alpha, 0.62 + (i % 3) * 0.12, t * 260.0 + i * 60.0
        )
    }
    particles += text("✨", 0.0, -1.9, alpha, 0.8)
    return EffectFrame(particles)
}

/** 🔥 Flammenzungen flackern hoch, Glut steigt. */
private fun fireFrame(t: Double): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    for (i in 0 until 8) {
        val local = (t * 1.25 + i * 0.11).coerceAtMost(1.0)
        val flicker = 0.85 + sin(t * 26.0 + i * 2.7) * 0.3
        particles += text(
            "🔥",
            (i % 4 - 1.5) * 0.55 + sin(local * 6.0 + i) * 0.25,
            0.75 - local * 2.9,
            alpha * (1.0 - local * 0.4),
            (0.75 + (i % 3) * 0.2) * flicker
        )
    }
    // Glutpartikel.
    val emberColors = listOf(0xFFFF7043, 0xFFFFB84D, 0xFFFFD93D)
    for (i in 0 until 10) {
        val local = (t * 1.35 + i * 0.07).coerceAtMost(1.0)
        particles += EffectParticle(
            shape = ParticleShape.CIRCLE,
            offset = Vec2(
                sin(local * 9.0 + i * 1.9) * 1.05,
                0.8 - local * 3.6
            ),
            alpha = alpha * (1.0 - local), scale = 0.1 + (i % 3) * 0.035,
            colorArgb = emberColors[i % emberColors.size]
        )
    }
    return EffectFrame(particles)
}

/** ❄️ Schnee fällt, Eiskristall-Ring, Figur hellblau eingefroren. */
private fun iceFrame(t: Double): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    // Eiskristall: Strahlen wachsen aus der Mitte.
    val crystal = easeOut((t / 0.4).coerceAtMost(1.0))
    // Wichtigste Partikel zuerst (Ring + Kristall-Strahlen), damit
    // sie auch ins Partikel-Budget passen (14 bzw. 7 bei Befreiung);
    // Schnee und Kristall-Zweige kommen danach.
    particles += EffectParticle(
        shape = ParticleShape.RING,
        offset = Vec2.ZERO, alpha = alpha * 0.55,
        scale = 0.7 + crystal * 1.15, colorArgb = 0xFF6EC6E8,
        strokeFactor = 0.08
    )
    for (i in 0 until 6) {
        val angle = i * PI / 3.0 + 0.3
        val len = 1.75 * crystal
        particles += EffectParticle(
            shape = ParticleShape.LINE,
            offset = Vec2(cos(angle) * 0.55, sin(angle) * 0.55),
            endOffset = Vec2(cos(angle) * len, sin(angle) * len),
            alpha = alpha * 0.9, colorArgb = 0xFFB3E5FC,
            strokeFactor = 0.1
        )
    }
    // Schneeflocken fallen wackelnd herunter.
    for (i in 0 until 9) {
        val local = (t * 1.05 + i * 0.08).coerceAtMost(1.0)
        particles += text(
            "❄️",
            (i % 5 - 2) * 0.85 + sin(local * 7.0 + i * 2.0) * 0.3,
            -2.6 + local * 3.6,
            alpha, 0.55 + (i % 3) * 0.15, local * 140.0
        )
    }
    // Kleine Zweige am Kristall (nur bei größerem Budget sichtbar).
    for (i in 0 until 6) {
        val angle = i * PI / 3.0 + 0.3
        val branchBase = 1.25 * crystal
        for (side in listOf(-0.6, 0.6)) {
            particles += EffectParticle(
                shape = ParticleShape.LINE,
                offset = Vec2(cos(angle) * branchBase, sin(angle) * branchBase),
                endOffset = Vec2(
                    cos(angle + side) * (branchBase + 0.42 * crystal),
                    sin(angle + side) * (branchBase + 0.42 * crystal)
                ),
                alpha = alpha * 0.8, colorArgb = 0xFFB3E5FC,
                strokeFactor = 0.07
            )
        }
    }
    // Figur wirkt kurz eingefroren: hellblauer Schleier, leicht kleiner.
    val freeze = sin((t.coerceAtMost(0.85) / 0.85) * PI)
    return EffectFrame(
        particles,
        squash = 1.0 - freeze * 0.05,
        overlayArgb = 0xFF6EC6E8,
        overlayAlpha = freeze * 0.38
    )
}

/** 🎈 Ballons steigen mit Schnüren auf und wackeln. */
private fun balloonFrame(t: Double): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    for (i in 0 until 6) {
        val local = (t * 1.05 + i * 0.1).coerceAtMost(1.0)
        val x = (i % 3 - 1) * 0.95 + sin(local * 6.5 + i * 1.7) * 0.32
        val y = 0.6 - local * 3.5
        // Schnur unter dem Ballon, wellig.
        particles += EffectParticle(
            shape = ParticleShape.LINE,
            offset = Vec2(x, y + 0.55),
            endOffset = Vec2(x + sin(local * 9.0 + i) * 0.22, y + 1.35),
            alpha = alpha * 0.75, colorArgb = 0xFF8D6E63,
            strokeFactor = 0.045
        )
        particles += text(
            "🎈", x, y, alpha,
            0.85 + (i % 3) * 0.18, sin(local * 6.5 + i * 1.7) * 13.0
        )
    }
    return EffectFrame(particles)
}

/** 💥 Comic-Knall: Zackenstern + „POW!“ poppt auf. */
private fun powFrame(t: Double): EffectFrame {
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    val burstScale = pop((t / 0.3).coerceAtMost(1.0)) * 2.15
    particles += EffectParticle(
        shape = ParticleShape.STARBURST,
        offset = Vec2(0.0, -0.35), alpha = alpha,
        scale = burstScale, rotationDeg = t * 24.0,
        colorArgb = 0xFFFFD93D
    )
    particles += EffectParticle(
        shape = ParticleShape.STARBURST,
        offset = Vec2(0.0, -0.35), alpha = alpha * 0.9,
        scale = burstScale * 0.72, rotationDeg = 18.0 + t * 24.0,
        colorArgb = 0xFFFF7043
    )
    val words = listOf("POW!", "ZACK!", "BÄM!")
    particles += text(
        words[0], 0.0, -0.35, alpha,
        pop((t / 0.32).coerceAtMost(1.0)) * 1.15,
        -7.0 + sin(t * 7.0) * 3.0
    )
    for (i in 0 until 7) {
        val angle = i * GOLDEN_ANGLE
        val dist = 0.6 + easeOut(t) * 2.0
        particles += text(
            "💥", cos(angle) * dist, sin(angle) * dist * 0.8 - 0.3,
            alpha, 0.55 + (i % 3) * 0.12
        )
    }
    val squash = 1.0 - sin((t.coerceAtMost(0.5) / 0.5) * PI) * 0.1
    return EffectFrame(particles, squash = squash)
}

/** Dauer der Versteinern-Animation (Zucken + Steinwerdung). */
const val STONE_FREEZE_DURATION_SECONDS = 1.5

/**
 * Versteinern (Simon, v0.18.4): emotionaler statt nur grau
 * werden. Die Figur zuckt erst zusammen (Squash + kurzes
 * seitliches Zucken, abklingend), ein grauer Stein-Schleier
 * legt sich darüber und bleibt bis zum Ende, Steinbrocken/
 * Staub fallen zu Boden, Riss-Linien wachsen, 🗿 poppt über
 * der Figur. Reine Funktion, per Unit-Test prüfbar.
 */
fun stoneFreezeFrame(progress: Double): EffectFrame {
    if (progress < 0.0 || progress >= 1.0) return EffectFrame()
    val t = progress
    val alpha = fade(t)
    val particles = mutableListOf<EffectParticle>()
    // 🗿 poppt über der Figur und bleibt als Zeichen stehen.
    particles += text(
        "🗿", 0.0, -1.65,
        alpha, 0.7 + pop((t / 0.35).coerceAtMost(1.0)) * 0.55,
        sin(t * 9.0) * (1.0 - t) * 6.0
    )
    // Stein-Ring schließt sich um die Figur (Erstarrung).
    val close = easeOut((t / 0.55).coerceAtMost(1.0))
    particles += EffectParticle(
        shape = ParticleShape.RING,
        offset = Vec2.ZERO, alpha = alpha * 0.75,
        scale = 2.0 - close * 0.75, colorArgb = 0xFF8D8D8D,
        strokeFactor = 0.14
    )
    // Riss-Linien wachsen von der Mitte nach außen.
    for (i in 0 until 5) {
        val angle = i * GOLDEN_ANGLE + 0.5
        val len = (0.45 + close * 0.95) * (0.8 + (i % 3) * 0.18)
        particles += EffectParticle(
            shape = ParticleShape.LINE,
            offset = Vec2(cos(angle) * 0.35, sin(angle) * 0.35),
            endOffset = Vec2(cos(angle) * len, sin(angle) * len),
            alpha = alpha * 0.85, colorArgb = 0xFF616161,
            strokeFactor = 0.07
        )
    }
    // Steinbrocken + Staub fallen herunter und bleiben liegen.
    for (i in 0 until 9) {
        val local = (t * 1.5 + i * 0.06).coerceAtMost(1.0)
        val x = (i % 5 - 2) * 0.55 + sin(i * 2.7) * 0.22
        val y = -1.1 + local * local * 2.05
        particles += EffectParticle(
            shape = if (i % 3 == 0) {
                ParticleShape.RECT
            } else {
                ParticleShape.CIRCLE
            },
            offset = Vec2(x, y),
            alpha = alpha * (1.0 - local * 0.35),
            scale = 0.13 + (i % 3) * 0.05,
            rotationDeg = local * 220.0 + i * 40.0,
            colorArgb = if (i % 2 == 0) 0xFF9E9E9E else 0xFFBDBDBD
        )
    }
    // Staubwölkchen am Sockel.
    for (i in 0 until 3) {
        particles += text(
            "💨", (i - 1) * 0.95, 0.92,
            alpha * (0.35 + close * 0.45), 0.62 + close * 0.3
        )
    }
    // Zusammenzucken: erst stark gedrückt, dann abklingendes
    // Zittern, am Ende starr (Squash zurück auf 1, kein Wackeln).
    val flinch = sin((t.coerceAtMost(0.42) / 0.42) * PI)
    val tremble = sin(t * 46.0) * (1.0 - t) * (1.0 - t) * 0.09
    return EffectFrame(
        particles,
        squash = 1.0 - flinch * 0.16,
        shakeX = tremble,
        overlayArgb = 0xFF9E9E9E,
        overlayAlpha = close * 0.42 * (1.0 - t * 0.35)
    )
}

/**
 * 💣 Bombe: fällt auf die Figur, Zündschnur funkt, dann Explosion
 * mit Lichtblitz, Druckwelle, Feuer/Rauch und wackelnder Figur.
 * Phasen: 0–0,32 Fallen, 0,32–0,42 Zischen, ab 0,42 Explosion.
 */
private fun bombFrame(t: Double): EffectFrame {
    val particles = mutableListOf<EffectParticle>()
    if (t < 0.42) {
        // Bombe fällt von oben auf die Figur – Schwerkraft:
        // erst langsam, dann immer schneller (easeIn, nicht easeOut).
        val fallT = (t / 0.32).coerceAtMost(1.0)
        val fall = fallT * fallT
        val bombY = -3.4 + fall * 2.85
        val wobble = sin(t * 30.0) * 0.06 * (1.0 - fall)
        particles += text("💣", wobble, bombY, 1.0, 1.25, sin(t * 9.0) * 10.0)
        // Zündschnur-Funken flackern immer schneller.
        val sparkCount = if (t > 0.3) 4 else 2
        for (i in 0 until sparkCount) {
            val flicker = abs(sin(t * 55.0 + i * 2.4))
            particles += text(
                if (i % 2 == 0) "✨" else "🔥",
                wobble + 0.42 + sin(t * 40.0 + i * 2.0) * 0.16,
                bombY - 0.72 + cos(t * 36.0 + i) * 0.13,
                0.35 + flicker * 0.65, 0.4 + flicker * 0.35
            )
        }
        // Schatten/Zielkreis am Boden wird größer.
        particles += EffectParticle(
            shape = ParticleShape.RING,
            offset = Vec2(0.0, 0.75), alpha = 0.25 + fall * 0.4,
            scale = 0.45 + fall * 0.75, colorArgb = 0xFFE63946,
            strokeFactor = 0.07
        )
        return EffectFrame(particles)
    }

    // Explosion!
    val boom = ((t - 0.42) / 0.58).coerceIn(0.0, 1.0)
    val alpha = fade(boom)
    // Lichtblitz.
    if (boom < 0.3) {
        particles += EffectParticle(
            shape = ParticleShape.CIRCLE,
            offset = Vec2(0.0, -0.35),
            alpha = (1.0 - boom / 0.3) * 0.95,
            scale = 0.8 + boom * 5.2, colorArgb = 0xFFFFF3B0
        )
    }
    // Druckwellen-Ringe.
    for (i in 0 until 2) {
        val ringT = (boom * 1.25 - i * 0.16).coerceIn(0.0, 1.0)
        if (ringT > 0.0) {
            particles += EffectParticle(
                shape = ParticleShape.RING,
                offset = Vec2(0.0, -0.3),
                alpha = (1.0 - ringT) * 0.85,
                scale = 0.5 + easeOut(ringT) * 3.1,
                colorArgb = if (i == 0) 0xFFFFB84D else 0xFFBCAAA4,
                strokeFactor = 0.14 - ringT * 0.07
            )
        }
    }
    particles += text(
        "💥", 0.0, -0.4, alpha,
        pop((boom / 0.3).coerceAtMost(1.0)) * 1.7
    )
    // Feuer- und Rauchpartikel fliegen heraus und steigen.
    for (i in 0 until 12) {
        val angle = i * GOLDEN_ANGLE
        val dist = easeOut(boom) * (1.5 + (i % 4) * 0.5)
        particles += text(
            if (i % 3 == 2) "💨" else "🔥",
            cos(angle) * dist,
            sin(angle) * dist * 0.75 - 0.35 - boom * 1.15,
            alpha * (1.0 - boom * 0.35),
            0.7 + (i % 3) * 0.22 - boom * 0.18,
            boom * 120.0 + i * 30.0
        )
    }
    // Glut/Splitter.
    val emberColors = listOf(0xFFFF7043, 0xFFFFD93D, 0xFF8D6E63)
    for (i in 0 until 8) {
        val angle = i * GOLDEN_ANGLE + 0.7
        val dist = easeOut(boom) * (2.0 + (i % 3) * 0.6)
        particles += EffectParticle(
            shape = ParticleShape.CIRCLE,
            offset = Vec2(
                cos(angle) * dist,
                sin(angle) * dist * 0.7 - 0.3 + boom * boom * 1.1
            ),
            alpha = alpha, scale = 0.11,
            colorArgb = emberColors[i % emberColors.size]
        )
    }
    // Figur wackelt und wird kurz zusammengedrückt.
    val shake = sin(boom * 42.0) * 0.16 * (1.0 - boom)
    val squash = 1.0 - sin((boom.coerceAtMost(0.55) / 0.55) * PI) * 0.14
    return EffectFrame(particles, squash = squash, shakeX = shake)
}
