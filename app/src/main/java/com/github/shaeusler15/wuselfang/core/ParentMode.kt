package com.github.shaeusler15.wuselfang.core

import java.security.MessageDigest
import java.util.Base64

/**
 * Eltern-/Kinder-Modus (v0.7.0, Konzept: docs/ELTERN-MODUS.md).
 *
 * Reine Logik ohne Android-Abhängigkeiten, damit alles unit-testbar
 * ist. Leitlinien aus den Challenge-Runden:
 * - Guthaben = Spielminuten nur für Wuselfang, keine Punkte.
 * - Session betreten nur mit >= 5 Minuten effektivem Guthaben,
 *   neue Runde in der Session solange > 0, laufende Runde immer
 *   zu Ende (die UI blockiert nur den nächsten Start).
 * - Guthaben wird nie als Strafe gestrichen; Ablehnung kostet nichts.
 * - Basisminuten einmal pro Tag, Tagesmaximum deckelt nur den
 *   Tageskonsum, verdientes Guthaben bleibt.
 * - PINs nur gesalzen gehasht, Fehlversuche mit Verzögerung.
 * - Alles lokal, kein Konto, keine Cloud, Protokoll unverändert.
 */

enum class ChoreRepeat(val label: String) {
    ONCE("Einmalig"),
    DAILY("Täglich"),
    WEEKLY("Wöchentlich")
}

enum class ChoreStatus { AVAILABLE, PENDING, DONE }

data class ChildProfile(
    val id: String,
    val name: String,
    val figure: FigureConfig = FigureConfig(),
    /** Persönlichkeit des Kindes (nur Verhalten). */
    val personality: Personality = Personality.DEFAULT,
    /** Guthaben in Sekunden (Anzeige in Minuten), nie negativ. */
    val balanceSeconds: Long = 0,
    /** Basisminuten pro Tag (einmal täglich gutgeschrieben). */
    val dailyBaseMinutes: Int = ParentModeLogic.DEFAULT_BASE_MINUTES,
    /** Tagesmaximum in Minuten, 0 = unbegrenzt. */
    val dailyMaxMinutes: Int = 0,
    /** Heute schon gespielte Sekunden. */
    val usedTodaySeconds: Long = 0,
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
    val balanceMinutesCeil: Long
        get() = (balanceSeconds + 59) / 60
}

data class ChoreTask(
    val id: String,
    val childId: String,
    val title: String,
    /** Wert in Minuten (5er-Schritte in der UI). */
    val minutes: Int,
    val repeat: ChoreRepeat = ChoreRepeat.DAILY,
    val autoApprove: Boolean = false,
    val status: ChoreStatus = ChoreStatus.AVAILABLE,
    /** Ab diesem Epoch-Day wieder verfügbar (DONE), -1 = nie/fertig. */
    val nextAvailableEpochDay: Long = -1
)

data class ParentModeState(
    val enabled: Boolean = false,
    val parentPinSalt: String = "",
    val parentPinHash: String = "",
    val parentPinFailCount: Int = 0,
    val parentPinLockedUntilEpochSec: Long = 0,
    val children: List<ChildProfile> = emptyList(),
    val tasks: List<ChoreTask> = emptyList(),
    /** Wann die Zeit läuft (global, Eltern-Einstellung v0.7.1). */
    val timeCountMode: TimeCountMode = TimeCountMode.PLAYING_ONLY
) {
    val hasParentPin: Boolean get() = parentPinHash.isNotEmpty()
    fun child(id: String?): ChildProfile? = children.firstOrNull { it.id == id }
    fun tasksFor(childId: String): List<ChoreTask> =
        tasks.filter { it.childId == childId }
    val pendingTasks: List<ChoreTask>
        get() = tasks.filter { it.status == ChoreStatus.PENDING }
}

/** Aufgaben-Vorlagen (ein Tipp statt Formular, gegen Eltern-Aufwand). */
data class ChoreTemplate(
    val title: String,
    val minutes: Int,
    val repeat: ChoreRepeat
)

