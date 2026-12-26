package com.github.shaeusler15.wuselfang.core

import java.time.LocalDate

/**
 * Kinder-Paket „Damit Kinder die App lieben“ (v0.8.0):
 * Stickeralbum, Tagesüberraschung, Podium-Titel für alle,
 * Sprüche der lebendigen Figur und Familien-Wochenzahlen.
 * Reine Logik, persistiert wird in data/KidStore.kt.
 * Kein Shop, kein Geld, kein Streak-Druck.
 */

/** Ein Sticker im Album: Emoji, Name, Hinweis zum Bekommen. */
enum class Sticker(
    val emoji: String,
    val label: String,
    val hint: String
) {
    FIRST_CATCH("🎯", "Erster Fang", "Fange zum ersten Mal jemanden."),
    CATCH_PRO("🐾", "Fang-Profi", "Sammle insgesamt 10 Fänge."),
    WINNER("🏆", "Runden-Star", "Gewinne eine Runde."),
    CROWN_STEAL("👑", "Kronen-Klau", "Klaue die Krone in Kronenklau."),
    CROWN_TIME("✨", "Kronen-Glanz", "Trage die Krone 20 Sekunden in einer Runde."),
    BOMB_PASS("💣", "Bomben-Weitergeber", "Gib die Bombe weiter."),
    BOMB_SURVIVOR("🛡️", "Cool geblieben", "Beende eine Bomben-Runde ohne Explosion bei dir."),
    RESCUER("🦸", "Mutiger Retter", "Befreie einen versteinerten Freund."),
    INFECTOR("🦠", "Ansteckend", "Infiziere jemanden in Infektion."),
    MODE_CLASSIC("🏃", "Klassisch gespielt", "Spiele eine Runde Klassisch."),
    MODE_INFECTION("🤧", "Infektion gespielt", "Spiele eine Runde Infektion."),
    MODE_FREEZE("🗿", "Versteinern gespielt", "Spiele eine Runde Versteinern."),
    MODE_CROWN("👑", "Kronenklau gespielt", "Spiele eine Runde Kronenklau."),
    MODE_BOMB("💥", "Bombenfangen gespielt", "Spiele eine Runde Bombenfangen."),
    PARTY("🎉", "Party-Mix", "Spiele eine Party-Mix-Runde."),
    // Enum-Namen bleiben (Persistenz), Texte sind V2:
    // Beiträge mit Danke, keine Aufgaben-Währung.
    TASK_FIRST("⭐", "Erster Beitrag", "Hilf zum ersten Mal bei einem Beitrag mit. 💛"),
    TASK_FIVE("🌟", "Beitrags-Star", "Hilf insgesamt 5-mal bei Beiträgen mit. 💛"),
    FRIEND_JOINED("👋", "Freund ist da", "Ein Mitspieler tritt per WLAN bei."),
    DAILY_GIFT("🎁", "Tagesüberraschung", "Öffne deine Tagesüberraschung."),
    // Naschen 🍓 (v0.9.0), hinten anhängen.
    SNACK_FIRST("🍓", "Erste Leckerei", "Nasche deine erste Leckerei (Extra Naschen)."),
    SNACK_PRO("🍪", "Nasch-Profi", "Nasche insgesamt 50 Leckereien."),
    GOLD_TREAT("✨", "Gold-Nascher", "Sammle eine Goldbeere oder Torte ein."),
    TREAT_THIEF("🦝", "Item-Klauer", "Klau ein gefallenes besonderes Item."),
    // Lifetime-Punkte (v0.11.0), hinten anhängen.
    LIFETIME_100("🪙", "100 Punkte gesammelt", "Sammle insgesamt 100 Lifetime-Punkte."),
    LIFETIME_1000("💎", "1.000 Punkte gesammelt", "Sammle insgesamt 1.000 Lifetime-Punkte."),
    LIFETIME_10000("👑", "10.000 Punkte gesammelt", "Sammle insgesamt 10.000 Lifetime-Punkte."),
    // Easter Eggs (v0.11.1): Hinweise bewusst vage.
    EGG_SOMERSAULT("🤸", "Purzelbaum", "Finde ein Geheimnis bei deinem Wusel."),
    EGG_CONFETTI("🎊", "Konfetti-Regen", "Finde ein Geheimnis auf der Startseite."),
    EGG_MINI_WUSEL("🐭", "Mini-Wusel gefunden", "Irgendwo huscht etwas Kleines …")
}

