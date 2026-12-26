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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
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
                    color = Color(0xFF6B5B4A),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) trailing()
    }
}

/**
 * Seitlicher Inhaltsabstand (v0.7.5): Zentrier-Rand der
 * Maximalbreite plus 20 dp Innenabstand. Wird von
 * [AdaptiveContent] bereitgestellt und von festen
 * Seitenteilen (Kopfzeile, Vorschau) als Padding genutzt –
 * Scrollflächen dagegen spannen die volle Fensterbreite
 * und wenden den Abstand erst innen an, damit Wischen
 * auch ganz am Bildschirmrand scrollt (Simons Feedback:
 * im cremefarbenen Randbereich ging Scrollen nicht).
 */
val LocalContentSidePadding = compositionLocalOf { 20.dp }

/**
 * Seiten-Gerüst, Mobile First (v0.7.3, docs/LAYOUT.md):
 * Der Inhaltsbereich spannt immer die volle Fensterbreite,
 * damit Scrollflächen bis an beide Bildschirmränder
 * reichen (v0.7.5). Optisch bleibt der Inhalt zentriert
 * und begrenzt (Handy volle Breite, Tablet/Foldable offen
 * max. 720 dp einspaltig bzw. 1040 dp zweispaltig):
 * [LocalContentSidePadding] enthält Zentrier-Rand + 20 dp
 * und wird von den Seiten innen angewendet (Scroll-Inhalt
 * bzw. feste Teile), nicht als äußerer Container, der die
 * Ränder tot machen würde. Die optionale [bottomBar]
 * (Navigation/Hauptaktion) liegt unten in voller Breite
 * in der Daumenzone – auf LARGE damit in den unteren
 * Ecken (links/rechts die Daumen), auf dem Handy als
 * Leiste unten, und ist nicht Teil der Scrollfläche.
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
        val sidePadding =
            ((maxWidth - cap.dp) / 2).coerceAtLeast(0.dp) + 20.dp
        CompositionLocalProvider(
            LocalContentSidePadding provides sidePadding
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    content()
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
 * Scroll-Spalte über die volle verfügbare Breite (v0.7.5):
 * Wischen ganz links/rechts am Bildschirmrand scrollt
 * genauso wie in der Mitte, weil der Inhaltsabstand
 * ([LocalContentSidePadding], oder [startPadding]/
 * [endPadding] für Spalten-Layouts) erst innen im
 * Scroll-Inhalt angewendet wird statt außen am Container.
 * Kurze Inhalte werden vertikal zentriert statt oben zu
 * kleben, lange scrollen wie gewohnt von oben.
 * (Mobile First: eine Spalte, Inhalt scrollt.)
 * Bedienelemente innen (Schalter, Chips, Slider) bleiben
 * normal bedienbar – vertikales Scrollen übernimmt erst
 * nach der Touch-Schwelle wie bisher.
 */
@Composable
fun CenteredScrollColumn(
    modifier: Modifier = Modifier,
    spacing: Dp = 14.dp,
    startPadding: Dp? = null,
    endPadding: Dp? = null,
    verticalPadding: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    val sidePadding = LocalContentSidePadding.current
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
                    .heightIn(min = viewportHeight)
                    .padding(
                        start = startPadding ?: sidePadding,
                        end = endPadding ?: sidePadding,
                        top = verticalPadding,
                        bottom = verticalPadding
                    ),
                verticalArrangement = Arrangement.spacedBy(
                    spacing, Alignment.CenterVertically
                )
            ) { content() }
        }
    }
}
