package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Hilfe- und Datenschutz-Seite in der App
 * (QA-Quick-Wins v0.20.0), als aufklappbare Gruppen in
 * den Optionen: drei Bildschritte zum Mitspielen,
 * Hotspot/Gäste-WLAN, „kein Spiel gefunden“ – und
 * ehrlich, was lokal bleibt und was im WLAN gesendet
 * wird. Kein Server, kein Konto.
 */
@Composable
fun HelpPrivacySection() {
    var helpOpen by remember { mutableStateOf(false) }
    var privacyOpen by remember { mutableStateOf(false) }

    SettingsGroup(
        icon = "❓", title = "Hilfe",
        subtitle = "Mitspielen in 3 Schritten"
    ) {
        HelpStep("📶", "1. Gleiches WLAN",
            "Alle Handys ins gleiche WLAN. Kein Internet nötig.")
        HelpStep("🎉", "2. Spiel erstellen",
            "Einer tippt auf „Spiel erstellen“ und wartet " +
                "in der Lobby.")
        HelpStep("🐾", "3. Spiel beitreten",
            "Alle anderen tippen auf „Spiel beitreten“ und " +
                "wählen das Spiel aus der Liste.")
        SettingsNavRow(
            icon = "🔍",
            title = if (helpOpen) {
                "Weniger Hilfe"
            } else {
                "Kein Spiel gefunden?"
            },
            value = "Hotspot, Gäste-WLAN und Tipps",
            onClick = { helpOpen = !helpOpen },
            tag = "help_toggle"
        )
        if (helpOpen) {
            HelpText(
                "Kein Spiel in der Liste? Prüft: Sind alle im " +
                    "gleichen WLAN? Ist die App beim Ersteller " +
                    "offen und die Lobby sichtbar? Manchmal " +
                    "hilft es, kurz zu warten oder die Liste " +
                    "neu zu laden."
            )
            HelpText(
                "Gäste-WLAN: Viele Router trennen Geräte im " +
                    "Gäste-WLAN voneinander – dann finden sich " +
                    "die Handys nicht. Nehmt das normale WLAN " +
                    "oder einen Hotspot."
            )
            HelpText(
                "Hotspot: Ein Handy macht einen Hotspot auf, " +
                    "alle anderen verbinden sich damit. Das " +
                    "geht auch unterwegs ganz ohne Router. " +
                    "Der Raumcode in der Lobby hilft, wenn " +
                    "die Liste leer bleibt: Code beim " +
                    "Beitritt eintippen."
            )
            HelpText(
                "Weit weg vom Router ruckelt es? Die " +
                    "Ping-Anzeige im Spiel zeigt grün/gelb/rot, " +
                    "wie gut die Verbindung ist. Näher an den " +
                    "Router hilft am meisten."
            )
        }
    }

    SettingsGroup(
        icon = "🔒", title = "Datenschutz",
        subtitle = "Lokal, kein Konto, kein Server"
    ) {
        SettingsNavRow(
            icon = "🛡️",
            title = if (privacyOpen) {
                "Weniger Datenschutz"
            } else {
                "Was bleibt auf dem Handy?"
            },
            value = "WLAN, Update-Check, Berechtigungen",
            onClick = { privacyOpen = !privacyOpen },
            tag = "privacy_toggle"
        )
        if (privacyOpen) {
            HelpText(
                "Alles bleibt lokal: Name, Wusel-Aussehen, " +
                    "Sticker, Punkte, Kinderprofile und " +
                    "Einstellungen liegen nur auf diesem " +
                    "Handy. Kein Konto, keine Cloud, keine " +
                    "Werbung, kein Tracking."
            )
            HelpText(
                "Im WLAN: Zum Mitspielen und für die " +
                    "Online-Wusel auf Home sendet die App im " +
                    "gleichen WLAN Name, Aussehen, " +
                    "Persönlichkeit und Status (Lobby/Spielt), " +
                    "nur solange sie offen ist. Nichts geht " +
                    "ins Internet. Online-Wusel kannst du oben " +
                    "in den Optionen ausschalten."
            )
            HelpText(
                "Update-Check: Höchstens einmal am Tag fragt " +
                    "die App anonym bei GitHub, ob es eine " +
                    "neuere Version gibt – nur mit Internet, " +
                    "ohne Name oder Gerätedaten. Im " +
                    "Eltern-Modus sehen Kinder den Hinweis nicht."
            )
            HelpText(
                "Berechtigungen: Internet/WLAN nur fürs " +
                    "lokale Spiel und den Update-Check, " +
                    "Vibration für Fang-Feedback. Keine " +
                    "Kontakte, kein Standort, keine Kamera, " +
                    "kein Mikrofon."
            )
            HelpText(
                "Backup: Android kann App-Daten sichern; " +
                    "Eltern-PIN und Kinderprofile sind davon " +
                    "ausgenommen. Daten löschen geht über " +
                    "Android-Einstellungen → Apps → Wuselfang " +
                    "→ Speicher → Daten löschen, oder durch " +
                    "Deinstallieren."
            )
        }
    }
}

@Composable
private fun HelpStep(icon: String, title: String, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(icon, fontSize = 28.sp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title, fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF3B2F2F)
            )
            Text(text, fontSize = 14.sp, color = Color(0xFF6B5B4A))
        }
    }
}

@Composable
private fun HelpText(text: String) {
    Text(
        text, fontSize = 14.sp, color = Color(0xFF3B2F2F),
        modifier = Modifier.testTag("help_text")
    )
}