/** Eigene Rundenstatistik für Sticker/Titel. */
data class OwnRoundStats(
    val mode: GameModeType,
    val catches: Int = 0,
    /** Versteinerte Mitspieler dieser Runde (v0.18.4). */
    val freezes: Int = 0,
    val frees: Int = 0,
    val crownSteals: Int = 0,
    val crownSeconds: Double = 0.0,
    val bombPasses: Int = 0,
    val bombExplosions: Int = 0,
    val dashes: Int = 0,
    val snacksEaten: Int = 0,
    val treatsCollected: Int = 0,
    val treatsStolen: Int = 0,
    val won: Boolean = false,
    val party: Boolean = false,
    /** Eigene Rundenpunkte fürs Lifetime-Konto. */
    val points: Int = 0
)

/**
 * Fortschritt eines Kindes/Spielers: Sticker, Zähler,
 * Tagesüberraschung und Wochenzahlen (Familien-Übersicht).
 * Pro Kinderprofil bzw. lokal ohne Eltern-Modus.
 */
data class KidProgress(
    val displayName: String = "",
    val stickers: Set<Sticker> = emptySet(),
    val totalRounds: Int = 0,
    val totalCatches: Int = 0,
    /** Insgesamt versteinert (v0.18.4, alte Daten: 0). */
    val totalFreezes: Int = 0,
    val totalTasks: Int = 0,
    val totalSnacks: Int = 0,
    val modesPlayed: Set<GameModeType> = emptySet(),
    /** Epoch-Day der zuletzt geöffneten Tagesüberraschung. */
    val dailyGiftEpochDay: Long = -1,
    val giftsOpened: Int = 0,
    /** Goldsterne, wenn schon alle Sticker gesammelt sind. */
    val goldenStars: Int = 0,
    /** Montag der laufenden Woche (Epoch-Day), -1 = keine. */
    val weekStartEpochDay: Long = -1,
    val weekRounds: Int = 0,
    val weekCatches: Int = 0,
    val weekFreezes: Int = 0,
    val weekTasks: Int = 0,
    /** Lebenszeit-Konto: alle je verdienten Punkte. */
    val lifetimePoints: Long = 0
) {
    fun canClaimDailyGift(todayEpochDay: Long): Boolean =
        dailyGiftEpochDay < todayEpochDay

    /** Kompakte Text-Kodierung für SharedPreferences. */
    fun encode(): String = listOf(
        "name=" + displayName.replace(";", " ").replace("=", " "),
        "stickers=" + stickers.joinToString(",") { it.name },
        "rounds=$totalRounds",
        "catches=$totalCatches",
        "freezes=$totalFreezes",
        "tasks=$totalTasks",
        "snacks=$totalSnacks",
        "modes=" + modesPlayed.joinToString(",") { it.name },
        "giftDay=$dailyGiftEpochDay",
        "gifts=$giftsOpened",
        "stars=$goldenStars",
        "weekStart=$weekStartEpochDay",
        "weekRounds=$weekRounds",
        "weekCatches=$weekCatches",
        "weekFreezes=$weekFreezes",
        "weekTasks=$weekTasks",
        "lifetime=$lifetimePoints"
    ).joinToString(";")

    companion object {
        /** Kaputte/alte Daten ergeben einen frischen Stand. */
        fun decode(text: String?): KidProgress {
            if (text.isNullOrBlank()) return KidProgress()
            val map = text.split(";").mapNotNull { part ->
                val idx = part.indexOf('=')
                if (idx <= 0) null
                else part.substring(0, idx) to part.substring(idx + 1)
            }.toMap()
            fun int(key: String) = map[key]?.toIntOrNull() ?: 0
            fun long(key: String, fallback: Long) =
                map[key]?.toLongOrNull() ?: fallback
            return KidProgress(
                displayName = map["name"] ?: "",
                stickers = (map["stickers"] ?: "")
                    .split(",")
                    .mapNotNull { name ->
                        Sticker.entries.firstOrNull { it.name == name }
                    }.toSet(),
                totalRounds = int("rounds").coerceAtLeast(0),
                totalCatches = int("catches").coerceAtLeast(0),
                // Migration: alte Stände kennen den
                // Versteinern-Zähler noch nicht -> 0.
                totalFreezes = int("freezes").coerceAtLeast(0),
                totalTasks = int("tasks").coerceAtLeast(0),
                totalSnacks = int("snacks").coerceAtLeast(0),
                modesPlayed = (map["modes"] ?: "")
                    .split(",")
                    .mapNotNull { name ->
                        GameModeType.entries
                            .firstOrNull { it.name == name }
                    }.toSet(),
                dailyGiftEpochDay = long("giftDay", -1),
                giftsOpened = int("gifts").coerceAtLeast(0),
                goldenStars = int("stars").coerceAtLeast(0),
                weekStartEpochDay = long("weekStart", -1),
                weekRounds = int("weekRounds").coerceAtLeast(0),
                weekCatches = int("weekCatches").coerceAtLeast(0),
                weekFreezes = int("weekFreezes").coerceAtLeast(0),
                weekTasks = int("weekTasks").coerceAtLeast(0),
                lifetimePoints = long("lifetime", 0)
                    .coerceAtLeast(0)
            )
        }
    }
}

