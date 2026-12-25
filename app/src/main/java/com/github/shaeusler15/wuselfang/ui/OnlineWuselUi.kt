package com.github.shaeusler15.wuselfang.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.shaeusler15.wuselfang.core.NpcState
import com.github.shaeusler15.wuselfang.core.OnlineWuselLogic
import com.github.shaeusler15.wuselfang.core.PresencePeer
import com.github.shaeusler15.wuselfang.core.PresenceProtocol
import com.github.shaeusler15.wuselfang.core.PresenceStatus
import com.github.shaeusler15.wuselfang.core.SoundId

/**
 * Online-Wusel auf der Home-Bühne (v0.16.0): Die anderen
 * Wusel aus dem gleichen WLAN stehen klein unten auf dem
 * Bühnenboden und spielen als NPCs (laufen, hüpfen, jagen,
 * lachen, winken, zu zweit) – Verhalten deterministisch in
 * core/OnlineWusel.kt. Der eigene Wusel bleibt groß in der
 * Mitte, Knöpfe und Texte werden nicht verdeckt. Mehr als
 * die Bühne verträgt, wird als „+n“ zusammengefasst.
 * Antippen: Der Wusel winkt, Name/Status stehen in einer
 * Karte mit den Wegen zu „Spiel erstellen/beitreten“.
 */
@Composable
fun OnlineWuselLayer(
    peers: List<PresencePeer>,
    compact: Boolean,
    feedback: FeedbackPlayer? = null,
    onCreateGame: () -> Unit = {},
    onJoinGame: () -> Unit = {},
    /** false = Home-Tab gerade nicht sichtbar (Akku). */
    animate: Boolean = true,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val maxVisible = OnlineWuselLogic.maxVisible(
            widthDp = maxWidth.value.toInt(),
            compact = compact
        )
        val visiblePeers = peers.take(maxVisible)
        val overflow = peers.size - visiblePeers.size

        var npcs by remember { mutableStateOf<List<NpcState>>(emptyList()) }
        // Neue Wusel spawnen, bekannte behalten ihre Stelle,
        // verschwundene gehen (core-Logik, deterministisch).
        LaunchedEffect(visiblePeers) {
            npcs = OnlineWuselLogic.reconcile(npcs, visiblePeers)
        }
        var nowMs by remember {
            mutableLongStateOf(System.currentTimeMillis())
        }
        // Nur animieren, wenn wirklich jemand da ist (Akku).
        LaunchedEffect(visiblePeers.isEmpty(), animate) {
            if (visiblePeers.isEmpty() || !animate) {
                return@LaunchedEffect
            }
            var last = 0L
            while (true) {
                withFrameNanos { frame ->
                    val dt = if (last == 0L) {
                        0.016
                    } else {
                        ((frame - last) / 1_000_000_000.0)
                            .coerceIn(0.0, 0.05)
                    }
                    last = frame
                    nowMs = System.currentTimeMillis()
                    npcs = OnlineWuselLogic.step(npcs, dt)
                }
            }
        }

        var selected by remember {
            mutableStateOf<PresencePeer?>(null)
        }
        // Ist der angetippte Wusel weg, schließt die Karte.
        LaunchedEffect(peers) {
            val current = selected
            if (current != null &&
                peers.none { it.sessionId == current.sessionId }
            ) {
                selected = null
            }
        }

        val figureSize = if (compact) 40.dp else 48.dp
        val stageWidth = maxWidth
        val stageHeight = maxHeight
        for (npc in npcs) {
            val peer = visiblePeers.firstOrNull {
                it.sessionId == npc.sessionId
            } ?: continue
            val alpha = PresenceProtocol.freshnessAlpha(peer, nowMs)
            if (alpha <= 0.01f) continue
            val hopDp = (npc.hopHeight * 10).dp
            val xDp = (stageWidth * npc.x.toFloat()) -
                figureSize / 2
            // Füße stehen auf npc.y, Blase+Figur darüber.
            val yDp = (stageHeight * npc.y.toFloat()) -
                figureSize - 18.dp - hopDp
            Column(
                modifier = Modifier
                    .offset(x = xDp, y = yDp)
                    .widthIn(min = figureSize + 16.dp)
                    .alpha(alpha)
                    .clickable {
                        npcs = OnlineWuselLogic.wave(
                            npcs, npc.sessionId
                        )
                        feedback?.play(SoundId.GIGGLE, 0.7)
                        selected = peer
                    }
                    .testTag("online_wusel_${npc.sessionId}")
                    .semantics {
                        contentDescription =
                            "${npc.name} ist im WLAN"
                    }
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.height(18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val bubble = npc.bubble
                    if (bubble != null) {
                        Text(bubble, fontSize = 13.sp)
                    }
                }
                Box(contentAlignment = Alignment.BottomCenter) {
                    FigurePreview(
                        figure = npc.figure,
                        modifier = Modifier
                            .size(figureSize)
                            .graphicsLayer {
                                scaleX = npc.facing.toFloat()
                            }
                    )
                    // Name klein an den Füßen, einzeilig.
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Color.White.copy(alpha = 0.82f)
                            )
                            .padding(
                                horizontal = 5.dp, vertical = 1.dp
                            )
                    ) {
                        Text(
                            text = npc.name,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3B2F2F),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 64.dp)
                        )
                    }
                }
            }
        }

        if (overflow > 0) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.86f))
                    .border(
                        1.5.dp, Color(0xFFE8DFCF),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("online_wusel_overflow")
            ) {
                Text(
                    text = "+$overflow 🐾",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF3B2F2F)
                )
            }
        }

        val chosen = selected
        if (chosen != null) {
            OnlineWuselDialog(
                peer = chosen,
                onCreateGame = {
                    selected = null
                    onCreateGame()
                },
                onJoinGame = {
                    selected = null
                    onJoinGame()
                },
                onDismiss = { selected = null }
            )
        }
    }
}

