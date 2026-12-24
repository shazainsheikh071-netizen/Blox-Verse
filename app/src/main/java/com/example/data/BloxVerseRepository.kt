package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class BloxVerseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun generateCode(prefix: String = ""): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val body = buildString {
            repeat(6 - prefix.length) {
                append(chars[Random.nextInt(chars.length)])
            }
        }
        return (prefix + body).take(6)
    }

    suspend fun ensureUserProfile(defaultDisplayName: String): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userDoc = db.collection("users").document(uid)
        return try {
            val snap = userDoc.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val cleanName = defaultDisplayName.trim().ifBlank { "BloxPlayer" }.take(24).let {
                if (it.length < 2) "${it}01" else it
            }
            val friendCode = generateCode("BX")
            val profilePayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "friendCode" to friendCode,
                "avatarBodyColor" to "#38BDF8",
                "avatarShirtColor" to "#FF477E",
                "avatarHat" to AvatarHat.NONE.name,
                "avatarFace" to AvatarFace.HAPPY.name,
                "meepName" to "Puff",
                "meepColor" to "#F472B6",
                "meepAccessory" to MeepAccessory.NONE.name,
                "coins" to 150L,
                "wins" to 0L,
                "gamesPlayed" to 0L,
                "statusText" to "Ready to play",
                "activeRoomId" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val codePayload = mapOf(
                "userId" to uid,
                "displayName" to cleanName,
                "friendCode" to friendCode,
                "avatarBodyColor" to "#38BDF8",
                "avatarShirtColor" to "#FF477E",
                "avatarHat" to AvatarHat.NONE.name,
                "meepName" to "Puff",
                "meepColor" to "#F472B6",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(userDoc, profilePayload)
            batch.set(db.collection("friend_codes").document(friendCode), codePayload)
            batch.commit().await()

            val created = userDoc.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(id = uid, userId = uid, displayName = cleanName, friendCode = friendCode)
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userDoc.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile observation" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateAvatarAndMeep(
        profile: UserProfile,
        displayName: String,
        bodyColor: String,
        shirtColor: String,
        hat: AvatarHat,
        face: AvatarFace,
        meepName: String,
        meepColor: String,
        meepAccessory: MeepAccessory
    ): Result<Unit> {
        val cleanName = displayName.trim().take(24)
        val cleanMeep = meepName.trim().take(20)
        if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Name must be at least 2 characters"))
        if (cleanMeep.isEmpty()) return Result.failure(IllegalArgumentException("Meep name cannot be empty"))

        var path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            check(uid == profile.userId)
            val userRef = db.collection("users").document(uid)
            val codeRef = db.collection("friend_codes").document(profile.friendCode)
            path = userRef.path

            val batch = db.batch()
            batch.update(
                userRef,
                mapOf(
                    "displayName" to cleanName,
                    "avatarBodyColor" to bodyColor,
                    "avatarShirtColor" to shirtColor,
                    "avatarHat" to hat.name,
                    "avatarFace" to face.name,
                    "meepName" to cleanMeep,
                    "meepColor" to meepColor,
                    "meepAccessory" to meepAccessory.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                codeRef,
                mapOf(
                    "displayName" to cleanName,
                    "avatarBodyColor" to bodyColor,
                    "avatarShirtColor" to shirtColor,
                    "avatarHat" to hat.name,
                    "meepName" to cleanMeep,
                    "meepColor" to meepColor,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rewardPlayerStats(coinsDelta: Long, won: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val updates = mutableMapOf<String, Any>(
                "coins" to FieldValue.increment(coinsDelta.coerceAtLeast(0L)),
                "gamesPlayed" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (won) {
                updates["wins"] = FieldValue.increment(1L)
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeFriends(userId: String): Flow<List<FriendEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/friends"
        emitAll(
            db.collection("users").document(uid).collection("friends")
                .snapshots()
                .map { snap ->
                    snap.toObjects(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addFriendByCode(codeInput: String, myProfile: UserProfile): Result<FriendEntry> {
        val cleanCode = codeInput.trim().uppercase()
        if (!cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Friend code must be 6 letters/numbers (e.g. BX4K9Q)"))
        }
        if (cleanCode == myProfile.friendCode) {
            return Result.failure(IllegalArgumentException("You cannot add your own friend code"))
        }
        var path = "friend_codes/$cleanCode"
        return try {
            val uid = requireUserId()
            val codeSnap = db.collection("friend_codes").document(cleanCode).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("No player found with code $cleanCode"))
            }
            val targetUid = codeSnap.getString("userId") ?: return Result.failure(IllegalStateException("Invalid friend entry"))
            if (targetUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot add yourself"))
            }
            val friendPayload = mapOf(
                "friendUid" to targetUid,
                "displayName" to (codeSnap.getString("displayName") ?: "Player"),
                "friendCode" to cleanCode,
                "avatarBodyColor" to (codeSnap.getString("avatarBodyColor") ?: "#38BDF8"),
                "avatarShirtColor" to (codeSnap.getString("avatarShirtColor") ?: "#FF477E"),
                "avatarHat" to (codeSnap.getString("avatarHat") ?: AvatarHat.NONE.name),
                "meepName" to (codeSnap.getString("meepName") ?: "Puff"),
                "meepColor" to (codeSnap.getString("meepColor") ?: "#F472B6"),
                "createdAt" to FieldValue.serverTimestamp()
            )
            val friendRef = db.collection("users").document(uid).collection("friends").document(targetUid)
            path = friendRef.path
            friendRef.set(friendPayload).await()

            // Also send a friend request notification so the other player can add you back in 1 tap!
            val inviteRef = db.collection("invites").document()
            inviteRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to myProfile.displayName,
                    "toUid" to targetUid,
                    "inviteType" to "FRIEND_REQUEST",
                    "roomId" to "",
                    "roomCode" to "",
                    "gameId" to GameId.MEEPCITY.name,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val entry = friendRef.get().await()
                .toObject(FriendEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: FriendEntry(id = targetUid, friendUid = targetUid, displayName = friendPayload["displayName"] as String, friendCode = cleanCode)
            Result.success(entry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeIncomingInvites(userId: String): Flow<List<Invite>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "invites"
        emitAll(
            db.collection("invites")
                .whereEqualTo("toUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Invite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == "PENDING" }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendRoomInvite(friend: FriendEntry, room: GameRoom, myProfile: UserProfile): Result<Unit> {
        var path = "invites"
        return try {
            val uid = requireUserId()
            val ref = db.collection("invites").document()
            path = ref.path
            ref.set(
                mapOf(
                    "fromUid" to uid,
                    "fromName" to myProfile.displayName,
                    "toUid" to friend.friendUid,
                    "inviteType" to "ROOM_INVITE",
                    "roomId" to room.id,
                    "roomCode" to room.roomCode,
                    "gameId" to room.gameId,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun respondToInvite(invite: Invite, accept: Boolean, myProfile: UserProfile): Result<Unit> {
        val path = "invites/${invite.id}"
        return try {
            val uid = requireUserId()
            db.collection("invites").document(invite.id)
                .update(
                    mapOf(
                        "status" to if (accept) "ACCEPTED" else "DECLINED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()

            if (accept && invite.inviteType == "FRIEND_REQUEST") {
                val senderSnap = db.collection("users").document(invite.fromUid).get().await()
                val senderProfile = senderSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (senderProfile != null) {
                    db.collection("users").document(uid).collection("friends").document(senderProfile.userId)
                        .set(
                            mapOf(
                                "friendUid" to senderProfile.userId,
                                "displayName" to senderProfile.displayName,
                                "friendCode" to senderProfile.friendCode,
                                "avatarBodyColor" to senderProfile.avatarBodyColor,
                                "avatarShirtColor" to senderProfile.avatarShirtColor,
                                "avatarHat" to senderProfile.avatarHat,
                                "meepName" to senderProfile.meepName,
                                "meepColor" to senderProfile.meepColor,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePublicRooms(): Flow<List<GameRoom>> = flow {
        val uid = requireUserId()
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.roomStatus == "OPEN" }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomId: String): Flow<GameRoom?> = flow {
        val uid = requireUserId()
        require(roomId.isNotBlank())
        val path = "rooms/$roomId"
        emitAll(
            db.collection("rooms").document(roomId)
                .snapshots()
                .map { snap ->
                    snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        profile: UserProfile,
        gameId: GameId,
        titleInput: String,
        visibility: String
    ): Result<GameRoom> {
        val cleanTitle = titleInput.trim().ifBlank { "${profile.displayName}'s ${gameId.title}" }
            .take(40)
            .let { if (it.length < 3) "$it Room" else it }
        val roomRef = db.collection("rooms").document()
        val roomCode = generateCode()
        val codeRef = db.collection("room_codes").document(roomCode)

        return try {
            val uid = requireUserId()
            val myPlayerState = PlayerRoomState.fromProfile(profile).toMap()
            val roomPayload = mapOf(
                "hostUid" to uid,
                "hostName" to profile.displayName,
                "roomCode" to roomCode,
                "gameId" to gameId.name,
                "title" to cleanTitle,
                "visibility" to visibility,
                "roomStatus" to "OPEN",
                "phase" to if (gameId == GameId.MEEPCITY) "PLAYING" else "LOBBY",
                "maxPlayers" to gameId.maxPlayers.toLong(),
                "memberUids" to listOf(uid),
                "roundNumber" to if (gameId == GameId.MEEPCITY) 1L else 0L,
                "winnerTeam" to "",
                "murdererUid" to "",
                "sheriffUid" to "",
                "gunDropped" to false,
                "gunX" to 0.5,
                "gunY" to 0.5,
                "targetColor" to "CYAN",
                "roundSeed" to Random.nextInt(1, 99999).toLong(),
                "playerStates" to mapOf(uid to myPlayerState),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val codePayload = mapOf(
                "roomId" to roomRef.id,
                "hostUid" to uid,
                "gameId" to gameId.name,
                "createdAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(roomRef, roomPayload)
            batch.set(codeRef, codePayload)
            batch.commit().await()

            val created = roomRef.get().await()
                .toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: GameRoom(
                    id = roomRef.id,
                    hostUid = uid,
                    hostName = profile.displayName,
                    roomCode = roomCode,
                    gameId = gameId.name,
                    title = cleanTitle,
                    visibility = visibility,
                    memberUids = listOf(uid),
                    playerStates = mapOf(uid to myPlayerState)
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomById(roomId: String, profile: UserProfile): Result<GameRoom> {
        val roomRef = db.collection("rooms").document(roomId)
        return try {
            val uid = requireUserId()
            val snap = roomRef.get().await()
            val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Room no longer exists"))
            if (room.roomStatus == "CLOSED") {
                return Result.failure(IllegalStateException("This room has already closed"))
            }
            if (uid !in room.memberUids) {
                if (room.memberUids.size >= room.maxPlayers) {
                    return Result.failure(IllegalStateException("This room is full"))
                }
                val newMembers = room.memberUids + uid
                val updatedStates = room.playerStates.toMutableMap()
                updatedStates[uid] = PlayerRoomState.fromProfile(
                    profile,
                    x = Random.nextDouble(0.25, 0.75),
                    y = Random.nextDouble(0.25, 0.75)
                ).toMap()
                roomRef.update(
                    mapOf(
                        "memberUids" to newMembers,
                        "playerStates" to updatedStates,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val joined = roomRef.get().await()
                .toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: room
            Result.success(joined)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(codeInput: String, profile: UserProfile): Result<GameRoom> {
        val cleanCode = codeInput.trim().uppercase()
        if (!cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) {
            return Result.failure(IllegalArgumentException("Room code must be 6 letters/numbers"))
        }
        val codeRef = db.collection("room_codes").document(cleanCode)
        return try {
            requireUserId()
            val codeSnap = codeRef.get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Room code $cleanCode not found"))
            }
            val roomId = codeSnap.getString("roomId")
                ?: return Result.failure(IllegalStateException("Invalid room code record"))
            joinRoomById(roomId, profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, codeRef.path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: GameRoom, uid: String): Result<Unit> {
        val roomRef = db.collection("rooms").document(room.id)
        return try {
            requireUserId()
            val remaining = room.memberUids.filter { it != uid }
            if (remaining.isEmpty()) {
                if (room.hostUid == uid) {
                    roomRef.update(
                        mapOf(
                            "roomStatus" to "CLOSED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(Unit)
            }
            val nextHost = if (room.hostUid == uid) remaining.first() else room.hostUid
            val nextStates = room.playerStates.toMutableMap().apply { remove(uid) }
            roomRef.update(
                mapOf(
                    "memberUids" to remaining,
                    "playerStates" to nextStates,
                    "hostUid" to nextHost,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncPlayerState(roomId: String, state: PlayerRoomState): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "playerStates.${state.uid}" to state.toMap(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun startRound(room: GameRoom): Result<Unit> {
        val roomRef = db.collection("rooms").document(room.id)
        return try {
            requireUserId()
            val members = room.memberUids.shuffled()
            val murdererUid = if (room.gameType() == GameId.MM2 && members.isNotEmpty()) members.first() else ""
            val sheriffUid = if (room.gameType() == GameId.MM2 && members.size >= 2) members[1] else ""
            val resetStates = room.playerStates.mapValues { (uid, raw) ->
                val base = PlayerRoomState.fromRawMap(uid, raw)
                base.copy(
                    x = Random.nextDouble(0.2, 0.8),
                    y = Random.nextDouble(0.2, 0.8),
                    alive = true,
                    coinsCollected = 0L,
                    obbyProgress = 0L,
                    emote = ""
                ).toMap()
            }
            roomRef.update(
                mapOf(
                    "phase" to "PLAYING",
                    "roundNumber" to (room.roundNumber + 1L),
                    "winnerTeam" to "",
                    "murdererUid" to murdererUid,
                    "sheriffUid" to sheriffUid,
                    "gunDropped" to false,
                    "gunX" to 0.5,
                    "gunY" to 0.5,
                    "targetColor" to listOf("CYAN", "CORAL", "LIME", "GOLD", "VIOLET").random(),
                    "roundSeed" to Random.nextInt(1, 99999).toLong(),
                    "playerStates" to resetStates,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun eliminatePlayerInMm2(
        room: GameRoom,
        targetUid: String,
        targetX: Double,
        targetY: Double
    ): Result<Unit> {
        val roomRef = db.collection("rooms").document(room.id)
        return try {
            requireUserId()
            val targetRaw = room.playerStates[targetUid] ?: return Result.success(Unit)
            val updatedTarget = PlayerRoomState.fromRawMap(targetUid, targetRaw).copy(alive = false).toMap()
            val updates = mutableMapOf<String, Any>(
                "playerStates.$targetUid" to updatedTarget,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (targetUid == room.sheriffUid) {
                updates["gunDropped"] = true
                updates["gunX"] = targetX.coerceIn(0.1, 0.9)
                updates["gunY"] = targetY.coerceIn(0.1, 0.9)
            }
            if (targetUid == room.murdererUid) {
                updates["phase"] = "ROUND_OVER"
                updates["winnerTeam"] = "INNOCENTS"
            } else {
                val aliveNonMurderers = room.parsedPlayers().count {
                    it.uid != targetUid && it.uid != room.murdererUid && it.alive
                }
                if (aliveNonMurderers == 0 && room.memberUids.size >= 2) {
                    updates["phase"] = "ROUND_OVER"
                    updates["winnerTeam"] = "MURDERER"
                }
            }
            roomRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun pickupGunInMm2(roomId: String, uid: String): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "sheriffUid" to uid,
                    "gunDropped" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateColorBlockRound(roomId: String, targetColor: String, nextSeed: Long): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "targetColor" to targetColor,
                    "roundSeed" to nextSeed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    suspend fun endRound(roomId: String, winnerTeam: String): Result<Unit> {
        val roomRef = db.collection("rooms").document(roomId)
        return try {
            requireUserId()
            roomRef.update(
                mapOf(
                    "phase" to "ROUND_OVER",
                    "winnerTeam" to winnerTeam.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, roomRef.path)
            Result.failure(e)
        }
    }

    fun observeRoomMessages(room: GameRoom, currentUid: String): Flow<List<RoomMessage>> = flow {
        val uid = requireUserId()
        val path = "rooms/${room.id}/messages"
        val baseCollection = db.collection("rooms").document(room.id).collection("messages")
        val query = if (room.visibility == "PUBLIC") {
            baseCollection.whereEqualTo("roomVisibility", "PUBLIC")
        } else {
            baseCollection.whereArrayContains("memberUids", currentUid)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(RoomMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .takeLast(40)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendRoomMessage(
        room: GameRoom,
        profile: UserProfile,
        text: String,
        emote: String = ""
    ): Result<Unit> {
        val cleanText = text.trim().take(160)
        val cleanEmote = emote.trim().take(24)
        if (cleanText.isEmpty() && cleanEmote.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty"))
        }
        val msgRef = db.collection("rooms").document(room.id).collection("messages").document()
        return try {
            val uid = requireUserId()
            val members = if (uid in room.memberUids) room.memberUids else (room.memberUids + uid)
            msgRef.set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to profile.displayName,
                    "text" to cleanText,
                    "emote" to cleanEmote,
                    "roomVisibility" to room.visibility,
                    "memberUids" to members.take(12),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }
}