val CHORE_TEMPLATES: List<ChoreTemplate> = listOf(
    ChoreTemplate("Zimmer aufräumen 🧸", 15, ChoreRepeat.DAILY),
    ChoreTemplate("Zähne putzen 🪥", 5, ChoreRepeat.DAILY),
    ChoreTemplate("Hausaufgaben 📚", 20, ChoreRepeat.DAILY),
    ChoreTemplate("Tisch decken 🍽️", 10, ChoreRepeat.DAILY),
    ChoreTemplate("Müll rausbringen 🗑️", 10, ChoreRepeat.DAILY),
    ChoreTemplate("Spülmaschine ausräumen 🍶", 15, ChoreRepeat.DAILY),
    ChoreTemplate("Wäsche in den Korb 🧺", 10, ChoreRepeat.WEEKLY),
    ChoreTemplate("Pflanzen gießen 🌱", 10, ChoreRepeat.WEEKLY),
    ChoreTemplate("Schuhe putzen 👟", 10, ChoreRepeat.WEEKLY),
    ChoreTemplate("Etwas Nettes für andere 💛", 15, ChoreRepeat.ONCE)
)

enum class TimeWarning { NONE, FIVE_MINUTES, ONE_MINUTE, EMPTY }

/**
 * Wann läuft die Spielzeit? (Eltern-Einstellung, v0.7.1, global
 * für die Familie.) Default ist das bisherige Verhalten.
 */
enum class TimeCountMode(val label: String) {
    PLAYING_ONLY("Nur beim Spielen 🎮"),
    APP_OPEN("Solange die App offen ist 📱")
}

/** Wo befindet sich die App gerade? Für die Timer-Regel. */
enum class TimerScreenKind {
    /** Spiel-Screens: Erstellen, Beitreten, Training/Arena, Podium. */
    SESSION,
    /** Menüs, Figur-Editor, Aufgaben-Ansicht (Kind aktiv). */
    APP,
    /** Eltern-Bereich inkl. PIN-Gate (zählt nie). */
    PARENT,
    /** Profilauswahl, kein Kind aktiv (zählt nie). */
    PICKER
}

/** Welche PIN ein Profilwechsel verlangt. */
enum class SwitchPinKind { CHILD, PARENT }

object ParentModeLogic {

    /** Mindestguthaben zum Betreten einer Session (5 Minuten). */
    const val MIN_SESSION_SECONDS = 300L

    /** Guthaben-Deckel: 600 Minuten = 10 Stunden. */
    const val MAX_BALANCE_SECONDS = 600L * 60

    const val DEFAULT_BASE_MINUTES = 10
    const val MAX_BASE_MINUTES = 120
    const val MAX_DAILY_MAX_MINUTES = 480
    const val MAX_HISTORY = 30
    const val GIFT_MINUTES = 15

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
     * Kind anlegen. Die Basisminuten des ersten Tages gibt es sofort
     * (lastDay = gestern, dann Tageswechsel), damit kein Kind mit
     * einem Null-Tag startet.
     */
    fun addChild(
        state: ParentModeState, child: ChildProfile, todayEpochDay: Long
    ): ParentModeState {
        val prepared = child.copy(
            name = child.name.trim().take(16).ifEmpty { "Wusel" },
            balanceSeconds = child.balanceSeconds
                .coerceIn(0, MAX_BALANCE_SECONDS),
            dailyBaseMinutes = child.dailyBaseMinutes
                .coerceIn(0, MAX_BASE_MINUTES),
            dailyMaxMinutes = child.dailyMaxMinutes
                .coerceIn(0, MAX_DAILY_MAX_MINUTES),
            usedTodaySeconds = 0,
            lastDayEpochDay = todayEpochDay - 1
        )
        return rolloverDay(
            state.copy(children = state.children + prepared), todayEpochDay
        )
    }

    fun updateChild(
        state: ParentModeState, childId: String,
        transform: (ChildProfile) -> ChildProfile
    ): ParentModeState = state.copy(
        children = state.children.map {
            if (it.id == childId) transform(it).sanitized() else it
        }
    )

    fun removeChild(state: ParentModeState, childId: String): ParentModeState =
        state.copy(
            children = state.children.filter { it.id != childId },
            tasks = state.tasks.filter { it.childId != childId }
        )

    private fun ChildProfile.sanitized(): ChildProfile = copy(
        // Kein trim: sonst frisst das Namensfeld Leerzeichen beim Tippen.
        name = name.take(16),
        balanceSeconds = balanceSeconds.coerceIn(0, MAX_BALANCE_SECONDS),
        dailyBaseMinutes = dailyBaseMinutes.coerceIn(0, MAX_BASE_MINUTES),
        dailyMaxMinutes = dailyMaxMinutes.coerceIn(0, MAX_DAILY_MAX_MINUTES),
        usedTodaySeconds = usedTodaySeconds.coerceAtLeast(0),
        history = history.take(MAX_HISTORY)
    )

