package com.github.shaeusler15.wuselfang.core

import kotlin.random.Random

/**
 * Die Simulation einer Runde. Reines Kotlin ohne Android-Abhängigkeiten –
 * wird lokal (Bots), später vom Host im LAN und in Unit-Tests gleichermaßen
 * genutzt. Der Host ist die Wahrheit: Nur hier werden Fänge entschieden.
 */
class Game(
    players: List<PlayerState>,
    val mode: GameMode,
    val roundSeconds: Double = Balance.DEFAULT_ROUND_SECONDS,
    random: Random = Random.Default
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

    var fieldRadius: Double = Balance.fieldRadiusFor(players.size)
        private set

    val timeLeft: Double get() = (roundSeconds - time).coerceAtLeast(0.0)

    private val pendingEvents = mutableListOf<GameEvent>()

    init {
        require(players.size >= 2) { "Mindestens 2 Spieler nötig" }
        mode.setup(this, random)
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

    /**
     * Späteinsteiger (LAN): spawnt am Feldrand, ist kurz immun und
     * startet mit den Median-Punkten, damit es fair bleibt (Spec).
     */
    fun addPlayerLate(player: PlayerState, random: Random = Random.Default) {
        if (mutablePlayers.any { it.id == player.id }) return
        val angle = random.nextDouble() * 2.0 * Math.PI
        val dist = (fieldRadius - Balance.PLAYER_RADIUS * 1.5).coerceAtLeast(0.0)
        player.pos = Vec2(kotlin.math.cos(angle) * dist, kotlin.math.sin(angle) * dist)
        player.vel = Vec2.ZERO
        player.role = Role.RUNNER
        player.immuneUntil = time + Balance.IMMUNE_SECONDS
        val scores = mutablePlayers.map { it.score }.sorted()
        player.score = if (scores.isEmpty()) 0.0 else scores[scores.size / 2]
        mutablePlayers += player
        // Feld darf wachsen, aber nie mitten in der Runde schrumpfen.
        fieldRadius = maxOf(fieldRadius, Balance.fieldRadiusFor(mutablePlayers.size))
    }

    /**
     * Spieler verlässt die Runde (LAN-Abbruch). Der Modus entscheidet,
     * ob Rollen neu vergeben werden oder die Runde endet
     * (z. B. Infektion: letzter Läufer übrig).
     */
    fun removePlayer(id: Int, random: Random = Random.Default) {
        val leaving = mutablePlayers.firstOrNull { it.id == id } ?: return
        mutablePlayers.remove(leaving)
        if (phase == GamePhase.FINISHED) return
        if (mutablePlayers.size < 2) {
            finishNow(EndReason.TOO_FEW)
            return
        }
        mode.onPlayerRemoved(this, leaving, random)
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
        val stepDt = dt.coerceIn(0.0, 0.05)
        if (stepDt == 0.0) return
        time += stepDt

        players.forEach { player ->
            movePlayer(player, inputs[player.id] ?: PlayerInput(), stepDt)
        }
        checkTouches()
        mode.onTick(this, stepDt)

        // Modus-Ende (alle infiziert/versteinert) zählt vor Zeitablauf.
        val modeReason = mode.endReason(this)
        when {
            modeReason != null -> finishNow(modeReason)
            time >= roundSeconds -> finishNow(EndReason.TIME_UP)
        }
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
            player.dashUntil = time + Balance.DASH_DURATION_SECONDS
            player.dashReadyAt = time + Balance.DASH_COOLDOWN_SECONDS
        }

        var speed = Balance.BASE_SPEED * mode.speedFactor(this, player)
        if (player.isSlowed(time)) speed *= Balance.SLOW_SPEED_FACTOR
        if (player.isDashing(time)) speed *= Balance.DASH_SPEED_FACTOR

        val targetVel = move * speed
        // Weiches Beschleunigen/Bremsen für ein niedliches Wusel-Gefühl.
        val blend = (dt * 10.0).coerceAtMost(1.0)
        player.vel = player.vel + (targetVel - player.vel) * blend
        player.pos = player.pos + player.vel * dt

        // Am Feldrand entlanggleiten statt stecken zu bleiben.
        val maxDist = fieldRadius - Balance.PLAYER_RADIUS
        val dist = player.pos.length
        if (dist > maxDist) {
            player.pos = player.pos * (maxDist / dist)
        }
    }

    private fun checkTouches() {
        for (i in players.indices) {
            for (j in i + 1 until players.size) {
                val a = players[i]
                val b = players[j]
                if (a.pos.distanceTo(b.pos) < Balance.CATCH_DISTANCE) {
                    val touched = mode.onTouch(this, a, b) ||
                        mode.onTouch(this, b, a)
                    // Runde durch diese Berührung entschieden (z. B.
                    // nur noch ein Läufer bei Infektion): keine
                    // weiteren Berührungen in diesem Schritt zählen,
                    // sonst ginge der letzte Läufer noch verloren.
                    if (touched && mode.isRoundOver(this)) return
                }
            }
        }
    }
}
