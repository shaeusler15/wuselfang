package com.github.shaeusler15.wuselfang.net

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

/**
 * Eine TCP-Verbindung mit zeilenbasiertem Protokoll.
 * Senden ist thread-sicher; Lesen macht der jeweilige Besitzer-Thread.
 */
class LineConnection(private val socket: Socket) {
    private val reader = BufferedReader(
        InputStreamReader(socket.getInputStream(), Charsets.UTF_8)
    )
    private val writer = BufferedWriter(
        OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8)
    )
    private val writeLock = Any()

    @Volatile
    var open: Boolean = true
        private set

    /** Nächste Zeile oder null, wenn die Verbindung zu ist. Blockiert. */
    fun readLine(): String? = try {
        reader.readLine()
    } catch (e: Exception) {
        null
    }

    fun send(message: Protocol.Message): Boolean {
        if (!open) return false
        return try {
            synchronized(writeLock) {
                writer.write(Protocol.encode(message))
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
