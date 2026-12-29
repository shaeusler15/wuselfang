package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Spiel-Modifier: zuschaltbare Extras, die mit jedem Modus
 * (inklusive Party-Mix) kombinierbar sind und einzeln geschaltet
 * werden. Die Bit-Werte stehen in der Persistenz (ProfileStore)
 * und im LAN-Protokoll – Reihenfolge/Bits nicht ändern, neue
 * Modifier hinten mit dem nächsten freien Bit anhängen.
 */
enum class GameModifier(
    val label: String,
    val emoji: String,
    val description: String,
    /** Bit in der Modifier-Maske (Persistenz + Protokoll). */
    val bit: Int
) {
    SHRINKING_FIELD(
        label = "Schrumpfendes Feld",
        emoji = "🌀",
        description = "Ab der Halbzeit wird das Feld langsam kleiner, " +
            "bis nur noch gut die Hälfte übrig ist. Niemand scheidet aus!",
        bit = 1
    ),
    SAFE_ISLAND(
        label = "Freimal",
        emoji = "🏝️",
        description = "Auf der hellen Insel bist du kurz sicher – " +
            "aber nur 3 Sekunden und ohne Punkte!",
        bit = 2
    ),
    OBSTACLES(
        label = "Hindernisse",
        emoji = "🌳",
        description = "Bäume und Steine stehen im Feld. " +
            "Drumherum flitzen statt hindurch!",
        bit = 4
    ),
    POWER_UPS(
        label = "Power-ups",
        emoji = "⭐",
        description = "Alle paar Sekunden erscheint ein Sternchen: " +
            "Turbo-Schuh 👟, Schutzschild 🛡️ oder Doppelpunkte ✨!",
        bit = 8
    ),
    SNACKS(
        label = "Naschen",
        emoji = "🍓",
        description = "Leckereien liegen überall: Darüberlaufen " +
            "gibt Punkte! Goldbeere ✨/Torte 🎂 geben 10 – aber " +
            "wer dich fängt, lässt sie fallen und kann sie klauen!",
        bit = 16
    );

    val displayName: String get() = "$label $emoji"
}

/**
 * Welche Modifier aktiv sind (einzeln schaltbar). Standard ist
 * „alles aus“, damit alte Spielstände/Clients/Hosts unverändert
 * laufen. [toMask]/[fromMask] sind das Format für Persistenz
 * (ProfileStore) und Protokoll (Lobby/Start/Snapshot).
 */
