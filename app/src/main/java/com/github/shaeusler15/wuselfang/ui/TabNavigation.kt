package com.github.shaeusler15.wuselfang.ui

import com.github.shaeusler15.wuselfang.core.WarmPalette

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.FigureConfig
import com.github.shaeusler15.wuselfang.core.MainTab
import com.github.shaeusler15.wuselfang.core.TabLogic

/**
 * Tab-Leiste unten wie Magic Sort (v0.10.0; Reihenfolge
 * v0.13.0): Home, Wusel, Album, Optionen ganz rechts.
 * Wusel-Tab (v0.16.1, Simons Wahl): Icon ist der eigene
 * konfigurierte Wusel, live aus Farbe/Form/Accessoires.
 * Volle Fensterbreite (Foldable: Home links, Einstellungen
 * rechts bei den Daumen), Wischen wechselt den Tab.
 */
@Composable
fun MainTabBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    ownFigure: FigureConfig = FigureConfig()
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                WarmCard.copy(alpha = WarmPalette.TAB_BAR_ALPHA)
            )
            .border(
                1.dp,
                WarmBorder.copy(alpha = WarmPalette.SURFACE_ALPHA)
            )
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("main_tab_bar"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TabLogic.tabs.forEach { tab ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isSelected) {
                            WarmPeach.copy(alpha = WarmPalette.SURFACE_ALPHA)
                        } else {
                            Color.Transparent
                        }
                    )
                    // Tag aussen + merge: sonst schluckt der
                    // gemergte Semantics-Knoten den Tag und
                    // onNodeWithTag findet tab_settings nicht
                    // (CI v0.19.5).
                    .testTag("tab_${tab.name.lowercase()}")
                    .clickable { onSelect(tab) }
                    .semantics(mergeDescendants = true) {
                        role = Role.Tab
                        this.selected = isSelected
                        contentDescription = tab.displayName
                    }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                val emojiScale by androidx.compose.animation.core
                    .animateFloatAsState(
                        targetValue = if (isSelected) 1.18f else 1f,
                        animationSpec = androidx.compose.animation
                            .core.spring(dampingRatio = 0.45f),
                        label = "tabEmojiBounce"
                    )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (tab == MainTab.FIGURE) {
                        // Eigener Wusel als Icon: ausgewählt
                        // groß/farbig, sonst gedämpft, aber
                        // immer als eigener Wusel erkennbar.
                        FigurePreview(
                            figure = ownFigure,
                            modifier = Modifier
                                .size(30.dp)
                                .scale(emojiScale)
                                .graphicsLayer {
                                    alpha = if (isSelected) {
                                        1f
                                    } else {
                                        0.55f
                                    }
                                }
                        )
                    } else {
                        Box(
                            modifier = Modifier.height(30.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                tab.emoji, fontSize = 21.sp,
                                modifier = Modifier
                                    .scale(emojiScale)
                            )
                        }
                    }
                    Text(
                        // Kurzform + einzeilig: „Einstellungen“ brach
                        // bei großer System-Schrift hässlich um
                        // (Papas Handy, v0.12.1).
                        if (tab == MainTab.SETTINGS) {
                            "Optionen"
                        } else {
                            tab.label
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) {
                            FontWeight.ExtraBold
                        } else {
                            FontWeight.Bold
                        },
                        color = if (isSelected) {
                            WarmInk
                        } else {
                            WarmMuted
                        }
                    )
                }
            }
        }
    }
}
