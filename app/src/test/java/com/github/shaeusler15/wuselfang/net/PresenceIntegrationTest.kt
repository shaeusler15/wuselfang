package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.PresenceProtocol
import com.github.shaeusler15.wuselfang.core.PresenceRegistry
import com.github.shaeusler15.wuselfang.core.PresenceSelf
import com.github.shaeusler15.wuselfang.core.PresenceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketTimeoutException

/**
 * Online-Wusel (v0.16.0): Zwei „Instanzen“ über echtes UDP
 * (Loopback, ephemere Ports): A ruft HELLO, B sieht A in
 * seiner Registry; B antwortet, A sieht B; BYE entfernt
 * sofort; fremde Pakete auf demselben Port stören nicht.
 *
 * Ehrlich: Das beweist Drahtformat + Buchführung über
 * echte Sockets, aber nicht den Broadcast im echten WLAN
 * (Router/Gäste-WLAN können ihn blockieren) – das bleibt
 * manueller Test mit zwei Geräten, wie die NSD-Discovery.
 */
class PresenceIntegrationTest {

    /** Eine Instanz: Socket + Registry wie im Service. */
    private class Instance(val sessionId: String) {
        // Loopback-Familie wie in den TCP-Integrationstests:
        // Manche Testumgebungen (CI) blockieren IPv4-Loopback
        // oder liefern ::1 als Loopback – fest auf 127.*
        // zu bestehen macht den Test dort rot. IPv6 zuerst,
        // ohne IPv6 fällt das Binden auf 127.0.0.1 zurück.
        val socket: DatagramSocket = run {
            // Familie per Probe-Paket an sich selbst wählen:
            // Binden kann klappen, Senden aber vom System
            // verboten sein (Operation not permitted) – dann
            // andere Familie, sonst Test überspringen statt
            // rot (Umgebung, kein App-Fehler).
            var created: DatagramSocket? = null
            for (host in listOf("::1", "127.0.0.1")) {
                try {
                    val candidate = DatagramSocket(
                        0, InetAddress.getByName(host)
                    )
                    val probe = byteArrayOf(0)
                    candidate.send(
                        DatagramPacket(
                            probe, probe.size,
                            candidate.localAddress,
                            candidate.localPort
                        )
                    )
                    // Probe wieder aus dem Puffer holen,
                    // sonst zählt sie als erstes Paket.
                    candidate.soTimeout = 1_000
                    candidate.receive(
                        DatagramPacket(ByteArray(16), 16)
                    )
                    created = candidate
                    break
                } catch (e: Exception) {
                    // nächste Familie versuchen
                }
            }
            assumeTrue(
                "UDP-Loopback in dieser Umgebung verboten",
                created != null
            )
            created!!.apply { soTimeout = 3_000 }
        }
        val registry = PresenceRegistry(sessionId)
        val port: Int get() = socket.localPort

        /**
         * Paket an die andere Instanz schicken und dort
         * empfangen. UDP darf auch auf Loopback unter Last
         * ein Paket verlieren: bis zu zehnmal erneut rufen
         * (HELLO/BYE/Fremd sind in der Registry idempotent),
         * statt beim ersten Verlust rot zu werden.
         */
        fun exchange(
            other: Instance,
            payload: ByteArray,
            nowMs: Long
        ) {
            var lastError: SocketTimeoutException? = null
            repeat(10) {
                socket.send(
                    DatagramPacket(
                        payload, payload.size,
                        other.socket.localAddress, other.port
                    )
                )
                try {
                    other.receiveOne(nowMs, timeoutMs = 700)
                    return
                } catch (e: SocketTimeoutException) {
                    lastError = e
                }
            }
            throw lastError
                ?: SocketTimeoutException("kein UDP-Paket")
        }

        /** Ein Paket empfangen und in die Registry geben. */
        fun receiveOne(nowMs: Long, timeoutMs: Int = 3_000) {
            socket.soTimeout = timeoutMs
            try {
                val buffer = ByteArray(2_048)
                val packet = DatagramPacket(buffer, buffer.size)
                socket.receive(packet)
                val decoded = PresenceProtocol.decode(
                    packet.data, packet.length, sessionId, nowMs,
                    packet.address?.hostAddress
                )
                if (decoded != null) {
                    registry.onPacket(decoded, nowMs)
                }
            } finally {
                socket.soTimeout = 3_000
            }
        }

        fun close() = socket.close()
    }

    @Test
    fun `Zwei Instanzen sehen sich und bye entfernt`() {
        val anna = Instance("anna-id-1111")
        val bert = Instance("bert-id-2222")
        try {
            val annaSelf = PresenceSelf(
                "Anna", FigureConfig(), "0.16.0",
                PresenceStatus.HOME
            )
            val bertSelf = PresenceSelf(
                "Bert", FigureConfig(), "0.16.0",
                PresenceStatus.LOBBY
            )
            // Anna ruft, Bert hört sie.
            anna.exchange(
                bert,
                PresenceProtocol.encodeHello(
                    anna.sessionId, annaSelf
                ),
                1_000L
            )
            val seenByBert = bert.registry.snapshot(1_000L)
            assertEquals(1, seenByBert.size)
            assertEquals("Anna", seenByBert.single().name)
            assertEquals(
                PresenceStatus.HOME, seenByBert.single().status
            )
            // Absender ist Loopback – Familie egal (127.*
            // oder ::1, je nach Testumgebung, siehe oben).
            val annaAddress = seenByBert.single().address!!
            assertTrue(
                annaAddress.startsWith("127.") ||
                    annaAddress.contains(":")
            )

            // Bert antwortet aus der Lobby, Anna hört ihn.
            bert.exchange(
                anna,
                PresenceProtocol.encodeHello(
                    bert.sessionId, bertSelf
                ),
                2_000L
            )
            val seenByAnna = anna.registry.snapshot(2_000L)
            assertEquals("Bert", seenByAnna.single().name)
            assertEquals(
                PresenceStatus.LOBBY, seenByAnna.single().status
            )

            // Fremdes Paket auf demselben Port: wird ignoriert,
            // Anna bleibt bei Bert sichtbar.
            anna.exchange(
                bert,
                "irgendein anderes Protokoll".toByteArray(),
                3_000L
            )
            assertEquals(1, bert.registry.snapshot(3_000L).size)

            // Eigenes Echo (Broadcast kommt zurück): gefiltert.
            bert.exchange(
                bert,
                PresenceProtocol.encodeHello(
                    bert.sessionId, bertSelf
                ),
                4_000L
            )
            assertEquals(
                listOf("Anna"),
                bert.registry.snapshot(4_000L).map { it.name }
            )

            // Anna geht (BYE): Bert sieht sie sofort nicht mehr.
            anna.exchange(
                bert,
                PresenceProtocol.encodeBye(
                    anna.sessionId, annaSelf
                ),
                5_000L
            )
            assertTrue(bert.registry.snapshot(5_000L).isEmpty())
        } finally {
            anna.close()
            bert.close()
        }
    }
}
