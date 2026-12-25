package com.github.shaeusler15.wuselfang.net

import android.content.Context
import android.net.wifi.WifiManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.shaeusler15.wuselfang.core.PresencePacket
import com.github.shaeusler15.wuselfang.core.PresencePeer
import com.github.shaeusler15.wuselfang.core.PresenceProtocol
import com.github.shaeusler15.wuselfang.core.PresenceRegistry
import com.github.shaeusler15.wuselfang.core.PresenceSelf
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.SocketTimeoutException
import java.security.SecureRandom

/**
 * Online-Wusel im gleichen WLAN (v0.16.0): Ruft alle ~4 s
 * per UDP-Broadcast „Ich bin da!“ (Name, Wusel, Version,
 * Status) und hört auf die Rufe der anderen. Kein Server,
 * kein Konto, nichts verlässt das lokale Netz.
 *
 * Alles Netzwerk läuft auf einem eigenen Thread – nie auf
 * dem Main-Thread (Android verbietet das, siehe LESSONS).
 * Nur im Vordergrund aktiv: Die App startet/stoppt den
 * Service mit dem Lifecycle und der Einstellung; beim
 * Stoppen geht noch ein BYE raus, damit der Wusel bei den
 * anderen sofort verschwindet statt erst nach dem Timeout.
 * MulticastLock wie bei der Discovery, weil manche Geräte
 * sonst Broadcast/Multicast im WLAN wegfiltern; wird beim
 * Stoppen immer freigegeben (Akku).
 */
class PresenceService(context: Context) {

    private val appContext = context.applicationContext

    /** Zufällige ID pro App-Start (eigenes Echo filtern). */
    val sessionId: String = PresenceProtocol.sessionIdFromBytes(
        ByteArray(12).also { SecureRandom().nextBytes(it) }
    )

    /** Andere Wusel im WLAN (für Home), stabil sortiert. */
    var peers: List<PresencePeer> by mutableStateOf(emptyList())
        private set

    private val registry = PresenceRegistry(sessionId)
    private val lifecycleLock = Any()

    @Volatile
    private var running = false

    @Volatile
    private var generation = 0

    @Volatile
    private var self: PresenceSelf? = null

    @Volatile
    private var sendDueAtMs = 0L

    @Volatile
    private var socket: DatagramSocket? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var thread: Thread? = null

    /**
     * Starten (oder bei laufendem Service nur die eigene
     * Ankündigung aktualisieren). Idempotent, darf vom
     * Main-Thread kommen – Socket/Thread-Arbeit bleibt
     * trotzdem im eigenen Thread bzw. ist nur Erzeugen.
     */
    fun start(initialSelf: PresenceSelf) {
        synchronized(lifecycleLock) {
            self = initialSelf
            sendDueAtMs = 0L
            if (running) return
            // Socket wird im Presence-Thread erzeugt/gebunden:
            // Kein Netzwerk auf dem Main-Thread, auch kein Bind.
            multicastLock = acquireMulticastLock(appContext)
            running = true
            val myGeneration = ++generation
            thread = Thread(
                { runLoop(myGeneration) },
                "wuselfang-presence"
            ).apply {
                isDaemon = true
                start()
            }
        }
    }

    /**
     * Stoppen: BYE senden (auf eigenem Thread, nie Main),
     * Socket schließen, Lock freigeben, Liste leeren.
     * Idempotent.
     */
    fun stop(sendBye: Boolean = true) {
        val closingSocket: DatagramSocket?
        val closingLock: WifiManager.MulticastLock?
        val byeSelf: PresenceSelf?
        synchronized(lifecycleLock) {
            if (!running) {
                peers = emptyList()
                return
            }
            running = false
            generation++
            closingSocket = socket
            closingLock = multicastLock
            byeSelf = self
            socket = null
            multicastLock = null
            thread = null
        }
        synchronized(registry) { registry.clear() }
        peers = emptyList()
        Thread({
            try {
                if (sendBye && closingSocket != null &&
                    byeSelf != null
                ) {
                    sendBroadcast(
                        closingSocket,
                        PresenceProtocol.encodeBye(
                            sessionId, byeSelf
                        )
                    )
                }
            } catch (e: Exception) {
                // BYE ist Höflichkeit, Timeout räumt sonst auf.
            } finally {
                try {
                    closingSocket?.close()
                } catch (e: Exception) {
                    // egal
                }
                releaseMulticastLock(closingLock)
            }
        }, "wuselfang-presence-bye").apply {
            isDaemon = true
            start()
        }
    }

