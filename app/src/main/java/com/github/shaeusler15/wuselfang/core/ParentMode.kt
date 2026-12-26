package com.github.shaeusler15.wuselfang.core

import java.security.MessageDigest
import java.util.Base64

/**
 * Eltern-Modus V2 (v0.17.0, Konzept: docs/ELTERN-MODUS-KONZEPT-V2.md).
 *
 * Familienabsprache statt Minuten-Währung. Reine Logik ohne
 * Android-Abhängigkeiten, damit alles unit-testbar ist.
 *
 * Invarianten (auch als Tests):
 * - Basiszeit gehört dem Kind: jeden Tag neu auf den vollen Wert
 *   gesetzt (nie addiert, Minimum 5 Minuten), nie als Strafe
 *   wegnehmbar. [ChildProfile.baseRemainingSeconds] sinkt NUR
 *   durch Spielen ([ParentModeLogic.tick]) und Tageswechsel
 *   ([ParentModeLogic.rolloverDay]) – keine andere öffentliche
 *   Funktion senkt sie, auch [ParentModeLogic.updateChild] nicht
 *   (Basis-/Maximum-Änderungen werden dort abgefangen und gelten
 *   ab morgen bzw. bei Erhöhungen sofort, siehe unten).
 * - Beiträge sind keine Währung und keine Spiel-Bedingung:
 *   erledigt → Feier + „Danke“ der Eltern. Zusatzzeit ist optional
 *   ([ParentModeState.extraTimeEnabled], Default aus) und pro
 *   Beitrag einstellbar ([ChoreTask.extraMinutes], Default 0).
 * - Zusatzzeit verfällt nicht und wird nicht gestrichen; Korrektur
 *   nur auf Zusatzzeit, immer sichtbar im Verlauf. Basiszeit ist
 *   für Korrekturen tabu.
 * - Regeln ändern sich frühestens zum nächsten Tag
 *   ([ChildProfile.pendingBaseMinutes],
 *   [ChildProfile.pendingDailyMaxMinutes]); nur Erhöhungen des
 *   Tagesmaximums wirken sofort.
 * - Tagesmaximum ≥ Basiszeit wird immer erzwungen, sonst wäre die
 *   garantierte Basiszeit eine Lüge.
 * - Session betreten ab 2 Minuten Restzeit, neue Runde solange
 *   > 0, laufende Runde immer zu Ende (UI blockiert nur den
 *   nächsten Start).
 * - Zeit läuft nur beim Spielen („App offen“ ist abgeschafft,
 *   O4); Wusel besuchen, Album und Absprache zählen nie.
 * - PINs nur gesalzen gehasht, Fehlversuche mit Verzögerung.
 * - Alles lokal, kein Konto, keine Cloud, Protokoll unverändert.
 *
 * Übergang zur UI (Slice 2): Die alten Namen [ChildProfile.balanceSeconds],
 * [ChoreTask.minutes] und [ChoreTask.autoApprove] bleiben als
 * Lese-Getter erhalten, sind aber keine Konstruktor-Felder mehr.
 */

enum class ChoreRepeat(val label: String) {
    ONCE("Einmalig"),
    DAILY("Täglich"),
    WEEKLY("Wöchentlich")
}

/** PENDING bedeutet in V2: „erledigt – wartet auf Danke 💛“. */
enum class ChoreStatus { AVAILABLE, PENDING, DONE }

/** Beitrags-Kategorien helfen beim Absprechen und geben Wahl. */
enum class ChoreCategory(val label: String) {
    SELF("Für mich 🙋"),
    HOME("Für uns zuhause 🏠"),
    OTHERS("Für andere 💛")
}

data class ChildProfile(
    val id: String,
    val name: String,
    val figure: FigureConfig = FigureConfig(),
    /** Persönlichkeit des Kindes (nur Verhalten). */
    val personality: Personality = Personality.DEFAULT,
    /**
     * Rest der heutigen Basiszeit in Sekunden, 0…Basiszeit.
     * Sinkt nur durch Spielen und Tageswechsel (Invariante).
     */
    val baseRemainingSeconds: Long = 0,
    /** Zusatzzeit-Reserve in Sekunden, verfällt nicht, nie negativ. */
    val extraBalanceSeconds: Long = 0,
    /** Vereinbarte Basiszeit pro Tag, 5…120 Minuten. */
    val dailyBaseMinutes: Int = ParentModeLogic.DEFAULT_BASE_MINUTES,
    /**
     * Ab morgen gültige Basiszeit, -1 = keine Änderung.
     * Heute bleibt es bei [dailyBaseMinutes] (Vorhersehbarkeit).
     */
    val pendingBaseMinutes: Int = -1,
    /** Tagesmaximum in Minuten, 0 = unbegrenzt, sonst ≥ Basiszeit. */
    val dailyMaxMinutes: Int = 0,
    /** Ab morgen gültiges Tagesmaximum, -1 = keine Änderung. */
    val pendingDailyMaxMinutes: Int = -1,
    /** Heute schon gespielte Sekunden. */
    val usedTodaySeconds: Long = 0,
    /** Heute aus Beiträgen gutgeschriebene Zusatzminuten (Deckel). */
    val extraEarnedTodayMinutes: Int = 0,
    /** Letzter abgerechneter Tag (Epoch-Day), -1 = noch nie. */
    val lastDayEpochDay: Long = -1,
    /** Optionale Kind-PIN (nur Salz + Hash, nie Klartext). */
    val pinSalt: String = "",
    val pinHash: String = "",
    val pinFailCount: Int = 0,
    val pinLockedUntilEpochSec: Long = 0,
    /** Minimaler Verlauf, neueste zuerst, gedeckelt. */
    val history: List<String> = emptyList()
) {
    val hasPin: Boolean get() = pinHash.isNotEmpty()

    /**
     * Übergang V1→V2: Summe aus Basis-Rest + Zusatzzeit.
     * Für die Anzeige besser getrennt zeigen (Basis heute /
     * Zusatzzeit); spielbar ist [ParentModeLogic.effectiveRemainingSeconds].
     */
    val balanceSeconds: Long
        get() = baseRemainingSeconds + extraBalanceSeconds
    val balanceMinutesCeil: Long
        get() = (balanceSeconds + 59) / 60
    val baseMinutesCeil: Long
        get() = (baseRemainingSeconds + 59) / 60
    val extraMinutesCeil: Long
        get() = (extraBalanceSeconds + 59) / 60
}

data class ChoreTask(
    val id: String,
    val childId: String,
    val title: String,
    /**
     * Optionale Zusatzzeit für diesen Beitrag, 0…120, Default 0.
     * Wirkt nur, wenn die Familie Zusatzzeit aktiviert hat.
     * Hausaufgaben bekommen nie Zusatzzeit (O5).
     */
    val extraMinutes: Int = 0,
    val repeat: ChoreRepeat = ChoreRepeat.DAILY,
    /** Vertrauens-Beitrag: Danke kommt automatisch vom Wusel. */
    val autoThanks: Boolean = false,
    val status: ChoreStatus = ChoreStatus.AVAILABLE,
    /** Ab diesem Epoch-Day wieder verfügbar (DONE), -1 = nie/fertig. */
    val nextAvailableEpochDay: Long = -1,
    val category: ChoreCategory = ChoreCategory.HOME,
    /** Vorschlag des Kindes, noch nicht aktiv (Eltern bestätigen). */
    val proposedByChild: Boolean = false,
    /** Seit wann wartet der Beitrag auf Danke, -1 = wartet nicht. */
    val pendingSinceEpochDay: Long = -1,
    /** „Heute nicht“ an diesem Epoch-Day, -1 = nicht weggewischt. */
    val dismissedEpochDay: Long = -1
) {
    /** Übergang V1→V2 (nur lesend): früher Pflicht-Minutenwert. */
    val minutes: Int get() = extraMinutes

    /** Übergang V1→V2 (nur lesend): früher Auto-Genehmigung. */
    val autoApprove: Boolean get() = autoThanks
}

