package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Online-Wusel-NPCs (v0.16.0): deterministisches Wander-/
 * Interaktions-Verhalten auf der Home-Bühne.
 */
class OnlineWuselTest {

    private fun peer(
        id: String,
        name: String = id,
        status: PresenceStatus = PresenceStatus.HOME,
        personality: Personality = Personality.DEFAULT
    ) = PresencePeer(
        sessionId = id,
        name = name,
        figure = FigureConfig(ears = Ears.HORNS),
        version = "0.16.0",
        status = status,
        personality = personality,
        firstSeenMs = 0L,
        lastSeenMs = 0L
    )

    private fun simulate(
        initial: List<NpcState>,
        seconds: Double,
        dt: Double = 1.0 / 30.0
    ): List<NpcState> {
        var states = initial
        var elapsed = 0.0
        while (elapsed < seconds) {
            states = OnlineWuselLogic.step(states, dt)
            elapsed += dt
        }
        return states
    }

    @Test
    fun `Spawn steht im Bodenband und winkt zur Begruessung`() {
        for (i in 0 until 20) {
            val npc = OnlineWuselLogic.spawn(
                peer("peer-id-$i-xxxx"), i
            )
            assertTrue(npc.x in OnlineWuselLogic.MIN_X..OnlineWuselLogic.MAX_X)
            assertTrue(npc.y in OnlineWuselLogic.MIN_Y..OnlineWuselLogic.MAX_Y)
            assertEquals(NpcAction.WAVE, npc.action)
            assertEquals("👋", npc.bubble)
        }
    }

    @Test
    fun `Gleicher Seed gleiches Verhalten`() {
        val peers = listOf(
            peer("anna-id-1111", "Anna"),
            peer("bert-id-2222", "Bert"),
            peer("clara-id-333", "Clara")
        )
        val startA = OnlineWuselLogic.reconcile(emptyList(), peers)
        val startB = OnlineWuselLogic.reconcile(emptyList(), peers)
        assertEquals(startA, startB)
        val endA = simulate(startA, 60.0)
        val endB = simulate(startB, 60.0)
        assertEquals(endA, endB)
    }

    @Test
    fun `Niemand verlaesst das Bodenband`() {
        var states = OnlineWuselLogic.reconcile(
            emptyList(),
            (0 until 8).map { peer("peer-id-$it-xxxx") }
        )
        repeat(30 * 120) {
            states = OnlineWuselLogic.step(states, 1.0 / 30.0)
            for (npc in states) {
                assertTrue(
                    "x=${npc.x}",
                    npc.x in OnlineWuselLogic.MIN_X..OnlineWuselLogic.MAX_X
                )
                assertTrue(
                    "y=${npc.y}",
                    npc.y in OnlineWuselLogic.MIN_Y..OnlineWuselLogic.MAX_Y
                )
                assertTrue(npc.hopHeight in 0.0..1.0)
            }
        }
    }

    @Test
    fun `Alle Verhaltensweisen kommen vor`() {
        var states = OnlineWuselLogic.reconcile(
            emptyList(),
            listOf(
                peer("anna-id-1111", "Anna"),
                peer("bert-id-2222", "Bert"),
                peer("clara-id-333", "Clara"),
                peer("dora-id-4444", "Dora")
            )
        )
        val seen = mutableSetOf<NpcAction>()
        repeat(30 * 180) {
            states = OnlineWuselLogic.step(states, 1.0 / 30.0)
            states.forEach { seen += it.action }
        }
        // Laufen, hüpfen, jagen, lachen, winken, zu zweit.
        // TRICK kommt nur per Antippen, nicht von selbst.
        assertEquals(
            NpcAction.entries.toSet() - NpcAction.TRICK, seen
        )
    }

