package com.example.ui.screens.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FriendEntry
import com.example.data.GameId
import com.example.data.GameRoom
import com.example.data.PlayerRoomState
import com.example.data.RoomMessage
import com.example.ui.components.VoxelAvatarView
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import com.example.ui.theme.VoxelNavyElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoomHostScreen(
    room: GameRoom,
    currentUid: String,
    friends: List<FriendEntry>,
    messages: List<RoomMessage>,
    onLeaveRoom: () -> Unit,
    onStartRound: () -> Unit,
    onSyncPlayer: (PlayerRoomState) -> Unit,
    onEliminateRemote: (targetUid: String, x: Double, y: Double) -> Unit,
    onPickupGun: () -> Unit,
    onAdvanceColorBlock: (targetColor: String, nextSeed: Long) -> Unit,
    onEndRound: (winnerTeam: String, coinsEarned: Long, won: Boolean) -> Unit,
    onEarnSoloCoins: (coins: Long) -> Unit,
    onSendMessage: (String, String) -> Unit,
    onInviteFriend: (FriendEntry) -> Unit,
    onCopiedRoomCode: (String) -> Unit
) {
    BackHandler { onLeaveRoom() }

    val clipboard = LocalClipboardManager.current
    var showChat by remember { mutableStateOf(false) }
    var showInviteModal by remember { mutableStateOf(false) }
    val game = room.gameType()
    val isHost = room.hostUid == currentUid

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoxelNavyDeep)
            .safeDrawingPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Server Bar
            Surface(
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, VoxelNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onLeaveRoom,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("leave_room_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Leave server",
                                tint = ElectricCoral
                            )
                        }
                        Column {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "CODE #${room.roomCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NeonCyan
                                )
                                Text(
                                    text = "• ${room.memberUids.size} online",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintEmerald
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(room.roomCode))
                                onCopiedRoomCode("Copied Room Code #${room.roomCode}")
                            },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy room code", tint = SunnyGold)
                        }
                        IconButton(
                            onClick = { showInviteModal = !showInviteModal },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = "Invite friends", tint = NeonCyan)
                        }
                        IconButton(
                            onClick = { showChat = !showChat },
                            modifier = Modifier.size(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ChatBubble,
                                contentDescription = "Server chat",
                                tint = if (showChat) SunnyGold else Color.White
                            )
                        }
                    }
                }
            }

            // Main Stage: Lobby vs Active Game vs Round Over
            Box(modifier = Modifier.weight(1f)) {
                when (room.phase) {
                    "LOBBY" -> {
                        val players = room.parsedPlayers()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(24.dp),
                                color = VoxelNavyCard,
                                border = BorderStroke(1.5.dp, game.accentColor.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = room.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Share Room Code #${room.roomCode} with friends or launch right away!",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        players.forEach { p ->
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                VoxelAvatarView(
                                                    bodyColorHex = p.avatarBodyColor,
                                                    shirtColorHex = p.avatarShirtColor,
                                                    hatRaw = p.avatarHat,
                                                    faceRaw = p.avatarFace,
                                                    meepColorHex = p.meepColor,
                                                    size = 64.dp
                                                )
                                                Text(
                                                    text = p.displayName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (p.uid == currentUid) NeonCyan else Color.White
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { showInviteModal = true },
                                            border = BorderStroke(1.dp, NeonCyan),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                        ) {
                                            Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = NeonCyan)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Invite Friends", color = NeonCyan)
                                        }
                                        Button(
                                            onClick = onStartRound,
                                            enabled = isHost,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = game.accentColor,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                                .testTag("start_round_button")
                                        ) {
                                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isHost) "Start Match" else "Host Starting...",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "PLAYING" -> {
                        when (game) {
                            GameId.MM2 -> Mm2GameArena(
                                room = room,
                                currentUid = currentUid,
                                onSyncPlayer = onSyncPlayer,
                                onEliminateRemote = onEliminateRemote,
                                onPickupGun = onPickupGun,
                                onEndRound = onEndRound
                            )
                            GameId.MEEPCITY -> MeepCityGameArena(
                                room = room,
                                currentUid = currentUid,
                                onSyncPlayer = onSyncPlayer,
                                onEarnCoins = onEarnSoloCoins
                            )
                            GameId.OBBY -> ObbyGameArena(
                                room = room,
                                currentUid = currentUid,
                                onSyncPlayer = onSyncPlayer,
                                onEndRound = onEndRound
                            )
                            GameId.COLOR_BLOCK -> ColorBlockGameArena(
                                room = room,
                                currentUid = currentUid,
                                onSyncPlayer = onSyncPlayer,
                                onAdvanceWave = onAdvanceColorBlock,
                                onEndRound = onEndRound
                            )
                        }
                    }

                    "ROUND_OVER" -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = VoxelNavyCard,
                                border = BorderStroke(2.dp, SunnyGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = SunnyGold,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Text(
                                        text = "Round ${room.roundNumber} Complete!",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Winner: ${room.winnerTeam.ifBlank { "All Players" }}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = SunnyGold
                                    )
                                    Button(
                                        onClick = onStartRound,
                                        enabled = isHost,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MintEmerald,
                                            contentColor = VoxelNavyDeep
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                    ) {
                                        Icon(Icons.Filled.Replay, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isHost) "Play Next Round" else "Waiting for Host...",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showChat) {
                RoomChatPanel(
                    messages = messages,
                    onSendMessage = { text -> onSendMessage(text, "") },
                    onSendEmote = { emote -> onSendMessage("", emote) },
                    onClose = { showChat = false }
                )
            }
        }

        if (showInviteModal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                InviteFriendsModalPanel(
                    friends = friends,
                    roomCode = room.roomCode,
                    onInviteFriend = { friend ->
                        onInviteFriend(friend)
                        showInviteModal = false
                    },
                    onClose = { showInviteModal = false }
                )
            }
        }
    }
}
