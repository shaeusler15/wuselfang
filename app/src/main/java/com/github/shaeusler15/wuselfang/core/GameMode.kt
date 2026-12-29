package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Die wählbaren Spielmodi (Sprint 3: Klassisch, Infektion,
 * Versteinern; Sprint 4: Kronenklau, Bombenfangen, Party-Mix).
 * Die Ordinalzahl wird im Protokoll und in den Einstellungen
 * gespeichert – Reihenfolge nicht ändern, neue Modi hinten anhängen.
 * [PARTY] ist kein eigenes Regelwerk: Jede Runde läuft ein anderer
 * der fünf Modi (siehe PartySession), [create] liefert dafür nur
 * einen Klassisch-Fallback.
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
    ),
    CROWN(
        label = "Kronenklau",
        emoji = "👑",
        description = "Wer die Krone trägt, sammelt 2 Punkte pro " +
            "Sekunde und ist ein bisschen schneller! Berührung " +
            "klaut die Krone (+5), danach 1 Sekunde Klauschutz."
    ),
    BOMB(
        label = "Bombenfangen",
        emoji = "💣",
        description = "Die Bombe tickt! Gib sie per Berührung weiter " +
            "(+5), bevor sie explodiert (−20). Je schneller sie " +
            "blinkt, desto knapper wird es!"
    ),
    PARTY(
        label = "Party-Mix",
        emoji = "🎉",
        description = "Jede Runde ein anderer Modus! Die Punkte " +
            "zählen zur Gesamtrangliste zusammen – wer führt " +
            "nach vielen Runden?"
    );

    val displayName: String get() = "$label $emoji"

    /**
     * Modus erzeugen. [random] steuert nur die Bomben-
     * Zündschnur/Explosion (Tests seeden ihn für
     * deterministische Läufe, Spiel = Zufall).
     */
    fun create(random: Random = Random.Default): GameMode = when (this) {
        CLASSIC -> ClassicMode()
        INFECTION -> InfectionMode()
        FREEZE -> FreezeMode()
        CROWN -> CrownMode()
        BOMB -> BombMode(random)
        // Party-Mix wählt pro Runde einen echten Modus
        // (PartySession); Fallback nur für Sicherheit.
        PARTY -> ClassicMode()
    }

    companion object {
        /** Die fünf echten Modi (ohne Party-Mix). */
        val playableModes: List<GameModeType> =
            listOf(CLASSIC, INFECTION, FREEZE, CROWN, BOMB)

        /** Kaputte/alte Werte fallen auf Klassisch zurück. */
        fun fromOrdinal(ordinal: Int?): GameModeType =
            entries.getOrElse(ordinal ?: 0) { CLASSIC }
    }
}

