package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.AppVersion
import com.github.shaeusler15.wuselfang.core.ReleaseLog

/**
 * In-app release log (v0.24.0, Simon): "Was ist neu?"
 * in the options, newest version first and open, older
 * versions expandable one tap at a time so the options
 * never turn into a scroll wall. Data: core/ReleaseLog.kt.
 */
@Composable
fun ReleaseLogSection() {
    var openVersion by remember {
        mutableStateOf(AppVersion.NAME)
    }
    SettingsGroup(
        icon = "📋",
        title = "Was ist neu?",
        subtitle = "Release-Log · aktuell v${AppVersion.NAME}"
    ) {
        ReleaseLog.entries.forEach { entry ->
            val open = openVersion == entry.version
            val current = ReleaseLog.isCurrent(entry)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("release_log_${entry.version}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            openVersion =
                                if (open) "" else entry.version
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (open) "▾" else "▸",
                        fontSize = 16.sp,
                        color = Color(0xFF6B5B4A)
                    )
                    Text(
                        text = "v${entry.version} · ${entry.title}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF3B2F2F),
                        modifier = Modifier.weight(1f)
                    )
                    if (current) {
                        Text(
                            text = "✨ neu",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D4F)
                        )
                    }
                    Text(
                        text = entry.date,
                        fontSize = 13.sp,
                        color = Color(0xFF6B5B4A)
                    )
                }
                if (open) {
                    entry.highlights.forEach { highlight ->
                        Text(
                            text = highlight,
                            fontSize = 15.sp,
                            color = Color(0xFF3B2F2F),
                            modifier = Modifier.padding(
                                start = 24.dp, bottom = 6.dp
                            )
                        )
                    }
                }
            }
        }
    }
}
