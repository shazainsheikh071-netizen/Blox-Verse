package com.example.ui.screens.games

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AvatarFace
import com.example.data.AvatarHat
import com.example.data.GameRoom
import com.example.data.PlayerRoomState
import com.example.data.parseHexColor
import com.example.ui.components.drawVoxelCharacter
import com.example.ui.theme.Mm2Crimson
import com.example.ui.theme.Mm2InnocentGreen
import com.example.ui.theme.Mm2SheriffBlue
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

private data class Mm2Coin(val id: Int, val x: Float, val y: Float, var collected: Boolean = false)
private data class Mm2Bot(
    val uid: String,
    val name: String,
    val bodyHex: String,
    val shirtHex: String,
    val role: String,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var alive: Boolean = true
)

@Composable
fun Mm2GameArena(
    room: GameRoom,
    currentUid: String,
    onSyncPlayer: (PlayerRoomState) -> Unit,
    onEliminateRemote: (targetUid: String, x: Double, y: Double) -> Unit,
    onPickupGun: () -> Unit,
    onEndRound: (winnerTeam: String, coinsEarned: Long, won: Boolean) -> Unit
) {
    val context = LocalContext.current
    val textMeasurer = rememberTextMeasurer()
    val realPlayers = remember(room.playerStates, room.memberUids) { room.parsedPlayers() }
    val meRemote = realPlayers.firstOrNull { it.uid == currentUid } ?: PlayerRoomState(uid = currentUid)

    // If playing solo or with 1 friend, fill mansion with local NPC bots so MM2 is always full of suspense!
    val hasBots = realPlayers.size < 3
    val bots = remember(room.roundNumber, room.roundSeed, realPlayers.size) {
        mutableStateListOf<Mm2Bot>().apply {
            if (hasBots) {
                val botMurderer = realPlayers.size == 1 // In solo mode, a bot can be Murderer or Sheriff!
                add(
                    Mm2Bot(
                        uid = "bot_1",
                        name = if (botMurderer) "ShadowBot" else "Guest_404",
                        bodyHex = "#FBBF24",
                        shirtHex = "#6366F1",
                        role = if (botMurderer) "MURDERER" else "INNOCENT",
                        x = 0.22f,
                        y = 0.24f,
                        vx = 0.004f,
                        vy = 0.003f
                    )
                )
                add(
                    Mm2Bot(
                        uid = "bot_2",
                        name = "SheriffBot",
                        bodyHex = "#34D399",
                        shirtHex = "#3B82F6",
                        role = if (realPlayers.size == 1) "SHERIFF" else "INNOCENT",
                        x = 0.78f,
                        y = 0.25f,
                        vx = -0.003f,
                        vy = 0.004f
                    )
                )
                add(
                    Mm2Bot(
                        uid = "bot_3",
                        name = "BloxNoob",
                        bodyHex = "#FBBF24",
                        shirtHex = "#10B981",
                        role = "INNOCENT",
                        x = 0.75f,
                        y = 0.78f,
                        vx = -0.004f,
                        vy = -0.002f
                    )
                )
            }
        }
    }

    val coins = remember(room.roundNumber, room.roundSeed) {
        mutableStateListOf<Mm2Coin>().apply {
            val rng = Random(room.roundSeed + room.roundNumber)
            repeat(12) { idx ->
                add(
                    Mm2Coin(
                        id = idx,
                        x = rng.nextFloat() * 0.76f + 0.12f,
                        y = rng.nextFloat() * 0.76f + 0.12f
                    )
                )
            }
        }
    }

    var localX by remember(room.roundNumber) { mutableFloatStateOf(meRemote.x.toFloat()) }
    var localY by remember(room.roundNumber) { mutableFloatStateOf(meRemote.y.toFloat()) }
    var joyDx by remember { mutableFloatStateOf(0f) }
    var joyDy by remember { mutableFloatStateOf(0f) }
    var collectedCoins by remember(room.roundNumber) { mutableIntStateOf(0) }
    var actionCooldownUntil by remember { mutableLongStateOf(0L) }
    var statusBanner by remember(room.roundNumber) { mutableStateOf("Survive & collect mansion coins!") }
    var bulletTracer by remember { mutableStateOf<Pair<Offset, Offset>?>(null) }

    val myRole = when {
        room.murdererUid == currentUid -> "MURDERER"
        room.sheriffUid == currentUid -> "SHERIFF"
        else -> "INNOCENT"
    }
    val amAlive = meRemote.alive

    // Local 30fps simulation + throttled Firestore sync
    LaunchedEffect(room.roundNumber, room.phase) {
        if (room.phase != "PLAYING") return@LaunchedEffect
        var tick = 0
        var lastBotKillAt = System.currentTimeMillis() + 5000L
        while (true) {
            delay(33L)
            tick++
            if (amAlive && (joyDx != 0f || joyDy != 0f)) {
                localX = (localX + joyDx * 0.012f).coerceIn(0.06f, 0.94f)
                localY = (localY + joyDy * 0.012f).coerceIn(0.06f, 0.94f)
            }

            // Collect nearby coins
            if (amAlive) {
                for (i in coins.indices) {
                    val c = coins[i]
                    if (!c.collected && hypot(localX - c.x, localY - c.y) < 0.055f) {
                        coins[i] = c.copy(collected = true)
                        collectedCoins++
                    }
                }
                // Pick up dropped Sheriff gun
                if (room.gunDropped && myRole == "INNOCENT" &&
                    hypot(localX - room.gunX.toFloat(), localY - room.gunY.toFloat()) < 0.065f
                ) {
                    onPickupGun()
                    statusBanner = "You picked up the Sheriff's Gun!"
                }
            }

            // Move local bots smoothly & handle solo-mode bot murderer suspense
            for (i in bots.indices) {
                val b = bots[i]
                if (!b.alive) continue
                var nx = b.x + b.vx
                var ny = b.y + b.vy
                var nvx = b.vx
                var nvy = b.vy
                if (nx < 0.08f || nx > 0.92f) { nvx = -nvx; nx = nx.coerceIn(0.08f, 0.92f) }
                if (ny < 0.08f || ny > 0.92f) { nvy = -nvy; ny = ny.coerceIn(0.08f, 0.92f) }
                if (tick % 45 == 0 && Random.nextBoolean()) {
                    nvx = Random.nextFloat() * 0.008f - 0.004f
                    nvy = Random.nextFloat() * 0.008f - 0.004f
                }
                bots[i] = b.copy(x = nx, y = ny, vx = nvx, vy = nvy)

                // If solo mode & bot is murderer, occasionally eliminate a bot (or player if super close!)
                if (realPlayers.size == 1 && b.role == "MURDERER" && System.currentTimeMillis() > lastBotKillAt) {
                    val targetBotIdx = bots.indexOfFirst { it.alive && it.uid != b.uid && hypot(it.x - nx, it.y - ny) < 0.25f }
                    if (targetBotIdx >= 0) {
                        bots[targetBotIdx] = bots[targetBotIdx].copy(alive = false)
                        statusBanner = "${bots[targetBotIdx].name} was eliminated in the Mansion!"
                        lastBotKillAt = System.currentTimeMillis() + 6000L
                    }
                }
            }

            // Clear bullet tracer
            if (tick % 8 == 0 && bulletTracer != null) {
                bulletTracer = null
            }

            // Sync my position to Firestore every ~400ms
            if (tick % 12 == 0) {
                onSyncPlayer(
                    meRemote.copy(
                        x = localX.toDouble(),
                        y = localY.toDouble(),
                        coinsCollected = collectedCoins.toLong()
                    )
                )
            }
        }
    }

    val roleColor = when (myRole) {
        "MURDERER" -> Mm2Crimson
        "SHERIFF" -> Mm2SheriffBlue
        else -> Mm2InnocentGreen
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Role & Status HUD
        Surface(
            color = roleColor.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, roleColor.copy(alpha = 0.6f)),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (amAlive) "ROLE: $myRole" else "ELIMINATED (SPECTATING)",
                        style = MaterialTheme.typography.titleMedium,
                        color = roleColor
                    )
                    Text(
                        text = statusBanner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(18.dp))
                    Text(
                        text = "$collectedCoins",
                        style = MaterialTheme.typography.labelMedium,
                        color = SunnyGold
                    )
                }
            }
        }

        // Mansion Arena Canvas + Overlay Controls
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Mansion floor
                drawRoundRect(
                    color = Color(0xFF1A152E),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(24f)
                )

                // Checkered ballroom center
                val cols = 8
                val rows = 10
                val cw = w / cols
                val ch = h / rows
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        if ((r + c) % 2 == 0) {
                            drawRect(
                                color = Color(0xFF231D3D),
                                topLeft = Offset(c * cw, r * ch),
                                size = Size(cw, ch)
                            )
                        }
                    }
                }

                // Mansion interior partitions (visual landmarks)
                val wallColor = Color(0xFF4C3A69)
                drawRoundRect(wallColor, Offset(w * 0.25f, h * 0.22f), Size(w * 0.16f, 16f), CornerRadius(6f))
                drawRoundRect(wallColor, Offset(w * 0.60f, h * 0.22f), Size(w * 0.16f, 16f), CornerRadius(6f))
                drawRoundRect(wallColor, Offset(w * 0.25f, h * 0.72f), Size(w * 0.16f, 16f), CornerRadius(6f))
                drawRoundRect(wallColor, Offset(w * 0.60f, h * 0.72f), Size(w * 0.16f, 16f), CornerRadius(6f))
                // Mansion border
                drawRoundRect(
                    color = Mm2Crimson.copy(alpha = 0.45f),
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = CornerRadius(24f),
                    style = Stroke(width = 4f)
                )

                // Coins
                coins.filter { !it.collected }.forEach { coin ->
                    val cx = coin.x * w
                    val cy = coin.y * h
                    drawCircle(SunnyGold.copy(alpha = 0.25f), 18f, Offset(cx, cy))
                    drawCircle(SunnyGold, 10f, Offset(cx, cy))
                }

                // Dropped Sheriff Gun
                if (room.gunDropped) {
                    val gx = room.gunX.toFloat() * w
                    val gy = room.gunY.toFloat() * h
                    drawCircle(Mm2SheriffBlue.copy(alpha = 0.3f), 26f, Offset(gx, gy))
                    drawRoundRect(SunnyGold, Offset(gx - 14f, gy - 6f), Size(28f, 12f), CornerRadius(4f))
                }

                // Bullet tracer
                bulletTracer?.let { (start, end) ->
                    drawLine(
                        color = SunnyGold,
                        start = Offset(start.x * w, start.y * h),
                        end = Offset(end.x * w, end.y * h),
                        strokeWidth = 6f
                    )
                }

                // Draw bots
                val charSize = 72f
                bots.forEach { bot ->
                    val bx = bot.x * w
                    val by = bot.y * h
                    drawVoxelCharacter(
                        topLeft = Offset(bx - charSize / 2f, by - charSize / 2f),
                        canvasSize = Size(charSize, charSize),
                        bodyColor = parseHexColor(bot.bodyHex),
                        shirtColor = parseHexColor(bot.shirtHex),
                        hat = AvatarHat.NONE,
                        face = AvatarFace.HAPPY,
                        alive = bot.alive
                    )
                    drawPlayerTag(textMeasurer, bot.name, Offset(bx, by - charSize * 0.6f), Color.White)
                }

                // Draw remote & local players
                realPlayers.forEach { p ->
                    val px = (if (p.uid == currentUid) localX else p.x.toFloat()) * w
                    val py = (if (p.uid == currentUid) localY else p.y.toFloat()) * h
                    drawVoxelCharacter(
                        topLeft = Offset(px - charSize / 2f, py - charSize / 2f),
                        canvasSize = Size(charSize, charSize),
                        bodyColor = parseHexColor(p.avatarBodyColor),
                        shirtColor = parseHexColor(p.avatarShirtColor),
                        hat = AvatarHat.fromRaw(p.avatarHat),
                        face = AvatarFace.fromRaw(p.avatarFace),
                        alive = p.alive
                    )
                    val tagColor = if (p.uid == currentUid) NeonCyan else Color.White
                    drawPlayerTag(textMeasurer, p.displayName, Offset(px, py - charSize * 0.6f), tagColor)
                }
            }

            // Bottom-Left Joystick
            TouchJoystickPad(
                onDirectionChanged = { dx, dy ->
                    joyDx = dx
                    joyDy = dy
                },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(14.dp)
            )

            // Bottom-Right Role Action Button
            if (amAlive && (myRole == "MURDERER" || myRole == "SHERIFF")) {
                val now = System.currentTimeMillis()
                val ready = now >= actionCooldownUntil
                Button(
                    onClick = {
                        if (!ready) return@Button
                        actionCooldownUntil = System.currentTimeMillis() + 2500L
                        triggerHaptic(context)
                        if (myRole == "MURDERER") {
                            // Find closest alive target (remote player or bot)
                            val remoteTarget = realPlayers
                                .filter { it.uid != currentUid && it.alive }
                                .minByOrNull { hypot(it.x.toFloat() - localX, it.y.toFloat() - localY) }
                            val botIdx = bots.indexOfFirst {
                                it.alive && hypot(it.x - localX, it.y - localY) < 0.20f
                            }
                            if (remoteTarget != null &&
                                hypot(remoteTarget.x.toFloat() - localX, remoteTarget.y.toFloat() - localY) < 0.20f
                            ) {
                                onEliminateRemote(remoteTarget.uid, remoteTarget.x, remoteTarget.y)
                                statusBanner = "Eliminated ${remoteTarget.displayName}!"
                            } else if (botIdx >= 0) {
                                bots[botIdx] = bots[botIdx].copy(alive = false)
                                statusBanner = "Eliminated ${bots[botIdx].name}!"
                                if (bots.none { it.alive && it.uid != "bot_1" } && realPlayers.size == 1) {
                                    onEndRound("MURDERER", (collectedCoins * 10 + 50).toLong(), true)
                                }
                            } else {
                                statusBanner = "Get closer to a player to slash!"
                            }
                        } else if (myRole == "SHERIFF") {
                            // Fire toward closest alive suspect
                            val remoteTarget = realPlayers
                                .filter { it.uid != currentUid && it.alive }
                                .minByOrNull { hypot(it.x.toFloat() - localX, it.y.toFloat() - localY) }
                            val botTargetIdx = bots.indices
                                .filter { bots[it].alive }
                                .minByOrNull { hypot(bots[it].x - localX, bots[it].y - localY) }

                            val remoteDist = remoteTarget?.let {
                                hypot(it.x.toFloat() - localX, it.y.toFloat() - localY)
                            } ?: 999f
                            val botDist = botTargetIdx?.let {
                                hypot(bots[it].x - localX, bots[it].y - localY)
                            } ?: 999f

                            if (remoteTarget != null && remoteDist <= botDist && remoteDist < 0.45f) {
                                bulletTracer = Offset(localX, localY) to Offset(remoteTarget.x.toFloat(), remoteTarget.y.toFloat())
                                onEliminateRemote(remoteTarget.uid, remoteTarget.x, remoteTarget.y)
                                statusBanner = "Shot ${remoteTarget.displayName}!"
                            } else if (botTargetIdx != null && botDist < 0.45f) {
                                val target = bots[botTargetIdx]
                                bulletTracer = Offset(localX, localY) to Offset(target.x, target.y)
                                bots[botTargetIdx] = target.copy(alive = false)
                                if (target.role == "MURDERER") {
                                    statusBanner = "Direct hit on the Murderer!"
                                    onEndRound("INNOCENTS", (collectedCoins * 10 + 60).toLong(), true)
                                } else {
                                    statusBanner = "Oops! ${target.name} was Innocent!"
                                }
                            } else {
                                statusBanner = "No suspect in revolver range!"
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (myRole == "MURDERER") Mm2Crimson else Mm2SheriffBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                        .height(56.dp)
                ) {
                    Icon(
                        imageVector = if (myRole == "MURDERER") Icons.Filled.Gavel else Icons.Filled.LocalPolice,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (myRole == "MURDERER") "Slash" else "Shoot",
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (amAlive) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VoxelNavyCard.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, SunnyGold.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = SunnyGold, modifier = Modifier.size(18.dp))
                        Text("Collect Coins & Dodge!", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPlayerTag(
    measurer: TextMeasurer,
    name: String,
    topCenter: Offset,
    color: Color
) {
    val result = measurer.measure(
        text = name.take(12),
        style = TextStyle(color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    )
    drawText(
        textLayoutResult = result,
        topLeft = Offset(topCenter.x - result.size.width / 2f, (topCenter.y - result.size.height).coerceAtLeast(4f))
    )
}

@Suppress("DEPRECATION")
private fun triggerHaptic(context: Context) {
    try {
        val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(45, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(45)
        }
    } catch (_: Exception) {
    }
}
