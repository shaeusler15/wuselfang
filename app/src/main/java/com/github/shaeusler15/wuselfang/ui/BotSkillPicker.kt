package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.BotSkill

/** Auswahl, wie gut die Bots sind – Startbildschirm und Host-Lobby. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BotSkillPicker(
    selected: BotSkill,
    onSelect: (BotSkill) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotSkill.entries.forEach { skill ->
                FilterChip(
                    selected = skill == selected,
                    onClick = { onSelect(skill) },
                    label = { Text(skill.label) }
                )
            }
        }
        Text(
            text = selected.description,
            fontSize = 14.sp,
            color = Color(0xFF6B5B4A)
        )
    }
}
