package com.example

import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.HolidayMusicPlayer
import com.example.auth.DiscordAuthManager
import com.example.auth.DiscordSession
import com.example.auth.signOutAll
import com.example.data.CameoRepository
import com.example.ui.CameoViewModel
import com.example.ui.components.CameoTopBar
import com.example.ui.components.HolidayNightSkyBackground
import com.example.ui.components.HolidaySnowfallOverlay
import com.example.ui.components.OAuthSetupDialog
import com.example.ui.components.RulesDialog
import com.example.ui.components.SantaSleighFlyoverOverlay
import com.example.ui.components.ScoreboardDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameTableScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.theme.CameoHolidayTheme
import com.example.ui.theme.HolidayEmerald
import com.example.ui.theme.HolidayRose
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge()
        DiscordAuthManager.restorePersistedSession(applicationContext)
        handleIncomingIntent(intent)

        setContent {
            CameoHolidayTheme {
                CameoAppRoot()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        DiscordAuthManager.onHostActivityResumed(intent?.data)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "cameoholiday26" && data.host == "oauth") {
            // Consume once so configuration changes do not replay an already-used OAuth nonce
            intent.data = null
        }
        lifecycleScope.launch {
            DiscordAuthManager.handleDeepLink(applicationContext, data)
        }
    }
}

