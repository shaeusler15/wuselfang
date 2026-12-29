package com.github.shaeusler15.wuselfang.core

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Die Simulation einer Runde. Reines Kotlin ohne Android-Abhängigkeiten –
 * wird lokal (Bots), später vom Host im LAN und in Unit-Tests gleichermaßen
 * genutzt. Der Host ist die Wahrheit: Nur hier werden Fänge entschieden.
 *
 * [modifiers] sind die zuschaltbaren Extras (Schrumpfendes Feld,
 * Freimal, Hindernisse, Power-ups, siehe Modifiers.kt). Sie gelten
 * für die ganze Runde und kombinieren mit jedem Modus inkl.
 * Party-Mix (dort wählt die Party pro Runde den Modus, die
 * Modifier bleiben gleich). Standard „alles aus“ = bisheriges Spiel.
 */
class Game(
    players: List<PlayerState>,
    val mode: GameMode,
    val roundSeconds: Double = Balance.DEFAULT_ROUND_SECONDS,
    private val random: Random = Random.Default,
    val modifiers: ModifierSettings = ModifierSettings.NONE,
    /** Host-Schalter (v0.18.5): aus = keine Cheat-Effekte. */
    val cheatsEnabled: Boolean = true,
    /** Host-chosen arena form (v0.21.0). */
    val arenaForm: ArenaForm = ArenaForm.DEFAULT,
    /** Host-chosen starting special role (v0.22.0). */
    val startRoleChoice: StartRoleChoice = StartRoleChoice.RANDOM
) {
    /** Vergangene Spielzeit in Sekunden. */
    var time: Double = 0.0
        private set

    var phase: GamePhase = GamePhase.RUNNING
        private set

    /** Warum die Runde geendet ist (null, solange sie läuft). */
    var endReason: EndReason? = null
        private set

    /** Welcher Modus gespielt wird (für UI/Protokoll). */
    val modeType: GameModeType
        get() = when (mode) {
            is InfectionMode -> GameModeType.INFECTION
            is FreezeMode -> GameModeType.FREEZE
            is CrownMode -> GameModeType.CROWN
            is BombMode -> GameModeType.BOMB
            else -> GameModeType.CLASSIC
        }

    /**
     * Bombenfangen: Wie dringend die Bombe tickt (0 entspannt …
     * 1 Explosion steht bevor). Nur für Blinkfrequenz/Bot-Eile,
     * nie als Sekundenanzeige. Andere Modi: 0.
     */
    val bombUrgency: Double
        get() = (mode as? BombMode)?.urgency ?: 0.0

    // Veränderbar, damit im LAN Spieler mitten in der Runde dazukommen
    // oder gehen können. Nach außen nur als Liste sichtbar.
    private val mutablePlayers: MutableList<PlayerState> = players.toMutableList()
    val players: List<PlayerState> get() = mutablePlayers

    /**
     * Basis-Feldradius ohne Schrumpfen (wächst bei Späteinsteigern,
     * schrumpft nie). Für Anzeige/Protokoll; gespielt wird im
     * aktuellen [fieldRadius].
     */
    var baseFieldRadius: Double = Balance.fieldRadiusFor(players.size)
        private set

    /**
     * Aktueller Feldradius. Ohne Schrumpf-Modifier immer gleich
     * [baseFieldRadius], mit Modifier ab Halbzeit kleiner
     * (siehe [ShrinkingField]). Steht so im Snapshot, damit Host,
     * Clients (auch alte) und Training dieselbe Arena zeigen.
     */
    var fieldRadius: Double = baseFieldRadius
        private set

    /** Aktueller Schrumpf-Faktor (1 = volles Feld, ohne Modifier 1). */
    val shrinkFactor: Double
        get() = if (modifiers.shrinkingField) {
            ShrinkingField.factorAt(time, roundSeconds)
        } else {
            1.0
        }

    /**
     * Freimal-Insel dieser Runde (null ohne Modifier).
     * Position ist pro Runde zufällig, aber fest.
     */
    val safeIsland: SafeIsland? = if (modifiers.safeIsland) {
        ModifierPlacement.placeSafeIsland(
            placementRadius(), random, arenaForm
        )
    } else {
        null
    }

    /**
     * Hindernisse dieser Runde (leer ohne Modifier).
     * Positionen sind pro Runde zufällig, aber fest.
     */
    val obstacles: List<Obstacle> = if (modifiers.obstacles) {
        ModifierPlacement.placeObstacles(
            players.size, placementRadius(), safeIsland, random,
            arenaForm
        )
    } else {
        emptyList()
    }

    /**
     * Aktuelles Power-up-Sternchen auf dem Feld (null = keins da,
     * ohne Modifier immer null). Maximal eins gleichzeitig.
     */
    var powerUp: FieldPowerUp? = null
        private set

    /** Spielzeit, zu der das nächste Sternchen erscheint. */
    private var nextPowerUpAt: Double =
        Balance.POWER_UP_INTERVAL_SECONDS

    /**
     * Leckereien auf dem Feld (Naschen 🍓, leer ohne Modifier).
     * Normale + höchstens ein besonderes Item (gefallen oder
     * frisch gespawnt); getragen steht es am Spieler.
     */
    private val mutableSnacks = mutableListOf<FieldSnack>()
    val snacks: List<FieldSnack> get() = mutableSnacks

    private var nextSnackId = 1
    private var nextSnackSpawnAt = 0.0
    private var nextTreatSpawnAt =
        Balance.TREAT_SPAWN_INTERVAL_SECONDS * 0.5

    val timeLeft: Double get() = (roundSeconds - time).coerceAtLeast(0.0)

    private val pendingEvents = mutableListOf<GameEvent>()

    init {
        require(players.size >= 2) { "Mindestens 2 Spieler nötig" }
        mode.setup(this, random)
        // Naschen: Arena von Anfang an mit Leckereien füllen.
        if (modifiers.snacks) {
            fillSnacks(initial = true)
        }
        // Niemand startet in einem Hindernis oder schon geschützt
        // auf dem Freimal (Startaufstellung kann dort landen).
        players.forEach { sanitizeSpawn(it) }
    }

    /**
     * Radius, in dem Insel/Hindernisse platziert werden: bei
     * aktivem Schrumpfen der Endradius, damit sie die ganze Runde
     * im Feld bleiben statt am Ende draußen zu stehen.
     */
    private fun placementRadius(): Double =
        if (modifiers.shrinkingField) {
            baseFieldRadius * Balance.SHRINK_END_FACTOR
        } else {
            baseFieldRadius
        }

    internal fun emit(event: GameEvent) {
        pendingEvents += event
    }

    /** Holt alle Ereignisse seit dem letzten Aufruf (für Haptik/Sound/UI). */
    fun drainEvents(): List<GameEvent> {
        val events = pendingEvents.toList()
        pendingEvents.clear()
        return events
    }

    fun playerById(id: Int): PlayerState? = players.firstOrNull { it.id == id }

    /** Wirkende Cheats (Host aus = keine, auch kein Letzten-Bonus). */
    fun activeCheats(player: PlayerState): Set<Cheat> =
        if (cheatsEnabled) player.effectiveCheats else emptySet()

    /** Letzter allein? Dann zufälliger vorteilhafter Cheat. */
    private fun updateLastPlaceCheat() {
        if (!cheatsEnabled) {
            players.forEach { it.lastPlaceCheat = null }
            return
        }
        val lastId = CheatLogic.lastPlaceId(
            players.associate { it.id to it.score }
        )
        players.forEach { player ->
            if (player.id != lastId) {
                player.lastPlaceCheat = null
            } else if (player.lastPlaceCheat == null) {
                player.lastPlaceCheat =
                    CheatLogic.randomBeneficial(random)
            }
        }
    }

    /**
     * Punkte vergeben – einzige Stelle für positive Punkte, damit
     * Modifier-Regeln überall gleich gelten:
     * - Auf dem Freimal geschützt gibt es keine Punkte.
     * - Doppelpunkte verdoppeln alle positiven Punkte im Fenster
     *   (Sekunden-, Fang-, Befreiungs-, Klau-, Weitergabe-Punkte
     *   und Rundenende-Boni; siehe [PowerUpKind.DOUBLE_POINTS]).
     * Rückgabe: tatsächlich vergebene Punkte.
     */
    fun awardPoints(player: PlayerState, points: Double): Double {
        if (points <= 0.0) return 0.0
        if (player.islandProtected) return 0.0
        var awarded = if (player.isDoublePointsActive(time)) {
            points * 2.0
        } else {
            points
        }
        awarded *= CheatLogic.pointsFactor(activeCheats(player))
        player.score += awarded
        return awarded
    }

    /**
     * Späteinsteiger (LAN): spawnt am Feldrand, ist kurz immun und
     * startet mit den Median-Punkten, damit es fair bleibt (Spec).
     * Mit Modifiern: Spawn im aktuellen (ggf. geschrumpften) Feld,
     * nie in einem Hindernis und nie auf dem Freimal.
     */
    fun addPlayerLate(player: PlayerState, random: Random = Random.Default) {
        if (mutablePlayers.any { it.id == player.id }) return
        player.vel = Vec2.ZERO
        player.role = Role.RUNNER
        player.immuneUntil = time + Balance.IMMUNE_SECONDS
        val scores = mutablePlayers.map { it.score }.sorted()
        player.score = if (scores.isEmpty()) 0.0 else scores[scores.size / 2]
        // Basis-Feld darf wachsen, aber nie mitten in der Runde
        // schrumpfen. Der aktuelle Radius folgt daraus + Schrumpfen.
        baseFieldRadius = maxOf(
            baseFieldRadius,
            Balance.fieldRadiusFor(mutablePlayers.size + 1)
        )
        updateFieldRadius()
        player.pos = lateSpawnPosition(random)
        mutablePlayers += player
        // Reconnect nach Abbruch des Fängers (v0.12.3): War nur
        // noch ein Läufer übrig, kam der Rückkehrer als Läufer
        // dazu – dann gab es gar keinen Fänger mehr und die
        // Klassisch-Runde lief ins Leere (Realgeräte-Befund).
        ensureRoles()
    }

    /**
     * Rollen-Invariante (v0.12.3): Jeder Modus hat jederzeit
     * seine Sonderrolle besetzt, solange mindestens zwei
     * Spieler da sind – Klassisch/Infektion/Versteinern
     * mindestens einen Fänger (Klassisch ab 7 Spielern zwei),
     * Kronenklau/Bombenfangen genau einen Träger. Geht der
     * Rolleninhaber durch einen Verbindungsabbruch verloren
     * (auch wenn kurz nur ein Spieler übrig war und der
     * Rückkehrer als Läufer einsteigt), wird die Rolle hier
     * neu vergeben statt die Runde ohne Fänger laufen zu
     * lassen. Wird bei jedem Schritt und jedem Einstieg
     * geprüft, kostet ohne Lücke nur einen Zähldurchlauf.
     */
    internal fun ensureRoles() {
        if (mutablePlayers.size < 2 || phase == GamePhase.FINISHED) {
            return
        }
        when (modeType) {
            GameModeType.CLASSIC -> {
                val wanted = Balance.catcherCountFor(mutablePlayers.size)
                    .coerceAtMost(mutablePlayers.size - 1)
                    .coerceAtLeast(1)
                var catchers = mutablePlayers.count {
                    it.role == Role.CATCHER
                }
                while (catchers < wanted) {
                    if (!promoteRunnerTo(Role.CATCHER)) break
                    catchers++
                }
                // Audit v0.14.0: Gehen Läufer, blieben sonst
                // zu viele Fänger übrig (7 Spieler/2 Fänger,
                // Läufer gehen -> 2 Fänger jagen 1 Läufer).
                // Überzählige werden Läufer mit kurzer
                // Immunität, damit es fair bleibt.
                if (catchers > wanted) {
                    mutablePlayers
                        .filter { it.role == Role.CATCHER }
                        .drop(wanted)
                        .forEach {
                            it.role = Role.RUNNER
                            it.immuneUntil =
                                time + Balance.IMMUNE_SECONDS
                        }
                }
            }

            GameModeType.INFECTION, GameModeType.FREEZE -> {
                if (mutablePlayers.none { it.role == Role.CATCHER }) {
                    if (!promoteRunnerTo(Role.CATCHER)) {
                        // Versteinern-Audit v0.14.0: Fänger geht,
                        // alle anderen versteinert – ein
                        // Versteinerter taut als neuer Fänger
                        // auf, statt Rundenende ohne Fänger.
                        mutablePlayers.firstOrNull {
                            it.role == Role.FROZEN
                        }?.let {
                            it.role = Role.CATCHER
                            it.slowUntil =
                                time + Balance.SLOW_SECONDS
                        }
                    }
                }
            }

            GameModeType.CROWN -> ensureSingleCarrier(Role.CROWN)
            GameModeType.BOMB -> ensureSingleCarrier(Role.BOMB)
            GameModeType.PARTY -> Unit // läuft als Klassisch-Fallback
        }
    }

    /** Genau ein Träger; fehlender wird ernannt, doppelte abgesetzt. */
    private fun ensureSingleCarrier(role: Role) {
        val carriers = mutablePlayers.filter { it.role == role }
        when {
            carriers.isEmpty() -> promoteRunnerTo(role)
            carriers.size > 1 -> carriers.drop(1).forEach {
                it.role = Role.RUNNER
            }
        }
    }

    /**
     * Einen Läufer zur Sonderrolle ernennen. Nicht-immune
     * Spieler bevorzugt (Späteinsteiger-Schutz soll nicht
     * gleich wieder weg sein), Schrecksekunde wie beim
     * Rollenwechsel, damit es fair bleibt.
     */
    private fun promoteRunnerTo(role: Role): Boolean {
        val runners = mutablePlayers.filter { it.role == Role.RUNNER }
        val next = runners.filter { !it.isImmune(time) }
            .randomOrNull(random)
            ?: runners.randomOrNull(random)
            ?: return false
        next.role = role
        next.immuneUntil = time
        next.slowUntil = time + Balance.SLOW_SECONDS
        return true
    }

    /** Freie Spawn-Position am Rand des aktuellen Felds. */
    private fun lateSpawnPosition(random: Random): Vec2 {
        val margin = Balance.PLAYER_RADIUS * 1.5
        fun free(pos: Vec2): Boolean {
            if (safeIsland != null && safeIsland.contains(pos)) {
                return false
            }
            return obstacles.all {
                pos.distanceTo(it.pos) >=
                    it.radius + Balance.PLAYER_RADIUS
            }
        }
        repeat(60) {
            val angle = random.nextDouble() * 2.0 * Math.PI
            val pos = ArenaShape.clamp(
                Vec2(
                    cos(angle) * ArenaShape.halfWidth(fieldRadius, arenaForm),
                    sin(angle) * ArenaShape.halfHeight(fieldRadius, arenaForm)
                ), fieldRadius, margin, arenaForm
            )
            if (free(pos)) return pos
        }
        // Deterministischer Winkel-Scan als Fallback.
        var step = 0
        while (step < 72) {
            val angle = step * 2.0 * Math.PI / 72.0
            val pos = ArenaShape.clamp(
                Vec2(
                    cos(angle) * ArenaShape.halfWidth(fieldRadius, arenaForm),
                    sin(angle) * ArenaShape.halfHeight(fieldRadius, arenaForm)
                ), fieldRadius, margin, arenaForm
            )
            if (free(pos)) return pos
            step++
        }
        // Notfall (praktisch unmöglich): Mitte ist hindernisfrei.
        return Vec2.ZERO
    }

    /**
     * Spieler verlässt die Runde (LAN-Abbruch). Der Modus entscheidet,
     * ob Rollen neu vergeben werden oder die Runde endet
     * (z. B. Infektion: letzter Läufer übrig).
     */
    /**
     * Gnadenfrist (v0.12.1): Fällt die Spielerzahl durch einen
     * Verbindungsabbruch unter 2, endet die Runde nicht sofort
     * – der Client verbindet sich automatisch neu und steigt
     * als Späteinsteiger wieder ein. Erst nach
     * [Balance.TOO_FEW_GRACE_SECONDS] ohne Rückkehr ist Schluss.
     * (Realgeräte-Befund: Countdown lief, dann war die Runde
     * sofort zu Ende, weil ein Client kurz weg war.)
     */
    private var tooFewSince: Double? = null

    fun removePlayer(id: Int, random: Random = Random.Default) {
        val leaving = mutablePlayers.firstOrNull { it.id == id } ?: return
        // Getragenes Item fällt zu Boden und bleibt klaubar.
        dropCarriedTreat(leaving)
        mutablePlayers.remove(leaving)
        if (phase == GamePhase.FINISHED) return
        if (mutablePlayers.size < 2) {
            if (tooFewSince == null) tooFewSince = time
            return
        }
        mode.onPlayerRemoved(this, leaving, random)
        ensureRoles()
    }

    /**
     * Runde sofort beenden. Boni des Modus werden genau einmal
     * vergeben, egal auf welchem Weg die Runde endet.
     */
    fun finishNow(reason: EndReason = EndReason.TOO_FEW) {
        if (phase == GamePhase.FINISHED) return
        endReason = reason
        mode.onRoundEnd(this, reason)
        phase = GamePhase.FINISHED
        emit(GameEvent.RoundOver)
    }

    /** Rangliste, bester Spieler zuerst. */
    fun ranking(): List<PlayerState> = players.sortedByDescending { it.score }

    /**
     * Ein Simulationsschritt. [inputs] enthält die Eingabe pro Spieler-ID;
     * fehlende Eingaben bedeuten Stillstand.
     */
    fun step(dt: Double, inputs: Map<Int, PlayerInput>) {
        if (phase == GamePhase.FINISHED) return
        var stepDt = dt.coerceIn(0.0, 0.05)
        if (stepDt == 0.0) return
        // Zeitlupe-Cheat: gilt für alle (Host-autoritativ).
        if (cheatsEnabled && players.any {
                Cheat.SLOWMO in it.effectiveCheats
            }
        ) {
            stepDt *= 0.5
        }
        time += stepDt
        updateLastPlaceCheat()
        // Nie ohne Fänger/Träger spielen (v0.12.3).
        ensureRoles()

        // Schrumpfendes Feld: Radius folgt der Zeit, Figuren am
        // Rand werden sanft nach innen geschoben (nie Ausscheiden).
        updateFieldRadius()
        players.forEach { clampToField(it) }

        players.forEach { player ->
            movePlayer(player, inputs[player.id] ?: PlayerInput(), stepDt)
        }
        players.forEach { player ->
            val cheats = activeCheats(player)
            if (Cheat.TRAIL in cheats || Cheat.GLITTER in cheats) {
                player.trailTracker.update(player.pos)
            } else {
                player.trailTracker.clear()
            }
        }
        updateSafeIsland()
        updatePowerUp()
        updateSnacks()
        checkTouches()
        mode.onTick(this, stepDt)

        // Modus-Ende (alle infiziert/versteinert) zählt vor Zeitablauf.
        // Epsilon gegen Float-Akkumulation: 2700 Schritte à 1/30 s
        // summieren sich zu 89,999… statt 90,0 – die Runde wäre
        // sonst einen Tick zu spät zu Ende. 1e-9 s liegt weit über
        // dem Akkumulationsfehler (~1e-11) und weit unter jedem dt.
        if (players.size >= 2) {
            tooFewSince = null
        }
        val tooFew = tooFewSince
        val modeReason = if (players.size >= 2) {
            mode.endReason(this)
        } else {
            null
        }
        when {
            tooFew != null &&
                time - tooFew >= Balance.TOO_FEW_GRACE_SECONDS ->
                finishNow(EndReason.TOO_FEW)
            modeReason != null -> finishNow(modeReason)
            time >= roundSeconds - 1e-9 -> finishNow(EndReason.TIME_UP)
        }
    }

    /** Aktuellen Feldradius aus Basisradius + Schrumpf-Faktor setzen. */
    private fun updateFieldRadius() {
        fieldRadius = baseFieldRadius * shrinkFactor
    }

    /** Figur sanft in das aktuelle Feld schieben (Rand-Gleiten). */
    private fun clampToField(player: PlayerState) {
        player.pos = ArenaShape.clamp(
            player.pos, fieldRadius,
            Balance.PLAYER_RADIUS *
                CheatLogic.sizeFactor(activeCheats(player)),
            arenaForm
        )
    }

    /** Startposition aus Hindernis/Freimal herausschieben. */
    private fun sanitizeSpawn(player: PlayerState) {
        repeat(3) {
            if (obstacles.isNotEmpty()) {
                val resolved = resolveObstacleCollision(
                    player.pos, player.vel, obstacles
                )
                player.pos = resolved.pos
                player.vel = resolved.vel
            }
            val island = safeIsland
            if (island != null && island.contains(player.pos)) {
                val away = player.pos - island.pos
                val direction = if (away.length < 1e-9) {
                    // Inselmitte: Richtung Feldrand schieben.
                    val fromCenter = island.pos.normalized()
                    if (fromCenter == Vec2.ZERO) {
                        Vec2(1.0, 0.0)
                    } else {
                        fromCenter
                    }
                } else {
                    away.normalized()
                }
                player.pos = island.pos + direction *
                    (island.radius + Balance.PLAYER_RADIUS + 0.5)
            }
            clampToField(player)
        }
        player.onSafeIsland = false
        player.islandProtected = false
    }

    private fun movePlayer(player: PlayerState, input: PlayerInput, dt: Double) {
        // Versteinerte stehen still und können nicht dashen,
        // bis ein Mitspieler sie befreit.
        if (player.role == Role.FROZEN) {
            player.vel = Vec2.ZERO
            return
        }
        val move = input.move.clamped(1.0)

        if (input.dash && player.dashReady(time) && move.length > 0.1) {
            player.dashes++
            player.dashUntil = time + Balance.DASH_DURATION_SECONDS
            player.dashReadyAt = time + Balance.DASH_COOLDOWN_SECONDS
        }

        var speed = Balance.BASE_SPEED * mode.speedFactor(this, player) *
            CheatLogic.speedFactor(activeCheats(player))
        if (player.isSlowed(time)) speed *= Balance.SLOW_SPEED_FACTOR
        if (player.isDashing(time)) speed *= Balance.DASH_SPEED_FACTOR
        // Turbo-Schuh: +25 %, stapelt sich mit Dash/Schrecksekunde.
        if (player.isTurboActive(time)) {
            speed *= Balance.TURBO_SPEED_FACTOR
        }

        val targetVel = move * speed
        // Weiches Beschleunigen/Bremsen für ein niedliches Wusel-Gefühl.
        val blend = (dt * 10.0).coerceAtMost(1.0)
        player.vel = player.vel + (targetVel - player.vel) * blend
        player.pos = player.pos + player.vel * dt

        // Hindernisse: herausgleiten statt hindurch (auch im Dash).
        if (obstacles.isNotEmpty()) {
            val resolved = resolveObstacleCollision(
                player.pos, player.vel, obstacles
            )
            player.pos = resolved.pos
            player.vel = resolved.vel
        }

        // Am Feldrand entlanggleiten statt stecken zu bleiben.
        clampToField(player)
    }

    /**
     * Freimal 🏝️ pro Schritt: Betreten gibt Schutz (max. 3 s),
     * danach Schutz weg, sanfter Schubs nach draußen und 2 s
     * Abklingzeit. Erneuter Schutz erst nach Verlassen + Abklingzeit
     * (wer in der Abklingzeit wieder draufsteht, ist ungeschützt
     * und bekommt auch keinen Schutz nachträglich, solange er
     * drauf bleibt). Versteinerte auf der Insel: kein Timer, kein
     * Schubs – sie warten auf Befreiung (siehe checkTouches).
     */
    private fun updateSafeIsland() {
        val island = safeIsland ?: return
        players.forEach { player ->
            val inside = island.contains(player.pos)
            if (player.role == Role.FROZEN) {
                player.onSafeIsland = inside
                player.islandProtected = false
                return@forEach
            }
            if (inside && !player.onSafeIsland) {
                // Gerade betreten: Schutz nur ohne Abklingzeit.
                if (time >= player.islandCooldownUntil) {
                    player.islandProtected = true
                    player.islandProtectionUntil =
                        time + Balance.SAFE_ISLAND_MAX_SECONDS
                } else {
                    player.islandProtected = false
                }
            }
            player.onSafeIsland = inside
            if (!inside) {
                player.islandProtected = false
            } else if (player.islandProtected &&
                time >= player.islandProtectionUntil
            ) {
                // Schutzzeit um: weg damit, sanft rausschubsen,
                // Abklingzeit startet. Niemand scheidet aus.
                player.islandProtected = false
                player.islandCooldownUntil =
                    time + Balance.SAFE_ISLAND_COOLDOWN_SECONDS
                val away = player.pos - island.pos
                val direction = when {
                    away.length >= 1e-9 -> away.normalized()
                    player.vel.length >= 1e-9 -> player.vel.normalized()
                    island.pos.length >= 1e-9 -> island.pos.normalized()
                    else -> Vec2(1.0, 0.0)
                }
                player.pos = island.pos + direction *
                    (island.radius + Balance.PLAYER_RADIUS * 0.6)
                player.vel += direction * Balance.SAFE_ISLAND_PUSH_SPEED
                if (obstacles.isNotEmpty()) {
                    val resolved = resolveObstacleCollision(
                        player.pos, player.vel, obstacles
                    )
                    player.pos = resolved.pos
                    player.vel = resolved.vel
                }
                clampToField(player)
                player.onSafeIsland = island.contains(player.pos)
            }
        }
    }

    /**
     * Power-ups ⭐ pro Schritt: alle ~15 s ein Sternchen an
     * zufälliger freier Position (nicht in Hindernis/Freimal),
     * maximal eins, verschwindet nach ~10 s. Einsammeln gibt
     * zufällig Turbo-Schuh, Schutzschild oder Doppelpunkte;
     * gleiche Art frischt die Dauer auf, verschiedene Arten
     * dürfen gleichzeitig aktiv sein.
     */
    private fun updatePowerUp() {
        if (!modifiers.powerUps) return
        val current = powerUp
        if (current != null && time >= current.expiresAt) {
            powerUp = null
        }
        if (powerUp == null && time >= nextPowerUpAt &&
            time < roundSeconds
        ) {
            val pos = ModifierPlacement.randomFreePosition(
                fieldRadius, obstacles, safeIsland,
                players.map { it.pos }, random, arenaForm
            )
            if (pos != null) {
                val kind = PowerUpKind.entries[
                    random.nextInt(PowerUpKind.entries.size)
                ]
                powerUp = FieldPowerUp(
                    pos = pos,
                    kind = kind,
                    spawnedAt = time,
                    expiresAt = time +
                        Balance.POWER_UP_LIFETIME_SECONDS
                )
            }
            // Nächstes Sternchen in ~15 s, egal ob eingesammelt
            // oder verschwunden (fester Rhythmus ab Erscheinen).
            nextPowerUpAt = time + Balance.POWER_UP_INTERVAL_SECONDS
        }
        val star = powerUp ?: return
        val collector = players.firstOrNull { player ->
            player.role != Role.FROZEN &&
                player.pos.distanceTo(star.pos) <=
                Balance.POWER_UP_PICKUP_DISTANCE
        } ?: return
        powerUp = null
        grantPowerUp(collector, star.kind)
        emit(GameEvent.PowerUpCollected(collector.id, star.kind))
    }

    /** Power-up-Effekt vergeben (Einsammeln; auch für Tests nutzbar). */
    fun grantPowerUp(player: PlayerState, kind: PowerUpKind) {
        when (kind) {
            PowerUpKind.TURBO ->
                player.turboUntil = time + Balance.TURBO_SECONDS
            PowerUpKind.SHIELD -> player.hasShield = true
            PowerUpKind.DOUBLE_POINTS -> player.doublePointsUntil =
                time + Balance.DOUBLE_POINTS_SECONDS
        }
    }

    private fun checkTouches() {
        for (i in players.indices) {
            for (j in i + 1 until players.size) {
                val a = players[i]
                val b = players[j]
                val catchDistance = Balance.PLAYER_RADIUS *
                    CheatLogic.sizeFactor(activeCheats(a)) +
                    Balance.PLAYER_RADIUS *
                    CheatLogic.sizeFactor(activeCheats(b)) + 0.8
                if (a.pos.distanceTo(b.pos) < catchDistance) {
                    if (touch(a, b)) {
                        // Runde durch diese Berührung entschieden
                        // (z. B. nur noch ein Läufer bei Infektion):
                        // keine weiteren Berührungen in diesem
                        // Schritt zählen, sonst ginge der letzte
                        // Läufer noch verloren.
                        if (mode.isRoundOver(this)) return
                    }
                }
            }
        }
    }

    /**
     * Eine Berührung mit Modifier-Regeln. Rückgabe true, wenn die
     * Berührung eine Wirkung hatte (inkl. Schild-Abpraller).
     *
     * Freimal: Ist einer von beiden geschützt, passiert nichts –
     * nicht fangbar/infizierbar/versteinbar, Krone nicht klaubar,
     * Bombe nicht weitergebbar (sie tickt weiter), und der
     * Geschützte kann auch selbst niemanden fangen/klauen/abgeben.
     * Einzige Ausnahme: Versteinern-Befreiung – Versteinerte auf
     * der Insel können befreit werden (Punkte nur, wenn der
     * Befreier selbst nicht geschützt ist, siehe awardPoints).
     */
    private fun touch(a: PlayerState, b: PlayerState): Boolean {
        if (a.islandProtected || b.islandProtected) {
            val rescue = modeType == GameModeType.FREEZE &&
                ((a.role == Role.RUNNER && b.role == Role.FROZEN) ||
                    (b.role == Role.RUNNER && a.role == Role.FROZEN))
            if (!rescue) return false
            return mode.onTouch(this, a, b) || mode.onTouch(this, b, a)
        }
        // Schutzschild: prallt Fang/Infektion/Versteinern/Kronenklau
        // ab, bevor der Modus etwas verändert. Immunität geht vor
        // (dann wird das Schild nicht verbraucht). Bombe blockt
        // das Schild bewusst nicht.
        if (shieldBlocks(a, b)) return true
        if (shieldBlocks(b, a)) return true
        val eventsBefore = pendingEvents.size
        val touched = mode.onTouch(this, a, b) || mode.onTouch(this, b, a)
        if (touched && modifiers.snacks) {
            // Naschen: Wer gefangen/infiziert/versteinert wird,
            // die Krone verliert oder die Bombe bekommt, lässt
            // sein besonderes Item fallen (klaubar). Befreien
            // und Schild-Abpraller lassen nichts fallen.
            pendingEvents.drop(eventsBefore).forEach { event ->
                when (event) {
                    is GameEvent.Caught -> playerById(event.caughtId)
                        ?.let {
                            dropCarriedTreat(
                                it, playerById(event.catcherId)?.pos
                            )
                        }
                    is GameEvent.CrownStolen ->
                        playerById(event.victimId)?.let {
                            dropCarriedTreat(
                                it, playerById(event.thiefId)?.pos
                            )
                        }
                    is GameEvent.BombPassed ->
                        playerById(event.toId)?.let {
                            dropCarriedTreat(
                                it, playerById(event.fromId)?.pos
                            )
                        }
                    else -> Unit
                }
            }
        }
        return touched
    }

    // ---------- Naschen 🍓 (siehe Snacks.kt) ----------

    /**
     * Leckereien pro Schritt: abgelaufene weg, Nachschub bis
     * zur Ziel-Anzahl (einzeln + kleine Häufchen, slither-
     * artig ungleichmäßig), selten ein besonderes Item,
     * Einsammeln durch Darüberlaufen.
     */
    private fun updateSnacks() {
        if (!modifiers.snacks) return
        mutableSnacks.removeAll { time >= it.expiresAt }
        if (time >= nextSnackSpawnAt && time < roundSeconds) {
            nextSnackSpawnAt =
                time + Balance.SNACK_SPAWN_INTERVAL_SECONDS
            fillSnacks(initial = false)
        }
        // Besonderes Item: nur eins in der Arena (getragen
        // oder auf dem Feld), sonst geht der Überblick verloren.
        val treatPresent = players.any { it.carriedTreat != null } ||
            mutableSnacks.any { it.kind.special }
        if (!treatPresent && time >= nextTreatSpawnAt &&
            time < roundSeconds - 5.0
        ) {
            nextTreatSpawnAt =
                time + Balance.TREAT_SPAWN_INTERVAL_SECONDS
            val pos = SnackLogic.randomSnackPosition(
                fieldRadius, obstacles, safeIsland,
                players.map { it.pos }, random,
                arenaForm = arenaForm
            )
            if (pos != null) {
                mutableSnacks += FieldSnack(
                    id = nextSnackId++,
                    pos = pos,
                    kind = SnackLogic.randomSpecialKind(random),
                    spawnedAt = time,
                    expiresAt = time + Balance.TREAT_LIFETIME_SECONDS
                )
            }
        }
        // Einsammeln: nächste Figur an der Leckerei gewinnt.
        // Versteinerte und Freimal-Geschützte naschen nicht
        // (Schutz = keine Punkte, Leckerei bleibt liegen).
        // Magnet-Cheat: Futter fliegt zum Spieler.
        if (cheatsEnabled) {
            val magnets = players.filter {
                Cheat.MAGNET in activeCheats(it) &&
                    it.role != Role.FROZEN
            }
            if (magnets.isNotEmpty()) {
                mutableSnacks.forEach { snack ->
                    val target = magnets
                        .minByOrNull { it.pos.distanceTo(snack.pos) }
                    if (target != null) {
                        val dist = target.pos.distanceTo(snack.pos)
                        if (dist in 0.1..26.0) {
                            val step = minOf(dist, 55.0 * 0.033)
                            snack.pos = snack.pos +
                                (target.pos - snack.pos)
                                    .normalized() * step
                        }
                    }
                }
            }
        }
        val eaten = mutableListOf<FieldSnack>()
        for (snack in mutableSnacks) {
            val collector = players
                .filter { player ->
                    player.role != Role.FROZEN &&
                        !player.islandProtected &&
                        snack.canPickUp(player.id, time) &&
                        (player.carriedTreat == null ||
                            !snack.kind.special)
                }
                .filter {
                    it.pos.distanceTo(snack.pos) <=
                        Balance.SNACK_PICKUP_DISTANCE
                }
                .minByOrNull { it.pos.distanceTo(snack.pos) }
                ?: continue
            eaten += snack
            collectSnack(collector, snack)
        }
        mutableSnacks.removeAll(eaten)
    }

    /** Ziel-Anzahl normaler Leckereien auffüllen. */
    private fun fillSnacks(initial: Boolean) {
        val target = SnackLogic.targetCount(players.size)
        var normalCount = mutableSnacks.count { !it.kind.special }
        // Pro Aufruf nur ein paar, damit Nachschub wie bei
        // slither.io laufend rieselt statt zu ploppen.
        var budget = if (initial) target else 3
        while (normalCount < target && budget > 0) {
            // Manchmal ein kleines Häufchen statt einzelner.
            val cluster = random.nextDouble() < 0.3
            val center = if (cluster) {
                SnackLogic.randomSnackPosition(
                    fieldRadius, obstacles, safeIsland,
                    players.map { it.pos }, random,
                    arenaForm = arenaForm
                )
            } else {
                null
            }
            val clusterSize = if (cluster) {
                3 + random.nextInt(3)
            } else {
                1
            }
            var placedInCluster = 0
            while (placedInCluster < clusterSize &&
                normalCount < target && budget > 0
            ) {
                val pos = SnackLogic.randomSnackPosition(
                    fieldRadius, obstacles, safeIsland,
                    players.map { it.pos }, random,
                    clusterCenter = center,
                    arenaForm = arenaForm
                ) ?: break
                mutableSnacks += FieldSnack(
                    id = nextSnackId++,
                    pos = pos,
                    kind = SnackLogic.randomNormalKind(random),
                    spawnedAt = time,
                    expiresAt = time +
                        SnackLogic.normalLifetime(random)
                )
                normalCount++
                placedInCluster++
                budget--
            }
            if (placedInCluster == 0) break
        }
    }

    /** Leckerei einsammeln: Punkte, Statistik, Ereignis. */
    private fun collectSnack(player: PlayerState, snack: FieldSnack) {
        val points = awardPoints(player, SnackLogic.pickupPoints(snack))
        player.snacksEaten++
        player.snackPoints += points
        if (snack.kind.special) {
            player.carriedTreat = snack.kind
            player.treatsCollected++
            if (snack.dropped) player.treatsStolen++
            emit(
                GameEvent.TreatPickedUp(
                    playerId = player.id,
                    kind = snack.kind,
                    points = points,
                    stolen = snack.dropped
                )
            )
        } else {
            emit(
                GameEvent.SnackEaten(
                    playerId = player.id,
                    kind = snack.kind,
                    points = points
                )
            )
        }
    }

    /**
     * Besonderes Item fallen lassen (gefangen/berührt,
     * Explosion, Spieler geht): fällt neben die Figur,
     * weg vom Angreifer, bleibt kurz klaubar liegen.
     * Der Verlierer darf es erst nach kurzer Sperre wieder
     * aufheben, damit Klauen wirklich möglich ist.
     * Punkte gehen nicht verloren.
     */
    fun dropCarriedTreat(
        player: PlayerState,
        awayFrom: Vec2? = null
    ) {
        val kind = player.carriedTreat ?: return
        player.carriedTreat = null
        if (!modifiers.snacks) return
        var direction = if (awayFrom != null) {
            (player.pos - awayFrom).normalized()
        } else {
            Vec2.ZERO
        }
        if (direction == Vec2.ZERO) {
            val angle = random.nextDouble() * 2.0 * Math.PI
            direction = Vec2(cos(angle), sin(angle))
        }
        var pos = player.pos + direction * (Balance.PLAYER_RADIUS + 3.0)
        // Im Feld bleiben, nicht in Hindernis/Freimal landen.
        pos = ArenaShape.clamp(
            pos, fieldRadius, Balance.PLAYER_RADIUS, arenaForm
        )
        if (obstacles.isNotEmpty()) {
            pos = resolveObstacleCollision(
                pos, Vec2.ZERO, obstacles
            ).pos
        }
        val island = safeIsland
        if (island != null && island.contains(pos)) {
            val away = (pos - island.pos).normalized()
            pos = island.pos + (if (away == Vec2.ZERO) {
                direction
            } else {
                away
            }) * (island.radius + Balance.PLAYER_RADIUS + 1.0)
            pos = ArenaShape.clamp(
                pos, fieldRadius, Balance.PLAYER_RADIUS, arenaForm
            )
        }
        mutableSnacks += FieldSnack(
            id = nextSnackId++,
            pos = pos,
            kind = kind,
            spawnedAt = time,
            expiresAt = time +
                Balance.TREAT_DROPPED_LIFETIME_SECONDS,
            dropped = true,
            pickupBlockedId = player.id,
            pickupBlockedUntil = time +
                Balance.TREAT_DROPPER_BLOCK_SECONDS
        )
        // Nächstes frisches Item erst wieder, wenn dieses weg ist.
        nextTreatSpawnAt = maxOf(
            nextTreatSpawnAt,
            time + Balance.TREAT_DROPPED_LIFETIME_SECONDS
        )
        emit(GameEvent.TreatDropped(player.id, kind))
    }

    /**
     * Würde [attacker] gerade [victim] fangen/infizieren/
     * versteinern oder ihm die Krone klauen – und hat [victim]
     * ein Schutzschild? Dann: Schild verbraucht, kein
     * Rollenwechsel, keine Punkte für den Angreifer, kurzer
     * Schutz für [victim], Ereignis für Sound/Haptik.
     */
    private fun shieldBlocks(
        attacker: PlayerState,
        victim: PlayerState
    ): Boolean {
        if (!victim.hasShield) return false
        val wouldHit = when (modeType) {
            GameModeType.CLASSIC, GameModeType.INFECTION,
            GameModeType.FREEZE ->
                attacker.role == Role.CATCHER &&
                    victim.role == Role.RUNNER &&
                    !victim.isImmune(time)

            GameModeType.CROWN ->
                attacker.role == Role.RUNNER &&
                    victim.role == Role.CROWN &&
                    !victim.isImmune(time) &&
                    !attacker.isImmune(time)

            // Bombe ist kein Fang: Schild hilft hier nicht.
            GameModeType.BOMB, GameModeType.PARTY -> false
        }
        if (!wouldHit) return false
        victim.hasShield = false
        victim.immuneUntil = maxOf(
            victim.immuneUntil, time + Balance.SHIELD_PROTECT_SECONDS
        )
        emit(GameEvent.ShieldBlocked(attacker.id, victim.id))
        return true
    }
}
