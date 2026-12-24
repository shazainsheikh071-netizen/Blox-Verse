package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AvatarFace
import com.example.data.AvatarHat
import com.example.data.BloxVerseRepository
import com.example.data.FriendEntry
import com.example.data.GameId
import com.example.data.GameRoom
import com.example.data.Invite
import com.example.data.MeepAccessory
import com.example.data.PlayerRoomState
import com.example.data.RoomMessage
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BloxVerseViewModel(
    private val repository: BloxVerseRepository,
    val currentUserId: String,
    defaultDisplayName: String
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _activeRoomId = MutableStateFlow<String?>(null)
    val activeRoomId: StateFlow<String?> = _activeRoomId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(defaultDisplayName)
            res.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to initialize player profile"
            }
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val friendsState: StateFlow<UiState<List<FriendEntry>>> = repository.observeFriends(currentUserId)
        .map<List<FriendEntry>, UiState<List<FriendEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing friends", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load friends"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val invitesState: StateFlow<UiState<List<Invite>>> = repository.observeIncomingInvites(currentUserId)
        .map<List<Invite>, UiState<List<Invite>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing invites", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load invites"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> = repository.observePublicRooms()
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing public rooms", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load rooms"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeRoomState: StateFlow<UiState<GameRoom?>> = _activeRoomId
        .flatMapLatest { roomId ->
            if (roomId.isNullOrBlank()) {
                flowOf(UiState.Success(null))
            } else {
                repository.observeRoom(roomId)
                    .map<GameRoom?, UiState<GameRoom?>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing room $roomId", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load room"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(null)
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val roomMessages: StateFlow<List<RoomMessage>> = activeRoomState
        .flatMapLatest { state ->
            val room = (state as? UiState.Success)?.data
            if (room == null) {
                flowOf(emptyList())
            } else {
                repository.observeRoomMessages(room, currentUserId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing room chat", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    private fun currentProfileOrToast(): UserProfile? {
        val profile = (profileState.value as? UiState.Success)?.data
        if (profile == null) {
            _toastMessage.value = "Player profile still loading..."
        }
        return profile
    }

    fun saveAvatarAndMeep(
        displayName: String,
        bodyColor: String,
        shirtColor: String,
        hat: AvatarHat,
        face: AvatarFace,
        meepName: String,
        meepColor: String,
        meepAccessory: MeepAccessory
    ) {
        val profile = currentProfileOrToast() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateAvatarAndMeep(
                profile = profile,
                displayName = displayName,
                bodyColor = bodyColor,
                shirtColor = shirtColor,
                hat = hat,
                face = face,
                meepName = meepName,
                meepColor = meepColor,
                meepAccessory = meepAccessory
            )
            _isBusy.value = false
            res.onSuccess { _toastMessage.value = "Avatar & Meep saved!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to save avatar" }
        }
    }

    fun addFriendByCode(code: String) {
        val profile = currentProfileOrToast() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addFriendByCode(code, profile)
            _isBusy.value = false
            res.onSuccess { friend ->
                _toastMessage.value = "Added ${friend.displayName} as a friend!"
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not add friend"
            }
        }
    }

    fun createAndEnterRoom(gameId: GameId, title: String, isPrivate: Boolean) {
        val profile = currentProfileOrToast() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createRoom(
                profile = profile,
                gameId = gameId,
                titleInput = title,
                visibility = if (isPrivate) "PRIVATE" else "PUBLIC"
            )
            _isBusy.value = false
            res.onSuccess { room ->
                _activeRoomId.value = room.id
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Failed to create room"
            }
        }
    }

    fun joinRoomById(roomId: String) {
        val profile = currentProfileOrToast() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinRoomById(roomId, profile)
            _isBusy.value = false
            res.onSuccess { room ->
                _activeRoomId.value = room.id
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Could not join room"
            }
        }
    }

    fun joinRoomByCode(code: String) {
        val profile = currentProfileOrToast() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.joinRoomByCode(code, profile)
            _isBusy.value = false
            res.onSuccess { room ->
                _activeRoomId.value = room.id
            }.onFailure { err ->
                _toastMessage.value = err.localizedMessage ?: "Invalid room code"
            }
        }
    }

    fun leaveActiveRoom() {
        val room = (activeRoomState.value as? UiState.Success)?.data
        _activeRoomId.value = null
        if (room != null) {
            viewModelScope.launch {
                repository.leaveRoom(room, currentUserId)
            }
        }
    }

    fun inviteFriendToActiveRoom(friend: FriendEntry) {
        val profile = currentProfileOrToast() ?: return
        val room = (activeRoomState.value as? UiState.Success)?.data
        if (room == null) {
            _toastMessage.value = "Join or create a game room first to invite friends!"
            return
        }
        viewModelScope.launch {
            val res = repository.sendRoomInvite(friend, room, profile)
            res.onSuccess { _toastMessage.value = "Invited ${friend.displayName} to ${room.title}!" }
                .onFailure { _toastMessage.value = it.localizedMessage ?: "Invite failed" }
        }
    }

    fun respondToInvite(invite: Invite, accept: Boolean) {
        val profile = currentProfileOrToast() ?: return
        viewModelScope.launch {
            val res = repository.respondToInvite(invite, accept, profile)
            res.onSuccess {
                if (accept && invite.inviteType == "ROOM_INVITE" && invite.roomId.isNotBlank()) {
                    joinRoomById(invite.roomId)
                } else if (accept) {
                    _toastMessage.value = "${invite.fromName} added to Friends!"
                }
            }.onFailure {
                _toastMessage.value = it.localizedMessage ?: "Failed to respond to invite"
            }
        }
    }

    fun startRoomRound(room: GameRoom) {
        viewModelScope.launch {
            val res = repository.startRound(room)
            res.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to start round" }
        }
    }

    fun syncPlayerState(roomId: String, state: PlayerRoomState) {
        viewModelScope.launch {
            repository.syncPlayerState(roomId, state)
        }
    }

    fun eliminatePlayerInMm2(room: GameRoom, targetUid: String, targetX: Double, targetY: Double) {
        viewModelScope.launch {
            repository.eliminatePlayerInMm2(room, targetUid, targetX, targetY)
        }
    }

    fun pickupGunInMm2(roomId: String) {
        viewModelScope.launch {
            repository.pickupGunInMm2(roomId, currentUserId)
        }
    }

    fun updateColorBlockRound(roomId: String, targetColor: String, nextSeed: Long) {
        viewModelScope.launch {
            repository.updateColorBlockRound(roomId, targetColor, nextSeed)
        }
    }

    fun endRound(roomId: String, winnerTeam: String, coinsEarned: Long, won: Boolean) {
        viewModelScope.launch {
            repository.endRound(roomId, winnerTeam)
            if (coinsEarned > 0 || won) {
                repository.rewardPlayerStats(coinsEarned, won)
            }
        }
    }

    fun grantSoloCoinsAndStats(coinsEarned: Long, won: Boolean) {
        viewModelScope.launch {
            repository.rewardPlayerStats(coinsEarned, won)
        }
    }

    fun sendChatMessage(room: GameRoom, text: String, emote: String = "") {
        val profile = currentProfileOrToast() ?: return
        viewModelScope.launch {
            val res = repository.sendRoomMessage(room, profile, text, emote)
            res.onFailure { _toastMessage.value = it.localizedMessage ?: "Failed to send message" }
        }
    }

    private companion object {
        const val TAG = "BloxVerseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