data class ModifierSettings(
    val shrinkingField: Boolean = false,
    val safeIsland: Boolean = false,
    val obstacles: Boolean = false,
    val powerUps: Boolean = false,
    val snacks: Boolean = false
) {
    val anyEnabled: Boolean
        get() = shrinkingField || safeIsland || obstacles || powerUps || snacks

    fun isEnabled(modifier: GameModifier): Boolean = when (modifier) {
        GameModifier.SHRINKING_FIELD -> shrinkingField
        GameModifier.SAFE_ISLAND -> safeIsland
        GameModifier.OBSTACLES -> obstacles
        GameModifier.POWER_UPS -> powerUps
        GameModifier.SNACKS -> snacks
    }

    /** Kopie mit einem Modifier an/aus (für Schalter in der UI). */
    fun with(modifier: GameModifier, enabled: Boolean): ModifierSettings =
        when (modifier) {
            GameModifier.SHRINKING_FIELD -> copy(shrinkingField = enabled)
            GameModifier.SAFE_ISLAND -> copy(safeIsland = enabled)
            GameModifier.OBSTACLES -> copy(obstacles = enabled)
            GameModifier.POWER_UPS -> copy(powerUps = enabled)
            GameModifier.SNACKS -> copy(snacks = enabled)
        }

    fun toggled(modifier: GameModifier): ModifierSettings =
        with(modifier, !isEnabled(modifier))

    /** Aktive Modifier in fester Reihenfolge (für Anzeige/Listen). */
    fun enabledModifiers(): List<GameModifier> =
        GameModifier.entries.filter { isEnabled(it) }

    fun toMask(): Int {
        var mask = 0
        if (shrinkingField) mask = mask or GameModifier.SHRINKING_FIELD.bit
        if (safeIsland) mask = mask or GameModifier.SAFE_ISLAND.bit
        if (obstacles) mask = mask or GameModifier.OBSTACLES.bit
        if (powerUps) mask = mask or GameModifier.POWER_UPS.bit
        if (snacks) mask = mask or GameModifier.SNACKS.bit
        return mask
    }

    companion object {
        val NONE = ModifierSettings()
        val ALL = ModifierSettings(
            shrinkingField = true,
            safeIsland = true,
            obstacles = true,
            powerUps = true,
            snacks = true
        )

        /**
         * Maske lesen (Persistenz/Protokoll). Fehlend, negativ oder
         * unbekannte Bits (neuerer Host) werden ignoriert statt
         * abzustürzen – alter Client/Host bedeutet: keine Modifier.
         */
        fun fromMask(mask: Int?): ModifierSettings {
            if (mask == null || mask < 0) return NONE
            return ModifierSettings(
                shrinkingField =
                    mask and GameModifier.SHRINKING_FIELD.bit != 0,
                safeIsland = mask and GameModifier.SAFE_ISLAND.bit != 0,
                obstacles = mask and GameModifier.OBSTACLES.bit != 0,
                powerUps = mask and GameModifier.POWER_UPS.bit != 0,
                snacks = mask and GameModifier.SNACKS.bit != 0
            )
        }
    }
}

/**
 * Schrumpfendes Feld 🌀 als reine Funktion: Zeitanteil der Runde
 * (0 = Start, 1 = Ende) → Faktor auf den Basis-Feldradius.
 * Bis zur Halbzeit bleibt das Feld voll groß, danach schrumpft
 * es weich (Smoothstep: sanfter Anfang und sanftes Ende) auf
 * [Balance.SHRINK_END_FACTOR] am Rundenende.
 *
 * Anzeige-Entscheidung (Host/Client/Training konsistent):
 * [Game.fieldRadius] ist immer der AKTUELLE Radius und steht so
 * auch im Snapshot – alte Clients zeichnen das schrumpfende Feld
 * dadurch automatisch richtig, ohne die Funktion zu kennen.
 * Neue Clients bekommen zusätzlich Basisradius + Modifier-Maske
 * und können den Verlauf lokal vorhersagen/interpolieren.
 */
object ShrinkingField {
    fun factorAt(elapsedFraction: Double): Double {
        val fraction = elapsedFraction.coerceIn(0.0, 1.0)
        if (fraction <= Balance.SHRINK_START_FRACTION) return 1.0
        val t = (fraction - Balance.SHRINK_START_FRACTION) /
            (1.0 - Balance.SHRINK_START_FRACTION)
        // Smoothstep 3t²-2t³: startet und endet ohne Ruck.
        val smooth = t * t * (3.0 - 2.0 * t)
        return 1.0 - (1.0 - Balance.SHRINK_END_FACTOR) * smooth
    }

    /** Faktor zu einer Spielzeit (Sekunden) bei gegebener Rundendauer. */
    fun factorAt(timeSeconds: Double, roundSeconds: Double): Double {
        if (roundSeconds <= 0.0) return Balance.SHRINK_END_FACTOR
        return factorAt(timeSeconds / roundSeconds)
    }
}

/** Freimal-Insel 🏝️: helle sichere Insel mit fester Position pro Runde. */
data class SafeIsland(
    val pos: Vec2,
    val radius: Double
) {
    /** Steht ein Punkt (Figurenmittelpunkt) auf der Insel? */
    fun contains(point: Vec2): Boolean = point.distanceTo(pos) <= radius
}

/** Hindernis-Art (Ordinal wird im Protokoll übertragen, nicht umsortieren). */
enum class ObstacleKind(val label: String, val emoji: String) {
    TREE("Baum", "🌳"),
    ROCK("Stein", "🪨")
}

