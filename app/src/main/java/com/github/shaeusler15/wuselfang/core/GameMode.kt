package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Regelwerk eines Spielmodus. Die anderen vier Modi (Infektion,
 * Versteinern, Kronenklau, Bombenfangen) kommen später als eigene
 * Klassen dazu – Simulation, Bots und Netzwerk bleiben gleich.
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

    /** Geschwindigkeitsfaktor für einen Spieler (z. B. Fänger-Bonus). */
    fun speedFactor(game: Game, player: PlayerState): Double = 1.0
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

    override fun setup(game: Game, random: Random) {
        game.players.forEach { it.role = Role.RUNNER }
        val catcherCount = Balance.catcherCountFor(game.players.size)
            .coerceAtMost(game.players.size - 1).coerceAtLeast(1)
        val catchers = game.players.shuffled(random).take(catcherCount)
        catchers.forEach { it.role = Role.CATCHER }
        placePlayers(game, catchers)
    }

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
