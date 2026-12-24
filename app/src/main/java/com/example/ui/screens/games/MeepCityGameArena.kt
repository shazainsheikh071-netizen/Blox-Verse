package com.example.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Phishing
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarFace
import com.example.data.AvatarHat
import com.example.data.GameRoom
import com.example.data.MeepAccessory
import com.example.data.PlayerRoomState
import com.example.data.parseHexColor
import com.example.ui.components.drawMeepPet
import com.example.ui.components.drawVoxelCharacter
import com.example.ui.theme.MeepPink
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

@Composable
fun MeepCityGameArena(
    room: GameRoom,
    currentUid: String,
    onSyncPlayer: (PlayerRoomState) -> Unit,
    onEarnCoins: (coins: Long) -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val players = remember(room.playerStates, room.memberUids) { room.parsedPlayers() }
    val meRemote = players.firstOrNull { it.uid == currentUid } ?: PlayerRoomState(uid = currentUid)

    var localX by remember { mutableFloatStateOf(meRemote.x.toFloat()) }
    var localY by remember { mutableFloatStateOf(meRemote.y.toFloat()) }
    var joyDx by remember { mutableFloatStateOf(0f) }
    var joyDy by remember { mutableFloatStateOf(0f) }
    var activeEmote by remember { mutableStateOf("") }
    var houseTheme by remember { mutableStateOf(meRemote.houseTheme) }
    var fishNotice by remember { mutableStateOf("Explore MeepCity Plaza, customize your Cottage, or Fish at the Pond!") }
    var fishCaughtCount by remember { mutableIntStateOf(0) }

    val nearPond = hypot(localX - 0.78f, localY - 0.74f) < 0.24f

    LaunchedEffect(Unit) {
        var tick = 0
        while (true) {
            delay(33L)
            tick++
            if (joyDx != 0f || joyDy != 0f) {
                localX = (localX + joyDx * 0.011f).coerceIn(0.06f, 0.94f)
                localY = (localY + joyDy * 0.011f).coerceIn(0.06f, 0.94f)
            }
            if (tick % 14 == 0) {
                onSyncPlayer(
                    meRemote.copy(
                        x = localX.toDouble(),
                        y = localY.toDouble(),
                        emote = activeEmote,
                        houseTheme = houseTheme
                    )
                )
            }
        }
    }

    val cottageColor = when (houseTheme) {
        "NEON" -> Color(0xFF00E5FF)
        "CANDY" -> Color(0xFFF472B6)
        "CASTLE" -> Color(0xFFA78BFA)
        else -> Color(0xFFFBBF24)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Surface(
            color = MeepPink.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, MeepPink.copy(alpha = 0.55f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = fishNotice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "Fish: $fishCaughtCount",
                    style = MaterialTheme.typography.labelMedium,
                    color = SunnyGold
                )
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

                // Sunny grass town plaza
                drawRoundRect(Color(0xFF2D6A4F), Offset.Zero, size, CornerRadius(24f))
                // Stone plaza walkway
                drawRoundRect(
                    Color(0xFFE9D8A6),
                    Offset(w * 0.14f, h * 0.25f),
                    Size(w * 0.72f, h * 0.52f),
                    CornerRadius(42f)
                )

                // Central Meep Fountain
                val fc = Offset(w * 0.50f, h * 0.50f)
                drawCircle(Color(0xFF94D2BD), w * 0.14f, fc)
                drawCircle(Color(0xFF38BDF8), w * 0.10f, fc)
                drawCircle(Color.White.copy(alpha = 0.45f), w * 0.04f, fc)

                // Cozy Cottage (Top-Left)
                drawRoundRect(cottageColor, Offset(w * 0.08f, h * 0.07f), Size(w * 0.26f, h * 0.16f), CornerRadius(18f))
                drawRoundRect(Color(0xFF7C2D12), Offset(w * 0.18f, h * 0.15f), Size(w * 0.06f, h * 0.08f), CornerRadius(6f))
                val houseLabel = textMeasurer.measure(
                    "Cottage ($houseTheme)",
                    TextStyle(color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                )
                drawText(houseLabel, topLeft = Offset(w * 0.09f, h * 0.03f))

                // Starlight Fishing Pond (Bottom-Right)
                drawOval(
                    Color(0xFF0284C7),
                    Offset(w * 0.60f, h * 0.62f),
                    Size(w * 0.34f, h * 0.26f)
                )
                val pondLabel = textMeasurer.measure(
                    "Fishing Pond",
                    TextStyle(color = Color(0xFFBAE6FD), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
                drawText(pondLabel, topLeft = Offset(w * 0.67f, h * 0.72f))

                // Players + their floating Meep companions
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
                        alive = true
                    )
                    // Floating Meep next to player
                    drawMeepPet(
                        center = Offset(px + charSize * 0.48f, py - charSize * 0.1f),
                        radius = 16f,
                        color = parseHexColor(p.meepColor),
                        accessory = MeepAccessory.STAR
                    )
                    val label = if (p.emote.isNotBlank()) "${p.displayName} ${p.emote}" else p.displayName
                    val measured = textMeasurer.measure(
                        label.take(18),
                        TextStyle(
                            color = if (p.uid == currentUid) NeonCyan else Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    drawText(
                        measured,
                        topLeft = Offset(px - measured.size.width / 2f, (py - charSize * 0.62f).coerceAtLeast(4f))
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

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val themes = listOf("SUNNY", "NEON", "CANDY", "CASTLE")
                        val next = themes[(themes.indexOf(houseTheme) + 1) % themes.size]
                        houseTheme = next
                        fishNotice = "Cottage style switched to $next!"
                    },
                    border = BorderStroke(1.dp, SunnyGold),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("House Style", color = SunnyGold)
                }

                Button(
                    onClick = {
                        if (!nearPond) {
                            fishNotice = "Walk near the blue Fishing Pond (bottom-right) to cast!"
                        } else {
                            val catches = listOf(
                                "Golden Koi" to 25L,
                                "Starlight Trout" to 15L,
                                "Rainbow MeepFish" to 40L,
                                "Coral Crab" to 12L
                            )
                            val (fish, coins) = catches[Random.nextInt(catches.size)]
                            fishCaughtCount++
                            fishNotice = "Caught a $fish! +$coins BloxCoins!"
                            onEarnCoins(coins)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (nearPond) MintEmerald else VoxelNavyCard,
                        contentColor = if (nearPond) VoxelNavyDeep else Color.White
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Icon(Icons.Filled.Phishing, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cast Rod", fontWeight = FontWeight.Bold)
                }
            }
        }

        QuickEmoteBar(
            onSendEmote = { emote ->
                activeEmote = emote.substringAfter(" ")
                fishNotice = "Sent emote $emote!"
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}
