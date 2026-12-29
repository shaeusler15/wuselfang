package com.github.shaeusler15.wuselfang.net

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.shaeusler15.wuselfang.core.ArenaForm
import com.github.shaeusler15.wuselfang.core.BotController
import com.github.shaeusler15.wuselfang.core.NameHygiene
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.GameEvent
import com.github.shaeusler15.wuselfang.core.GamePhase
import com.github.shaeusler15.wuselfang.core.ModifierSettings
import com.github.shaeusler15.wuselfang.core.Obstacle
import com.github.shaeusler15.wuselfang.core.SafeIsland
import com.github.shaeusler15.wuselfang.core.StartRoleChoice
import com.github.shaeusler15.wuselfang.core.PlayerInput
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.PartySession
import com.github.shaeusler15.wuselfang.core.PingLogic
import com.github.shaeusler15.wuselfang.core.PlayerState
import com.github.shaeusler15.wuselfang.core.RoundCountdown
import com.github.shaeusler15.wuselfang.core.Vec2
import com.github.shaeusler15.wuselfang.core.botRoster
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.random.Random

/**
 * Host einer LAN-Runde: nimmt Verbindungen an, hält die Lobby und
 * simuliert das Spiel autoritativ (30 Ticks/s, Snapshots ~20/s).
 * Läuft komplett in eigenen Threads; der UI-Zustand wird über
 * Compose-Snapshot-State veröffentlicht (thread-sicher).
 */