/** Ergebnis einer Vergabe: neuer Stand + neu erhaltene Sticker. */
data class AwardResult(
    val progress: KidProgress,
    val newStickers: List<Sticker> = emptyList()
)

/** Ergebnis der Tagesüberraschung. */
data class DailyGiftResult(
    val progress: KidProgress,
    /** Geschenkter Sticker, null = Goldstern (Album voll). */
    val sticker: Sticker?,
    val newStickers: List<Sticker> = emptyList()
)

object KidLogic {

    /** Montag der Woche, in der [epochDay] liegt. */
    fun weekStart(epochDay: Long): Long {
        val date = LocalDate.ofEpochDay(epochDay)
        return epochDay - (date.dayOfWeek.value - 1)
    }

    /** Wochenzahlen zurücksetzen, wenn eine neue Woche läuft. */
    fun rolloverWeek(
        progress: KidProgress,
        todayEpochDay: Long
    ): KidProgress {
        val start = weekStart(todayEpochDay)
        return if (progress.weekStartEpochDay == start) {
            progress
        } else {
            progress.copy(
                weekStartEpochDay = start,
                weekRounds = 0,
                weekCatches = 0,
                weekFreezes = 0,
                weekTasks = 0
            )
        }
    }

    private fun award(
        progress: KidProgress,
        earned: Collection<Sticker>
    ): AwardResult {
        val fresh = earned.filter { it !in progress.stickers }
        return AwardResult(
            progress = progress.copy(
                stickers = progress.stickers + fresh
            ),
            newStickers = fresh
        )
    }

    /** Nach einer Runde: Zähler + Sticker aus der Statistik. */
    fun awardRound(
        progress: KidProgress,
        stats: OwnRoundStats,
        todayEpochDay: Long
    ): AwardResult {
        val base = rolloverWeek(progress, todayEpochDay)
        val totalCatches = base.totalCatches + stats.catches
        val totalSnacks = base.totalSnacks + stats.snacksEaten
        val lifetimeBefore = base.lifetimePoints
        val lifetimeAfter = LifetimeLogic.add(
            lifetimeBefore, stats.points
        )
        val updated = base.copy(
            lifetimePoints = lifetimeAfter,
            totalRounds = base.totalRounds + 1,
            totalCatches = totalCatches,
            totalFreezes = base.totalFreezes +
                stats.freezes.coerceAtLeast(0),
            totalSnacks = totalSnacks,
            modesPlayed = base.modesPlayed + stats.mode,
            weekRounds = base.weekRounds + 1,
            weekCatches = base.weekCatches + stats.catches,
            weekFreezes = base.weekFreezes +
                stats.freezes.coerceAtLeast(0)
        )
        val earned = mutableListOf<Sticker>()
        if (stats.catches > 0) earned += Sticker.FIRST_CATCH
        if (totalCatches >= 10) earned += Sticker.CATCH_PRO
        if (stats.won) earned += Sticker.WINNER
        if (stats.crownSteals > 0) earned += Sticker.CROWN_STEAL
        if (stats.crownSeconds >= 20.0) earned += Sticker.CROWN_TIME
        if (stats.bombPasses > 0) earned += Sticker.BOMB_PASS
        if (stats.mode == GameModeType.BOMB &&
            stats.bombExplosions == 0
        ) {
            earned += Sticker.BOMB_SURVIVOR
        }
        if (stats.frees > 0) earned += Sticker.RESCUER
        if (stats.mode == GameModeType.INFECTION &&
            stats.catches > 0
        ) {
            earned += Sticker.INFECTOR
        }
        earned += when (stats.mode) {
            GameModeType.CLASSIC -> Sticker.MODE_CLASSIC
            GameModeType.INFECTION -> Sticker.MODE_INFECTION
            GameModeType.FREEZE -> Sticker.MODE_FREEZE
            GameModeType.CROWN -> Sticker.MODE_CROWN
            GameModeType.BOMB -> Sticker.MODE_BOMB
            GameModeType.PARTY -> Sticker.PARTY
        }
        if (stats.party) earned += Sticker.PARTY
        if (stats.snacksEaten > 0) earned += Sticker.SNACK_FIRST
        if (totalSnacks >= 50) earned += Sticker.SNACK_PRO
        if (stats.treatsCollected > 0) earned += Sticker.GOLD_TREAT
        if (stats.treatsStolen > 0) earned += Sticker.TREAT_THIEF
        for (milestone in LifetimeLogic.newMilestones(
            lifetimeBefore, lifetimeAfter
        )) {
            earned += when (milestone) {
                100L -> Sticker.LIFETIME_100
                1_000L -> Sticker.LIFETIME_1000
                else -> Sticker.LIFETIME_10000
            }
        }
        return award(updated, earned)
    }

