package com.github.shaeusler15.wuselfang.core

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Online-Wusel als kleine NPCs auf der Home-Bühne (v0.16.0):
 * Die anderen Wusel aus dem WLAN laufen unten auf dem
 * Bühnenboden herum, hüpfen, jagen sich, lachen, winken und
 * spielen zu zweit – klein und dezent, der eigene Wusel
 * bleibt die Hauptfigur und Knöpfe/Texte bleiben frei.
 *
 * Reine, deterministische Simulation (eigener kleiner
 * Zufalls-Generator pro Wusel, Seed aus der Session-ID):
 * Gleicher Seed + gleiche Schritte = gleiches Verhalten,
 * damit Unit-Tests das Wander-/Interaktions-Verhalten
 * festnageln können. Koordinaten sind normiert auf die
 * Bühnen-Box (0..1), y ist die Fuß-Position im Bodenband
 * unten, damit die Kleinen nie vor dem Gesicht des eigenen
 * Wusels oder über der Sprechblase stehen.
 */

enum class NpcAction {
    /** Gemütlich zu einem Zielpunkt laufen. */
    WANDER,

    /** Auf der Stelle hüpfen. */
    HOP,

    /** Einem anderen hinterherlaufen (Fangen spielen). */
    CHASE,

    /** Kichern (💖/😂-Blase). */
    LAUGH,

    /** Winken (👋-Blase, auch beim Antippen). */
    WAVE,

    /** Zu einem Partner laufen und mit ihm spielen. */
    PAIR,

    /** Lieblingstrick der Persönlichkeit (Antippen, v0.16.1). */
    TRICK
}

/** Zustand eines Online-Wusels auf der Bühne. */
data class NpcState(
    val sessionId: String,
    val name: String,
    /** Aussehen, wie vom Spieler konfiguriert. */
    val figure: FigureConfig,
    val status: PresenceStatus,
    /** Persönlichkeit: steuert nur das NPC-Verhalten. */
    val personality: Personality = Personality.DEFAULT,
    /** Fuß-Position normiert auf die Bühnen-Box (0..1). */
    val x: Double,
    val y: Double,
    /** Blickrichtung: -1 links, +1 rechts. */
    val facing: Int = 1,
    val action: NpcAction = NpcAction.WANDER,
    /** Sekunden, die die aktuelle Aktion noch läuft. */
    val actionLeftSec: Double = 2.0,
    /** Zielpunkt für WANDER/PAIR (normiert). */
    val targetX: Double = x,
    val targetY: Double = y,
    /** Partner für CHASE/PAIR, sonst null. */
    val partnerId: String? = null,
    /** Lauf-/Hüpf-Phase 0..1 für die Animation. */
    val phase: Double = 0.0,
    /** Zustand des eigenen Zufalls-Generators (deterministisch). */
    val rngState: Long = 1L
) {
    /** Hüpf-Höhe 0..1 (nur bei HOP/LAUGH/WAVE sichtbar). */
    val hopHeight: Double
        get() = when (action) {
            NpcAction.HOP -> abs(kotlin.math.sin(phase * Math.PI))
            NpcAction.TRICK -> if (
                personality.trickStyle == TrickStyle.BOUNCE
            ) {
                abs(kotlin.math.sin(phase * Math.PI))
            } else {
                0.25 * abs(kotlin.math.sin(phase * Math.PI))
            }
            NpcAction.LAUGH -> 0.35 *
                abs(kotlin.math.sin(phase * Math.PI))
            else -> 0.0
        }

    /** Kleine Blase über dem Kopf, oder null. */
    val bubble: String?
        get() = when (action) {
            NpcAction.WAVE -> "👋"
            // Lachen zeigt die Persönlichkeit (Verhalten/
            // Sprechblase), nicht das Aussehen.
            NpcAction.LAUGH -> personality.emoji
            NpcAction.CHASE -> "💨"
            NpcAction.PAIR -> "💖"
            NpcAction.TRICK -> personality.emoji
            else -> null
        }

    val isMoving: Boolean
        get() = action == NpcAction.WANDER ||
            action == NpcAction.CHASE ||
            action == NpcAction.PAIR
}

object OnlineWuselLogic {

    /** Bodenband der Bühne: Füße bleiben hier (normiert). */
    const val MIN_X = 0.06
    const val MAX_X = 0.94
    const val MIN_Y = 0.70
    const val MAX_Y = 0.97

    /** Laufgeschwindigkeit (Bühnen-Breiten pro Sekunde). */
    const val WANDER_SPEED = 0.055
    const val CHASE_SPEED = 0.11

