package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.GameModeType
import com.github.shaeusler15.wuselfang.core.ModeCards
import com.github.shaeusler15.wuselfang.core.WarmPalette

/**
 * Modus-Auswahl mit Bildkarte (QA-Quick-Win v0.20.0):
 * Chips zum Wählen, darunter eine Karte mit großem
 * Bild-Emoji, einem Kindersatz und der vollen Regel-
 * Erklärung – vor Rundenstart, besonders Bombe und
 * Infektion für sensible Kinder verständlich.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ModePicker(
    selected: GameModeType,
    onSelect: (GameModeType) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            GameModeType.entries.forEach { mode ->
                FilterChip(
                    selected = mode == selected,
                    onClick = { onSelect(mode) },
                    label = { Text(mode.displayName) },
                    modifier = Modifier.testTag(
                        "mode_chip_${mode.name.lowercase()}"
                    )
                )
            }
        }
        ModePictureCard(selected)
    }
}

/** Bildkarte zum gewählten Modus. */
@Composable
fun ModePictureCard(mode: GameModeType) {
    val card = ModeCards.forMode(mode)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Color.White.copy(
                    alpha = WarmPalette.DENSE_SURFACE_ALPHA
                )
            )
            .border(1.5.dp, Color(0xFFE8DFCF), RoundedCornerShape(22.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("mode_picture_card")
            .semantics {
                contentDescription =
                    "${card.title}. ${card.shortLine} " +
                        card.description
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color(0xFFFFF3D6)),
            contentAlignment = Alignment.Center
        ) {
            Text(card.picture, fontSize = 36.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                card.title, fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF3B2F2F)
            )
            Text(
                card.shortLine, fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2E7D4F)
            )
            Text(
                card.description, fontSize = 14.sp,
                color = Color(0xFF6B5B4A)
            )
        }
    }
}
