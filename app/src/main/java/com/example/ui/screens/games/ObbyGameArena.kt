package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AvatarFace
import com.example.data.AvatarHat
import com.example.data.GameRoom
import com.example.data.PlayerRoomState
import com.example.data.parseHexColor
import com.example.ui.components.drawVoxelCharacter
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.ObbyOrange
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import kotlinx.coroutines.delay

private data class ObbyPlatform(
    val x: Float,
    val y: Float,
    val w: Float,
    val color: Color,
    val isBounce: Boolean = false,
    val isCheckpoint: Boolean = false,
    val isGoal: Boolean = false
)

@Composable
fun ObbyGameArena(
    room: GameRoom,
    currentUid: String,
    onSyncPlayer: (PlayerRoomState) -> Unit,
    onEndRound: (winnerTeam: String, coinsEarned: Long, won: Boolean) -> Unit
) {
    val players = remember(room.playerStates, room.memberUids) { room.parsedPlayers() }
    val meRemote = players.firstOrNull { it.uid == currentUid } ?: PlayerRoomState(uid = currentUid)

    // World coordinates: x from 0.0 to 5.0 (5 screens wide), y from 0.0 (top) to 1.0 (lava floor)
    val platforms = remember {
        listOf(
            ObbyPlatform(0.05f, 0.78f, 0.35f, Color(0xFF38BDF8), isCheckpoint = true),
            ObbyPlatform(0.46f, 0.68f, 0.22f, Color(0xFFF472B6), isBounce = true),
            ObbyPlatform(0.74f, 0.52f, 0.26f, Color(0xFF34D399)),
            ObbyPlatform(1.08f, 0.62f, 0.24f, Color(0xFFFBBF24), isCheckpoint = true),
            ObbyPlatform(1.40f, 0.54f, 0.20f, Color(0xFFA78BFA)),
            ObbyPlatform(1.68f, 0.46f, 0.20f, Color(0xFFF472B6), isBounce = true),
            ObbyPlatform(1.98f, 0.34f, 0.24f, Color(0xFF38BDF8)),
            ObbyPlatform(2.30f, 0.58f, 0.28f, Color(0xFFFBBF24), isCheckpoint = true),
            ObbyPlatform(2.66f, 0.50f, 0.20f, Color(0xFF34D399)),
            ObbyPlatform(2.94f, 0.42f, 0.20f, Color(0xFFF472B6), isBounce = true),
            ObbyPlatform(3.26f, 0.30f, 0.24f, Color(0xFFA78BFA)),
            ObbyPlatform(3.58f, 0.48f, 0.28f, Color(0xFF38BDF8), isCheckpoint = true),
            ObbyPlatform(3.94f, 0.40f, 0.20f, Color(0xFFF472B6), isBounce = true),
            ObbyPlatform(4.24f, 0.28f, 0.22f, Color(0xFF34D399)),
            ObbyPlatform(4.52f, 0.36f, 0.36f, SunnyGold, isGoal = true)
        )
    }

    var playerX by remember(room.roundNumber) { mutableFloatStateOf(0.18f) }
    var playerY by remember(room.roundNumber) { mutableFloatStateOf(0.65f) }
    var vy by remember(room.roundNumber) { mutableFloatStateOf(0f) }
    var moveDir by remember { mutableIntStateOf(0) } // -1 left, 0 idle, 1 right
    var jumpsLeft by remember { mutableIntStateOf(2) }
    var checkpointX by remember(room.roundNumber) { mutableFloatStateOf(0.18f) }
    var checkpointY by remember(room.roundNumber) { mutableFloatStateOf(0.65f) }
    var statusText by remember(room.roundNumber) { mutableStateOf("Reach the Gold Summit! Double-jump enabled.") }
    var finished by remember(room.roundNumber) { mutableStateOf(false) }

    val progressPct = ((playerX / 4.65f) * 100f).toInt().coerceIn(0, 100)

    LaunchedEffect(room.roundNumber, room.phase) {
        if (room.phase != "PLAYING") return@LaunchedEffect
        var tick = 0
        while (!finished) {
            delay(25L)
            tick++
            val prevY = playerY
            playerX = (playerX + moveDir * 0.022f).coerceIn(0.05f, 4.85f)
            vy += 0.0024f // gravity
            playerY += vy

            // Platform landing check
            val charFootOffset = 0.08f
            val prevFoot = prevY + charFootOffset
            val currFoot = playerY + charFootOffset
            if (vy >= 0f) {
                for (plat in platforms) {
                    if (playerX in (plat.x - 0.04f)..(plat.x + plat.w + 0.04f) &&
                        prevFoot <= plat.y + 0.02f && currFoot >= plat.y
                    ) {
                        playerY = plat.y - charFootOffset
                        vy = if (plat.isBounce) -0.052f else 0f
                        jumpsLeft = 2
                        if (plat.isCheckpoint) {
                            checkpointX = plat.x + plat.w / 2f
                            checkpointY = plat.y - charFootOffset - 0.02f
                            statusText = "Checkpoint saved!"
                        }
                        if (plat.isGoal && !finished) {
                            finished = true
                            onSyncPlayer(meRemote.copy(obbyProgress = 100L))
                            onEndRound(meRemote.displayName, 80L, true)
                        }
                        break
                    }
                }
            }

            // Lava fall respawn
            if (playerY > 0.92f) {
                playerX = checkpointX
                playerY = checkpointY
                vy = 0f
                jumpsLeft = 2
                statusText = "Ouch! Respawned at last checkpoint."
            }

            if (tick % 16 == 0) {
                onSyncPlayer(meRemote.copy(obbyProgress = progressPct.toLong()))
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Race Progress Header
        Surface(
            color = VoxelNavyCard,
            border = BorderStroke(1.dp, ObbyOrange.copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(statusText, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(16.dp))
                        Text("$progressPct%", style = MaterialTheme.typography.labelMedium, color = SunnyGold)
                    }
                }
                LinearProgressIndicator(
                    progress = { progressPct / 100f },
                    color = ObbyOrange,
                    trackColor = VoxelNavyDeep,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                )
                // Show friends' progress pills
                if (players.size > 1) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        players.take(4).forEach { p ->
                            val pct = if (p.uid == currentUid) progressPct else p.obbyProgress.toInt()
                            Text(
                                text = "${p.displayName.take(8)}: $pct%",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.uid == currentUid) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Obby Course Canvas
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            val cameraX = (playerX - 0.35f).coerceIn(0f, 3.85f)

            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Sky backdrop
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0EA5E9), Color(0xFF38BDF8), Color(0xFFBAE6FD))
                    ),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(24f)
                )

                // Clouds
                drawOval(Color.White.copy(alpha = 0.55f), Offset(w * 0.15f, h * 0.14f), Size(140f, 52f))
                drawOval(Color.White.copy(alpha = 0.45f), Offset(w * 0.65f, h * 0.22f), Size(160f, 58f))

                // Platforms relative to cameraX
                platforms.forEach { plat ->
                    val sx = (plat.x - cameraX) * w
                    val sw = plat.w * w
                    if (sx + sw >= -20f && sx <= w + 20f) {
                        val py = plat.y * h
                        drawRoundRect(
                            color = plat.color,
                            topLeft = Offset(sx, py),
                            size = Size(sw, 26f),
                            cornerRadius = CornerRadius(10f)
                        )
                        if (plat.isCheckpoint || plat.isGoal) {
                            drawRect(
                                Color.White,
                                Offset(sx + sw / 2f - 3f, py - 38f),
                                Size(6f, 38f)
                            )
                            drawRect(
                                if (plat.isGoal) SunnyGold else MintEmerald,
                                Offset(sx + sw / 2f + 3f, py - 38f),
                                Size(24f, 16f)
                            )
                        }
                    }
                }

                // Lava Floor
                drawRoundRect(
                    color = Color(0xFFEF4444),
                    topLeft = Offset(0f, h * 0.90f),
                    size = Size(w, h * 0.10f),
                    cornerRadius = CornerRadius(12f)
                )

                // Player Character
                val px = (playerX - cameraX) * w
                val py = playerY * h
                val charSize = 72f
                drawVoxelCharacter(
                    topLeft = Offset(px - charSize / 2f, py - charSize * 0.25f),
                    canvasSize = Size(charSize, charSize),
                    bodyColor = parseHexColor(meRemote.avatarBodyColor),
                    shirtColor = parseHexColor(meRemote.avatarShirtColor),
                    hat = AvatarHat.fromRaw(meRemote.avatarHat),
                    face = AvatarFace.fromRaw(meRemote.avatarFace),
                    alive = true
                )
            }
        }

        // Arcade Movement + Jump Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                HoldButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Move Left",
                    onHoldChange = { held -> moveDir = if (held) -1 else if (moveDir == -1) 0 else moveDir }
                )
                HoldButton(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Move Right",
                    onHoldChange = { held -> moveDir = if (held) 1 else if (moveDir == 1) 0 else moveDir }
                )
            }

            Button(
                onClick = {
                    if (jumpsLeft > 0) {
                        vy = -0.042f
                        jumpsLeft--
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ObbyOrange, contentColor = Color.White),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .height(58.dp)
                    .width(136.dp)
            ) {
                Icon(Icons.Filled.ArrowUpward, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("JUMP", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun HoldButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onHoldChange: (Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = VoxelNavyCard,
        border = BorderStroke(1.5.dp, NeonCyan.copy(alpha = 0.55f)),
        modifier = Modifier
            .size(64.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onHoldChange(true)
                        tryAwaitRelease()
                        onHoldChange(false)
                    }
                )
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = NeonCyan, modifier = Modifier.size(30.dp))
        }
    }
}
