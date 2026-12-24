package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.ColorBlockViolet
import com.example.ui.theme.MeepPink
import com.example.ui.theme.Mm2Crimson
import com.example.ui.theme.ObbyOrange
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class GameId(
    val title: String,
    val subtitle: String,
    val tag: String,
    val maxPlayers: Int,
    @DrawableRes val bannerRes: Int,
    val accentColor: Color
) {
    MM2(
        title = "Murder Mystery 2",
        subtitle = "Uncover the Murderer, protect the Sheriff, and collect mansion coins.",
        tag = "MYSTERY",
        maxPlayers = 10,
        bannerRes = R.drawable.img_mm2_banner,
        accentColor = Mm2Crimson
    ),
    MEEPCITY(
        title = "MeepCity Hangout",
        subtitle = "Adopt your Meep, fish at the plaza pond, customize your home, and chat.",
        tag = "SOCIAL",
        maxPlayers = 12,
        bannerRes = R.drawable.img_meepcity_banner,
        accentColor = MeepPink
    ),
    OBBY(
        title = "Sky Obby Tower",
        subtitle = "Jump over lava hazards, hit checkpoints, and race friends to the summit.",
        tag = "PARKOUR",
        maxPlayers = 8,
        bannerRes = R.drawable.img_obby_banner,
        accentColor = ObbyOrange
    ),
    COLOR_BLOCK(
        title = "Color Block Party",
        subtitle = "Sprint to the matching neon tile before the arena drops into space!",
        tag = "SURVIVAL",
        maxPlayers = 12,
        bannerRes = R.drawable.img_colorblock_banner,
        accentColor = ColorBlockViolet
    );

    companion object {
        fun fromRaw(raw: String?): GameId =
            entries.firstOrNull { it.name == raw } ?: MM2
    }
}

enum class AvatarHat(val label: String) {
    NONE("None"),
    CROWN("Gold Crown"),
    CAP("Gamer Cap"),
    WIZARD("Wizard Hat"),
    CAT_EARS("Cat Ears"),
    HEADSET("Pro Headset");