    // ---------- Tageswechsel ----------

    /**
     * Neuer Tag: Basisminuten einmal gutschreiben (verpasste Tage
     * summieren sich nicht), Tagesverbrauch zurücksetzen,
     * wiederkehrende erledigte Aufgaben wieder verfügbar machen.
     * Ausstehende Genehmigungen bleiben ausstehend.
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
                val baseSeconds = child.dailyBaseMinutes * 60L
                val credited = minOf(
                    baseSeconds,
                    MAX_BALANCE_SECONDS - child.balanceSeconds
                ).coerceAtLeast(0)
                child.copy(
                    balanceSeconds = child.balanceSeconds + credited,
                    usedTodaySeconds = 0,
                    lastDayEpochDay = todayEpochDay,
                    history = if (credited > 0) {
                        (listOf(
                            "+${credited / 60} Min. Basiszeit 🌅"
                        ) + child.history).take(MAX_HISTORY)
                    } else {
                        child.history
                    }
                )
            }
        }
        val tasks = state.tasks.map { task ->
            if (task.status == ChoreStatus.DONE &&
                task.nextAvailableEpochDay in 0..todayEpochDay
            ) {
                changed = true
                task.copy(
                    status = ChoreStatus.AVAILABLE,
                    nextAvailableEpochDay = -1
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

    // ---------- Aufgaben ----------

    fun addTask(state: ParentModeState, task: ChoreTask): ParentModeState {
        if (state.child(task.childId) == null) return state
        val clean = task.copy(
            title = task.title.trim().take(48).ifEmpty { "Aufgabe" },
            minutes = task.minutes.coerceIn(5, 120),
            status = ChoreStatus.AVAILABLE,
            nextAvailableEpochDay = -1
        )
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
                    minutes = changed.minutes.coerceIn(5, 120)
                )
            } else {
                task
            }
        }
    )

    /**
     * Kind markiert erledigt: mit Auto-Genehmigung gibt es die
     * Minuten sofort, sonst wartet die Aufgabe auf Eltern.
     */
    fun markDone(
        state: ParentModeState, taskId: String, todayEpochDay: Long
    ): ParentModeState {
        val task = state.tasks.firstOrNull { it.id == taskId } ?: return state
        if (task.status != ChoreStatus.AVAILABLE) return state
        return if (task.autoApprove) {
            creditTask(state, task, todayEpochDay)
        } else {
            state.copy(tasks = state.tasks.map {
                if (it.id == taskId) it.copy(status = ChoreStatus.PENDING)
                else it
            })
        }
    }

    /** Eltern genehmigen: Minuten gutschreiben, Aufgabe erledigt. */
    fun approve(
        state: ParentModeState, taskId: String, todayEpochDay: Long
    ): ParentModeState {
        val task = state.tasks.firstOrNull { it.id == taskId } ?: return state
        if (task.status != ChoreStatus.PENDING) return state
        return creditTask(state, task, todayEpochDay)
    }

    /** Alle ausstehenden Aufgaben auf einmal genehmigen. */
    fun approveAll(
        state: ParentModeState, todayEpochDay: Long
    ): ParentModeState = state.pendingTasks.fold(state) { acc, task ->
        approve(acc, task.id, todayEpochDay)
    }

    /** Ablehnen kostet nichts: Aufgabe ist einfach wieder offen. */
    fun reject(state: ParentModeState, taskId: String): ParentModeState =
        state.copy(tasks = state.tasks.map {
            if (it.id == taskId && it.status == ChoreStatus.PENDING) {
                it.copy(status = ChoreStatus.AVAILABLE)
            } else {
                it
            }
        })

    private fun creditTask(
        state: ParentModeState, task: ChoreTask, todayEpochDay: Long
    ): ParentModeState {
        val nextAvailable = when (task.repeat) {
            ChoreRepeat.ONCE -> -1L
            ChoreRepeat.DAILY -> todayEpochDay + 1
            ChoreRepeat.WEEKLY -> todayEpochDay + 7
        }
        val withTask = state.copy(tasks = state.tasks.map {
            if (it.id == task.id) {
                it.copy(
                    status = ChoreStatus.DONE,
                    nextAvailableEpochDay = nextAvailable
                )
            } else {
                it
            }
        })
        return creditMinutes(
            withTask, task.childId, task.minutes,
            "+${task.minutes} Min. für „${task.title}“ ⭐"
        )
    }