    private fun runLoop(myGeneration: Int) {
        val activeSocket = try {
            DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                soTimeout = RECEIVE_TIMEOUT_MS
                bind(InetSocketAddress(PresenceProtocol.PORT))
            }
        } catch (e: Exception) {
            // Port belegt/kein Netz: still ohne Online-Wusel
            // weiter, Spielen geht wie bisher.
            synchronized(lifecycleLock) {
                if (generation == myGeneration) {
                    running = false
                    releaseMulticastLock(multicastLock)
                    multicastLock = null
                    thread = null
                }
            }
            return
        }
        synchronized(lifecycleLock) {
            if (!running || generation != myGeneration) {
                // Schon wieder gestoppt, bevor der Socket da
                // war: gleich wieder schließen.
                try {
                    activeSocket.close()
                } catch (e: Exception) {
                    // egal
                }
                return
            }
            socket = activeSocket
        }
        val buffer = ByteArray(PresenceProtocol.MAX_PACKET_BYTES)
        var nextSendAt = 0L
        while (running && generation == myGeneration) {
            val now = System.currentTimeMillis()
            // Senden fällig? (Start/Änderung: sofort, sonst
            // alle ~4 s mit Jitter – Akku-schonend.)
            if (now >= nextSendAt || sendDueAtMs == 0L) {
                val currentSelf = self
                if (currentSelf != null) {
                    try {
                        sendBroadcast(
                            activeSocket,
                            PresenceProtocol.encodeHello(
                                sessionId, currentSelf
                            )
                        )
                    } catch (e: Exception) {
                        // Kein WLAN/Hotspot-Wechsel: nächster
                        // Versuch nach dem Intervall.
                    }
                }
                nextSendAt = now +
                    PresenceProtocol.sendIntervalMs(sessionId)
                sendDueAtMs = nextSendAt
            }
            // Empfangen (blockiert max. RECEIVE_TIMEOUT_MS).
            try {
                val packet = DatagramPacket(buffer, buffer.size)
                activeSocket.receive(packet)
                // Nach Stop kein Geister-Wusel mehr eintragen.
                if (!running || generation != myGeneration) break
                val decoded: PresencePacket? =
                    PresenceProtocol.decode(
                        bytes = packet.data,
                        length = packet.length,
                        ownSessionId = sessionId,
                        nowMs = System.currentTimeMillis(),
                        sourceAddress =
                            packet.address?.hostAddress
                    )
                if (decoded != null) {
                    synchronized(registry) {
                        registry.onPacket(
                            decoded,
                            System.currentTimeMillis()
                        )
                    }
                    publish()
                }
            } catch (e: SocketTimeoutException) {
                // Normal: Schleife prüft Senden/Timeouts.
            } catch (e: Exception) {
                if (!running || generation != myGeneration) {
                    break
                }
                // Kurz Luft holen statt Fehler-Schleife.
                try {
                    Thread.sleep(250)
                } catch (ignored: InterruptedException) {
                    break
                }
            }
            // Abgelaufene Wusel sanft verschwinden lassen.
            val pruned = synchronized(registry) {
                registry.prune(System.currentTimeMillis())
            }
            if (pruned) publish()
        }
    }

    /** Liste nur bei echter Änderung in den Compose-State. */
    private fun publish() {
        val snapshot = synchronized(registry) {
            registry.snapshot(System.currentTimeMillis())
        }
        if (snapshot != peers) {
            peers = snapshot
        }
    }

    /**
     * An alle Broadcast-Adressen rufen: 255.255.255.255 plus
     * Subnetz-Broadcast jeder aktiven Schnittstelle (manche
     * Router/Hotspots lassen nur eine der beiden durch).
     * Läuft nur auf Presence-Threads.
     */
    private fun sendBroadcast(
        activeSocket: DatagramSocket,
        payload: ByteArray
    ) {
        val targets = LinkedHashSet<InetAddress>()
        try {
            targets += InetAddress.getByName("255.255.255.255")
        } catch (e: Exception) {
            // dann nur Subnetz-Adressen unten
        }
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces != null && interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback) continue
                for (address in iface.interfaceAddresses) {
                    val broadcast = address.broadcast
                    if (broadcast != null) targets += broadcast
                }
            }
        } catch (e: Exception) {
            // 255.255.255.255 reicht meist
        }
        for (target in targets) {
            try {
                activeSocket.send(
                    DatagramPacket(
                        payload, payload.size,
                        target, PresenceProtocol.PORT
                    )
                )
            } catch (e: Exception) {
                // Eine Adresse kaputt ≠ alle kaputt.
            }
        }
    }

    private companion object {
        /** Empfangs-Timeout: Schleife bleibt reaktionsfähig. */
        const val RECEIVE_TIMEOUT_MS = 400
    }
}
