package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic

/**
 * Einheitliche Kopfzeile für alle Seiten (v0.7.4, Simons
 * Screenshot-Feedback zum oberen Bereich): kompakt, klare
 * Hierarchie – Titel links, optional kleine Info darunter
 * oder als [trailing] rechts (z. B. Version, Eltern-Timer).
 * Keine Bedienelemente oben, Navigation bleibt unten beim
 * Daumen (docs/LAYOUT.md). Den Abstand zur System-
 * Statusleiste (Safe Area) hält die Wurzel in der
 * MainActivity für alle Seiten gleich ein – nichts liegt
 * mehr unter System-Uhr/-Icons.
 */
@Composable
fun AppHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                fontSize = if (large) 30.sp else 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color(0xFF2E7D4F),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    fontSize = 14.sp,
                    color = Color(0xFF5D5348),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/**
 * Seiten-Gerüst, Mobile First (v0.7.3, docs/LAYOUT.md):
 * Inhalt zentriert und in der Breite begrenzt (Handy volle
 * Breite, Tablet/Foldable offen max. 720 dp einspaltig bzw.
 * 1040 dp zweispaltig statt endlos breit gezogen). Die
 * optionale [bottomBar] (Navigation/Hauptaktion) liegt
 * dagegen immer unten in voller Breite in der Daumenzone –
 * auf LARGE damit in den unteren Ecken (links/rechts die
 * Daumen), auf dem Handy als Leiste unten.
 */
@Composable
fun AdaptiveContent(
    twoColumn: Boolean = false,
    bottomBar: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val cap = ResponsiveLogic.contentMaxWidthDp(
            maxWidth.value.toInt(), twoColumn
        )
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = cap.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                ) {
                    content()
                }
            }
            if (bottomBar != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 20.dp, end = 20.dp,
                            top = 8.dp, bottom = 16.dp
                        )
                ) {
                    bottomBar()
                }
            }
        }
    }
}

/** Fenstergröße in dp für Layout-Entscheidungen (Modus etc.). */
@Composable
fun WithWindowSize(
    content: @Composable (widthDp: Int, heightDp: Int) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        content(maxWidth.value.toInt(), maxHeight.value.toInt())
    }
}

/**
 * Scroll-Spalte, die kurze Inhalte vertikal zentriert statt
 * oben kleben zu lassen. Lange Inhalte scrollen wie gewohnt
 * von oben. (Mobile First: eine Spalte, Inhalt scrollt.)
 */
@Composable
fun CenteredScrollColumn(
    modifier: Modifier = Modifier,
    spacing: Dp = 14.dp,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(modifier = modifier) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewportHeight),
                verticalArrangement = Arrangement.spacedBy(
                    spacing, Alignment.CenterVertically
                )
            ) { content() }
        }
    }
}