    /** So nah = „gefangen“/beim Partner angekommen. */
    const val CLOSE_DISTANCE = 0.07

    /**
     * Wie viele Online-Wusel höchstens auf der Bühne stehen;
     * der Rest wird als „+n“ gezeigt. Klein/OPA weniger,
     * damit nichts überladen wirkt.
     */
    fun maxVisible(widthDp: Int, compact: Boolean): Int = when {
        compact || widthDp < 360 -> 4
        widthDp >= 700 -> 8
        else -> 6
    }

    /** Seed aus der Session-ID (stabil pro Gerät/Start). */
    fun seedFor(sessionId: String): Long {
        var hash = -3750763034362895579L // FNV-Offset
        for (char in sessionId) {
            hash = hash xor char.code.toLong()
            hash *= 1099511628211L // FNV-Prime
        }
        return if (hash == 0L) 1L else hash
    }

    /**
     * Neuer NPC an einer freien Stelle im Bodenband. Der
     * Startplatz hängt deterministisch an Seed + Index ab
     * und meidet die Mitte, wo der eigene Wusel steht.
     */
    fun spawn(peer: PresencePeer, index: Int): NpcState {
        var rng = seedFor(peer.sessionId)
        val (r1, next1) = nextRandom(rng)
        rng = next1
        val (r2, next2) = nextRandom(rng)
        rng = next2
        // Abwechselnd links/rechts vom eigenen Wusel starten.
        val side = if ((index + (r1 * 2).toInt()) % 2 == 0) {
            0.10 + r1 * 0.18
        } else {
            0.72 + r1 * 0.18
        }
        return NpcState(
            sessionId = peer.sessionId,
            name = peer.name,
            figure = peer.figure,
            status = peer.status,
            personality = peer.personality,
            x = side.coerceIn(MIN_X, MAX_X),
            y = (0.82 + r2 * 0.12).coerceIn(MIN_Y, MAX_Y),
            facing = if (side < 0.5) 1 else -1,
            action = NpcAction.WAVE,
            actionLeftSec = 1.6,
            targetX = side,
            targetY = 0.88,
            rngState = rng
        )
    }

    /**
     * NPC-Liste mit den aktuellen Peers abgleichen: Bekannte
     * behalten Position/Aktion (nur Name/Aussehen/Status
     * frisch), Neue spawnen, Verschwundene gehen. Reihenfolge
     * = Peer-Reihenfolge (stabil, siehe PresenceRegistry).
     */
    fun reconcile(
        current: List<NpcState>,
        peers: List<PresencePeer>
    ): List<NpcState> {
        val byId = current.associateBy { it.sessionId }
        return peers.mapIndexed { index, peer ->
            val existing = byId[peer.sessionId]
            if (existing == null) {
                spawn(peer, index)
            } else {
                existing.copy(
                    name = peer.name,
                    figure = peer.figure,
                    status = peer.status,
                    personality = peer.personality
                )
            }
        }
    }

    /** Antippen: Der Wusel winkt zurück. */
    fun wave(states: List<NpcState>, sessionId: String): List<NpcState> =
        states.map { state ->
            if (state.sessionId == sessionId) {
                state.copy(
                    action = NpcAction.WAVE,
                    actionLeftSec = 1.8,
                    partnerId = null
                )
            } else {
                state
            }
        }

    /**
     * Antippen (v0.16.1, Simon): lustige Geste je
     * Persönlichkeit – ihr Lieblingstrick (Drehen/Wiegen/
     * Hüpfen), keine Karte, keine Buttons.
     */
    fun tapGesture(
        states: List<NpcState>,
        sessionId: String
    ): List<NpcState> = states.map { state ->
        if (state.sessionId == sessionId) {
            state.copy(
                action = NpcAction.TRICK,
                actionLeftSec = 1.8,
                partnerId = null,
                phase = 0.0
            )
        } else {
            state
        }
    }

    /**
     * Einen Simulations-Schritt weiter (dt in Sekunden,
     * wird gedeckelt, damit ein Frame-Ruckler niemanden
     * teleportiert). Deterministisch: nur Seed + Eingaben.
     */
    fun step(states: List<NpcState>, dtSec: Double): List<NpcState> {
        if (states.isEmpty()) return states
        val dt = dtSec.coerceIn(0.0, 0.05)
        if (dt == 0.0) return states
        // Nacheinander bewegen, damit CHASE/PAIR die frischen
        // Positionen der anderen sehen (Reihenfolge fest =
        // deterministisch). Eine Kopie pro Schritt reicht.
        val result = states.toMutableList()
        for (index in result.indices) {
            result[index] = stepOne(result, index, dt)
        }
        return result
    }

