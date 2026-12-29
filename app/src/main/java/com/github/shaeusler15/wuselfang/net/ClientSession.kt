package com.github.shaeusler15.wuselfang.net

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.shaeusler15.wuselfang.core.ArenaForm
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Obstacle
import com.github.shaeusler15.wuselfang.core.SafeIsland
import com.github.shaeusler15.wuselfang.core.PingLogic
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.Vec2
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Client einer LAN-Runde: verbindet sich zum Host, sendet nur
 * Eingaben und rendert die Snapshots des Hosts.
 */
class ClientSession(private val profile: PlayerProfile) {

    data class State(
        val phase: NetPhase = NetPhase.CONNECTING,
        val ownId: Int = -1,
        val roomCode: String = "",
        val players: List<Protocol.NetPlayer> = emptyList(),
        val roundSeconds: Int = 90,
        val botCount: Int = 0,
        val botSkill: BotSkill = BotSkill.FLOTT,
        /** Gewählter Modus des Hosts (kann Party-Mix sein). */
        val mode: GameModeType = GameModeType.CLASSIC,
        /** Modus der laufenden/letzten Runde. */
        val roundMode: GameModeType = GameModeType.CLASSIC,
        /** Party-Mix: Rundennummer (0 = keine Party). */
        val partyRound: Int = 0,
        /** Party-Mix: Gesamtrangliste. */
        val totalRanking: List<Protocol.RankEntry> = emptyList(),
        /** Party-Mix: angekündigter nächster Modus. */
        val nextMode: GameModeType? = null,
        val endReason: EndReason = EndReason.TIME_UP,
        val snapshot: Protocol.Snapshot? = null,
        /** Ankunftszeit des letzten Snapshots (System.nanoTime). */
        val snapshotAtNanos: Long = 0L,
        val ranking: List<Protocol.RankEntry> = emptyList(),
        val message: String? = null,
        val catchCounter: Int = 0,
        /** Letztes Fang-/Befreiungs-Ereignis (für Emoji-Effekt). */
        val lastEffect: NetEffectEvent? = null,
        /** Start-Countdown vom Host (0 = kein Countdown/alter Host). */
        val countdownSeconds: Double = 0.0,
        /** Zählt jede gestartete Runde (Countdown-Anzeige neu starten). */
        val roundStartCounter: Int = 0,
        /**
         * Modifier-Auswahl des Hosts (Lobby) bzw. der laufenden
         * Runde (Start). Alter Host: keine Modifier. Im Snapshot
         * stehen sie zusätzlich als Wahrheit der laufenden Runde.
         */
        val modifiers: ModifierSettings = ModifierSettings.NONE,
        val cheatsEnabled: Boolean = true,
        /** Host-chosen arena form (v0.21.0). */
        val arenaForm: ArenaForm = ArenaForm.DEFAULT,
        /** Host-chosen start role player, null = random. */
        val startRolePlayerId: Int? = null,
        /** Freimal der laufenden Runde (null = keins/alter Host). */
        val safeIsland: SafeIsland? = null,
        /** Hindernisse der laufenden Runde (leer = keine). */
        val obstacles: List<Obstacle> = emptyList(),
        /** Basis-Feldradius ohne Schrumpfen (0 = unbekannt). */
        val baseFieldRadius: Double = 0.0,
        /**
         * Gemessene Laufzeit zum Host in ms (v0.18.4,
         * geglättet), null = noch keine Messung/alter Host.
         */
        val pingMs: Int? = null,
        /** Ankunft der letzten Pong-Messung (System.nanoTime). */
        val pingAtNanos: Long = 0L
    )

    var state: State by mutableStateOf(State())
        private set

    @Volatile
    private var connection: LineConnection? = null

    @Volatile
    private var leavingVoluntarily = false

    private val dashPending = AtomicBoolean(false)

    @Volatile
    private var lastMove: Vec2 = Vec2.ZERO

    @Volatile
    private var lastHostIp: String? = null

    @Volatile
    private var lastHostPort: Int = Protocol.PORT

