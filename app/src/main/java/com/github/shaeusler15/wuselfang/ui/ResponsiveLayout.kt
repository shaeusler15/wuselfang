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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.shaeusler15.wuselfang.core.ResponsiveLogic

/**
 * Zentriert Inhalte und begrenzt ihre Breite (Foldable/Tablet/
 * Querformat, v0.7.1): Auf schmalen Displays volle Breite, auf
 * aufgeklapptem Foldable/Tablet max. 720 dp einspaltig bzw.
 * 1040 dp zweispaltig statt endlos breit gezogen.
 */
@Composable
fun AdaptiveContent(
    twoColumn: Boolean = false,
    content: @Composable () -> Unit
) {
    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val cap = ResponsiveLogic.contentMaxWidthDp(
            maxWidth.value.toInt(), twoColumn
        )
        Box(
            modifier = Modifier
                .widthIn(max = cap.dp)
                .fillMaxWidth()
                .fillMaxHeight()
        ) {
            content()
        }
    }
}

/** Fenstergröße in dp für Layout-Entscheidungen (Zwei-Spalten etc.). */
@Composable
fun WithWindowSize(
    content: @Composable (widthDp: Int, heightDp: Int) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        content(maxWidth.value.toInt(), maxHeight.value.toInt())
    }
}


/**
 * Scroll-Spalte, die kurze Inhalte vertikal zentriert statt oben
 * kleben zu lassen (v0.7.2, Foldable-Feedback). Lange Inhalte
 * scrollen wie gewohnt von oben.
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