    /** Minuten gutschreiben (Deckel beachten, Verlauf schreiben). */
    fun creditMinutes(
        state: ParentModeState, childId: String, minutes: Int,
        historyEntry: String
    ): ParentModeState = updateChild(state, childId) { child ->
        val credited = minOf(
            minutes * 60L,
            MAX_BALANCE_SECONDS - child.balanceSeconds
        ).coerceAtLeast(0)
        child.copy(
            balanceSeconds = child.balanceSeconds + credited,
            history = (listOf(historyEntry) + child.history)
                .take(MAX_HISTORY)
        )
    }

    /** Zeit schenken (+15-Minuten-Knopf) ohne Formular. */
    fun giftMinutes(
        state: ParentModeState, childId: String,
        minutes: Int = GIFT_MINUTES
    ): ParentModeState = creditMinutes(
        state, childId, minutes, "+$minutes Min. geschenkt 🎁"
    )

    /**
     * Eltern-Korrektur (positiv wie negativ, z. B. Versehen
     * ausgleichen). Nie unter 0, immer im Verlauf sichtbar.
     */
    fun adjustMinutes(
        state: ParentModeState, childId: String, deltaMinutes: Int
    ): ParentModeState = updateChild(state, childId) { child ->
        val label = if (deltaMinutes >= 0) {
            "+$deltaMinutes Min. Korrektur ✏️"
        } else {
            "$deltaMinutes Min. Korrektur ✏️"
        }
        child.copy(
            balanceSeconds = (child.balanceSeconds + deltaMinutes * 60L)
                .coerceIn(0, MAX_BALANCE_SECONDS),
            history = (listOf(label) + child.history).take(MAX_HISTORY)
        )
    }

    // ---------- Kind wechseln nur mit PIN (v0.7.1) ----------

    /**
     * Jeder Profilwechsel (auch die Erstauswahl nach App-Start)
     * verlangt eine PIN, damit kein Kind einfach das Geschwister-
     * Profil mit mehr Guthaben nimmt: Hat das Ziel-Kind eine
     * Kind-PIN, gilt diese; sonst gilt die Eltern-PIN. Die
     * Eltern-PIN funktioniert immer als Override.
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
     * Läuft die Zeit gerade? PLAYING_ONLY (bisheriges Verhalten):
     * nur in den Spiel-Screens (Erstellen, Beitreten, Arena/
     * Training, Podium). APP_OPEN: sobald ein Kind aktiv ist und
     * die App im Vordergrund ist – auch in Menüs, Figur-Editor
     * und Aufgaben-Ansicht. Nie in Profilauswahl oder Eltern-
     * Bereich, nie im Hintergrund.
     */
    fun shouldCountTime(
        mode: TimeCountMode, childActive: Boolean,
        screenKind: TimerScreenKind, foreground: Boolean
    ): Boolean {
        if (!foreground || !childActive) return false
        return when (mode) {
            TimeCountMode.PLAYING_ONLY ->
                screenKind == TimerScreenKind.SESSION
            TimeCountMode.APP_OPEN ->
                screenKind == TimerScreenKind.SESSION ||
                    screenKind == TimerScreenKind.APP
        }
    }

    /**
     * Effektive Restspielzeit: Guthaben, gedeckelt durch den
     * Tagesrest (falls Tagesmaximum gesetzt). Das Guthaben selbst
     * bleibt bei erreichtem Tagesmaximum erhalten.
     */
    fun effectiveRemainingSeconds(child: ChildProfile): Long {
        if (child.dailyMaxMinutes <= 0) return child.balanceSeconds
        val dailyLeft = (child.dailyMaxMinutes * 60L -
            child.usedTodaySeconds).coerceAtLeast(0)
        return minOf(child.balanceSeconds, dailyLeft)
    }

