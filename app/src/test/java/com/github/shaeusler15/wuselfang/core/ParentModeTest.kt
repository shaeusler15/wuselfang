package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Eltern-/Kinder-Modus Kernlogik (v0.7.0, docs/ELTERN-MODUS.md). */
class ParentModeTest {

    private val today = 20_000L

    private fun stateWithChild(
        balanceSeconds: Long = 0,
        baseMinutes: Int = 10,
        maxMinutes: Int = 0
    ): ParentModeState {
        var state = ParentModeState(enabled = true)
        state = ParentModeLogic.addChild(
            state,
            ChildProfile(
                id = "k1", name = "Mia",
                balanceSeconds = balanceSeconds,
                dailyBaseMinutes = baseMinutes,
                dailyMaxMinutes = maxMinutes
            ),
            today
        )
        return state
    }

    private fun addTask(
        state: ParentModeState,
        id: String = "t1",
        minutes: Int = 15,
        repeat: ChoreRepeat = ChoreRepeat.DAILY,
        auto: Boolean = false
    ): ParentModeState = ParentModeLogic.addTask(
        state,
        ChoreTask(
            id = id, childId = "k1", title = "Zimmer aufräumen",
            minutes = minutes, repeat = repeat, autoApprove = auto
        )
    )

    // ---------- Basis / Tageswechsel ----------

    @Test
    fun `Neues Kind bekommt Basisminuten sofort`() {
        val child = stateWithChild().child("k1")!!
        assertEquals(600L, child.balanceSeconds)
        assertEquals(today, child.lastDayEpochDay)
    }

    @Test
    fun `Tageswechsel gibt Basis einmal und setzt Verbrauch zurueck`() {
        var state = stateWithChild()
        state = ParentModeLogic.tick(state, "k1", 240)
        assertEquals(360L, state.child("k1")!!.balanceSeconds)
        // Gleicher Tag: kein zweites Mal Basis.
        state = ParentModeLogic.rolloverDay(state, today)
        assertEquals(360L, state.child("k1")!!.balanceSeconds)
        // Naechster Tag: +10 Basis, Verbrauch 0.
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(960L, state.child("k1")!!.balanceSeconds)
        assertEquals(0L, state.child("k1")!!.usedTodaySeconds)
    }

    @Test
    fun `Verpasste Tage summieren sich nicht`() {
        var state = stateWithChild()
        state = ParentModeLogic.rolloverDay(state, today + 14)
        // Nur einmal Basis, nicht 14-mal.
        assertEquals(1200L, state.child("k1")!!.balanceSeconds)
    }

    @Test
    fun `Basis null heisst keine Basiszeit`() {
        val child = stateWithChild(baseMinutes = 0).child("k1")!!
        assertEquals(0L, child.balanceSeconds)
    }

    // ---------- Aufgaben / Genehmigung ----------

    @Test
    fun `Erledigt ohne Auto wartet auf Genehmigung`() {
        var state = addTask(stateWithChild())
        state = ParentModeLogic.markDone(state, "t1", today)
        assertEquals(ChoreStatus.PENDING, state.tasks[0].status)
        assertEquals(600L, state.child("k1")!!.balanceSeconds)
        state = ParentModeLogic.approve(state, "t1", today)
        assertEquals(ChoreStatus.DONE, state.tasks[0].status)
        assertEquals(600L + 900L, state.child("k1")!!.balanceSeconds)
    }

    @Test
    fun `Auto-Genehmigung schreibt sofort gut`() {
        var state = addTask(stateWithChild(), auto = true)
        state = ParentModeLogic.markDone(state, "t1", today)
        assertEquals(ChoreStatus.DONE, state.tasks[0].status)
        assertEquals(1500L, state.child("k1")!!.balanceSeconds)
        assertTrue(state.pendingTasks.isEmpty())
    }

    @Test
    fun `Ablehnen kostet nichts und Aufgabe ist wieder offen`() {
        var state = addTask(stateWithChild())
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.reject(state, "t1")
        assertEquals(ChoreStatus.AVAILABLE, state.tasks[0].status)
        assertEquals(600L, state.child("k1")!!.balanceSeconds)
    }

