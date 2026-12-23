package com.github.shaeusler15.wuselfang.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.Balance
import com.github.shaeusler15.wuselfang.core.CATCH_EFFECT_EMOJIS
import com.github.shaeusler15.wuselfang.core.CatchEffect
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.core.ChildProfile
import com.github.shaeusler15.wuselfang.core.RandomCharacter
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.data.JoystickSide
import com.github.shaeusler15.wuselfang.data.StoredProfile

/**
 * Bereiche des Startbildschirms (UI-Überarbeitung v0.5.0, Simons
 * Wunsch: „maximal überladen“ war der alte Ein-Bildschirm-Editor).
 * Start zeigt nur Figur/Name, drei Einstiege und die großen
 * Spiel-Buttons unten (daumenfreundlich); alles andere liegt in
 * klar getrennten Bereichen, einen Tipp entfernt.
 */
private enum class ProfileSection { HOME, FIGURE, GAME, SETTINGS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    stored: StoredProfile,
    feedback: FeedbackPlayer? = null,
    onChange: (StoredProfile) -> Unit,
    onPlay: () -> Unit,
    onCreateGame: () -> Unit,
    onJoinGame: () -> Unit,
    /** Aktives Kinderprofil (Eltern-Modus), null = Normalspiel. */
    child: ChildProfile? = null,
    onOpenTasks: () -> Unit = {},
    onSwitchChild: () -> Unit = {},
    onOpenParentMode: () -> Unit = {}
) {
    var section by remember { mutableStateOf(ProfileSection.HOME) }
    // System-Zurück führt aus Unterbereichen zurück zum Start.
    BackHandler(enabled = section != ProfileSection.HOME) {
        section = ProfileSection.HOME
    }

    when (section) {
        ProfileSection.HOME -> ProfileHome(
            stored = stored,
            feedback = feedback,
            onChange = onChange,
            onOpenSection = { section = it },
            onPlay = onPlay,
            onCreateGame = onCreateGame,
            onJoinGame = onJoinGame,
            child = child,
            onOpenTasks = onOpenTasks,
            onSwitchChild = onSwitchChild,
            onOpenParentMode = onOpenParentMode
        )

        ProfileSection.FIGURE -> FigureEditorScreen(
            stored = stored,
            feedback = feedback,
            onChange = onChange,
            onBack = { section = ProfileSection.HOME }
        )

        ProfileSection.GAME -> GameSettingsScreen(
            stored = stored,
            onChange = onChange,
            onBack = { section = ProfileSection.HOME }
        )

        ProfileSection.SETTINGS -> SettingsScreen(
            stored = stored,
            feedback = feedback,
            onChange = onChange,
            onOpenParentMode = onOpenParentMode,
            onBack = { section = ProfileSection.HOME }
        )
    }
}

