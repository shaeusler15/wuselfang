package com.github.shaeusler15.wuselfang.core

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Eltern-Modus V2 Kernlogik (v0.17.0,
 * docs/ELTERN-MODUS-KONZEPT-V2.md): Familienabsprache statt
 * Minuten-Währung.
 */
class ParentModeTest {

    private val today = 20_000L

    private fun stateWithChild(
        extraSeconds: Long = 0,
        baseMinutes: Int = 10,
        maxMinutes: Int = 0,
        extraTimeEnabled: Boolean = false,
        extraDailyCapMinutes: Int = 30
    ): ParentModeState {
        var state = ParentModeState(
            enabled = true,
            extraTimeEnabled = extraTimeEnabled,
            extraDailyCapMinutes = extraDailyCapMinutes
        )
        state = ParentModeLogic.addChild(
            state,
            ChildProfile(
                id = "k1", name = "Mia",
                extraBalanceSeconds = extraSeconds,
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
        title: String = "Zimmer aufräumen",
        extraMinutes: Int = 15,
        repeat: ChoreRepeat = ChoreRepeat.DAILY,
        auto: Boolean = false,
        category: ChoreCategory = ChoreCategory.SELF
    ): ParentModeState = ParentModeLogic.addTask(
        state,
        ChoreTask(
            id = id, childId = "k1", title = title,
            extraMinutes = extraMinutes, repeat = repeat,
            autoThanks = auto, category = category
        )
    )

    private fun child(state: ParentModeState): ChildProfile =
        state.child("k1")!!

    // ---------- Basiszeit / Tageswechsel ----------

    @Test
    fun `Neues Kind hat Basiszeit heute voll`() {
        val child = child(stateWithChild())
        assertEquals(600L, child.baseRemainingSeconds)
        assertEquals(0L, child.extraBalanceSeconds)
        assertEquals(today, child.lastDayEpochDay)
        assertTrue(child.history[0].contains("Basiszeit für heute"))
    }

    @Test
    fun `Tageswechsel setzt Basis zurueck statt zu addieren`() {
        var state = stateWithChild(extraSeconds = 900)
        state = ParentModeLogic.tick(state, "k1", 240)
        assertEquals(360L, child(state).baseRemainingSeconds)
        assertEquals(900L, child(state).extraBalanceSeconds)
        // Gleicher Tag: kein zweites Mal Basis (idempotent).
        state = ParentModeLogic.rolloverDay(state, today)
        assertEquals(360L, child(state).baseRemainingSeconds)
        // Naechster Tag: Basis wieder voll (600, nicht 360+600),
        // Verbrauch 0, Zusatzzeit bleibt.
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(600L, child(state).baseRemainingSeconds)
        assertEquals(900L, child(state).extraBalanceSeconds)
        assertEquals(0L, child(state).usedTodaySeconds)
        // Nochmal derselbe Tag: nichts aendert sich.
        val again = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(state, again)
    }

    @Test
    fun `Verpasste Tage summieren sich nicht`() {
        var state = stateWithChild()
        state = ParentModeLogic.tick(state, "k1", 600)
        assertEquals(0L, child(state).baseRemainingSeconds)
        state = ParentModeLogic.rolloverDay(state, today + 14)
        // Nur einmal volle Basis, nicht 14-mal.
        assertEquals(600L, child(state).baseRemainingSeconds)
        assertEquals(today + 14, child(state).lastDayEpochDay)
    }

    @Test
    fun `Basis null gibt es nicht mehr Minimum 5`() {
        val child = child(stateWithChild(baseMinutes = 0))
        assertEquals(5, child.dailyBaseMinutes)
        assertEquals(300L, child.baseRemainingSeconds)
        val huge = child(stateWithChild(baseMinutes = 999))
        assertEquals(120, huge.dailyBaseMinutes)
    }

    @Test
    fun `Basis-Aenderung gilt ab morgen heute unveraendert`() {
        var state = stateWithChild()
        state = ParentModeLogic.tick(state, "k1", 120)
        // Senken: heute bleibt 10 Min. Basis, Rest 480 s.
        state = ParentModeLogic.setDailyBaseMinutes(state, "k1", 5)
        assertEquals(10, child(state).dailyBaseMinutes)
        assertEquals(5, child(state).pendingBaseMinutes)
        assertEquals(480L, child(state).baseRemainingSeconds)
        // Erhoehen gilt auch erst ab morgen.
        state = ParentModeLogic.setDailyBaseMinutes(state, "k1", 20)
        assertEquals(10, child(state).dailyBaseMinutes)
        assertEquals(20, child(state).pendingBaseMinutes)
        assertEquals(480L, child(state).baseRemainingSeconds)
        // Morgen gilt der neue Wert, Basis voll.
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(20, child(state).dailyBaseMinutes)
        assertEquals(-1, child(state).pendingBaseMinutes)
        assertEquals(1200L, child(state).baseRemainingSeconds)
        // Zurueck auf den heutigen Wert loescht die Planung.
        state = ParentModeLogic.setDailyBaseMinutes(state, "k1", 15)
        assertEquals(15, child(state).pendingBaseMinutes)
        state = ParentModeLogic.setDailyBaseMinutes(state, "k1", 20)
        assertEquals(-1, child(state).pendingBaseMinutes)
    }

    @Test
    fun `Tagesmaximum nie unter Basiszeit`() {
        // Beim Anlegen angehoben.
        assertEquals(10, child(stateWithChild(maxMinutes = 5)).dailyMaxMinutes)
        // Gleich der Basis ist erlaubt, 0 = unbegrenzt.
        assertEquals(10, child(stateWithChild(maxMinutes = 10)).dailyMaxMinutes)
        assertEquals(0, child(stateWithChild(maxMinutes = 0)).dailyMaxMinutes)
        // Basis ab morgen hoeher als Maximum: Maximum zieht morgen nach.
        var state = stateWithChild(maxMinutes = 15)
        state = ParentModeLogic.setDailyBaseMinutes(state, "k1", 20)
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(20, child(state).dailyBaseMinutes)
        assertEquals(20, child(state).dailyMaxMinutes)
    }

    @Test
    fun `Tagesmaximum Erhoehung sofort Senkung ab morgen`() {
        var state = stateWithChild(maxMinutes = 30)
        // Erhoehung sofort.
        state = ParentModeLogic.setDailyMaxMinutes(state, "k1", 45)
        assertEquals(45, child(state).dailyMaxMinutes)
        assertEquals(-1, child(state).pendingDailyMaxMinutes)
        // Senkung ab morgen, heute bleibt 45.
        state = ParentModeLogic.setDailyMaxMinutes(state, "k1", 20)
        assertEquals(45, child(state).dailyMaxMinutes)
        assertEquals(20, child(state).pendingDailyMaxMinutes)
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(20, child(state).dailyMaxMinutes)
        assertEquals(-1, child(state).pendingDailyMaxMinutes)
        // Unbegrenzt ist eine Erhoehung: sofort.
        state = ParentModeLogic.setDailyMaxMinutes(state, "k1", 15)
        assertEquals(15, child(state).pendingDailyMaxMinutes)
        state = ParentModeLogic.setDailyMaxMinutes(state, "k1", 0)
        assertEquals(0, child(state).dailyMaxMinutes)
        assertEquals(-1, child(state).pendingDailyMaxMinutes)
        // Erstmals ein Maximum statt unbegrenzt: ab morgen.
        state = ParentModeLogic.setDailyMaxMinutes(state, "k1", 25)
        assertEquals(0, child(state).dailyMaxMinutes)
        assertEquals(25, child(state).pendingDailyMaxMinutes)
        state = ParentModeLogic.rolloverDay(state, today + 2)
        assertEquals(25, child(state).dailyMaxMinutes)
    }

    @Test
    fun `updateChild faengt Basis und Maximum Aenderungen ab`() {
        var state = stateWithChild(maxMinutes = 30)
        // UI setzt dailyBaseMinutes direkt herunter: ab morgen.
        state = ParentModeLogic.updateChild(state, "k1") {
            it.copy(dailyBaseMinutes = 5)
        }
        assertEquals(10, child(state).dailyBaseMinutes)
        assertEquals(5, child(state).pendingBaseMinutes)
        assertEquals(600L, child(state).baseRemainingSeconds)
        // UI setzt dailyMaxMinutes direkt herunter: ab morgen.
        state = ParentModeLogic.updateChild(state, "k1") {
            it.copy(dailyMaxMinutes = 15)
        }
        assertEquals(30, child(state).dailyMaxMinutes)
        assertEquals(15, child(state).pendingDailyMaxMinutes)
        // Erhoehung ueber updateChild sofort.
        state = ParentModeLogic.updateChild(state, "k1") {
            it.copy(dailyMaxMinutes = 60)
        }
        assertEquals(60, child(state).dailyMaxMinutes)
        assertEquals(-1, child(state).pendingDailyMaxMinutes)
        // Basis-Rest direkt senken geht ueber updateChild nie.
        state = ParentModeLogic.updateChild(state, "k1") {
            it.copy(baseRemainingSeconds = 0)
        }
        assertEquals(600L, child(state).baseRemainingSeconds)
    }

    // ---------- Invariante: Basis sinkt nur durch Spielen/Tageswechsel ----------

    @Test
    fun `Basiszeit sinkt durch keine Operation ausser Tick und Rollover`() {
        var state = stateWithChild(
            extraSeconds = 1800, extraTimeEnabled = true
        )
        state = addTask(state, id = "t1", extraMinutes = 10)
        state = addTask(state, id = "t2", extraMinutes = 10, auto = true)
        var baseBefore = child(state).baseRemainingSeconds
        fun check(label: String, next: ParentModeState) {
            val baseAfter = child(next).baseRemainingSeconds
            assertTrue(
                "$label senkt Basis: $baseBefore -> $baseAfter",
                baseAfter >= baseBefore
            )
            baseBefore = baseAfter
            state = next
        }
        check("gift", ParentModeLogic.giftMinutes(state, "k1"))
        check("adjust negativ", ParentModeLogic.adjustMinutes(state, "k1", -600))
        check("adjust positiv", ParentModeLogic.adjustMinutes(state, "k1", 5))
        check(
            "creditMinutes negativ",
            ParentModeLogic.creditMinutes(state, "k1", -30, "Test")
        )
        check("markDone", ParentModeLogic.markDone(state, "t1", today))
        check("notQuiteYet", ParentModeLogic.notQuiteYet(state, "t1"))
        check("markDone 2", ParentModeLogic.markDone(state, "t1", today))
        check("undoMarkDone", ParentModeLogic.undoMarkDone(state, "t1"))
        check("dismissToday", ParentModeLogic.dismissToday(state, "t1", today))
        check("markDone auto", ParentModeLogic.markDone(state, "t2", today))
        check(
            "setDailyBase senken",
            ParentModeLogic.setDailyBaseMinutes(state, "k1", 5)
        )
        check(
            "setDailyMax senken",
            ParentModeLogic.setDailyMaxMinutes(state, "k1", 5)
        )
        check(
            "updateChild Basis senken",
            ParentModeLogic.updateChild(state, "k1") {
                it.copy(dailyBaseMinutes = 5, baseRemainingSeconds = 0)
            }
        )
        check(
            "propose",
            ParentModeLogic.proposeTask(
                state,
                ChoreTask(id = "p1", childId = "k1", title = "Pflanzen gießen")
            )
        )
        check("confirmProposal", ParentModeLogic.confirmProposal(state, "p1"))
        check(
            "Zusatzzeit aus",
            state.copy(extraTimeEnabled = false)
        )
        // Nach all dem ist die Basis immer noch voll.
        assertEquals(600L, child(state).baseRemainingSeconds)
        // Nur Tick senkt sie.
        state = ParentModeLogic.tick(state, "k1", 60)
        assertEquals(540L, child(state).baseRemainingSeconds)
    }

    // ---------- Beitraege / Danke ----------

    @Test
    fun `Erledigt wartet auf Danke dann Zusatzzeit`() {
        var state = addTask(stateWithChild(extraTimeEnabled = true))
        state = ParentModeLogic.markDone(state, "t1", today)
        assertEquals(ChoreStatus.PENDING, state.tasks[0].status)
        assertEquals(today, state.tasks[0].pendingSinceEpochDay)
        assertEquals(0L, child(state).extraBalanceSeconds)
        state = ParentModeLogic.thank(state, "t1", today)
        assertEquals(ChoreStatus.DONE, state.tasks[0].status)
        assertEquals(-1L, state.tasks[0].pendingSinceEpochDay)
        assertEquals(900L, child(state).extraBalanceSeconds)
        assertEquals(600L, child(state).baseRemainingSeconds)
        assertTrue(child(state).history.any { it.contains("💛 Danke für") })
        assertTrue(
            child(state).history.any { it.contains("Zusatzzeit") }
        )
    }

    @Test
    fun `Ohne Zusatzzeit gibt es Danke aber keine Minuten`() {
        var state = addTask(stateWithChild(extraTimeEnabled = false))
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.thank(state, "t1", today)
        assertEquals(ChoreStatus.DONE, state.tasks[0].status)
        assertEquals(0L, child(state).extraBalanceSeconds)
        assertTrue(child(state).history[0].contains("💛 Danke für"))
        assertFalse(child(state).history.any { it.contains("Zusatzzeit") })
    }

    @Test
    fun `Beitrag ohne Zusatzminuten dankt einfach`() {
        var state = addTask(
            stateWithChild(extraTimeEnabled = true), extraMinutes = 0
        )
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.thank(state, "t1", today)
        assertEquals(0L, child(state).extraBalanceSeconds)
        assertTrue(child(state).history[0].contains("💛 Danke für"))
    }

    @Test
    fun `Vertrauens-Beitrag dankt sofort automatisch`() {
        var state = addTask(
            stateWithChild(extraTimeEnabled = true), auto = true
        )
        state = ParentModeLogic.markDone(state, "t1", today)
        assertEquals(ChoreStatus.DONE, state.tasks[0].status)
        assertEquals(900L, child(state).extraBalanceSeconds)
        assertTrue(state.pendingTasks.isEmpty())
    }

    @Test
    fun `Noch nicht ganz kostet nichts und steht nicht im Verlauf`() {
        var state = addTask(stateWithChild(extraTimeEnabled = true))
        val historyBefore = child(state).history
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.notQuiteYet(state, "t1")
        assertEquals(ChoreStatus.AVAILABLE, state.tasks[0].status)
        assertEquals(-1L, state.tasks[0].pendingSinceEpochDay)
        assertEquals(0L, child(state).extraBalanceSeconds)
        assertEquals(600L, child(state).baseRemainingSeconds)
        assertEquals(historyBefore, child(state).history)
        // Alias reject verhaelt sich gleich.
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.reject(state, "t1")
        assertEquals(ChoreStatus.AVAILABLE, state.tasks[0].status)
        assertEquals(historyBefore, child(state).history)
    }

    @Test
    fun `Doch nicht Ruecknahme solange kein Danke kam`() {
        var state = addTask(stateWithChild(extraTimeEnabled = true))
        val historyBefore = child(state).history
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.undoMarkDone(state, "t1")
        assertEquals(ChoreStatus.AVAILABLE, state.tasks[0].status)
        assertEquals(historyBefore, child(state).history)
        // Nach dem Danke ist erledigt erledigt.
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.thank(state, "t1", today)
        state = ParentModeLogic.undoMarkDone(state, "t1")
        assertEquals(ChoreStatus.DONE, state.tasks[0].status)
    }

    @Test
    fun `Heute nicht ohne Verlauf Erinnerung pausiert einen Tag`() {
        var state = addTask(stateWithChild())
        val historyBefore = child(state).history
        assertEquals(
            "t1",
            ParentModeLogic.reminderTask(state, "k1", today)?.id
        )
        state = ParentModeLogic.dismissToday(state, "t1", today)
        assertEquals(ChoreStatus.AVAILABLE, state.tasks[0].status)
        assertEquals(historyBefore, child(state).history)
        assertNull(ParentModeLogic.reminderTask(state, "k1", today))
        // Morgen erinnert die App wieder.
        assertEquals(
            "t1",
            ParentModeLogic.reminderTask(state, "k1", today + 1)?.id
        )
        // Erinnerungen aus: nie eine Erinnerung.
        val off = state.copy(remindersEnabled = false)
        assertNull(ParentModeLogic.reminderTask(off, "k1", today + 1))
    }

    @Test
    fun `Allen danken schreibt alle gut`() {
        var state = stateWithChild(extraTimeEnabled = true)
        state = addTask(state, id = "t1", extraMinutes = 10)
        state = addTask(state, id = "t2", extraMinutes = 20)
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.markDone(state, "t2", today)
        assertEquals(2, state.pendingTasks.size)
        state = ParentModeLogic.thankAll(state, today)
        assertTrue(state.pendingTasks.isEmpty())
        assertEquals(1800L, child(state).extraBalanceSeconds)
        // Alias approveAll tut dasselbe.
        var alias = stateWithChild(extraTimeEnabled = true)
        alias = addTask(alias, id = "t1", extraMinutes = 10)
        alias = ParentModeLogic.markDone(alias, "t1", today)
        alias = ParentModeLogic.approveAll(alias, today)
        assertEquals(600L, child(alias).extraBalanceSeconds)
    }

    @Test
    fun `Doppelt erledigt oder gedankt zaehlt nur einmal`() {
        var state = addTask(
            stateWithChild(extraTimeEnabled = true), auto = true
        )
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.thank(state, "t1", today)
        state = ParentModeLogic.approve(state, "t1", today)
        assertEquals(900L, child(state).extraBalanceSeconds)
    }

    @Test
    fun `Taeglicher Beitrag morgen wieder da woechentlicher in 7 Tagen`() {
        var state = stateWithChild(extraTimeEnabled = true)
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
    fun `Wartet auf Danke ueberlebt Tageswechsel Frist ab Danke-Tag`() {
        var state = addTask(
            stateWithChild(extraTimeEnabled = true), extraMinutes = 10
        )
        state = ParentModeLogic.markDone(state, "t1", today)
        // Drei Tage spaeter immer noch wartend, Basis jeden Tag voll.
        state = ParentModeLogic.rolloverDay(state, today + 3)
        assertEquals(ChoreStatus.PENDING, state.tasks[0].status)
        assertEquals(today, state.tasks[0].pendingSinceEpochDay)
        assertEquals(600L, child(state).baseRemainingSeconds)
        // Danke am Tag +3: Zusatzzeit zaehlt auf den Danke-Tag,
        // taeglicher Beitrag ist ab +4 wieder offen.
        state = ParentModeLogic.thank(state, "t1", today + 3)
        assertEquals(600L, child(state).extraBalanceSeconds)
        assertEquals(10, child(state).extraEarnedTodayMinutes)
        assertEquals(today + 4, state.tasks[0].nextAvailableEpochDay)
        state = ParentModeLogic.rolloverDay(state, today + 4)
        assertEquals(ChoreStatus.AVAILABLE, state.tasks[0].status)
        assertEquals(0, child(state).extraEarnedTodayMinutes)
    }

    @Test
    fun `Zusatzzeit Tagesdeckel dankt trotzdem weiter`() {
        var state = stateWithChild(
            extraTimeEnabled = true, extraDailyCapMinutes = 30
        )
        state = addTask(state, id = "t1", extraMinutes = 20, auto = true)
        state = addTask(state, id = "t2", extraMinutes = 20, auto = true)
        state = addTask(state, id = "t3", extraMinutes = 20, auto = true)
        state = ParentModeLogic.markDone(state, "t1", today)
        assertEquals(20, child(state).extraEarnedTodayMinutes)
        // Zweiter Beitrag: nur noch 10 bis zum Deckel.
        state = ParentModeLogic.markDone(state, "t2", today)
        assertEquals(30, child(state).extraEarnedTodayMinutes)
        assertEquals(1800L, child(state).extraBalanceSeconds)
        // Deckel erreicht: Danke ja, Minuten nein.
        state = ParentModeLogic.markDone(state, "t3", today)
        assertEquals(ChoreStatus.DONE, state.tasks[2].status)
        assertEquals(1800L, child(state).extraBalanceSeconds)
        assertTrue(child(state).history[0].contains("💛 Danke für"))
        // Morgen ist der Deckel wieder frei.
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(0, child(state).extraEarnedTodayMinutes)
        state = ParentModeLogic.markDone(state, "t1", today + 1)
        assertEquals(20, child(state).extraEarnedTodayMinutes)
    }

    @Test
    fun `Zusatzzeit abschalten behaelt vorhandene Zusatzzeit`() {
        var state = addTask(
            stateWithChild(extraTimeEnabled = true),
            extraMinutes = 10, auto = true
        )
        state = ParentModeLogic.markDone(state, "t1", today)
        assertEquals(600L, child(state).extraBalanceSeconds)
        state = state.copy(extraTimeEnabled = false)
        // Vorhandene Zusatzzeit bleibt spielbar.
        assertEquals(
            1200L, ParentModeLogic.effectiveRemainingSeconds(child(state))
        )
        state = ParentModeLogic.tick(state, "k1", 900)
        assertEquals(0L, child(state).baseRemainingSeconds)
        assertEquals(300L, child(state).extraBalanceSeconds)
    }

    @Test
    fun `Hausaufgaben bekommen nie Zusatzzeit`() {
        var state = stateWithChild(extraTimeEnabled = true)
        // Anlegen erzwingt 0.
        state = addTask(
            state, id = "t1", title = "Hausaufgaben 📚",
            extraMinutes = 20, auto = true
        )
        assertEquals(0, state.tasks[0].extraMinutes)
        // Umbenennen zu Hausaufgaben erzwingt 0.
        state = addTask(state, id = "t2", extraMinutes = 20)
        state = ParentModeLogic.updateTask(state, "t2") {
            it.copy(title = "Hausaufgaben machen")
        }
        assertEquals(0, state.tasks[1].extraMinutes)
        // Selbst ein direkt gebauter Zustand dankt ohne Minuten.
        val forged = state.copy(
            tasks = listOf(
                ChoreTask(
                    id = "t9", childId = "k1", title = "Hausaufgaben",
                    extraMinutes = 20, status = ChoreStatus.PENDING
                )
            )
        )
        val thanked = ParentModeLogic.thank(forged, "t9", today)
        assertEquals(0L, child(thanked).extraBalanceSeconds)
        assertTrue(child(thanked).history[0].contains("💛 Danke für"))
        // Vorlage schlaegt 0 vor.
        val template = CHORE_TEMPLATES.first {
            it.title.contains("Hausaufgaben")
        }
        assertEquals(0, template.suggestedExtraMinutes)
    }

    @Test
    fun `Kind schlaegt Beitrag vor Eltern bestaetigen oder nicht`() {
        var state = stateWithChild(extraTimeEnabled = true)
        state = ParentModeLogic.proposeTask(
            state,
            ChoreTask(
                id = "p1", childId = "k1", title = "Pflanzen gießen 🌱",
                extraMinutes = 30, category = ChoreCategory.HOME
            )
        )
        val proposal = state.tasks.single()
        assertTrue(proposal.proposedByChild)
        // Vorschlaege tragen keine Zusatzzeit und sind nicht aktiv.
        assertEquals(0, proposal.extraMinutes)
        assertEquals(1, state.proposedTasks.size)
        assertNull(ParentModeLogic.reminderTask(state, "k1", today))
        val tried = ParentModeLogic.markDone(state, "p1", today)
        assertEquals(ChoreStatus.AVAILABLE, tried.tasks.single().status)
        // Abgelehnt: weg, kein Verlauf.
        val historyBefore = child(state).history
        val rejected = ParentModeLogic.rejectProposal(state, "p1")
        assertTrue(rejected.tasks.isEmpty())
        assertEquals(historyBefore, child(rejected).history)
        // Bestaetigt: aktiver Beitrag, erledigen geht.
        state = ParentModeLogic.confirmProposal(state, "p1")
        assertFalse(state.tasks.single().proposedByChild)
        assertEquals(
            "p1", ParentModeLogic.reminderTask(state, "k1", today)?.id
        )
        state = ParentModeLogic.markDone(state, "p1", today)
        assertEquals(ChoreStatus.PENDING, state.tasks.single().status)
    }

    // ---------- Zusatzzeit / Schenken / Korrektur ----------

    @Test
    fun `Schenken gibt Zusatzzeit Basis bleibt`() {
        var state = stateWithChild()
        state = ParentModeLogic.giftMinutes(state, "k1")
        assertEquals(900L, child(state).extraBalanceSeconds)
        assertEquals(600L, child(state).baseRemainingSeconds)
        assertTrue(child(state).history[0].contains("Zusatzzeit geschenkt"))
        // Geschenke zaehlen nicht auf den Beitrags-Tagesdeckel.
        assertEquals(0, child(state).extraEarnedTodayMinutes)
    }

    @Test
    fun `Korrektur nur Zusatzzeit nie unter null Basis tabu`() {
        var state = stateWithChild(extraSeconds = 300)
        state = ParentModeLogic.adjustMinutes(state, "k1", -60)
        assertEquals(0L, child(state).extraBalanceSeconds)
        assertEquals(600L, child(state).baseRemainingSeconds)
        state = ParentModeLogic.adjustMinutes(state, "k1", 10_000)
        assertEquals(
            ParentModeLogic.MAX_EXTRA_SECONDS,
            child(state).extraBalanceSeconds
        )
        assertEquals(600L, child(state).baseRemainingSeconds)
        assertTrue(
            child(state).history[0].contains("Zusatzzeit-Korrektur")
        )
    }

    @Test
    fun `Gutschrift am Zusatzzeit-Deckel wird gekappt`() {
        var state = stateWithChild(
            extraSeconds = ParentModeLogic.MAX_EXTRA_SECONDS - 60
        )
        state = ParentModeLogic.giftMinutes(state, "k1")
        assertEquals(
            ParentModeLogic.MAX_EXTRA_SECONDS,
            child(state).extraBalanceSeconds
        )
        assertEquals(600L, child(state).baseRemainingSeconds)
    }

    // ---------- Timer / Session-Regeln ----------

    @Test
    fun `Session ab 2 Minuten Restzeit`() {
        val almost = ChildProfile(
            id = "x", name = "X", baseRemainingSeconds = 119
        )
        val enough = ChildProfile(
            id = "x", name = "X", baseRemainingSeconds = 120
        )
        assertFalse(ParentModeLogic.canEnterSession(almost))
        assertTrue(ParentModeLogic.canEnterSession(enough))
        // Zusatzzeit zaehlt mit.
        assertTrue(
            ParentModeLogic.canEnterSession(
                almost.copy(extraBalanceSeconds = 1)
            )
        )
        // Neue Runde in der Session solange > 0.
        assertTrue(ParentModeLogic.canStartNewRound(almost))
        assertFalse(
            ParentModeLogic.canStartNewRound(
                almost.copy(baseRemainingSeconds = 0)
            )
        )
        assertEquals(120L, ParentModeLogic.MIN_SESSION_SECONDS)
    }

    @Test
    fun `Tick verbraucht erst Basis dann Zusatzzeit nie unter null`() {
        var state = stateWithChild(extraSeconds = 600)
        state = ParentModeLogic.tick(state, "k1", 240)
        assertEquals(360L, child(state).baseRemainingSeconds)
        assertEquals(600L, child(state).extraBalanceSeconds)
        state = ParentModeLogic.tick(state, "k1", 600)
        assertEquals(0L, child(state).baseRemainingSeconds)
        assertEquals(360L, child(state).extraBalanceSeconds)
        assertEquals(840L, child(state).usedTodaySeconds)
        // Mehr abbuchen als da ist: bei 0 ist Schluss.
        state = ParentModeLogic.tick(state, "k1", 10_000)
        assertEquals(0L, child(state).baseRemainingSeconds)
        assertEquals(0L, child(state).extraBalanceSeconds)
        assertEquals(1200L, child(state).usedTodaySeconds)
        state = ParentModeLogic.tick(state, "k1", 60)
        assertEquals(1200L, child(state).usedTodaySeconds)
    }

    @Test
    fun `Tagesmaximum deckelt Summe Zusatzzeit bleibt erhalten`() {
        var state = stateWithChild(extraSeconds = 3600, maxMinutes = 30)
        // 10 Min. Basis + 60 Min. Zusatz, heute aber nur 30 erlaubt.
        assertEquals(
            1800L, ParentModeLogic.effectiveRemainingSeconds(child(state))
        )
        state = ParentModeLogic.tick(state, "k1", 5000)
        assertEquals(1800L, child(state).usedTodaySeconds)
        assertEquals(0L, child(state).baseRemainingSeconds)
        // 20 Min. Zusatz verbraucht, 40 bleiben fuer morgen.
        assertEquals(2400L, child(state).extraBalanceSeconds)
        assertFalse(ParentModeLogic.canEnterSession(child(state)))
        // Morgen: frische Basis, Zusatzzeit noch da.
        state = ParentModeLogic.rolloverDay(state, today + 1)
        assertEquals(600L, child(state).baseRemainingSeconds)
        assertEquals(2400L, child(state).extraBalanceSeconds)
        assertTrue(ParentModeLogic.canEnterSession(child(state)))
    }

    @Test
    fun `Tagesmaximum gleich Basis Zusatzzeit heute nicht spielbar`() {
        val state = stateWithChild(extraSeconds = 3600, maxMinutes = 10)
        assertEquals(
            600L, ParentModeLogic.effectiveRemainingSeconds(child(state))
        )
        val after = ParentModeLogic.tick(state, "k1", 600)
        assertEquals(0L, ParentModeLogic.effectiveRemainingSeconds(child(after)))
        // Zusatzzeit ist nicht weg, nur heute gedeckelt.
        assertEquals(3600L, child(after).extraBalanceSeconds)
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

    // ---------- Absprache / Review ----------

    @Test
    fun `Absprache-Karte in Kindersprache`() {
        var state = stateWithChild(extraTimeEnabled = true)
        state = addTask(state, id = "t1", title = "Tisch decken 🍽️")
        state = addTask(state, id = "t2", title = "Zimmer aufräumen 🧸")
        state = ParentModeLogic.proposeTask(
            state,
            ChoreTask(id = "p1", childId = "k1", title = "Geheim-Vorschlag")
        )
        val text = ParentModeLogic.agreementText(state, child(state))
        assertTrue(text.contains("Mia spielt jeden Tag 10 Minuten"))
        assertTrue(text.contains("nie weggenommen"))
        assertTrue(text.contains("Tisch decken"))
        assertTrue(text.contains("Zimmer aufräumen"))
        // Vorschlaege stehen nicht in der Absprache.
        assertFalse(text.contains("Geheim-Vorschlag"))
        assertTrue(text.contains("Runde zu Ende"))
        assertTrue(text.contains("Abgemacht 🤝"))
        // Verbotene Woerter kommen nicht vor.
        for (word in listOf("verdien", "Guthaben", "gesperrt", "Strafe")) {
            assertFalse("verbotenes Wort: $word", text.contains(word))
        }
        // Geplante Basis-Aenderung wird ehrlich genannt.
        state = ParentModeLogic.setDailyBaseMinutes(state, "k1", 15)
        val tomorrow = ParentModeLogic.agreementText(state, child(state))
        assertTrue(tomorrow.contains("Ab morgen: 15 Minuten"))
        assertTrue(tomorrow.contains("Heute bleibt es bei 10"))
    }

    @Test
    fun `Wochen-Review faellig nach 7 Tagen abschaltbar`() {
        var state = stateWithChild()
        assertTrue(ParentModeLogic.weeklyReviewDue(state, today))
        state = ParentModeLogic.markWeeklyReviewDone(state, today)
        assertFalse(ParentModeLogic.weeklyReviewDue(state, today + 6))
        assertTrue(ParentModeLogic.weeklyReviewDue(state, today + 7))
        val off = state.copy(weeklyReviewEnabled = false)
        assertFalse(ParentModeLogic.weeklyReviewDue(off, today + 30))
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
        val child = child(state)
        assertTrue(child.hasPin)
        assertTrue(
            ParentModeLogic.verifyPin("4321", child.pinSalt, child.pinHash)
        )
        state = ParentModeLogic.setChildPin(state, "k1", null, "")
        assertFalse(child(state).hasPin)
    }

    // ---------- Profile / Persistenz ----------

    @Test
    fun `Kind loeschen loescht seine Beitraege mit`() {
        var state = addTask(stateWithChild())
        state = ParentModeLogic.removeChild(state, "k1")
        assertTrue(state.children.isEmpty())
        assertTrue(state.tasks.isEmpty())
    }

    @Test
    fun `Naechster offener Beitrag ohne Vorschlaege`() {
        var state = stateWithChild()
        assertNull(ParentModeLogic.nextOpenTask(state, "k1"))
        state = ParentModeLogic.proposeTask(
            state, ChoreTask(id = "p1", childId = "k1", title = "Idee")
        )
        assertNull(ParentModeLogic.nextOpenTask(state, "k1"))
        state = addTask(state)
        assertEquals("t1", ParentModeLogic.nextOpenTask(state, "k1")!!.id)
        state = ParentModeLogic.markDone(state, "t1", today)
        assertNull(ParentModeLogic.nextOpenTask(state, "k1"))
    }

    @Test
    fun `Codec V2 Runde erhaelt alles`() {
        var state = stateWithChild(
            extraSeconds = 1234, maxMinutes = 45,
            extraTimeEnabled = true, extraDailyCapMinutes = 25
        )
        state = state.copy(
            remindersEnabled = false,
            weeklyReviewEnabled = false,
            lastWeeklyReviewEpochDay = today - 2,
            migratedFromV1 = true,
            agreementVersion = 1
        )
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
        state = ParentModeLogic.tick(state, "k1", 100)
        state = ParentModeLogic.setDailyBaseMinutes(state, "k1", 15)
        state = ParentModeLogic.setDailyMaxMinutes(state, "k1", 30)
        state = addTask(
            state, extraMinutes = 20, repeat = ChoreRepeat.WEEKLY,
            category = ChoreCategory.OTHERS
        )
        state = ParentModeLogic.markDone(state, "t1", today)
        state = ParentModeLogic.proposeTask(
            state,
            ChoreTask(
                id = "p1", childId = "k1", title = "Pflanzen gießen 🌱",
                category = ChoreCategory.HOME
            )
        )
        val encoded = ParentModeCodec.encode(state)
        assertTrue(encoded.startsWith("V2|"))
        val restored = ParentModeCodec.decode(encoded)
        assertEquals(state, restored)
    }

    @Test
    fun `Codec V2 App offen wird zu nur beim Spielen`() {
        val state = stateWithChild()
            .copy(timeCountMode = TimeCountMode.APP_OPEN)
        val restored = ParentModeCodec.decode(ParentModeCodec.encode(state))
        assertEquals(TimeCountMode.PLAYING_ONLY, restored.timeCountMode)
    }

    private fun b64(text: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(text.toByteArray(Charsets.UTF_8))

    @Test
    fun `Migration V1 Fixture niemand verliert etwas`() {
        // Echtes V1-Format: Kind mit Basis 0 und Guthaben,
        // Beitraege in allen Status, Modus APP_OPEN.
        val figure = FigureConfig()
        fun childLine(
            id: String, name: String, balance: Long, base: Int,
            max: Int, used: Long
        ): String = listOf(
            "C", id, b64(name), figure.bodyColorArgb.toString(),
            figure.bodyShape.name, figure.ears.name, figure.eyes.name,
            figure.mouth.name, "", balance.toString(), base.toString(),
            max.toString(), used.toString(), (today - 1).toString(),
            "", "", "0", "0", b64("+10 Min. Basiszeit 🌅"),
            Personality.DEFAULT.name
        ).joinToString("|")
        fun taskLine(
            id: String, childId: String, title: String, minutes: Int,
            auto: Boolean, status: ChoreStatus, next: Long
        ): String = listOf(
            "T", id, childId, b64(title), minutes.toString(),
            ChoreRepeat.DAILY.name, if (auto) "1" else "0",
            status.name, next.toString()
        ).joinToString("|")
        val v1 = listOf(
            "V1|1|salz|hashwert|0|0|APP_OPEN",
            // Mia: Basis 0, Guthaben 30 Min., Tagesmaximum 3 (< Basis).
            childLine("k1", "Mia", 1800, 0, 3, 300),
            // Ben: Basis 15, kein Guthaben.
            childLine("k2", "Ben", 0, 15, 0, 0),
            taskLine(
                "t1", "k1", "Tisch decken 🍽️", 10, false,
                ChoreStatus.PENDING, -1
            ),
            taskLine(
                "t2", "k1", "Zimmer aufräumen 🧸", 15, false,
                ChoreStatus.DONE, today + 1
            ),
            taskLine(
                "t3", "k1", "Hausaufgaben 📚", 20, false,
                ChoreStatus.AVAILABLE, -1
            ),
            taskLine(
                "t4", "k2", "Zähne putzen 🪥", 5, true,
                ChoreStatus.AVAILABLE, -1
            ),
            taskLine(
                "t5", "k2", "Etwas Nettes für andere 💛", 15, false,
                ChoreStatus.AVAILABLE, -1
            ),
            "kaputte Zeile",
            "C|nur|wenig"
        ).joinToString("\n")

        val state = ParentModeCodec.decode(v1)
        assertTrue(state.enabled)
        assertEquals("hashwert", state.parentPinHash)
        assertEquals(TimeCountMode.PLAYING_ONLY, state.timeCountMode)
        assertEquals(1, state.agreementVersion)
        assertTrue(state.migratedFromV1)
        // Migrierte Familie: Zusatzzeit zunaechst an, Deckel 30.
        assertTrue(state.extraTimeEnabled)
        assertEquals(30, state.extraDailyCapMinutes)
        assertTrue(state.remindersEnabled)
        assertTrue(state.weeklyReviewEnabled)

        val mia = state.child("k1")!!
        // Guthaben wird Zusatzzeit, Basis 0 -> 5 und heute voll.
        assertEquals(1800L, mia.extraBalanceSeconds)
        assertEquals(5, mia.dailyBaseMinutes)
        assertEquals(300L, mia.baseRemainingSeconds)
        // Tagesmaximum 3 wird auf die Basiszeit angehoben.
        assertEquals(5, mia.dailyMaxMinutes)
        assertEquals(300L, mia.usedTodaySeconds)
        // Alter Verlauf bleibt lesbar.
        assertTrue(mia.history[0].contains("Basiszeit"))
        val ben = state.child("k2")!!
        assertEquals(0L, ben.extraBalanceSeconds)
        assertEquals(900L, ben.baseRemainingSeconds)

        val tasks = state.tasks.associateBy { it.id }
        // Wartet auf Danke bleibt, Minuten werden Zusatzzeit.
        assertEquals(ChoreStatus.PENDING, tasks["t1"]!!.status)
        assertEquals(10, tasks["t1"]!!.extraMinutes)
        assertEquals(ChoreCategory.HOME, tasks["t1"]!!.category)
        assertEquals(ChoreStatus.DONE, tasks["t2"]!!.status)
        assertEquals(ChoreCategory.SELF, tasks["t2"]!!.category)
        // Hausaufgaben: keine Zusatzzeit, Kategorie geraten.
        assertEquals(0, tasks["t3"]!!.extraMinutes)
        assertEquals(ChoreCategory.SELF, tasks["t3"]!!.category)
        // Auto-Genehmigung wird Auto-Danke.
        assertTrue(tasks["t4"]!!.autoThanks)
        assertEquals(ChoreCategory.SELF, tasks["t4"]!!.category)
        assertEquals(ChoreCategory.OTHERS, tasks["t5"]!!.category)

        // Danke nach Migration schreibt die versprochene
        // Zusatzzeit gut (Deckel 30, 10 passen).
        val thanked = ParentModeLogic.thank(state, "t1", today)
        assertEquals(2400L, thanked.child("k1")!!.extraBalanceSeconds)
        assertEquals(300L, thanked.child("k1")!!.baseRemainingSeconds)

        // Erneut speichern schreibt V2 und behaelt die Migration.
        val encoded = ParentModeCodec.encode(state)
        assertTrue(encoded.startsWith("V2|"))
        val restored = ParentModeCodec.decode(encoded)
        assertEquals(state, restored)
        assertTrue(restored.migratedFromV1)
        assertEquals(1, restored.agreementVersion)
    }

    @Test
    fun `Migration leere V1 Einrichtung Zusatzzeit aus`() {
        val state = ParentModeCodec.decode("V1|1|salz|hash|0|0|APP_OPEN")
        assertTrue(state.enabled)
        assertFalse(state.extraTimeEnabled)
        assertEquals(1, state.agreementVersion)
        assertTrue(state.migratedFromV1)
        assertEquals(TimeCountMode.PLAYING_ONLY, state.timeCountMode)
        // Alte Daten ohne Modus-Feld lesen auch.
        val old = ParentModeCodec.decode("V1|1|salz|hash|0|0")
        assertTrue(old.enabled)
        assertEquals(TimeCountMode.PLAYING_ONLY, old.timeCountMode)
    }

    @Test
    fun `Codec alte Kinderdaten ohne Persoenlichkeit lesen Standard`() {
        // V1-Zeile wie vor der Persoenlichkeit (19 Felder).
        val state = stateWithChild()
        val v1Child = listOf(
            "C", "k1", b64("Mia"),
            FigureConfig().bodyColorArgb.toString(),
            FigureConfig().bodyShape.name, FigureConfig().ears.name,
            FigureConfig().eyes.name, FigureConfig().mouth.name, "",
            "600", "10", "0", "0", today.toString(), "", "", "0", "0",
            b64("")
        ).joinToString("|")
        val restored = ParentModeCodec.decode("V1|1||||0|0\n$v1Child")
        assertEquals(1, restored.children.size)
        assertEquals(Personality.DEFAULT, restored.children.single().personality)
        assertEquals(600L, restored.children.single().extraBalanceSeconds)
        assertEquals(600L, restored.children.single().baseRemainingSeconds)
        assertEquals(state.children.single().figure,
            restored.children.single().figure)
    }

    @Test
    fun `Codec kaputte Daten crashen nicht`() {
        assertEquals(ParentModeState(), ParentModeCodec.decode(null))
        assertEquals(ParentModeState(), ParentModeCodec.decode(""))
        val restored = ParentModeCodec.decode("kaputt\nC|nur|wenig\nT|x")
        assertTrue(restored.children.isEmpty())
        assertTrue(restored.tasks.isEmpty())
        // Neuer Zustand: V2-Defaults.
        val fresh = ParentModeState()
        assertFalse(fresh.extraTimeEnabled)
        assertEquals(30, fresh.extraDailyCapMinutes)
        assertTrue(fresh.remindersEnabled)
        assertTrue(fresh.weeklyReviewEnabled)
        assertEquals(2, fresh.agreementVersion)
        assertFalse(fresh.migratedFromV1)
    }

    @Test
    fun `Vorlagen Kategorie Vorschlag Zusatzzeit Standard null`() {
        assertTrue(CHORE_TEMPLATES.isNotEmpty())
        assertTrue(CHORE_TEMPLATES.all { it.title.isNotBlank() })
        assertTrue(
            CHORE_TEMPLATES.all { it.suggestedExtraMinutes in 0..120 }
        )
        // Alle drei Kategorien kommen vor.
        assertEquals(
            ChoreCategory.entries.toSet(),
            CHORE_TEMPLATES.map { it.category }.toSet()
        )
        // Standard beim Anlegen: keine Zusatzzeit.
        val template = CHORE_TEMPLATES.first {
            it.title.contains("Tisch decken")
        }
        assertEquals(0, template.toTask("t1", "k1").extraMinutes)
        assertEquals(
            template.suggestedExtraMinutes,
            template.toTask("t1", "k1", withSuggestedExtra = true)
                .extraMinutes
        )
        assertEquals(ChoreCategory.HOME, template.category)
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

    // ---------- Zeit laeuft nur beim Spielen (O4) ----------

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
    fun `App offen ist abgeschafft zaehlt wie nur beim Spielen`() {
        val mode = TimeCountMode.APP_OPEN
        assertTrue(
            ParentModeLogic.shouldCountTime(
                mode, true, TimerScreenKind.SESSION, true
            )
        )
        // Menues, Absprache und Album zaehlen nie mehr.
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
}
