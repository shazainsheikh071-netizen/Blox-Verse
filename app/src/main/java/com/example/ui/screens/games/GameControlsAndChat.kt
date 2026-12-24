package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.FriendEntry
import com.example.data.RoomMessage
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import com.example.ui.theme.VoxelNavyElevated
import kotlin.math.hypot

@Composable
fun TouchJoystickPad(
    size: Dp = 112.dp,
    onDirectionChanged: (dx: Float, dy: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Canvas(
        modifier = modifier
            .size(size)
            .pointerInput(Unit) {
                val maxR = this.size.width * 0.34f
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onDirectionChanged(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onDirectionChanged(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = hypot(raw.x, raw.y)
                        val clamped = if (dist > maxR && dist > 0f) {
                            Offset(raw.x / dist * maxR, raw.y / dist * maxR)
                        } else raw
                        knobOffset = clamped
                        onDirectionChanged(
                            (clamped.x / maxR).coerceIn(-1f, 1f),
                            (clamped.y / maxR).coerceIn(-1f, 1f)
                        )
                    }
                )
            }
    ) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val outerR = this.size.minDimension / 2f - 4f
        drawCircle(Color(0xFF0F172A).copy(alpha = 0.72f), outerR, center)
        drawCircle(NeonCyan.copy(alpha = 0.45f), outerR, center, style = Stroke(width = 3f))
        drawCircle(NeonCyan.copy(alpha = 0.85f), outerR * 0.38f, center + knobOffset)
    }
}

@Composable
fun QuickEmoteBar(
    onSendEmote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val emotes = listOf("Wave 👋", "GG 🔥", "Sus 👀", "Heart ❤️", "Party 🎉")
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 4.dp)
    ) {
        items(emotes) { emote ->
            Surface(
                shape = RoundedCornerShape(50),
                color = VoxelNavyElevated,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                onClick = { onSendEmote(emote) }
            ) {
                Text(
                    text = emote,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun RoomChatPanel(
    messages: List<RoomMessage>,
    onSendMessage: (String) -> Unit,
    onSendEmote: (String) -> Unit,
    onClose: () -> Unit
) {
    var input by remember { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
        color = VoxelNavyCard,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.ChatBubble, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                    Text("Live Server Chat", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close chat", tint = Color.White)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp, max = 160.dp)
                    .background(VoxelNavyDeep.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            text = "Say hi to your friends or drop an emote!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(messages, key = { it.id.ifBlank { "${it.senderUid}_${it.text}_${it.emote}" } }) { msg ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "${msg.senderName}:",
                                style = MaterialTheme.typography.labelLarge,
                                color = SunnyGold
                            )
                            Text(
                                text = if (msg.emote.isNotBlank() && msg.text.isBlank()) msg.emote else msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            QuickEmoteBar(onSendEmote = onSendEmote)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(160) },
                    placeholder = { Text("Type a message...") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendMessage(input)
                            input = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .background(NeonCyan, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = VoxelNavyDeep)
                }
            }
        }
    }
}

@Composable
fun InviteFriendsModalPanel(
    friends: List<FriendEntry>,
    roomCode: String,
    onInviteFriend: (FriendEntry) -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = VoxelNavyCard,
        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = NeonCyan)
                    Text("Invite Friends (#$roomCode)", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
            }

            if (friends.isEmpty()) {
                Text(
                    text = "Add friends in the Friends tab using their 6-character code, or share Room Code #$roomCode directly!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 220.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(friends, key = { it.friendUid }) { friend ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VoxelNavyDeep, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(friend.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                Text("#${friend.friendCode}", style = MaterialTheme.typography.labelSmall, color = NeonCyan)
                            }
                            Button(
                                onClick = { onInviteFriend(friend) },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoxelNavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.height(40.dp)
                            ) {
                                Text("Invite", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
