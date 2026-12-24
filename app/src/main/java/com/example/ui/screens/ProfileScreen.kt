package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.VoxelAvatarView
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyElevated

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    onSignOut: () -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, VoxelNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoxelAvatarView(
                        bodyColorHex = profile?.avatarBodyColor ?: "#38BDF8",
                        shirtColorHex = profile?.avatarShirtColor ?: "#FF477E",
                        hatRaw = profile?.avatarHat ?: "NONE",
                        faceRaw = profile?.avatarFace ?: "HAPPY",
                        meepColorHex = profile?.meepColor ?: "#F472B6",
                        meepAccessoryRaw = profile?.meepAccessory ?: "NONE",
                        size = 112.dp
                    )
                    Text(
                        text = profile?.displayName ?: "BloxPlayer",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Friend Code: ${profile?.friendCode ?: "------"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonCyan
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatCard(
                    icon = Icons.Filled.MonetizationOn,
                    label = "BloxCoins",
                    value = "${profile?.coins ?: 0}",
                    tint = SunnyGold,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    icon = Icons.Filled.EmojiEvents,
                    label = "Wins",
                    value = "${profile?.wins ?: 0}",
                    tint = MintEmerald,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    icon = Icons.Filled.SportsEsports,
                    label = "Games",
                    value = "${profile?.gamesPlayed ?: 0}",
                    tint = NeonCyan,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Android, contentDescription = null, tint = MintEmerald)
                        Text(
                            text = "APK File Download & Friends Sharing",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Text(
                        text = "To download BloxVerse as an installable Android APK file and send it to friends, open the Settings / Export menu in AI Studio and choose APK / AAB Export. Every friend who installs the APK can sign in with Google and join your servers using your 6-character Room Code!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Button(
                onClick = onSignOut,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCoral.copy(alpha = 0.2f),
                    contentColor = ElectricCoral
                ),
                border = BorderStroke(1.dp, ElectricCoral.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VoxelNavyCard,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Text(text = value, style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
