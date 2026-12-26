package com.github.shaeusler15.wuselfang.ui

import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.CHORE_TEMPLATES
import com.github.shaeusler15.wuselfang.core.ChildProfile
import com.github.shaeusler15.wuselfang.core.ChoreCategory
import com.github.shaeusler15.wuselfang.core.ChoreRepeat
import com.github.shaeusler15.wuselfang.core.ChoreStatus
import com.github.shaeusler15.wuselfang.core.ChoreTask
import com.github.shaeusler15.wuselfang.core.FIGURE_BODY_COLORS
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.ParentModeLogic
import com.github.shaeusler15.wuselfang.core.ParentModeState
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.SwitchPinKind
import com.github.shaeusler15.wuselfang.data.newLocalId
import com.github.shaeusler15.wuselfang.data.newPinSalt
import kotlinx.coroutines.delay

/**
 * Eltern-Modus V2 UI (v0.17.0, Konzept
 * docs/ELTERN-MODUS-KONZEPT-V2.md): Familienabsprache statt
 * Minuten-Währung. Profilauswahl, „Unsere Absprache“ für
 * Kinder, PIN-Gate und Familienbereich. Die Logik liegt in
 * core/ParentMode.kt, hier nur Anzeige/Eingabe.
 *
 * Sprache: Basiszeit gehört dem Kind und wird nie
 * weggenommen, Beiträge werden mit Danke gefeiert,
 * Zusatzzeit ist optional und steht getrennt.
 */

private val INK = Color(0xFF3B2F2F)
private val MUTED = Color(0xFF6B5B4A)
private val GREEN_DARK = Color(0xFF2E7D4F)
private val GREEN_BG = Color(0xFFEAF7E3)
private val SAND_BORDER = Color(0xFFE8DFCF)
private val AMBER_BG = Color(0xFFFFF3D6)

private fun nowEpochSec(): Long = System.currentTimeMillis() / 1000

private fun todayEpochDay(): Long =
    java.time.LocalDate.now().toEpochDay()

private fun minutesWord(minutes: Long): String =
    if (minutes == 1L) "1 Minute" else "$minutes Minuten"

/**
 * Seiten-Gerüst, Mobile First (docs/LAYOUT.md): eine Spalte,
 * Inhalt zentriert/begrenzt und scrollbar, Navigation in
 * der bottomBar unten in der Daumenzone – auf
 * Tablet/Foldable offen in den unteren Ecken.
 */
@Composable
private fun ScreenColumn(
    onBack: (() -> Unit)? = null,
    backLabel: String = "‹ Zurück",
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    primaryEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    AdaptiveContent(
        bottomBar = if (onBack != null || onPrimary != null) {
            {
                ThumbNavBar(
                    onBack = onBack,
                    backLabel = backLabel,
                    primaryLabel = primaryLabel,
                    onPrimary = onPrimary,
                    primaryEnabled = primaryEnabled
                )
            }
        } else {
            null
        }
    ) {
        CenteredScrollColumn(
            modifier = Modifier.fillMaxSize(),
            verticalPadding = 16.dp
        ) { content() }
    }
}

/** Einheitliche Kopfzeile – Zurück unten beim Daumen. */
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

/**
 * Zeit-Anzeige für Kinder: Basiszeit und Zusatzzeit
 * getrennt und ruhig. Ist die Zeit für heute um, ist das
 * ein Tagesabschluss – kein Druck, morgen gibt es neue
 * Basiszeit. TalkBack liest die ganze Anzeige als einen Satz.
 */
@Composable
fun TimeBanner(child: ChildProfile, extraTimeEnabled: Boolean = false) {
    val effective = ParentModeLogic.effectiveRemainingSeconds(child)
    val baseMinutes = child.baseMinutesCeil
    val extraMinutes = child.extraMinutesCeil
    val showExtra = extraMinutes > 0 || extraTimeEnabled
    val cappedByDailyMax = child.dailyMaxMinutes > 0 &&
        effective < child.baseRemainingSeconds + child.extraBalanceSeconds
    val lines = mutableListOf<String>()
    if (effective <= 0) {
        lines += "Deine Spielzeit für heute ist um. " +
            "Morgen gibt es neue Basiszeit 🌅"
        lines += "Dein Wusel freut sich trotzdem über deinen Besuch!"
    } else {
        lines += "🌅 Deine Basiszeit heute: noch " +
            minutesWord(baseMinutes)
        if (showExtra) {
            lines += "⭐ Zusatzzeit: " + minutesWord(extraMinutes)
        }
        if (cappedByDailyMax) {
            lines += "Heute noch spielbar: " +
                minutesWord((effective + 59) / 60) +
                " (unser Tagesmaximum). Zusatzzeit bleibt erhalten."
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(GREEN_BG)
            .border(1.5.dp, Color(0xFFB8E4C0), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 12.dp)
            // Eindeutig fuer Tests: Teiltexte stehen auch in
            // Absprache-Karte/Zusammenfassung (mehrere Knoten).
            .testTag("time_banner")
            .semantics(mergeDescendants = true) {
                contentDescription = lines.joinToString(" ")
            }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            lines.forEachIndexed { index, line ->
                Text(
                    text = line,
                    fontSize = if (index == 0) 18.sp else 15.sp,
                    fontWeight = if (index == 0) {
                        FontWeight.Bold
                    } else {
                        FontWeight.Normal
                    },
                    color = INK
                )
            }
        }
    }
}

/** Absprache-Karte in Kindersprache, jederzeit einsehbar. */
@Composable
fun AgreementCard(state: ParentModeState, child: ChildProfile) {
    val text = ParentModeLogic.agreementText(state, child)
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
            .border(1.5.dp, SAND_BORDER, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = "Unsere Absprache. $text"
                },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "Unsere Absprache 🤝", fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold, color = GREEN_DARK
            )
            Text(text, fontSize = 16.sp, color = INK)
        }
    }
}

/**
 * Freundliche Erinnerung auf Home: höchstens einmal pro
 * Beitrag und Tag (lokal gemerkt, kein Konto/keine Cloud),
 * nie während einer Runde – die Karte steht nur auf Home.
 * „Heute nicht“ ist eine erlaubte Antwort ohne Konsequenz.
 */
