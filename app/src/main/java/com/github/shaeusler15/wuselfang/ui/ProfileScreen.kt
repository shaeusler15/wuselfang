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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.Accessory
import com.github.shaeusler15.wuselfang.core.BodyShape
import com.github.shaeusler15.wuselfang.core.Ears
import com.github.shaeusler15.wuselfang.core.Eyes
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.Mouth
import com.github.shaeusler15.wuselfang.data.JoystickSide
import com.github.shaeusler15.wuselfang.data.StoredProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    stored: StoredProfile,
    onChange: (StoredProfile) -> Unit,
    onPlay: () -> Unit
) {
    val profile = stored.profile
    val figure = profile.figure

    fun updateFigure(newFigure: FigureConfig) {
        onChange(stored.copy(profile = profile.copy(figure = newFigure)))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Wuselfang 🐾",
            fontSize = 34.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF2E7D4F)
        )
        Text(
            text = "Fangen spielen mit niedlichen Wuseln! Bau dir deine Figur und flitz los.",
            fontSize = 16.sp,
            color = Color(0xFF5D5348)
        )

        // Live-Vorschau
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFFEAF7E3))
                .border(2.dp, Color(0xFFB8E4C0), RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            FigurePreview(figure = figure, modifier = Modifier.size(150.dp))
        }

        // Nur die Optionen scrollen – die Figur oben bleibt immer sichtbar.
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        OutlinedTextField(
            value = profile.name,
            onValueChange = { newName ->
                onChange(stored.copy(profile = profile.copy(name = newName.take(16))))
            },
            label = { Text("Dein Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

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
                                color = if (selected) Color(0xFF2E7D4F) else Color(0xFFD8CFC0),
                                shape = CircleShape
                            )
                            .clickable { updateFigure(figure.copy(bodyColorArgb = argb)) },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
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
        OptionChips(
            label = "Accessoire",
            options = Accessory.entries,
            selected = figure.accessory,
            labelOf = { it.label },
            onSelect = { updateFigure(figure.copy(accessory = it)) }
        )

        SectionLabel("Joystick-Seite")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = stored.joystickSide == JoystickSide.LEFT,
                onClick = { onChange(stored.copy(joystickSide = JoystickSide.LEFT)) },
                label = { Text("Links") }
            )
            FilterChip(
                selected = stored.joystickSide == JoystickSide.RIGHT,
                onClick = { onChange(stored.copy(joystickSide = JoystickSide.RIGHT)) },
                label = { Text("Rechts") }
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3D6)),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Mit Freunden im gleichen WLAN spielen kommt als Nächstes. " +
                    "Bis dahin übst du mit Mimi, Poldi, Lotti, Fips und Nono – " +
                    "einer von euch ist der Fänger mit dem roten Schal!",
                modifier = Modifier.padding(16.dp),
                fontSize = 15.sp,
                color = Color(0xFF5D5348)
            )
        }

        Spacer(modifier = Modifier.height(4.dp))
        }

        Button(
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(62.dp),
            shape = RoundedCornerShape(31.dp)
        ) {
            Text("Mit Bots spielen! 🐾", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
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