    /** Session betreten (Erstellen/Beitreten/Training): >= 5 Minuten. */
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
     * Bucht nie mehr ab als effektiv übrig ist und nie unter 0.
     */
    fun tick(
        state: ParentModeState, childId: String, seconds: Long
    ): ParentModeState {
        if (seconds <= 0) return state
        val child = state.child(childId) ?: return state
        val debit = minOf(seconds, effectiveRemainingSeconds(child))
        if (debit <= 0) return state
        return updateChild(state, childId) {
            it.copy(
                balanceSeconds = it.balanceSeconds - debit,
                usedTodaySeconds = it.usedTodaySeconds + debit
            )
        }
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

    /** Nächste offene Aufgabe für den freundlichen Leer-Bildschirm. */
    fun nextOpenTask(state: ParentModeState, childId: String): ChoreTask? =
        state.tasksFor(childId)
            .firstOrNull { it.status == ChoreStatus.AVAILABLE }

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
 */
object ParentModeCodec {

    fun encode(state: ParentModeState): String {
        val lines = mutableListOf<String>()
        lines += listOf(
            "V1",
            if (state.enabled) "1" else "0",
            state.parentPinSalt, state.parentPinHash,
            state.parentPinFailCount.toString(),
            state.parentPinLockedUntilEpochSec.toString(),
            state.timeCountMode.name
        ).joinToString("|")
        state.children.forEach { c ->
            lines += listOf(
                "C", c.id, b64(c.name),
                c.figure.bodyColorArgb.toString(),
                c.figure.bodyShape.name, c.figure.ears.name,
                c.figure.eyes.name, c.figure.mouth.name,
                c.figure.accessories.joinToString(",") { it.name },
                c.balanceSeconds.toString(),
                c.dailyBaseMinutes.toString(),
                c.dailyMaxMinutes.toString(),
                c.usedTodaySeconds.toString(),
                c.lastDayEpochDay.toString(),
                c.pinSalt, c.pinHash,
                c.pinFailCount.toString(),
                c.pinLockedUntilEpochSec.toString(),
                b64(c.history.joinToString("\n")),
                // Persönlichkeit hinten dran: alte Daten
                // ohne Feld lesen den Standard.
                c.personality.name
            ).joinToString("|")
        }
        state.tasks.forEach { t ->
            lines += listOf(
                "T", t.id, t.childId, b64(t.title),
                t.minutes.toString(), t.repeat.name,
                if (t.autoApprove) "1" else "0",
                t.status.name, t.nextAvailableEpochDay.toString()
            ).joinToString("|")
        }
        return lines.joinToString("\n")
    }

    fun decode(text: String?): ParentModeState {
        if (text.isNullOrBlank()) return ParentModeState()
        var state = ParentModeState()
        text.lineSequence().forEach { line ->
            val parts = line.split("|")
            try {
                when (parts.firstOrNull()) {
                    "V1" -> state = state.copy(
                        enabled = parts.getOrNull(1) == "1",
                        parentPinSalt = parts.getOrNull(2) ?: "",
                        parentPinHash = parts.getOrNull(3) ?: "",
                        parentPinFailCount =
                            parts.getOrNull(4)?.toIntOrNull() ?: 0,
                        parentPinLockedUntilEpochSec =
                            parts.getOrNull(5)?.toLongOrNull() ?: 0,
                        // Alte Daten ohne Feld: bisheriges Verhalten.
                        timeCountMode = enumOr(
                            parts.getOrNull(6) ?: "",
                            TimeCountMode.PLAYING_ONLY
                        )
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
                                balanceSeconds =
                                    parts[9].toLongOrNull() ?: 0,
                                dailyBaseMinutes =
                                    parts[10].toIntOrNull()
                                        ?: ParentModeLogic.DEFAULT_BASE_MINUTES,
                                dailyMaxMinutes =
                                    parts[11].toIntOrNull() ?: 0,
                                usedTodaySeconds =
                                    parts[12].toLongOrNull() ?: 0,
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
                        state = state.copy(
                            tasks = state.tasks + ChoreTask(
                                id = parts[1],
                                childId = parts[2],
                                title = unb64(parts[3]),
                                minutes = parts[4].toIntOrNull() ?: 10,
                                repeat = enumOr(
                                    parts[5], ChoreRepeat.DAILY
                                ),
                                autoApprove = parts[6] == "1",
                                status = enumOr(
                                    parts[7], ChoreStatus.AVAILABLE
                                ),
                                nextAvailableEpochDay =
                                    parts[8].toLongOrNull() ?: -1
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
        return state.copy(tasks = state.tasks.filter { it.childId in childIds })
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
