package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Die wählbaren Spielmodi (Sprint 3: Klassisch, Infektion,
 * Versteinern; Kronenklau/Bombenfangen/Party-Mix bleiben Sprint 4).
 * Die Ordinalzahl wird im Protokoll und in den Einstellungen
 * gespeichert – Reihenfolge nicht ändern, neue Modi hinten anhängen.
 */
enum class GameModeType(
    val label: String,
    val emoji: String,
    val description: String
) {
    CLASSIC(
        label = "Klassisch",
        emoji = "🏃",
        description = "Ein Fänger mit rotem Schal! Wer gefangen wird, " +
            "wird selbst Fänger. Punkte fürs Weglaufen und Fangen."
    ),
    INFECTION(
        label = "Infektion",
        emoji = "🦠",
        description = "Vorsicht, ansteckend! Gefangene werden selbst " +
            "Infizierte und jagen mit. Der letzte Läufer bekommt " +
            "einen dicken Bonus!"
    ),
    FREEZE(
        label = "Versteinern",
        emoji = "🗿",
        description = "Gefangene erstarren zu Stein! Freunde können " +
            "sie durch Berührung befreien. Schafft der Fänger alle?"
    );

    val displayName: String get() = "$label $emoji"

    fun create(): GameMode = when (this) {
        CLASSIC -> ClassicMode()
        INFECTION -> InfectionMode()
        FREEZE -> FreezeMode()
    }

    companion object {
        /** Kaputte/alte Werte fallen auf Klassisch zurück. */
        fun fromOrdinal(ordinal: Int?): GameModeType =
            entries.getOrElse(ordinal ?: 0) { CLASSIC }
    }
}

/**
 * Regelwerk eines Spielmodus. Kronenklau und Bombenfangen kommen
 * in Sprint 4 als eigene Klassen dazu – Simulation, Bots und
 * Netzwerk bleiben gleich. Leitprinzip: Niemand scheidet aus.
 */
interface GameMode {
    val id: String
    val displayName: String

    /** Rollen und Startpositionen vergeben. */
    fun setup(game: Game, random: Random)

    /**
     * Wird bei jeder Berührung zweier Spieler aufgerufen (beide Reihenfolgen
     * werden geprüft, bis ein Modus die Berührung "verbraucht").
     * Rückgabe true, wenn die Berührung eine Wirkung hatte.
     */
    fun onTouch(game: Game, a: PlayerState, b: PlayerState): Boolean

    /** Laufende Regeln pro Simulationsschritt (z. B. Überlebenspunkte). */
    fun onTick(game: Game, dt: Double)

    /** true, wenn die Runde vor Zeitablauf endet. */
    fun isRoundOver(game: Game): Boolean

    /** Warum die Runde endet (nur wenn [isRoundOver]). */
    fun endReason(game: Game): EndReason? = null

    /**
     * Einmalig beim Rundenende aufgerufen (Boni vergeben).
     * [reason] sagt, warum die Runde geendet ist.
     */
    fun onRoundEnd(game: Game, reason: EndReason) {}

    /**
     * Ein Spieler hat die Runde verlassen (schon aus der Liste
     * entfernt). Rollen ggf. neu vergeben oder Runde beenden.
     */
    fun onPlayerRemoved(game: Game, leaving: PlayerState, random: Random) {
        // Standard (Klassisch/Versteinern): Fänger-Rolle weitergeben.
        if (leaving.role == Role.CATCHER &&
            game.players.none { it.role == Role.CATCHER }
        ) {
            val next = game.players
                .filter { it.role == Role.RUNNER }
                .randomOrNull(random)
            if (next == null) {
                game.finishNow(EndReason.ALL_FROZEN)
            } else {
                next.role = Role.CATCHER
                next.slowUntil = game.time + Balance.SLOW_SECONDS
            }
        }
    }

    /** Geschwindigkeitsfaktor für einen Spieler (z. B. Fänger-Bonus). */
    fun speedFactor(game: Game, player: PlayerState): Double = 1.0
}

/** Gemeinsamer Start: Fänger in die Mitte, Läufer auf den Ring. */
internal fun setupCatchers(game: Game, random: Random) {
    game.players.forEach { it.role = Role.RUNNER }
    val catcherCount = Balance.catcherCountFor(game.players.size)
        .coerceAtMost(game.players.size - 1).coerceAtLeast(1)
    val catchers = game.players.shuffled(random).take(catcherCount)
    catchers.forEach { it.role = Role.CATCHER }
    placePlayers(game, catchers)
}

