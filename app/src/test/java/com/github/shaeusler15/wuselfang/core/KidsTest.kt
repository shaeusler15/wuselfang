package com.github.shaeusler15.wuselfang.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Kinder-Paket (v0.8.0): Sticker-Vergabe, Tagesüberraschung
 * einmal pro Tag, Podium-Titel für alle, Persistenz-Kodierung.
 */
class KidsTest {

    // 2026-12-24 ist ein Donnerstag; Montag davor = 2026-12-21.
    private val thursday = java.time.LocalDate
        .of(2026, 12, 24).toEpochDay()

    @Test
    fun `erster Fang und Modus geben Sticker nur einmal`() {
        val stats = OwnRoundStats(
            mode = GameModeType.CLASSIC, catches = 2, won = true
        )
        val first = KidLogic.awardRound(
            KidProgress(), stats, thursday
        )
        assertTrue(Sticker.FIRST_CATCH in first.newStickers)
        assertTrue(Sticker.MODE_CLASSIC in first.newStickers)
        assertTrue(Sticker.WINNER in first.newStickers)
        assertEquals(1, first.progress.totalRounds)
        assertEquals(2, first.progress.totalCatches)
        assertEquals(1, first.progress.weekRounds)

        val second = KidLogic.awardRound(
            first.progress, stats, thursday
        )
        assertTrue(second.newStickers.isEmpty())
        assertEquals(2, second.progress.totalRounds)
        assertEquals(4, second.progress.totalCatches)
    }

    @Test
    fun `spezielle Sticker aus Rundenstatistik`() {
        val crown = KidLogic.awardRound(
            KidProgress(),
            OwnRoundStats(
                mode = GameModeType.CROWN,
                crownSteals = 1, crownSeconds = 25.0
            ),
            thursday
        )
        assertTrue(Sticker.CROWN_STEAL in crown.newStickers)
        assertTrue(Sticker.CROWN_TIME in crown.newStickers)

        val bomb = KidLogic.awardRound(
            KidProgress(),
            OwnRoundStats(
                mode = GameModeType.BOMB,
                bombPasses = 2, bombExplosions = 0
            ),
            thursday
        )
        assertTrue(Sticker.BOMB_PASS in bomb.newStickers)
        assertTrue(Sticker.BOMB_SURVIVOR in bomb.newStickers)

        val exploded = KidLogic.awardRound(
            KidProgress(),
            OwnRoundStats(
                mode = GameModeType.BOMB, bombExplosions = 1
            ),
            thursday
        )
        assertFalse(Sticker.BOMB_SURVIVOR in exploded.newStickers)

        val freeze = KidLogic.awardRound(
            KidProgress(),
            OwnRoundStats(mode = GameModeType.FREEZE, frees = 1),
            thursday
        )
        assertTrue(Sticker.RESCUER in freeze.newStickers)
    }

    @Test
    fun `Versteinern Zaehler gesamt Woche und Migration`() {
        // Simon, v0.18.4: Statistik zeigt, wie oft man
        // jemanden versteinert hat.
        val played = KidLogic.awardRound(
            KidProgress(),
            OwnRoundStats(
                mode = GameModeType.FREEZE,
                catches = 3, freezes = 3, frees = 1
            ),
            thursday
        ).progress
        assertEquals(3, played.totalFreezes)
        assertEquals(3, played.weekFreezes)
        // Persistenz-Roundtrip.
        assertEquals(
            played, KidProgress.decode(played.encode())
        )
        // Alte Daten ohne freezes-Feld: Migration auf 0,
        // Rest bleibt.
        val old = KidProgress.decode(
            "rounds=5;catches=9;weekCatches=2"
        )
        assertEquals(0, old.totalFreezes)
        assertEquals(0, old.weekFreezes)
        assertEquals(5, old.totalRounds)
        assertEquals(9, old.totalCatches)
        // Wochenwechsel setzt nur die Woche zurück.
        val nextWeek = KidLogic.rolloverWeek(
            played, KidLogic.weekStart(thursday) + 7
        )
        assertEquals(0, nextWeek.weekFreezes)
        assertEquals(3, nextWeek.totalFreezes)
    }

    @Test
    fun `Beitraege geben Sticker und Wochenzahlen`() {
        val one = KidLogic.awardTasks(KidProgress(), 1, thursday)
        assertTrue(Sticker.TASK_FIRST in one.newStickers)
        assertEquals(1, one.progress.weekTasks)
        val five = KidLogic.awardTasks(one.progress, 4, thursday)
        assertTrue(Sticker.TASK_FIVE in five.newStickers)
        assertEquals(5, five.progress.totalTasks)
        // Null Beiträge ändert nichts.
        assertEquals(
            five.progress,
            KidLogic.awardTasks(five.progress, 0, thursday).progress
        )
    }

