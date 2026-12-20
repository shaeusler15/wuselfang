package com.github.shaeusler15.wuselfang.net

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.shaeusler15.wuselfang.core.BotSkill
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
        val snapshot: Protocol.Snapshot? = null,
        /** Ankunftszeit des letzten Snapshots (System.nanoTime). */
        val snapshotAtNanos: Long = 0L,
        val ranking: List<Protocol.RankEntry> = emptyList(),
        val message: String? = null,
        val catchCounter: Int = 0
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

    fun connect(hostIp: String, port: Int = Protocol.PORT) {
        daemonThread("wuselfang-client-connect") {
            val socket = Socket()
            try {
                socket.tcpNoDelay = true
                socket.connect(InetSocketAddress(hostIp, port), 5000)
            } catch (e: Exception) {
                state = state.copy(
                    phase = NetPhase.ERROR,
                    message = "Keine Verbindung zu $hostIp. Gleiches WLAN? " +
                        "Ist das Spiel beim Host noch offen?"
                )
                return@daemonThread
            }
            val conn = LineConnection(socket)
            connection = conn
            conn.send(
                Protocol.Message.Hello(
                    name = profile.name.ifBlank { "Wusel" },
                    figure = profile.figure
                )
            )
            readLoop(conn)
        }
    }

    /** Eingabe an den Host (wird von der UI ~20×/s aufgerufen). */
    fun sendInput(move: Vec2) {
        lastMove = move
        connection?.send(
            Protocol.Message.Input(move.x, move.y, dashPending.getAndSet(false))
        )
    }

    fun requestDash() {
        dashPending.set(true)
        // Sofort senden, damit der Dash nicht auf den nächsten Takt wartet.
        connection?.send(
            Protocol.Message.Input(lastMove.x, lastMove.y, dash = true)
        )
        dashPending.set(false)
    }

    fun leave() {
        leavingVoluntarily = true
        connection?.send(Protocol.Message.Bye)
        connection?.close()
        state = state.copy(phase = NetPhase.CLOSED)
    }

    private fun readLoop(conn: LineConnection) {
        var hostEnded = false
        while (true) {
            val line = conn.readLine() ?: break
            val message = Protocol.decode(line) ?: continue
            when (message) {
                is Protocol.Message.Welcome -> {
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
                        botSkill = message.botSkill
                    )
                }

                is Protocol.Message.Start -> {
                    state = state.copy(
                        phase = NetPhase.RUNNING,
                        roundSeconds = message.roundSeconds,
                        ranking = emptyList(),
                        message = null
                    )
                }

                is Protocol.Message.Snap -> {
                    state = state.copy(
                        snapshot = message.snapshot,
                        snapshotAtNanos = System.nanoTime()
                    )
                }

                is Protocol.Message.Caught -> {
                    if (message.catcherId == state.ownId ||
                        message.caughtId == state.ownId
                    ) {
                        state = state.copy(catchCounter = state.catchCounter + 1)
                    }
                }

                is Protocol.Message.End -> {
                    state = state.copy(
                        phase = NetPhase.ENDED,
                        ranking = message.ranking
                    )
                }

                Protocol.Message.ToLobby -> {
                    state = state.copy(
                        phase = NetPhase.LOBBY,
                        snapshot = null,
                        ranking = emptyList()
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

                else -> Unit
            }
            if (hostEnded) break
        }
        conn.close()
        if (!leavingVoluntarily && !hostEnded &&
            state.phase != NetPhase.ERROR
        ) {
            state = state.copy(
                phase = NetPhase.DISCONNECTED,
                message = "Verbindung zum Host verloren. Ist das WLAN noch da?"
            )
        }
    }
}