    /** Gedankte Beiträge (Familienabsprache) zählen + Sticker. */
    fun awardTasks(
        progress: KidProgress,
        count: Int,
        todayEpochDay: Long
    ): AwardResult {
        if (count <= 0) return AwardResult(progress)
        val base = rolloverWeek(progress, todayEpochDay)
        val totalTasks = base.totalTasks + count
        val updated = base.copy(
            totalTasks = totalTasks,
            weekTasks = base.weekTasks + count
        )
        val earned = mutableListOf<Sticker>()
        if (totalTasks >= 1) earned += Sticker.TASK_FIRST
        if (totalTasks >= 5) earned += Sticker.TASK_FIVE
        return award(updated, earned)
    }

    /** Easter Egg entdeckt (v0.11.1). */
    fun awardEasterEgg(
        progress: KidProgress,
        sticker: Sticker
    ): AwardResult = award(progress, listOf(sticker))

    /** Ein echter Mitspieler ist per WLAN beigetreten. */
    fun awardFriendJoined(progress: KidProgress): AwardResult =
        award(progress, listOf(Sticker.FRIEND_JOINED))

    /**
     * Tagesüberraschung öffnen: einmal pro Tag, ohne Druck.
     * Schenkt einen noch fehlenden Sticker (rotierend nach
     * Tag), sonst einen Goldstern. Zweites Öffnen am
     * selben Tag ändert nichts (sticker = null, kein Stern:
     * erkennbar an unverändertem Stand).
     */
    fun claimDailyGift(
        progress: KidProgress,
        todayEpochDay: Long
    ): DailyGiftResult {
        if (!progress.canClaimDailyGift(todayEpochDay)) {
            return DailyGiftResult(progress, sticker = null)
        }
        val missing = Sticker.entries
            .filter { it !in progress.stickers && it != Sticker.DAILY_GIFT }
        val gift = if (missing.isEmpty()) {
            null
        } else {
            missing[(todayEpochDay % missing.size).toInt()
                .let { if (it < 0) it + missing.size else it }]
        }
        var updated = progress.copy(
            dailyGiftEpochDay = todayEpochDay,
            giftsOpened = progress.giftsOpened + 1,
            goldenStars = progress.goldenStars +
                if (gift == null) 1 else 0
        )
        val earned = mutableListOf(Sticker.DAILY_GIFT)
        if (gift != null) earned += gift
        val result = award(updated, earned)
        updated = result.progress
        return DailyGiftResult(
            progress = updated,
            sticker = gift,
            newStickers = result.newStickers
        )
    }
}

/** Rundenstatistik eines Spielers für Podium-Titel. */
data class PlayerRoundStats(
    val name: String,
    val score: Double = 0.0,
    val catches: Int = 0,
    val freezes: Int = 0,
    val frees: Int = 0,
    val crownSeconds: Double = 0.0,
    val crownSteals: Int = 0,
    val bombPasses: Int = 0,
    val bombExplosions: Int = 0,
    val dashes: Int = 0,
    val snacksEaten: Int = 0,
    val treatsCollected: Int = 0
)

/**
 * Jeder gewinnt etwas (v0.8.0): freundlicher Titel für
 * jeden Spieler aus der Rundenstatistik, Bots inklusive.
 * Reihenfolge = Platzierung (Index 0 = Sieger). Besondere
 * Leistungen zuerst und möglichst einmalig, Rest bekommt
 * wechselnde Gute-Laune-Titel – niemand geht leer aus.
 */
