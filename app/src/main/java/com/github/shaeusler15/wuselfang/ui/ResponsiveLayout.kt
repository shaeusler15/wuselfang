package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
        contentAlignment = Alignment.TopCenter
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