    companion object {
        fun fromRaw(raw: String?): AvatarHat =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AvatarFace(val label: String) {
    HAPPY("Happy"),
    COOL("Cool Shades"),
    WINK("Wink"),
    MYSTERY("Detective");

    companion object {
        fun fromRaw(raw: String?): AvatarFace =
            entries.firstOrNull { it.name == raw } ?: HAPPY
    }
}

enum class MeepAccessory(val label: String) {
    NONE("None"),
    BOW("Ribbon Bow"),
    STAR("Star Halo"),
    HALO("Angel Ring"),
    SHADES("Tiny Shades");

    companion object {
        fun fromRaw(raw: String?): MeepAccessory =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "BloxPlayer",
    val friendCode: String = "BLOX01",
    val avatarBodyColor: String = "#38BDF8",
    val avatarShirtColor: String = "#FF477E",
    val avatarHat: String = AvatarHat.NONE.name,
    val avatarFace: String = AvatarFace.HAPPY.name,
    val meepName: String = "Puff",
    val meepColor: String = "#F472B6",
    val meepAccessory: String = MeepAccessory.NONE.name,
    val coins: Long = 100L,
    val wins: Long = 0L,
    val gamesPlayed: Long = 0L,
    val statusText: String = "Ready to play",
    val activeRoomId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val id: String = "",
    val friendUid: String = "",
    val displayName: String = "",
    val friendCode: String = "",
    val avatarBodyColor: String = "#38BDF8",
    val avatarShirtColor: String = "#FF477E",
    val avatarHat: String = AvatarHat.NONE.name,
    val meepName: String = "Puff",
    val meepColor: String = "#F472B6",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Invite(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromName: String = "",
    val toUid: String = "",
    val inviteType: String = "ROOM_INVITE",
    val roomId: String = "",
    val roomCode: String = "",
    val gameId: String = GameId.MM2.name,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class PlayerRoomState(
    val uid: String = "",
    val displayName: String = "Player",
    val avatarBodyColor: String = "#38BDF8",
    val avatarShirtColor: String = "#FF477E",
    val avatarHat: String = AvatarHat.NONE.name,
    val avatarFace: String = AvatarFace.HAPPY.name,
    val meepName: String = "Puff",
    val meepColor: String = "#F472B6",
    val x: Double = 0.5,
    val y: Double = 0.5,
    val alive: Boolean = true,
    val coinsCollected: Long = 0L,
    val obbyProgress: Long = 0L,
    val emote: String = "",
    val houseTheme: String = "SUNNY"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "displayName" to displayName,
        "avatarBodyColor" to avatarBodyColor,
        "avatarShirtColor" to avatarShirtColor,
        "avatarHat" to avatarHat,
        "avatarFace" to avatarFace,
        "meepName" to meepName,
        "meepColor" to meepColor,
        "x" to x,
        "y" to y,
        "alive" to alive,
        "coinsCollected" to coinsCollected,
        "obbyProgress" to obbyProgress,
        "emote" to emote,
        "houseTheme" to houseTheme
    )

    companion object {
        fun fromProfile(profile: UserProfile, x: Double = 0.5, y: Double = 0.5): PlayerRoomState =
            PlayerRoomState(
                uid = profile.userId,
                displayName = profile.displayName,
                avatarBodyColor = profile.avatarBodyColor,
                avatarShirtColor = profile.avatarShirtColor,
                avatarHat = profile.avatarHat,
                avatarFace = profile.avatarFace,
                meepName = profile.meepName,
                meepColor = profile.meepColor,
                x = x,
                y = y,
                alive = true
            )

        fun fromRawMap(uid: String, raw: Map<String, Any?>): PlayerRoomState =
            PlayerRoomState(
                uid = (raw["uid"] as? String)?.takeIf { it.isNotBlank() } ?: uid,
                displayName = (raw["displayName"] as? String) ?: "Player",
                avatarBodyColor = (raw["avatarBodyColor"] as? String) ?: "#38BDF8",
                avatarShirtColor = (raw["avatarShirtColor"] as? String) ?: "#FF477E",
                avatarHat = (raw["avatarHat"] as? String) ?: AvatarHat.NONE.name,
                avatarFace = (raw["avatarFace"] as? String) ?: AvatarFace.HAPPY.name,
                meepName = (raw["meepName"] as? String) ?: "Puff",
                meepColor = (raw["meepColor"] as? String) ?: "#F472B6",
                x = ((raw["x"] as? Number)?.toDouble() ?: 0.5).coerceIn(0.05, 0.95),
                y = ((raw["y"] as? Number)?.toDouble() ?: 0.5).coerceIn(0.05, 0.95),
                alive = (raw["alive"] as? Boolean) ?: true,
                coinsCollected = (raw["coinsCollected"] as? Number)?.toLong() ?: 0L,
                obbyProgress = (raw["obbyProgress"] as? Number)?.toLong() ?: 0L,
                emote = (raw["emote"] as? String) ?: "",
                houseTheme = (raw["houseTheme"] as? String) ?: "SUNNY"
            )
    }
}

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val hostName: String = "",
    val roomCode: String = "",
    val gameId: String = GameId.MM2.name,
    val title: String = "",
    val visibility: String = "PUBLIC",
    val roomStatus: String = "OPEN",
    val phase: String = "LOBBY",
    val maxPlayers: Long = 10L,
    val memberUids: List<String> = emptyList(),
    val roundNumber: Long = 0L,
    val winnerTeam: String = "",
    val murdererUid: String = "",
    val sheriffUid: String = "",
    val gunDropped: Boolean = false,
    val gunX: Double = 0.5,
    val gunY: Double = 0.5,
    val targetColor: String = "CYAN",
    val roundSeed: Long = 1L,
    val playerStates: Map<String, Map<String, Any>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun gameType(): GameId = GameId.fromRaw(gameId)

    fun parsedPlayers(): List<PlayerRoomState> =
        memberUids.mapNotNull { uid ->
            val raw = playerStates[uid]
            if (raw != null) PlayerRoomState.fromRawMap(uid, raw) else null
        }
}

@Keep
@IgnoreExtraProperties
data class RoomMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val text: String = "",
    val emote: String = "",
    val roomVisibility: String = "PUBLIC",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

val AvatarPaletteHex = listOf(
    "#38BDF8", // Sky
    "#FBBF24", // Classic Yellow
    "#34D399", // Mint
    "#F472B6", // Pink
    "#A78BFA", // Violet
    "#FB7185", // Coral
    "#F8FAFC", // Frost
    "#94A3B8"  // Steel
)

val ShirtPaletteHex = listOf(
    "#FF477E",
    "#00E5FF",
    "#FFD166",
    "#10B981",
    "#6366F1",
    "#F97316",
    "#EC4899",
    "#1E293B"
)

fun parseHexColor(hex: String, fallback: Color = Color(0xFF38BDF8)): Color {
    return try {
        val cleaned = hex.removePrefix("#")
        if (cleaned.length == 6) {
            Color(android.graphics.Color.parseColor("#$cleaned"))
        } else fallback
    } catch (_: Exception) {
        fallback
    }
}