/**
 * Regelwerk eines Spielmodus. Leitprinzip: Niemand scheidet aus
 * und schaut zu.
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
            // Kein freier Läufer (Versteinern, alle
            // versteinert): ein Versteinerter taut als
            // neuer Fänger auf, statt die Runde ohne
            // Fänger zu beenden (Audit v0.14.0).
            val next = game.players
                .filter { it.role == Role.RUNNER }
                .randomOrNull(random)
                ?: game.players.firstOrNull {
                    it.role == Role.FROZEN
                }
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
    val catchers = game.startRoleChoice.resolve(
        game.players, catcherCount, random
    )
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
    runners.forEachIndexed { index, runner ->
        val angle = index * (2.0 * Math.PI / runners.size.coerceAtLeast(1)) - Math.PI / 2
        runner.pos = Vec2(
            cos(angle) * ArenaShape.halfWidth(game.fieldRadius, game.arenaForm) * 0.72,
            sin(angle) * ArenaShape.halfHeight(game.fieldRadius, game.arenaForm) * 0.72
        )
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

        game.awardPoints(a, Balance.POINTS_PER_CATCH)
        a.role = Role.RUNNER
        a.immuneUntil = game.time + Balance.IMMUNE_SECONDS
        b.role = Role.CATCHER
        b.slowUntil = game.time + Balance.SLOW_SECONDS
        a.catches++
        game.emit(GameEvent.Caught(catcherId = a.id, caughtId = b.id))
        return true
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.RUNNER) {
                game.awardPoints(player, Balance.POINTS_PER_SURVIVAL_SECOND * dt)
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

        game.awardPoints(a, Balance.POINTS_PER_CATCH)
        b.role = Role.CATCHER
        b.slowUntil = game.time + Balance.SLOW_SECONDS
        infections++
        a.catches++
        game.emit(GameEvent.Caught(catcherId = a.id, caughtId = b.id))
        return true
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.RUNNER) {
                game.awardPoints(player, Balance.POINTS_PER_SURVIVAL_SECOND * dt)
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
            ?.let { game.awardPoints(it, Balance.LAST_RUNNER_BONUS) }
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
                // Audit v0.14.0: Ernennung nach Abgang ist
                // keine Infektion – sonst endete die Runde
                // sofort mit Bonus, obwohl noch niemand
                // gefangen wurde (3 Spieler, Fänger geht).
            }
        }
        // Runde endet erst, wenn wirklich infiziert wurde
        // und nur noch ein Läufer übrig ist (oder keiner).
        val runners = game.players.count { it.role == Role.RUNNER }
        if (runners == 0 || (infections > 0 && runners <= 1)) {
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

    /** Seit wann alle Läufer versteinert sind (End-Pause). */
    private var allFrozenSince: Double? = null

    override fun setup(game: Game, random: Random) = setupCatchers(game, random)

    override fun onTouch(game: Game, a: PlayerState, b: PlayerState): Boolean {
        // Fänger versteinert Läufer.
        if (a.role == Role.CATCHER && b.role == Role.RUNNER) {
            if (b.isImmune(game.time)) return false
            game.awardPoints(a, Balance.POINTS_PER_CATCH)
            a.slowUntil = game.time + Balance.SLOW_SECONDS
            b.role = Role.FROZEN
            b.vel = Vec2.ZERO
            a.catches++
            a.freezes++
            game.emit(
                GameEvent.Caught(
                    catcherId = a.id, caughtId = b.id, frozen = true
                )
            )
            return true
        }
        // Läufer befreit Versteinerten durch Berührung.
        if (a.role == Role.RUNNER && b.role == Role.FROZEN) {
            game.awardPoints(a, Balance.POINTS_PER_RESCUE)
            b.role = Role.RUNNER
            b.immuneUntil = game.time + Balance.FREED_IMMUNE_SECONDS
            a.frees++
            game.emit(GameEvent.Freed(rescuerId = a.id, freedId = b.id))
            return true
        }
        return false
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.RUNNER) {
                game.awardPoints(player, Balance.POINTS_PER_SURVIVAL_SECOND * dt)
            }
        }
    }

    override fun isRoundOver(game: Game): Boolean {
        if (game.players.any { it.role == Role.RUNNER }) {
            // Jemand frei (oder Späteinsteiger): Pause abgebrochen.
            allFrozenSince = null
            return false
        }
        if (game.players.none { it.role == Role.FROZEN }) {
            return false
        }
        // Alle versteinert: kurze Feier-Pause statt abruptem
        // Podium (v0.12.3). Der Versteinerte sieht noch, was
        // passiert ist, der Fänger darf sich freuen.
        val since = allFrozenSince ?: game.time.also {
            allFrozenSince = it
        }
        return game.time - since >=
            Balance.ALL_FROZEN_END_DELAY_SECONDS
    }

    override fun endReason(game: Game): EndReason? =
        if (isRoundOver(game)) EndReason.ALL_FROZEN else null

    override fun onRoundEnd(game: Game, reason: EndReason) {
        when (reason) {
            EndReason.ALL_FROZEN -> game.players
                .filter { it.role == Role.CATCHER }
                .forEach { game.awardPoints(it, Balance.ALL_FROZEN_BONUS) }

            EndReason.TIME_UP -> game.players
                .filter { it.role == Role.RUNNER }
                .forEach { game.awardPoints(it, Balance.FREE_AT_TIME_UP_BONUS) }

            else -> Unit
        }
    }

    override fun onPlayerRemoved(game: Game, leaving: PlayerState, random: Random) {
        // Standard: Fänger-Rolle an freien Läufer weitergeben;
        // gibt es keinen (alle versteinert), endet die Runde.
        super.onPlayerRemoved(game, leaving, random)
        // Kein Sofort-Ende: isRoundOver zählt die Feier-Pause
        // ab, die Spielschleife beendet die Runde danach.
    }

    override fun speedFactor(game: Game, player: PlayerState): Double =
        if (player.role == Role.CATCHER) Balance.CATCHER_SPEED_FACTOR else 1.0
}