/**
 * Kleine Status-Pille oben rechts auf der Bühne: wie viele
 * Wusel im WLAN sind – oder dezent, dass noch niemand da
 * ist. Nur wenn Online-Wusel eingeschaltet sind.
 */
@Composable
fun OnlineWuselStatusPill(
    peerCount: Int,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.86f))
            .border(1.5.dp, Color(0xFFE8DFCF), RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("online_wusel_status")
    ) {
        Text(
            text = when {
                peerCount == 0 -> "🌿 Noch niemand sonst im WLAN"
                peerCount == 1 -> "🐾 1 Wusel im WLAN"
                else -> "🐾 $peerCount Wusel im WLAN"
            },
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF5D5348),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Karte zum angetippten Wusel: Wer er ist, wo er gerade
 * ist – und direkt die beiden Wege ins gemeinsame Spiel.
 * In einer Lobby wartet er schon: Beitreten ist dann der
 * naheliegende Knopf (steht oben).
 */
@Composable
private fun OnlineWuselDialog(
    peer: PresencePeer,
    onCreateGame: () -> Unit,
    onJoinGame: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FigurePreview(
                    figure = peer.figure,
                    modifier = Modifier.size(56.dp)
                )
                Column {
                    Text(
                        text = peer.name,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = peer.status.label,
                        fontSize = 14.sp,
                        color = Color(0xFF5D5348)
                    )
                    // Persönlichkeit nur als Text/Verhalten;
                    // das Bild ist die konfigurierte Gestalt.
                    Text(
                        text = "${peer.personality.emoji} " +
                            peer.personality.label,
                        fontSize = 14.sp,
                        color = Color(0xFF5D5348)
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (peer.status) {
                        PresenceStatus.LOBBY ->
                            "${peer.name} wartet schon – tritt " +
                                "einfach bei, das Spiel steht " +
                                "in der Liste. Oder erstelle " +
                                "selbst eins!"
                        PresenceStatus.PLAYING ->
                            "${peer.name} ist mitten in einer " +
                                "Runde – du kannst als " +
                                "Späteinsteiger dazukommen oder " +
                                "ein eigenes Spiel erstellen."
                        PresenceStatus.HOME ->
                            "Ihr seid im gleichen WLAN! " +
                                "Erstelle ein Spiel oder tritt " +
                                "einem offenen bei – ${peer.name} " +
                                "sieht dich dann auch. 🐾"
                    },
                    fontSize = 15.sp,
                    color = Color(0xFF3B2F2F)
                )
                if (peer.status == PresenceStatus.LOBBY ||
                    peer.status == PresenceStatus.PLAYING
                ) {
                    WarmButton(
                        text = "Spiel beitreten 🐾",
                        heightDp = 52,
                        onClick = onJoinGame,
                        modifier = Modifier.testTag(
                            "online_wusel_join"
                        )
                    )
                    WarmButton(
                        text = "Spiel erstellen 🎉",
                        heightDp = 52,
                        topColor = Color(0xFFFFC46B),
                        bottomColor = Color(0xFFE08A2E),
                        contentColor = WarmInk,
                        onClick = onCreateGame,
                        modifier = Modifier.testTag(
                            "online_wusel_create"
                        )
                    )
                } else {
                    WarmButton(
                        text = "Spiel erstellen 🎉",
                        heightDp = 52,
                        onClick = onCreateGame,
                        modifier = Modifier.testTag(
                            "online_wusel_create"
                        )
                    )
                    WarmButton(
                        text = "Spiel beitreten 🐾",
                        heightDp = 52,
                        topColor = Color(0xFFFFC46B),
                        bottomColor = Color(0xFFE08A2E),
                        contentColor = WarmInk,
                        onClick = onJoinGame,
                        modifier = Modifier.testTag(
                            "online_wusel_join"
                        )
                    )
                }
                if (peer.version.isNotBlank()) {
                    Text(
                        text = "Wuselfang v${peer.version} · " +
                            "nur euer WLAN, keine Daten nach außen",
                        fontSize = 12.sp,
                        color = Color(0xFF5D5348)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Schließen", fontWeight = FontWeight.Bold)
            }
        }
    )
}
