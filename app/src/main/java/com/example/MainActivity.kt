package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOut
import com.example.data.BloxVerseRepository
import com.example.data.UiState
import com.example.ui.screens.AvatarScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.games.RoomHostScreen
import com.example.ui.theme.BloxVerseTheme
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.VoxelNavyCard
import com.example.ui.theme.VoxelNavyDeep
import com.example.ui.viewmodel.BloxVerseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BloxVerseTheme {
                AppNavigation()
            }
        }
    }
}

private enum class MainTab(
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DISCOVER(R.string.nav_discover, Icons.Filled.Explore, Icons.Outlined.Explore),
    FRIENDS(R.string.nav_friends, Icons.Filled.People, Icons.Outlined.People),
    AVATAR(R.string.nav_avatar, Icons.Filled.Face, Icons.Outlined.Face),
    PROFILE(R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            BloxVerseAuthenticatedApp(
                currentUserId = user.uid,
                defaultDisplayName = user.displayName ?: "BloxPlayer"
            )
        }
    }
}

@Composable
fun BloxVerseAuthenticatedApp(
    currentUserId: String,
    defaultDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BloxVerseViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BloxVerseViewModel(
                    repository = BloxVerseRepository(db),
                    currentUserId = currentUserId,
                    defaultDisplayName = defaultDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val friendsState by viewModel.friendsState.collectAsStateWithLifecycle()
    val invitesState by viewModel.invitesState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val activeRoomState by viewModel.activeRoomState.collectAsStateWithLifecycle()
    val roomMessages by viewModel.roomMessages.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val activeRoom = (activeRoomState as? UiState.Success)?.data
    val pendingInviteCount = (invitesState as? UiState.Success)?.data?.size ?: 0
    val friendsList = (friendsState as? UiState.Success)?.data.orEmpty()
    var selectedTab by remember { mutableStateOf(MainTab.DISCOVER) }

    if (activeRoom != null) {
        Box(modifier = Modifier.fillMaxSize()) {
            RoomHostScreen(
                room = activeRoom,
                currentUid = currentUserId,
                friends = friendsList,
                messages = roomMessages,
                onLeaveRoom = { viewModel.leaveActiveRoom() },
                onStartRound = { viewModel.startRoomRound(activeRoom) },
                onSyncPlayer = { state -> viewModel.syncPlayerState(activeRoom.id, state) },
                onEliminateRemote = { targetUid, x, y ->
                    viewModel.eliminatePlayerInMm2(activeRoom, targetUid, x, y)
                },
                onPickupGun = { viewModel.pickupGunInMm2(activeRoom.id) },
                onAdvanceColorBlock = { nextColor, nextSeed ->
                    viewModel.updateColorBlockRound(activeRoom.id, nextColor, nextSeed)
                },
                onEndRound = { winner, coins, won ->
                    viewModel.endRound(activeRoom.id, winner, coins, won)
                },
                onEarnSoloCoins = { coins ->
                    viewModel.grantSoloCoinsAndStats(coins, false)
                },
                onSendMessage = { text, emote ->
                    viewModel.sendChatMessage(activeRoom, text, emote)
                },
                onInviteFriend = { friend ->
                    viewModel.inviteFriendToActiveRoom(friend)
                },
                onCopiedRoomCode = { msg -> viewModel.showMessage(msg) }
            )
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.align(androidx.compose.ui.Alignment.BottomCenter)
            )
        }
    } else {
        Scaffold(
            containerColor = VoxelNavyDeep,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = VoxelNavyCard,
                    windowInsets = WindowInsets.navigationBars
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { selectedTab = tab },
                            icon = {
                                val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                if (tab == MainTab.FRIENDS && pendingInviteCount > 0) {
                                    BadgedBox(badge = { Badge { Text("$pendingInviteCount") } }) {
                                        Icon(icon, contentDescription = stringResource(tab.titleRes))
                                    }
                                } else {
                                    Icon(icon, contentDescription = stringResource(tab.titleRes))
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.titleRes),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VoxelNavyDeep,
                                indicatorColor = NeonCyan,
                                selectedTextColor = NeonCyan,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (selectedTab) {
                    MainTab.DISCOVER -> DiscoverScreen(
                        profileState = profileState,
                        publicRoomsState = publicRoomsState,
                        isBusy = isBusy,
                        onCreateRoom = { gameId, title, isPrivate ->
                            viewModel.createAndEnterRoom(gameId, title, isPrivate)
                        },
                        onJoinRoomById = { roomId -> viewModel.joinRoomById(roomId) },
                        onJoinRoomByCode = { code -> viewModel.joinRoomByCode(code) }
                    )
                    MainTab.FRIENDS -> FriendsScreen(
                        profileState = profileState,
                        friendsState = friendsState,
                        invitesState = invitesState,
                        activeRoom = activeRoom,
                        isBusy = isBusy,
                        onAddFriendByCode = { code -> viewModel.addFriendByCode(code) },
                        onRespondToInvite = { invite, accept -> viewModel.respondToInvite(invite, accept) },
                        onInviteFriendToRoom = { friend -> viewModel.inviteFriendToActiveRoom(friend) },
                        onCopiedCode = { msg -> viewModel.showMessage(msg) }
                    )
                    MainTab.AVATAR -> AvatarScreen(
                        profileState = profileState,
                        isBusy = isBusy,
                        onSaveAvatar = { name, body, shirt, hat, face, meepName, meepColor, meepAcc ->
                            viewModel.saveAvatarAndMeep(
                                name, body, shirt, hat, face, meepName, meepColor, meepAcc
                            )
                        }
                    )
                    MainTab.PROFILE -> ProfileScreen(
                        profileState = profileState,
                        onSignOut = {
                            signOut(credentialManager, scope)
                        }
                    )
                }
            }
        }
    }
}