/** Kreis-Hindernis 🌳: Figuren gleiten an der Kante entlang. */
data class Obstacle(
    val pos: Vec2,
    val radius: Double,
    val kind: ObstacleKind
)

/**
 * Power-up-Arten ⭐ (Ordinal wird im Protokoll übertragen,
 * neue Arten hinten anhängen).
 */
enum class PowerUpKind(val label: String, val emoji: String) {
    /** 5 s +25 % Geschwindigkeit. */
    TURBO("Turbo-Schuh", "👟"),

    /**
     * Der nächste Fang/Infektion/Versteinern/Kronenklau prallt ab
     * (einmalig, kein Rollenwechsel, danach kurzer Schutz).
     * Bleibt aktiv, bis er verbraucht wird oder die Runde endet.
     * Die Bombe blockt er bewusst NICHT (sie ist kein Fang).
     */
    SHIELD("Schutzschild", "🛡️"),

    /**
     * 10 s doppelte Punkte. Zählt für alle positiven Punkte in
     * diesem Fenster: Sekundenpunkte (Überleben/Krone), Fang/
     * Infektion/Versteinern, Befreien, Kronenklau, Bomben-
     * Weitergabe und Rundenende-Boni, falls dann noch aktiv.
     * Nicht verdoppelt: Bomben-Explosionsabzug und die
     * Median-Startpunkte von Späteinsteigern.
     */
    DOUBLE_POINTS("Doppelpunkte", "✨");

    val displayName: String get() = "$label $emoji"
}

/** Ein Sternchen auf dem Feld (maximal eins gleichzeitig). */
data class FieldPowerUp(
    val pos: Vec2,
    val kind: PowerUpKind,
    val spawnedAt: Double,
    val expiresAt: Double
) {
    fun remainingSeconds(now: Double): Double =
        (expiresAt - now).coerceAtLeast(0.0)
}

/**
 * Aktiver Power-up-Effekt eines Spielers (für UI-Anzeige).
 * [remainingSeconds] ist null beim Schutzschild, weil er erst
 * beim Abprallen verbraucht wird und nicht ablaufen kann.
 */
data class ActivePowerUpEffect(
    val kind: PowerUpKind,
    val remainingSeconds: Double?
)

/** Ergebnis einer Hindernis-Kollision (Position/Geschwindigkeit danach). */
data class ObstacleCollision(
    val pos: Vec2,
    val vel: Vec2,
    val hit: Boolean
)

/**
 * Kreis-Kollision mit Hindernissen: Die Figur wird aus dem
 * Hindernis herausgeschoben und die Geschwindigkeit Richtung
 * Hindernis-Mitte entfernt – die tangentiale Komponente bleibt,
 * die Figur gleitet also an der Kante entlang statt zu kleben.
 * Gilt auch im Dash, weil [Game] das nach jeder Bewegung anwendet.
 */
fun resolveObstacleCollision(
    pos: Vec2,
    vel: Vec2,
    obstacles: List<Obstacle>
): ObstacleCollision {
    var resultPos = pos
    var resultVel = vel
    var hit = false
    // Zwei Durchläufe, falls das Herausschieben aus einem
    // Hindernis in ein zweites hineinführt.
    repeat(2) {
        obstacles.forEach { obstacle ->
            val minDistance = obstacle.radius + Balance.PLAYER_RADIUS
            val delta = resultPos - obstacle.pos
            val distance = delta.length
            if (distance < minDistance) {
                hit = true
                val normal = if (distance < 1e-9) {
                    Vec2(1.0, 0.0)
                } else {
                    delta * (1.0 / distance)
                }
                resultPos = obstacle.pos + normal * minDistance
                val inwardSpeed = resultVel.x * normal.x +
                    resultVel.y * normal.y
                if (inwardSpeed < 0.0) {
                    resultVel -= normal * inwardSpeed
                }
            }
        }
    }
    return ObstacleCollision(resultPos, resultVel, hit)
}