    @Test
    fun `Alle genehmigen schreibt alle gut`() {
        var state = stateWithChild()
        state = addTask(state, id = "t1", minutes = 10)
        state = addTask(state, id = "t2", minutes = 20)
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.markDone(state, "t2", today)
        assertEquals(2, state.pendingTasks.size)
        state = ParentModeLogic.approveAll(state, today)
        assertTrue(state.pendingTasks.isEmpty())
        assertEquals(600L + 1800L, state.child("k1")!!.balanceSeconds)
    }

    @Test
    fun `Doppelt erledigt oder genehmigt zaehlt nur einmal`() {
        var state = addTask(stateWithChild(), auto = true)
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.approve(state, "t1", today)
        assertEquals(1500L, state.child("k1")!!.balanceSeconds)
    }

    @Test
    fun `Taegliche Aufgabe ist morgen wieder da, woechentliche in 7 Tagen`() {
        var state = stateWithChild()
        state = addTask(state, id = "t1", repeat = ChoreRepeat.DAILY, auto = true)
        state = addTask(state, id = "t2", repeat = ChoreRepeat.WEEKLY, auto = true)
        state = addTask(state, id = "t3", repeat = ChoreRepeat.ONCE, auto = true)
        listOf("t1", "t2", "t3").forEach {
            state = ParentModeLogic.markDone(state, it, today)
        }
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(
            ChoreStatus.AVAILABLE,
            state.tasks.first { it.id == "t1" }.status
        )
        assertEquals(
            ChoreStatus.DONE,
            state.tasks.first { it.id == "t2" }.status
        )
        state = ParentModeLogic.rolloverDay(state, today + 7)
        assertEquals(
            ChoreStatus.AVAILABLE,
            state.tasks.first { it.id == "t2" }.status
        )
        // Einmalig bleibt erledigt.
        assertEquals(
            ChoreStatus.DONE,
            state.tasks.first { it.id == "t3" }.status
        )
    }

    @Test
    fun `Ausstehende Genehmigung ueberlebt Tageswechsel`() {
        var state = addTask(stateWithChild())
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(ChoreStatus.PENDING, state.tasks[0].status)
    }

    // ---------- Guthaben / Schenken / Korrektur ----------

    @Test
    fun `Schenken gibt 15 Minuten mit Verlauf`() {
        var state = stateWithChild()
        state = ParentModeLogic.giftMinutes(state, "k1")
        assertEquals(1500L, state.child("k1")!!.balanceSeconds)
        assertTrue(state.child("k1")!!.history[0].contains("geschenkt"))
    }

    @Test
    fun `Korrektur nie unter null und nie ueber Deckel`() {
        var state = stateWithChild()
        state = ParentModeLogic.adjustMinutes(state, "k1", -60)
        assertEquals(0L, state.child("k1")!!.balanceSeconds)
        state = ParentModeLogic.adjustMinutes(state, "k1", 10_000)
        assertEquals(
            ParentModeLogic.MAX_BALANCE_SECONDS,
            state.child("k1")!!.balanceSeconds
        )
    }

    @Test
    fun `Gutschrift am Deckel wird gekappt`() {
        var state = stateWithChild(
            balanceSeconds = ParentModeLogic.MAX_BALANCE_SECONDS - 60,
            baseMinutes = 0
        )
        state = ParentModeLogic.giftMinutes(state, "k1")
        assertEquals(
            ParentModeLogic.MAX_BALANCE_SECONDS,
            state.child("k1")!!.balanceSeconds
        )
    }

    // ---------- Timer / Session-Regeln ----------

    @Test
    fun `Session nur mit mindestens 5 Minuten`() {
        val almost = ChildProfile(id = "x", name = "X", balanceSeconds = 299)
        val enough = ChildProfile(id = "x", name = "X", balanceSeconds = 300)
        assertFalse(ParentModeLogic.canEnterSession(almost))
        assertTrue(ParentModeLogic.canEnterSession(enough))
        // Neue Runde in der Session solange > 0.
        assertTrue(ParentModeLogic.canStartNewRound(almost))
        assertFalse(
            ParentModeLogic.canStartNewRound(almost.copy(balanceSeconds = 0))
        )
    }

