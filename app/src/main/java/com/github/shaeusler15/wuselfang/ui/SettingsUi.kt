package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Ruhiges Einstellungs-Design (v0.7.1), Muster von Material-3-
 * und iOS-Einstellungen + Kinder-Apps wie Duolingo:
 * - klare Gruppen als weiße Karten mit viel Weißraum,
 * - eine Einstellung pro Zeile, großes Touch-Ziel,
 * - Icon im Farbkreis + Titel + aktueller Wert als Untertitel,
 * - Details erst in der Karte/zweiten Ebene statt Wand aus
 *   Schaltern und Chips gleichzeitig,
 * - Erklärtexte kurz, nur wo sie wirklich helfen.
 */

private val INK = Color(0xFF3B2F2F)
private val MUTED = Color(0xFF5D5348)
private val GREEN_DARK = Color(0xFF2E7D4F)
private val CARD_BORDER = Color(0xFFE8DFCF)
private val ICON_BG = Color(0xFFEAF7E3)

/** Gruppen-Karte mit Icon + Titel, Inhalt darunter. */
@Composable
fun SettingsGroup(
    icon: String,
    title: String,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .border(1.5.dp, CARD_BORDER, RoundedCornerShape(24.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(ICON_BG),
                contentAlignment = Alignment.Center
            ) {
                Text(icon, fontSize = 22.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title, fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold, color = INK
                )
                if (subtitle != null) {
                    Text(subtitle, fontSize = 14.sp, color = MUTED)
                }
            }
        }
        content()
    }
}

/** Navigations-Zeile: Icon + Titel + aktueller Wert + Chevron. */
@Composable
fun SettingsNavRow(
    icon: String,
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .border(1.5.dp, CARD_BORDER, RoundedCornerShape(24.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(ICON_BG),
            contentAlignment = Alignment.Center
        ) {
            Text(icon, fontSize = 24.sp)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontSize = 18.sp,
                fontWeight = FontWeight.Bold, color = INK
            )
            Text(value, fontSize = 14.sp, color = MUTED)
        }
        Text(
            "›", fontSize = 28.sp, fontWeight = FontWeight.Bold,
            color = GREEN_DARK
        )
    }
}

/** Schalter-Zeile in einer Gruppe: Titel + Wert-Text + Switch. */
@Composable
fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontSize = 17.sp,
                fontWeight = FontWeight.Bold, color = INK
            )
            Text(subtitle, fontSize = 14.sp, color = MUTED)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}


/**
 * Titel eines Unterbereichs – nur Titel, kein Zurück-Knopf oben
 * (v0.7.2, Simons Feedback: „oldschool den zurückbutton oben zu
 * haben“). Die Navigation sitzt unten in der Daumenzone
 * ([ThumbNavBar]), System-Zurück funktioniert weiter.
 */
@Composable
fun SubScreenTitle(title: String) {
    Text(
        title, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
        color = GREEN_DARK
    )
}

/**
 * Daumen-nahe Navigationsleiste unten in Unterbereichen
 * (v0.7.2): großer Zurück-Knopf links unten, optional eine
 * Hauptaktion rechts daneben. Bleibt beim Scrollen stehen,
 * weil sie außerhalb des Scrollbereichs liegt.
 */
@Composable
fun ThumbNavBar(
    onBack: (() -> Unit)?,
    backLabel: String = "‹ Zurück",
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White.copy(alpha = 0.92f))
            .border(1.5.dp, CARD_BORDER, RoundedCornerShape(24.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    backLabel, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (primaryLabel != null && onPrimary != null) {
            Button(
                onClick = onPrimary,
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text(
                    primaryLabel, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
