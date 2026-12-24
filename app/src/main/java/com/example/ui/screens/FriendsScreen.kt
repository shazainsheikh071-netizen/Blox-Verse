package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.FriendEntry
import com.example.data.GameId
import com.example.data.GameRoom
import com.example.data.Invite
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
fun FriendsScreen(
    profileState: UiState<UserProfile?>,
    friendsState: UiState<List<FriendEntry>>,
    invitesState: UiState<List<Invite>>,
    activeRoom: GameRoom?,
    isBusy: Boolean,
    onAddFriendByCode: (String) -> Unit,
    onRespondToInvite: (Invite, Boolean) -> Unit,
    onInviteFriendToRoom: (FriendEntry) -> Unit,
    onCopiedCode: (String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val clipboard = LocalClipboardManager.current
    var friendCodeInput by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Your Friend Code Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Your BloxVerse Friend Code",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = profile?.friendCode ?: "------",
                            style = MaterialTheme.typography.headlineMedium,
                            color = NeonCyan
                        )
                        Text(
                            text = "Share this code so friends can add you & join your servers!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            val code = profile?.friendCode ?: return@IconButton
                            clipboard.setText(AnnotatedString(code))
                            onCopiedCode("Copied Friend Code $code")
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("copy_friend_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy friend code",
                            tint = NeonCyan
                        )
                    }
                }
            }
        }

        // Add Friend by Code
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, VoxelNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Add Friend",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = friendCodeInput,
                            onValueChange = { friendCodeInput = it.uppercase().take(6) },
                            placeholder = { Text("Enter 6-char code") },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = SunnyGold)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_friend_code_input")
                        )
                        Button(
                            onClick = {
                                onAddFriendByCode(friendCodeInput)
                                friendCodeInput = ""
                            },
                            enabled = friendCodeInput.length == 6 && !isBusy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SunnyGold,
                                contentColor = VoxelNavyDeep
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("add_friend_button")
                        ) {
                            Text("Add", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Incoming Invites
        val invites = (invitesState as? UiState.Success)?.data.orEmpty()
        if (invites.isNotEmpty()) {
            item {
                Text(
                    text = "Invites & Requests (${invites.size})",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SunnyGold
                )
            }
            items(invites, key = { it.id }) { invite ->
                val isRoomInvite = invite.inviteType == "ROOM_INVITE"
                val gameTitle = GameId.fromRaw(invite.gameId).title
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = VoxelNavyCard,
                    border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isRoomInvite) "${invite.fromName} invited you!" else "${invite.fromName} added you",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = if (isRoomInvite) "Join $gameTitle (#${invite.roomCode})" else "Accept friend request",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NeonCyan
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            IconButton(
                                onClick = { onRespondToInvite(invite, false) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Decline", tint = ElectricCoral)
                            }
                            Button(
                                onClick = { onRespondToInvite(invite, true) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MintEmerald,
                                    contentColor = VoxelNavyDeep
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isRoomInvite) "Join" else "Accept", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Saved Friends List
        item {
            Text(
                text = "Your Friends",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White
            )
        }

        when (friendsState) {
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
                    Text(text = friendsState.message, color = ElectricCoral)
                }
            }
            is UiState.Success -> {
                val friends = friendsState.data
                if (friends.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = VoxelNavyCard,
                            border = BorderStroke(1.dp, VoxelNavyElevated),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.People,
                                    contentDescription = null,
                                    tint = NeonCyan,
                                    modifier = Modifier.size(38.dp)
                                )
                                Text(
                                    text = "No friends added yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Ask a friend for their 6-character BloxVerse code or share yours above to squad up!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(friends, key = { it.friendUid }) { friend ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = VoxelNavyCard,
                            border = BorderStroke(1.dp, VoxelNavyElevated),
                            modifier = Modifier.fillMaxWidth()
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
                                    VoxelAvatarView(
                                        bodyColorHex = friend.avatarBodyColor,
                                        shirtColorHex = friend.avatarShirtColor,
                                        hatRaw = friend.avatarHat,
                                        faceRaw = "HAPPY",
                                        meepColorHex = friend.meepColor,
                                        size = 54.dp
                                    )
                                    Column {
                                        Text(
                                            text = friend.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White
                                        )
                                        Text(
                                            text = "#${friend.friendCode} • Meep: ${friend.meepName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { onInviteFriendToRoom(friend) },
                                    border = BorderStroke(
                                        1.dp,
                                        if (activeRoom != null) NeonCyan else VoxelNavyElevated
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(44.dp)
                                ) {
                                    Icon(
                                        imageVector = if (activeRoom != null) Icons.AutoMirrored.Filled.Send else Icons.Filled.GroupAdd,
                                        contentDescription = "Invite",
                                        tint = if (activeRoom != null) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (activeRoom != null) "Invite" else "Ready",
                                        color = if (activeRoom != null) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