/** Ruhiger Start: Figur + Name, drei Einstiege, große Buttons unten. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileHome(
    stored: StoredProfile,
    feedback: FeedbackPlayer?,
    onChange: (StoredProfile) -> Unit,
    onOpenSection: (ProfileSection) -> Unit,
    onPlay: () -> Unit,
    onCreateGame: () -> Unit,
    onJoinGame: () -> Unit,
    child: ChildProfile? = null,
    onOpenTasks: () -> Unit = {},
    onSwitchChild: () -> Unit = {},
    onOpenParentMode: () -> Unit = {}
) {
    val profile = stored.profile
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Wuselfang 🐾",
                fontSize = 34.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF2E7D4F)
            )
            // Versionsanzeige, damit klar ist, welche Version läuft.
            Text(
                text = "v0.7.1",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF5D5348),
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // Figur-Vorschau (antippen = gestalten).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFFEAF7E3))
                .border(2.dp, Color(0xFFB8E4C0), RoundedCornerShape(28.dp))
                .clickable { onOpenSection(ProfileSection.FIGURE) },
            contentAlignment = Alignment.Center
        ) {
            FigurePreview(figure = profile.figure, modifier = Modifier.size(150.dp))
        }

        if (child != null) {
            BalanceBanner(child)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenTasks,
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Text(
                        "Meine Aufgaben ⭐", fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                OutlinedButton(
                    onClick = onSwitchChild,
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) { Text("Kind wechseln") }
                OutlinedButton(
                    onClick = onOpenParentMode,
                    modifier = Modifier.height(52.dp),
                    shape = RoundedCornerShape(26.dp)
                ) { Text("🔐") }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (child != null) {
                Text(
                    text = "Hallo ${profile.name}! 👋",
                    fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF3B2F2F),
                    modifier = Modifier.weight(1f)
                )
            } else {
            OutlinedTextField(
                value = profile.name,
                onValueChange = { newName ->
                    onChange(stored.copy(profile = profile.copy(name = newName.take(16))))
                },
                label = { Text("Dein Name") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(
                onClick = {
                    feedback?.play(SoundId.CLICK)
                    onChange(stored.copy(profile = RandomCharacter.create()))
                },
                modifier = Modifier.height(56.dp),
                shape = RoundedCornerShape(18.dp)
            ) {
                Text("🎲 Zufall", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            }
        }

        EntryRow(
            title = "Figur gestalten 🎨",
            subtitle = "Aussehen + Fang-Effekt ${stored.catchEffect.emoji}",
            onClick = { onOpenSection(ProfileSection.FIGURE) }
        )
        EntryRow(
            title = "Spiel-Einstellungen ⚙️",
            subtitle = "${stored.gameMode.displayName} · " +
                "${formatRoundDuration(stored.roundSeconds)} · " +
                "${stored.botCount} Bots (${stored.botSkill.label})" +
                if (stored.modifiers.anyEnabled) {
                    " · ${stored.modifiers.emojiSummary()}"
                } else {
                    ""
                },
            onClick = { onOpenSection(ProfileSection.GAME) }
        )
        EntryRow(
            title = "Einstellungen",
            subtitle = "Joystick " +
                (if (stored.joystickSide == JoystickSide.RIGHT) {
                    "rechts"
                } else {
                    "links"
                }) +
                " · Sounds ${if (stored.feedback.soundEnabled) "an" else "aus"}" +
                " · Vibration ${if (stored.feedback.vibrationEnabled) "an" else "aus"}",
            onClick = { onOpenSection(ProfileSection.SETTINGS) }
        )

        Spacer(modifier = Modifier.weight(1f))

        // Hauptaktionen unten, groß und daumenfreundlich.
        Button(
            onClick = {
                feedback?.play(SoundId.CLICK)
                onCreateGame()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(31.dp)
        ) {
            Text("Spiel erstellen 🎉", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Button(
            onClick = {
                feedback?.play(SoundId.CLICK)
                onJoinGame()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(31.dp),
            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                containerColor = Color(0xFFFFB84D),
                contentColor = Color(0xFF3B2F2F)
            )
        ) {
            Text("Spiel beitreten 🐾", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = {
                feedback?.play(SoundId.CLICK)
                onPlay()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp)
        ) {
            Text(
                if (stored.botCount == 1) {
                    "Mit 1 Bot üben 🤖"
                } else {
                    "Mit ${stored.botCount} Bots üben 🤖"
                },
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Einstiegs-Karte auf dem Startbildschirm mit aktueller Auswahl. */
@Composable
private fun EntryRow(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .border(1.5.dp, Color(0xFFE8DFCF), RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF3B2F2F)
            )
            Text(subtitle, fontSize = 14.sp, color = Color(0xFF5D5348))
        }
        Text("›", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D4F))
    }
}

/** Kopfzeile der Unterbereiche mit Zurück. */
@Composable
private fun SectionHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) {
            Text("‹ Zurück", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Text(
            title,
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF2E7D4F)
        )
    }
}