fun assignTitles(
    players: List<PlayerRoundStats>,
    mode: GameModeType
): List<String> {
    if (players.isEmpty()) return emptyList()
    val titles = arrayOfNulls<String>(players.size)
    fun give(index: Int, title: String) {
        if (index in players.indices && titles[index] == null) {
            titles[index] = title
        }
    }
    fun bestBy(value: (PlayerRoundStats) -> Double): Int? {
        val best = players.indices.maxByOrNull { value(players[it]) }
            ?: return null
        return if (value(players[best]) > 0.0) best else null
    }
    give(0, "🏆 Runden-Star")
    bestBy { it.freezes.toDouble() }?.let { give(it, "🗿 Stein-Profi") }
    bestBy { it.catches.toDouble() }?.let { give(it, "🎯 Fang-Profi") }
    bestBy { it.frees.toDouble() }?.let { give(it, "🦸 Mutigster Retter") }
    bestBy { it.crownSeconds }?.let { give(it, "👑 Kronen-Star") }
    bestBy { it.crownSteals.toDouble() }
        ?.let { give(it, "✨ Kronen-Klauer") }
    bestBy { it.bombPasses.toDouble() }
        ?.let { give(it, "💣 Bomben-Held") }
    if (mode == GameModeType.BOMB) {
        players.indices
            .firstOrNull { players[it].bombExplosions == 0 }
            ?.let { give(it, "🛡️ Cool geblieben") }
    }
    bestBy { it.snacksEaten.toDouble() }
        ?.let { give(it, "🍓 Nasch-Profi") }
    bestBy { it.treatsCollected.toDouble() }
        ?.let { give(it, "✨ Gold-Nascher") }
    bestBy { it.dashes.toDouble() }
        ?.let { give(it, "💨 Schnellster Flitzer") }
    bestBy { it.score }?.let { give(it, "⭐ Punkte-Sammler") }
    val fallback = listOf(
        "🌈 Gute-Laune-Wusel", "🐾 Pfoten-Profi",
        "💛 Herzens-Wusel", "🎈 Leichtfuß",
        "🍀 Glücks-Wusel", "🌟 Sternen-Flitzer",
        "🧸 Kuschel-Champion", "🚀 Raketen-Wusel"
    )
    var next = 0
    for (i in players.indices) {
        if (titles[i] == null) {
            titles[i] = fallback[next % fallback.size]
            next++
        }
    }
    return titles.map { it ?: fallback[0] }
}

/** Sprüche der lebendigen Figur – kindgerecht, nicht nervig. */
object KidSayings {

    fun greeting(name: String, seed: Long): String {
        val clean = name.ifBlank { "Wusel" }
        val options = listOf(
            "Hi $clean! Bereit zum Flitzen? 💨",
            "Hallo $clean! Heute wird gefangen! 🐾",
            "Hi $clean! Ich hab mich schon warmgehüpft! 🎈",
            "Hallo $clean! Wer fängt heute wen? 👀"
        )
        return options[pick(seed, options.size)]
    }

    val idle: List<String> = listOf(
        "Ich übe schon mal Flitzen … 💨",
        "Fang mich doch! 😜",
        "Heute fühle ich mich superschnell! 🚀",
        "Psst … ich kenne ein Versteck! 🌿",
        "Hüpfen macht gute Laune! 🎈",
        "Wer ist wohl heute der Fänger? 👀",
        "Psst … tipp mich mal ganz oft an! 🤫",
        "Ich träume von Goldbeeren … ✨"
    )

    val tap: List<String> = listOf(
        "Hihi, das kitzelt! 💖",
        "Nochmal! Nochmal! 🎉",
        "Du bist mein Lieblingsmensch! 💛",
        "Wheee! 🌀",
        "Ich mag dich! 🥰"
    )

    fun idleSaying(seed: Long): String = idle[pick(seed, idle.size)]

    fun tapSaying(seed: Long): String = tap[pick(seed, tap.size)]

    fun cheer(name: String): String =
        "Juhu, ${name.ifBlank { "Wusel" }}! Stark gemacht! 🎉"

    fun comfort(): String =
        "Alles gut – morgen ist ein neuer Tag. Dein Wusel ist da 💛"

    private fun pick(seed: Long, size: Int): Int {
        val mod = (seed % size).toInt()
        return if (mod < 0) mod + size else mod
    }
}