    /** Laufende Ping-Nummer + Sendezeit der offenen Messung. */
    private val pingSeq = java.util.concurrent.atomic.AtomicLong(0)
    @Volatile private var pingSentSeq: Long = -1L
    @Volatile private var pingSentAtNanos: Long = 0L

    /** Nur eine Verbindungs-Schleife gleichzeitig. */
    private val connectActive = AtomicBoolean(false)

    fun connect(hostIp: String, port: Int = Protocol.PORT) {
        if (!connectActive.compareAndSet(false, true)) return
        lastHostIp = hostIp
        lastHostPort = port
        leavingVoluntarily = false
        daemonThread("wuselfang-client-connect") {
            connectOnce(hostIp, port, attempt = 0)
        }
    }

    /**
     * Verbinden mit automatischem Wiederverbinden (v0.12.1):
     * Bricht die Verbindung in der Lobby ab (WLAN-Wackler,
     * Host-Änderungen, Energiesparen), fliegt man nicht mehr
     * raus, sondern kommt von selbst zurück – bis zu
     * [MAX_RECONNECTS] Versuchen mit wachsender Pause.
     * Nur wenn der Host wirklich weg ist (HostBye/Fehler)
     * oder man selbst geht, ist Schluss.
     */
    private fun connectOnce(hostIp: String, port: Int, attempt: Int) {
        val socket = Socket()
        try {
            socket.tcpNoDelay = true
            socket.keepAlive = true
            socket.connect(InetSocketAddress(hostIp, port), 5000)
        } catch (e: Exception) {
            if (attempt > 0 && !leavingVoluntarily &&
                attempt <= MAX_RECONNECTS
            ) {
                Thread.sleep(reconnectDelayMs(attempt))
                if (!leavingVoluntarily) {
                    connectOnce(hostIp, port, attempt + 1)
                }
                return
            }
            connectActive.set(false)
            state = state.copy(
                phase = NetPhase.ERROR,
                message = "Keine Verbindung zu $hostIp. Gleiches WLAN? " +
                    "Ist das Spiel beim Host noch offen?"
            )
            return
        }
        val conn = LineConnection(socket)
        connection = conn
        conn.send(
            Protocol.Message.Hello(
                name = profile.name.ifBlank { "Wusel" },
                figure = profile.figure,
                catchEffect = profile.catchEffect,
                personality = profile.personality,
                cheats = profile.cheats
            )
        )
        startPingLoop(conn)
        val (hostEnded, welcomed) = readLoop(conn)
        // Audit v0.14.0: Nach erfolgreicher Verbindung
        // zählt der Reconnect-Zähler neu – sonst waren
        // nach 8 Abbrüchen über die ganze Session (je
        // erfolgreich geheilt) keine Versuche mehr übrig.
        val effectiveAttempt = if (welcomed) 0 else attempt
        if (!leavingVoluntarily && !hostEnded &&
            state.phase != NetPhase.ERROR &&
            state.phase != NetPhase.CLOSED &&
            effectiveAttempt < MAX_RECONNECTS
        ) {
            // Verbindung abgebrochen, Host hat nicht beendet:
            // kurz warten und von selbst wieder beitreten.
            state = state.copy(
                phase = NetPhase.CONNECTING,
                message = "Verbindung wackelt – ich komme zurück … 📡"
            )
            Thread.sleep(reconnectDelayMs(effectiveAttempt + 1))
            if (!leavingVoluntarily) {
                connectOnce(hostIp, port, effectiveAttempt + 1)
            } else {
                connectActive.set(false)
            }
            return
        }
        connectActive.set(false)
        if (!leavingVoluntarily && !hostEnded &&
            state.phase != NetPhase.ERROR
        ) {
            state = state.copy(
                phase = NetPhase.DISCONNECTED,
                message = "Verbindung zum Host verloren. Ist das WLAN noch da?"
            )
        }
    }