/** Verteilt Läufer gleichmäßig auf einem Ring, Fänger in die Mitte. */
internal fun placePlayers(game: Game, catchers: List<PlayerState>) {
    val runners = game.players.filter { it !in catchers }
    catchers.forEachIndexed { index, catcher ->
        val angle = index * (2.0 * Math.PI / catchers.size.coerceAtLeast(1))
        val offset = if (catchers.size == 1) 0.0 else Balance.PLAYER_RADIUS * 2.5
        catcher.pos = Vec2(cos(angle) * offset, sin(angle) * offset)
        catcher.vel = Vec2.ZERO
    }
    val ringRadius = game.fieldRadius * 0.72
    runners.forEachIndexed { index, runner ->
        val angle = index * (2.0 * Math.PI / runners.size.coerceAtLeast(1)) - Math.PI / 2
        runner.pos = Vec2(cos(angle) * ringRadius, sin(angle) * ringRadius)
        runner.vel = Vec2.ZERO
    }
}

/**
 * Klassisch: Ein Fänger (ab 7 Spielern zwei, ab 13 drei), Rollenwechsel
 * bei Berührung. Punkte: 1/s als Nicht-Fänger, 15 pro Fang.
 */
class ClassicMode : GameMode {
    override val id: String = "classic"
    override val displayName: String = "Klassisch"

    override fun setup(game: Game, random: Random) = setupCatchers(game, random)

    override fun onTouch(game: Game, a: PlayerState, b: PlayerState): Boolean {
        if (a.role != Role.CATCHER || b.role != Role.RUNNER) return false
        if (b.isImmune(game.time)) return false

        a.score += Balance.POINTS_PER_CATCH
        a.role = Role.RUNNER
        a.immuneUntil = game.time + Balance.IMMUNE_SECONDS
        b.role = Role.CATCHER
        b.slowUntil = game.time + Balance.SLOW_SECONDS
        game.emit(GameEvent.Caught(catcherId = a.id, caughtId = b.id))
        return true
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.RUNNER) {
                player.score += Balance.POINTS_PER_SURVIVAL_SECOND * dt
            }
        }
    }

    override fun isRoundOver(game: Game): Boolean = false

    override fun speedFactor(game: Game, player: PlayerState): Double =
        if (player.role == Role.CATCHER) Balance.CATCHER_SPEED_FACTOR else 1.0
}

/**
 * Infektion: Gefangene werden selbst Infizierte (Fänger), bis nur
 * ein Läufer übrig ist – der bekommt einen Bonus und die Runde
 * endet vorzeitig. Punkte: 1/s als Läufer, 15 pro Infektion,
 * Infizierte keine Sekundenpunkte. Frisch Infizierte haben die
 * Schrecksekunde (1,2 s langsam), damit es nicht sofort weitergeht.
 */
class InfectionMode : GameMode {
    override val id: String = "infection"
    override val displayName: String = "Infektion"

    /** Wie viele Infektionen es schon gab (Duell-Sonderfall unten). */
    private var infections = 0

    override fun setup(game: Game, random: Random) = setupCatchers(game, random)

    override fun onTouch(game: Game, a: PlayerState, b: PlayerState): Boolean {
        if (a.role != Role.CATCHER || b.role != Role.RUNNER) return false
        if (b.isImmune(game.time)) return false

        a.score += Balance.POINTS_PER_CATCH
        b.role = Role.CATCHER
        b.slowUntil = game.time + Balance.SLOW_SECONDS
        infections++
        game.emit(GameEvent.Caught(catcherId = a.id, caughtId = b.id))
        return true
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.RUNNER) {
                player.score += Balance.POINTS_PER_SURVIVAL_SECOND * dt
            }
        }
    }

    override fun isRoundOver(game: Game): Boolean {
        val runners = game.players.count { it.role == Role.RUNNER }
        // Duell (2 Spieler) startet mit einem Läufer – erst nach
        // einer Infektion (0 Läufer) ist dort Schluss.
        return runners == 0 || (infections > 0 && runners <= 1)
    }

    override fun endReason(game: Game): EndReason? =
        if (isRoundOver(game)) EndReason.ALL_INFECTED else null

    override fun onRoundEnd(game: Game, reason: EndReason) {
        if (reason != EndReason.ALL_INFECTED) return
        // Letzter Läufer wird gefeiert (im Duell gibt es keinen mehr).
        game.players.firstOrNull { it.role == Role.RUNNER }
            ?.let { it.score += Balance.LAST_RUNNER_BONUS }
    }

    override fun onPlayerRemoved(game: Game, leaving: PlayerState, random: Random) {
        // Kein Infizierter mehr? Dann wird ein Läufer infiziert.
        if (game.players.none { it.role == Role.CATCHER }) {
            val next = game.players
                .filter { it.role == Role.RUNNER }
                .randomOrNull(random)
            if (next != null) {
                next.role = Role.CATCHER
                next.slowUntil = game.time + Balance.SLOW_SECONDS
                infections++
            }
        }
        // Nur noch ein Läufer (oder gar keiner) übrig: Runde endet,
        // der letzte Läufer bekommt seinen Bonus.
        val runners = game.players.count { it.role == Role.RUNNER }
        if (runners <= 1) {
            game.finishNow(EndReason.ALL_INFECTED)
        }
    }

    override fun speedFactor(game: Game, player: PlayerState): Double =
        if (player.role == Role.CATCHER) Balance.CATCHER_SPEED_FACTOR else 1.0
}

