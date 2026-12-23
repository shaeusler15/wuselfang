package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic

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