    @Test
    fun `Tagesueberraschung nur einmal pro Tag`() {
        val start = KidProgress()
        assertTrue(start.canClaimDailyGift(thursday))
        val gift = KidLogic.claimDailyGift(start, thursday)
        assertNotNull(gift.sticker)
        assertTrue(Sticker.DAILY_GIFT in gift.newStickers)
        assertTrue(gift.sticker in gift.progress.stickers)
        assertFalse(gift.progress.canClaimDailyGift(thursday))

        val again = KidLogic.claimDailyGift(gift.progress, thursday)
        assertNull(again.sticker)
        assertEquals(gift.progress, again.progress)

        // Am nächsten Tag geht es wieder.
        assertTrue(gift.progress.canClaimDailyGift(thursday + 1))
        val next = KidLogic.claimDailyGift(
            gift.progress, thursday + 1
        )
        assertEquals(2, next.progress.giftsOpened)
    }

    @Test
    fun `volles Album gibt Goldstern statt Sticker`() {
        val full = KidProgress(
            stickers = Sticker.entries.toSet()
        )
        val gift = KidLogic.claimDailyGift(full, thursday)
        assertNull(gift.sticker)
        assertEquals(1, gift.progress.goldenStars)
    }

    @Test
    fun `Wochenwechsel setzt Wochenzahlen zurueck`() {
        val monday = KidLogic.weekStart(thursday)
        assertEquals(
            java.time.LocalDate.of(2026, 12, 21).toEpochDay(),
            monday
        )
        val played = KidLogic.awardRound(
            KidProgress(),
            OwnRoundStats(mode = GameModeType.CLASSIC, catches = 3),
            thursday
        ).progress
        assertEquals(3, played.weekCatches)
        val nextWeek = KidLogic.rolloverWeek(played, monday + 7)
        assertEquals(0, nextWeek.weekRounds)
        assertEquals(0, nextWeek.weekCatches)
        // Gesamtzahlen bleiben.
        assertEquals(1, nextWeek.totalRounds)
        assertEquals(3, nextWeek.totalCatches)
    }

    @Test
    fun `jeder Spieler bekommt einen Titel`() {
        val players = listOf(
            PlayerRoundStats("A", score = 100.0, catches = 1),
            PlayerRoundStats("B", score = 80.0, catches = 5),
            PlayerRoundStats("C", score = 60.0, frees = 2),
            PlayerRoundStats("D", score = 40.0, dashes = 9),
            PlayerRoundStats("E", score = 20.0),
            PlayerRoundStats("F", score = 10.0)
        )
        val titles = assignTitles(players, GameModeType.CLASSIC)
        assertEquals(players.size, titles.size)
        assertTrue(titles.all { it.isNotBlank() })
        assertTrue(titles[0].contains("Runden-Star"))
        assertTrue(titles[1].contains("Fang-Profi"))
        assertTrue(titles[2].contains("Retter"))
        assertTrue(titles[3].contains("Flitzer"))
        // Auch ohne Statistik geht niemand leer aus.
        assertTrue(titles[4].isNotBlank())
        assertTrue(titles[5].isNotBlank())
    }

    @Test
    fun `Persistenz-Kodierung rundtrip und Fallback`() {
        val progress = KidProgress(
            displayName = "Mimi",
            stickers = setOf(Sticker.FIRST_CATCH, Sticker.PARTY),
            totalRounds = 7,
            totalCatches = 12,
            totalFreezes = 4,
            totalTasks = 3,
            modesPlayed = setOf(
                GameModeType.CLASSIC, GameModeType.BOMB
            ),
            dailyGiftEpochDay = thursday,
            giftsOpened = 2,
            goldenStars = 1,
            weekStartEpochDay = KidLogic.weekStart(thursday),
            weekRounds = 2,
            weekCatches = 5,
            weekFreezes = 2,
            weekTasks = 1
        )
        assertEquals(progress, KidProgress.decode(progress.encode()))
        assertEquals(KidProgress(), KidProgress.decode(null))
        assertEquals(KidProgress(), KidProgress.decode("kaputt"))
        // Unbekannte Sticker werden ignoriert, Rest bleibt.
        val decoded = KidProgress.decode(
            "stickers=FIRST_CATCH,GALAXIE;rounds=3"
        )
        assertEquals(setOf(Sticker.FIRST_CATCH), decoded.stickers)
        assertEquals(3, decoded.totalRounds)
    }

    @Test
    fun `Sprueche mit Name und Trost`() {
        assertTrue(KidSayings.greeting("Mimi", 0).contains("Mimi"))
        assertTrue(KidSayings.greeting("", 1).contains("Wusel"))
        assertTrue(KidSayings.comfort().contains("Wusel"))
        // V2: kein Druck-Satz mit Aufgabe als Ausweg.
        assertTrue(!KidSayings.comfort().contains("Aufgabe"))
        assertTrue(KidSayings.tapSaying(2).isNotBlank())
    }
}
