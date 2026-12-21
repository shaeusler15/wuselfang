package com.github.shaeusler15.wuselfang.net

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.shaeusler15.wuselfang.core.BotController
import com.github.shaeusler15.wuselfang.core.BotSkill
import com.github.shaeusler15.wuselfang.core.EndReason
import com.github.shaeusler15.wuselfang.core.Game
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.GameEvent
import com.github.shaeusler15.wuselfang.core.GamePhase
import com.github.shaeusler15.wuselfang.core.PlayerInput
import com.github.shaeusler15.wuselfang.core.PlayerProfile
import com.github.shaeusler15.wuselfang.core.PlayerState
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
    initialMode: GameModeType = GameModeType.CLASSIC
) {

    data class State(
        val phase: NetPhase = NetPhase.LOBBY,
        val players: List<Protocol.NetPlayer> = emptyList(),
        val roundSeconds: Int = 90,
        val botCount: Int = 4,
        val botSkill: BotSkill = BotSkill.FLOTT,
        val mode: GameModeType = GameModeType.CLASSIC,
        val endReason: EndReason = EndReason.TIME_UP,
        val ip: String? = null,
        val roomCode: String = "???",
        val snapshot: Protocol.Snapshot? = null,
        val ranking: List<Protocol.RankEntry> = emptyList(),
        val message: String? = null,
        /** Zählt hoch, wenn der Host selbst gefangen wurde / gefangen hat. */
        val catchCounter: Int = 0,
        /** Letztes Fang-/Befreiungs-Ereignis (für Emoji-Effekt). */
        val lastEffect: NetEffectEvent? = null
    )

    var state: State by mutableStateOf(
        State(botSkill = initialBotSkill, mode = initialMode)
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

    private val botController = BotController(skill = initialBotSkill)
    private val random = Random.Default

    // Eingabe des Hosts selbst (aus der UI geschrieben).
    @Volatile
    private var localMove: Vec2 = Vec2.ZERO
    private val localDash = AtomicBoolean(false)

    private class ClientConn(
        val id: Int,
        val connection: LineConnection,
        @Volatile var profile: PlayerProfile? = null,
        @Volatile var input: PlayerInput = PlayerInput(),
        val dashPending: AtomicBoolean = AtomicBoolean(false)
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
            state = state.copy(botCount = count.coerceIn(0, 8))
        }
        broadcastLobby()
    }

    fun setMode(mode: GameModeType) {
        synchronized(lock) {
            state = state.copy(mode = mode)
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
                    isBot = false, catchEffect = profile.catchEffect
                )
            )
            clients.values.forEach { client ->
                val clientProfile = client.profile ?: return@forEach
                humans += PlayerState(
                    client.id, displayName(clientProfile), clientProfile.figure,
                    isBot = false, catchEffect = clientProfile.catchEffect
                )
            }
            val maxBots = (MAX_PLAYERS - humans.size).coerceAtLeast(0)
            val bots = botRoster().take(state.botCount.coerceAtMost(maxBots))
                .mapIndexed { index, botProfile ->
                    PlayerState(
                        BOT_ID_BASE + index, botProfile.name, botProfile.figure,
                        isBot = true, catchEffect = botProfile.catchEffect
                    )
                }
            val all = humans + bots
            if (all.size < 2) {
                state = state.copy(
                    message = "Mindestens 2 Teilnehmer nötig – lade jemanden ein oder stelle Bots dazu."
                )
                return
            }
            val newGame = Game(
                all, state.mode.create(), state.roundSeconds.toDouble(), random
            )
            game = newGame
            state = state.copy(
                phase = NetPhase.RUNNING,
                players = all.map { it.toNetPlayer() },
                snapshot = snapshotOf(newGame),
                ranking = emptyList(),
                message = null
            )
            broadcastLocked(lobbyMessage())
            broadcastLocked(
                Protocol.Message.Start(
                    state.roundSeconds, newGame.fieldRadius, state.mode
                )
            )
            broadcastLocked(Protocol.Message.Snap(snapshotOf(newGame)))
        }
    }

    /** Nach Rundenende zurück in die Lobby (Clients folgen). */
    fun backToLobby() {
        synchronized(lock) {
            game = null
            state = state.copy(
                phase = NetPhase.LOBBY,
                players = lobbyPlayersLocked(),
                snapshot = null,
                ranking = emptyList()
            )
            broadcastLocked(Protocol.Message.ToLobby)
            broadcastLocked(lobbyMessage())
        }
    }

    /** Host beendet alles: Clients bekommen eine klare Meldung. */
    fun close() {
        if (!running) return
        running = false
        synchronized(lock) {
            broadcastLocked(Protocol.Message.HostBye)
            clients.values.forEach { it.connection.close() }
            clients.clear()
            state = state.copy(phase = NetPhase.CLOSED)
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
                    if (message.dash) client.dashPending.set(true)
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
            if (humans >= MAX_PLAYERS) {
                client.connection.send(
                    Protocol.Message.Error("Das Spiel ist schon voll (12 Spieler).")
                )
                return false
            }
            client.profile = PlayerProfile(
                name = hello.name.ifBlank { "Wusel" }.take(16),
                figure = hello.figure,
                catchEffect = hello.catchEffect
            )
            client.connection.send(
                Protocol.Message.Welcome(client.id, state.roomCode)
            )

            val currentGame = game
            if (state.phase == NetPhase.RUNNING && currentGame != null) {
                // Späteinsteiger: Spawn am Rand, Immunität, Median-Punkte.
                val player = PlayerState(
                    client.id, displayName(client.profile!!), hello.figure,
                    isBot = false, catchEffect = hello.catchEffect
                )
                currentGame.addPlayerLate(player, random)
                state = state.copy(
                    players = currentGame.players.map { it.toNetPlayer() },
                    message = "${player.name} ist dazugekommen! 👋"
                )
                broadcastLocked(
                    lobbyMessage()
                )
                client.connection.send(
                    Protocol.Message.Start(
                        state.roundSeconds, currentGame.fieldRadius, state.mode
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
                        catchEffect = hello.catchEffect
                    ),
                    message = "${displayName(client.profile!!)} ist dazugekommen! 👋"
                )
                broadcastLocked(
                    lobbyMessage()
                )
                client.connection.send(
                    Protocol.Message.End(state.ranking, state.endReason, state.mode)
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
                val currentGame = game
                if (state.phase != NetPhase.RUNNING || currentGame == null) {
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
                } else if (sinceSnapshot >= 0.05) {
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
                inputs[client.id] = PlayerInput(
                    move = client.input.move,
                    dash = client.dashPending.getAndSet(false)
                )
            }
        }
        currentGame.step(dt, inputs)
        currentGame.drainEvents().forEach { event ->
            when (event) {
                is GameEvent.Caught -> {
                    broadcastLocked(
                        Protocol.Message.Caught(event.catcherId, event.caughtId)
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
                            freed = false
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
                            freed = true
                        )
                    )
                }

                GameEvent.RoundOver -> Unit
            }
        }
    }

    private fun finishRoundLocked(currentGame: Game) {
        val ranking = currentGame.ranking().map {
            Protocol.RankEntry(it.id, it.score)
        }
        val snapshot = snapshotOf(currentGame)
        val reason = currentGame.endReason ?: EndReason.TIME_UP
        state = state.copy(
            phase = NetPhase.ENDED,
            snapshot = snapshot,
            ranking = ranking,
            endReason = reason,
            players = currentGame.players.map { it.toNetPlayer() }
        )
        broadcastLocked(Protocol.Message.Snap(snapshot))
        broadcastLocked(Protocol.Message.End(ranking, reason, state.mode))
    }

    // ---------- Helfer ----------

    private fun hostNetPlayer(): Protocol.NetPlayer = Protocol.NetPlayer(
        id = HOST_ID,
        name = displayName(profile),
        figure = profile.figure,
        isBot = false,
        isHost = true,
        catchEffect = profile.catchEffect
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
                catchEffect = clientProfile.catchEffect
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
        catchEffect = catchEffect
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
                dashReadyIn = (player.dashReadyAt - currentGame.time).coerceAtLeast(0.0)
            )
        }
    )

    private fun lobbyMessage(): Protocol.Message.Lobby =
        Protocol.Message.Lobby(
            state.roundSeconds, state.botCount, state.players,
            state.botSkill, state.mode
        )

    private fun broadcastLobby() {
        synchronized(lock) {
            if (state.phase == NetPhase.LOBBY || state.phase == NetPhase.ENDED) {
                broadcastLocked(
                    lobbyMessage()
                )
            }
        }
    }

    /** Nur unter [lock] aufrufen. Tote Verbindungen fliegen raus. */
    private fun broadcastLocked(message: Protocol.Message) {
        val dead = mutableListOf<Int>()
        clients.values.forEach { client ->
            if (client.profile != null && !client.connection.send(message)) {
                dead += client.id
            }
        }
        // Aufräumen übernimmt der jeweilige Client-Thread beim Lesen;
        // hier nur schließen, damit er aufwacht.
        dead.forEach { id -> clients[id]?.connection?.close() }
    }

    private fun displayName(playerProfile: PlayerProfile): String =
        playerProfile.name.ifBlank { "Wusel" }.take(16)

    companion object {
        const val HOST_ID = 0
        const val BOT_ID_BASE = 1000
        const val MAX_PLAYERS = 12
    }
}