/**
 * Versteinern: Gefangene erstarren (grau, 🗿) und können sich nicht
 * bewegen. Läufer befreien sie durch Berührung (10 Punkte, Befreite
 * 2 s immun). Sind alle Läufer versteinert, gewinnt der Fänger
 * (+30) und die Runde endet; sonst bekommen freie Läufer bei
 * Zeitablauf +10. Punkte: 1/s als freier Läufer, 15 pro
 * Versteinern; Versteinerte und Fänger keine Sekundenpunkte.
 * Befreiung zeigt den Fang-Effekt des Befreiers, nur dezenter
 * (weniger Partikel) – entschieden für v0.3.0.
 */
class FreezeMode : GameMode {
    override val id: String = "freeze"
    override val displayName: String = "Versteinern"

    override fun setup(game: Game, random: Random) = setupCatchers(game, random)

    override fun onTouch(game: Game, a: PlayerState, b: PlayerState): Boolean {
        // Fänger versteinert Läufer.
        if (a.role == Role.CATCHER && b.role == Role.RUNNER) {
            if (b.isImmune(game.time)) return false
            a.score += Balance.POINTS_PER_CATCH
            a.slowUntil = game.time + Balance.SLOW_SECONDS
            b.role = Role.FROZEN
            b.vel = Vec2.ZERO
            game.emit(GameEvent.Caught(catcherId = a.id, caughtId = b.id))
            return true
        }
        // Läufer befreit Versteinerten durch Berührung.
        if (a.role == Role.RUNNER && b.role == Role.FROZEN) {
            a.score += Balance.POINTS_PER_RESCUE
            b.role = Role.RUNNER
            b.immuneUntil = game.time + Balance.FREED_IMMUNE_SECONDS
            game.emit(GameEvent.Freed(rescuerId = a.id, freedId = b.id))
            return true
        }
        return false
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.RUNNER) {
                player.score += Balance.POINTS_PER_SURVIVAL_SECOND * dt
            }
        }
    }

    override fun isRoundOver(game: Game): Boolean =
        game.players.none { it.role == Role.RUNNER }

    override fun endReason(game: Game): EndReason? =
        if (isRoundOver(game)) EndReason.ALL_FROZEN else null

    override fun onRoundEnd(game: Game, reason: EndReason) {
        when (reason) {
            EndReason.ALL_FROZEN -> game.players
                .filter { it.role == Role.CATCHER }
                .forEach { it.score += Balance.ALL_FROZEN_BONUS }

            EndReason.TIME_UP -> game.players
                .filter { it.role == Role.RUNNER }
                .forEach { it.score += Balance.FREE_AT_TIME_UP_BONUS }

            else -> Unit
        }
    }

    override fun onPlayerRemoved(game: Game, leaving: PlayerState, random: Random) {
        // Standard: Fänger-Rolle an freien Läufer weitergeben;
        // gibt es keinen (alle versteinert), endet die Runde.
        super.onPlayerRemoved(game, leaving, random)
        if (game.phase != GamePhase.FINISHED && isRoundOver(game)) {
            game.finishNow(EndReason.ALL_FROZEN)
        }
    }

    override fun speedFactor(game: Game, player: PlayerState): Double =
        if (player.role == Role.CATCHER) Balance.CATCHER_SPEED_FACTOR else 1.0
}