    /**
     * Ping 1x/s über die Spielverbindung (v0.18.4, Simon:
     * Lag weit weg vom Repeater sichtbar machen). Läuft in
     * Lobby und Runde; alter Host ignoriert PING, dann
     * bleibt die Anzeige ehrlich „⚪ – ms“. Gestoppt wird
     * über Verbindungswechsel/close, kein eigener Zustand.
     */
    private fun startPingLoop(conn: LineConnection) {
        daemonThread("wuselfang-client-ping") {
            while (connection === conn && conn.open &&
                !leavingVoluntarily
            ) {
                val seq = pingSeq.incrementAndGet()
                pingSentSeq = seq
                pingSentAtNanos = System.nanoTime()
                // Senden über denselben Executor wie Eingaben
                // (Reihenfolge, nie Main-Thread). Direkt auf
                // conn, damit ein Reconnect keine Pings der
                // alten Verbindung in die neue schiebt.
                val lastRtt = state.pingMs ?: -1
                if (!sendExecutor.isShutdown) sendExecutor.execute {
                    if (connection === conn) {
                        conn.send(Protocol.Message.Ping(seq, lastRtt))
                    }
                }
                Thread.sleep(PingLogic.INTERVAL_MS)
            }
        }
    }

    private fun reconnectDelayMs(attempt: Int): Long =
        (600L * attempt).coerceAtMost(3_000L)

    /**
     * Sende-Thread (v0.12.2, Simons Realgeräte-Befund):
     * Die UI ruft sendInput vom Main-Thread auf – Android
     * verbietet Netzwerk dort (NetworkOnMainThreadException).
     * Der erste INPUT-Versuch setzte die Verbindung auf
     * „geschlossen“, Clients konnten sich nie bewegen,
     * sahen aber weiter Snapshots (Host läuft). Darum
     * läuft alles Senden über einen eigenen Thread,
     * Reihenfolge bleibt erhalten.
     */
    private val sendExecutor =
        java.util.concurrent.Executors.newSingleThreadExecutor { r ->
            Thread(r, "wuselfang-client-send").apply { isDaemon = true }
        }

    /** Wartende Sende-Aufträge (begrenzt, Audit v0.14.0). */
    private val pendingSends =
        java.util.concurrent.atomic.AtomicInteger(0)

    private fun sendAsync(message: Protocol.Message) {
        val conn = connection ?: return
        // Bei stockendem Netz keine unbegrenzte Warteschlange
        // veralteter Eingaben aufbauen: Eingaben kommen
        // ~30x/s, die nächste ersetzt die verworfene.
        if (pendingSends.incrementAndGet() > MAX_PENDING_SENDS) {
            pendingSends.decrementAndGet()
            if (message is Protocol.Message.Input && message.dash) {
                dashPending.set(true)
            }
            return
        }
        if (sendExecutor.isShutdown) {
            pendingSends.decrementAndGet()
            return
        }
        sendExecutor.execute {
            try {
                conn.send(message)
            } finally {
                pendingSends.decrementAndGet()
            }
        }
    }

    /** Eingabe an den Host (wird von der UI ~20×/s aufgerufen). */
    fun sendInput(move: Vec2) {
        lastMove = move
        sendAsync(
            Protocol.Message.Input(move.x, move.y, dashPending.getAndSet(false))
        )
    }

    fun requestDash() {
        // Sofort senden, damit der Dash nicht auf den nächsten Takt wartet.
        sendAsync(
            Protocol.Message.Input(lastMove.x, lastMove.y, dash = true)
        )
    }

    fun leave() {
        leavingVoluntarily = true
        connectActive.set(false)
        val conn = connection
        connection = null
        if (conn != null && !sendExecutor.isShutdown) {
            // Bye + Schließen als letzte Aufgabe, danach
            // Executor stoppen (v0.18.7): Sonst bleiben
            // Sende-/Ping-Threads jeder Session liegen und
            // stören in CI die nächsten Socket-Tests.
            sendExecutor.execute {
                conn.send(Protocol.Message.Bye)
                conn.close()
            }
            sendExecutor.shutdown()
        } else {
            conn?.close()
            sendExecutor.shutdownNow()
        }
        state = state.copy(phase = NetPhase.CLOSED)
    }

