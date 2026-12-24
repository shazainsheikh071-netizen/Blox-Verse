package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AvatarFace
import com.example.data.AvatarHat
import com.example.data.AvatarPaletteHex
import com.example.data.MeepAccessory
import com.example.data.ShirtPaletteHex
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.parseHexColor
import com.example.ui.components.VoxelAvatarView
import com.example.ui.theme.MeepPink
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import com.example.ui.theme.VoxelNavyElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AvatarScreen(
    profileState: UiState<UserProfile?>,
    isBusy: Boolean,
    onSaveAvatar: (
        displayName: String,
        bodyColor: String,
        shirtColor: String,
        hat: AvatarHat,
        face: AvatarFace,
        meepName: String,
        meepColor: String,
        meepAccessory: MeepAccessory
    ) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember { mutableStateOf(profile?.displayName ?: "BloxPlayer") }
    var bodyColor by remember { mutableStateOf(profile?.avatarBodyColor ?: "#38BDF8") }
    var shirtColor by remember { mutableStateOf(profile?.avatarShirtColor ?: "#FF477E") }
    var hat by remember { mutableStateOf(AvatarHat.fromRaw(profile?.avatarHat)) }
    var face by remember { mutableStateOf(AvatarFace.fromRaw(profile?.avatarFace)) }
    var meepName by remember { mutableStateOf(profile?.meepName ?: "Puff") }
    var meepColor by remember { mutableStateOf(profile?.meepColor ?: "#F472B6") }
    var meepAccessory by remember { mutableStateOf(MeepAccessory.fromRaw(profile?.meepAccessory)) }

    LaunchedEffect(profile?.userId, profile?.updatedAt) {
        if (profile != null) {
            displayName = profile.displayName
            bodyColor = profile.avatarBodyColor
            shirtColor = profile.avatarShirtColor
            hat = AvatarHat.fromRaw(profile.avatarHat)
            face = AvatarFace.fromRaw(profile.avatarFace)
            meepName = profile.meepName
            meepColor = profile.meepColor
            meepAccessory = MeepAccessory.fromRaw(profile.meepAccessory)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VoxelAvatarView(
                        bodyColorHex = bodyColor,
                        shirtColorHex = shirtColor,
                        hatRaw = hat.name,
                        faceRaw = face.name,
                        meepColorHex = meepColor,
                        meepAccessoryRaw = meepAccessory.name,
                        size = 136.dp
                    )
                    Text(
                        text = displayName.ifBlank { "BloxPlayer" },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Meep Companion: ${meepName.ifBlank { "Puff" }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MeepPink
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, VoxelNavyElevated),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("Avatar Identity", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(24) },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Skin / Body Color", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    ColorPickerRow(
                        colors = AvatarPaletteHex,
                        selectedHex = bodyColor,
                        onSelect = { bodyColor = it }
                    )

                    Text("Outfit / Shirt Color", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    ColorPickerRow(
                        colors = ShirtPaletteHex,
                        selectedHex = shirtColor,
                        onSelect = { shirtColor = it }
                    )

                    Text("Hat Style", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvatarHat.entries.forEach { option ->
                            FilterChip(
                                selected = hat == option,
                                onClick = { hat = option },
                                label = { Text(option.label) }
                            )
                        }
                    }

                    Text("Face Expression", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AvatarFace.entries.forEach { option ->
                            FilterChip(
                                selected = face == option,
                                onClick = { face = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = VoxelNavyCard,
                border = BorderStroke(1.dp, MeepPink.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("MeepCity Companion", style = MaterialTheme.typography.titleLarge, color = MeepPink)
                    OutlinedTextField(
                        value = meepName,
                        onValueChange = { meepName = it.take(20) },
                        label = { Text("Meep Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Meep Color", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    ColorPickerRow(
                        colors = listOf("#F472B6", "#38BDF8", "#34D399", "#FBBF24", "#A78BFA", "#FB7185"),
                        selectedHex = meepColor,
                        onSelect = { meepColor = it }
                    )

                    Text("Meep Accessory", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MeepAccessory.entries.forEach { option ->
                            FilterChip(
                                selected = meepAccessory == option,
                                onClick = { meepAccessory = option },
                                label = { Text(option.label) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    onSaveAvatar(
                        displayName,
                        bodyColor,
                        shirtColor,
                        hat,
                        face,
                        meepName,
                        meepColor,
                        meepAccessory
                    )
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = VoxelNavyDeep),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_avatar_button")
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Avatar & Meep", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ColorPickerRow(
    colors: List<String>,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        colors.forEach { hex ->
            val selected = hex.equals(selectedHex, ignoreCase = true)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(hex))
                    .border(
                        width = if (selected) 3.dp else 1.dp,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.2f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(hex) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected color",
                        tint = VoxelNavyDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