data class ParentModeState(
    val enabled: Boolean = false,
    val parentPinSalt: String = "",
    val parentPinHash: String = "",
    val parentPinFailCount: Int = 0,
    val parentPinLockedUntilEpochSec: Long = 0,
    val children: List<ChildProfile> = emptyList(),
    val tasks: List<ChoreTask> = emptyList(),
    /**
     * Wann die Zeit läuft. In V2 immer nur beim Spielen (O4);
     * das Feld bleibt für den Codec lesbar, die Logik ignoriert
     * APP_OPEN und die Migration stellt auf PLAYING_ONLY um.
     */
    val timeCountMode: TimeCountMode = TimeCountMode.PLAYING_ONLY,
    /** Zusatzzeit für Beiträge (Familien-Einstellung, Default aus). */
    val extraTimeEnabled: Boolean = false,
    /** Tagesdeckel für Zusatzzeit aus Beiträgen in Minuten. */
    val extraDailyCapMinutes: Int =
        ParentModeLogic.DEFAULT_EXTRA_DAILY_CAP_MINUTES,
    /** Freundliche Beitrags-Erinnerung in der App (Default an). */
    val remindersEnabled: Boolean = true,
    /** Wöchentlicher Familien-Review wird angeboten (Default an). */
    val weeklyReviewEnabled: Boolean = true,
    /** 1 = altes Modell (migriert), 2 = Familienabsprache. */
    val agreementVersion: Int = 2,
    /** Letzter Wochen-Review (Epoch-Day), -1 = noch nie. */
    val lastWeeklyReviewEpochDay: Long = -1,
    /** True, wenn die Daten aus V1 migriert wurden (Hinweis-Flag). */
    val migratedFromV1: Boolean = false
) {
    val hasParentPin: Boolean get() = parentPinHash.isNotEmpty()
    fun child(id: String?): ChildProfile? = children.firstOrNull { it.id == id }
    fun tasksFor(childId: String): List<ChoreTask> =
        tasks.filter { it.childId == childId }
    val pendingTasks: List<ChoreTask>
        get() = tasks.filter { it.status == ChoreStatus.PENDING }
    /** Vorschläge des Kindes, die auf Bestätigung warten. */
    val proposedTasks: List<ChoreTask>
        get() = tasks.filter { it.proposedByChild }
}

/**
 * Beitrags-Vorlagen (ein Tipp statt Formular, gegen Eltern-Aufwand).
 * Kein Preis-Etikett: [suggestedExtraMinutes] ist nur ein
 * Vorschlagswert, der erscheint, wenn Zusatzzeit aktiv ist und
 * Eltern ihn übernehmen. Standard beim Anlegen ist 0.
 * Hausaufgaben schlagen nie Zusatzzeit vor (O5).
 */
data class ChoreTemplate(
    val title: String,
    val suggestedExtraMinutes: Int,
    val repeat: ChoreRepeat,
    val category: ChoreCategory = ChoreCategory.HOME
) {
    /** Übergang V1→V2 (nur lesend). */
    val minutes: Int get() = suggestedExtraMinutes

    /**
     * Beitrag aus der Vorlage. Zusatzzeit nur, wenn die Familie
     * sie ausdrücklich übernimmt ([withSuggestedExtra]).
     */
    fun toTask(
        id: String, childId: String, withSuggestedExtra: Boolean = false
    ): ChoreTask = ChoreTask(
        id = id,
        childId = childId,
        title = title,
        extraMinutes = if (withSuggestedExtra &&
            !ParentModeLogic.isHomeworkTitle(title)
        ) {
            suggestedExtraMinutes
        } else {
            0
        },
        repeat = repeat,
        category = category
    )
}

val CHORE_TEMPLATES: List<ChoreTemplate> = listOf(
    ChoreTemplate("Zimmer aufräumen 🧸", 15, ChoreRepeat.DAILY, ChoreCategory.SELF),
    ChoreTemplate("Zähne putzen 🪥", 5, ChoreRepeat.DAILY, ChoreCategory.SELF),
    ChoreTemplate("Hausaufgaben 📚", 0, ChoreRepeat.DAILY, ChoreCategory.SELF),
    ChoreTemplate("Tisch decken 🍽️", 10, ChoreRepeat.DAILY, ChoreCategory.HOME),
    ChoreTemplate("Müll rausbringen 🗑️", 10, ChoreRepeat.DAILY, ChoreCategory.HOME),
    ChoreTemplate(
        "Spülmaschine ausräumen 🍶", 15, ChoreRepeat.DAILY, ChoreCategory.HOME
    ),
    ChoreTemplate("Wäsche in den Korb 🧺", 10, ChoreRepeat.WEEKLY, ChoreCategory.SELF),
    ChoreTemplate("Pflanzen gießen 🌱", 10, ChoreRepeat.WEEKLY, ChoreCategory.HOME),
    ChoreTemplate("Schuhe putzen 👟", 10, ChoreRepeat.WEEKLY, ChoreCategory.SELF),
    ChoreTemplate(
        "Etwas Nettes für andere 💛", 15, ChoreRepeat.ONCE, ChoreCategory.OTHERS
    )
)

enum class TimeWarning { NONE, FIVE_MINUTES, ONE_MINUTE, EMPTY }

/**
 * Wann läuft die Spielzeit? In V2 ist „App offen“ abgeschafft
 * (O4); der Wert bleibt nur lesbar, damit alte Daten migrieren
 * und die UI ihn nicht mehr anbietet.
 */
enum class TimeCountMode(val label: String) {
    PLAYING_ONLY("Nur beim Spielen 🎮"),
    APP_OPEN("Solange die App offen ist 📱")
}

/** Wo befindet sich die App gerade? Für die Timer-Regel. */
enum class TimerScreenKind {
    /** Spiel-Screens: Erstellen, Beitreten, Training/Arena, Podium. */
    SESSION,
    /** Menüs, Figur-Editor, Absprache-Ansicht (zählt nie). */
    APP,
    /** Eltern-/Familienbereich inkl. PIN-Gate (zählt nie). */
    PARENT,
    /** Profilauswahl, kein Kind aktiv (zählt nie). */
    PICKER
}

/** Welche PIN ein Profilwechsel verlangt. */
enum class SwitchPinKind { CHILD, PARENT }

object ParentModeLogic {

    /** Mindestrestzeit zum Betreten einer Session (2 Minuten, O2). */
    const val MIN_SESSION_SECONDS = 120L

    /** Zusatzzeit-Deckel: 600 Minuten = 10 Stunden. */
    const val MAX_EXTRA_SECONDS = 600L * 60

    /** Übergang V1→V2: früher Guthaben-Deckel, jetzt Zusatzzeit. */
    const val MAX_BALANCE_SECONDS = MAX_EXTRA_SECONDS

    const val MIN_BASE_MINUTES = 5
    const val DEFAULT_BASE_MINUTES = 10
    const val MAX_BASE_MINUTES = 120
    const val MAX_DAILY_MAX_MINUTES = 480
    const val MAX_EXTRA_MINUTES_PER_TASK = 120
    const val DEFAULT_EXTRA_DAILY_CAP_MINUTES = 30
    const val MAX_HISTORY = 30
    const val GIFT_MINUTES = 15

    /** Hausaufgaben sind keine Familienleistung gegen Spielzeit (O5). */
    fun isHomeworkTitle(title: String): Boolean =
        title.contains("Hausaufgaben", ignoreCase = true)

    // ---------- PIN ----------

    fun isValidPin(pin: String): Boolean =
        pin.length in 4..6 && pin.all { it.isDigit() }

