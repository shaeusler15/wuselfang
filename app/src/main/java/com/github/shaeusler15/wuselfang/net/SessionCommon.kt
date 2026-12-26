package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.PowerUpKind
import com.github.shaeusler15.wuselfang.core.SnackKind

import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.Socket

/** Phase einer LAN-Sitzung (Host wie Client). */
enum class NetPhase {
    CONNECTING,
    LOBBY,
    RUNNING,
    ENDED,
    DISCONNECTED,
    ERROR,
    CLOSED
}

/** Art eines Netz-Ereignisses (für Animation, Sound, Haptik). */
enum class NetEffectKind {
    CAUGHT, FROZEN, FREED, CROWN, BOMB_PASS, BOOM,
    /** Power-up eingesammelt ([NetEffectEvent.powerUpKind]). */
    POWERUP,
    /** Schutzschild hat einen Fang o. ä. abgeprallt. */
    SHIELD,
    /** Leckerei genascht ([NetEffectEvent.snackKind]). */
    SNACK,
    /** Besonderes Item aufgehoben. */
    TREAT,
    /** Besonderes Item verloren. */
    TREAT_DROP
}

/**
 * Fang-/Befreiungs-Ereignis für die UI (Emoji-Animation + Haptik).
 * [counter] zählt hoch, damit die UI jedes Ereignis genau einmal
 * abspielt; der Effekt selbst kommt aus den Spielerdaten des
 * [actorId] (Fänger bzw. Befreier), Position vom [targetId].
 */
data class NetEffectEvent(
    val counter: Int,
    val actorId: Int,
    val targetId: Int,
    val freed: Boolean,
    /**
     * Fester Effekt statt des Spieler-Effekts (Bomben-Explosion
     * ist immer die 💣-Signatur, Index 11).
     */
    val effectOverrideIndex: Int? = null,
    /** Was passiert ist (Sound/Haptik-Auswahl in der UI). */
    val kind: NetEffectKind = NetEffectKind.CAUGHT,
    /** Bei POWERUP: welche Art eingesammelt wurde, sonst null. */
    val powerUpKind: PowerUpKind? = null,
    /** Bei SNACK/TREAT/TREAT_DROP: welche Leckerei, sonst null. */
    val snackKind: SnackKind? = null,
    /** Punkte des Ereignisses (Popup), 0 = keine. */
    val points: Double = 0.0,
    /** Bei TREAT: gefallenes Item geklaut. */
    val stolen: Boolean = false
)

/**
 * Eine TCP-Verbindung mit zeilenbasiertem Protokoll.
 * Senden ist thread-sicher; Lesen macht der jeweilige Besitzer-Thread.
 */
class LineConnection(private val socket: Socket) {

    companion object {
        /** Maximale Zeilenlänge im Protokoll (Zeichen). */
        const val MAX_LINE_CHARS = 65_536
    }
    private val reader = BufferedReader(
        InputStreamReader(socket.getInputStream(), Charsets.UTF_8)
    )
    private val writer = BufferedWriter(
        OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8)
    )
    private val writeLock = Any()

    fun setReadTimeoutMs(ms: Int) { socket.soTimeout = ms }

    @Volatile
    var open: Boolean = true
        private set

    /**
     * Nächste Zeile oder null, wenn die Verbindung zu ist.
     * Blockiert. Audit v0.14.0: Zeilenlänge begrenzt –
     * ein kaputter/fremder LAN-Teilnehmer konnte sonst mit
     * einer endlosen Zeile den Speicher füllen. Echte
     * Nachrichten (Snapshot/Rangliste) sind wenige KB.
     */
    fun readLine(): String? {
        return try {
            val builder = StringBuilder()
            while (true) {
                val ch = reader.read()
                if (ch < 0) {
                    return if (builder.isEmpty()) {
                        null
                    } else {
                        builder.toString()
                    }
                }
                if (ch == '\n'.code) {
                    return builder.toString().trimEnd('\r')
                }
                builder.append(ch.toChar())
                if (builder.length > MAX_LINE_CHARS) {
                    close()
                    return null
                }
            }
            @Suppress("UNREACHABLE_CODE")
            null
        } catch (e: Exception) {
            null
        }
    }

    fun send(message: Protocol.Message): Boolean =
        sendEncoded(Protocol.encode(message))

    /**
     * Fertig kodierte Zeile senden (v0.12.3): Broadcasts
     * kodieren einmal statt pro Client – bei 30 Snapshots/s
     * und mehreren Handys spart das spürbar CPU auf dem Host.
     */
    fun sendEncoded(line: String): Boolean {
        if (!open) return false
        return try {
            synchronized(writeLock) {
                writer.write(line)
                writer.write("\n")
                writer.flush()
            }
            true
        } catch (e: Exception) {
            open = false
            false
        }
    }

    fun close() {
        open = false
        try {
            socket.close()
        } catch (e: Exception) {
            // schon zu – egal
        }
    }
}

internal fun daemonThread(name: String, block: () -> Unit): Thread =
    Thread(block, name).apply {
        isDaemon = true
        start()
    }
