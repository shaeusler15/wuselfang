package com.github.shaeusler15.wuselfang.net

import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.PresenceProtocol
import com.github.shaeusler15.wuselfang.core.PresenceRegistry
import com.github.shaeusler15.wuselfang.core.PresenceSelf
import com.github.shaeusler15.wuselfang.core.PresenceStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress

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
        val socket = DatagramSocket(0, InetAddress.getLoopbackAddress())
            .apply { soTimeout = 3_000 }
        val registry = PresenceRegistry(sessionId)
        val port: Int get() = socket.localPort

        fun sendTo(otherPort: Int, payload: ByteArray) {
            socket.send(
                DatagramPacket(
                    payload, payload.size,
                    InetAddress.getLoopbackAddress(), otherPort
                )
            )
        }

        /** Ein Paket empfangen und in die Registry geben. */
        fun receiveOne(nowMs: Long) {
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
            anna.sendTo(
                bert.port,
                PresenceProtocol.encodeHello(
                    anna.sessionId, annaSelf
                )
            )
            bert.receiveOne(1_000L)
            val seenByBert = bert.registry.snapshot(1_000L)
            assertEquals(1, seenByBert.size)
            assertEquals("Anna", seenByBert.single().name)
            assertEquals(
                PresenceStatus.HOME, seenByBert.single().status
            )
            assertTrue(
                seenByBert.single().address!!.startsWith("127.")
            )

            // Bert antwortet aus der Lobby, Anna hört ihn.
            bert.sendTo(
                anna.port,
                PresenceProtocol.encodeHello(
                    bert.sessionId, bertSelf
                )
            )
            anna.receiveOne(2_000L)
            val seenByAnna = anna.registry.snapshot(2_000L)
            assertEquals("Bert", seenByAnna.single().name)
            assertEquals(
                PresenceStatus.LOBBY, seenByAnna.single().status
            )

            // Fremdes Paket auf demselben Port: wird ignoriert,
            // Anna bleibt bei Bert sichtbar.
            anna.sendTo(
                bert.port,
                "irgendein anderes Protokoll".toByteArray()
            )
            bert.receiveOne(3_000L)
            assertEquals(1, bert.registry.snapshot(3_000L).size)

            // Eigenes Echo (Broadcast kommt zurück): gefiltert.
            bert.sendTo(
                bert.port,
                PresenceProtocol.encodeHello(
                    bert.sessionId, bertSelf
                )
            )
            bert.receiveOne(4_000L)
            assertEquals(
                listOf("Anna"),
                bert.registry.snapshot(4_000L).map { it.name }
            )

            // Anna geht (BYE): Bert sieht sie sofort nicht mehr.
            anna.sendTo(
                bert.port,
                PresenceProtocol.encodeBye(
                    anna.sessionId, annaSelf
                )
            )
            bert.receiveOne(5_000L)
            assertTrue(bert.registry.snapshot(5_000L).isEmpty())
        } finally {
            anna.close()
            bert.close()
        }
    }
}