    private fun stepOne(
        states: List<NpcState>,
        index: Int,
        dt: Double
    ): NpcState {
        var state = states[index]
        val partner = state.partnerId?.let { id ->
            states.firstOrNull { it.sessionId == id }
        }
        // Partner weg (App zu): freundlich weiterwandern.
        if ((state.action == NpcAction.CHASE ||
                state.action == NpcAction.PAIR) && partner == null
        ) {
            state = pickNextAction(state, states)
        }

        var x = state.x
        var y = state.y
        var facing = state.facing
        var action = state.action
        var actionLeft = state.actionLeftSec - dt
        var partnerId = state.partnerId
        val phaseSpeed = when (action) {
            NpcAction.CHASE -> 3.2
            NpcAction.HOP -> 2.4
            NpcAction.LAUGH -> 3.0
            NpcAction.WAVE -> 2.0
            NpcAction.TRICK -> 1.4
            else -> 1.6
        }
        var phase = (state.phase + dt * phaseSpeed) % 1.0

        when (action) {
            NpcAction.WANDER, NpcAction.PAIR -> {
                val tx = if (action == NpcAction.PAIR &&
                    partner != null
                ) {
                    // Neben den Partner stellen, nicht drauf.
                    partner.x + if (x <= partner.x) {
                        -CLOSE_DISTANCE
                    } else {
                        CLOSE_DISTANCE
                    }
                } else {
                    state.targetX
                }
                val ty = if (action == NpcAction.PAIR &&
                    partner != null
                ) {
                    partner.y
                } else {
                    state.targetY
                }
                val moved = moveToward(
                    x, y, tx, ty, WANDER_SPEED, dt
                )
                x = moved.first
                y = moved.second
                if (abs(tx - x) > 0.005) {
                    facing = if (tx > x) 1 else -1
                }
                if (moved.third) {
                    // Angekommen: kurz freuen/winken, dann neu.
                    action = if (action == NpcAction.PAIR) {
                        NpcAction.LAUGH
                    } else {
                        NpcAction.HOP
                    }
                    actionLeft = minOf(actionLeft, 1.4)
                    partnerId = null
                    phase = 0.0
                }
            }

            NpcAction.CHASE -> {
                if (partner != null) {
                    val moved = moveToward(
                        x, y, partner.x, partner.y,
                        CHASE_SPEED, dt
                    )
                    x = moved.first
                    y = moved.second
                    if (abs(partner.x - x) > 0.005) {
                        facing = if (partner.x > x) 1 else -1
                    }
                    val distance = distance(x, y, partner.x, partner.y)
                    if (distance <= CLOSE_DISTANCE) {
                        // Gefangen! Beide freuen sich (der
                        // Partner lacht in seinem Schritt mit,
                        // wenn er nah ist – hier nur der Jäger).
                        action = NpcAction.LAUGH
                        actionLeft = 1.6
                        partnerId = null
                        phase = 0.0
                    }
                }
            }

            NpcAction.HOP, NpcAction.LAUGH, NpcAction.WAVE,
                NpcAction.TRICK -> Unit
        }

        var next = state.copy(
            x = x.coerceIn(MIN_X, MAX_X),
            y = y.coerceIn(MIN_Y, MAX_Y),
            facing = facing,
            action = action,
            actionLeftSec = actionLeft,
            partnerId = partnerId,
            phase = phase
        )
        if (actionLeft <= 0.0) {
            next = pickNextAction(next, states)
        }
        return next
    }