    /** Gesalzener SHA-256-Hash als Hex (PIN nie im Klartext speichern). */
    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, salt: String, hash: String): Boolean {
        if (hash.isEmpty() || !isValidPin(pin)) return false
        // Konstantzeit-Vergleich, damit Timing nichts verrät.
        return MessageDigest.isEqual(
            hashPin(pin, salt).toByteArray(Charsets.UTF_8),
            hash.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Verzögerung nach Fehlversuchen: die ersten zwei sind frei
     * (Vertipper), ab dem dritten 30 s, verdoppelnd bis 5 Minuten.
     * Raten wird teuer, Abgucken bleibt Erziehungssache.
     */
    fun lockSecondsForFailCount(failCount: Int): Long = when {
        failCount < 3 -> 0
        else -> minOf(30L shl (failCount - 3).coerceAtMost(4), 300L)
    }

    fun setParentPin(
        state: ParentModeState, pin: String, salt: String
    ): ParentModeState {
        if (!isValidPin(pin)) return state
        return state.copy(
            parentPinSalt = salt,
            parentPinHash = hashPin(pin, salt),
            parentPinFailCount = 0,
            parentPinLockedUntilEpochSec = 0
        )
    }

    fun registerParentPinFailure(
        state: ParentModeState, nowEpochSec: Long
    ): ParentModeState {
        val fails = state.parentPinFailCount + 1
        return state.copy(
            parentPinFailCount = fails,
            parentPinLockedUntilEpochSec =
                nowEpochSec + lockSecondsForFailCount(fails)
        )
    }

    fun registerParentPinSuccess(state: ParentModeState): ParentModeState =
        state.copy(parentPinFailCount = 0, parentPinLockedUntilEpochSec = 0)

    fun parentPinLockedSeconds(
        state: ParentModeState, nowEpochSec: Long
    ): Long = (state.parentPinLockedUntilEpochSec - nowEpochSec)
        .coerceAtLeast(0)

    fun setChildPin(
        state: ParentModeState, childId: String, pin: String?, salt: String
    ): ParentModeState {
        if (pin != null && !isValidPin(pin)) return state
        return updateChild(state, childId) { child ->
            if (pin == null) {
                child.copy(pinSalt = "", pinHash = "", pinFailCount = 0,
                    pinLockedUntilEpochSec = 0)
            } else {
                child.copy(pinSalt = salt, pinHash = hashPin(pin, salt),
                    pinFailCount = 0, pinLockedUntilEpochSec = 0)
            }
        }
    }

    fun registerChildPinFailure(
        state: ParentModeState, childId: String, nowEpochSec: Long
    ): ParentModeState = updateChild(state, childId) { child ->
        val fails = child.pinFailCount + 1
        child.copy(
            pinFailCount = fails,
            pinLockedUntilEpochSec = nowEpochSec + lockSecondsForFailCount(fails)
        )
    }

    fun registerChildPinSuccess(
        state: ParentModeState, childId: String
    ): ParentModeState = updateChild(state, childId) {
        it.copy(pinFailCount = 0, pinLockedUntilEpochSec = 0)
    }

    // ---------- Kinderprofile ----------

    /**
     * Kind anlegen: Basiszeit ist heute voll da, damit kein Kind
     * mit einem Null-Tag startet. Mitgegebene Zusatzzeit bleibt.
     */
    fun addChild(
        state: ParentModeState, child: ChildProfile, todayEpochDay: Long
    ): ParentModeState {
        val base = child.dailyBaseMinutes
            .coerceIn(MIN_BASE_MINUTES, MAX_BASE_MINUTES)
        val prepared = child.copy(
            name = child.name.trim().take(16).ifEmpty { "Wusel" },
            baseRemainingSeconds = base * 60L,
            extraBalanceSeconds = child.extraBalanceSeconds
                .coerceIn(0, MAX_EXTRA_SECONDS),
            dailyBaseMinutes = base,
            pendingBaseMinutes = -1,
            dailyMaxMinutes = child.dailyMaxMinutes
                .coerceIn(0, MAX_DAILY_MAX_MINUTES),
            pendingDailyMaxMinutes = -1,
            usedTodaySeconds = 0,
            extraEarnedTodayMinutes = 0,
            lastDayEpochDay = todayEpochDay,
            history = (listOf(
                "🌅 Basiszeit für heute: $base Minuten"
            ) + child.history).take(MAX_HISTORY)
        ).sanitized()
        return state.copy(children = state.children + prepared)
    }

    /**
     * Kind ändern (UI-Weg). Schützt die Invarianten, auch wenn die
     * UI Felder direkt setzt:
     * - Eine geänderte [ChildProfile.dailyBaseMinutes] gilt erst
     *   ab morgen ([ChildProfile.pendingBaseMinutes]); heute und
     *   die heutige Basiszeit bleiben unverändert. Zurück auf den
     *   heutigen Wert löscht die geplante Änderung.
     * - Ein gesenktes Tagesmaximum (oder erstmals ein Maximum
     *   statt „unbegrenzt“) gilt ab morgen; Erhöhungen und
     *   „unbegrenzt“ wirken sofort.
     * - [ChildProfile.baseRemainingSeconds] wird hier nie gesenkt
     *   (nur [tick] und [rolloverDay] dürfen das).
     */
    fun updateChild(
        state: ParentModeState, childId: String,
        transform: (ChildProfile) -> ChildProfile
    ): ParentModeState = state.copy(
        children = state.children.map { old ->
            if (old.id != childId) {
                old
            } else {
                var changed = transform(old)
                if (changed.dailyBaseMinutes != old.dailyBaseMinutes) {
                    val wanted = changed.dailyBaseMinutes
                        .coerceIn(MIN_BASE_MINUTES, MAX_BASE_MINUTES)
                    changed = changed.copy(
                        dailyBaseMinutes = old.dailyBaseMinutes,
                        pendingBaseMinutes =
                            if (wanted == old.dailyBaseMinutes) -1 else wanted
                    )
                }
                if (changed.dailyMaxMinutes != old.dailyMaxMinutes) {
                    changed = applyDailyMaxChange(old, changed)
                }
                if (changed.baseRemainingSeconds < old.baseRemainingSeconds) {
                    changed = changed.copy(
                        baseRemainingSeconds = old.baseRemainingSeconds
                    )
                }
                changed.sanitized()
            }
        }
    )

    /** Tagesmaximum-Änderung mit „ab morgen“-Regel (siehe updateChild). */
    private fun applyDailyMaxChange(
        old: ChildProfile, changed: ChildProfile
    ): ChildProfile {
        val wanted = changed.dailyMaxMinutes
            .coerceIn(0, MAX_DAILY_MAX_MINUTES)
        val tomorrowBase = changed.pendingBaseMinutes
            .takeIf { it >= 0 } ?: old.dailyBaseMinutes
        return when {
            // Unbegrenzt ist immer eine Erhöhung: sofort.
            wanted == 0 -> changed.copy(
                dailyMaxMinutes = 0, pendingDailyMaxMinutes = -1
            )
            // Erstmals ein Maximum statt unbegrenzt: Einschränkung,
            // gilt ab morgen, heute bleibt unbegrenzt.
            old.dailyMaxMinutes == 0 -> changed.copy(
                dailyMaxMinutes = 0,
                pendingDailyMaxMinutes = maxOf(wanted, tomorrowBase)
            )
            // Erhöhung (oder gleich): sofort, geplante Senkung weg.
            wanted >= old.dailyMaxMinutes -> changed.copy(
                dailyMaxMinutes = wanted, pendingDailyMaxMinutes = -1
            )
            // Senkung: ab morgen, heute bleibt das alte Maximum.
            else -> {
                val pending = maxOf(wanted, tomorrowBase)
                changed.copy(
                    dailyMaxMinutes = old.dailyMaxMinutes,
                    pendingDailyMaxMinutes =
                        if (pending == old.dailyMaxMinutes) -1 else pending
                )
            }
        }
    }

    /** Interner Weg für Logik, die Basis senken darf (tick/rollover). */
    private fun replaceChild(
        state: ParentModeState, child: ChildProfile
    ): ParentModeState = state.copy(
        children = state.children.map {
            if (it.id == child.id) child.sanitized() else it
        }
    )

    fun removeChild(state: ParentModeState, childId: String): ParentModeState =
        state.copy(
            children = state.children.filter { it.id != childId },
            tasks = state.tasks.filter { it.childId != childId }
        )

    /**
     * Werte in gültige Bereiche bringen. Achtung: Der Basis-Rest
     * darf größer sein als eine für morgen geplante kleinere
     * Basiszeit – gedeckelt wird nur auf die heute gültige.
     * Das Tagesmaximum wird auf mindestens die Basiszeit angehoben.
     */
    private fun ChildProfile.sanitized(): ChildProfile {
        val base = dailyBaseMinutes.coerceIn(MIN_BASE_MINUTES, MAX_BASE_MINUTES)
        val pendingBase = pendingBaseMinutes
            .takeIf { it >= 0 }
            ?.coerceIn(MIN_BASE_MINUTES, MAX_BASE_MINUTES)
            ?.takeIf { it != base }
            ?: -1
        val tomorrowBase = if (pendingBase >= 0) pendingBase else base
        val max = dailyMaxMinutes.coerceIn(0, MAX_DAILY_MAX_MINUTES)
            .let { if (it in 1 until base) base else it }
        val pendingMax = pendingDailyMaxMinutes
            .takeIf { it >= 0 }
            ?.coerceIn(0, MAX_DAILY_MAX_MINUTES)
            ?.let { if (it in 1 until tomorrowBase) tomorrowBase else it }
            ?.takeIf { it != max }
            ?: -1
        return copy(
            // Kein trim: sonst frisst das Namensfeld Leerzeichen beim Tippen.
            name = name.take(16),
            baseRemainingSeconds =
                baseRemainingSeconds.coerceIn(0, base * 60L),
            extraBalanceSeconds =
                extraBalanceSeconds.coerceIn(0, MAX_EXTRA_SECONDS),
            dailyBaseMinutes = base,
            pendingBaseMinutes = pendingBase,
            dailyMaxMinutes = max,
            pendingDailyMaxMinutes = pendingMax,
            usedTodaySeconds = usedTodaySeconds.coerceAtLeast(0),
            extraEarnedTodayMinutes = extraEarnedTodayMinutes.coerceAtLeast(0),
            history = history.take(MAX_HISTORY)
        )
    }

    /**
     * Basiszeit ändern: gilt ab morgen, heute bleibt es wie
     * abgemacht. Gleicher Wert wie heute löscht eine geplante
     * Änderung. Die UI sagt dazu: „Ab morgen: X Minuten
     * Basiszeit. Heute bleibt es bei Y.“
     */
    fun setDailyBaseMinutes(
        state: ParentModeState, childId: String, minutes: Int
    ): ParentModeState {
        val child = state.child(childId) ?: return state
        val wanted = minutes.coerceIn(MIN_BASE_MINUTES, MAX_BASE_MINUTES)
        return replaceChild(
            state,
            child.copy(
                pendingBaseMinutes =
                    if (wanted == child.dailyBaseMinutes) -1 else wanted
            )
        )
    }

    /**
     * Tagesmaximum ändern (0 = unbegrenzt): Erhöhungen sofort,
     * Senkungen und ein erstmals gesetztes Maximum ab morgen.
     * Werte unter der Basiszeit werden auf sie angehoben.
     */
    fun setDailyMaxMinutes(
        state: ParentModeState, childId: String, minutes: Int
    ): ParentModeState {
        val child = state.child(childId) ?: return state
        val changed = applyDailyMaxChange(
            child, child.copy(dailyMaxMinutes = minutes)
        )
        return replaceChild(state, changed)
    }

    // ---------- Tageswechsel ----------

    /**
     * Neuer Tag: Basiszeit wird auf den vereinbarten Wert
     * zurückgesetzt (nicht addiert, verpasste Tage summieren
     * sich nicht), geplante Regeländerungen werden gültig,
     * Tagesverbrauch und Zusatzzeit-Deckel starten neu,
     * wiederkehrende erledigte Beiträge sind wieder offen.
     *
     * „Wartet auf Danke“ bleibt bestehen – ein Danke darf auch
     * morgen kommen. Ehrlich benannt: Mit einem Status pro
     * Beitrag wird ein täglicher Beitrag erst nach dem Danke
     * (und seiner Wiederholungsfrist ab Danke-Tag) wieder offen;
     * solange er wartet, gibt es keinen zweiten gleichen Beitrag
     * für heute. „Heute nicht“ verfällt implizit über das Datum.
     * Idempotent über [ChildProfile.lastDayEpochDay].
     */
    fun rolloverDay(
        state: ParentModeState, todayEpochDay: Long
    ): ParentModeState {
        var changed = false
        val children = state.children.map { child ->
            if (child.lastDayEpochDay >= todayEpochDay) {
                child
            } else {
                changed = true
                val base = (child.pendingBaseMinutes.takeIf { it >= 0 }
                    ?: child.dailyBaseMinutes)
                    .coerceIn(MIN_BASE_MINUTES, MAX_BASE_MINUTES)
                val max = (child.pendingDailyMaxMinutes.takeIf { it >= 0 }
                    ?: child.dailyMaxMinutes)
                    .coerceIn(0, MAX_DAILY_MAX_MINUTES)
                    .let { if (it in 1 until base) base else it }
                child.copy(
                    baseRemainingSeconds = base * 60L,
                    dailyBaseMinutes = base,
                    pendingBaseMinutes = -1,
                    dailyMaxMinutes = max,
                    pendingDailyMaxMinutes = -1,
                    usedTodaySeconds = 0,
                    extraEarnedTodayMinutes = 0,
                    lastDayEpochDay = todayEpochDay,
                    history = (listOf(
                        "🌅 Basiszeit für heute: $base Minuten"
                    ) + child.history).take(MAX_HISTORY)
                ).sanitized()
            }
        }
        val tasks = state.tasks.map { task ->
            if (task.status == ChoreStatus.DONE &&
                task.nextAvailableEpochDay in 0..todayEpochDay
            ) {
                changed = true
                task.copy(
                    status = ChoreStatus.AVAILABLE,
                    nextAvailableEpochDay = -1,
                    dismissedEpochDay = -1
                )
            } else {
                task
            }
        }
        return if (changed) {
            state.copy(children = children, tasks = tasks)
        } else {
            state
        }
    }

    // ---------- Beiträge ----------

    private fun ChoreTask.cleaned(): ChoreTask = copy(
        title = title.trim().take(48).ifEmpty { "Beitrag" },
        extraMinutes = if (isHomeworkTitle(title) || proposedByChild) {
            0
        } else {
            extraMinutes.coerceIn(0, MAX_EXTRA_MINUTES_PER_TASK)
        }
    )

    /** Beitrag anlegen (Eltern-Weg, sofort aktiv). */
    fun addTask(state: ParentModeState, task: ChoreTask): ParentModeState {
        if (state.child(task.childId) == null) return state
        val clean = task.copy(
            proposedByChild = false,
            status = ChoreStatus.AVAILABLE,
            nextAvailableEpochDay = -1,
            pendingSinceEpochDay = -1,
            dismissedEpochDay = -1
        ).cleaned()
        return state.copy(tasks = state.tasks + clean)
    }

    fun removeTask(state: ParentModeState, taskId: String): ParentModeState =
        state.copy(tasks = state.tasks.filter { it.id != taskId })

    fun updateTask(
        state: ParentModeState, taskId: String,
        transform: (ChoreTask) -> ChoreTask
    ): ParentModeState = state.copy(
        tasks = state.tasks.map { task ->
            if (task.id == taskId) {
                val changed = transform(task)
                changed.copy(
                    title = changed.title.take(48),
                    extraMinutes = if (isHomeworkTitle(changed.title) ||
                        changed.proposedByChild
                    ) {
                        0
                    } else {
                        changed.extraMinutes
                            .coerceIn(0, MAX_EXTRA_MINUTES_PER_TASK)
                    }
                )
            } else {
                task
            }
        }
    )

    /**
     * Kind schlägt einen eigenen Beitrag vor („Ich möchte …“).
     * Er ist erst aktiv, wenn Eltern ihn bestätigen; Zusatzzeit
     * gibt es für Vorschläge nie automatisch.
     */
    fun proposeTask(state: ParentModeState, task: ChoreTask): ParentModeState {
        if (state.child(task.childId) == null) return state
        val clean = task.copy(
            proposedByChild = true,
            extraMinutes = 0,
            status = ChoreStatus.AVAILABLE,
            nextAvailableEpochDay = -1,
            pendingSinceEpochDay = -1,
            dismissedEpochDay = -1
        ).cleaned()
        return state.copy(tasks = state.tasks + clean)
    }

    /** Eltern: „Abgemacht 🤝“ – Vorschlag wird aktiver Beitrag. */
    fun confirmProposal(
        state: ParentModeState, taskId: String
    ): ParentModeState = state.copy(tasks = state.tasks.map {
        if (it.id == taskId && it.proposedByChild) {
            it.copy(proposedByChild = false, status = ChoreStatus.AVAILABLE)
        } else {
            it
        }
    })

    /** Eltern: „Lieber nicht“ – Vorschlag verschwindet, kein Verlauf. */
    fun rejectProposal(
        state: ParentModeState, taskId: String
    ): ParentModeState = state.copy(
        tasks = state.tasks.filter {
            !(it.id == taskId && it.proposedByChild)
        }
    )

    /**
     * Kind markiert erledigt: Feier sofort (UI), danach wartet
     * der Beitrag auf „Danke“. Vertrauens-Beiträge danken sofort
     * automatisch. Vorschläge kann das Kind nicht erledigen.
     */
    fun markDone(
        state: ParentModeState, taskId: String, todayEpochDay: Long
    ): ParentModeState {
        val task = state.tasks.firstOrNull { it.id == taskId } ?: return state
        if (task.status != ChoreStatus.AVAILABLE || task.proposedByChild) {
            return state
        }
        return if (task.autoThanks) {
            creditTask(state, task, todayEpochDay)
        } else {
            state.copy(tasks = state.tasks.map {
                if (it.id == taskId) {
                    it.copy(
                        status = ChoreStatus.PENDING,
                        pendingSinceEpochDay = todayEpochDay,
                        dismissedEpochDay = -1
                    )
                } else {
                    it
                }
            })
        }
    }

    /**
     * „Doch nicht“: Kind nimmt das Erledigt zurück, solange kein
     * Danke kam. Kein Verlauf, keine Kosten.
     */
    fun undoMarkDone(state: ParentModeState, taskId: String): ParentModeState =
        state.copy(tasks = state.tasks.map {
            if (it.id == taskId && it.status == ChoreStatus.PENDING) {
                it.copy(
                    status = ChoreStatus.AVAILABLE,
                    pendingSinceEpochDay = -1
                )
            } else {
                it
            }
        })

    /**
     * „Heute nicht“: erlaubte Antwort auf die Erinnerung, ohne
     * Begründungspflicht, ohne Verlauf, ohne Konsequenz außer:
     * heute kein Danke für diesen Beitrag. Morgen zählt er wieder.
     */
    fun dismissToday(
        state: ParentModeState, taskId: String, todayEpochDay: Long
    ): ParentModeState = state.copy(tasks = state.tasks.map {
        if (it.id == taskId && it.status == ChoreStatus.AVAILABLE &&
            !it.proposedByChild
        ) {
            it.copy(dismissedEpochDay = todayEpochDay)
        } else {
            it
        }
    })

    /** Eltern sagen „Danke! 💛“: Beitrag erledigt, ggf. Zusatzzeit. */
    fun thank(
        state: ParentModeState, taskId: String, todayEpochDay: Long
    ): ParentModeState {
        val task = state.tasks.firstOrNull { it.id == taskId } ?: return state
        if (task.status != ChoreStatus.PENDING) return state
        return creditTask(state, task, todayEpochDay)
    }

    /** Übergang V1→V2: früher „genehmigen“, jetzt [thank]. */
    fun approve(
        state: ParentModeState, taskId: String, todayEpochDay: Long
    ): ParentModeState = thank(state, taskId, todayEpochDay)

    /** Allen wartenden Beiträgen auf einmal danken. */
    fun thankAll(
        state: ParentModeState, todayEpochDay: Long
    ): ParentModeState = state.pendingTasks.fold(state) { acc, task ->
        thank(acc, task.id, todayEpochDay)
    }

    /** Übergang V1→V2: früher „alle genehmigen“, jetzt [thankAll]. */
    fun approveAll(
        state: ParentModeState, todayEpochDay: Long
    ): ParentModeState = thankAll(state, todayEpochDay)

    /**
     * „Noch nicht ganz – schau noch einmal“: Beitrag wieder offen,
     * kostet nichts, kein Verlaufseintrag, keine Feier wird
     * rückwirkend gelöscht.
     */
    fun notQuiteYet(state: ParentModeState, taskId: String): ParentModeState =
        state.copy(tasks = state.tasks.map {
            if (it.id == taskId && it.status == ChoreStatus.PENDING) {
                it.copy(
                    status = ChoreStatus.AVAILABLE,
                    pendingSinceEpochDay = -1
                )
            } else {
                it
            }
        })

    /** Übergang V1→V2: früher „ablehnen“, jetzt [notQuiteYet]. */
    fun reject(state: ParentModeState, taskId: String): ParentModeState =
        notQuiteYet(state, taskId)

    /**
     * Danke verbuchen: Verlauf immer („💛 Danke für …“).
     * Zusatzzeit nur, wenn die Familie sie aktiviert hat, der
     * Beitrag welche trägt und es keine Hausaufgaben sind –
     * gedeckelt durch den Tagesdeckel (zählt auf den Danke-Tag)
     * und den Zusatzzeit-Höchststand. Ist der Deckel erreicht,
     * wird trotzdem gedankt, nur ohne weitere Minuten.
     * Die Wiederholungsfrist läuft ab dem Danke-Tag.
     */
    private fun creditTask(
        state: ParentModeState, task: ChoreTask, todayEpochDay: Long
    ): ParentModeState {
        val nextAvailable = when (task.repeat) {
            ChoreRepeat.ONCE -> -1L
            ChoreRepeat.DAILY -> todayEpochDay + 1
            ChoreRepeat.WEEKLY -> todayEpochDay + 7
        }
        var result = state.copy(tasks = state.tasks.map {
            if (it.id == task.id) {
                it.copy(
                    status = ChoreStatus.DONE,
                    nextAvailableEpochDay = nextAvailable,
                    pendingSinceEpochDay = -1,
                    dismissedEpochDay = -1
                )
            } else {
                it
            }
        })
        val child = result.child(task.childId) ?: return result
        var grantMinutes = 0
        if (state.extraTimeEnabled && task.extraMinutes > 0 &&
            !isHomeworkTitle(task.title)
        ) {
            val capLeft = (state.extraDailyCapMinutes -
                child.extraEarnedTodayMinutes).coerceAtLeast(0)
            val roomMinutes =
                ((MAX_EXTRA_SECONDS - child.extraBalanceSeconds) / 60)
                    .coerceAtLeast(0).toInt()
            grantMinutes = minOf(task.extraMinutes, capLeft, roomMinutes)
        }
        val entries = mutableListOf<String>()
        if (grantMinutes > 0) {
            entries += "+$grantMinutes Min. Zusatzzeit – " +
                "danke für „${task.title}“ ⭐"
        }
        entries += "💛 Danke für „${task.title}“"
        result = replaceChild(
            result,
            child.copy(
                extraBalanceSeconds = child.extraBalanceSeconds +
                    grantMinutes * 60L,
                extraEarnedTodayMinutes =
                    child.extraEarnedTodayMinutes + grantMinutes,
                history = (entries + child.history).take(MAX_HISTORY)
            )
        )
        return result
    }

    /**
     * Zusatzzeit gutschreiben (Deckel beachten, Verlauf schreiben).
     * Basiszeit wird hier nie angefasst; negative Werte geben nichts.
     */
    fun creditMinutes(
        state: ParentModeState, childId: String, minutes: Int,
        historyEntry: String
    ): ParentModeState {
        val child = state.child(childId) ?: return state
        val credited = minOf(
            minutes.coerceAtLeast(0) * 60L,
            MAX_EXTRA_SECONDS - child.extraBalanceSeconds
        ).coerceAtLeast(0)
        return replaceChild(
            state,
            child.copy(
                extraBalanceSeconds = child.extraBalanceSeconds + credited,
                history = (listOf(historyEntry) + child.history)
                    .take(MAX_HISTORY)
            )
        )
    }

    /** Zeit schenken (+15-Minuten-Knopf) landet in der Zusatzzeit. */
    fun giftMinutes(
        state: ParentModeState, childId: String,
        minutes: Int = GIFT_MINUTES
    ): ParentModeState = creditMinutes(
        state, childId, minutes, "🎁 +$minutes Min. Zusatzzeit geschenkt"
    )

    /**
     * Eltern-Korrektur nur auf Zusatzzeit (z. B. Versehen
     * ausgleichen), nie unter 0, immer im Verlauf sichtbar.
     * Basiszeit ist tabu und bleibt unverändert.
     */
    fun adjustMinutes(
        state: ParentModeState, childId: String, deltaMinutes: Int
    ): ParentModeState {
        val child = state.child(childId) ?: return state
        val label = if (deltaMinutes >= 0) {
            "+$deltaMinutes Min. Zusatzzeit-Korrektur ✏️"
        } else {
            "$deltaMinutes Min. Zusatzzeit-Korrektur ✏️"
        }
        return replaceChild(
            state,
            child.copy(
                extraBalanceSeconds = (child.extraBalanceSeconds +
                    deltaMinutes * 60L).coerceIn(0, MAX_EXTRA_SECONDS),
                history = (listOf(label) + child.history).take(MAX_HISTORY)
            )
        )
    }

    // ---------- Absprache / Review / Erinnerung ----------

    /**
     * Absprache-Karte in Kindersprache, jederzeit einsehbar
     * („Unsere Absprache“). Nennt Basiszeit, Beiträge und die
     * Runde-zu-Ende-Regel; keine verbotenen Wörter (verdienen,
     * Guthaben, gesperrt, Strafe).
     */
    fun agreementText(state: ParentModeState, child: ChildProfile): String {
        val contributions = state.tasksFor(child.id)
            .filter { !it.proposedByChild }
            .map { it.title }
        val parts = mutableListOf<String>()
        parts += "${child.name} spielt jeden Tag " +
            "${child.dailyBaseMinutes} Minuten Wuselfang. " +
            "Diese Zeit gehört ${child.name} und wird nie weggenommen."
        if (child.pendingBaseMinutes >= 0) {
            parts += "Ab morgen: ${child.pendingBaseMinutes} Minuten " +
                "Basiszeit. Heute bleibt es bei " +
                "${child.dailyBaseMinutes}."
        }
        parts += if (contributions.isEmpty()) {
            "Welche Beiträge ${child.name} übernimmt, " +
                "sprechen wir noch zusammen ab."
        } else {
            "${child.name} hilft bei: ${contributions.joinToString(", ")}."
        }
        if (state.extraTimeEnabled) {
            parts += "Für manche Beiträge gibt es Zusatzzeit ⭐."
        }
        parts += "Wenn die Zeit um ist, spielen wir die Runde zu " +
            "Ende und machen morgen weiter. Abgemacht 🤝"
        return parts.joinToString(" ")
    }

    /** Wochen-Review fällig? Nur Angebot, kein Zwang. */
    fun weeklyReviewDue(state: ParentModeState, todayEpochDay: Long): Boolean =
        state.weeklyReviewEnabled &&
            todayEpochDay - state.lastWeeklyReviewEpochDay >= 7

    fun markWeeklyReviewDone(
        state: ParentModeState, todayEpochDay: Long
    ): ParentModeState = state.copy(lastWeeklyReviewEpochDay = todayEpochDay)

    /**
     * Höchstens eine freundliche Erinnerung: der erste offene
     * Beitrag, der heute nicht mit „Heute nicht“ beantwortet
     * wurde. Keine Erinnerung, wenn abgeschaltet.
     */
    fun reminderTask(
        state: ParentModeState, childId: String, todayEpochDay: Long
    ): ChoreTask? {
        if (!state.remindersEnabled) return null
        return state.tasksFor(childId).firstOrNull {
            it.status == ChoreStatus.AVAILABLE && !it.proposedByChild &&
                it.dismissedEpochDay != todayEpochDay
        }
    }

    // ---------- Kind wechseln nur mit PIN (v0.7.1) ----------

    /**
     * Jeder Profilwechsel (auch die Erstauswahl nach App-Start)
     * verlangt eine PIN, damit kein Kind einfach das Geschwister-
     * Profil nimmt: Hat das Ziel-Kind eine Kind-PIN, gilt diese;
     * sonst gilt die Eltern-PIN. Die Eltern-PIN funktioniert
     * immer als Override. Jeder hat seine eigene Absprache.
     */
    fun requiredSwitchPinKind(child: ChildProfile): SwitchPinKind =
        if (child.hasPin) SwitchPinKind.CHILD else SwitchPinKind.PARENT

    /**
     * Sperrzeit für die Wechsel-PIN: Eingabe ist möglich, sobald
     * eine der akzeptierten PINs nicht gesperrt ist (Kind-PIN
     * oder Eltern-Override), daher das Minimum.
     */
    fun switchPinLockedSeconds(
        state: ParentModeState, child: ChildProfile, nowEpochSec: Long
    ): Long {
        val parentLocked = parentPinLockedSeconds(state, nowEpochSec)
        if (!child.hasPin) return parentLocked
        val childLocked =
            (child.pinLockedUntilEpochSec - nowEpochSec).coerceAtLeast(0)
        return minOf(childLocked, parentLocked)
    }

    /**
     * Wechsel-PIN prüfen. Gibt den neuen Zustand (Fehlversuche /
     * Reset) und Erfolg zurück. Gesperrte PINs werden nicht
     * akzeptiert; ein Fehlversuch zählt gegen die verlangte PIN.
     */
    fun attemptSwitchPin(
        state: ParentModeState, childId: String, pin: String,
        nowEpochSec: Long
    ): Pair<ParentModeState, Boolean> {
        val child = state.child(childId) ?: return state to false
        val parentLocked = parentPinLockedSeconds(state, nowEpochSec) > 0
        if (!parentLocked && verifyPin(
                pin, state.parentPinSalt, state.parentPinHash
            )
        ) {
            return registerParentPinSuccess(state) to true
        }
        val childLocked = child.pinLockedUntilEpochSec > nowEpochSec
        if (child.hasPin && !childLocked && verifyPin(
                pin, child.pinSalt, child.pinHash
            )
        ) {
            return registerChildPinSuccess(state, childId) to true
        }
        val failed = if (child.hasPin) {
            registerChildPinFailure(state, childId, nowEpochSec)
        } else {
            registerParentPinFailure(state, nowEpochSec)
        }
        return failed to false
    }

    // ---------- Spielzeit / Timer ----------

    /**
     * Läuft die Zeit gerade? In V2 immer nur in den Spiel-Screens
     * (Erstellen, Beitreten, Arena/Training, Podium) – der
     * [mode] wird ignoriert, „App offen“ ist abgeschafft (O4).
     * Wusel besuchen, Album, Absprache und Beiträge zählen nie;
     * nie in Profilauswahl oder Familienbereich, nie im
     * Hintergrund.
     */
    fun shouldCountTime(
        mode: TimeCountMode, childActive: Boolean,
        screenKind: TimerScreenKind, foreground: Boolean
    ): Boolean {
        if (!foreground || !childActive) return false
        return screenKind == TimerScreenKind.SESSION
    }

    /**
     * Effektive Restspielzeit: Basis-Rest + Zusatzzeit, gedeckelt
     * durch den Tagesrest (falls Tagesmaximum gesetzt). Zusatzzeit
     * bleibt bei erreichtem Tagesmaximum erhalten.
     */
    fun effectiveRemainingSeconds(child: ChildProfile): Long {
        val total = (child.baseRemainingSeconds +
            child.extraBalanceSeconds).coerceAtLeast(0)
        if (child.dailyMaxMinutes <= 0) return total
        val dailyLeft = (child.dailyMaxMinutes * 60L -
            child.usedTodaySeconds).coerceAtLeast(0)
        return minOf(total, dailyLeft)
    }

    /** Session betreten (Erstellen/Beitreten/Training): ab 2 Minuten. */
    fun canEnterSession(child: ChildProfile): Boolean =
        effectiveRemainingSeconds(child) >= MIN_SESSION_SECONDS

    /**
     * Neue Runde in der laufenden Session: solange > 0. Die
     * laufende Runde wird nie abgebrochen, erst der nächste
     * Start ist blockiert.
     */
    fun canStartNewRound(child: ChildProfile): Boolean =
        effectiveRemainingSeconds(child) > 0

    /**
     * Spielzeit abbuchen (sekundenweise, monotone Zeit in der UI).
     * Erst die Basiszeit von heute (sie verfällt am Abend), dann
     * die Zusatzzeit als Reserve. Nie mehr als effektiv übrig,
     * nie unter 0. Eine der zwei Funktionen, die Basis senken darf.
     */
    fun tick(
        state: ParentModeState, childId: String, seconds: Long
    ): ParentModeState {
        if (seconds <= 0) return state
        val child = state.child(childId) ?: return state
        val debit = minOf(seconds, effectiveRemainingSeconds(child))
        if (debit <= 0) return state
        val fromBase = minOf(debit, child.baseRemainingSeconds)
            .coerceAtLeast(0)
        return replaceChild(
            state,
            child.copy(
                baseRemainingSeconds = child.baseRemainingSeconds - fromBase,
                extraBalanceSeconds =
                    child.extraBalanceSeconds - (debit - fromBase),
                usedTodaySeconds = child.usedTodaySeconds + debit
            )
        )
    }

    /** Warnstufe für eine Restzeit (5/1 Minute, leer). */
    fun warningFor(remainingSeconds: Long): TimeWarning = when {
        remainingSeconds <= 0 -> TimeWarning.EMPTY
        remainingSeconds <= 60 -> TimeWarning.ONE_MINUTE
        remainingSeconds <= 300 -> TimeWarning.FIVE_MINUTES
        else -> TimeWarning.NONE
    }

    /**
     * Warnung, die beim Übergang prev -> current neu ausgelöst wird
     * (null = keine neue Warnung). So meldet die UI jede Stufe
     * genau einmal pro Session.
     */
    fun crossedWarning(
        previousSeconds: Long, currentSeconds: Long
    ): TimeWarning? {
        val prev = warningFor(previousSeconds)
        val curr = warningFor(currentSeconds)
        return if (curr.ordinal > prev.ordinal) curr else null
    }

    /**
     * Nächster offener Beitrag (Übergang; für die Erinnerung
     * [reminderTask] nutzen, die „Heute nicht“ respektiert).
     */
    fun nextOpenTask(state: ParentModeState, childId: String): ChoreTask? =
        state.tasksFor(childId).firstOrNull {
            it.status == ChoreStatus.AVAILABLE && !it.proposedByChild
        }

    /** Restzeit als m:ss für die Timer-Pille. */
    fun formatRemaining(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }
}

/**
 * Persistenz-Format (eine Zeile pro Datensatz, Strings Base64),
 * damit Kernlogik + Tests ohne Android-JSON auskommen.
 * Kaputte Zeilen werden beim Laden übersprungen statt zu crashen.
 *
 * V2 schreibt nur noch V2, liest aber V1 weiter (Migration §9:
 * niemand verliert etwas durch das Update).
 * - Kopfzeile V2 hängt die neuen Familien-Felder hinten an die
 *   V1-Felder an.
 * - Kind-Zeile: Feld 9 ist jetzt die Zusatzzeit (früher das
 *   Guthaben), neue Felder (Basis-Rest, geplante Änderungen,
 *   Tagesdeckel-Stand) stehen hinten.
 * - Beitrags-Zeile: Feld 4 ist die Zusatzzeit (früher Pflicht-
 *   Minuten), Feld 6 das Auto-Danke; Kategorie, Vorschlag,
 *   Warte- und „Heute nicht“-Datum stehen hinten.
 * V1-Migration: Guthaben → Zusatzzeit, Basiszeit heute voll
 * (Basis 0 → 5), Zusatzzeit startet an, wenn es Kinder/Beiträge
 * gibt, „App offen“ → „Nur beim Spielen“, agreementVersion 1 +
 * migratedFromV1 für den Hinweis im Familienbereich.
 */
object ParentModeCodec {

    fun encode(state: ParentModeState): String {
        val lines = mutableListOf<String>()
        lines += listOf(
            "V2",
            if (state.enabled) "1" else "0",
            state.parentPinSalt, state.parentPinHash,
            state.parentPinFailCount.toString(),
            state.parentPinLockedUntilEpochSec.toString(),
            // Zeit läuft in V2 immer nur beim Spielen.
            TimeCountMode.PLAYING_ONLY.name,
            if (state.extraTimeEnabled) "1" else "0",
            state.extraDailyCapMinutes.toString(),
            if (state.remindersEnabled) "1" else "0",
            if (state.weeklyReviewEnabled) "1" else "0",
            state.agreementVersion.toString(),
            state.lastWeeklyReviewEpochDay.toString(),
            if (state.migratedFromV1) "1" else "0"
        ).joinToString("|")
        state.children.forEach { c ->
            lines += listOf(
                "C", c.id, b64(c.name),
                c.figure.bodyColorArgb.toString(),
                c.figure.bodyShape.name, c.figure.ears.name,
                c.figure.eyes.name, c.figure.mouth.name,
                c.figure.accessories.joinToString(",") { it.name },
                c.extraBalanceSeconds.toString(),
                c.dailyBaseMinutes.toString(),
                c.dailyMaxMinutes.toString(),
                c.usedTodaySeconds.toString(),
                c.lastDayEpochDay.toString(),
                c.pinSalt, c.pinHash,
                c.pinFailCount.toString(),
                c.pinLockedUntilEpochSec.toString(),
                b64(c.history.joinToString("\n")),
                c.personality.name,
                // V2-Felder hinten dran.
                c.baseRemainingSeconds.toString(),
                c.pendingBaseMinutes.toString(),
                c.pendingDailyMaxMinutes.toString(),
                c.extraEarnedTodayMinutes.toString()
            ).joinToString("|")
        }
        state.tasks.forEach { t ->
            lines += listOf(
                "T", t.id, t.childId, b64(t.title),
                t.extraMinutes.toString(), t.repeat.name,
                if (t.autoThanks) "1" else "0",
                t.status.name, t.nextAvailableEpochDay.toString(),
                // V2-Felder hinten dran.
                t.category.name,
                if (t.proposedByChild) "1" else "0",
                t.pendingSinceEpochDay.toString(),
                t.dismissedEpochDay.toString()
            ).joinToString("|")
        }
        return lines.joinToString("\n")
    }

    fun decode(text: String?): ParentModeState {
        if (text.isNullOrBlank()) return ParentModeState()
        val lines = text.lineSequence().filter { it.isNotBlank() }.toList()
        val header = lines.firstOrNull {
            it.startsWith("V1|") || it == "V1" ||
                it.startsWith("V2|") || it == "V2"
        }
        val isV2 = header?.startsWith("V2") == true
        var state = ParentModeState()
        lines.forEach { line ->
            val parts = line.split("|")
            try {
                when (parts.firstOrNull()) {
                    "V1", "V2" -> state = state.copy(
                        enabled = parts.getOrNull(1) == "1",
                        parentPinSalt = parts.getOrNull(2) ?: "",
                        parentPinHash = parts.getOrNull(3) ?: "",
                        parentPinFailCount =
                            parts.getOrNull(4)?.toIntOrNull() ?: 0,
                        parentPinLockedUntilEpochSec =
                            parts.getOrNull(5)?.toLongOrNull() ?: 0,
                        // „App offen“ ist abgeschafft (O4).
                        timeCountMode = TimeCountMode.PLAYING_ONLY,
                        extraTimeEnabled = if (isV2) {
                            parts.getOrNull(7) == "1"
                        } else {
                            // Migration: unten gesetzt, sobald
                            // Kinder/Beiträge bekannt sind.
                            false
                        },
                        extraDailyCapMinutes = if (isV2) {
                            (parts.getOrNull(8)?.toIntOrNull()
                                ?: ParentModeLogic
                                    .DEFAULT_EXTRA_DAILY_CAP_MINUTES)
                                .coerceIn(0, ParentModeLogic.MAX_DAILY_MAX_MINUTES)
                        } else {
                            ParentModeLogic.DEFAULT_EXTRA_DAILY_CAP_MINUTES
                        },
                        remindersEnabled =
                            !isV2 || parts.getOrNull(9) != "0",
                        weeklyReviewEnabled =
                            !isV2 || parts.getOrNull(10) != "0",
                        agreementVersion = if (isV2) {
                            parts.getOrNull(11)?.toIntOrNull() ?: 2
                        } else {
                            1
                        },
                        lastWeeklyReviewEpochDay = if (isV2) {
                            parts.getOrNull(12)?.toLongOrNull() ?: -1
                        } else {
                            -1
                        },
                        migratedFromV1 = if (isV2) {
                            parts.getOrNull(13) == "1"
                        } else {
                            true
                        }
                    )
                    "C" -> {
                        if (parts.size < 19) return@forEach
                        val accessories = parts[8].split(",")
                            .mapNotNull { name ->
                                Accessory.entries.firstOrNull {
                                    it.name == name && it != Accessory.NONE
                                }
                            }.toSet()
                        val historyText = unb64(parts[18])
                        val storedSeconds = parts[9].toLongOrNull() ?: 0
                        val base = (parts[10].toIntOrNull()
                            ?: ParentModeLogic.DEFAULT_BASE_MINUTES)
                            .coerceIn(
                                ParentModeLogic.MIN_BASE_MINUTES,
                                ParentModeLogic.MAX_BASE_MINUTES
                            )
                        state = state.copy(
                            children = state.children + ChildProfile(
                                id = parts[1],
                                name = unb64(parts[2]),
                                figure = FigureConfig(
                                    bodyColorArgb =
                                        parts[3].toLongOrNull()
                                            ?: FigureConfig().bodyColorArgb,
                                    bodyShape = enumOr(
                                        parts[4], BodyShape.ROUND
                                    ),
                                    ears = enumOr(parts[5], Ears.POINTY),
                                    eyes = enumOr(parts[6], Eyes.DOTS),
                                    mouth = enumOr(parts[7], Mouth.SMILE),
                                    accessories = accessories
                                ),
                                // V1: Guthaben wird Zusatzzeit,
                                // Basiszeit heute großzügig voll.
                                // V2: Feld 9 ist die Zusatzzeit,
                                // Basis-Rest steht hinten.
                                baseRemainingSeconds = if (isV2) {
                                    parts.getOrNull(20)?.toLongOrNull()
                                        ?: base * 60L
                                } else {
                                    base * 60L
                                },
                                extraBalanceSeconds = storedSeconds
                                    .coerceIn(
                                        0, ParentModeLogic.MAX_EXTRA_SECONDS
                                    ),
                                dailyBaseMinutes = base,
                                pendingBaseMinutes = if (isV2) {
                                    parts.getOrNull(21)?.toIntOrNull() ?: -1
                                } else {
                                    -1
                                },
                                dailyMaxMinutes =
                                    parts[11].toIntOrNull() ?: 0,
                                pendingDailyMaxMinutes = if (isV2) {
                                    parts.getOrNull(22)?.toIntOrNull() ?: -1
                                } else {
                                    -1
                                },
                                usedTodaySeconds =
                                    parts[12].toLongOrNull() ?: 0,
                                extraEarnedTodayMinutes = if (isV2) {
                                    parts.getOrNull(23)?.toIntOrNull() ?: 0
                                } else {
                                    0
                                },
                                lastDayEpochDay =
                                    parts[13].toLongOrNull() ?: -1,
                                pinSalt = parts[14],
                                pinHash = parts[15],
                                pinFailCount = parts[16].toIntOrNull() ?: 0,
                                pinLockedUntilEpochSec =
                                    parts[17].toLongOrNull() ?: 0,
                                history = if (historyText.isEmpty()) {
                                    emptyList()
                                } else {
                                    historyText.split("\n")
                                },
                                // Alt-Daten: kein Feld = Standard;
                                // alte Tier-Namen migrieren mit.
                                personality = Personality.fromStored(
                                    parts.getOrNull(19)
                                )
                            )
                        )
                    }
                    "T" -> {
                        if (parts.size < 9) return@forEach
                        val title = unb64(parts[3])
                        val storedMinutes = parts[4].toIntOrNull() ?: 0
                        state = state.copy(
                            tasks = state.tasks + ChoreTask(
                                id = parts[1],
                                childId = parts[2],
                                title = title,
                                // V1-Minuten werden Zusatzzeit,
                                // Hausaufgaben nie (O5).
                                extraMinutes = if (
                                    ParentModeLogic.isHomeworkTitle(title)
                                ) {
                                    0
                                } else {
                                    storedMinutes.coerceIn(
                                        0,
                                        ParentModeLogic
                                            .MAX_EXTRA_MINUTES_PER_TASK
                                    )
                                },
                                repeat = enumOr(
                                    parts[5], ChoreRepeat.DAILY
                                ),
                                autoThanks = parts[6] == "1",
                                status = enumOr(
                                    parts[7], ChoreStatus.AVAILABLE
                                ),
                                nextAvailableEpochDay =
                                    parts[8].toLongOrNull() ?: -1,
                                category = if (isV2) {
                                    enumOr(
                                        parts.getOrNull(9) ?: "",
                                        ChoreCategory.HOME
                                    )
                                } else {
                                    guessCategory(title)
                                },
                                proposedByChild = isV2 &&
                                    parts.getOrNull(10) == "1",
                                pendingSinceEpochDay = if (isV2) {
                                    parts.getOrNull(11)?.toLongOrNull() ?: -1
                                } else {
                                    -1
                                },
                                dismissedEpochDay = if (isV2) {
                                    parts.getOrNull(12)?.toLongOrNull() ?: -1
                                } else {
                                    -1
                                }
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Kaputte Zeile überspringen, Rest bleibt nutzbar.
            }
        }
        // Aufgaben ohne Kind (z. B. Kind gelöscht) fallen weg.
        val childIds = state.children.map { it.id }.toSet()
        state = state.copy(
            tasks = state.tasks.filter { it.childId in childIds },
            // Kinder in gültige Bereiche bringen (u. a.
            // Tagesmaximum ≥ Basiszeit, Basis-Rest ≤ Basiszeit).
            children = state.children.map { sanitizeDecoded(it) }
        )
        if (!isV2 && header != null) {
            // Migrierte Familien behalten Zusatzzeit zunächst an,
            // wenn ihre Beiträge Zusatzminuten tragen (O3);
            // eine leere V1-Einrichtung startet wie neu: aus.
            state = state.copy(
                extraTimeEnabled = state.children.isNotEmpty() ||
                    state.tasks.isNotEmpty()
            )
        }
        return state
    }

    /** Wie ParentModeLogic.sanitized, hier fürs Laden. */
    private fun sanitizeDecoded(child: ChildProfile): ChildProfile {
        val base = child.dailyBaseMinutes.coerceIn(
            ParentModeLogic.MIN_BASE_MINUTES,
            ParentModeLogic.MAX_BASE_MINUTES
        )
        val pendingBase = child.pendingBaseMinutes
            .takeIf { it >= 0 }
            ?.coerceIn(
                ParentModeLogic.MIN_BASE_MINUTES,
                ParentModeLogic.MAX_BASE_MINUTES
            )
            ?.takeIf { it != base }
            ?: -1
        val tomorrowBase = if (pendingBase >= 0) pendingBase else base
        val max = child.dailyMaxMinutes
            .coerceIn(0, ParentModeLogic.MAX_DAILY_MAX_MINUTES)
            .let { if (it in 1 until base) base else it }
        val pendingMax = child.pendingDailyMaxMinutes
            .takeIf { it >= 0 }
            ?.coerceIn(0, ParentModeLogic.MAX_DAILY_MAX_MINUTES)
            ?.let { if (it in 1 until tomorrowBase) tomorrowBase else it }
            ?.takeIf { it != max }
            ?: -1
        return child.copy(
            name = child.name.take(16),
            baseRemainingSeconds =
                child.baseRemainingSeconds.coerceIn(0, base * 60L),
            extraBalanceSeconds = child.extraBalanceSeconds
                .coerceIn(0, ParentModeLogic.MAX_EXTRA_SECONDS),
            dailyBaseMinutes = base,
            pendingBaseMinutes = pendingBase,
            dailyMaxMinutes = max,
            pendingDailyMaxMinutes = pendingMax,
            usedTodaySeconds = child.usedTodaySeconds.coerceAtLeast(0),
            extraEarnedTodayMinutes =
                child.extraEarnedTodayMinutes.coerceAtLeast(0),
            history = child.history.take(ParentModeLogic.MAX_HISTORY)
        )
    }

    /** Kategorie für migrierte V1-Beiträge aus dem Titel raten. */
    private fun guessCategory(title: String): ChoreCategory {
        CHORE_TEMPLATES.firstOrNull { it.title == title }?.let {
            return it.category
        }
        val lower = title.lowercase()
        return when {
            listOf(
                "nettes", "nachbar", "trösten", "helfen", "für andere"
            ).any { it in lower } -> ChoreCategory.OTHERS
            listOf(
                "zähne", "zimmer", "hausaufgaben", "wäsche", "schuhe",
                "ranzen", "bett"
            ).any { it in lower } -> ChoreCategory.SELF
            else -> ChoreCategory.HOME
        }
    }

    private inline fun <reified T : Enum<T>> enumOr(
        name: String, fallback: T
    ): T = enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private fun b64(text: String): String =
        Base64.getUrlEncoder().withoutPadding()
            .encodeToString(text.toByteArray(Charsets.UTF_8))

    private fun unb64(text: String): String = try {
        String(Base64.getUrlDecoder().decode(text), Charsets.UTF_8)
    } catch (e: Exception) {
        ""
    }
}
