package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GameId
import com.example.data.GameRoom
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.VoxelAvatarView
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import com.example.ui.theme.VoxelNavyElevated

@Composable
fun DiscoverScreen(
    profileState: UiState<UserProfile?>,
    publicRoomsState: UiState<List<GameRoom>>,
    isBusy: Boolean,
    onCreateRoom: (GameId, String, Boolean) -> Unit,
    onJoinRoomById: (String) -> Unit,
    onJoinRoomByCode: (String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    var roomCodeInput by remember { mutableStateOf("") }
    var dialogGame by remember { mutableStateOf<GameId?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Player Header Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, VoxelNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        VoxelAvatarView(
                            bodyColorHex = profile?.avatarBodyColor ?: "#38BDF8",
                            shirtColorHex = profile?.avatarShirtColor ?: "#FF477E",
                            hatRaw = profile?.avatarHat ?: "NONE",
                            faceRaw = profile?.avatarFace ?: "HAPPY",
                            meepColorHex = profile?.meepColor ?: "#F472B6",
                            meepAccessoryRaw = profile?.meepAccessory ?: "NONE",
                            size = 58.dp
                        )
                        Column {
                            Text(
                                text = profile?.displayName ?: "Loading...",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Friend Code: ${profile?.friendCode ?: "------"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SunnyGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = "Coins",
                                tint = SunnyGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${profile?.coins ?: 0}",
                                style = MaterialTheme.typography.labelMedium,
                                color = SunnyGold
                            )
                        }
                    }
                }
            }
        }

        // Join Friend Room by Code Bar
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Join Friend's Party by Room Code",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = { roomCodeInput = it.uppercase().take(6) },
                            placeholder = { Text("6-char code (e.g. A7K92B)") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Filled.Tag, contentDescription = null, tint = NeonCyan)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("room_code_input")
                        )
                        Button(
                            onClick = { onJoinRoomByCode(roomCodeInput) },
                            enabled = roomCodeInput.length == 6 && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonCyan,
                                contentColor = VoxelNavyDeep
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("join_room_code_button")
                        ) {
                            Text("Join", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Featured Worlds Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Every World & Mini-Game",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Text(
                    text = "4 Worlds",
                    style = MaterialTheme.typography.labelMedium,
                    color = NeonCyan
                )
            }
        }

        items(GameId.entries, key = { it.name }) { game ->
            GameExperienceCard(
                game = game,
                onQuickPlayPublic = {
                    onCreateRoom(game, "${profile?.displayName ?: "Blox"}'s ${game.title}", false)
                },
                onCreateCustom = {
                    dialogGame = game
                },
                isBusy = isBusy
            )
        }

        // Live Public Multiplayer Rooms
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Live Public Servers",
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White
                )
                Icon(Icons.Filled.Public, contentDescription = null, tint = MintEmerald)
            }
        }

        when (publicRoomsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = NeonCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElectricCoral.copy(alpha = 0.14f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = publicRoomsState.message,
                            color = ElectricCoral,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                val rooms = publicRoomsState.data
                if (rooms.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = VoxelNavyCard,
                            border = BorderStroke(1.dp, VoxelNavyElevated),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.People,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "No open public servers right now",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Tap Play on any game above to launch a live server and share the room code with friends!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(rooms, key = { it.id }) { room ->
                        PublicRoomCard(
                            room = room,
                            onJoin = { onJoinRoomById(room.id) },
                            enabled = !isBusy
                        )
                    }
                }
            }
        }
    }

    dialogGame?.let { game ->
        CreateRoomDialog(
            game = game,
            defaultTitle = "${profile?.displayName ?: "Blox"}'s ${game.title}",
            onDismiss = { dialogGame = null },
            onConfirm = { title, isPrivate ->
                dialogGame = null
                onCreateRoom(game, title, isPrivate)
            }
        )
    }
}

@Composable
private fun GameExperienceCard(
    game: GameId,
    onQuickPlayPublic: () -> Unit,
    onCreateCustom: () -> Unit,
    isBusy: Boolean
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = VoxelNavyCard,
        border = BorderStroke(1.5.dp, game.accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.name.lowercase()}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
            ) {
                Image(
                    painter = painterResource(game.bannerRes),
                    contentDescription = game.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, VoxelNavyCard.copy(alpha = 0.95f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = game.accentColor,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = game.tag,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VoxelNavyDeep.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.People, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                        Text(
                            text = "Up to ${game.maxPlayers}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = game.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onQuickPlayPublic,
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = game.accentColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("play_${game.name.lowercase()}_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Now", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onCreateCustom,
                        enabled = !isBusy,
                        border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("party_${game.name.lowercase()}_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Party", color = NeonCyan)
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicRoomCard(
    room: GameRoom,
    onJoin: () -> Unit,
    enabled: Boolean
) {
    val game = room.gameType()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VoxelNavyCard,
        border = BorderStroke(1.dp, VoxelNavyElevated),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onJoin)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(game.accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = game.tag.take(3),
                        style = MaterialTheme.typography.labelMedium,
                        color = game.accentColor
                    )
                }
                Column {
                    Text(
                        text = room.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${game.title} • ${room.memberUids.size}/${room.maxPlayers} players • #${room.roomCode}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Button(
                onClick = onJoin,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintEmerald,
                    contentColor = VoxelNavyDeep
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(44.dp)
            ) {
                Text("Join", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun CreateRoomDialog(
    game: GameId,
    defaultTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit
) {
    var title by remember { mutableStateOf(defaultTitle.take(32)) }
    var isPrivate by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VoxelNavyCard,
        title = {
            Text(
                text = "Create ${game.title} Party",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("Server Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = isPrivate,
                        onClick = { isPrivate = true },
                        label = { Text("Friends Only (Code)") },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = !isPrivate,
                        onClick = { isPrivate = false },
                        label = { Text("Public") },
                        leadingIcon = { Icon(Icons.Filled.Public, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, isPrivate) },
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoxelNavyDeep)
            ) {
                Text("Launch Server", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