class HostSession(
    private val profile: PlayerProfile,
    // Nur für Tests abweichend: freier Port statt Protocol.PORT und
    // kürzere Mindestrundendauer, damit Rundenende/Ranking im
    // Integrationstest nicht 30 s dauern muss.
    private val port: Int = Protocol.PORT,
    private val minRoundSeconds: Int =
        com.github.shaeusler15.wuselfang.core.Balance.MIN_ROUND_SECONDS,
    initialBotSkill: BotSkill = BotSkill.FLOTT,
    /** Bot-Anzahl aus den Spiel-Einstellungen (Startwert). */
    initialBotCount: Int = 4,
    initialMode: GameModeType = GameModeType.CLASSIC,
    // Nur für Tests abweichend: 0 = Runde startet ohne Countdown.
    private val countdownSeconds: Double = RoundCountdown.DURATION_SECONDS,
    initialModifiers: ModifierSettings = ModifierSettings.NONE,
    initialCheatsEnabled: Boolean = true,
    initialArenaForm: ArenaForm = ArenaForm.DEFAULT
) {

    data class State(
        val phase: NetPhase = NetPhase.LOBBY,
        val players: List<Protocol.NetPlayer> = emptyList(),
        val roundSeconds: Int = 90,
        val botCount: Int = 4,
        val botSkill: BotSkill = BotSkill.FLOTT,
        /** Gewählter Modus (kann Party-Mix sein). */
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
        val ip: String? = null,
        val roomCode: String = "???",
        val snapshot: Protocol.Snapshot? = null,
        val ranking: List<Protocol.RankEntry> = emptyList(),
        val message: String? = null,
        /** Zählt hoch, wenn der Host selbst gefangen wurde / gefangen hat. */
        val catchCounter: Int = 0,
        /** Letztes Fang-/Befreiungs-Ereignis (für Emoji-Effekt). */
        val lastEffect: NetEffectEvent? = null,
        /** Start-Countdown Restzeit (0 = Runde läuft). */
        val countdownSeconds: Double = 0.0,
        /** Zählt jede gestartete Runde (Countdown-Anzeige neu starten). */
        val roundStartCounter: Int = 0,
        /**
         * Gewählte Modifier (Lobby-Auswahl; gilt ab nächster Runde,
         * wenn mitten in einer Runde geändert). Die Modifier der
         * laufenden Runde stehen zusätzlich im Snapshot.
         */
        val modifiers: ModifierSettings = ModifierSettings.NONE,
        /** Host-Schalter: Cheats erlaubt? */
        val cheatsEnabled: Boolean = true,
        /** Host-chosen arena form (v0.21.0). */
        val arenaForm: ArenaForm = ArenaForm.DEFAULT,
        /** Host-chosen start role player, null = random. */
        val startRolePlayerId: Int? = null,
        /** Freimal der laufenden Runde (null = keins). */
        val safeIsland: SafeIsland? = null,
        /** Hindernisse der laufenden Runde (leer = keine). */
        val obstacles: List<Obstacle> = emptyList(),
        /** Basis-Feldradius ohne Schrumpfen (0 = keine Runde). */
        val baseFieldRadius: Double = 0.0,
        /**
         * Ping des langsamsten Clients in ms (v0.18.4),
         * null = allein mit Bots/alte Clients ohne Ping.
         * Der Host selbst hat keine Laufzeit (lokal).
         */
        val pingMs: Int? = null,
        /** Letzte frische Ping-Meldung (System.nanoTime). */
        val pingAtNanos: Long = 0L
    )

    var state: State by mutableStateOf(
        State(
            botCount = initialBotCount.coerceIn(0, 8),
            botSkill = initialBotSkill, mode = initialMode,
            modifiers = initialModifiers,
            cheatsEnabled = initialCheatsEnabled,
            arenaForm = initialArenaForm
        )
    )
        private set

    val ownId: Int = HOST_ID

    private val lock = Any()
    private val clients = LinkedHashMap<Int, ClientConn>()
    private var nextClientId = 1
    private var serverSocket: ServerSocket? = null

    @Volatile
    private var running = true

    @Volatile
    private var game: Game? = null

    /** Identität je Spieler-ID für Party-Gesamtliste. */
    private val identityById =
        mutableMapOf<Int, Protocol.NetPlayer>()

    /**
     * Sende-Thread für Broadcasts (v0.15.0, Simon): Lobby-
     * Änderungen kommen aus der UI (Main-Thread) – direktes
     * Socket-Schreiben dort wirft auf Android
     * NetworkOnMainThreadException, die Verbindung wurde
     * als tot geschlossen und Wartende sahen kurz den
     * Reconnect-Screen. Darum alles über diesen Thread,
     * Reihenfolge bleibt erhalten.
     */
    private val broadcastExecutor =
        java.util.concurrent.Executors.newSingleThreadExecutor { r ->
            Thread(r, "wuselfang-host-broadcast").apply {
                isDaemon = true
            }
        }
    private val pendingBroadcasts =
        java.util.concurrent.atomic.AtomicInteger(0)

    private val botController = BotController(skill = initialBotSkill)
    private val random = Random.Default

    /** Restzeit des Start-Countdowns; Simulation startet erst bei 0. */
    private var countdownRemaining: Double = 0.0

    /** Laufende Party (nur bei Modus Party-Mix), sonst null. */
    private var party: PartySession? = null

    // Eingabe des Hosts selbst (aus der UI geschrieben).
    @Volatile
    private var localMove: Vec2 = Vec2.ZERO
    private val localDash = AtomicBoolean(false)

    private class ClientConn(
        val id: Int,
        val connection: LineConnection,
        @Volatile var profile: PlayerProfile? = null,
        @Volatile var input: PlayerInput = PlayerInput(),
        /** Letzte Eingabe (Audit: veraltete Eingabe verfällt). */
        @Volatile var lastInputAtNanos: Long =
            System.nanoTime(),
        val dashPending: AtomicBoolean = AtomicBoolean(false),
        /** Vom Client gemeldete Laufzeit (v0.18.4, -1 = keine). */
        @Volatile var pingMs: Int = -1,
        @Volatile var pingAtNanos: Long = 0L
    )

    fun start() {
        val ip = NetUtil.localIpv4()
        synchronized(lock) {
            state = state.copy(
                ip = ip,
                roomCode = NetUtil.roomCodeForIp(ip),
                players = listOf(hostNetPlayer())
            )
        }
        daemonThread("wuselfang-host-accept") { acceptLoop() }
        daemonThread("wuselfang-host-game") { gameLoop() }
    }

    fun setRoundSeconds(seconds: Int) {
        synchronized(lock) {
            state = state.copy(
                roundSeconds = seconds.coerceIn(
                    minRoundSeconds,
                    com.github.shaeusler15.wuselfang.core.Balance.MAX_ROUND_SECONDS
                )
            )
        }
        broadcastLobby()
    }

    fun setBotCount(count: Int) {
        synchronized(lock) {
            val clamped = count.coerceIn(0, 8)
            // A chosen bot that no longer exists falls
            // back to random instead of a stale choice.
            val chosen = state.startRolePlayerId
            state = state.copy(
                botCount = clamped,
                startRolePlayerId = if (
                    chosen != null && chosen >= BOT_ID_BASE &&
                    chosen - BOT_ID_BASE >= clamped
                ) {
                    null
                } else {
                    chosen
                }
            )
        }
        broadcastLobby()
    }

    /** Choose who starts with the special role, null = random. */
    fun setStartRolePlayerId(playerId: Int?) {
        synchronized(lock) {
            state = state.copy(startRolePlayerId = playerId)
        }
        broadcastLobby()
    }

    fun setMode(mode: GameModeType) {
        synchronized(lock) {
            if (mode != state.mode) {
                // Moduswechsel beendet eine laufende Party.
                party = null
                state = state.copy(
                    mode = mode,
                    partyRound = 0,
                    totalRanking = emptyList(),
                    nextMode = null
                )
            }
        }
        broadcastLobby()
    }

    /**
     * Modifier-Auswahl setzen (einzeln schaltbar, kombinierbar
     * mit jedem Modus inkl. Party-Mix). Wirkt ab der nächsten
     * Runde; Clients sehen die Auswahl per Lobby-Update.
     */
    fun setModifiers(modifiers: ModifierSettings) {
        synchronized(lock) {
            state = state.copy(modifiers = modifiers)
        }
        broadcastLobby()
    }

    /** Cheat-Schalter setzen, Lobby-Sync an alle. */
    fun setCheatsEnabled(enabled: Boolean) {
        synchronized(lock) {
            state = state.copy(cheatsEnabled = enabled)
        }
        broadcastLobby()
    }

    /** Set the arena form and sync it to the lobby. */
    fun setArenaForm(form: ArenaForm) {
        synchronized(lock) {
            state = state.copy(arenaForm = form)
        }
        broadcastLobby()
    }

    fun setBotSkill(skill: BotSkill) {
        synchronized(lock) {
            state = state.copy(botSkill = skill)
            botController.skill = skill
        }
        broadcastLobby()
    }

    /**
     * Nur für Tests: Verbindung eines Clients hart kappen
     * (WLAN-Wackler simulieren), ohne HostBye zu senden.
     */
    internal fun dropClientConnectionForTest(clientId: Int) {
        synchronized(lock) {
            clients[clientId]?.connection?.close()
        }
    }

    fun setLocalInput(move: Vec2) {
        localMove = move
    }

    fun requestLocalDash() {
        localDash.set(true)
    }

    /** Runde starten (aus Lobby oder als „Nochmal“ nach Rundenende). */
    fun startRound() {
        synchronized(lock) {
            if (state.phase == NetPhase.RUNNING) return
            val humans = mutableListOf(
                PlayerState(
                    HOST_ID, displayName(profile), profile.figure,
                    isBot = false, catchEffect = profile.catchEffect,
                    personality = profile.personality,
                    cheats = profile.cheats
                )
            )
            clients.values.forEach { client ->
                val clientProfile = client.profile ?: return@forEach
                humans += PlayerState(
                    client.id, displayName(clientProfile), clientProfile.figure,
                    isBot = false, catchEffect = clientProfile.catchEffect,
                    personality = clientProfile.personality,
                    cheats = clientProfile.cheats
                )
            }
            val maxBots = (MAX_PLAYERS - humans.size).coerceAtLeast(0)
            val bots = botRoster().take(state.botCount.coerceAtMost(maxBots))
                .mapIndexed { index, botProfile ->
                    PlayerState(
                        BOT_ID_BASE + index, botProfile.name, botProfile.figure,
                        isBot = true, catchEffect = botProfile.catchEffect,
                        personality = botProfile.personality
                    )
                }
            val all = humans + bots
            all.forEach {
                identityById[it.id] = it.toNetPlayer()
            }
            if (all.size < 2) {
                state = state.copy(
                    message = "Mindestens 2 Teilnehmer nötig – lade jemanden ein oder stelle Bots dazu."
                )
                return
            }
            // Party-Mix: echte Modi rotieren, Gesamtpunkte laufen
            // über die Runden. „Nochmal“ nach Rundenende wechselt
            // den Modus, Start aus der Lobby beginnt eine Party.
            val actualMode: GameModeType
            if (state.mode == GameModeType.PARTY) {
                val session = party ?: PartySession(random).also { party = it }
                if (state.phase == NetPhase.ENDED) {
                    session.advance()
                }
                all.forEach { session.ensurePlayer(it.id) }
                actualMode = session.currentMode
            } else {
                party = null
                actualMode = state.mode
            }
            val newGame = Game(
                all, actualMode.create(), state.roundSeconds.toDouble(),
                random, modifiers = state.modifiers,
                cheatsEnabled = state.cheatsEnabled,
                arenaForm = state.arenaForm,
                startRoleChoice =
                    StartRoleChoice(state.startRolePlayerId)
            )
            game = newGame
            // Bereit-Phase + Countdown als eine Restzeit:
            // Startzeitpunkt liegt für alle gleich weit in
            // der Zukunft, kein Ready-Ack nötig (v0.15.0).
            countdownRemaining = if (countdownSeconds > 0.0) {
                RoundCountdown.READY_SECONDS +
                    countdownSeconds
            } else {
                0.0
            }
            state = state.copy(
                phase = NetPhase.RUNNING,
                players = all.map { it.toNetPlayer() },
                snapshot = snapshotOf(newGame),
                ranking = emptyList(),
                roundMode = actualMode,
                partyRound = party?.roundNumber ?: 0,
                nextMode = null,
                message = null,
                countdownSeconds = countdownRemaining,
                roundStartCounter = state.roundStartCounter + 1,
                safeIsland = newGame.safeIsland,
                obstacles = newGame.obstacles,
                baseFieldRadius = newGame.baseFieldRadius
            )
            broadcastLocked(lobbyMessage())
            broadcastLocked(
                Protocol.Message.Start(
                    state.roundSeconds, newGame.fieldRadius, actualMode,
                    partyRound = state.partyRound,
                    selectedMode = state.mode,
                    countdownSeconds = countdownRemaining,
                    modifiers = newGame.modifiers,
                    baseFieldRadius = newGame.baseFieldRadius,
                    safeIsland = newGame.safeIsland,
                    obstacles = newGame.obstacles,
                    arenaForm = newGame.arenaForm,
                    startRolePlayerId =
                        state.startRolePlayerId
                )
            )
            broadcastLocked(Protocol.Message.Snap(snapshotOf(newGame)))
        }
    }

    /** Nach Rundenende zurück in die Lobby (Clients folgen). */
    fun backToLobby() {
        synchronized(lock) {
            game = null
            // Zur Lobby beendet die Party (Gesamtpunkte zurücksetzen).
            party = null
            state = state.copy(
                phase = NetPhase.LOBBY,
                players = lobbyPlayersLocked(),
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
            countdownRemaining = 0.0
            broadcastLocked(Protocol.Message.ToLobby)
            broadcastLocked(lobbyMessage())
        }
    }

    /** Host beendet alles: Clients bekommen eine klare Meldung. */
    fun close() {
        if (!running) return
        running = false
        // HostBye + Schließen als eine Aufgabe auf dem
        // Sende-Thread (v0.15.0): Erst muss die Nachricht
        // raus, dann dürfen die Sockets zu – sonst erfährt
        // der Client nie vom Host-Ende. Nicht auf dem
        // UI-Thread senden (Android-Verbot).
        val toClose = synchronized(lock) {
            val snapshot = clients.values.toList()
            clients.clear()
            state = state.copy(phase = NetPhase.CLOSED)
            snapshot
        }
        if (!broadcastExecutor.isShutdown) {
            broadcastExecutor.execute {
                val byeLine = Protocol.encode(
                    Protocol.Message.HostBye
                )
                toClose.forEach { client ->
                    if (client.profile != null) {
                        client.connection.sendEncoded(byeLine)
                    }
                }
                toClose.forEach { it.connection.close() }
            }
            // Letzte Aufgabe oben läuft noch, danach Thread
            // stoppen (v0.18.7, keine Thread-Leichen in CI).
            broadcastExecutor.shutdown()
        } else {
            toClose.forEach { it.connection.close() }
        }
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            // egal
        }
    }

    // ---------- Verbindung annehmen / Client-Threads ----------

    private fun acceptLoop() {
        val server = try {
            ServerSocket(port).apply { reuseAddress = true }
        } catch (e: Exception) {
            synchronized(lock) {
                state = state.copy(
                    phase = NetPhase.ERROR,
                    message = "Port $port ist belegt. Läuft Wuselfang schon als Host?"
                )
            }
            return
        }
        serverSocket = server
        while (running) {
            val socket: Socket = try {
                server.accept()
            } catch (e: Exception) {
                break
            }
            socket.tcpNoDelay = true
            // Audit v0.14.0: Verbindungen ohne Hello dürfen
            // nicht unbegrenzt Threads/Speicher belegen.
            val tooMany = synchronized(lock) {
                clients.size >= MAX_CONNECTIONS
            }
            if (tooMany) {
                try { socket.close() } catch (e: Exception) {
                    // egal
                }
                continue
            }
            val connection = LineConnection(socket)
            val id = synchronized(lock) { nextClientId++ }
            val client = ClientConn(id, connection)
            synchronized(lock) { clients[id] = client }
            daemonThread("wuselfang-client-$id") { clientLoop(client) }
        }
    }

    private fun clientLoop(client: ClientConn) {
        var greeted = false
        while (running) {
            val line = client.connection.readLine() ?: break
            val message = Protocol.decode(line) ?: continue
            when (message) {
                is Protocol.Message.Hello -> {
                    if (greeted) continue
                    greeted = true
                    val joined = onClientHello(client, message)
                    if (!joined) break
                }

                is Protocol.Message.Input -> {
                    val safeX = if (message.x.isFinite()) message.x.coerceIn(-1.0, 1.0) else 0.0
                    val safeY = if (message.y.isFinite()) message.y.coerceIn(-1.0, 1.0) else 0.0
                    client.input = PlayerInput(
                        move = Vec2(safeX, safeY).clamped(1.0),
                        dash = false
                    )
                    client.lastInputAtNanos = System.nanoTime()
                    if (message.dash) client.dashPending.set(true)
                }

                is Protocol.Message.Ping -> {
                    // Sofort antworten (dieser Thread liest nur
                    // diesen Client), gemeldete Laufzeit für die
                    // Host-Anzeige merken (langsamster Client).
                    client.connection.send(
                        Protocol.Message.Pong(message.seq)
                    )
                    if (message.lastRttMs >= 0) {
                        client.pingMs = message.lastRttMs
                        client.pingAtNanos = System.nanoTime()
                        synchronized(lock) { refreshPingLocked() }
                    }
                }

                Protocol.Message.Bye -> break
                else -> Unit
            }
        }
        onClientGone(client)
    }

    /** Rückgabe false = Verbindung ablehnen/schließen. */
    private fun onClientHello(client: ClientConn, hello: Protocol.Message.Hello): Boolean {
        synchronized(lock) {
            val humans = 1 + clients.values.count { it.profile != null }
            // Audit v0.14.0: Auch Bots zählen zum Limit –
            // Späteinsteiger durften die Runde sonst über
            // 12 Teilnehmer aufblähen (2 Menschen + 8 Bots
            // + weitere Menschen).
            val totalInRound = game?.players?.size ?: 0
            if (humans >= MAX_PLAYERS ||
                (state.phase == NetPhase.RUNNING &&
                    totalInRound >= MAX_PLAYERS)
            ) {
                client.connection.send(
                    Protocol.Message.Error("Das Spiel ist schon voll (12 Spieler).")
                )
                return false
            }
            client.profile = PlayerProfile(
                name = NameHygiene.clean(hello.name),
                figure = hello.figure,
                catchEffect = hello.catchEffect,
                personality = hello.personality,
                cheats = hello.cheats
            )
            identityById[client.id] = Protocol.NetPlayer(
                id = client.id,
                name = displayName(client.profile!!),
                figure = hello.figure,
                isBot = false,
                isHost = false,
                catchEffect = hello.catchEffect,
                personality = hello.personality,
                cheats = hello.cheats
            )
            client.connection.send(
                Protocol.Message.Welcome(client.id, state.roomCode)
            )

            val currentGame = game
            if (state.phase == NetPhase.RUNNING && currentGame != null) {
                // Späteinsteiger: Spawn am Rand, Immunität, Median-Punkte.
                val player = PlayerState(
                    client.id, displayName(client.profile!!), hello.figure,
                    isBot = false, catchEffect = hello.catchEffect,
                    personality = hello.personality,
                    cheats = hello.cheats
                )
                currentGame.addPlayerLate(player, random)
                // Party-Späteeinsteiger: Median-Gesamtpunkte.
                party?.ensurePlayer(client.id)
                state = state.copy(
                    players = currentGame.players.map { it.toNetPlayer() },
                    message = "${player.name} ist dazugekommen! 👋"
                )
                broadcastLocked(
                    lobbyMessage()
                )
                client.connection.send(
                    Protocol.Message.Start(
                        state.roundSeconds, currentGame.fieldRadius,
                        state.roundMode,
                        partyRound = state.partyRound,
                        selectedMode = state.mode,
                        countdownSeconds = countdownRemaining,
                        modifiers = currentGame.modifiers,
                        baseFieldRadius = currentGame.baseFieldRadius,
                        safeIsland = currentGame.safeIsland,
                        obstacles = currentGame.obstacles,
                        arenaForm = currentGame.arenaForm,
                        startRolePlayerId =
                            state.startRolePlayerId
                    )
                )
                client.connection.send(Protocol.Message.Snap(snapshotOf(currentGame)))
            } else if (state.phase == NetPhase.ENDED) {
                // Dazukommen nach Rundenende: Ergebnisliste stehen lassen,
                // neuer Spieler ist ab der nächsten Runde dabei.
                state = state.copy(
                    players = state.players + Protocol.NetPlayer(
                        id = client.id,
                        name = displayName(client.profile!!),
                        figure = hello.figure,
                        isBot = false,
                        isHost = false,
                        catchEffect = hello.catchEffect,
                        personality = hello.personality,
                        cheats = hello.cheats
                    ),
                    message = "${displayName(client.profile!!)} ist dazugekommen! 👋"
                )
                broadcastLocked(
                    lobbyMessage()
                )
                party?.ensurePlayer(client.id)
                client.connection.send(
                    Protocol.Message.End(
                        state.ranking, state.endReason, state.roundMode,
                        state.totalRanking, state.partyRound, state.nextMode
                    )
                )
            } else {
                state = state.copy(players = lobbyPlayersLocked(), message = null)
                broadcastLocked(
                    lobbyMessage()
                )
            }
            return true
        }
    }

    private fun onClientGone(client: ClientConn) {
        client.connection.close()
        synchronized(lock) {
            val wasKnown = clients.remove(client.id) != null
            if (!wasKnown) return
            // Aus der Party-Gesamtrangliste fallen.
            party?.removePlayer(client.id)
            if (state.startRolePlayerId == client.id) {
                state = state.copy(startRolePlayerId = null)
            }
            val name = client.profile?.name
            val currentGame = game
            if (state.phase == NetPhase.RUNNING && currentGame != null) {
                // Figur verschwindet, Fänger-Rolle wird ggf. neu vergeben.
                currentGame.removePlayer(client.id, random)
                state = state.copy(
                    players = currentGame.players.map { it.toNetPlayer() },
                    message = if (name != null) "$name ist gegangen. 👋" else state.message
                )
                broadcastLocked(
                    lobbyMessage()
                )
            } else if (state.phase == NetPhase.ENDED) {
                // Ergebnisliste (inkl. Bots) stehen lassen, nur den
                // gegangenen Spieler herausnehmen.
                state = state.copy(players = state.players.filter { it.id != client.id })
                broadcastLocked(
                    lobbyMessage()
                )
            } else if (state.phase == NetPhase.LOBBY) {
                state = state.copy(players = lobbyPlayersLocked())
                broadcastLocked(
                    lobbyMessage()
                )
            }
            refreshPingLocked()
        }
    }

    // ---------- Spielschleife (Host simuliert) ----------

    private fun gameLoop() {
        var lastNanos = System.nanoTime()
        var accumulator = 0.0
        var sinceSnapshot = 0.0
        while (running) {
            Thread.sleep(8)
            val now = System.nanoTime()
            var frameDt = (now - lastNanos) / 1_000_000_000.0
            lastNanos = now
            if (frameDt > 0.25) frameDt = 0.25

            synchronized(lock) {
                // Ping-Anzeige veralten lassen, wenn Clients
                // still werden (sonst bliebe Grün stehen).
                if (state.pingMs != null) refreshPingLocked()
                val currentGame = game
                if (state.phase != NetPhase.RUNNING || currentGame == null) {
                    accumulator = 0.0
                    return@synchronized
                }
                if (countdownRemaining > 0.0) {
                    // Countdown läuft: Arena steht, Simulation startet
                    // erst bei 0. Snapshots trotzdem senden, damit
                    // alte Clients die stehende Arena sehen.
                    countdownRemaining =
                        (countdownRemaining - frameDt).coerceAtLeast(0.0)
                    state = state.copy(
                        countdownSeconds = countdownRemaining,
                        snapshot = snapshotOf(currentGame)
                    )
                    sinceSnapshot += frameDt
                    if (sinceSnapshot >= SNAPSHOT_INTERVAL_SECONDS) {
                        sinceSnapshot = 0.0
                        broadcastLocked(
                            Protocol.Message.Snap(snapshotOf(currentGame))
                        )
                    }
                    accumulator = 0.0
                    return@synchronized
                }
                accumulator += frameDt
                sinceSnapshot += frameDt
                val stepDt = 1.0 / 30.0
                while (accumulator >= stepDt) {
                    accumulator -= stepDt
                    stepOnce(currentGame, stepDt)
                    if (currentGame.phase == GamePhase.FINISHED) break
                }
                if (currentGame.phase == GamePhase.FINISHED) {
                    finishRoundLocked(currentGame)
                } else if (sinceSnapshot >= SNAPSHOT_INTERVAL_SECONDS) {
                    sinceSnapshot = 0.0
                    val snapshot = snapshotOf(currentGame)
                    state = state.copy(snapshot = snapshot)
                    broadcastLocked(Protocol.Message.Snap(snapshot))
                }
            }
        }
    }

    private fun stepOnce(currentGame: Game, dt: Double) {
        val inputs = HashMap(botController.inputsFor(currentGame, dt))
        inputs[HOST_ID] = PlayerInput(
            move = localMove,
            dash = localDash.getAndSet(false)
        )
        clients.values.forEach { client ->
            if (client.profile != null) {
                // Audit v0.14.0: Eingabe verfällt nach 1,5 s
                // ohne neue Nachricht – sonst läuft die
                // Figur bei eingefrorenem Client ewig weiter.
                val fresh = System.nanoTime() -
                    client.lastInputAtNanos < INPUT_EXPIRY_NANOS
                inputs[client.id] = PlayerInput(
                    move = if (fresh) {
                        client.input.move
                    } else {
                        Vec2.ZERO
                    },
                    dash = fresh &&
                        client.dashPending.getAndSet(false)
                )
                if (!fresh) client.dashPending.set(false)
            }
        }
        currentGame.step(dt, inputs)
        currentGame.drainEvents().forEach { event ->
            when (event) {
                is GameEvent.Caught -> {
                    broadcastLocked(
                        Protocol.Message.Caught(
                            event.catcherId, event.caughtId,
                            frozen = event.frozen
                        )
                    )
                    state = state.copy(
                        catchCounter = if (
                            event.catcherId == HOST_ID || event.caughtId == HOST_ID
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.catcherId,
                            targetId = event.caughtId,
                            freed = false,
                            kind = if (event.frozen) {
                                NetEffectKind.FROZEN
                            } else {
                                NetEffectKind.CAUGHT
                            }
                        )
                    )
                }

                is GameEvent.Freed -> {
                    broadcastLocked(
                        Protocol.Message.Freed(event.rescuerId, event.freedId)
                    )
                    state = state.copy(
                        catchCounter = if (
                            event.rescuerId == HOST_ID || event.freedId == HOST_ID
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.rescuerId,
                            targetId = event.freedId,
                            freed = true,
                            kind = NetEffectKind.FREED
                        )
                    )
                }

                is GameEvent.CrownStolen -> {
                    broadcastLocked(
                        Protocol.Message.CrownStolen(event.thiefId, event.victimId)
                    )
                    state = state.copy(
                        catchCounter = if (
                            event.thiefId == HOST_ID || event.victimId == HOST_ID
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.thiefId,
                            targetId = event.victimId,
                            freed = false,
                            kind = NetEffectKind.CROWN
                        )
                    )
                }

                is GameEvent.BombPassed -> {
                    broadcastLocked(
                        Protocol.Message.BombPassed(event.fromId, event.toId)
                    )
                    state = state.copy(
                        catchCounter = if (
                            event.fromId == HOST_ID || event.toId == HOST_ID
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.fromId,
                            targetId = event.toId,
                            freed = false,
                            kind = NetEffectKind.BOMB_PASS
                        )
                    )
                }

                is GameEvent.BombExploded -> {
                    broadcastLocked(
                        Protocol.Message.BombExploded(event.playerId)
                    )
                    state = state.copy(
                        catchCounter = if (event.playerId == HOST_ID) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.playerId,
                            targetId = event.playerId,
                            freed = false,
                            // Explosion immer als 💣-Signatur.
                            effectOverrideIndex = BOMB_EFFECT_INDEX,
                            kind = NetEffectKind.BOOM
                        )
                    )
                }

                is GameEvent.PowerUpCollected -> {
                    broadcastLocked(
                        Protocol.Message.PowerUpCollected(
                            event.playerId, event.kind
                        )
                    )
                    state = state.copy(
                        catchCounter = if (event.playerId == HOST_ID) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.playerId,
                            targetId = event.playerId,
                            freed = false,
                            kind = NetEffectKind.POWERUP,
                            powerUpKind = event.kind
                        )
                    )
                }

                is GameEvent.ShieldBlocked -> {
                    broadcastLocked(
                        Protocol.Message.ShieldBlocked(
                            event.attackerId, event.victimId
                        )
                    )
                    state = state.copy(
                        catchCounter = if (
                            event.attackerId == HOST_ID ||
                            event.victimId == HOST_ID
                        ) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.attackerId,
                            targetId = event.victimId,
                            freed = false,
                            kind = NetEffectKind.SHIELD
                        )
                    )
                }

                is GameEvent.SnackEaten -> {
                    broadcastLocked(
                        Protocol.Message.SnackEaten(
                            event.playerId, event.kind, event.points
                        )
                    )
                    state = state.copy(
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.playerId,
                            targetId = event.playerId,
                            freed = false,
                            kind = NetEffectKind.SNACK,
                            snackKind = event.kind,
                            points = event.points
                        )
                    )
                }

                is GameEvent.TreatPickedUp -> {
                    broadcastLocked(
                        Protocol.Message.TreatPickedUp(
                            event.playerId, event.kind,
                            event.points, event.stolen
                        )
                    )
                    state = state.copy(
                        catchCounter = if (event.playerId == HOST_ID) {
                            state.catchCounter + 1
                        } else {
                            state.catchCounter
                        },
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.playerId,
                            targetId = event.playerId,
                            freed = false,
                            kind = NetEffectKind.TREAT,
                            snackKind = event.kind,
                            points = event.points,
                            stolen = event.stolen
                        )
                    )
                }

                is GameEvent.TreatDropped -> {
                    broadcastLocked(
                        Protocol.Message.TreatDropped(
                            event.playerId, event.kind
                        )
                    )
                    state = state.copy(
                        lastEffect = NetEffectEvent(
                            counter = (state.lastEffect?.counter ?: 0) + 1,
                            actorId = event.playerId,
                            targetId = event.playerId,
                            freed = false,
                            kind = NetEffectKind.TREAT_DROP,
                            snackKind = event.kind
                        )
                    )
                }

                GameEvent.RoundOver -> Unit
            }
        }
    }

    private fun finishRoundLocked(currentGame: Game) {
        // Identität einfrieren (v0.13.0): Wer nach
        // Rundenende geht, bleibt mit Name/Figur auf dem
        // Podium – kein Standardname mehr.
        val ranking = currentGame.ranking().map {
            Protocol.RankEntry(
                        it.id, it.score, it.crownSeconds, it.crownSteals,
                        it.catches, it.frees, it.bombPasses,
                        it.bombExplosions, it.dashes,
                        it.snacksEaten, it.snackPoints,
                        it.treatsCollected, it.treatsStolen,
                        name = it.name,
                        figure = it.figure,
                        isBot = it.isBot,
                        freezes = it.freezes
                    )
        }
        val snapshot = snapshotOf(currentGame)
        val reason = currentGame.endReason ?: EndReason.TIME_UP
        // Party-Mix: Punkte kumulieren, nächsten Modus ankündigen.
        var totalRanking = emptyList<Protocol.RankEntry>()
        var nextMode: GameModeType? = null
        party?.let { session ->
            nextMode = session.recordRound(
                currentGame.players.associate { it.id to it.score }
            )
            val byId = currentGame.players.associateBy { it.id }
            totalRanking = session.totalRanking().map { (id, total) ->
                val player = byId[id]
                // Identität auch für Spieler, die in der
                // Runde gegangen sind (Audit v0.14.0).
                val identity = identityById[id]
                Protocol.RankEntry(
                    id, total,
                    name = player?.name ?: identity?.name,
                    figure = player?.figure ?: identity?.figure,
                    isBot = player?.isBot
                        ?: identity?.isBot ?: false
                )
            }
        }
        state = state.copy(
            phase = NetPhase.ENDED,
            snapshot = snapshot,
            ranking = ranking,
            endReason = reason,
            totalRanking = totalRanking,
            nextMode = nextMode,
            players = currentGame.players.map { it.toNetPlayer() }
        )
        broadcastLocked(Protocol.Message.Snap(snapshot))
        broadcastLocked(
            Protocol.Message.End(
                ranking, reason, state.roundMode,
                totalRanking, state.partyRound, nextMode
            )
        )
    }

    // ---------- Helfer ----------

    private fun hostNetPlayer(): Protocol.NetPlayer = Protocol.NetPlayer(
        id = HOST_ID,
        name = displayName(profile),
        figure = profile.figure,
        isBot = false,
        isHost = true,
        catchEffect = profile.catchEffect,
        personality = profile.personality,
        cheats = profile.cheats
    )

    private fun lobbyPlayersLocked(): List<Protocol.NetPlayer> {
        val result = mutableListOf(hostNetPlayer())
        clients.values.forEach { client ->
            val clientProfile = client.profile ?: return@forEach
            result += Protocol.NetPlayer(
                id = client.id,
                name = displayName(clientProfile),
                figure = clientProfile.figure,
                isBot = false,
                isHost = false,
                catchEffect = clientProfile.catchEffect,
                personality = clientProfile.personality,
                cheats = clientProfile.cheats
            )
        }
        return result
    }

    private fun PlayerState.toNetPlayer(): Protocol.NetPlayer = Protocol.NetPlayer(
        id = id,
        name = name,
        figure = figure,
        isBot = isBot,
        isHost = id == HOST_ID,
        catchEffect = catchEffect,
        personality = personality,
        cheats = cheats,
        lastPlaceCheat = lastPlaceCheat
    )

    private fun snapshotOf(currentGame: Game): Protocol.Snapshot = Protocol.Snapshot(
        time = currentGame.time,
        timeLeft = currentGame.timeLeft,
        fieldRadius = currentGame.fieldRadius,
        players = currentGame.players.map { player ->
            Protocol.SnapPlayer(
                id = player.id,
                x = player.pos.x,
                y = player.pos.y,
                vx = player.vel.x,
                vy = player.vel.y,
                role = player.role,
                score = player.score,
                immune = player.isImmune(currentGame.time),
                slowed = player.isSlowed(currentGame.time),
                dashReadyIn = (player.dashReadyAt - currentGame.time).coerceAtLeast(0.0),
                bombUrgency = if (player.role ==
                    com.github.shaeusler15.wuselfang.core.Role.BOMB
                ) {
                    currentGame.bombUrgency
                } else {
                    0.0
                },
                islandProtected = player.islandProtected,
                islandProtectionLeft =
                    player.islandProtectionLeft(currentGame.time),
                islandCooldownLeft =
                    player.islandCooldownLeft(currentGame.time),
                turboLeft = player.turboLeft(currentGame.time),
                doublePointsLeft =
                    player.doublePointsLeft(currentGame.time),
                hasShield = player.hasShield,
                carriedTreat = player.carriedTreat,
                cheats = currentGame.activeCheats(player),
                lastPlaceCheat = if (currentGame.cheatsEnabled) {
                    player.lastPlaceCheat
                } else {
                    null
                }
            )
        },
        modifiers = currentGame.modifiers,
        baseFieldRadius = currentGame.baseFieldRadius,
        safeIsland = currentGame.safeIsland,
        obstacles = currentGame.obstacles,
        powerUp = currentGame.powerUp?.let { star ->
            Protocol.PowerUpSnapshot(
                pos = star.pos,
                kind = star.kind,
                remainingSeconds =
                    star.remainingSeconds(currentGame.time)
            )
        },
        snacks = currentGame.snacks.map { snack ->
            Protocol.SnackSnapshot(
                id = snack.id,
                pos = snack.pos,
                kind = snack.kind,
                remainingSeconds =
                    snack.remainingSeconds(currentGame.time),
                dropped = snack.dropped
            )
        },
        trails = if (currentGame.cheatsEnabled) {
            currentGame.players.associate {
                it.id to it.trailTracker.trail
            }.filterValues { it.size >= 2 }
        } else {
            emptyMap()
        },
        cheatsEnabled = currentGame.cheatsEnabled,
        arenaForm = currentGame.arenaForm
    )

    private fun lobbyMessage(): Protocol.Message.Lobby =
        Protocol.Message.Lobby(
            state.roundSeconds, state.botCount, state.players,
            state.botSkill, state.mode,
            partyRound = state.partyRound,
            roundMode = state.roundMode,
            modifiers = state.modifiers,
            cheatsEnabled = state.cheatsEnabled,
            arenaForm = state.arenaForm,
            startRolePlayerId = state.startRolePlayerId
        )

    /**
     * Host-Ping-Anzeige aus den Client-Meldungen (v0.18.4):
     * langsamster Client mit frischer Meldung (< STALE_MS),
     * sonst null. Muss unter [lock] laufen.
     */
    private fun refreshPingLocked() {
        val now = System.nanoTime()
        val fresh = clients.values
            .filter { client ->
                client.profile != null && client.pingMs >= 0 &&
                    client.pingAtNanos != 0L &&
                    (now - client.pingAtNanos) / 1_000_000L <=
                    PingLogic.STALE_MS
            }
            .map { it.pingMs }
        val worst = PingLogic.worstOf(fresh)
        if (worst != state.pingMs) {
            state = state.copy(
                pingMs = worst,
                pingAtNanos = if (worst == null) 0L else now
            )
        } else if (worst != null) {
            state = state.copy(pingAtNanos = now)
        }
    }

    private fun broadcastLobby() {
        synchronized(lock) {
            if (state.phase == NetPhase.LOBBY || state.phase == NetPhase.ENDED) {
                broadcastLocked(
                    lobbyMessage()
                )
            }
        }
    }

    /**
     * Broadcast einreihen (v0.15.0): Nie auf dem aufrufenden
     * Thread senden – Lobby-Setter laufen auf dem UI-Thread,
     * Socket-Schreiben dort ist auf Android verboten und
     * kappte die Client-Verbindung (Reconnect-Screen bei
     * Wartenden). Snapshots dürfen bei Rückstau ausfallen,
     * Lobby-/Start-Nachrichten nie.
     */
    private fun broadcastLocked(message: Protocol.Message) {
        if (message is Protocol.Message.Snap &&
            pendingBroadcasts.get() > 12
        ) {
            return
        }
        if (broadcastExecutor.isShutdown) return
        // Einmal kodieren statt pro Client (v0.12.3).
        val line = Protocol.encode(message)
        pendingBroadcasts.incrementAndGet()
        broadcastExecutor.execute {
            try {
                val dead = synchronized(lock) {
                    clients.values.filter { client ->
                        client.profile != null &&
                            !client.connection.sendEncoded(line)
                    }.map { it.id }
                }
                // Aufräumen übernimmt der Client-Thread beim
                // Lesen; hier nur schließen, damit er aufwacht.
                synchronized(lock) {
                    dead.forEach { id ->
                        clients[id]?.connection?.close()
                    }
                }
            } finally {
                pendingBroadcasts.decrementAndGet()
            }
        }
    }

    private fun displayName(playerProfile: PlayerProfile): String =
        NameHygiene.clean(playerProfile.name)

    companion object {
        /** Effekt-Index der 💣-Signatur (Explosion). */
        const val BOMB_EFFECT_INDEX = 11
        /** Snapshot-Takt = Simulationstakt (30 Hz, v0.12.3). */
        const val SNAPSHOT_INTERVAL_SECONDS = 1.0 / 30.0
        const val HOST_ID = 0
        const val BOT_ID_BASE = 1000
        const val MAX_PLAYERS = 12
        /** Verbindungen inkl. noch ohne Hello. */
        const val MAX_CONNECTIONS = 24
        /** Eingabe-Verfall ohne neue Nachricht: 1,5 s. */
        const val INPUT_EXPIRY_NANOS = 1_500_000_000L
    }
}
