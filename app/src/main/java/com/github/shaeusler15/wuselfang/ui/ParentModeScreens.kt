package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.CHORE_TEMPLATES
import com.github.shaeusler15.wuselfang.core.ChildProfile
import com.github.shaeusler15.wuselfang.core.ChoreRepeat
import com.github.shaeusler15.wuselfang.core.ChoreStatus
import com.github.shaeusler15.wuselfang.core.ChoreTask
import com.github.shaeusler15.wuselfang.core.FIGURE_BODY_COLORS
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.ParentModeLogic
import com.github.shaeusler15.wuselfang.core.ParentModeState
import com.github.shaeusler15.wuselfang.core.SwitchPinKind
import com.github.shaeusler15.wuselfang.core.TimeCountMode
import com.github.shaeusler15.wuselfang.data.newLocalId
import com.github.shaeusler15.wuselfang.data.newPinSalt
import kotlinx.coroutines.delay

/**
 * Eltern-/Kinder-Modus UI (v0.7.0, Konzept docs/ELTERN-MODUS.md):
 * Profilauswahl, Kind-Aufgaben, PIN-Gate und Eltern-Bereich.
 * Die Logik liegt in core/ParentMode.kt, hier nur Anzeige/Eingabe.
 */

private val INK = Color(0xFF3B2F2F)
private val MUTED = Color(0xFF5D5348)
private val GREEN_DARK = Color(0xFF2E7D4F)
private val GREEN_BG = Color(0xFFEAF7E3)
private val SAND_BORDER = Color(0xFFE8DFCF)
private val AMBER_BG = Color(0xFFFFF3D6)

private fun nowEpochSec(): Long = System.currentTimeMillis() / 1000

/**
 * Seiten-Gerüst Eltern-Modus, Mobile First (docs/LAYOUT.md):
 * eine Spalte, Inhalt zentriert/begrenzt und scrollbar,
 * Navigation in der bottomBar unten in der Daumenzone –
 * auf Tablet/Foldable offen in den unteren Ecken.
 */
@Composable
private fun ScreenColumn(
    onBack: (() -> Unit)? = null,
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    AdaptiveContent(
        bottomBar = if (onBack != null || onPrimary != null) {
            {
                ThumbNavBar(
                    onBack = onBack,
                    primaryLabel = primaryLabel,
                    onPrimary = onPrimary
                )
            }
        } else {
            null
        }
    ) {
        // Scrollfläche volle Breite bis an die Ränder
        // (v0.7.5), Inhaltsabstand innen in der Spalte.
        CenteredScrollColumn(
            modifier = Modifier.fillMaxSize(),
            verticalPadding = 16.dp
        ) { content() }
    }
}

/** Einheitliche Kopfzeile (v0.7.4) – Zurück unten beim Daumen. */
@Composable
private fun Header(title: String) {
    AppHeader(title)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold,
        color = GREEN_DARK
    )
}

@Composable
private fun InfoCard(text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = AMBER_BG),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text, modifier = Modifier.padding(16.dp),
            fontSize = 15.sp, color = MUTED
        )
    }
}

/** Guthaben-Anzeige für Kinder: groß, freundlich, in Minuten. */
@Composable
fun BalanceBanner(child: ChildProfile) {
    val remaining = ParentModeLogic.effectiveRemainingSeconds(child)
    val minutes = (remaining + 59) / 60
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GREEN_BG)
            .border(1.5.dp, Color(0xFFB8E4C0), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = when {
                remaining <= 0 ->
                    "💪 Fast geschafft – noch eine Aufgabe, dann geht's weiter! ⭐"
                minutes == 1L -> "⏰ Noch 1 Minute Spielzeit"
                else -> "⏰ Noch $minutes Minuten Spielzeit"
            },
            fontSize = 18.sp, fontWeight = FontWeight.Bold, color = INK
        )
    }
}

