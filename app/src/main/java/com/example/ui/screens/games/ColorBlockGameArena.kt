package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AvatarFace
import com.example.data.AvatarHat
import com.example.data.GameRoom
import com.example.data.PlayerRoomState
import com.example.data.parseHexColor
import com.example.ui.components.drawVoxelCharacter
import com.example.ui.theme.ColorBlockViolet
import com.example.ui.theme.ElectricCoral
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyDeep
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class TileColor(val label: String, val color: Color) {
    CYAN("CYAN", Color(0xFF00E5FF)),
    CORAL("CORAL", Color(0xFFFF477E)),
    LIME("LIME", Color(0xFF34D399)),
    GOLD("GOLD", Color(0xFFFFD166)),
    VIOLET("VIOLET", Color(0xFFA78BFA));

    companion object {
        fun fromName(name: String): TileColor = entries.firstOrNull { it.name == name } ?: CYAN
    }
}

@Composable
fun ColorBlockGameArena(
    room: GameRoom,
    currentUid: String,
    onSyncPlayer: (PlayerRoomState) -> Unit,
    onAdvanceWave: (targetColor: String, nextSeed: Long) -> Unit,
    onEndRound: (winnerTeam: String, coinsEarned: Long, won: Boolean) -> Unit
) {
    val players = remember(room.playerStates, room.memberUids) { room.parsedPlayers() }
    val meRemote = players.firstOrNull { it.uid == currentUid } ?: PlayerRoomState(uid = currentUid)
    val isHost = room.hostUid == currentUid

    var localX by remember(room.roundNumber) { mutableFloatStateOf(0.5f) }
    var localY by remember(room.roundNumber) { mutableFloatStateOf(0.5f) }
    var joyDx by remember { mutableFloatStateOf(0f) }
    var joyDy by remember { mutableFloatStateOf(0f) }
    var waveNumber by remember(room.roundNumber) { mutableIntStateOf(1) }
    var secondsLeft by remember(room.roundNumber) { mutableFloatStateOf(4.0f) }
    var tilesDropped by remember(room.roundNumber) { mutableStateOf(false) }
    var amAlive by remember(room.roundNumber) { mutableStateOf(true) }

    val gridSize = 5
    val gridColors = remember(room.roundSeed, waveNumber) {
        val rng = Random(room.roundSeed + waveNumber * 97L)
        List(gridSize * gridSize) {
            TileColor.entries[rng.nextInt(TileColor.entries.size)]
        }
    }
    val targetTile = remember(room.targetColor) { TileColor.fromName(room.targetColor) }

    // Movement + Survival Loop
    LaunchedEffect(room.roundNumber, room.phase) {
        if (room.phase != "PLAYING") return@LaunchedEffect
        var tick = 0
        while (amAlive && waveNumber <= 5) {
            delay(33L)
            tick++
            if (joyDx != 0f || joyDy != 0f) {
                localX = (localX + joyDx * 0.014f).coerceIn(0.05f, 0.95f)
                localY = (localY + joyDy * 0.014f).coerceIn(0.05f, 0.95f)
            }
            if (tick % 12 == 0) {
                onSyncPlayer(meRemote.copy(x = localX.toDouble(), y = localY.toDouble(), alive = amAlive))
            }
        }
    }

    // Wave Countdown Loop
    LaunchedEffect(room.roundNumber, room.phase) {
        if (room.phase != "PLAYING") return@LaunchedEffect
        for (wave in 1..5) {
            waveNumber = wave
            tilesDropped = false
            val duration = (4.0f - (wave - 1) * 0.45f).coerceAtLeast(2.0f)
            var t = duration
            while (t > 0f) {
                secondsLeft = t
                delay(100L)
                t -= 0.1f
            }
            secondsLeft = 0f
            tilesDropped = true

            // Check tile under local player
            val col = (localX * gridSize).toInt().coerceIn(0, gridSize - 1)
            val row = (localY * gridSize).toInt().coerceIn(0, gridSize - 1)
            val standingOn = gridColors[row * gridSize + col]
            if (standingOn != targetTile) {
                amAlive = false
                onSyncPlayer(meRemote.copy(x = localX.toDouble(), y = localY.toDouble(), alive = false))
                onEndRound("FELL INTO SPACE (Wave $wave)", (wave * 10L), false)
                return@LaunchedEffect
            }

            delay(1600L)
            if (wave < 5 && isHost) {
                val nextColor = TileColor.entries.random().name
                onAdvanceWave(nextColor, Random.nextInt(1, 99999).toLong())
            }
        }
        if (amAlive) {
            onEndRound("${meRemote.displayName} SURVIVED!", 75L, true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = targetTile.color.copy(alpha = 0.22f),
            border = BorderStroke(2.dp, targetTile.color),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (tilesDropped) "DROP! SAFE TILE: ${targetTile.label}" else "STAND ON ${targetTile.label}!",
                        style = MaterialTheme.typography.titleLarge,
                        color = targetTile.color,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Wave $waveNumber of 5",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VoxelNavyDeep
                ) {
                    Text(
                        text = "${"%.1f".format(secondsLeft)}s",
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (secondsLeft < 1.3f) ElectricCoral else SunnyGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Cosmic starfield
                drawRoundRect(Color(0xFF070B19), Offset.Zero, size, CornerRadius(24f))
                val rng = Random(42)
                repeat(35) {
                    drawCircle(
                        Color.White.copy(alpha = 0.4f),
                        rng.nextFloat() * 3f + 1f,
                        Offset(rng.nextFloat() * w, rng.nextFloat() * h)
                    )
                }

                // 5x5 Color Block Grid
                val cellW = w / gridSize
                val cellH = h / gridSize
                for (r in 0 until gridSize) {
                    for (c in 0 until gridSize) {
                        val tile = gridColors[r * gridSize + c]
                        val visible = !tilesDropped || tile == targetTile
                        if (visible) {
                            drawRoundRect(
                                color = tile.color.copy(alpha = if (tilesDropped) 1f else 0.88f),
                                topLeft = Offset(c * cellW + 5f, r * cellH + 5f),
                                size = Size(cellW - 10f, cellH - 10f),
                                cornerRadius = CornerRadius(14f)
                            )
                        }
                    }
                }

                // Players
                val charSize = 72f
                players.forEach { p ->
                    val px = (if (p.uid == currentUid) localX else p.x.toFloat()) * w
                    val py = (if (p.uid == currentUid) localY else p.y.toFloat()) * h
                    drawVoxelCharacter(
                        topLeft = Offset(px - charSize / 2f, py - charSize / 2f),
                        canvasSize = Size(charSize, charSize),
                        bodyColor = parseHexColor(p.avatarBodyColor),
                        shirtColor = parseHexColor(p.avatarShirtColor),
                        hat = AvatarHat.fromRaw(p.avatarHat),
                        face = AvatarFace.fromRaw(p.avatarFace),
                        alive = if (p.uid == currentUid) amAlive else p.alive
                    )
                }
            }

            TouchJoystickPad(
                onDirectionChanged = { dx, dy ->
                    joyDx = dx
                    joyDy = dy
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            )
        }
    }
}
