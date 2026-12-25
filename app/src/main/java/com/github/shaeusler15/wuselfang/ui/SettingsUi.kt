package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic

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

private val INK = WarmInk
private val MUTED = WarmMuted
private val GREEN_DARK = WarmMeadowDark
private val CARD_BORDER = WarmBorder

/** Icon-Farbkreis je Bereich: Wiedererkennung durch Farbe. */
private fun iconBackground(icon: String): Color = when (icon) {
    "🎨" -> WarmBerrySoft
    "⚙️", "🔧" -> WarmPeach
    "⭐", "🏆" -> Color(0xFFFFF3C4)
    "📷" -> Color(0xFFDFF2FB)
    "🔊" -> WarmMeadowSoft
    else -> WarmPeachSoft
}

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
            .clip(RoundedCornerShape(28.dp))
            .background(WarmCard.copy(alpha = 0.84f))
            .border(1.5.dp, CARD_BORDER, RoundedCornerShape(28.dp))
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
                    .background(iconBackground(icon)),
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
            .clip(RoundedCornerShape(28.dp))
            .background(WarmCard.copy(alpha = 0.84f))
            .border(1.5.dp, CARD_BORDER, RoundedCornerShape(28.dp))
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(iconBackground(icon)),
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
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String? = null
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


/**
 * Titel eines Unterbereichs = einheitliche Kopfzeile
 * ([AppHeader], v0.7.4): nur Titel, kein Zurück-Knopf oben
 * (v0.7.2, Simons Feedback: „oldschool den zurückbutton oben zu
 * haben“). Die Navigation sitzt unten in der Daumenzone
 * ([ThumbNavBar]), System-Zurück funktioniert weiter.
 */
@Composable
fun SubScreenTitle(title: String) {
    AppHeader(title)
}

/**
 * Daumen-nahe Navigationsleiste unten (Mobile First,
 * docs/LAYOUT.md): Auf dem Handy (hoch wie quer) eine Leiste
 * unten mit Zurück links und Hauptaktion rechts. Auf
 * Tablet/Foldable aufgeklappt (LARGE) Zwei-Daumen-Bedienung:
 * Zurück unten links in der Ecke, Hauptaktion unten rechts
 * in der Ecke, dazwischen Luft – nichts Wichtiges oben oder
 * unerreichbar in der Mitte. Liegt in der bottomBar von
 * AdaptiveContent (volle Breite) und bleibt beim Scrollen
 * stehen.
 */
@Composable
fun ThumbNavBar(
    onBack: (() -> Unit)?,
    backLabel: String = "‹ Zurück",
    primaryLabel: String? = null,
    onPrimary: (() -> Unit)? = null,
    primaryEnabled: Boolean = true,
    /** Dritte Aktion in derselben Leiste (Podium: Zur Lobby). */
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    /** Zurück nur als schlankes Icon (Platz für drei Aktionen). */
    backIconOnly: Boolean = false
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        // Die Leiste spannt die volle Fensterbreite: ab
        // 600 dp (Tablet/Foldable offen, Handy quer) sitzen
        // die Knöpfe in den unteren Ecken bei den Daumen,
        // darunter als kompakte Leiste (Handy hoch).
        val corners = maxWidth.value.toInt() >=
            ResponsiveLogic.LARGE_MIN_DP
        if (corners) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = if (backIconOnly) {
                            Modifier.width(64.dp).height(60.dp)
                        } else {
                            Modifier
                                .widthIn(min = 180.dp, max = 300.dp)
                                .height(60.dp)
                        },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            if (backIconOnly) "🚪" else backLabel,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                    }
                }
                if (secondaryLabel != null && onSecondary != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedButton(
                        onClick = onSecondary,
                        modifier = Modifier
                            .widthIn(min = 160.dp, max = 260.dp)
                            .height(60.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            secondaryLabel, fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (primaryLabel != null && onPrimary != null) {
                    Button(
                        onClick = onPrimary,
                        enabled = primaryEnabled,
                        modifier = Modifier
                            .widthIn(min = 200.dp, max = 340.dp)
                            .height(60.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            primaryLabel, fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(WarmCard.copy(alpha = 0.86f))
                    .border(
                        1.5.dp, CARD_BORDER,
                        RoundedCornerShape(24.dp)
                    )
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    OutlinedButton(
                        onClick = onBack,
                        modifier = if (backIconOnly) {
                            Modifier.width(56.dp).height(56.dp)
                        } else {
                            Modifier.weight(1f).height(56.dp)
                        },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            if (backIconOnly) "🚪" else backLabel,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                    }
                }
                if (secondaryLabel != null && onSecondary != null) {
                    OutlinedButton(
                        onClick = onSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            secondaryLabel, fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                if (primaryLabel != null && onPrimary != null) {
                    Button(
                        onClick = onPrimary,
                        enabled = primaryEnabled,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(56.dp),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            primaryLabel, fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