/** Gemeinsamer Start für Kronenklau/Bombenfangen: Träger in die Mitte. */
internal fun setupCarrier(game: Game, random: Random, role: Role): PlayerState {
    game.players.forEach { it.role = Role.RUNNER }
    val carrier = game.startRoleChoice.resolve(
        game.players, 1, random
    ).first()
    carrier.role = role
    placePlayers(game, listOf(carrier))
    return carrier
}

/**
 * Kronenklau: Ein Spieler trägt die Krone (👑) und sammelt
 * 2 Punkte/s, alle anderen 0/s – Jagen lohnt sich also.
 * Berührung klaut die Krone (+5 für den Klauenden, sein
 * Fang-Effekt spielt an der alten Träger-Figur), der neue
 * Träger hat 1 s Klauschutz. Ausgleich (entschieden Sprint 4):
 * Der Träger ist 4 % schneller. Geht der Träger, bekommt ein
 * zufälliger anderer Spieler die Krone (mit Klauschutz).
 */
class CrownMode : GameMode {
    override val id: String = "crown"
    override val displayName: String = "Kronenklau"

    override fun setup(game: Game, random: Random) {
        setupCarrier(game, random, Role.CROWN)
    }

    override fun onTouch(game: Game, a: PlayerState, b: PlayerState): Boolean {
        if (a.role != Role.RUNNER || b.role != Role.CROWN) return false
        // Klauschutz des Trägers; ein selbst geschützter Spieler
        // (z. B. Späteinsteiger) kann auch nicht klauen.
        if (b.isImmune(game.time) || a.isImmune(game.time)) return false

        game.awardPoints(a, Balance.POINTS_PER_CROWN_STEAL)
        a.crownSteals++
        a.role = Role.CROWN
        a.immuneUntil = game.time + Balance.CROWN_PROTECT_SECONDS
        b.role = Role.RUNNER
        game.emit(GameEvent.CrownStolen(thiefId = a.id, victimId = b.id))
        return true
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.CROWN) {
                game.awardPoints(player, Balance.CROWN_POINTS_PER_SECOND * dt)
                // Auf dem Freimal gibt es keine Punkte, also zählt
                // die Zeit dort auch nicht als Kronenzeit.
                if (!player.islandProtected) {
                    player.crownSeconds += dt
                }
            }
        }
    }

    override fun isRoundOver(game: Game): Boolean = false

    override fun onPlayerRemoved(game: Game, leaving: PlayerState, random: Random) {
        if (leaving.role == Role.CROWN &&
            game.players.none { it.role == Role.CROWN }
        ) {
            val next = game.players.randomOrNull(random) ?: return
            next.role = Role.CROWN
            next.immuneUntil = game.time + Balance.CROWN_PROTECT_SECONDS
        }
    }

    override fun speedFactor(game: Game, player: PlayerState): Double =
        if (player.role == Role.CROWN) Balance.CROWN_SPEED_FACTOR else 1.0
}

/**
 * Bombenfangen: Ein Spieler trägt die tickende Bombe (💣) und
 * gibt sie per Berührung weiter (+5, Fang-Effekt des
 * Weitergebenden am Empfänger, Empfänger 0,8 s vor Rückgabe
 * geschützt). Der Countdown läuft pro Bombe zufällig 20–35 s
 * und ist nur grob als Blinkfrequenz sichtbar ([urgency],
 * 0 = entspannt, 1 = gleich knallt es) – keine Sekundenanzeige.
 * Alle ohne Bombe bekommen 1/s, der Träger 0/s und ist wie ein
 * Fänger 6 % schneller. Explosion: Träger −20 Punkte (nie
 * unter 0), 💣-Animation, Schrecksekunde, neue Bombe mit neuem
 * Countdown an einen zufälligen anderen Spieler. Niemand
 * scheidet aus. Geht der Träger, wandert die Bombe mit
 * weiterlaufendem Countdown an einen zufälligen anderen.
 */