@Composable
fun FamilyReminderCard(
    state: ParentModeState,
    child: ChildProfile,
    todayEpochDay: Long,
    onStateChange: (ParentModeState) -> Unit,
    onOpenAgreement: () -> Unit
) {
    val task = ParentModeLogic.reminderTask(
        state, child.id, todayEpochDay
    ) ?: return
    val context = LocalContext.current
    val prefs = remember {
        context.getSharedPreferences(
            "family_reminder", android.content.Context.MODE_PRIVATE
        )
    }
    val shownKey = "shown_${child.id}_${task.id}"
    var hidden by remember(task.id, todayEpochDay) {
        mutableStateOf(prefs.getLong(shownKey, -1) == todayEpochDay)
    }
    LaunchedEffect(task.id, todayEpochDay) {
        prefs.edit().putLong(shownKey, todayEpochDay).apply()
    }
    if (hidden) return
    Card(
        colors = CardDefaults.cardColors(containerColor = AMBER_BG),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
            .testTag("family_reminder")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "Heute in unserer Absprache: ${task.title}",
                fontSize = 17.sp, fontWeight = FontWeight.Bold,
                color = INK
            )
            Text(
                "Magst du heute noch? Nur wenn du magst 💛",
                fontSize = 15.sp, color = MUTED
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenAgreement,
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(
                        "Ja, gleich", fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = { hidden = true },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) { Text("Später") }
                OutlinedButton(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.dismissToday(
                                state, task.id, todayEpochDay
                            )
                        )
                        hidden = true
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) { Text("Heute nicht") }
            }
        }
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
                title, fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = GREEN_DARK, textAlign = TextAlign.Center
            )
            Text(
                subtitle, fontSize = 15.sp, color = MUTED,
                textAlign = TextAlign.Center
            )
            Text(
                text = "●".repeat(pin.length) +
                    "○".repeat(6 - pin.length),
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
                    error, fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFB3261E),
                    textAlign = TextAlign.Center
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
                            modifier = Modifier.size(
                                width = 84.dp, height = 60.dp
                            ).testTag(
                                if (key == "⌫") "pin_key_back"
                                else "pin_key_$key"
                            ),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                key, fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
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
 * Familien-Gate: beim ersten Mal PIN setzen (zweimal
 * eingeben), danach PIN prüfen inkl. Fehlversuch-Verzögerung.
 * Ehrlich: Es gibt keine PIN-Wiederherstellung.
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
        Header("Familienbereich 🔐")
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
            InfoCard(
                "Wuselfang ist für Kinder von 6 bis 10. Jüngere " +
                    "spielen am besten zusammen mit einem " +
                    "Erwachsenen. 💛"
            )
            InfoCard(
                "Bitte die PIN aufschreiben und sicher verwahren: " +
                    "Es gibt keine Wiederherstellung, weil alles " +
                    "nur lokal auf diesem Gerät liegt – kein " +
                    "Konto, keine Cloud."
            )
        } else {
            PinPad(
                title = "Eltern-PIN eingeben",
                subtitle = "Nur für Eltern – hier pflegt ihr eure " +
                    "Familienabsprache.",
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
 * Profilauswahl beim Start / Kind wechseln (Eltern-Modus
 * aktiv). Jeder Wechsel verlangt eine PIN: die Kind-PIN
 * des Ziel-Kindes, falls gesetzt, sonst die Eltern-PIN;
 * die Eltern-PIN geht immer als Override. Jeder hat seine
 * eigene Absprache. Abbrechen bleibt beim aktuellen Kind.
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
        primaryLabel = "Familienbereich 🔐",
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
                    "Noch kein Kinderprofil da. Eltern richten im " +
                        "Familienbereich gemeinsam das erste Profil " +
                        "ein. 👨‍👩‍👧"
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
                        .testTag("child_pick_${child.name}")
                        .clickable {
                            if (isCurrent) {
                                onPick(child.id)
                            } else {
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
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = INK
                        )
                        val effective =
                            ParentModeLogic.effectiveRemainingSeconds(child)
                        Text(
                            when {
                                isCurrent -> "Gerade aktiv"
                                effective > 0 ->
                                    "🌅 Basiszeit noch " +
                                        minutesWord(child.baseMinutesCeil) +
                                        if (child.extraMinutesCeil > 0) {
                                            " · ⭐ Zusatzzeit " +
                                                minutesWord(
                                                    child.extraMinutesCeil
                                                )
                                        } else {
                                            ""
                                        }
                                else ->
                                    "Zeit für heute um – morgen " +
                                        "gibt es neue Basiszeit 🌅"
                            },
                            fontSize = 15.sp, color = MUTED
                        )
                    }
                    Text("🔐", fontSize = 20.sp)
                    Text(
                        "›", fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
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

/** Kleine, sekundäre Zusatzzeit-Zeile am Beitrag (falls aktiv). */
private fun extraLine(
    state: ParentModeState, child: ChildProfile, task: ChoreTask
): String? {
    if (!state.extraTimeEnabled || task.extraMinutes <= 0 ||
        ParentModeLogic.isHomeworkTitle(task.title)
    ) {
        return null
    }
    return if (child.extraEarnedTodayMinutes >=
        state.extraDailyCapMinutes
    ) {
        "Heute gibt es keine Zusatzzeit mehr – " +
            "Danke zählt trotzdem 💛"
    } else {
        "⭐ +${task.extraMinutes} Min. Zusatzzeit nach dem Danke"
    }
}

private fun statusText(task: ChoreTask, today: Long): String =
    when (task.status) {
        ChoreStatus.AVAILABLE ->
            if (task.dismissedEpochDay == today) {
                "Heute nicht – morgen wieder 💛"
            } else {
                "Offen – magst du?"
            }
        ChoreStatus.PENDING -> "Erledigt ✓ – wartet auf Danke 💛"
        ChoreStatus.DONE -> when (task.repeat) {
            ChoreRepeat.DAILY -> "Danke! ✓ Morgen wieder 🌅"
            ChoreRepeat.WEEKLY -> "Danke! ✓ Nächste Woche wieder 📅"
            ChoreRepeat.ONCE -> "Danke! ✓ Geschafft 🎉"
        }
    }

/**
 * Kind-Ansicht „Unsere Absprache“: Absprache-Karte, Zeit
 * getrennt, Beiträge nach Kategorie mit Feier beim
 * Erledigen und eigenem Vorschlag. Beiträge sind nie
 * Bedingung zum Spielen – auch bei Zeit-um bleibt alles
 * hier besuchbar.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChildTasksScreen(
    state: ParentModeState,
    child: ChildProfile,
    onStateChange: (ParentModeState) -> Unit,
    onBack: () -> Unit,
    onParentArea: () -> Unit,
    feedback: FeedbackPlayer? = null,
    /** Hintergrund-Animation an? Feier respektiert sie. */
    animated: Boolean = true
) {
    val today = todayEpochDay()
    val tasks = state.tasksFor(child.id)
    val active = tasks.filter { !it.proposedByChild }
    val proposed = tasks.filter { it.proposedByChild }
    val effective = ParentModeLogic.effectiveRemainingSeconds(child)
    var celebration by remember(child.id) { mutableStateOf<String?>(null) }
    var proposalTitle by remember(child.id) { mutableStateOf("") }
    var proposalCategory by remember(child.id) {
        mutableStateOf(ChoreCategory.HOME)
    }
    var proposalRepeat by remember(child.id) {
        mutableStateOf(ChoreRepeat.DAILY)
    }
    var proposalNote by remember(child.id) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val systemAnimates = remember {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }
    LaunchedEffect(celebration) {
        if (celebration != null) {
            delay(5000)
            celebration = null
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScreenColumn(
            onBack = onBack,
            primaryLabel = "Familienbereich 🔐",
            onPrimary = onParentArea
        ) {
            Header("Unsere Absprache 💛")
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FigurePreview(
                    figure = child.figure, modifier = Modifier.size(64.dp)
                )
                Text(
                    "Hallo ${child.name.ifEmpty { "Wusel" }}! 👋",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold, color = INK
                )
            }
            TimeBanner(child, state.extraTimeEnabled)
            AgreementCard(state, child)

            if (celebration != null) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = AMBER_BG
                    ),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                        .border(
                            1.5.dp, Color(0xFFFFB84D),
                            RoundedCornerShape(24.dp)
                        )
                        .testTag("contribution_celebration")
                ) {
                    Text(
                        "💬 $celebration",
                        modifier = Modifier.padding(16.dp),
                        fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = INK
                    )
                }
            }

            if (effective <= 0) {
                InfoCard(
                    "Deine Spielzeit für heute ist um. Morgen gibt " +
                        "es neue Basiszeit 🌅 Dein Wusel, dein Album " +
                        "und unsere Absprache bleiben immer für dich " +
                        "da." + if (state.extraTimeEnabled) {
                        " Zusatzzeit gibt es für Beiträge, wenn du magst."
                    } else {
                        ""
                    }
                )
            } else if (!ParentModeLogic.canEnterSession(child)) {
                InfoCard(
                    "Heute ist nur noch ganz wenig Zeit übrig – für " +
                        "eine neue Runde reicht sie nicht mehr. " +
                        "Morgen gibt es neue Basiszeit 🌅 Dein Wusel " +
                        "freut sich trotzdem über deinen Besuch!"
                )
            }
            if (state.extraTimeEnabled &&
                child.extraEarnedTodayMinutes >=
                state.extraDailyCapMinutes
            ) {
                InfoCard(
                    "Heute gibt es keine Zusatzzeit mehr – " +
                        "Danke zählt trotzdem 💛"
                )
            }

            SectionTitle("Unsere Beiträge 💛")
            if (active.isEmpty()) {
                InfoCard(
                    "Noch keine Beiträge abgemacht. Das sprechen " +
                        "wir zusammen im Familienbereich ab – oder " +
                        "du schlägst unten etwas vor."
                )
            }
            ChoreCategory.entries.forEach { category ->
                val inCategory = active.filter { it.category == category }
                if (inCategory.isEmpty()) return@forEach
                Text(
                    category.label, fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold, color = GREEN_DARK
                )
                inCategory.forEach { task ->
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
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        task.title, fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = INK
                                    )
                                    Text(
                                        "${task.repeat.label} · " +
                                            statusText(task, today),
                                        fontSize = 14.sp, color = MUTED
                                    )
                                    extraLine(state, child, task)?.let {
                                        Text(
                                            it, fontSize = 13.sp,
                                            color = MUTED
                                        )
                                    }
                                }
                                Text(
                                    when (task.status) {
                                        ChoreStatus.AVAILABLE -> "🌼"
                                        ChoreStatus.PENDING -> "💛"
                                        ChoreStatus.DONE -> "✅"
                                    },
                                    fontSize = 24.sp
                                )
                            }
                            when (task.status) {
                                ChoreStatus.AVAILABLE -> Button(
                                    onClick = {
                                        // Vertrauens-Beiträge feiert
                                        // MainActivity beim Danke
                                        // (Banner + Sound), sonst hier.
                                        if (!task.autoThanks) {
                                            feedback?.play(SoundId.CHEER)
                                        }
                                        celebration =
                                            "Danke für „${task.title}“! 💛"
                                        onStateChange(
                                            ParentModeLogic.markDone(
                                                state, task.id, today
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                        .heightIn(min = 56.dp)
                                        .testTag("child_task_done"),
                                    shape = RoundedCornerShape(28.dp)
                                ) {
                                    Text(
                                        "Erledigt ✓", fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                ChoreStatus.PENDING -> OutlinedButton(
                                    onClick = {
                                        celebration = null
                                        onStateChange(
                                            ParentModeLogic.undoMarkDone(
                                                state, task.id
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                        .heightIn(min = 52.dp),
                                    shape = RoundedCornerShape(26.dp)
                                ) {
                                    Text(
                                        "Doch nicht – nochmal schauen",
                                        fontSize = 16.sp
                                    )
                                }
                                ChoreStatus.DONE -> Unit
                            }
                        }
                    }
                }
            }

            if (proposed.isNotEmpty()) {
                SectionTitle("Deine Vorschläge 🌱")
                proposed.forEach { task ->
                    InfoCard(
                        "„${task.title}“ – vorgeschlagen, wartet auf " +
                            "Abgemacht im Familienbereich 🤝"
                    )
                }
            }

            SectionTitle("Ich möchte … 🌱")
            Text(
                "Schlag einen eigenen Beitrag vor. Zusammen " +
                    "sprechen wir ihn dann ab.",
                fontSize = 15.sp, color = MUTED
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CHORE_TEMPLATES.forEach { template ->
                    FilterChip(
                        selected = proposalTitle == template.title,
                        onClick = {
                            proposalTitle = template.title
                            proposalCategory = template.category
                            proposalRepeat = template.repeat
                            proposalNote = null
                        },
                        label = { Text(template.title) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            OutlinedTextField(
                value = proposalTitle,
                onValueChange = {
                    proposalTitle = it.take(48)
                    proposalNote = null
                },
                label = { Text("Mein Vorschlag") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .testTag("child_proposal_title")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoreCategory.entries.forEach { category ->
                    FilterChip(
                        selected = proposalCategory == category,
                        onClick = { proposalCategory = category },
                        label = { Text(category.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                ChoreRepeat.entries.forEach { repeat ->
                    FilterChip(
                        selected = proposalRepeat == repeat,
                        onClick = { proposalRepeat = repeat },
                        label = { Text(repeat.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            if (proposalNote != null) {
                Text(proposalNote!!, fontSize = 15.sp, color = MUTED)
            }
            Button(
                onClick = {
                    val title = proposalTitle.trim()
                    if (tasks.any {
                            it.title.equals(title, ignoreCase = true)
                        }
                    ) {
                        proposalNote =
                            "Das steht schon in unserer Absprache 💛"
                    } else {
                        onStateChange(
                            ParentModeLogic.proposeTask(
                                state,
                                ChoreTask(
                                    id = newLocalId("t"),
                                    childId = child.id,
                                    title = title,
                                    repeat = proposalRepeat,
                                    category = proposalCategory
                                )
                            )
                        )
                        proposalTitle = ""
                        proposalNote =
                            "Vorgeschlagen 🌱 Zusammen sprechen " +
                                "wir es im Familienbereich ab."
                    }
                },
                enabled = proposalTitle.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    .testTag("child_propose_task"),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(
                    "Beitrag vorschlagen 🌱", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        // Feier-Konfetti nur, wenn Bewegung erlaubt ist
        // (Einstellung + System-Animationsskala).
        if (celebration != null && animated && systemAnimates) {
            ConfettiOverlay(modifier = Modifier.fillMaxSize())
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
            onClick = onMinus, modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("−", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
        Text(
            valueText, fontSize = 17.sp,
            fontWeight = FontWeight.ExtraBold, color = INK
        )
        OutlinedButton(
            onClick = onPlus, modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) { Text("+", fontSize = 22.sp, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = INK)
            Text(subtitle, fontSize = 14.sp, color = MUTED)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (switchTag != null) {
                Modifier.testTag(switchTag)
            } else {
                Modifier
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorPicker(selectedArgb: Long, onSelect: (Long) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        FIGURE_BODY_COLORS.forEach { argb ->
            val selected = argb == selectedArgb
            Box(
                modifier = Modifier
                    .size(48.dp)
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

private enum class SetupStep { CHILD, BASE, CONTRIBUTIONS, EXTRA, AGREEMENT }

/**
 * Gemeinsame Einrichtung (Konzept §4.1), pragmatisch als
 * ein Flow im Familienbereich: Kind (Name, Wusel-Farbe,
 * optionale Kind-PIN) → Basiszeit vereinbaren → Kind
 * wählt 2–4 Beiträge → Zusatzzeit-Frage (Default Nein)
 * → Absprache-Karte mit „Abgemacht 🤝“. Erst dann wird
 * gespeichert; die Basiszeit ist heute schon voll da.
 * Vereinfacht: Wusel-Gestaltung hier nur Farbe (Rest im
 * Figur-Bereich), Zusatzzeit ist eine Familien-Einstellung.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SetupWizard(
    state: ParentModeState,
    todayEpochDay: Long,
    onStateChange: (ParentModeState) -> Unit,
    onDone: (String) -> Unit,
    onCancel: () -> Unit
) {
    var step by remember { mutableStateOf(SetupStep.CHILD) }
    val childId = remember { newLocalId("k") }
    var name by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(FIGURE_BODY_COLORS[0]) }
    var childPin by remember { mutableStateOf("") }
    var baseMinutes by remember {
        mutableIntStateOf(ParentModeLogic.DEFAULT_BASE_MINUTES)
    }
    var selectedTitles by remember { mutableStateOf<Set<String>>(emptySet()) }
    // Default Nein bei Neueinrichtung; bei Geschwistern
    // bleibt die Familien-Einstellung, wie sie ist.
    var extraChoice by remember { mutableStateOf(state.extraTimeEnabled) }

    val draftChild = ChildProfile(
        id = childId,
        name = name.trim().ifEmpty { "Wusel" },
        figure = FigureConfig(bodyColorArgb = color),
        dailyBaseMinutes = baseMinutes
    )
    val draftTasks = CHORE_TEMPLATES
        .filter { it.title in selectedTitles }
        .map {
            it.toTask(
                id = newLocalId("t"), childId = childId,
                withSuggestedExtra = extraChoice
            )
        }
    val draftState = state.copy(
        children = state.children + draftChild,
        tasks = state.tasks + draftTasks,
        extraTimeEnabled = extraChoice
    )

    fun finish() {
        var next = ParentModeLogic.addChild(state, draftChild, todayEpochDay)
        draftTasks.forEach { task ->
            next = ParentModeLogic.addTask(next, task)
        }
        if (childPin.isNotEmpty()) {
            next = ParentModeLogic.setChildPin(
                next, childId, childPin, newPinSalt()
            )
        }
        next = next.copy(
            enabled = true,
            extraTimeEnabled = extraChoice,
            agreementVersion = 2,
            migratedFromV1 = false
        )
        onStateChange(next)
        onDone(childId)
    }

    val primaryLabel = when (step) {
        SetupStep.AGREEMENT -> "Abgemacht 🤝"
        else -> "Weiter ›"
    }
    val primaryEnabled = when (step) {
        SetupStep.CHILD -> name.isNotBlank() &&
            (childPin.isEmpty() || ParentModeLogic.isValidPin(childPin))
        SetupStep.CONTRIBUTIONS -> selectedTitles.size in 2..4
        else -> true
    }
    ScreenColumn(
        onBack = {
            step = when (step) {
                SetupStep.CHILD -> {
                    onCancel()
                    step
                }
                SetupStep.BASE -> SetupStep.CHILD
                SetupStep.CONTRIBUTIONS -> SetupStep.BASE
                SetupStep.EXTRA -> SetupStep.CONTRIBUTIONS
                SetupStep.AGREEMENT -> SetupStep.EXTRA
            }
        },
        backLabel = if (step == SetupStep.CHILD) {
            "‹ Abbrechen"
        } else {
            "‹ Zurück"
        },
        primaryLabel = primaryLabel,
        primaryEnabled = primaryEnabled,
        onPrimary = {
            step = when (step) {
                SetupStep.CHILD -> SetupStep.BASE
                SetupStep.BASE -> SetupStep.CONTRIBUTIONS
                SetupStep.CONTRIBUTIONS -> SetupStep.EXTRA
                SetupStep.EXTRA -> SetupStep.AGREEMENT
                SetupStep.AGREEMENT -> {
                    finish()
                    step
                }
            }
        }
    ) {
        Header("Gemeinsam einrichten 💛")
        when (step) {
            SetupStep.CHILD -> {
                SectionTitle("Wer spielt mit? 🐾")
                Text(
                    "Am besten zusammen mit dem Kind einrichten – " +
                        "keine geheimen Einstellungen.",
                    fontSize = 15.sp, color = MUTED
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(16) },
                    label = { Text("Name des Kindes") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                        .testTag("parent_new_child_name")
                )
                Text(
                    "Wusel-Farbe (den Rest gestaltet ihr später " +
                        "zusammen im Figur-Bereich):",
                    fontSize = 15.sp, color = MUTED
                )
                ColorPicker(color) { color = it }
                OutlinedTextField(
                    value = childPin,
                    onValueChange = { input ->
                        childPin = input.filter { it.isDigit() }.take(6)
                    },
                    label = {
                        Text("Kind-PIN (optional, 4–6 Ziffern)")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Ohne Kind-PIN ist für den Profilwechsel die " +
                        "Eltern-PIN nötig. Jeder hat seine eigene " +
                        "Absprache.",
                    fontSize = 14.sp, color = MUTED
                )
            }
            SetupStep.BASE -> {
                SectionTitle("Basiszeit vereinbaren 🌅")
                InfoCard(
                    "Diese Zeit gehört ${draftChild.name} jeden " +
                        "Tag. Sie wird nie weggenommen – auch nicht " +
                        "als Strafe. Morgen gibt es sie wieder neu."
                )
                StepperRow(
                    label = "Basiszeit pro Tag",
                    valueText = "$baseMinutes Min.",
                    onMinus = {
                        baseMinutes = (baseMinutes - 5).coerceAtLeast(
                            ParentModeLogic.MIN_BASE_MINUTES
                        )
                    },
                    onPlus = {
                        baseMinutes = (baseMinutes + 5).coerceAtMost(
                            ParentModeLogic.MAX_BASE_MINUTES
                        )
                    }
                )
                Text(
                    "Mindestens ${ParentModeLogic.MIN_BASE_MINUTES} " +
                        "Minuten, damit sich Spielen lohnt. " +
                        "Änderungen gelten später immer erst ab " +
                        "morgen – heute bleibt es wie abgemacht.",
                    fontSize = 14.sp, color = MUTED
                )
            }
            SetupStep.CONTRIBUTIONS -> {
                SectionTitle("Was möchtest du übernehmen? 💛")
                Text(
                    "${draftChild.name} wählt 2 bis 4 Beiträge aus. " +
                        "Wenig anfangen schlägt lange Liste. " +
                        "Beiträge sind keine Bedingung zum Spielen.",
                    fontSize = 15.sp, color = MUTED
                )
                ChoreCategory.entries.forEach { category ->
                    Text(
                        category.label, fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GREEN_DARK
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CHORE_TEMPLATES
                            .filter { it.category == category }
                            .forEach { template ->
                                val selected =
                                    template.title in selectedTitles
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedTitles = if (selected) {
                                            selectedTitles - template.title
                                        } else if (
                                            selectedTitles.size < 4
                                        ) {
                                            selectedTitles + template.title
                                        } else {
                                            selectedTitles
                                        }
                                    },
                                    label = {
                                        Text(
                                            template.title +
                                                if (selected) " ✓" else ""
                                        )
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("setup_contribution")
                                )
                            }
                    }
                }
                Text(
                    "${selectedTitles.size} von 2–4 ausgewählt",
                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    color = INK
                )
                OutlinedButton(
                    onClick = { step = SetupStep.EXTRA },
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text("Beiträge später zusammen absprechen")
                }
            }
            SetupStep.EXTRA -> {
                SectionTitle("Zusatzzeit für Beiträge? ⭐")
                Text(
                    "Soll es für manche Beiträge Zusatzzeit geben? " +
                        "Das ist nicht nötig, damit Beiträge zählen – " +
                        "Danke zählt immer. Zusatzzeit gilt für die " +
                        "ganze Familie und lässt sich später ändern; " +
                        "vorhandene Zusatzzeit bleibt immer erhalten.",
                    fontSize = 15.sp, color = MUTED
                )
                ToggleRow(
                    title = "Zusatzzeit für Beiträge",
                    subtitle = if (extraChoice) {
                        "An – pro Beitrag einstellbar, mit " +
                            "Tagesdeckel"
                    } else {
                        "Aus (empfohlen zum Start)"
                    },
                    checked = extraChoice,
                    onCheckedChange = { extraChoice = it },
                    switchTag = "setup_extra_switch"
                )
                if (extraChoice) {
                    InfoCard(
                        "Die Vorschläge der Vorlagen werden für " +
                            "die gewählten Beiträge übernommen " +
                            "(Hausaufgaben nie). Anpassen geht " +
                            "danach im Familienbereich."
                    )
                }
            }
            SetupStep.AGREEMENT -> {
                SectionTitle("Unsere Absprache 🤝")
                Text(
                    "Zusammen anschauen – und wenn es für beide " +
                        "passt: Abgemacht!",
                    fontSize = 15.sp, color = MUTED
                )
                AgreementCard(draftState, draftChild)
                InfoCard(
                    "Die Basiszeit ist heute schon voll da. Die " +
                        "Absprache kann ${draftChild.name} jederzeit " +
                        "unter „Unsere Absprache“ ansehen."
                )
            }
        }
    }
}

/**
 * Familienbereich: Haltung, Wartet-auf-Danke, Vorschläge
 * des Kindes, Kinder mit Basiszeit/Tagesmaximum/Zusatzzeit,
 * Beiträge, Verlauf und Familien-Einstellungen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ParentAreaScreen(
    state: ParentModeState,
    todayEpochDay: Long,
    onStateChange: (ParentModeState) -> Unit,
    onBack: () -> Unit,
    onChangeParentPin: () -> Unit
) {
    var setupOpen by remember { mutableStateOf(false) }
    var selectedChildId by remember {
        mutableStateOf(state.children.firstOrNull()?.id)
    }
    val selected = state.child(selectedChildId) ?: state.children.firstOrNull()
    var confirmDeleteChild by remember { mutableStateOf(false) }
    var childPinInput by remember(selected?.id) { mutableStateOf("") }
    var newTaskTitle by remember { mutableStateOf("") }
    var newTaskExtra by remember { mutableIntStateOf(0) }
    var newTaskRepeat by remember { mutableStateOf(ChoreRepeat.DAILY) }
    var newTaskCategory by remember { mutableStateOf(ChoreCategory.HOME) }
    var newTaskAuto by remember { mutableStateOf(false) }
    var showMigrationAgreement by remember { mutableStateOf(false) }
    var reviewDismissed by remember { mutableStateOf(false) }

    if (setupOpen) {
        SetupWizard(
            state = state,
            todayEpochDay = todayEpochDay,
            onStateChange = onStateChange,
            onDone = { childId ->
                selectedChildId = childId
                setupOpen = false
            },
            onCancel = { setupOpen = false }
        )
        return
    }

    ScreenColumn(
        onBack = onBack,
        primaryLabel = "Fertig ✓",
        onPrimary = onBack
    ) {
        Header("Familienbereich 👨‍👩‍👧")
        InfoCard(
            "Basiszeit gehört eurem Kind und wird nie als Strafe " +
                "weggenommen. Beiträge sind Familienbeiträge aus " +
                "eurer Absprache – die App erinnert freundlich " +
                "und sagt Danke, sie rechnet nicht ab. 💛"
        )

        if (state.migratedFromV1) {
            SectionTitle("Neu: unsere Familienabsprache 💛")
            InfoCard(
                "Heute gibt es die Basiszeit zusätzlich – ab " +
                    "morgen läuft es wie abgemacht. Eure bisherige " +
                    "Zeit bleibt als Zusatzzeit erhalten. " +
                    "Zusatzzeit ist jetzt optional und kann unten " +
                    "abgeschaltet werden, ohne dass vorhandene " +
                    "Zusatzzeit verfällt. Zeit läuft ab jetzt nur " +
                    "noch beim Spielen – Wusel besuchen, Album " +
                    "und Absprache zählen nie."
            )
            if (showMigrationAgreement) {
                state.children.forEach { child ->
                    AgreementCard(state, child)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        showMigrationAgreement = !showMigrationAgreement
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(
                        if (showMigrationAgreement) {
                            "Absprache ausblenden"
                        } else {
                            "Absprache ansehen"
                        }
                    )
                }
                Button(
                    onClick = {
                        onStateChange(
                            state.copy(
                                agreementVersion = 2,
                                migratedFromV1 = false
                            )
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 52.dp)
                        .testTag("migration_agree"),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(
                        "Abgemacht 🤝", fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (!reviewDismissed &&
            ParentModeLogic.weeklyReviewDue(state, todayEpochDay)
        ) {
            SectionTitle("Unser Wochen-Review 💛")
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
                    .testTag("weekly_review")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "2 Minuten zusammen: Was hat diese Woche " +
                            "gut geklappt? Beiträge tauschen? " +
                            "Basiszeit anpassen (gilt ab morgen)?",
                        fontSize = 15.sp, color = INK
                    )
                    Text(
                        "Regeln ändern wir in Ruhe, nicht mitten " +
                            "im Spiel.",
                        fontSize = 14.sp, color = MUTED
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                onStateChange(
                                    ParentModeLogic.markWeeklyReviewDone(
                                        state, todayEpochDay
                                    )
                                )
                            },
                            modifier = Modifier.weight(1f)
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(26.dp)
                        ) {
                            Text(
                                "Review gemacht ✓",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(
                            onClick = { reviewDismissed = true },
                            modifier = Modifier.weight(1f)
                                .heightIn(min = 52.dp),
                            shape = RoundedCornerShape(26.dp)
                        ) { Text("Später") }
                    }
                }
            }
        }

        SettingsGroup(
            icon = "👨‍👩‍👧", title = "Eltern-Modus",
            subtitle = "Nur Wuselfang auf diesem Gerät, alles lokal"
        ) {
            SettingsToggleRow(
                title = if (state.enabled) "An" else "Aus",
                subtitle = if (state.enabled) {
                    "Kinder wählen ihr Profil (PIN) und spielen " +
                        "mit ihrer Basiszeit"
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
                    "Basiszeit und Zusatzzeit werden nie als " +
                    "Strafe gestrichen. 💛",
                fontSize = 13.sp, color = MUTED
            )
            Text(
                "Zeit läuft nur beim Spielen 🎮 – Wusel " +
                    "besuchen, Album schauen, Absprache lesen " +
                    "und Beiträge markieren zählen nie.",
                fontSize = 13.sp, color = MUTED
            )
        }

        // ---------- Familien-Einstellungen ----------
        SettingsGroup(
            icon = "💛", title = "Familien-Einstellungen",
            subtitle = "Gilt für alle Kinder, wirkt sofort"
        ) {
            ToggleRow(
                title = "Zusatzzeit für Beiträge ⭐",
                subtitle = if (state.extraTimeEnabled) {
                    "An – pro Beitrag einstellbar"
                } else {
                    "Aus – Danke zählt trotzdem, vorhandene " +
                        "Zusatzzeit bleibt spielbar"
                },
                checked = state.extraTimeEnabled,
                onCheckedChange = {
                    onStateChange(state.copy(extraTimeEnabled = it))
                },
                switchTag = "extra_time_switch"
            )
            if (state.extraTimeEnabled) {
                StepperRow(
                    label = "Zusatzzeit-Tagesdeckel",
                    valueText = "${state.extraDailyCapMinutes} Min.",
                    onMinus = {
                        onStateChange(
                            state.copy(
                                extraDailyCapMinutes =
                                    (state.extraDailyCapMinutes - 5)
                                        .coerceAtLeast(0)
                            )
                        )
                    },
                    onPlus = {
                        onStateChange(
                            state.copy(
                                extraDailyCapMinutes =
                                    (state.extraDailyCapMinutes + 5)
                                        .coerceAtMost(120)
                            )
                        )
                    }
                )
                Text(
                    "So viel Zusatzzeit gibt es höchstens pro " +
                        "Tag und Kind aus Beiträgen. Danach wird " +
                        "trotzdem gefeiert und gedankt.",
                    fontSize = 13.sp, color = MUTED
                )
            }
            ToggleRow(
                title = "Freundliche Erinnerung 🌼",
                subtitle = if (state.remindersEnabled) {
                    "An – höchstens eine pro Beitrag und Tag, " +
                        "nur in der App"
                } else {
                    "Aus"
                },
                checked = state.remindersEnabled,
                onCheckedChange = {
                    onStateChange(state.copy(remindersEnabled = it))
                },
                switchTag = "reminders_switch"
            )
            ToggleRow(
                title = "Wöchentlicher Review 📅",
                subtitle = if (state.weeklyReviewEnabled) {
                    "An – einmal pro Woche hier angeboten, " +
                        "wegwischbar"
                } else {
                    "Aus"
                },
                checked = state.weeklyReviewEnabled,
                onCheckedChange = {
                    onStateChange(
                        state.copy(weeklyReviewEnabled = it)
                    )
                },
                switchTag = "weekly_review_switch"
            )
        }

        // ---------- Wartet auf Danke ----------
        SectionTitle("Wartet auf Danke 💛")
        if (state.pendingTasks.isEmpty()) {
            Text(
                "Gerade wartet nichts auf Danke. 🎉",
                fontSize = 15.sp, color = MUTED
            )
        } else {
            Button(
                onClick = {
                    onStateChange(
                        ParentModeLogic.thankAll(state, todayEpochDay)
                    )
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(28.dp)
            ) {
                Text(
                    "Allen danken (${state.pendingTasks.size}) 💛",
                    fontSize = 18.sp, fontWeight = FontWeight.Bold
                )
            }
            state.pendingTasks.forEach { task ->
                val child = state.child(task.childId)
                val childName = child?.name ?: "Kind"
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
                            task.category.label + " · erledigt ✓" +
                                if (child != null) {
                                    extraLine(state, child, task)
                                        ?.let { " · $it" } ?: ""
                                } else {
                                    ""
                                },
                            fontSize = 14.sp, color = MUTED
                        )
                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.thank(
                                            state, task.id,
                                            todayEpochDay
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("parent_thank"),
                                shape = RoundedCornerShape(26.dp)
                            ) {
                                Text(
                                    "Danke! 💛",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.notQuiteYet(
                                            state, task.id
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(26.dp)
                            ) { Text("Noch nicht ganz") }
                        }
                    }
                }
            }
        }

        // ---------- Vorschläge des Kindes ----------
        if (state.proposedTasks.isNotEmpty()) {
            SectionTitle("Vorschläge eurer Kinder 🌱")
            state.proposedTasks.forEach { task ->
                val childName = state.child(task.childId)?.name ?: "Kind"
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
                            "$childName möchte übernehmen: ${task.title}",
                            fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            color = INK
                        )
                        Text(
                            "${task.category.label} · ${task.repeat.label}",
                            fontSize = 14.sp, color = MUTED
                        )
                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.confirmProposal(
                                            state, task.id
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("parent_confirm_proposal"),
                                shape = RoundedCornerShape(26.dp)
                            ) {
                                Text(
                                    "Abgemacht 🤝",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.rejectProposal(
                                            state, task.id
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                                    .heightIn(min = 52.dp),
                                shape = RoundedCornerShape(26.dp)
                            ) { Text("Lieber nicht") }
                        }
                    }
                }
            }
        }

        // ---------- Kinder ----------
        SectionTitle("Kinder 🐾")
        if (state.children.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.children.forEach { child ->
                    FilterChip(
                        selected = child.id == selected?.id,
                        onClick = {
                            selectedChildId = child.id
                            confirmDeleteChild = false
                        },
                        label = { Text(child.name.ifEmpty { "Wusel" }) },
                        // Eindeutig pro Kind: Name steht auch
                        // im Namensfeld darunter (2 Knoten,
                        // CI v0.19.5 KindA41839).
                        modifier = Modifier.heightIn(min = 48.dp)
                            .testTag(
                                "parent_child_chip_${child.name}"
                            )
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
                        .testTag("parent_child_name_field")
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
            TimeBanner(child, state.extraTimeEnabled)
            AgreementCard(state, child)
            Text(
                "Basiszeit heute noch: " +
                    minutesWord(child.baseMinutesCeil) +
                    " · Zusatzzeit: " +
                    minutesWord(child.extraMinutesCeil) +
                    " · heute gespielt: " +
                    "${child.usedTodaySeconds / 60} Min.",
                fontSize = 14.sp, color = MUTED,
                modifier = Modifier.testTag("parent_time_summary")
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.giftMinutes(state, child.id)
                        )
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) {
                    Text(
                        "Zeit schenken 🎁 +15 Min.",
                        fontSize = 16.sp, fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.adjustMinutes(state, child.id, 5)
                        )
                    },
                    modifier = Modifier.heightIn(min = 54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) { Text("+5") }
                OutlinedButton(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.adjustMinutes(state, child.id, -5)
                        )
                    },
                    modifier = Modifier.heightIn(min = 54.dp),
                    shape = RoundedCornerShape(27.dp)
                ) { Text("−5") }
            }
            Text(
                "Geschenk und Korrektur (±5) wirken nur auf die " +
                    "Zusatzzeit und stehen im Verlauf. Basiszeit " +
                    "wird nie korrigiert oder gestrichen.",
                fontSize = 13.sp, color = MUTED
            )

            val plannedBase = child.pendingBaseMinutes
                .takeIf { it >= 0 } ?: child.dailyBaseMinutes
            StepperRow(
                label = "Basiszeit pro Tag 🌅",
                valueText = "$plannedBase Min.",
                onMinus = {
                    onStateChange(
                        ParentModeLogic.setDailyBaseMinutes(
                            state, child.id,
                            (plannedBase - 5).coerceAtLeast(
                                ParentModeLogic.MIN_BASE_MINUTES
                            )
                        )
                    )
                },
                onPlus = {
                    onStateChange(
                        ParentModeLogic.setDailyBaseMinutes(
                            state, child.id,
                            (plannedBase + 5).coerceAtMost(
                                ParentModeLogic.MAX_BASE_MINUTES
                            )
                        )
                    )
                }
            )
            Text(
                if (child.pendingBaseMinutes >= 0) {
                    "Ab morgen: ${child.pendingBaseMinutes} Minuten " +
                        "Basiszeit. Heute bleibt es bei " +
                        "${child.dailyBaseMinutes}."
                } else {
                    "Änderungen gelten ab morgen – heute bleibt " +
                        "es bei ${child.dailyBaseMinutes} Minuten."
                },
                fontSize = 14.sp, color = MUTED
            )

            val plannedMax = child.pendingDailyMaxMinutes
                .takeIf { it >= 0 } ?: child.dailyMaxMinutes
            StepperRow(
                label = "Tagesmaximum",
                valueText = if (plannedMax == 0) {
                    "keins"
                } else {
                    "$plannedMax Min."
                },
                onMinus = {
                    onStateChange(
                        ParentModeLogic.setDailyMaxMinutes(
                            state, child.id,
                            if (plannedMax == 0) {
                                0
                            } else {
                                (plannedMax - 15).coerceAtLeast(
                                    plannedBase
                                )
                            }
                        )
                    )
                },
                onPlus = {
                    onStateChange(
                        ParentModeLogic.setDailyMaxMinutes(
                            state, child.id,
                            if (plannedMax == 0) {
                                maxOf(60, plannedBase)
                            } else {
                                (plannedMax + 15).coerceAtMost(
                                    ParentModeLogic.MAX_DAILY_MAX_MINUTES
                                )
                            }
                        )
                    )
                }
            )
            Text(
                "Familienrahmen für Basiszeit + Zusatzzeit pro " +
                    "Tag. Er ist nie kleiner als die Basiszeit, " +
                    "sonst wäre sie nicht garantiert. Zusatzzeit " +
                    "darüber bleibt erhalten. Senkungen gelten ab " +
                    "morgen, Erhöhungen sofort." +
                    if (child.pendingDailyMaxMinutes >= 0) {
                        " Ab morgen: " +
                            if (child.pendingDailyMaxMinutes == 0) {
                                "kein Tagesmaximum."
                            } else {
                                "${child.pendingDailyMaxMinutes} " +
                                    "Minuten."
                            }
                    } else {
                        ""
                    },
                fontSize = 14.sp, color = MUTED
            )
            if (plannedMax > 0) {
                OutlinedButton(
                    onClick = {
                        onStateChange(
                            ParentModeLogic.setDailyMaxMinutes(
                                state, child.id, 0
                            )
                        )
                    },
                    modifier = Modifier.heightIn(min = 52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) { Text("Kein Tagesmaximum") }
            }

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
                    modifier = Modifier.heightIn(min = 54.dp),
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
                    modifier = Modifier.heightIn(min = 52.dp),
                    shape = RoundedCornerShape(27.dp)
                ) { Text("Kind-PIN entfernen") }
            }

            // Beiträge des Kindes
            val childTasks = state.tasksFor(child.id)
                .filter { !it.proposedByChild }
            SectionTitle(
                "Unsere Beiträge für ${child.name.ifEmpty { "Wusel" }} 💛"
            )
            if (childTasks.size > 6) {
                InfoCard(
                    "Das ist viel auf einmal – weniger ist oft " +
                        "mehr 💛 (${childTasks.size} aktive Beiträge)"
                )
            }
            Text(
                "Vorlage antippen = Beitrag zur Absprache dazu:",
                fontSize = 14.sp, color = MUTED
            )
            ChoreCategory.entries.forEach { category ->
                Text(
                    category.label, fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold, color = GREEN_DARK
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CHORE_TEMPLATES
                        .filter { it.category == category }
                        .forEach { template ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    onStateChange(
                                        ParentModeLogic.addTask(
                                            state,
                                            template.toTask(
                                                id = newLocalId("t"),
                                                childId = child.id,
                                                withSuggestedExtra =
                                                    state.extraTimeEnabled
                                            )
                                        )
                                    )
                                },
                                label = {
                                    Text(
                                        template.title +
                                            if (state.extraTimeEnabled &&
                                                template
                                                    .suggestedExtraMinutes > 0
                                            ) {
                                                " · +" +
                                                    template
                                                        .suggestedExtraMinutes +
                                                    " Min. Zusatzzeit"
                                            } else {
                                                ""
                                            }
                                    )
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                }
            }
            OutlinedTextField(
                value = newTaskTitle,
                onValueChange = { newTaskTitle = it.take(48) },
                label = { Text("Eigener Beitrag") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
                    .testTag("parent_new_task_title")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ChoreCategory.entries.forEach { category ->
                    FilterChip(
                        selected = newTaskCategory == category,
                        onClick = { newTaskCategory = category },
                        label = { Text(category.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
                ChoreRepeat.entries.forEach { repeat ->
                    FilterChip(
                        selected = newTaskRepeat == repeat,
                        onClick = { newTaskRepeat = repeat },
                        label = { Text(repeat.label) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
            ToggleRow(
                title = "Vertrauens-Beitrag 🤝",
                subtitle = "Erledigt genügt – Danke kommt " +
                    "automatisch vom Wusel",
                checked = newTaskAuto,
                onCheckedChange = { newTaskAuto = it }
            )
            if (state.extraTimeEnabled) {
                if (ParentModeLogic.isHomeworkTitle(newTaskTitle)) {
                    Text(
                        "Hausaufgaben bekommen keine Zusatzzeit – " +
                            "Schule ist keine Familienleistung " +
                            "gegen Spielzeit.",
                        fontSize = 14.sp, color = MUTED
                    )
                } else {
                    StepperRow(
                        label = "Zusatzzeit ⭐",
                        valueText = "$newTaskExtra Min.",
                        onMinus = {
                            newTaskExtra =
                                (newTaskExtra - 5).coerceAtLeast(0)
                        },
                        onPlus = {
                            newTaskExtra = (newTaskExtra + 5).coerceAtMost(
                                ParentModeLogic.MAX_EXTRA_MINUTES_PER_TASK
                            )
                        }
                    )
                }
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
                                    .ifEmpty { "Beitrag" },
                                extraMinutes = if (
                                    state.extraTimeEnabled
                                ) {
                                    newTaskExtra
                                } else {
                                    0
                                },
                                repeat = newTaskRepeat,
                                autoThanks = newTaskAuto,
                                category = newTaskCategory
                            )
                        )
                    )
                    newTaskTitle = ""
                    newTaskExtra = 0
                },
                enabled = newTaskTitle.isNotBlank(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                    .testTag("parent_add_task"),
                shape = RoundedCornerShape(27.dp)
            ) {
                Text(
                    "Beitrag zur Absprache dazu 💛", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            childTasks.forEach { task ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = Color.White
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        // Titel steht auch in der Absprache-Karte:
                        // per Tag eindeutig (CI v0.19.7). Tag an der
                        // inneren Spalte statt an der Card: der
                        // Card-Knoten meldete im Emulator bounds
                        // 0,0,0,0 (nicht platziert, CI v0.19.10),
                        // die Spalte hat immer echtes Layout.
                        modifier = Modifier.padding(14.dp)
                            .testTag("parent_task_${task.title}"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    task.title, fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold, color = INK
                                )
                                Text(
                                    "${task.category.label} · " +
                                        "${task.repeat.label} · " +
                                        statusText(task, todayEpochDay) +
                                        if (task.autoThanks) {
                                            " · Vertrauen 🤝"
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
                                },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) { Text("Löschen") }
                        }
                        FlowRow(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp),
                            verticalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            ChoreCategory.entries.forEach { category ->
                                FilterChip(
                                    selected = task.category == category,
                                    onClick = {
                                        onStateChange(
                                            ParentModeLogic.updateTask(
                                                state, task.id
                                            ) {
                                                it.copy(category = category)
                                            }
                                        )
                                    },
                                    label = { Text(category.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                )
                            }
                            ChoreRepeat.entries.forEach { repeat ->
                                FilterChip(
                                    selected = task.repeat == repeat,
                                    onClick = {
                                        onStateChange(
                                            ParentModeLogic.updateTask(
                                                state, task.id
                                            ) { it.copy(repeat = repeat) }
                                        )
                                    },
                                    label = { Text(repeat.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                )
                            }
                        }
                        ToggleRow(
                            title = "Vertrauens-Beitrag 🤝",
                            subtitle = "Danke automatisch vom Wusel",
                            checked = task.autoThanks,
                            onCheckedChange = { auto ->
                                onStateChange(
                                    ParentModeLogic.updateTask(
                                        state, task.id
                                    ) { it.copy(autoThanks = auto) }
                                )
                            }
                        )
                        if (state.extraTimeEnabled) {
                            if (ParentModeLogic.isHomeworkTitle(
                                    task.title
                                )
                            ) {
                                Text(
                                    "Hausaufgaben: keine Zusatzzeit.",
                                    fontSize = 14.sp, color = MUTED
                                )
                            } else {
                                StepperRow(
                                    label = "Zusatzzeit ⭐",
                                    valueText = "${task.extraMinutes} Min.",
                                    onMinus = {
                                        onStateChange(
                                            ParentModeLogic.updateTask(
                                                state, task.id
                                            ) {
                                                it.copy(
                                                    extraMinutes =
                                                        (it.extraMinutes - 5)
                                                            .coerceAtLeast(0)
                                                )
                                            }
                                        )
                                    },
                                    onPlus = {
                                        onStateChange(
                                            ParentModeLogic.updateTask(
                                                state, task.id
                                            ) {
                                                it.copy(
                                                    extraMinutes =
                                                        (it.extraMinutes + 5)
                                                            .coerceAtMost(
                                                                ParentModeLogic
                                                                    .MAX_EXTRA_MINUTES_PER_TASK
                                                            )
                                                )
                                            }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Verlauf: Dankesbuch, keine Fehlerliste.
            if (child.history.isNotEmpty()) {
                SectionTitle("Verlauf 💛")
                child.history.take(20).forEach { entry ->
                    Text("• $entry", fontSize = 14.sp, color = MUTED)
                }
            }

            if (confirmDeleteChild) {
                InfoCard(
                    "Profil von ${child.name} mit Basiszeit, " +
                        "Zusatzzeit und Beiträgen wirklich löschen?"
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
                        modifier = Modifier.weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(26.dp)
                    ) { Text("Ja, löschen") }
                    OutlinedButton(
                        onClick = { confirmDeleteChild = false },
                        modifier = Modifier.weight(1f)
                            .heightIn(min = 52.dp),
                        shape = RoundedCornerShape(26.dp)
                    ) { Text("Abbrechen") }
                }
            } else {
                OutlinedButton(
                    onClick = { confirmDeleteChild = true },
                    modifier = Modifier.heightIn(min = 52.dp),
                    shape = RoundedCornerShape(27.dp)
                ) { Text("Profil löschen") }
            }
        }

        // Neues Kind: gemeinsamer Einrichtungs-Flow.
        SectionTitle("Neues Kind gemeinsam einrichten 🐣")
        Text(
            "Zusammen mit dem Kind: Basiszeit vereinbaren, " +
                "Beiträge auswählen, Absprache anschauen. " +
                "Wuselfang ist für Kinder von 6 bis 10; " +
                "Jüngere spielen am besten mit Begleitung.",
            fontSize = 14.sp, color = MUTED
        )
        Button(
            onClick = { setupOpen = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                .testTag("parent_add_child"),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                "Gemeinsam einrichten 💛", fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }

        SectionTitle("Sicherheit 🔐")
        OutlinedButton(
            onClick = onChangeParentPin,
            modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
            shape = RoundedCornerShape(27.dp)
        ) { Text("Eltern-PIN ändern", fontSize = 17.sp) }
        Text(
            "PIN bitte aufschreiben und sicher verwahren: Es " +
                "gibt keine Wiederherstellung, weil alles nur " +
                "lokal auf diesem Gerät liegt.",
            fontSize = 13.sp, color = MUTED
        )
        Spacer(modifier = Modifier.height(12.dp))
    }
}

/** Eltern-PIN ändern (neue PIN zweimal, schon im Bereich). */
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
            subtitle = "4–6 Ziffern, keine Geburtstage 🙈 " +
                "Bitte aufschreiben – keine Wiederherstellung.",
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