/**
 * Bot-Steering um Hindernisse: gewünschte Richtung so verbiegen,
 * dass die Figur tangential am Hindernis vorbeiläuft (plus
 * sanfte Abstoßung). Die Tangente wird auf der Seite gewählt,
 * die der gewünschten Richtung näher liegt – dadurch bleibt
 * kein Bot frontal am Baum hängen. Rückgabe ist nicht normiert.
 */
fun steerAroundObstacles(
    pos: Vec2,
    desired: Vec2,
    obstacles: List<Obstacle>
): Vec2 {
    if (obstacles.isEmpty() || desired.length < 1e-9) return desired
    var result = desired
    obstacles.forEach { obstacle ->
        val away = pos - obstacle.pos
        val distance = away.length
        val influence = obstacle.radius + Balance.PLAYER_RADIUS +
            Balance.OBSTACLE_STEER_RANGE
        if (distance < influence) {
            val normal = if (distance < 1e-9) {
                Vec2(1.0, 0.0)
            } else {
                away * (1.0 / distance)
            }
            // Nähe 0 (weit) .. 1 (direkt an der Kante).
            val closeness = (1.0 - (distance - obstacle.radius -
                Balance.PLAYER_RADIUS) / Balance.OBSTACLE_STEER_RANGE)
                .coerceIn(0.0, 1.0)
            // Nur steuern, wenn das Hindernis überhaupt im Weg liegt
            // (gewünschte Richtung zeigt grob darauf zu) oder die
            // Figur schon sehr nah dran ist.
            val headingInto = desired.normalized().let {
                it.x * -normal.x + it.y * -normal.y
            }
            if (headingInto > -0.2 || closeness > 0.7) {
                var tangent = Vec2(-normal.y, normal.x)
                val tangentDot = tangent.x * desired.x +
                    tangent.y * desired.y
                if (tangentDot < 0.0) tangent = tangent * -1.0
                result += tangent * (closeness * 1.6)
                result += normal * (closeness * closeness * 0.9)
            }
        }
    }
    return result
}

/**
 * Zufällige, aber faire Platzierung von Insel/Hindernissen/
 * Power-ups. Reine Funktionen mit injizierbarem Zufall, damit
 * Tests viele Seeds prüfen können.
 *
 * [placementRadius] ist der Radius, in dem platziert werden darf:
 * Normalerweise der Basis-Feldradius, bei aktivem Schrumpfen der
 * Endradius – so bleiben Insel und Hindernisse die ganze Runde
 * im Feld statt am Ende draußen zu stehen.
 */
object ModifierPlacement {

    /** Inselradius, bei kleinem Feld (Duell + Schrumpfen) kleiner. */
    fun safeIslandRadiusFor(placementRadius: Double): Double =
        (placementRadius * 0.32).coerceIn(
            Balance.SAFE_ISLAND_MIN_RADIUS,
            Balance.SAFE_ISLAND_RADIUS
        )

    /** Hindernis-Anzahl nach Spielerzahl (2–4). */
    fun obstacleCountFor(playerCount: Int): Int = when {
        playerCount >= 7 -> 4
        playerCount >= 4 -> 3
        else -> 2
    }