    @Test
    fun `Alleine wird nicht gejagt und nicht gepaart`() {
        var states = OnlineWuselLogic.reconcile(
            emptyList(), listOf(peer("solo-id-1111", "Solo"))
        )
        repeat(30 * 120) {
            states = OnlineWuselLogic.step(states, 1.0 / 30.0)
            val action = states.single().action
            assertTrue(
                action != NpcAction.CHASE &&
                    action != NpcAction.PAIR
            )
        }
    }

    @Test
    fun `Jagen kommt dem Partner naeher`() {
        val hunter = OnlineWuselLogic.spawn(
            peer("hunter-id-11", "Jäger"), 0
        ).copy(
            x = 0.15, y = 0.85,
            action = NpcAction.CHASE,
            actionLeftSec = 10.0,
            partnerId = "prey-id-2222"
        )
        val prey = OnlineWuselLogic.spawn(
            peer("prey-id-2222", "Beute"), 1
        ).copy(
            x = 0.80, y = 0.85,
            action = NpcAction.HOP,
            actionLeftSec = 10.0,
            partnerId = null
        )
        val before = abs(hunter.x - prey.x)
        val after = simulate(listOf(hunter, prey), 3.0)
        val distance = abs(after[0].x - after[1].x)
        assertTrue(
            "Jäger muss näher kommen: $before -> $distance",
            distance < before - 0.15
        )
        assertEquals(1, after[0].facing)
    }

    @Test
    fun `Paar trifft sich und lacht dann`() {
        val a = OnlineWuselLogic.spawn(
            peer("anna-id-1111", "Anna"), 0
        ).copy(
            x = 0.30, y = 0.85,
            action = NpcAction.PAIR,
            actionLeftSec = 10.0,
            partnerId = "bert-id-2222"
        )
        val b = OnlineWuselLogic.spawn(
            peer("bert-id-2222", "Bert"), 1
        ).copy(
            x = 0.55, y = 0.85,
            action = NpcAction.WAVE,
            actionLeftSec = 10.0,
            partnerId = null
        )
        var states = listOf(a, b)
        var laughed = false
        repeat(30 * 8) {
            states = OnlineWuselLogic.step(states, 1.0 / 30.0)
            if (states[0].action == NpcAction.LAUGH) {
                laughed = true
            }
        }
        assertTrue("Paar muss sich treffen und lachen", laughed)
    }

    @Test
    fun `Partner verschwindet Aktion wird freundlich ersetzt`() {
        val hunter = OnlineWuselLogic.spawn(
            peer("hunter-id-11", "Jäger"), 0
        ).copy(
            action = NpcAction.CHASE,
            actionLeftSec = 10.0,
            partnerId = "weg-id-99999"
        )
        val after = OnlineWuselLogic.step(listOf(hunter), 0.03)
        assertTrue(after.single().action != NpcAction.CHASE)
    }

    @Test
    fun `Antippen laesst winken`() {
        val states = OnlineWuselLogic.reconcile(
            emptyList(),
            listOf(peer("anna-id-1111"), peer("bert-id-2222"))
        ).map { it.copy(action = NpcAction.WANDER) }
        val waved = OnlineWuselLogic.wave(states, "bert-id-2222")
        assertEquals(NpcAction.WANDER, waved[0].action)
        assertEquals(NpcAction.WAVE, waved[1].action)
        assertEquals("👋", waved[1].bubble)
    }

    @Test
    fun `Reconcile behaelt Stelle und nimmt Neue dazu`() {
        val anna = peer("anna-id-1111", "Anna")
        val bert = peer("bert-id-2222", "Bert")
        var states = OnlineWuselLogic.reconcile(
            emptyList(), listOf(anna)
        )
        states = simulate(states, 5.0)
        val annaBefore = states.single()
        // Bert kommt dazu, Anna ändert Status: Anna bleibt
        // an ihrer Stelle, Bert spawnt neu.
        val updated = OnlineWuselLogic.reconcile(
            states,
            listOf(
                anna.copy(status = PresenceStatus.LOBBY),
                bert
            )
        )
        assertEquals(2, updated.size)
        assertEquals(annaBefore.x, updated[0].x, 0.0)
        assertEquals(annaBefore.y, updated[0].y, 0.0)
        assertEquals(PresenceStatus.LOBBY, updated[0].status)
        assertEquals(NpcAction.WAVE, updated[1].action)
        // Anna geht: nur Bert bleibt.
        val afterLeave = OnlineWuselLogic.reconcile(
            updated, listOf(bert)
        )
        assertEquals(listOf("bert-id-2222"),
            afterLeave.map { it.sessionId })
    }

