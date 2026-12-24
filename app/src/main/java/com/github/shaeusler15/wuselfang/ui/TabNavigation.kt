package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.MainTab
import com.github.shaeusler15.wuselfang.core.TabLogic

/**
 * Tab-Leiste unten wie Magic Sort (v0.10.0): 🏠 Home,
 * 🏆 Album, 🎨 Figur, ⚙️ Einstellungen ganz rechts.
 * Volle Fensterbreite (Foldable: Home links, Einstellungen
 * rechts bei den Daumen), Wischen wechselt den Tab.
 */
@Composable
fun MainTabBar(
    selected: MainTab,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.94f))
            .border(1.dp, Color(0xFFE8DFCF))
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
                            Color(0xFFEAF7E3)
                        } else {
                            Color.Transparent
                        }
                    )
                    .clickable { onSelect(tab) }
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                        contentDescription = tab.displayName
                    }
                    .testTag("tab_${tab.name.lowercase()}")
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(tab.emoji, fontSize = 22.sp)
                    Text(
                        tab.label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) {
                            FontWeight.ExtraBold
                        } else {
                            FontWeight.Bold
                        },
                        color = if (isSelected) {
                            Color(0xFF2E7D4F)
                        } else {
                            Color(0xFF5D5348)
                        }
                    )
                }
            }
        }
    }
}