    /**
     * Inselposition: nicht zu nah am Rand (ganz im Feld) und nicht
     * auf dem Mitte-Spawn der Fänger/Träger. Zufallsversuche mit
     * Abstandsregeln, danach deterministischer Winkel-Scan als
     * Fallback, damit es immer eine gültige Position gibt.
     */
    fun placeSafeIsland(
        placementRadius: Double,
        random: Random,
        arenaForm: ArenaForm = ArenaForm.DEFAULT
    ): SafeIsland {
        val radius = safeIslandRadiusFor(placementRadius)
        val margin = radius + Balance.ARENA_PLACEMENT_MARGIN
        val minCenterDistance =
            radius + Balance.PLAYER_RADIUS + 0.5
        repeat(200) {
            val pos = Vec2(
                (random.nextDouble() * 2 - 1) *
                    (ArenaShape.halfWidth(placementRadius, arenaForm) - margin),
                (random.nextDouble() * 2 - 1) *
                    (ArenaShape.halfHeight(placementRadius, arenaForm) - margin)
            )
            if (ArenaShape.contains(pos, placementRadius, margin, arenaForm) &&
                pos.length >= minCenterDistance - 1e-9
            ) {
                return SafeIsland(pos, radius)
            }
        }
        return SafeIsland(
            Vec2(0.0, ArenaShape.halfHeight(placementRadius, arenaForm) * 0.55),
            radius
        )
    }

    /**
     * Hindernisse platzieren: Mindestabstände zu Rand, Mitte-Spawn,
     * Freimal und untereinander (mit Durchgangs-Lücke). Erst
     * Zufallsversuche, dann ein deterministischer Scan, der die
     * Position mit dem größten Mindestabstand nimmt – so bleibt
     * kein Hindernis in einem anderen oder auf der Insel stecken.
     */
    fun placeObstacles(
        playerCount: Int,
        placementRadius: Double,
        island: SafeIsland?,
        random: Random,
        arenaForm: ArenaForm = ArenaForm.DEFAULT
    ): List<Obstacle> {
        val wanted = obstacleCountFor(playerCount)
        val placed = mutableListOf<Obstacle>()
        for (index in 0 until wanted) {
            val kind = if (index % 2 == 0) {
                ObstacleKind.TREE
            } else {
                ObstacleKind.ROCK
            }
            val radius = obstacleRadiusFor(placementRadius, kind)
            val obstacle = placeOneObstacle(
                radius, kind, placementRadius, island, placed, random,
                arenaForm
            )
            if (obstacle != null) placed += obstacle
        }
        return placed
    }

    /** Hindernisradius, bei kleinem Feld kleiner; Steine etwas kleiner. */
    fun obstacleRadiusFor(
        placementRadius: Double,
        kind: ObstacleKind
    ): Double {
        val base = (placementRadius * 0.18).coerceIn(
            Balance.OBSTACLE_MIN_RADIUS,
            Balance.OBSTACLE_MAX_RADIUS
        )
        return if (kind == ObstacleKind.ROCK) base * 0.85 else base
    }

    private fun placeOneObstacle(
        radius: Double,
        kind: ObstacleKind,
        placementRadius: Double,
        island: SafeIsland?,
        placed: List<Obstacle>,
        random: Random,
        arenaForm: ArenaForm = ArenaForm.DEFAULT
    ): Obstacle? {
        val margin = radius + Balance.ARENA_PLACEMENT_MARGIN
        val minCenterDistance = radius + Balance.PLAYER_RADIUS + 0.5

        fun hardOk(pos: Vec2): Boolean {
            if (!ArenaShape.contains(pos, placementRadius, margin, arenaForm)) {
                return false
            }
            if (pos.length < minCenterDistance - 1e-9) return false
            if (island != null &&
                pos.distanceTo(island.pos) <
                radius + island.radius + 1.0
            ) {
                return false
            }
            return placed.all {
                pos.distanceTo(it.pos) >= radius + it.radius + 2.0
            }
        }

        fun softOk(pos: Vec2): Boolean {
            if (!hardOk(pos)) return false
            if (island != null &&
                pos.distanceTo(island.pos) <
                radius + island.radius + Balance.PLAYER_RADIUS * 1.5
            ) {
                return false
            }
            // Durchgangs-Lücke zwischen Hindernissen, damit man
            // dazwischen durchflitzen kann.
            return placed.all {
                pos.distanceTo(it.pos) >=
                    radius + it.radius + Balance.PLAYER_RADIUS * 1.5
            }
        }

        repeat(300) {
            val pos = Vec2(
                (random.nextDouble() * 2 - 1) *
                    (ArenaShape.halfWidth(placementRadius, arenaForm) - margin),
                (random.nextDouble() * 2 - 1) *
                    (ArenaShape.halfHeight(placementRadius, arenaForm) - margin)
            )
            if (softOk(pos)) return Obstacle(pos, radius, kind)
        }
        // Deterministischer Scan: beste Position (größter
        // Mindestabstand zu Insel/Hindernissen/Mitte) gewinnt.
        var best: Vec2? = null
        var bestScore = -1.0
        var angleStep = 0
        while (angleStep < 72) {
            val angle = angleStep * 2.0 * Math.PI / 72.0
            var ring = 0
            while (ring <= 4) {
                val f = ring / 4.0
                val pos = Vec2(
                    cos(angle) * ArenaShape.halfWidth(placementRadius, arenaForm) * f,
                    sin(angle) * ArenaShape.halfHeight(placementRadius, arenaForm) * f
                )
                if (hardOk(pos)) {
                    var score = pos.length - minCenterDistance
                    if (island != null) {
                        score = minOf(
                            score,
                            pos.distanceTo(island.pos) -
                                radius - island.radius
                        )
                    }
                    placed.forEach {
                        score = minOf(
                            score,
                            pos.distanceTo(it.pos) - radius - it.radius
                        )
                    }
                    if (score > bestScore) {
                        bestScore = score
                        best = pos
                    }
                }
                ring++
            }
            angleStep++
        }
        return best?.let { Obstacle(it, radius, kind) }
    }