    @Test
    fun `Persoenlichkeit steuert Verhalten nicht Aussehen`() {
        // Gleiche Geräte/Seeds, nur Persönlichkeit anders:
        // Mutige jagen viel öfter als Schüchterne, die
        // Gestalt (Hörnchen) bleibt bei allen gleich.
        fun chaseFrames(personality: Personality): Int {
            var states = OnlineWuselLogic.reconcile(
                emptyList(),
                listOf(
                    peer("anna-id-1111", "Anna", personality = personality),
                    peer("bert-id-2222", "Bert", personality = personality),
                    peer("clara-id-333", "Clara", personality = personality),
                    peer("dora-id-4444", "Dora", personality = personality)
                )
            )
            assertTrue(
                states.all {
                    it.figure == FigureConfig(ears = Ears.HORNS) &&
                        it.personality == personality
                }
            )
            var chase = 0
            repeat(30 * 180) {
                states = OnlineWuselLogic.step(states, 1.0 / 30.0)
                chase += states.count {
                    it.action == NpcAction.CHASE
                }
            }
            return chase
        }
        val mutig = chaseFrames(Personality.MUTIG)
        val schuechtern = chaseFrames(Personality.SCHUECHTERN)
        assertTrue(
            "Mutig ($mutig) muss öfter jagen als " +
                "schüchtern ($schuechtern)",
            mutig > schuechtern * 2
        )
        // Lachen zeigt die Persönlichkeit als Blase.
        val laughing = OnlineWuselLogic.spawn(
            peer(
                "anna-id-1111", "Anna",
                personality = Personality.ALBERN
            ), 0
        ).copy(action = NpcAction.LAUGH)
        assertEquals(Personality.ALBERN.emoji, laughing.bubble)
        assertEquals(Ears.HORNS, laughing.figure.ears)
    }

    @Test
    fun `Maximal sichtbare Wusel je Groesse`() {
        // OPA/klein weniger, normal sechs, groß acht.
        assertEquals(4, OnlineWuselLogic.maxVisible(320, true))
        assertEquals(4, OnlineWuselLogic.maxVisible(320, false))
        assertEquals(6, OnlineWuselLogic.maxVisible(400, false))
        assertEquals(8, OnlineWuselLogic.maxVisible(800, false))
        assertEquals(4, OnlineWuselLogic.maxVisible(800, true))
    }

    @Test
    fun `Riesen-dt teleportiert niemanden`() {
        val states = OnlineWuselLogic.reconcile(
            emptyList(), listOf(peer("anna-id-1111"))
        )
        val after = OnlineWuselLogic.step(states, 60.0)
        assertTrue(
            abs(after.single().x - states.single().x) < 0.05
        )
    }
    @Test
    fun `Antippen macht Trick je Persoenlichkeit v0161`() {
        val states = OnlineWuselLogic.reconcile(
            emptyList(), listOf(peer("anna-id-1111", "Anna"))
        )
        val tapped = OnlineWuselLogic.tapGesture(
            states, "anna-id-1111"
        )
        assertEquals(NpcAction.TRICK, tapped[0].action)
        assertEquals(
            tapped[0].personality.emoji, tapped[0].bubble
        )
        // Trick endet von selbst, Wusel lebt weiter.
        var current = tapped
        repeat(80) {
            current = OnlineWuselLogic.step(current, 0.05)
        }
        assertTrue(current[0].action != NpcAction.TRICK)
    }

}