    @Test
    fun `Tick bucht ab und nie unter null`() {
        var state = stateWithChild()
        state = ParentModeLogic.tick(state, "k1", 700)
        assertEquals(0L, state.child("k1")!!.balanceSeconds)
        assertEquals(600L, state.child("k1")!!.usedTodaySeconds)
        state = ParentModeLogic.tick(state, "k1", 60)
        assertEquals(0L, state.child("k1")!!.balanceSeconds)
    }

    @Test
    fun `Tagesmaximum deckelt Konsum aber nicht Guthaben`() {
        var state = stateWithChild(balanceSeconds = 3600, maxMinutes = 30)
        // 60 Min. Guthaben + 10 Basis, heute aber nur 30 erlaubt.
        val child = state.child("k1")!!
        assertEquals(1800L, ParentModeLogic.effectiveRemainingSeconds(child))
        state = ParentModeLogic.tick(state, "k1", 5000)
        val after = state.child("k1")!!
        assertEquals(1800L, after.usedTodaySeconds)
        // Restguthaben bleibt fuer morgen erhalten.
        assertEquals(4200L - 1800L, after.balanceSeconds)
        assertFalse(ParentModeLogic.canEnterSession(after))
        // Morgen geht es weiter.
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertTrue(ParentModeLogic.canEnterSession(state.child("k1")!!))
    }

    @Test
    fun `Warnstufen 5 und 1 Minute und leer`() {
        assertEquals(TimeWarning.NONE, ParentModeLogic.warningFor(301))
        assertEquals(TimeWarning.FIVE_MINUTES, ParentModeLogic.warningFor(300))
        assertEquals(TimeWarning.FIVE_MINUTES, ParentModeLogic.warningFor(61))
        assertEquals(TimeWarning.ONE_MINUTE, ParentModeLogic.warningFor(60))
        assertEquals(TimeWarning.EMPTY, ParentModeLogic.warningFor(0))
        // Jede Stufe genau einmal beim Ueberschreiten.
        assertEquals(
            TimeWarning.FIVE_MINUTES,
            ParentModeLogic.crossedWarning(301, 300)
        )
        assertNull(ParentModeLogic.crossedWarning(300, 299))
        assertEquals(
            TimeWarning.ONE_MINUTE,
            ParentModeLogic.crossedWarning(61, 60)
        )
        assertEquals(
            TimeWarning.EMPTY,
            ParentModeLogic.crossedWarning(1, 0)
        )
        assertNull(ParentModeLogic.crossedWarning(0, 0))
    }

    @Test
    fun `Restzeit Format`() {
        assertEquals("5:00", ParentModeLogic.formatRemaining(300))
        assertEquals("0:07", ParentModeLogic.formatRemaining(7))
        assertEquals("65:00", ParentModeLogic.formatRemaining(3900))
    }

    // ---------- PIN ----------

    @Test
    fun `PIN Hash pruefen und falsche PIN ablehnen`() {
        var state = ParentModeState()
        state = ParentModeLogic.setParentPin(state, "1234", "salz")
        assertTrue(state.hasParentPin)
        assertTrue(
            ParentModeLogic.verifyPin(
                "1234", state.parentPinSalt, state.parentPinHash
            )
        )
        assertFalse(
            ParentModeLogic.verifyPin(
                "9999", state.parentPinSalt, state.parentPinHash
            )
        )
        // Hash ist nicht die PIN und salzabhaengig.
        assertFalse(state.parentPinHash.contains("1234"))
        assertFalse(
            ParentModeLogic.hashPin("1234", "a") ==
                ParentModeLogic.hashPin("1234", "b")
        )
    }