/** PIN-Tastatur mit Punkten-Anzeige (4–6 Ziffern, OK-Knopf). */
@Composable
private fun PinPad(
    title: String,
    subtitle: String,
    error: String?,
    lockedSeconds: Long,
    onSubmit: (String) -> Unit
) {
    var pin by remember(title) { mutableStateOf("") }
    // PIN-Eingabe zentriert und nicht überbreit (Foldable).
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
    ) {
        Text(
            title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
            color = GREEN_DARK, textAlign = TextAlign.Center
        )
        Text(
            subtitle, fontSize = 15.sp, color = MUTED,
            textAlign = TextAlign.Center
        )
        Text(
            text = "●".repeat(pin.length) + "○".repeat(6 - pin.length),
            fontSize = 28.sp, color = INK, letterSpacing = 4.sp
        )
        if (lockedSeconds > 0) {
            Text(
                "🔒 Kurz warten: noch $lockedSeconds Sekunden",
                fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = Color(0xFFB3261E)
            )
        } else if (error != null) {
            Text(
                error, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = Color(0xFFB3261E), textAlign = TextAlign.Center
            )
        }
        val rows = listOf(
            listOf("1", "2", "3"), listOf("4", "5", "6"),
            listOf("7", "8", "9"), listOf("⌫", "0", "OK")
        )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { key ->
                    val isOk = key == "OK"
                    Button(
                        onClick = {
                            when (key) {
                                "⌫" -> pin = pin.dropLast(1)
                                "OK" -> {
                                    onSubmit(pin)
                                    pin = ""
                                }
                                else -> if (pin.length < 6) pin += key
                            }
                        },
                        enabled = lockedSeconds <= 0 &&
                            (!isOk || ParentModeLogic.isValidPin(pin)),
                        modifier = Modifier.size(width = 84.dp, height = 60.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(key, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
    }
}

/** Sekunden-Ticker für Sperr-Countdowns. */
@Composable
private fun rememberNowEpochSec(): Long {
    var now by remember { mutableLongStateOf(nowEpochSec()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            now = nowEpochSec()
        }
    }
    return now
}

/**
 * Eltern-Gate: beim ersten Mal PIN setzen (zweimal eingeben),
 * danach PIN prüfen inkl. Fehlversuch-Verzögerung.
 */
@Composable
fun ParentGateScreen(
    state: ParentModeState,
    onStateChange: (ParentModeState) -> Unit,
    onUnlocked: () -> Unit,
    onBack: () -> Unit
) {
    var error by remember { mutableStateOf<String?>(null) }
    var firstPin by remember { mutableStateOf<String?>(null) }
    val now = rememberNowEpochSec()
    val locked = ParentModeLogic.parentPinLockedSeconds(state, now)

    ScreenColumn(onBack = onBack) {
        Header("Eltern-Bereich 🔐")
        if (!state.hasParentPin) {
            PinPad(
                title = if (firstPin == null) {
                    "Eltern-PIN festlegen"
                } else {
                    "PIN nochmal eingeben"
                },
                subtitle = "4–6 Ziffern. Bitte keine Geburtstage – " +
                    "die erraten Kinder am schnellsten! 🙈",
                error = error,
                lockedSeconds = 0
            ) { pin ->
                when {
                    firstPin == null -> {
                        firstPin = pin
                        error = null
                    }
                    firstPin == pin -> {
                        onStateChange(
                            ParentModeLogic.setParentPin(
                                state, pin, newPinSalt()
                            )
                        )
                        onUnlocked()
                    }
                    else -> {
                        firstPin = null
                        error = "Die PINs waren verschieden – nochmal!"
                    }
                }
            }
        } else {
            PinPad(
                title = "Eltern-PIN eingeben",
                subtitle = "Nur für Eltern – hier werden Profile, " +
                    "Aufgaben und Spielzeit verwaltet.",
                error = error,
                lockedSeconds = locked
            ) { pin ->
                if (ParentModeLogic.verifyPin(
                        pin, state.parentPinSalt, state.parentPinHash
                    )
                ) {
                    onStateChange(
                        ParentModeLogic.registerParentPinSuccess(state)
                    )
                    onUnlocked()
                } else {
                    val failed =
                        ParentModeLogic.registerParentPinFailure(state, now)
                    onStateChange(failed)
                    error = if (
                        ParentModeLogic.parentPinLockedSeconds(failed, now) > 0
                    ) {
                        "Falsche PIN – kurze Pause 🔒"
                    } else {
                        "Falsche PIN, nochmal versuchen"
                    }
                }
            }
        }
        InfoCard(
            "Ehrlich gesagt: Der Eltern-Modus steuert nur Wuselfang " +
                "auf diesem Gerät. Andere Apps oder Geräte begrenzt " +
                "er nicht – dafür gibt es Google Family Link. " +
                "Alles bleibt lokal auf dem Handy, kein Konto, " +
                "keine Cloud. 💛"
        )
    }
}

/**
 * Profilauswahl beim Start / Kind wechseln (Eltern-Modus aktiv).
 * Jeder Wechsel verlangt eine PIN (v0.7.1): die Kind-PIN des
 * Ziel-Kindes, falls gesetzt, sonst die Eltern-PIN; die
 * Eltern-PIN geht immer als Override. Abbrechen bleibt beim
 * aktuellen Kind.
 */
@Composable
fun ChildPickerScreen(
    state: ParentModeState,
    onStateChange: (ParentModeState) -> Unit,
    onPick: (String) -> Unit,
    onParentArea: () -> Unit,
    currentChildId: String? = null,
    onCancel: (() -> Unit)? = null
) {
    var pinChildId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val now = rememberNowEpochSec()
    val pinChild = state.child(pinChildId)
    val currentChild = state.child(currentChildId)

    ScreenColumn(
        primaryLabel = "Eltern-Bereich 🔐",
        onPrimary = onParentArea
    ) {
        AppHeader(
            title = if (currentChild != null) {
                "Kind wechseln 🐾"
            } else {
                "Wer spielt? 🐾"
            },
            large = true
        )
        if (pinChild != null) {
            val kind = ParentModeLogic.requiredSwitchPinKind(pinChild)
            val locked = ParentModeLogic.switchPinLockedSeconds(
                state, pinChild, now
            )
            PinPad(
                title = "Hallo ${pinChild.name.ifEmpty { "Wusel" }}! 👋",
                subtitle = if (kind == SwitchPinKind.CHILD) {
                    "PIN von ${pinChild.name.ifEmpty { "Wusel" }} – " +
                        "oder Eltern-PIN:"
                } else {
                    "Eltern-PIN eingeben, um " +
                        "${pinChild.name.ifEmpty { "Wusel" }} zu wählen:"
                },
                error = error,
                lockedSeconds = locked
            ) { pin ->
                val (newState, ok) = ParentModeLogic.attemptSwitchPin(
                    state, pinChild.id, pin, now
                )
                onStateChange(newState)
                if (ok) {
                    onPick(pinChild.id)
                } else {
                    error = "Falsche PIN, nochmal versuchen"
                }
            }
            OutlinedButton(
                onClick = {
                    // Abbrechen bleibt beim aktuellen Kind; ohne
                    // aktuelles Kind zurück zur Auswahl.
                    if (onCancel != null) {
                        onCancel()
                    } else {
                        pinChildId = null
                        error = null
                    }
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp)
            ) {
                Text(
                    if (currentChild != null) {
                        "Abbrechen – bei " +
                            "${currentChild.name.ifEmpty { "Wusel" }} bleiben"
                    } else {
                        "‹ Anderes Kind"
                    },
                    fontSize = 17.sp
                )
            }
        } else {
            if (state.children.isEmpty()) {
                InfoCard(
                    "Noch kein Kinderprofil da. Eltern legen im " +
                        "Eltern-Bereich das erste Profil an. 👨‍👩‍👧"
                )
            }
            state.children.forEach { child ->
                val isCurrent = child.id == currentChildId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White)
                        .border(
                            if (isCurrent) 3.dp else 1.5.dp,
                            if (isCurrent) GREEN_DARK else SAND_BORDER,
                            RoundedCornerShape(24.dp)
                        )
                        .testTag("child_pick")
                        .clickable {
                            if (isCurrent) {
                                // Kein Wechsel: keine PIN nötig.
                                onPick(child.id)
                            } else {
                                // Wechsel immer nur mit PIN.
                                pinChildId = child.id
                                error = null
                            }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FigurePreview(
                        figure = child.figure, modifier = Modifier.size(72.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            child.name.ifEmpty { "Wusel" } +
                                if (isCurrent) " ✓" else "",
                            fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                            color = INK
                        )
                        val remaining =
                            ParentModeLogic.effectiveRemainingSeconds(child)
                        Text(
                            when {
                                isCurrent -> "Gerade aktiv"
                                remaining > 0 ->
                                    "⏰ ${(remaining + 59) / 60} Minuten Spielzeit"
                                else -> "⭐ Aufgaben warten auf dich!"
                            },
                            fontSize = 15.sp, color = MUTED
                        )
                    }
                    Text("🔐", fontSize = 20.sp)
                    Text(
                        "›", fontSize = 28.sp, fontWeight = FontWeight.Bold,
                        color = GREEN_DARK
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (onCancel != null && currentChild != null) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) {
                    Text(
                        "Abbrechen – bei " +
                            "${currentChild.name.ifEmpty { "Wusel" }} bleiben",
                        fontSize = 17.sp
                    )
                }
            }
        }
    }
}

/** Kind-Ansicht: Guthaben + Aufgaben, freundlich statt „gesperrt“. */
@Composable
fun ChildTasksScreen(
    state: ParentModeState,
    child: ChildProfile,
    onStateChange: (ParentModeState) -> Unit,
    onBack: () -> Unit,
    onParentArea: () -> Unit
) {
    val tasks = state.tasksFor(child.id)
    val nextTask = ParentModeLogic.nextOpenTask(state, child.id)
    ScreenColumn(
        onBack = onBack,
        primaryLabel = "Eltern-Bereich 🔐",
        onPrimary = onParentArea
    ) {
        Header("Meine Aufgaben ⭐")
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FigurePreview(figure = child.figure, modifier = Modifier.size(64.dp))
            Text(
                "Hallo ${child.name.ifEmpty { "Wusel" }}! 👋",
                fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = INK
            )
        }
        BalanceBanner(child)
        if (!ParentModeLogic.canEnterSession(child)) {
            InfoCard(
                if (nextTask != null) {
                    "Fast geschafft! Mach „${nextTask.title}“ und " +
                        "verdiene ${nextTask.minutes} Minuten. 💪"
                } else {
                    "Gerade gibt es keine offene Aufgabe. Frag deine " +
                        "Eltern, ob sie dir eine geben oder Zeit " +
                        "schenken. 💛"
                }
            )
        }
        if (tasks.isEmpty()) {
            InfoCard(
                "Noch keine Aufgaben. Deine Eltern können im " +
                    "Eltern-Bereich welche anlegen."
            )
        }
        tasks.forEach { task ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                task.title, fontSize = 18.sp,
                                fontWeight = FontWeight.Bold, color = INK
                            )
                            Text(
                                "${task.repeat.label} · " +
                                    "+${task.minutes} Minuten ⏰",
                                fontSize = 14.sp, color = MUTED
                            )
                        }
                        Text(
                            when (task.status) {
                                ChoreStatus.AVAILABLE -> "⭐"
                                ChoreStatus.PENDING -> "⏳"
                                ChoreStatus.DONE -> "✅"
                            },
                            fontSize = 24.sp
                        )
                    }
                    when (task.status) {
                        ChoreStatus.AVAILABLE -> Button(
                            onClick = {
                                onStateChange(
                                    ParentModeLogic.markDone(
                                        state, task.id,
                                        java.time.LocalDate.now()
                                            .toEpochDay()
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                                .testTag("child_task_done"),
                            shape = RoundedCornerShape(26.dp)
                        ) {
                            Text(
                                if (task.autoApprove) {
                                    "Erledigt! +${task.minutes} Min. 🎉"
                                } else {
                                    "Erledigt! ✔"
                                },
                                fontSize = 17.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        ChoreStatus.PENDING -> Text(
                            "Wartet auf Mama/Papa … ⏳",
                            fontSize = 15.sp, color = MUTED
                        )
                        ChoreStatus.DONE -> Text(
                            when (task.repeat) {
                                ChoreRepeat.DAILY ->
                                    "Geschafft! Morgen wieder. 🌅"
                                ChoreRepeat.WEEKLY ->
                                    "Geschafft! Nächste Woche wieder. 📅"
                                ChoreRepeat.ONCE -> "Geschafft! 🎉"
                            },
                            fontSize = 15.sp, color = MUTED
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            label, fontSize = 16.sp, fontWeight = FontWeight.Bold,
            color = INK, modifier = Modifier.weight(1f)
        )
        OutlinedButton(
            onClick = onMinus, modifier = Modifier.size(46.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Text(
            valueText, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold,
            color = INK
        )
        OutlinedButton(
            onClick = onPlus, modifier = Modifier.size(46.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ColorPicker(selectedArgb: Long, onSelect: (Long) -> Unit) {
    FIGURE_BODY_COLORS.chunked(5).forEach { rowColors ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rowColors.forEach { argb ->
                val selected = argb == selectedArgb
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(argb))
                        .border(
                            width = if (selected) 4.dp else 1.dp,
                            color = if (selected) GREEN_DARK else SAND_BORDER,
                            shape = CircleShape
                        )
                        .clickable { onSelect(argb) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Text(
                            "✓", color = Color.White,
                            fontWeight = FontWeight.Bold, fontSize = 18.sp
                        )
                    }
                }
            }
        }
    }
}

/** Eltern-Bereich: Genehmigungen, Kinder, Aufgaben, Einstellungen. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentAreaScreen(
    state: ParentModeState,
    todayEpochDay: Long,
    onStateChange: (ParentModeState) -> Unit,
    onBack: () -> Unit,
    onChangeParentPin: () -> Unit
) {
    var selectedChildId by remember {
        mutableStateOf(state.children.firstOrNull()?.id)
    }
    val selected = state.child(selectedChildId) ?: state.children.firstOrNull()
    var newChildName by remember { mutableStateOf("") }
    var newChildColor by remember { mutableStateOf(FIGURE_BODY_COLORS[0]) }
    var confirmDeleteChild by remember { mutableStateOf(false) }
    var childPinInput by remember(selected?.id) { mutableStateOf("") }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskMinutes by remember { mutableStateOf(15) }
    var newTaskRepeat by remember { mutableStateOf(ChoreRepeat.DAILY) }
    var newTaskAuto by remember { mutableStateOf(false) }

    ScreenColumn(
        onBack = onBack,
        primaryLabel = "Fertig ✓",
        onPrimary = onBack
    ) {
        Header("Eltern-Bereich 👨‍👩‍👧")

        SettingsGroup(
            icon = "👨‍👩‍👧", title = "Eltern-Modus",
            subtitle = "Nur Wuselfang auf diesem Gerät, alles lokal"
        ) {
            SettingsToggleRow(
                title = if (state.enabled) "An" else "Aus",
                subtitle = if (state.enabled) {
                    "Kinder wählen ihr Profil (PIN) und spielen " +
                        "mit verdienter Zeit"
                } else {
                    "Wuselfang spielt sich wie immer, ohne Timer"
                },
                checked = state.enabled,
                onCheckedChange = {
                    onStateChange(state.copy(enabled = it))
                },
                switchTag = "parent_mode_switch"
            )
            Text(
                "Kein Konto, keine Cloud, keine Werbung. Andere " +
                    "Apps/Geräte begrenzt Google Family Link. " +
                    "Guthaben wird nie als Strafe gestrichen. 💛",
                fontSize = 13.sp, color = MUTED
            )
        }

        // ---------- Zeit läuft: wann? (v0.7.1) ----------
        SettingsGroup(
            icon = "⏰", title = "Zeit läuft",
            subtitle = state.timeCountMode.label +
                " · gilt für alle Kinder, wirkt sofort"
        ) {
            TimeCountMode.entries.forEach { mode ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (state.timeCountMode == mode) {
                                GREEN_BG
                            } else {
                                Color(0xFFFFF9EC)
                            }
                        )
                        .border(
                            if (state.timeCountMode == mode) {
                                2.5.dp
                            } else {
                                1.5.dp
                            },
                            if (state.timeCountMode == mode) {
                                GREEN_DARK
                            } else {
                                SAND_BORDER
                            },
                            RoundedCornerShape(20.dp)
                        )
                        .clickable {
                            onStateChange(state.copy(timeCountMode = mode))
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            mode.label, fontSize = 17.sp,
                            fontWeight = FontWeight.Bold, color = INK
                        )
                        Text(
                            when (mode) {
                                TimeCountMode.PLAYING_ONLY ->
                                    "Nur Spiel-Screens (Lobby, Arena, " +
                                        "Podium). Menüs kosten nichts."
                                TimeCountMode.APP_OPEN ->
                                    "Ganze App-Zeit mit aktivem Kind, " +
                                        "auch Menüs und Aufgaben. " +
                                        "Profilauswahl/Eltern-Bereich " +
                                        "zählen nicht."
                            },
                            fontSize = 14.sp, color = MUTED
                        )
                    }
                    if (state.timeCountMode == mode) {
                        Text(
                            "✓", fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = GREEN_DARK
                        )
                    }
                }
            }
        }

        // ---------- Genehmigungen ----------
        SectionTitle("Genehmigungen ⏳")
        if (state.pendingTasks.isEmpty()) {
            Text(
                "Nichts zu genehmigen – alles erledigt! 🎉",
                fontSize = 15.sp, color = MUTED
            )
        } else {
            Button(
                onClick = {
                    onStateChange(
                        ParentModeLogic.approveAll(state, todayEpochDay)
                    )
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(
                    "Alle genehmigen (${state.pendingTasks.size}) ✅",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold
                )
            }
            state.pendingTasks.forEach { task ->
                val childName =
                    state.child(task.childId)?.name ?: "Kind"
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "$childName: ${task.title}",
                            fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            color = INK
                        )
                        Text(
                            "+${task.minutes} Minuten bei Genehmigung",
                            fontSize = 14.sp, color = MUTED
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.approve(
                                            state, task.id, todayEpochDay
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f).height(50.dp)
                                    .testTag("parent_approve"),
                                shape = RoundedCornerShape(25.dp)
                            ) { Text("Genehmigen ✅", fontWeight = FontWeight.Bold) }
                            OutlinedButton(
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.reject(state, task.id)
                                    )
                                },
                                modifier = Modifier.weight(1f).height(50.dp),
                                shape = RoundedCornerShape(25.dp)
                            ) { Text("Noch nicht") }
                        }
                    }
                }
            }
        }

        // ---------- Kinder ----------
        SectionTitle("Kinder 🐾")
        if (state.children.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.children.forEach { child ->
                    FilterChip(
                        selected = child.id == selected?.id,
                        onClick = {
                            selectedChildId = child.id
                            confirmDeleteChild = false
                        },
                        label = { Text(child.name.ifEmpty { "Wusel" }) }
                    )
                }
            }
        }

        if (selected != null) {
            val child = selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FigurePreview(
                    figure = child.figure, modifier = Modifier.size(64.dp)
                )
                OutlinedTextField(
                    value = child.name,
                    onValueChange = { name ->
                        onStateChange(
                            ParentModeLogic.updateChild(state, child.id) {
                                it.copy(name = name.take(16))
                            }
                        )
                    },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Text("Wusel-Farbe", fontSize = 15.sp, color = MUTED)
            ColorPicker(child.figure.bodyColorArgb) { argb ->
                onStateChange(
                    ParentModeLogic.updateChild(state, child.id) {
                        it.copy(
                            figure = it.figure.copy(bodyColorArgb = argb)
                        )
                    }
                )
            }
            BalanceBanner(child)
            Text(
                "Guthaben: ${child.balanceMinutesCeil} Min. · " +
                    "heute gespielt: ${child.usedTodaySeconds / 60} Min.",
                fontSize = 14.sp, color = MUTED
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.giftMinutes(state, child.id)
                        )
                    },
                    modifier = Modifier.weight(1f).height(54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) {
                    Text(
                        "+15 Min. schenken 🎁",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.adjustMinutes(state, child.id, 5)
                        )
                    },
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) { Text("+5") }
                OutlinedButton(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.adjustMinutes(state, child.id, -5)
                        )
                    },
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) { Text("−5") }
            }
            StepperRow(
                label = "Basiszeit pro Tag 🌅",
                valueText = "${child.dailyBaseMinutes} Min.",
                onMinus = {
                    onStateChange(
                        ParentModeLogic.updateChild(state, child.id) {
                            it.copy(
                                dailyBaseMinutes =
                                    (it.dailyBaseMinutes - 5).coerceAtLeast(0)
                            )
                        }
                    )
                },
                onPlus = {
                    onStateChange(
                        ParentModeLogic.updateChild(state, child.id) {
                            it.copy(
                                dailyBaseMinutes = (it.dailyBaseMinutes + 5)
                                    .coerceAtMost(
                                        ParentModeLogic.MAX_BASE_MINUTES
                                    )
                            )
                        }
                    )
                }
            )
            StepperRow(
                label = "Tagesmaximum (0 = unbegrenzt)",
                valueText = if (child.dailyMaxMinutes == 0) {
                    "∞"
                } else {
                    "${child.dailyMaxMinutes} Min."
                },
                onMinus = {
                    onStateChange(
                        ParentModeLogic.updateChild(state, child.id) {
                            it.copy(
                                dailyMaxMinutes =
                                    (it.dailyMaxMinutes - 15).coerceAtLeast(0)
                            )
                        }
                    )
                },
                onPlus = {
                    onStateChange(
                        ParentModeLogic.updateChild(state, child.id) {
                            it.copy(
                                dailyMaxMinutes = (it.dailyMaxMinutes + 15)
                                    .coerceAtMost(
                                        ParentModeLogic.MAX_DAILY_MAX_MINUTES
                                    )
                            )
                        }
                    )
                }
            )

            // Kind-PIN
            SectionTitle("Kind-PIN 🔐")
            Text(
                if (child.hasPin) {
                    "Kind-PIN ist gesetzt: Profilwechsel zu " +
                        "diesem Kind geht mit Kind-PIN oder " +
                        "Eltern-PIN."
                } else {
                    "Optional: Ohne Kind-PIN ist für den " +
                        "Profilwechsel zu diesem Kind die " +
                        "Eltern-PIN nötig."
                },
                fontSize = 14.sp, color = MUTED
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = childPinInput,
                    onValueChange = { input ->
                        childPinInput = input.filter { it.isDigit() }.take(6)
                    },
                    label = { Text("Neue Kind-PIN (4–6 Ziffern)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.setChildPin(
                                state, child.id, childPinInput, newPinSalt()
                            )
                        )
                        childPinInput = ""
                    },
                    enabled = ParentModeLogic.isValidPin(childPinInput),
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) { Text("Setzen") }
            }
            if (child.hasPin) {
                OutlinedButton(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.setChildPin(
                                state, child.id, null, ""
                            )
                        )
                    },
                    shape = RoundedCornerShape(27.dp)
                ) { Text("Kind-PIN entfernen") }
            }

            // Aufgaben des Kindes
            SectionTitle("Aufgaben für ${child.name.ifEmpty { "Wusel" }} ⭐")
            Text(
                "Vorlage antippen = Aufgabe anlegen:",
                fontSize = 14.sp, color = MUTED
            )
            CHORE_TEMPLATES.chunked(1).forEach { rowTemplates ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    rowTemplates.forEach { template ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                onStateChange(
                                    ParentModeLogic.addTask(
                                        state,
                                        ChoreTask(
                                            id = newLocalId("t"),
                                            childId = child.id,
                                            title = template.title,
                                            minutes = template.minutes,
                                            repeat = template.repeat
                                        )
                                    )
                                )
                            },
                            label = {
                                Text(
                                    "${template.title} " +
                                        "+${template.minutes}"
                                )
                            }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = newTaskTitle,
                onValueChange = { newTaskTitle = it.take(48) },
                label = { Text("Eigene Aufgabe") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .testTag("parent_new_task_title")
            )
            StepperRow(
                label = "Wert",
                valueText = "$newTaskMinutes Min.",
                onMinus = {
                    newTaskMinutes = (newTaskMinutes - 5).coerceAtLeast(5)
                },
                onPlus = {
                    newTaskMinutes = (newTaskMinutes + 5).coerceAtMost(120)
                }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoreRepeat.entries.forEach { repeat ->
                    FilterChip(
                        selected = newTaskRepeat == repeat,
                        onClick = { newTaskRepeat = repeat },
                        label = { Text(repeat.label) }
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Auto-Genehmigung (Minuten sofort)",
                    fontSize = 15.sp, color = INK,
                    modifier = Modifier.weight(1f)
                )
                Switch(
                    checked = newTaskAuto,
                    onCheckedChange = { newTaskAuto = it }
                )
            }
            Button(
                onClick = {
                    onStateChange(
                        ParentModeLogic.addTask(
                            state,
                            ChoreTask(
                                id = newLocalId("t"),
                                childId = child.id,
                                title = newTaskTitle.trim()
                                    .ifEmpty { "Aufgabe" },
                                minutes = newTaskMinutes,
                                repeat = newTaskRepeat,
                                autoApprove = newTaskAuto
                            )
                        )
                    )
                    newTaskTitle = ""
                },
                enabled = newTaskTitle.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(54.dp)
                    .testTag("parent_add_task"),
                shape = RoundedCornerShape(27.dp)
            ) {
                Text(
                    "Aufgabe anlegen ⭐", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            state.tasksFor(child.id).forEach { task ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    task.title, fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold, color = INK
                                )
                                Text(
                                    "${task.repeat.label} · " +
                                        "+${task.minutes} Min. · " +
                                        when (task.status) {
                                            ChoreStatus.AVAILABLE -> "offen"
                                            ChoreStatus.PENDING ->
                                                "wartet auf Genehmigung"
                                            ChoreStatus.DONE -> "erledigt"
                                        } +
                                        if (task.autoApprove) {
                                            " · Auto ✅"
                                        } else {
                                            ""
                                        },
                                    fontSize = 13.sp, color = MUTED
                                )
                            }
                            TextButton(
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.removeTask(
                                            state, task.id
                                        )
                                    )
                                }
                            ) { Text("Löschen") }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Auto-Genehmigung", fontSize = 14.sp,
                                color = MUTED, modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = task.autoApprove,
                                onCheckedChange = { auto ->
                                    onStateChange(
                                        ParentModeLogic.updateTask(
                                            state, task.id
                                        ) { it.copy(autoApprove = auto) }
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // Verlauf
            if (child.history.isNotEmpty()) {
                SectionTitle("Verlauf 🧾")
                child.history.take(10).forEach { entry ->
                    Text("• $entry", fontSize = 14.sp, color = MUTED)
                }
            }

            // Kind löschen
            if (confirmDeleteChild) {
                InfoCard(
                    "Profil von ${child.name} mit Guthaben und " +
                        "Aufgaben wirklich löschen?"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onStateChange(
                                ParentModeLogic.removeChild(state, child.id)
                            )
                            selectedChildId = null
                            confirmDeleteChild = false
                        },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(26.dp)
                    ) { Text("Ja, löschen") }
                    OutlinedButton(
                        onClick = { confirmDeleteChild = false },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(26.dp)
                    ) { Text("Abbrechen") }
                }
            } else {
                OutlinedButton(
                    onClick = { confirmDeleteChild = true },
                    shape = RoundedCornerShape(27.dp)
                ) { Text("Profil löschen") }
            }
        }

        // Neues Kind
        SectionTitle("Neues Kind anlegen 🐣")
        OutlinedTextField(
            value = newChildName,
            onValueChange = { newChildName = it.take(16) },
            label = { Text("Name des Kindes") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
                .testTag("parent_new_child_name")
        )
        ColorPicker(newChildColor) { newChildColor = it }
        Button(
            onClick = {
                val id = newLocalId("k")
                onStateChange(
                    ParentModeLogic.addChild(
                        state,
                        ChildProfile(
                            id = id,
                            name = newChildName.trim(),
                            figure = FigureConfig(
                                bodyColorArgb = newChildColor
                            )
                        ),
                        todayEpochDay
                    )
                )
                selectedChildId = id
                newChildName = ""
            },
            enabled = newChildName.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp)
                .testTag("parent_add_child"),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                "Kind anlegen 🐣", fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            "Neue Kinder starten mit ${ParentModeLogic.DEFAULT_BASE_MINUTES} " +
                "Minuten Basiszeit für heute.",
            fontSize = 14.sp, color = MUTED
        )

        SectionTitle("Sicherheit 🔐")
        OutlinedButton(
            onClick = onChangeParentPin,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(27.dp)
        ) { Text("Eltern-PIN ändern", fontSize = 17.sp) }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

/** Eltern-PIN ändern (neue PIN zweimal, ohne alte PIN – schon im Bereich). */
@Composable
fun ChangeParentPinScreen(
    state: ParentModeState,
    onStateChange: (ParentModeState) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    var firstPin by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    ScreenColumn(onBack = onBack) {
        Header("Eltern-PIN ändern 🔐")
        PinPad(
            title = if (firstPin == null) {
                "Neue Eltern-PIN"
            } else {
                "PIN nochmal eingeben"
            },
            subtitle = "4–6 Ziffern, keine Geburtstage 🙈",
            error = error,
            lockedSeconds = 0
        ) { pin ->
            when {
                firstPin == null -> {
                    firstPin = pin
                    error = null
                }
                firstPin == pin -> {
                    onStateChange(
                        ParentModeLogic.setParentPin(state, pin, newPinSalt())
                    )
                    onDone()
                }
                else -> {
                    firstPin = null
                    error = "Die PINs waren verschieden – nochmal!"
                }
            }
        }
    }
}