    /**
     * Nächste Aktion würfeln (deterministisch aus dem
     * eigenen Generator): meist wandern, dazwischen hüpfen,
     * winken, lachen – und mit anderen zusammen jagen oder
     * zu zweit spielen.
     */
    private fun pickNextAction(
        state: NpcState,
        states: List<NpcState>
    ): NpcState {
        var rng = state.rngState
        fun random(): Double {
            val (value, next) = nextRandom(rng)
            rng = next
            return value
        }
        val others = states.filter {
            it.sessionId != state.sessionId
        }
        // Persönlichkeit = Verhalten: Schüchterne/Ruhige
        // wandern mehr und jagen kaum, Freche/Mutige jagen
        // gern, Alberne hüpfen und lachen viel. Jede Aktion
        // bleibt für jede Persönlichkeit möglich.
        val limits = actionLimits(state.personality)
        val roll = random()
        return when {
            others.isNotEmpty() && roll < limits[0] -> {
                val partner = others[
                    (random() * others.size).toInt()
                        .coerceIn(0, others.lastIndex)
                ]
                val duration = 3.5 + random() * 2.5
                state.copy(
                    rngState = rng, phase = 0.0,
                    action = NpcAction.CHASE,
                    actionLeftSec = duration,
                    partnerId = partner.sessionId
                )
            }

            others.isNotEmpty() && roll < limits[1] -> {
                val partner = others[
                    (random() * others.size).toInt()
                        .coerceIn(0, others.lastIndex)
                ]
                val duration = 4.0 + random() * 3.0
                state.copy(
                    rngState = rng, phase = 0.0,
                    action = NpcAction.PAIR,
                    actionLeftSec = duration,
                    partnerId = partner.sessionId
                )
            }

            roll < limits[2] -> {
                val duration = 4.0 + random() * 4.0
                val tx = MIN_X + random() * (MAX_X - MIN_X)
                val ty = 0.76 + random() * (MAX_Y - 0.76)
                state.copy(
                    rngState = rng, phase = 0.0,
                    action = NpcAction.WANDER,
                    actionLeftSec = duration,
                    targetX = tx,
                    targetY = ty,
                    partnerId = null
                )
            }

            roll < limits[3] -> {
                val duration = 1.2 + random() * 1.2
                state.copy(
                    rngState = rng, phase = 0.0,
                    action = NpcAction.HOP,
                    actionLeftSec = duration,
                    partnerId = null
                )
            }

            roll < limits[4] -> {
                val duration = 1.4 + random() * 1.0
                state.copy(
                    rngState = rng, phase = 0.0,
                    action = NpcAction.WAVE,
                    actionLeftSec = duration,
                    partnerId = null
                )
            }

            else -> {
                val duration = 1.4 + random() * 1.2
                state.copy(
                    rngState = rng, phase = 0.0,
                    action = NpcAction.LAUGH,
                    actionLeftSec = duration,
                    partnerId = null
                )
            }
        }
    }

    /**
     * Kumulative Aktions-Grenzen je Persönlichkeit
     * (Jagen, Paar, Wandern, Hüpfen, Winken; Rest = Lachen).
     */
    private fun actionLimits(
        personality: Personality
    ): List<Double> = when (personality) {
        Personality.FROEHLICH ->
            listOf(0.16, 0.32, 0.54, 0.72, 0.84)
        Personality.SCHUECHTERN ->
            listOf(0.04, 0.12, 0.60, 0.70, 0.88)
        Personality.NEUGIERIG ->
            listOf(0.12, 0.36, 0.66, 0.78, 0.92)
        Personality.FRECH ->
            listOf(0.30, 0.44, 0.66, 0.80, 0.88)
        Personality.RUHIG ->
            listOf(0.05, 0.17, 0.67, 0.73, 0.88)
        Personality.ALBERN ->
            listOf(0.18, 0.34, 0.50, 0.74, 0.82)
        Personality.VERTRAEUMT ->
            listOf(0.06, 0.16, 0.62, 0.70, 0.88)
        Personality.MUTIG ->
            listOf(0.32, 0.50, 0.74, 0.86, 0.92)
    }

    /** Bewegung Richtung Ziel; drittes Ergebnis = angekommen. */
    private fun moveToward(
        x: Double,
        y: Double,
        targetX: Double,
        targetY: Double,
        speed: Double,
        dt: Double
    ): Triple<Double, Double, Boolean> {
        val dx = targetX - x
        // y zählt weniger (flaches Bodenband, Perspektive).
        val dy = (targetY - y) * 0.55
        val dist = sqrt(dx * dx + dy * dy)
        val step = speed * dt
        if (dist <= step || dist < 1e-9) {
            return Triple(
                targetX.coerceIn(MIN_X, MAX_X),
                targetY.coerceIn(MIN_Y, MAX_Y),
                true
            )
        }
        val factor = step / dist
        return Triple(
            (x + dx * factor).coerceIn(MIN_X, MAX_X),
            (y + (targetY - y) * factor).coerceIn(MIN_Y, MAX_Y),
            false
        )
    }

    private fun distance(
        x1: Double, y1: Double, x2: Double, y2: Double
    ): Double {
        val dx = x2 - x1
        val dy = (y2 - y1) * 0.55
        return sqrt(dx * dx + dy * dy)
    }

    /** xorshift64*: klein, schnell, deterministisch. */
    private fun nextRandom(state: Long): Pair<Double, Long> {
        var x = if (state == 0L) 88172645463325252L else state
        x = x xor (x ushr 12)
        x = x xor (x shl 25)
        x = x xor (x ushr 27)
        val result = x * 2685821657736338717L
        val value = (result ushr 11).toDouble() /
            (1L shl 53).toDouble()
        return value.coerceIn(0.0, 0.999999) to x
    }
}