    @Test
    fun `Ungueltige PIN wird nicht gesetzt`() {
        val state = ParentModeLogic.setParentPin(ParentModeState(), "12", "s")
        assertFalse(state.hasParentPin)
        assertFalse(ParentModeLogic.isValidPin("1234567"))
        assertFalse(ParentModeLogic.isValidPin("12a4"))
        assertTrue(ParentModeLogic.isValidPin("123456"))
    }

    @Test
    fun `Fehlversuch-Verzoegerung waechst und ist gedeckelt`() {
        assertEquals(0L, ParentModeLogic.lockSecondsForFailCount(2))
        assertEquals(30L, ParentModeLogic.lockSecondsForFailCount(3))
        assertEquals(60L, ParentModeLogic.lockSecondsForFailCount(4))
        assertEquals(300L, ParentModeLogic.lockSecondsForFailCount(20))
        var state = ParentModeState()
        repeat(3) { state = ParentModeLogic.registerParentPinFailure(state, 1000) }
        assertEquals(30L, ParentModeLogic.parentPinLockedSeconds(state, 1000))
        assertEquals(0L, ParentModeLogic.parentPinLockedSeconds(state, 1031))
        state = ParentModeLogic.registerParentPinSuccess(state)
        assertEquals(0, state.parentPinFailCount)
    }

    @Test
    fun `Kind-PIN setzen pruefen entfernen`() {
        var state = stateWithChild()
        state = ParentModeLogic.setChildPin(state, "k1", "4321", "salz")
        val child = state.child("k1")!!
        assertTrue(child.hasPin)
        assertTrue(
            ParentModeLogic.verifyPin("4321", child.pinSalt, child.pinHash)
        )
        state = ParentModeLogic.setChildPin(state, "k1", null, "")
        assertFalse(state.child("k1")!!.hasPin)
    }

    // ---------- Profile / Persistenz ----------

