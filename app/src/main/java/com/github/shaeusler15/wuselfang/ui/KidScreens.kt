package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.DailyGiftResult
import com.github.shaeusler15.wuselfang.core.LifetimeLogic
import com.github.shaeusler15.wuselfang.core.KidProgress
import com.github.shaeusler15.wuselfang.core.Haptics
import com.github.shaeusler15.wuselfang.core.SoundId
import com.github.shaeusler15.wuselfang.core.Sticker
import com.github.shaeusler15.wuselfang.core.WarmPalette

/**
 * Stickeralbum + Tagesüberraschung + Familien-Wochenübersicht
 * (v0.8.0): gesammelte Sticker bunt, offene als Silhouette
 * mit Hinweis. Kein Shop, kein Geld, kein Streak-Druck –
 * die Tagesüberraschung wartet einfach jeden Tag neu.
 */
@Composable
fun StickerAlbumScreen(
    progress: KidProgress,
    familyWeek: List<KidProgress>,
    todayEpochDay: Long,
    feedback: FeedbackPlayer?,
    onClaimDailyGift: () -> DailyGiftResult,
    onBack: () -> Unit,
    /** Als Tab: keine eigene Zurück-Leiste (Tab-Leiste unten). */
    inTab: Boolean = false
) {
    var giftResult by remember { mutableStateOf<DailyGiftResult?>(null) }
    val canClaim = progress.canClaimDailyGift(todayEpochDay)

    Box(modifier = Modifier.fillMaxSize()) {
        AdaptiveContent(
            bottomBar = if (inTab) {
                null
            } else {
                {
                    ThumbNavBar(
                        onBack = onBack,
                        primaryLabel = "Fertig ✓",
                        onPrimary = onBack
                    )
                }
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.padding(
                        horizontal = LocalContentSidePadding.current
                    )
                ) {
                    AppHeader(
                        title = "Stickeralbum ⭐",
                        subtitle = "🪙 " + LifetimeLogic.format(
                            progress.lifetimePoints
                        ) + " Punkte-Konto · " +
                            "${progress.stickers.size} von " +
                            "${Sticker.entries.size} Stickern" +
                            if (progress.goldenStars > 0) {
                                " · 🌟 ${progress.goldenStars} Goldsterne"
                            } else {
                                ""
                            }
                    )
                }
                CenteredScrollColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    spacing = 14.dp
                ) {
                    // Tagesüberraschung: einmal pro Tag, freundlich.
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = Color(0xFFFFF3D6).copy(
                                alpha = WarmPalette.ALBUM_CARD_ALPHA
                            )
                        ),
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment =
                                Alignment.CenterHorizontally,
                            verticalArrangement =
                                Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "🎁 Tagesüberraschung",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF3B2F2F)
                            )
                            val result = giftResult
                            when {
                                result != null -> Text(
                                    text = if (result.sticker != null) {
                                        "Du hast bekommen: " +
                                            "${result.sticker.emoji} " +
                                            "${result.sticker.label}! 🎉"
                                    } else {
                                        "Ein Goldstern für dich! 🌟 " +
                                            "Dein Album ist schon voll!"
                                    },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF2E7D4F),
                                    textAlign = TextAlign.Center
                                )
                                canClaim -> {
                                    Text(
                                        "Heute wartet ein kleines " +
                                            "Geschenk auf dich!",
                                        fontSize = 15.sp,
                                        color = Color(0xFF6B5B4A),
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            val claimed =
                                                onClaimDailyGift()
                                            giftResult = claimed
                                            feedback?.play(SoundId.CHEER)
                                            feedback?.vibrate(
                                                Haptics.ROUND_END
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp),
                                        shape = RoundedCornerShape(28.dp)
                                    ) {
                                        Text(
                                            "Geschenk öffnen 🎁",
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                else -> Text(
                                    "Heute schon geöffnet – morgen " +
                                        "wartet die nächste! 🌈",
                                    fontSize = 15.sp,
                                    color = Color(0xFF6B5B4A),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Eigene Statistik (Simon, v0.18.4):
                    // inkl. wie oft versteinert.
                    SettingsGroup(
                        icon = "📊",
                        title = "Deine Statistik",
                        subtitle = "🎮 ${progress.totalRounds} " +
                            if (progress.totalRounds == 1) {
                                "Runde"
                            } else {
                                "Runden"
                            } + " · 🎯 ${progress.totalCatches} " +
                            if (progress.totalCatches == 1) {
                                "Fang"
                            } else {
                                "Fänge"
                            } + " · 🗿 ${progress.totalFreezes}× " +
                            "versteinert · 🍓 " +
                            "${progress.totalSnacks} genascht"
                    ) {
                        Text(
                            "Diese Woche: 🗿 " +
                                "${progress.weekFreezes}× " +
                                "versteinert · 🎯 " +
                                "${progress.weekCatches} " +
                                if (progress.weekCatches == 1) {
                                    "Fang"
                                } else {
                                    "Fänge"
                                },
                            fontSize = 14.sp,
                            color = Color(0xFF6B5B4A)
                        )
                    }

                    // Rätsel-Hinweis (Cheats, v0.18.5): verrät
                    // nie ein Kommando, wechselt täglich.
                    SettingsGroup(
                        icon = "🧩",
                        title = "Rätsel des Tages",
                        subtitle = com.github.shaeusler15
                            .wuselfang.core.CheatLogic.RIDDLES[
                            (todayEpochDay % com.github
                                .shaeusler15.wuselfang.core
                                .CheatLogic.RIDDLES.size)
                                .toInt()
                        ]
                    ) {
                        Text(
                            "Knobeln lohnt sich … 🤫",
                            fontSize = 14.sp,
                            color = Color(0xFF6B5B4A)
                        )
                    }

                    // Sticker-Raster: 3 pro Reihe.
                    Sticker.entries.chunked(3).forEach { row ->
                        Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(10.dp)
                        ) {
                            row.forEach { sticker ->
                                val collected =
                                    sticker in progress.stickers
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            // Simon v0.18.0:
                                            // gesammelt 0.96,
                                            // noch offen (❓)
                                            // wieder niedrig
                                            // 0.55 wie vorher.
                                            Color.White.copy(
                                                alpha = if (collected) {
                                                    WarmPalette
                                                        .ALBUM_CARD_ALPHA
                                                } else {
                                                    WarmPalette
                                                        .ALBUM_OPEN_ALPHA
                                                }
                                            )
                                        )
                                        .border(
                                            1.5.dp,
                                            if (collected) {
                                                Color(0xFF8FD694)
                                            } else {
                                                Color(0xFFE8DFCF)
                                            },
                                            RoundedCornerShape(18.dp)
                                        )
                                        .padding(
                                            horizontal = 8.dp,
                                            vertical = 12.dp
                                        ),
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (collected) {
                                            sticker.emoji
                                        } else {
                                            "❓"
                                        },
                                        fontSize = 34.sp,
                                        modifier = Modifier.alpha(
                                            if (collected) 1f else 0.45f
                                        )
                                    )
                                    Text(
                                        text = sticker.label,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF3B2F2F),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (collected) {
                                            "Geschafft! 🎉"
                                        } else {
                                            sticker.hint
                                        },
                                        fontSize = 11.sp,
                                        color = Color(0xFF6B5B4A),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            repeat(3 - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Familien-Wochenübersicht: freundlich statt
                    // harter Rangliste, positiv formuliert.
                    if (familyWeek.isNotEmpty()) {
                        SettingsGroup(
                            icon = "👨‍👩‍👧‍👦",
                            title = "Unsere Woche",
                            subtitle = "Was wir diese Woche " +
                                "zusammen geschafft haben"
                        ) {
                            familyWeek.forEach { member ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                    horizontalArrangement =
                                        Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("🐾", fontSize = 22.sp)
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            member.displayName
                                                .ifBlank { "Wusel" },
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF3B2F2F)
                                        )
                                        Text(
                                            text = weekLine(member),
                                            fontSize = 14.sp,
                                            color = Color(0xFF6B5B4A)
                                        )
                                    }
                                    Text(
                                        "⭐ ${member.stickers.size}",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D4F)
                                    )
                                }
                            }
                            Text(
                                "Jede Runde und jeder Beitrag zählt – " +
                                    "ihr seid ein tolles Team! 💛",
                                fontSize = 14.sp,
                                color = Color(0xFF6B5B4A)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
        if (giftResult != null) {
            ConfettiOverlay(modifier = Modifier.fillMaxSize())
        }
    }
}

private fun weekLine(member: KidProgress): String {
    val parts = mutableListOf<String>()
    if (member.weekRounds > 0) {
        parts += "${member.weekRounds} " +
            if (member.weekRounds == 1) "Runde" else "Runden"
    }
    if (member.weekCatches > 0) {
        parts += "${member.weekCatches} " +
            if (member.weekCatches == 1) "Fang" else "Fänge"
    }
    if (member.weekFreezes > 0) {
        parts += "🗿 ${member.weekFreezes}× versteinert"
    }
    if (member.weekTasks > 0) {
        parts += "${member.weekTasks} " +
            if (member.weekTasks == 1) {
                "Beitrag mit Danke"
            } else {
                "Beiträge mit Danke"
            }
    }
    return if (parts.isEmpty()) {
        "Bereit für die erste Runde der Woche! 🎈"
    } else {
        parts.joinToString(" · ") + " 🎉"
    }
}