@Composable
fun CameoAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val musicPlayer = remember(context) { HolidayMusicPlayer(context.applicationContext) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var discordPracticeSession by remember { mutableStateOf<DiscordSession?>(null) }
    var festiveEnabled by remember { mutableStateOf(true) }
    var musicEnabled by remember { mutableStateOf(true) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showOAuthSetupDialog by remember { mutableStateOf(false) }
    var globalToast by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    LaunchedEffect(musicEnabled) {
        if (musicEnabled) {
            musicPlayer.start()
        } else {
            musicPlayer.pause()
        }
    }

    DisposableEffect(lifecycleOwner, musicPlayer, musicEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (musicEnabled) musicPlayer.start()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> musicPlayer.pause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(musicPlayer) {
        onDispose {
            musicPlayer.release()
        }
    }

    val pendingInviteCode by DiscordAuthManager.pendingInviteRoomCode.collectAsStateWithLifecycle()
    val discordStatusMessage by DiscordAuthManager.authStatusMessage.collectAsStateWithLifecycle()

    LaunchedEffect(discordStatusMessage) {
        if (!discordStatusMessage.isNullOrBlank()) {
            globalToast = discordStatusMessage!! to false
            DiscordAuthManager.clearStatusMessage()
        }
    }

    LaunchedEffect(globalToast) {
        if (globalToast != null) {
            delay(3200L)
            globalToast = null
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                discordPracticeSession = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Starry Winter Night Background + Animated Santa Sleigh Riding Across Sky
        HolidayNightSkyBackground(festiveEnabled = festiveEnabled)

        // Layer 2: Active App Content (Strictly Auth-Gated for Firestore)
        val firebaseUser = currentUser
        if (firebaseUser != null) {
            val uid = firebaseUser.uid
            key(uid) {
                val vm: CameoViewModel = viewModel(
                    key = uid,
                    factory = viewModelFactory {
                        initializer {
                            val app = checkNotNull(this[APPLICATION_KEY]) {
                                "APPLICATION_KEY missing from CreationExtras"
                            }
                            val databaseId = app.getString(R.string.firestore_database_id)
                            val db = FirebaseFirestore.getInstance(databaseId)
                            val discord = DiscordAuthManager.discordSession.value
                            val deviceId = DiscordAuthManager.getOrCreateDeviceId(app)
                            val deviceLabel = DiscordAuthManager.getDeviceLabel()
                            val versionName = try {
                                app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "1.0"
                            } catch (_: Exception) {
                                "1.0"
                            }
                            CameoViewModel(
                                repository = CameoRepository(db),
                                currentUserId = uid,
                                initialDisplayName = discord?.displayName
                                    ?: firebaseUser.displayName
                                    ?: "Cameo Player",
                                initialAvatarUrl = discord?.avatarUrl
                                    ?: firebaseUser.photoUrl?.toString()
                                    ?: "",
                                initialProvider = if (discord != null) "discord" else "google",
                                deviceId = deviceId,
                                deviceLabel = deviceLabel,
                                appVersion = versionName,
                                appContext = app.applicationContext
                            )
                        }
                    }
                )
                AuthenticatedGameShell(
                    viewModel = vm,
                    isCloudMode = true,
                    festiveEnabled = festiveEnabled,
                    musicEnabled = musicEnabled,
                    pendingInviteCode = pendingInviteCode,
                    onToggleFestive = { festiveEnabled = !festiveEnabled },
                    onToggleMusic = { musicEnabled = !musicEnabled },
                    onOpenRules = { showRulesDialog = true },
                    onOpenOAuthSetup = { showOAuthSetupDialog = true },
                    onClearInviteCode = { DiscordAuthManager.clearPendingInviteRoomCode() },
                    onToast = { msg, isErr -> globalToast = msg to isErr },
                    onSignOut = {
                        signOutAll(
                            credentialManager = credentialManager,
                            scope = scope,
                            context = context.applicationContext,
                            onBeforeFirebaseSignOut = { vm.leaveActiveRoom() },
                            onSignOutComplete = {
                                currentUser = null
                                globalToast = "Signed out." to false
                            }
                        )
                    }
                )
            }
        } else if (discordPracticeSession != null) {
            val ds = discordPracticeSession!!
            val practiceKey = "practice_${ds.discordId}"
            key(practiceKey) {
                val practiceVm: CameoViewModel = viewModel(
                    key = practiceKey,
                    factory = viewModelFactory {
                        initializer {
                            CameoViewModel(
                                repository = null,
                                currentUserId = "discord_${ds.discordId}",
                                initialDisplayName = ds.displayName,
                                initialAvatarUrl = ds.avatarUrl,
                                initialProvider = "discord",
                                deviceId = DiscordAuthManager.getOrCreateDeviceId(context.applicationContext),
                                deviceLabel = DiscordAuthManager.getDeviceLabel(),
                                appContext = context.applicationContext
                            )
                        }
                    }
                )
                BackHandler {
                    if (practiceVm.activeRoomState.value != null) {
                        practiceVm.leaveActiveRoom()
                    } else {
                        discordPracticeSession = null
                    }
                }
                AuthenticatedGameShell(
                    viewModel = practiceVm,
                    isCloudMode = false,
                    festiveEnabled = festiveEnabled,
                    musicEnabled = musicEnabled,
                    pendingInviteCode = null,
                    onToggleFestive = { festiveEnabled = !festiveEnabled },
                    onToggleMusic = { musicEnabled = !musicEnabled },
                    onOpenRules = { showRulesDialog = true },
                    onOpenOAuthSetup = { showOAuthSetupDialog = true },
                    onClearInviteCode = {},
                    onToast = { msg, isErr -> globalToast = msg to isErr },
                    onSignOut = {
                        practiceVm.leaveActiveRoom()
                        discordPracticeSession = null
                    }
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                val discordPreview by DiscordAuthManager.discordSession.collectAsState()
                CameoTopBar(
                    displayName = discordPreview?.displayName,
                    avatarUrl = discordPreview?.avatarUrl,
                    provider = if (discordPreview != null) "discord" else null,
                    inRoom = false,
                    festiveEnabled = festiveEnabled,
                    musicEnabled = musicEnabled,
                    onToggleFestive = { festiveEnabled = !festiveEnabled },
                    onToggleMusic = { musicEnabled = !musicEnabled },
                    onOpenRules = { showRulesDialog = true },
                    onOpenOAuthSetup = { showOAuthSetupDialog = true }
                )
                AuthScreen(
                    pendingInviteCode = pendingInviteCode,
                    onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                    onStartDiscordPracticeMode = { session -> discordPracticeSession = session },
                    onOpenOAuthSetup = { showOAuthSetupDialog = true },
                    onToast = { msg, isErr -> globalToast = msg to isErr }
                )
            }
        }

        // Layer 3: BIG Animated Santa Sleigh Riding Across Sky + Gentle Falling Snowflakes (Non-blocking)
        SantaSleighFlyoverOverlay(enabled = festiveEnabled)
        HolidaySnowfallOverlay(enabled = festiveEnabled)

        // Layer 4: Floating Toast Banner
        AnimatedVisibility(
            visible = globalToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp, start = 20.dp, end = 20.dp)
        ) {
            val (msg, isErr) = globalToast ?: ("" to false)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(SlateSurface.copy(alpha = 0.96f))
                    .border(
                        1.2.dp,
                        if (isErr) HolidayRose else HolidayEmerald,
                        RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isErr) Color(0xFFFDA4AF) else SnowWhite
                )
            }
        }

        // Layer 5: Global Modals
        if (showRulesDialog) {
            RulesDialog(onDismiss = { showRulesDialog = false })
        }
        if (showOAuthSetupDialog) {
            OAuthSetupDialog(
                onDismiss = { showOAuthSetupDialog = false },
                onToast = { msg -> globalToast = msg to false }
            )
        }
    }
}

@Composable
private fun AuthenticatedGameShell(
    viewModel: CameoViewModel,
    isCloudMode: Boolean,
    festiveEnabled: Boolean,
    musicEnabled: Boolean,
    pendingInviteCode: String?,
    onToggleFestive: () -> Unit,
    onToggleMusic: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenOAuthSetup: () -> Unit,
    onClearInviteCode: () -> Unit,
    onToast: (String, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val myRoomsState by viewModel.myRoomsState.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val botLeaderboardState by viewModel.botLeaderboardState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoomState.collectAsStateWithLifecycle()
    val localUi by viewModel.localUi.collectAsStateWithLifecycle()
    var showLeaderboard by remember { mutableStateOf(false) }

    LaunchedEffect(activeRoom) {
        if (activeRoom != null) {
            showLeaderboard = false
        }
    }

    LaunchedEffect(localUi.toastMessage) {
        val msg = localUi.toastMessage
        if (!msg.isNullOrBlank()) {
            onToast(msg, localUi.toastIsError)
            viewModel.clearToast()
        }
    }

    BackHandler(enabled = showLeaderboard) {
        showLeaderboard = false
    }

    if (activeRoom != null && !showLeaderboard) {
        BackHandler {
            viewModel.leaveActiveRoom()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        CameoTopBar(
            displayName = profile.displayName,
            avatarUrl = profile.avatarUrl,
            provider = profile.provider,
            inRoom = activeRoom != null,
            festiveEnabled = festiveEnabled,
            musicEnabled = musicEnabled,
            onToggleFestive = onToggleFestive,
            onToggleMusic = onToggleMusic,
            onOpenRules = onOpenRules,
            onOpenOAuthSetup = onOpenOAuthSetup,
            onOpenLeaderboard = { showLeaderboard = !showLeaderboard },
            onLeaveRoom = { viewModel.leaveActiveRoom() },
            onSignOut = onSignOut
        )

        val room = activeRoom
        when {
            showLeaderboard -> {
                LeaderboardScreen(
                    leaderboardState = leaderboardState,
                    botLeaderboardState = botLeaderboardState,
                    currentUserId = viewModel.currentUserId,
                    profile = profile,
                    isCloudMode = isCloudMode,
                    isBusy = localUi.isBusy,
                    onJoinTournament = { viewModel.joinHolidayTournament() },
                    onBack = { showLeaderboard = false }
                )
            }
            room == null -> {
                HomeScreen(
                    profile = profile,
                    myRoomsState = myRoomsState,
                    leaderboardState = leaderboardState,
                    currentUserId = viewModel.currentUserId,
                    pendingInviteCode = pendingInviteCode,
                    isCloudMode = isCloudMode,
                    isBusy = localUi.isBusy,
                    onCreateRoom = { max -> viewModel.createRoom(max) },
                    onJoinRoom = { code -> viewModel.joinRoom(code) },
                    onOpenRoom = { code -> viewModel.openExistingRoom(code) },
                    onOpenLeaderboard = { showLeaderboard = true },
                    onSyncProfile = { viewModel.forceSyncProfile() },
                    onClearInviteCode = onClearInviteCode,
                    onToast = onToast
                )
            }
            room.status == "lobby" -> {
                LobbyScreen(
                    room = room,
                    currentUserId = viewModel.currentUserId,
                    isCloudMode = isCloudMode,
                    onAddBot = { viewModel.addPracticeBot() },
                    onStartGame = { viewModel.hostStartGame() },
                    onToast = onToast
                )
            }
            else -> {
                GameTableScreen(
                    room = room,
                    currentUserId = viewModel.currentUserId,
                    localUi = localUi,
                    onConfirmInitialPeek = { viewModel.confirmInitialPeek() },
                    onClickDrawPile = { viewModel.onClickDrawPile() },
                    onClickDiscardPile = { viewModel.onClickDiscardPile() },
                    onDiscardDrawnCard = { viewModel.discardDrawnCard() },
                    onSwapOwnCard = { idx -> viewModel.swapDrawnWithOwnCard(idx) },
                    onPowerCardTapped = { targetId, idx -> viewModel.onPowerCardTapped(targetId, idx) },
                    onConfirmKingSwap = { viewModel.confirmKingSwap() },
                    onFinishPowerWithoutSwap = { viewModel.finishPowerWithoutSwap() },
                    onToggleSnapMode = { viewModel.toggleSnapMode() },
                    onAttemptSnapCard = { idx -> viewModel.attemptSnapCard(idx) },
                    onCallCameo = { viewModel.callCameo() }
                )

                if (room.status == "finished") {
                    ScoreboardDialog(
                        room = room,
                        isHost = room.hostId == viewModel.currentUserId,
                        onPlayAgain = { viewModel.hostStartGame() },
                        onReturnToLobby = { viewModel.returnToLobby() },
                        onOpenLeaderboard = {
                            viewModel.leaveActiveRoom()
                            showLeaderboard = true
                        }
                    )
                }
            }
        }
    }
}