/** Figur-Editor als eigener Bereich (Vorschau bleibt oben sichtbar). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FigureEditorScreen(
    stored: StoredProfile,
    feedback: FeedbackPlayer?,
    onChange: (StoredProfile) -> Unit,
    onBack: () -> Unit
) {
    val profile = stored.profile
    val figure = profile.figure
    var effectPreviewTrigger by remember { mutableIntStateOf(0) }

    fun updateFigure(newFigure: FigureConfig) {
        onChange(stored.copy(profile = profile.copy(figure = newFigure)))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader("Figur gestalten 🎨", onBack)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFFEAF7E3))
                .border(2.dp, Color(0xFFB8E4C0), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            FigurePreview(figure = figure, modifier = Modifier.size(132.dp))
            CatchEffectPreview(
                effect = stored.catchEffect,
                trigger = effectPreviewTrigger,
                modifier = Modifier.matchParentSize()
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionLabel("Körperfarbe")
            BODY_COLORS.chunked(5).forEach { rowColors ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    rowColors.forEach { argb ->
                        val selected = figure.bodyColorArgb == argb
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 4.dp else 1.dp,
                                    color = if (selected) {
                                        Color(0xFF2E7D4F)
                                    } else {
                                        Color(0xFFD8CFC0)
                                    },
                                    shape = CircleShape
                                )
                                .clickable {
                                    updateFigure(figure.copy(bodyColorArgb = argb))
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Text(
                                    "✓",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp
                                )
                            }
                        }
                    }
                }
            }

            OptionChips(
                label = "Körperform",
                options = BodyShape.entries,
                selected = figure.bodyShape,
                labelOf = { it.label },
                onSelect = { updateFigure(figure.copy(bodyShape = it)) }
            )
            OptionChips(
                label = "Ohren & Co.",
                options = Ears.entries,
                selected = figure.ears,
                labelOf = { it.label },
                onSelect = { updateFigure(figure.copy(ears = it)) }
            )
            OptionChips(
                label = "Augen",
                options = Eyes.entries,
                selected = figure.eyes,
                labelOf = { it.label },
                onSelect = { updateFigure(figure.copy(eyes = it)) }
            )
            OptionChips(
                label = "Mund",
                options = Mouth.entries,
                selected = figure.mouth,
                labelOf = { it.label },
                onSelect = { updateFigure(figure.copy(mouth = it)) }
            )
            AccessoryChips(
                selected = figure.accessories,
                onChange = { updateFigure(figure.copy(accessories = it)) }
            )

            SectionLabel("Mein Fang-Effekt ✨")
            Text(
                text = "Wenn du jemanden fängst, spielt deine Animation " +
                    "und dein Sound! 💣 explodiert, 😍 umarmt mit " +
                    "Herzen … Der Effekt bleibt gespeichert – " +
                    "🎲 ändert ihn nicht.",
                fontSize = 14.sp,
                color = Color(0xFF5D5348)
            )
            CatchEffectPicker(
                effect = stored.catchEffect,
                onChange = { onChange(stored.copy(catchEffect = it)) },
                onPreview = {
                    effectPreviewTrigger++
                    feedback?.playCatchEffect(stored.catchEffect.emojiIndex)
                }
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/** Spiel-Einstellungen: Modus, Dauer, Bots (Training + Host-Startwert). */
@Composable
private fun GameSettingsScreen(
    stored: StoredProfile,
    onChange: (StoredProfile) -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionHeader("Spiel-Einstellungen ⚙️", onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Gilt fürs Bot-Training und als Startwert, wenn du " +
                    "ein Spiel erstellst. In der Host-Lobby kannst du " +
                    "alles noch ändern.",
                fontSize = 15.sp,
                color = Color(0xFF5D5348)
            )

            SectionLabel("Spielmodus 🎮")
            ModePicker(
                selected = stored.gameMode,
                onSelect = { onChange(stored.copy(gameMode = it)) }
            )

            SectionLabel("Extras 🎁")
            Text(
                "Einzeln schaltbar und mit jedem Modus kombinierbar " +
                    "(auch Party-Mix). Gilt fürs Training und als " +
                    "Startwert in der Host-Lobby.",
                fontSize = 14.sp,
                color = Color(0xFF5D5348)
            )
            ModifierPicker(
                modifiers = stored.modifiers,
                onChange = { onChange(stored.copy(modifiers = it)) }
            )

            SectionLabel("Rundendauer")
            RoundDurationPicker(
                roundSeconds = stored.roundSeconds,
                onRoundSeconds = { onChange(stored.copy(roundSeconds = it)) }
            )

            SectionLabel("Wie viele Bots? 🤖")
            BotCountStepper(
                count = stored.botCount,
                onCount = { onChange(stored.copy(botCount = it)) }
            )

            SectionLabel("Wie gut sind die Bots? 🤖")
            BotSkillPicker(
                selected = stored.botSkill,
                onSelect = { onChange(stored.copy(botSkill = it)) }
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Mit Freunden: Einer erstellt das Spiel, alle " +
                        "anderen treten im gleichen WLAN bei (oder per " +
                        "Handy-Hotspot). Der Host wählt den Modus in " +
                        "der Lobby. Zum Üben gibt es Bot-Wusel wie " +
                        "Mimi, Poldi und Lotti.",
                    modifier = Modifier.padding(16.dp),
                    fontSize = 15.sp,
                    color = Color(0xFF5D5348)
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

/** Einstellungen: Joystick-Seite, Sounds, Vibration. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsScreen(
    stored: StoredProfile,
    feedback: FeedbackPlayer?,
    onChange: (StoredProfile) -> Unit,
    onOpenParentMode: () -> Unit = {},
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader("Einstellungen", onBack)

        SectionLabel("Joystick-Seite 🕹️")
        Text(
            "Standard ist rechts – der „Flitz!“-Knopf ist dann links.",
            fontSize = 14.sp,
            color = Color(0xFF5D5348)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = stored.joystickSide == JoystickSide.LEFT,
                onClick = { onChange(stored.copy(joystickSide = JoystickSide.LEFT)) },
                label = { Text("Links") }
            )
            FilterChip(
                selected = stored.joystickSide == JoystickSide.RIGHT,
                onClick = { onChange(stored.copy(joystickSide = JoystickSide.RIGHT)) },
                label = { Text("Rechts (Standard)") }
            )
        }

        SectionLabel("Sounds & Vibration 🔊")
        FeedbackSwitchRow(
            label = "Sounds 🔊",
            checked = stored.feedback.soundEnabled,
            onCheckedChange = { enabled ->
                onChange(
                    stored.copy(
                        feedback = stored.feedback.copy(soundEnabled = enabled)
                    )
                )
                if (enabled) feedback?.play(SoundId.CLICK)
            }
        )
        FeedbackSwitchRow(
            label = "Vibration 📳",
            checked = stored.feedback.vibrationEnabled,
            onCheckedChange = { enabled ->
                onChange(
                    stored.copy(
                        feedback = stored.feedback.copy(
                            vibrationEnabled = enabled
                        )
                    )
                )
            }
        )

        SectionLabel("Eltern-Modus 👨‍👩‍👧")
        Text(
            "Optional: Kinderprofile, Aufgaben und Spielzeit-Minuten " +
                "nur für Wuselfang auf diesem Gerät. Ohne Eltern-Modus " +
                "spielt sich alles wie immer.",
            fontSize = 14.sp,
            color = Color(0xFF5D5348)
        )
        OutlinedButton(
            onClick = onOpenParentMode,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(27.dp)
        ) {
            Text(
                "Eltern-Modus öffnen 🔐", fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.weight(1f))
        Text(
            "Wuselfang v0.7.1 🐾",
            fontSize = 14.sp,
            color = Color(0xFF5D5348)
        )
    }
}

/**
 * Bot-Anzahl fürs Training (1-8, Standard 5) als Stepper wie in der
 * Host-Lobby. 1 Bot = Duell, ab 7 Spielern gibt es zwei Fänger.
 */
@Composable
private fun BotCountStepper(count: Int, onCount: (Int) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = { onCount(Balance.clampTrainingBots(count - 1)) },
            enabled = count > Balance.MIN_TRAINING_BOTS,
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) { Text("−", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Text(
            count.toString(),
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF3B2F2F)
        )
        OutlinedButton(
            onClick = { onCount(Balance.clampTrainingBots(count + 1)) },
            enabled = count < Balance.MAX_TRAINING_BOTS,
            modifier = Modifier.size(52.dp),
            shape = RoundedCornerShape(18.dp)
        ) { Text("+", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        Text(
            when (count) {
                1 -> "Duell – nur du und ein Bot!"
                Balance.MAX_TRAINING_BOTS -> "Ganz schön wuselig!"
                else -> "im Bot-Training"
            },
            fontSize = 15.sp,
            color = Color(0xFF5D5348)
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF2E7D4F)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> OptionChips(
    label: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel(label)
        options.chunked(3).forEach { rowOptions ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowOptions.forEach { option ->
                    FilterChip(
                        selected = option == selected,
                        onClick = { onSelect(option) },
                        label = { Text(labelOf(option)) }
                    )
                }
            }
        }
    }
}


/**
 * Accessoires als Mehrfachauswahl: Chips togglen, mehrere gleichzeitig
 * sind erlaubt. „Keins“ leert die Auswahl und ist aktiv, wenn leer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccessoryChips(
    selected: Set<Accessory>,
    onChange: (Set<Accessory>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        SectionLabel("Accessoires (mehrere möglich) 🎀")
        Accessory.entries.chunked(3).forEach { rowOptions ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowOptions.forEach { accessory ->
                    val isSelected = if (accessory == Accessory.NONE) {
                        selected.isEmpty()
                    } else {
                        accessory in selected
                    }
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onChange(
                                when {
                                    accessory == Accessory.NONE -> emptySet()
                                    accessory in selected -> selected - accessory
                                    else -> selected + accessory
                                }
                            )
                        },
                        label = {
                            Text(
                                if (isSelected && accessory != Accessory.NONE) {
                                    "✓ " + accessory.label
                                } else {
                                    accessory.label
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

/**
 * Fang-Effekt einstellen: 12 Emojis, jedes mit eigener
 * Signatur-Animation (💣 Explosion, 😍 Herz-Umarmung, 🎉 Konfetti
 * …). Vorschau-Button spielt die echte Animation über der Figur.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatchEffectPicker(
    effect: CatchEffect,
    onChange: (CatchEffect) -> Unit,
    onPreview: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CATCH_EFFECT_EMOJIS.chunked(6).forEach { rowEmojis ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowEmojis.forEach { emoji ->
                    val index = CATCH_EFFECT_EMOJIS.indexOf(emoji)
                    FilterChip(
                        selected = effect.emojiIndex == index,
                        onClick = { onChange(effect.copy(emojiIndex = index)) },
                        label = { Text(emoji, fontSize = 20.sp) }
                    )
                }
            }
        }
        Text(
            text = "${effect.emoji} ${effect.name}",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF2E7D4F)
        )
        OutlinedButton(
            onClick = onPreview,
            shape = RoundedCornerShape(18.dp)
        ) {
            Text(
                "▶ Effekt zeigen ${effect.emoji}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Schalter-Zeile für Sounds/Vibration (wirkt sofort, persistiert). */
@Composable
private fun FeedbackSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White)
            .border(1.5.dp, Color(0xFFE8DFCF), RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF3B2F2F),
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