    /**
     * Rückgabe: (Host beendet/Fehler, Welcome erhalten).
     * Welcome setzt den Reconnect-Zähler zurück.
     */
    private fun readLoop(conn: LineConnection): Pair<Boolean, Boolean> {
        var hostEnded = false
        var welcomed = false
        while (true) {
            val line = conn.readLine() ?: break
            val message = Protocol.decode(line) ?: continue
            when (message) {
                is Protocol.Message.Welcome -> {
                    welcomed = true
                    state = state.copy(
                        phase = NetPhase.LOBBY,
                        ownId = message.playerId,
                        roomCode = message.roomCode,
                        message = null
                    )
                }

                is Protocol.Message.Lobby -> {
                    // Spieler-Metadaten immer übernehmen (auch mitten in
                    // der Runde, z. B. bei Späteinsteigern).
                    state = state.copy(
                        players = message.players,
                        roundSeconds = message.roundSeconds,
                        botCount = message.botCount,
                        botSkill = message.botSkill,
                        mode = message.mode,
                        partyRound = message.partyRound,
                        roundMode = message.roundMode,
                        modifiers = message.modifiers,
                        cheatsEnabled = message.cheatsEnabled,
                        arenaForm = message.arenaForm,
                        startRolePlayerId =
                            message.startRolePlayerId
                    )
                }

                is Protocol.Message.Start -> {
                    // v0.18.4: Halboffene Verbindung (WLAN weg,
                    // kein FIN) blockierte readLine endlos –
                    // Screen wie eingefroren, kein Reconnect.
                    // In der Runde kommen Snapshots 30x/s,
                    // 3 s Stille = tot -> Reconnect.
                    runCatching { conn.setReadTimeoutMs(3_000) }
                    state = state.copy(
                        phase = NetPhase.RUNNING,
                        roundSeconds = message.roundSeconds,
                        mode = message.selectedMode,
                        roundMode = message.mode,
                        partyRound = message.partyRound,
                        ranking = emptyList(),
                        // Bisherige Party-Gesamtpunkte behalten:
                        // Gesamt-Platz live anzeigen. Zurücksetzen
                        // passiert bei TOLOBBY.
                        nextMode = null,
                        message = null,
                        countdownSeconds = message.countdownSeconds,
                        roundStartCounter = state.roundStartCounter + 1,
                        modifiers = message.modifiers,
                        safeIsland = message.safeIsland,
                        obstacles = message.obstacles,
                        baseFieldRadius = message.baseFieldRadius,
                        arenaForm = message.arenaForm,
                        startRolePlayerId =
                            message.startRolePlayerId
                    )
                }

                is Protocol.Message.Snap -> {
                    state = state.copy(
                        snapshot = message.snapshot,
                        snapshotAtNanos = System.nanoTime(),
                        // Arena-Daten auch aus dem Snapshot übernehmen
                        // (Späteinsteiger/robust gegen verpasstes Start).
                        modifiers = message.snapshot.modifiers,
                        cheatsEnabled = message.snapshot.cheatsEnabled,
                        safeIsland = message.snapshot.safeIsland,
                        obstacles = message.snapshot.obstacles,
                        baseFieldRadius =
                            message.snapshot.baseFieldRadius,
                        arenaForm = message.snapshot.arenaForm
                    )
                }

                is Protocol.Message.Caught -> {
                    state = state.copy(
                        catchCounter = if (
                            message.catcherId == state.ownId ||
                            message.caughtId == state.ownId
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.catcherId,
                            targetId = message.caughtId,
                            freed = false,
                            kind = if (message.frozen) {
                                NetEffectKind.FROZEN
                            } else {
                                NetEffectKind.CAUGHT
                            }
                        )
                    )
                }

                is Protocol.Message.Freed -> {
                    state = state.copy(
                        catchCounter = if (
                            message.rescuerId == state.ownId ||
                            message.freedId == state.ownId
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.rescuerId,
                            targetId = message.freedId,
                            freed = true,
                            kind = NetEffectKind.FREED
                        )
                    )
                }

                is Protocol.Message.CrownStolen -> {
                    state = state.copy(
                        catchCounter = if (
                            message.thiefId == state.ownId ||
                            message.victimId == state.ownId
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.thiefId,
                            targetId = message.victimId,
                            freed = false,
                            kind = NetEffectKind.CROWN
                        )
                    )
                }

                is Protocol.Message.BombPassed -> {
                    state = state.copy(
                        catchCounter = if (
                            message.fromId == state.ownId ||
                            message.toId == state.ownId
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.fromId,
                            targetId = message.toId,
                            freed = false,
                            kind = NetEffectKind.BOMB_PASS
                        )
                    )
                }

                is Protocol.Message.BombExploded -> {
                    state = state.copy(
                        catchCounter = if (message.playerId == state.ownId) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.playerId,
                            targetId = message.playerId,
                            freed = false,
                            effectOverrideIndex = HostSession.BOMB_EFFECT_INDEX,
                            kind = NetEffectKind.BOOM
                        )
                    )
                }

                is Protocol.Message.PowerUpCollected -> {
                    state = state.copy(
                        catchCounter = if (
                            message.playerId == state.ownId
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.playerId,
                            targetId = message.playerId,
                            freed = false,
                            kind = NetEffectKind.POWERUP,
                            powerUpKind = message.kind
                        )
                    )
                }

                is Protocol.Message.ShieldBlocked -> {
                    state = state.copy(
                        catchCounter = if (
                            message.attackerId == state.ownId ||
                            message.victimId == state.ownId
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.attackerId,
                            targetId = message.victimId,
                            freed = false,
                            kind = NetEffectKind.SHIELD
                        )
                    )
                }

                is Protocol.Message.SnackEaten -> {
                    state = state.copy(
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.playerId,
                            targetId = message.playerId,
                            freed = false,
                            kind = NetEffectKind.SNACK,
                            snackKind = message.kind,
                            points = message.points
                        )
                    )
                }

                is Protocol.Message.TreatPickedUp -> {
                    state = state.copy(
                        catchCounter = if (
                            message.playerId == state.ownId
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.playerId,
                            targetId = message.playerId,
                            freed = false,
                            kind = NetEffectKind.TREAT,
                            snackKind = message.kind,
                            points = message.points,
                            stolen = message.stolen
                        )
                    )
                }

                is Protocol.Message.TreatDropped -> {
                    state = state.copy(
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = message.playerId,
                            targetId = message.playerId,
                            freed = false,
                            kind = NetEffectKind.TREAT_DROP,
                            snackKind = message.kind
                        )
                    )
                }