    @Test
    fun `Kind loeschen loescht seine Aufgaben mit`() {
        var state = addTask(stateWithChild())
        state = ParentModeLogic.removeChild(state, "k1")
        assertTrue(state.children.isEmpty())
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun `Naechste offene Aufgabe fuer Leer-Bildschirm`() {
        var state = stateWithChild()
        assertNull(ParentModeLogic.nextOpenTask(state, "k1"))
        state = addTask(state)
        assertEquals("t1", ParentModeLogic.nextOpenTask(state, "k1")!!.id)
        state = ParentModeLogic.markDone(state, "t1", today)
        assertNull(ParentModeLogic.nextOpenTask(state, "k1"))
    }

    @Test
    fun `Codec Runde erhaelt alles`() {
        var state = stateWithChild(balanceSeconds = 1234, maxMinutes = 45)
        state = ParentModeLogic.setParentPin(state, "1234", "salz")
        state = ParentModeLogic.setChildPin(state, "k1", "4321", "salz2")
        state = ParentModeLogic.updateChild(state, "k1") {
            it.copy(
                figure = it.figure.copy(
                    bodyColorArgb = 0xFF6EC6E8,
                    accessories = setOf(Accessory.CAP, Accessory.GLASSES)
                ),
                personality = Personality.ALBERN
            )
        }
        state = addTask(state, minutes = 20, repeat = ChoreRepeat.WEEKLY)
        state = ParentModeLogic.markDone(state, "t1", today)
        val restored = ParentModeCodec.decode(ParentModeCodec.encode(state))
        assertEquals(state.enabled, restored.enabled)
        assertEquals(state.parentPinHash, restored.parentPinHash)
        assertEquals(state.children, restored.children)
        assertEquals(state.tasks, restored.tasks)
    }

    @Test
    fun `Codec alte Kinderdaten ohne Persoenlichkeit lesen Standard`() {
        // Zeile wie vor der Persönlichkeit (19 Felder):
        // Gestalt bleibt, Persönlichkeit fällt auf Standard.
        val state = stateWithChild()
        val encoded = ParentModeCodec.encode(state)
        val legacy = encoded.lines().joinToString("\n") { line ->
            if (line.startsWith("C|")) {
                line.substringBeforeLast("|")
            } else {
                line
            }
        }
        val restored = ParentModeCodec.decode(legacy)
        assertEquals(1, restored.children.size)
        assertEquals(
            state.children.single().figure,
            restored.children.single().figure
        )
        assertEquals(
            Personality.DEFAULT,
            restored.children.single().personality
        )
    }

    @Test
    fun `Codec kaputte Daten crashen nicht`() {
        assertEquals(ParentModeState(), ParentModeCodec.decode(null))
        assertEquals(ParentModeState(), ParentModeCodec.decode(""))
        val restored = ParentModeCodec.decode("kaputt\nC|nur|wenig\nT|x")
        assertTrue(restored.children.isEmpty())
        assertTrue(restored.tasks.isEmpty())
    }

    @Test
    fun `Vorlagen sind sinnvoll`() {
        assertTrue(CHORE_TEMPLATES.isNotEmpty())
        assertTrue(CHORE_TEMPLATES.all { it.minutes in 5..120 })
        assertTrue(CHORE_TEMPLATES.all { it.title.isNotBlank() })
    }

    // ---------- Kind wechseln nur mit PIN (v0.7.1) ----------

    private fun stateWithTwoChildren(
        miaPin: String? = "4321", benPin: String? = null
    ): ParentModeState {
        var state = ParentModeState(enabled = true)
        state = ParentModeLogic.setParentPin(state, "9876", "psalz")
        state = ParentModeLogic.addChild(
            state, ChildProfile(id = "k1", name = "Mia"), today
        )
        state = ParentModeLogic.addChild(
            state, ChildProfile(id = "k2", name = "Ben"), today
        )
        if (miaPin != null) {
            state = ParentModeLogic.setChildPin(state, "k1", miaPin, "msalz")
        }
        if (benPin != null) {
            state = ParentModeLogic.setChildPin(state, "k2", benPin, "bsalz")
        }
        return state
    }

    @Test
    fun `Wechsel verlangt Kind-PIN wenn gesetzt sonst Eltern-PIN`() {
        val state = stateWithTwoChildren()
        assertEquals(
            SwitchPinKind.CHILD,
            ParentModeLogic.requiredSwitchPinKind(state.child("k1")!!)
        )
        assertEquals(
            SwitchPinKind.PARENT,
            ParentModeLogic.requiredSwitchPinKind(state.child("k2")!!)
        )
    }

    @Test
    fun `Wechsel mit richtiger Kind-PIN geht falsche nicht`() {
        val state = stateWithTwoChildren()
        val (afterWrong, wrongOk) = ParentModeLogic.attemptSwitchPin(
            state, "k1", "0000", 1000
        )
        assertFalse(wrongOk)
        assertEquals(1, afterWrong.child("k1")!!.pinFailCount)
        val (afterRight, rightOk) = ParentModeLogic.attemptSwitchPin(
            afterWrong, "k1", "4321", 1000
        )
        assertTrue(rightOk)
        assertEquals(0, afterRight.child("k1")!!.pinFailCount)
    }

    @Test
    fun `Ziel ohne Kind-PIN verlangt Eltern-PIN`() {
        val state = stateWithTwoChildren()
        // Mias Kind-PIN oeffnet Bens Profil nicht.
        val (_, withChildPin) = ParentModeLogic.attemptSwitchPin(
            state, "k2", "4321", 1000
        )
        assertFalse(withChildPin)
        val (_, withParentPin) = ParentModeLogic.attemptSwitchPin(
            state, "k2", "9876", 1000
        )
        assertTrue(withParentPin)
    }

    @Test
    fun `Eltern-PIN ist immer Override auch mit Kind-PIN`() {
        val state = stateWithTwoChildren()
        val (_, ok) = ParentModeLogic.attemptSwitchPin(
            state, "k1", "9876", 1000
        )
        assertTrue(ok)
    }

    @Test
    fun `Wechsel ohne PIN oder mit leerer PIN geht nie`() {
        val state = stateWithTwoChildren()
        assertFalse(
            ParentModeLogic.attemptSwitchPin(state, "k1", "", 1000).second
        )
        assertFalse(
            ParentModeLogic.attemptSwitchPin(state, "k2", "", 1000).second
        )
        assertFalse(
            ParentModeLogic.attemptSwitchPin(state, "gibtsnicht", "9876", 1000)
                .second
        )
    }

    @Test
    fun `Fehlversuche sperren Wechsel-PIN Eltern-Override bleibt`() {
        var state = stateWithTwoChildren()
        repeat(3) {
            state = ParentModeLogic.attemptSwitchPin(
                state, "k1", "0000", 1000
            ).first
        }
        // Kind-PIN ist jetzt 30 s gesperrt, auch die richtige.
        assertFalse(
            ParentModeLogic.attemptSwitchPin(state, "k1", "4321", 1000).second
        )
        // Eltern-Override geht trotzdem (Eingabe nicht blockiert).
        assertEquals(
            0L,
            ParentModeLogic.switchPinLockedSeconds(
                state, state.child("k1")!!, 1000
            )
        )
        assertTrue(
            ParentModeLogic.attemptSwitchPin(state, "k1", "9876", 1000).second
        )
        // Nach Ablauf der Sperre geht die Kind-PIN wieder.
        assertTrue(
            ParentModeLogic.attemptSwitchPin(state, "k1", "4321", 1031).second
        )
    }

    @Test
    fun `Ziel ohne Kind-PIN Fehlversuche sperren Eltern-PIN`() {
        var state = stateWithTwoChildren()
        repeat(3) {
            state = ParentModeLogic.attemptSwitchPin(
                state, "k2", "0000", 1000
            ).first
        }
        assertEquals(
            30L,
            ParentModeLogic.switchPinLockedSeconds(
                state, state.child("k2")!!, 1000
            )
        )
        assertFalse(
            ParentModeLogic.attemptSwitchPin(state, "k2", "9876", 1000).second
        )
        assertTrue(
            ParentModeLogic.attemptSwitchPin(state, "k2", "9876", 1031).second
        )
    }

    // ---------- Zeit laeuft wann? (v0.7.1) ----------

    @Test
    fun `Nur beim Spielen zaehlt nur Spiel-Screens`() {
        val mode = TimeCountMode.PLAYING_ONLY
        assertTrue(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.SESSION, true
            )
        )
        assertFalse(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.APP, true
            )
        )
        assertFalse(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.PARENT, true
            )
        )
        assertFalse(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.PICKER, true
            )
        )
    }

    @Test
    fun `App offen zaehlt Menues aber nicht Eltern-Bereich oder Auswahl`() {
        val mode = TimeCountMode.APP_OPEN
        assertTrue(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.SESSION, true
            )
        )
        assertTrue(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.APP, true
            )
        )
        assertFalse(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.PARENT, true
            )
        )
        assertFalse(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.PICKER, true
            )
        )
    }

    @Test
    fun `Hintergrund und kein Kind zaehlen nie`() {
        for (mode in TimeCountMode.entries) {
            for (kind in TimerScreenKind.entries) {
                assertFalse(
                    ParentModeLogic.shouldCountTime(mode, true, kind, false)
                )
                assertFalse(
                    ParentModeLogic.shouldCountTime(mode, false, kind, true)
                )
            }
        }
    }

    @Test
    fun `Zeit-Modus Default ist bisheriges Verhalten und Codec behaelt ihn`() {
        assertEquals(
            TimeCountMode.PLAYING_ONLY, ParentModeState().timeCountMode
        )
        val state = stateWithChild()
            .copy(timeCountMode = TimeCountMode.APP_OPEN)
        val restored = ParentModeCodec.decode(ParentModeCodec.encode(state))
        assertEquals(TimeCountMode.APP_OPEN, restored.timeCountMode)
        // Alte gespeicherte Daten ohne das Feld: Default.
        val old = ParentModeCodec.decode("V1|1|salz|hash|0|0")
        assertEquals(TimeCountMode.PLAYING_ONLY, old.timeCountMode)
        assertTrue(old.enabled)
    }
}