    /**
     * Freie Position für ein Power-up-Sternchen: im aktuellen Feld,
     * nicht in einem Hindernis, nicht auf dem Freimal und nicht
     * direkt auf einer Figur (sonst wäre es sofort eingesammelt).
     * Null, wenn trotz Fallback-Scan nichts frei ist (dann versucht
     * es [Game] beim nächsten Intervall erneut).
     */
    fun randomFreePosition(
        fieldRadius: Double,
        obstacles: List<Obstacle>,
        island: SafeIsland?,
        playerPositions: List<Vec2>,
        random: Random,
        arenaForm: ArenaForm = ArenaForm.DEFAULT
    ): Vec2? {
        val margin = Balance.PLAYER_RADIUS * 1.5

        fun ok(pos: Vec2, playerGap: Double): Boolean {
            if (!ArenaShape.contains(pos, fieldRadius, margin, arenaForm)) {
                return false
            }
            if (island != null &&
                pos.distanceTo(island.pos) < island.radius + 2.0
            ) {
                return false
            }
            if (obstacles.any {
                    pos.distanceTo(it.pos) <
                        it.radius + Balance.POWER_UP_PICKUP_DISTANCE
                }
            ) {
                return false
            }
            return playerPositions.all {
                pos.distanceTo(it) >= playerGap
            }
        }

        repeat(200) {
            val pos = Vec2(
                (random.nextDouble() * 2 - 1) *
                    (ArenaShape.halfWidth(fieldRadius, arenaForm) - margin),
                (random.nextDouble() * 2 - 1) *
                    (ArenaShape.halfHeight(fieldRadius, arenaForm) - margin)
            )
            if (ok(pos, Balance.POWER_UP_PLAYER_GAP)) return pos
        }
        // Fallback-Scan mit kleinerem Spieler-Abstand.
        var angleStep = 0
        while (angleStep < 36) {
            val angle = angleStep * 2.0 * Math.PI / 36.0
            var ring = 1
            while (ring <= 4) {
                val f = ring / 4.0
                val pos = Vec2(
                    cos(angle) * ArenaShape.halfWidth(fieldRadius, arenaForm) * f,
                    sin(angle) * ArenaShape.halfHeight(fieldRadius, arenaForm) * f
                )
                if (ok(pos, Balance.POWER_UP_PICKUP_DISTANCE + 1.0)) {
                    return pos
                }
                ring++
            }
            angleStep++
        }
        return null
    }
}