                is Protocol.Message.End -> {
                    runCatching { conn.setReadTimeoutMs(0) }
                    state = state.copy(
                        phase = NetPhase.ENDED,
                        ranking = message.ranking,
                        endReason = message.endReason,
                        roundMode = message.mode,
                        totalRanking = message.totalRanking,
                        partyRound = message.partyRound,
                        nextMode = message.nextMode
                    )
                }

                Protocol.Message.ToLobby -> {
                    state = state.copy(
                        phase = NetPhase.LOBBY,
                        snapshot = null,
                        ranking = emptyList(),
                        partyRound = 0,
                        totalRanking = emptyList(),
                        nextMode = null,
                        countdownSeconds = 0.0,
                        safeIsland = null,
                        obstacles = emptyList(),
                        baseFieldRadius = 0.0
                    )
                }

                is Protocol.Message.Error -> {
                    state = state.copy(phase = NetPhase.ERROR, message = message.text)
                    hostEnded = true
                }

                Protocol.Message.HostBye -> {
                    state = state.copy(
                        phase = NetPhase.DISCONNECTED,
                        message = "Der Host hat das Spiel beendet. 👋"
                    )
                    hostEnded = true
                }

                is Protocol.Message.Pong -> {
                    if (message.seq == pingSentSeq &&
                        pingSentAtNanos != 0L
                    ) {
                        val rttMs = (System.nanoTime() -
                            pingSentAtNanos) / 1_000_000L
                        state = state.copy(
                            pingMs = PingLogic.smooth(
                                state.pingMs, rttMs
                            ),
                            pingAtNanos = System.nanoTime()
                        )
                    }
                }

                else -> Unit
            }
            if (hostEnded) break
        }
        conn.close()
        return hostEnded to welcomed
    }

    companion object {
        /** Wiederverbinden-Versuche nach Verbindungsabbruch. */
        const val MAX_RECONNECTS = 8
        /** Max. wartende Sende-Aufträge (Audit v0.14.0). */
        const val MAX_PENDING_SENDS = 6
    }
}