class BombMode(
    private val random: Random = Random.Default
) : GameMode {
    override val id: String = "bomb"
    override val displayName: String = "Bombenfangen"

    /** Restzeit der laufenden Bombe (nur intern, nie angezeigt). */
    var fuseLeftSeconds: Double = Balance.BOMB_FUSE_MAX_SECONDS
        private set

    /** Wie dringend es ist: 0 entspannt … 1 Explosion steht bevor. */
    val urgency: Double
        get() = (1.0 - fuseLeftSeconds / Balance.BOMB_FUSE_MAX_SECONDS)
            .coerceIn(0.0, 1.0)

    private fun newFuse(): Double =
        Balance.BOMB_FUSE_MIN_SECONDS + random.nextDouble() *
            (Balance.BOMB_FUSE_MAX_SECONDS - Balance.BOMB_FUSE_MIN_SECONDS)

    override fun setup(game: Game, random: Random) {
        setupCarrier(game, random, Role.BOMB)
        fuseLeftSeconds = newFuse()
    }

    override fun onTouch(game: Game, a: PlayerState, b: PlayerState): Boolean {
        if (a.role != Role.BOMB || b.role != Role.RUNNER) return false
        // Rückgabe-Schutz: geschützter Empfänger nimmt die Bombe
        // nicht, geschützter Träger kann sie noch nicht abgeben.
        if (a.isImmune(game.time) || b.isImmune(game.time)) return false

        game.awardPoints(a, Balance.POINTS_PER_BOMB_PASS)
        a.bombPasses++
        a.role = Role.RUNNER
        b.role = Role.BOMB
        b.immuneUntil = game.time + Balance.BOMB_PASS_PROTECT_SECONDS
        game.emit(GameEvent.BombPassed(fromId = a.id, toId = b.id))
        return true
    }

    override fun onTick(game: Game, dt: Double) {
        game.players.forEach { player ->
            if (player.role == Role.RUNNER) {
                game.awardPoints(player, Balance.POINTS_PER_SURVIVAL_SECOND * dt)
            }
        }
        fuseLeftSeconds -= dt
        // Nach Rundenende explodiert nichts mehr nachträglich.
        if (fuseLeftSeconds > 0.0 || game.time >= game.roundSeconds) return
        val carrier = game.players.firstOrNull { it.role == Role.BOMB }
            ?: return
        carrier.score = (carrier.score - Balance.BOMB_EXPLOSION_PENALTY)
            .coerceAtLeast(0.0)
        carrier.slowUntil = game.time + Balance.SLOW_SECONDS
        carrier.role = Role.RUNNER
        carrier.bombExplosions++
        // Explosion lässt auch das besondere Item fallen.
        game.dropCarriedTreat(carrier)
        game.emit(GameEvent.BombExploded(playerId = carrier.id))
        val next = game.players
            .filter { it.id != carrier.id }
            .randomOrNull(random)
            ?: carrier
        next.role = Role.BOMB
        next.immuneUntil = game.time + Balance.BOMB_PASS_PROTECT_SECONDS
        fuseLeftSeconds = newFuse()
    }

    override fun isRoundOver(game: Game): Boolean = false

    override fun onPlayerRemoved(game: Game, leaving: PlayerState, random: Random) {
        if (leaving.role == Role.BOMB &&
            game.players.none { it.role == Role.BOMB }
        ) {
            // Countdown läuft unverändert weiter.
            val next = game.players.randomOrNull(random) ?: return
            next.role = Role.BOMB
            next.immuneUntil = game.time + Balance.BOMB_PASS_PROTECT_SECONDS
        }
    }

    override fun speedFactor(game: Game, player: PlayerState): Double =
        if (player.role == Role.BOMB) Balance.BOMB_SPEED_FACTOR else 1.0
}
