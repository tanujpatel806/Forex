package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.DiscordAuthManager
import com.example.auth.DiscordSession
import com.example.data.BotRoundOutcome
import com.example.data.BotStanding
import com.example.data.CameoGameEngine
import com.example.data.CameoPlayer
import com.example.data.CameoRepository
import com.example.data.CameoRoom
import com.example.data.PlayingCard
import com.example.data.PowerStep
import com.example.data.TournamentStanding
import com.example.data.UiState
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LocalPlayUiState(
    val tempRevealedCards: Map<String, PlayingCard> = emptyMap(),
    val snapMode: Boolean = false,
    val powerStep: PowerStep? = null,
    val selectedOwnIdx: Int? = null,
    val selectedOppId: String? = null,
    val selectedOppIdx: Int? = null,
    val toastMessage: String? = null,
    val toastIsError: Boolean = false,
    val isBusy: Boolean = false
)

class CameoViewModel(
    private val repository: CameoRepository?,
    val currentUserId: String,
    initialDisplayName: String,
    initialAvatarUrl: String,
    initialProvider: String,
    private val deviceId: String = "",
    private val deviceLabel: String = "Android Device",
    private val appVersion: String = "1.0",
    private val appContext: Context? = null
) : ViewModel() {

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    private val _localPracticeRoom = MutableStateFlow<CameoRoom?>(null)

    private val _localUi = MutableStateFlow(LocalPlayUiState())
    val localUi: StateFlow<LocalPlayUiState> = _localUi.asStateFlow()

    private val _activeProfile = MutableStateFlow(
        UserProfile(
            userId = currentUserId,
            displayName = initialDisplayName.ifBlank { "Holiday Player" },
            avatarUrl = initialAvatarUrl.ifBlank { null },
            provider = initialProvider
        )
    )
    val activeProfile: StateFlow<UserProfile> = _activeProfile.asStateFlow()

    val myRoomsState: StateFlow<UiState<List<CameoRoom>>> =
        (repository?.observeMyRooms(currentUserId) ?: flowOf(emptyList()))
            .map<List<CameoRoom>, UiState<List<CameoRoom>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing user rooms", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load active rooms"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = if (repository != null) UiState.Loading else UiState.Success(emptyList())
            )

    private val _localBotStandings = MutableStateFlow<List<BotStanding>>(emptyList())

    val leaderboardState: StateFlow<UiState<List<TournamentStanding>>> =
        (repository?.observeLeaderboard(50L) ?: flowOf(emptyList()))
            .map<List<TournamentStanding>, UiState<List<TournamentStanding>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing holiday tournament leaderboard", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load tournament leaderboard"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = if (repository != null) UiState.Loading else UiState.Success(emptyList())
            )

    val botLeaderboardState: StateFlow<UiState<List<BotStanding>>> =
        if (repository != null) {
            repository.observeBotLeaderboard(50L)
                .map<List<BotStanding>, UiState<List<BotStanding>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing bot leaderboard", rootError)
                    emit(UiState.Error(rootError.message ?: "Failed to load bot leaderboard"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Loading
                )
        } else {
            _localBotStandings
                .map<List<BotStanding>, UiState<List<BotStanding>>> { UiState.Success(it) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = UiState.Success(emptyList())
                )
        }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeRoomState: StateFlow<CameoRoom?> =
        if (repository != null) {
            _activeRoomCode
                .flatMapLatest { code ->
                    if (code.isNullOrBlank()) flowOf(null)
                    else repository.observeRoom(code)
                        .catch { error ->
                            val firestoreError = generateSequence(error) { it.cause }
                                .filterIsInstance<FirebaseFirestoreException>()
                                .firstOrNull()
                            if (firestoreError == null && error is CancellationException) throw error
                            Log.w(TAG, "Error observing active room $code", firestoreError ?: error)
                            showToast(firestoreError?.message ?: "Connection interrupted", isError = true)
                            emit(null)
                        }
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = null
                )
        } else {
            _localPracticeRoom.asStateFlow()
        }

    private var botTurnJob: Job? = null
    private var lastObservedRoomCode: String? = null
    private var lastObservedRoomStatus: String? = null
    private val recordedRoundKeys = mutableSetOf<String>()

    init {
        if (repository != null) {
            syncInitialProfile()
            observeCloudProfile()
        }
        observeFinishedRoundRecording()
        observeDiscordUpdates()
        observeBotTurns()
    }

    private fun syncInitialProfile() {
        viewModelScope.launch {
            val discord = DiscordAuthManager.discordSession.value
            val firebaseUser = Firebase.auth.currentUser
            val name = discord?.displayName
                ?: firebaseUser?.displayName?.takeIf { it.isNotBlank() }
                ?: _activeProfile.value.displayName
            val avatar = discord?.avatarUrl
                ?: firebaseUser?.photoUrl?.toString()
                ?: _activeProfile.value.avatarUrl
            val provider = if (discord != null) "discord" else "google"

            _activeProfile.value = _activeProfile.value.copy(
                displayName = name,
                avatarUrl = avatar,
                provider = provider,
                discordId = discord?.discordId,
                discordUsername = discord?.username
            )
            repository?.upsertUserProfile(
                displayName = name,
                avatarUrl = avatar,
                provider = provider,
                discordId = discord?.discordId,
                discordUsername = discord?.username
            )
            if (deviceId.isNotBlank()) {
                repository?.upsertUserDevice(
                    deviceId = deviceId,
                    deviceLabel = deviceLabel,
                    provider = provider,
                    discordId = discord?.discordId,
                    discordUsername = discord?.username,
                    appVersion = appVersion
                )
            }
        }
    }

    private fun observeCloudProfile() {
        val repo = repository ?: return
        viewModelScope.launch {
            repo.observeUserProfile(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Profile listener error", firestoreError ?: error)
                }
                .collectLatest { remote ->
                    if (remote != null && remote.displayName.isNotBlank()) {
                        _activeProfile.value = remote
                        if (remote.provider == "discord" && !remote.discordId.isNullOrBlank()) {
                            DiscordAuthManager.applyRestoredDiscordProfile(
                                context = appContext,
                                discordId = remote.discordId,
                                displayName = remote.displayName,
                                username = remote.discordUsername ?: remote.displayName,
                                avatarUrl = remote.avatarUrl.orEmpty()
                            )
                        }
                    }
                }
        }
    }

    private fun observeDiscordUpdates() {
        viewModelScope.launch {
            DiscordAuthManager.discordSession.collectLatest { session ->
                if (session != null) {
                    applyDiscordSession(session)
                }
            }
        }
    }

    private suspend fun applyDiscordSession(session: DiscordSession) {
        _activeProfile.value = _activeProfile.value.copy(
            displayName = session.displayName,
            avatarUrl = session.avatarUrl,
            provider = "discord",
            discordId = session.discordId,
            discordUsername = session.username
        )
        repository?.upsertUserProfile(
            displayName = session.displayName,
            avatarUrl = session.avatarUrl,
            provider = "discord",
            discordId = session.discordId,
            discordUsername = session.username
        )
        if (deviceId.isNotBlank()) {
            repository?.upsertUserDevice(
                deviceId = deviceId,
                deviceLabel = deviceLabel,
                provider = "discord",
                discordId = session.discordId,
                discordUsername = session.username,
                appVersion = appVersion
            )
        }
        syncProfileIntoActiveRoom()
    }

    fun forceSyncProfile() {
        viewModelScope.launch {
            val discord = DiscordAuthManager.discordSession.value
            if (discord != null && discord.accessToken.isNotBlank()) {
                val refreshed = DiscordAuthManager.refreshDiscordProfile(appContext)
                refreshed.onSuccess { session ->
                    applyDiscordSession(session)
                    showToast("Discord profile synced: ${session.displayName}")
                }.onFailure {
                    showToast("Profile is up to date")
                }
                return@launch
            }
            val firebaseUser = Firebase.auth.currentUser
            if (firebaseUser != null) {
                try {
                    firebaseUser.reload().let { task ->
                        // Best-effort refresh without crashing on offline state
                        task.addOnSuccessListener {
                            val freshName = firebaseUser.displayName?.takeIf { it.isNotBlank() }
                                ?: _activeProfile.value.displayName
                            val freshAvatar = firebaseUser.photoUrl?.toString()
                                ?: _activeProfile.value.avatarUrl
                            viewModelScope.launch {
                                _activeProfile.value = _activeProfile.value.copy(
                                    displayName = freshName,
                                    avatarUrl = freshAvatar
                                )
                                repository?.upsertUserProfile(
                                    displayName = freshName,
                                    avatarUrl = freshAvatar,
                                    provider = _activeProfile.value.provider
                                )
                                syncProfileIntoActiveRoom()
                                showToast("Profile synced!")
                            }
                        }
                    }
                } catch (_: Exception) {
                    showToast("Profile is up to date")
                }
            } else {
                showToast("Profile is up to date")
            }
        }
    }

    private suspend fun syncProfileIntoActiveRoom() {
        val room = activeRoomState.value ?: return
        val profile = _activeProfile.value
        val existingPlayer = room.players.find { it.id == currentUserId } ?: return
        if (existingPlayer.name == profile.displayName &&
            existingPlayer.avatarUrl == (profile.avatarUrl ?: "") &&
            existingPlayer.provider == profile.provider
        ) return

        val updatedPlayers = room.players.map { p ->
            if (p.id == currentUserId) {
                p.copy(
                    name = profile.displayName,
                    avatarUrl = profile.avatarUrl.orEmpty(),
                    provider = profile.provider
                )
            } else p
        }
        if (repository != null && room.status == "lobby") {
            repository.updateLobbyRoster(room.roomCode, room.memberUids, updatedPlayers, room.lastEvent)
        } else if (repository != null) {
            repository.updateGameState(room.copy(players = updatedPlayers))
        } else {
            _localPracticeRoom.value = room.copy(players = updatedPlayers)
        }
    }

    private fun observeBotTurns() {
        viewModelScope.launch {
            activeRoomState.collectLatest { room ->
                botTurnJob?.cancel()
                if (room == null || room.status != "playing") return@collectLatest
                if (room.hostId != currentUserId) return@collectLatest
                val activePlayer = room.players.getOrNull(room.turnIndex) ?: return@collectLatest
                if (!activePlayer.bot) return@collectLatest

                botTurnJob = viewModelScope.launch {
                    delay(1250L)
                    val latest = activeRoomState.value ?: return@launch
                    val nextRoom = CameoGameEngine.computeBotTurn(latest) ?: return@launch
                    commitRoomUpdate(nextRoom)
                }
            }
        }
    }

    private fun observeFinishedRoundRecording() {
        viewModelScope.launch {
            activeRoomState.collect { room ->
                val prevCode = lastObservedRoomCode
                val prevStatus = lastObservedRoomStatus
                lastObservedRoomCode = room?.roomCode
                lastObservedRoomStatus = room?.status

                if (room == null || room.status != "finished") return@collect
                val transitionedFromPlay = prevCode == room.roomCode && prevStatus == "playing"
                if (!transitionedFromPlay) return@collect

                val roundKey = "${room.roomCode}_${room.updatedAt?.seconds ?: 0L}_${room.lastEvent}"
                if (!recordedRoundKeys.add(roundKey)) return@collect

                val scoredPlayers = room.players.map { it to CameoGameEngine.getHandScore(it.cards) }
                val lowestScore = scoredPlayers.minOfOrNull { it.second } ?: return@collect
                val winnerNames = scoredPlayers.filter { it.second == lowestScore }.map { it.first.name }
                val winnerSummary = winnerNames.joinToString(" & ").take(30).ifBlank { "Winner" }

                val repo = repository
                val myPair = scoredPlayers.find { it.first.id == currentUserId }
                if (repo != null && myPair != null) {
                    val myHandScore = myPair.second
                    val wonRound = myHandScore == lowestScore
                    val profile = _activeProfile.value

                    val result = repo.recordTournamentRoundResult(
                        displayName = profile.displayName,
                        avatarUrl = profile.avatarUrl,
                        provider = profile.provider,
                        wonRound = wonRound,
                        handScore = myHandScore
                    )
                    result.onSuccess { earnedPts ->
                        val prefix = if (wonRound) "🏆 Tournament Win!" else "🎄 Round Recorded!"
                        showToast("$prefix +$earnedPts Holiday pts (Hand: $myHandScore)")
                    }.onFailure { err ->
                        Log.w(TAG, "Failed to record tournament result", err)
                    }
                }

                // Record bot wins/losses (in cloud mode, only the room host writes to avoid duplicates)
                val botOutcomes = scoredPlayers
                    .filter { it.first.bot }
                    .map { (botPlayer, score) ->
                        BotRoundOutcome(
                            botId = CameoGameEngine.botIdFor(botPlayer.name),
                            displayName = botPlayer.name,
                            wonRound = score == lowestScore,
                            handScore = score,
                            winnerName = winnerSummary
                        )
                    }

                if (botOutcomes.isNotEmpty()) {
                    if (repo != null && room.hostId == currentUserId) {
                        repo.recordBotRoundResults(botOutcomes).onFailure { err ->
                            Log.w(TAG, "Failed to record bot leaderboard results", err)
                        }
                    } else if (repo == null) {
                        recordLocalBotStandings(botOutcomes)
                    }
                }
            }
        }
    }

    private fun recordLocalBotStandings(outcomes: List<BotRoundOutcome>) {
        _localBotStandings.update { existingList ->
            val byId = existingList.associateBy { it.botId }.toMutableMap()
            for (outcome in outcomes) {
                val prev = byId[outcome.botId]
                val nextWins = (prev?.wins ?: 0) + if (outcome.wonRound) 1 else 0
                val nextLosses = (prev?.losses ?: 0) + if (outcome.wonRound) 0 else 1
                val nextBestHand = if (prev == null || prev.gamesPlayed == 0) {
                    outcome.handScore
                } else {
                    minOf(prev.bestHandScore, outcome.handScore)
                }
                byId[outcome.botId] = BotStanding(
                    id = outcome.botId,
                    botId = outcome.botId,
                    displayName = outcome.displayName,
                    wins = nextWins,
                    losses = nextLosses,
                    gamesPlayed = nextWins + nextLosses,
                    bestHandScore = nextBestHand,
                    lastOutcome = if (outcome.wonRound) "won" else "lost",
                    lastHandScore = outcome.handScore,
                    lastWinnerName = outcome.winnerName
                )
            }
            byId.values.sortedByDescending { it.wins }
        }
    }

    fun joinHolidayTournament() {
        val repo = repository
        if (repo == null) {
            showToast("Sign in with Google to join the Holiday Tournament!", isError = true)
            return
        }
        viewModelScope.launch {
            val profile = _activeProfile.value
            _localUi.update { it.copy(isBusy = true) }
            val result = repo.joinOrSyncLeaderboard(
                displayName = profile.displayName,
                avatarUrl = profile.avatarUrl,
                provider = profile.provider
            )
            result.onSuccess {
                showToast("🏆 You're on the Holiday Tournament Leaderboard!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not join tournament", isError = true)
            }
            _localUi.update { it.copy(isBusy = false) }
        }
    }

    // --- Room Lifecycle ---

    fun createRoom(maxPlayers: Int) {
        viewModelScope.launch {
            val profile = _activeProfile.value
            _localUi.update { it.copy(isBusy = true) }
            if (repository != null) {
                val res = repository.createRoom(
                    hostName = profile.displayName,
                    hostAvatarUrl = profile.avatarUrl.orEmpty(),
                    hostProvider = profile.provider,
                    maxPlayers = maxPlayers
                )
                res.onSuccess { code ->
                    resetLocalPlayState()
                    _activeRoomCode.value = code
                    showToast("Room $code created! Invite friends to join.")
                }.onFailure { err ->
                    showToast(err.message ?: "Failed to create room", isError = true)
                }
            } else {
                val code = CameoGameEngine.generateRoomCode()
                val hostPlayer = CameoPlayer(
                    id = currentUserId,
                    name = profile.displayName,
                    avatarUrl = profile.avatarUrl.orEmpty(),
                    provider = profile.provider,
                    bot = false
                )
                val bot1 = CameoGameEngine.nextBotPlayer(listOf(hostPlayer))
                val bot2 = CameoGameEngine.nextBotPlayer(listOf(hostPlayer, bot1))
                resetLocalPlayState()
                _activeRoomCode.value = code
                _localPracticeRoom.value = CameoRoom(
                    id = code,
                    roomCode = code,
                    hostId = currentUserId,
                    memberUids = listOf(currentUserId),
                    maxPlayers = maxPlayers.coerceIn(4, 8),
                    status = "lobby",
                    players = listOf(hostPlayer, bot1, bot2),
                    lastEvent = "${profile.displayName} started a Practice Holiday Table!"
                )
            }
            _localUi.update { it.copy(isBusy = false) }
        }
    }

    fun joinRoom(roomCode: String) {
        if (repository == null) {
            showToast("Sign in with Google to join online multiplayer rooms!", isError = true)
            return
        }
        viewModelScope.launch {
            val profile = _activeProfile.value
            _localUi.update { it.copy(isBusy = true) }
            val res = repository.joinRoom(
                rawRoomCode = roomCode,
                playerName = profile.displayName,
                playerAvatarUrl = profile.avatarUrl.orEmpty(),
                playerProvider = profile.provider
            )
            res.onSuccess { cleanCode ->
                resetLocalPlayState()
                _activeRoomCode.value = cleanCode
                showToast("Joined room $cleanCode!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not join room", isError = true)
            }
            _localUi.update { it.copy(isBusy = false) }
        }
    }

    fun openExistingRoom(roomCode: String) {
        resetLocalPlayState()
        _activeRoomCode.value = roomCode
    }

    fun leaveActiveRoom() {
        botTurnJob?.cancel()
        val room = activeRoomState.value
        if (room != null && repository != null && room.status == "lobby") {
            viewModelScope.launch {
                if (room.hostId == currentUserId && room.memberUids.size <= 1) {
                    repository.deleteRoom(room.roomCode)
                } else if (room.hostId != currentUserId) {
                    val remainingMembers = room.memberUids.filterNot { it == currentUserId }
                    val remainingPlayers = room.players.filterNot { it.id == currentUserId }
                    if (remainingMembers.isNotEmpty() && remainingPlayers.isNotEmpty()) {
                        repository.updateLobbyRoster(
                            room.roomCode,
                            remainingMembers,
                            remainingPlayers,
                            "${_activeProfile.value.displayName} left the lobby."
                        )
                    }
                }
            }
        }
        _activeRoomCode.value = null
        _localPracticeRoom.value = null
        resetLocalPlayState()
    }

    fun addPracticeBot() {
        val room = activeRoomState.value ?: return
        if (room.hostId != currentUserId || room.status != "lobby") return
        if (room.players.size >= room.maxPlayers) {
            showToast("Room is already at max capacity.")
            return
        }
        val bot = CameoGameEngine.nextBotPlayer(room.players)
        val updatedPlayers = room.players + bot
        val event = "${bot.name} (Bot) joined the holiday table."
        viewModelScope.launch {
            if (repository != null) {
                repository.updateLobbyRoster(room.roomCode, room.memberUids, updatedPlayers, event)
                    .onFailure { showToast(it.message ?: "Could not add bot", isError = true) }
            } else {
                _localPracticeRoom.value = room.copy(players = updatedPlayers, lastEvent = event)
            }
        }
    }

    fun hostStartGame() {
        val room = activeRoomState.value ?: return
        if (room.hostId != currentUserId) return
        if (room.players.size < 2) {
            showToast("Need at least 2 players to start!", isError = true)
            return
        }
        resetLocalPlayState()
        val started = CameoGameEngine.startRound(room)
        viewModelScope.launch { commitRoomUpdate(started) }
    }

    fun returnToLobby() {
        val room = activeRoomState.value ?: return
        resetLocalPlayState()
        if (room.hostId == currentUserId) {
            val resetPlayers = room.players.map {
                it.copy(cards = emptyList(), peekDone = false, calledCameo = false)
            }
            val lobbyRoom = room.copy(
                status = "lobby",
                players = resetPlayers,
                deck = emptyList(),
                discardPile = emptyList(),
                turnIndex = 0,
                turnStep = "draw",
                drawnCard = null,
                drawnFrom = null,
                activePower = null,
                cameoCallerId = null,
                finalTurnsRemaining = 0,
                lastEvent = "Returned to lobby."
            )
            viewModelScope.launch { commitRoomUpdate(lobbyRoom) }
        } else {
            leaveActiveRoom()
        }
    }

    // --- Gameplay Actions ---

    fun confirmInitialPeek() {
        val room = activeRoomState.value ?: return
        if (room.status != "peek") return
        val me = room.players.find { it.id == currentUserId } ?: return
        val updatedPlayers = room.players.map {
            if (it.id == currentUserId) it.copy(peekDone = true) else it
        }
        val allReady = updatedPlayers.all { it.peekDone }
        val nextRoom = room.copy(
            players = updatedPlayers,
            status = if (allReady) "playing" else "peek",
            lastEvent = if (allReady) {
                "All players ready! ${updatedPlayers.first().name}'s turn."
            } else {
                "${me.name} memorized their cards."
            }
        )
        viewModelScope.launch { commitRoomUpdate(nextRoom) }
    }

    fun onClickDrawPile() {
        val room = activeRoomState.value ?: return
        if (!isMyTurn(room) || room.turnStep != "draw") return
        val me = room.players.find { it.id == currentUserId } ?: return
        if (me.calledCameo) return

        _localUi.update { it.copy(snapMode = false) }
        val (ensuredDeck, ensuredDiscard) = CameoGameEngine.ensureDeckHasCards(room.deck, room.discardPile)
        if (ensuredDeck.isEmpty()) {
            showToast("No cards left in deck!", isError = true)
            return
        }
        val mutableDeck = ensuredDeck.toMutableList()
        val drawn = mutableDeck.removeAt(mutableDeck.lastIndex)

        val nextRoom = room.copy(
            deck = mutableDeck,
            discardPile = ensuredDiscard,
            drawnCard = drawn,
            drawnFrom = "deck",
            turnStep = "action",
            lastEvent = "${me.name} drew a card from the deck."
        )
        viewModelScope.launch { commitRoomUpdate(nextRoom) }
    }

    fun onClickDiscardPile() {
        val room = activeRoomState.value ?: return
        if (!isMyTurn(room) || room.turnStep != "draw") return
        val me = room.players.find { it.id == currentUserId } ?: return
        if (me.calledCameo || room.discardPile.isEmpty()) return

        _localUi.update { it.copy(snapMode = false) }
        val mutableDiscard = room.discardPile.toMutableList()
        val drawn = mutableDiscard.removeAt(mutableDiscard.lastIndex)

        val nextRoom = room.copy(
            discardPile = mutableDiscard,
            drawnCard = drawn,
            drawnFrom = "discard",
            turnStep = "action",
            lastEvent = "${me.name} took ${CameoGameEngine.formatCardShort(drawn)} from discard."
        )
        viewModelScope.launch { commitRoomUpdate(nextRoom) }
    }

    fun discardDrawnCard() {
        val room = activeRoomState.value ?: return
        val drawn = room.drawnCard ?: return
        if (!isMyTurn(room) || room.turnStep != "action") return
        if (room.drawnFrom == "discard") {
            showToast("Cards taken from discard must be swapped into your hand!", isError = true)
            return
        }
        val me = room.players.find { it.id == currentUserId } ?: return
        val newDiscard = room.discardPile + drawn
        val power = CameoGameEngine.getPowerType(drawn)

        if (power != null) {
            _localUi.update {
                it.copy(
                    powerStep = CameoGameEngine.initialPowerStepFor(power),
                    selectedOwnIdx = null,
                    selectedOppId = null,
                    selectedOppIdx = null
                )
            }
            val nextRoom = room.copy(
                discardPile = newDiscard,
                drawnCard = null,
                drawnFrom = null,
                turnStep = "power",
                activePower = power,
                lastEvent = "${me.name} discarded ${CameoGameEngine.formatCardShort(drawn)} (${CameoGameEngine.formatPowerName(power)})!"
            )
            viewModelScope.launch { commitRoomUpdate(nextRoom) }
        } else {
            val nextRoom = CameoGameEngine.advanceToNextTurn(
                room = room,
                players = room.players,
                deck = room.deck,
                discardPile = newDiscard,
                eventMessage = "${me.name} discarded ${CameoGameEngine.formatCardShort(drawn)}."
            )
            viewModelScope.launch { commitRoomUpdate(nextRoom) }
        }
    }

    fun swapDrawnWithOwnCard(cardIdx: Int) {
        val room = activeRoomState.value ?: return
        val drawn = room.drawnCard ?: return
        if (!isMyTurn(room) || room.turnStep != "action") return
        val me = room.players.find { it.id == currentUserId } ?: return
        val oldCard = me.cards.getOrNull(cardIdx) ?: return

        val newHand = me.cards.toMutableList().apply { this[cardIdx] = drawn }
        val updatedPlayers = room.players.map {
            if (it.id == currentUserId) it.copy(cards = newHand) else it
        }
        _localUi.update { state ->
            state.copy(tempRevealedCards = state.tempRevealedCards - "${currentUserId}_$cardIdx")
        }

        val nextRoom = CameoGameEngine.advanceToNextTurn(
            room = room,
            players = updatedPlayers,
            deck = room.deck,
            discardPile = room.discardPile + oldCard,
            eventMessage = "${me.name} swapped a card and discarded ${CameoGameEngine.formatCardShort(oldCard)}."
        )
        viewModelScope.launch { commitRoomUpdate(nextRoom) }
    }

    fun onPowerCardTapped(targetPlayerId: String, cardIdx: Int) {
        val room = activeRoomState.value ?: return
        if (!isMyTurn(room) || room.turnStep != "power") return
        val step = _localUi.value.powerStep ?: CameoGameEngine.initialPowerStepFor(room.activePower) ?: return

        when (step) {
            PowerStep.PEEK_OWN -> {
                if (targetPlayerId != currentUserId) {
                    showToast("Tap one of YOUR OWN cards to peek.")
                    return
                }
                val card = room.players.find { it.id == currentUserId }?.cards?.getOrNull(cardIdx) ?: return
                _localUi.update {
                    it.copy(
                        selectedOwnIdx = cardIdx,
                        tempRevealedCards = it.tempRevealedCards + ("${currentUserId}_$cardIdx" to card),
                        powerStep = PowerStep.DONE_PEEK
                    )
                }
                showToast("🎁 Elf's Peek: ${CameoGameEngine.formatCardShort(card)} (${CameoGameEngine.getCardPoints(card)}pt)")
            }
            PowerStep.SPY_OPP -> {
                if (targetPlayerId == currentUserId) {
                    showToast("Tap an OPPONENT'S card to spy!")
                    return
                }
                val opp = room.players.find { it.id == targetPlayerId } ?: return
                val card = opp.cards.getOrNull(cardIdx) ?: return
                _localUi.update {
                    it.copy(
                        selectedOppId = targetPlayerId,
                        selectedOppIdx = cardIdx,
                        tempRevealedCards = it.tempRevealedCards + ("${targetPlayerId}_$cardIdx" to card),
                        powerStep = PowerStep.DONE_PEEK
                    )
                }
                showToast("❄️ Spied ${opp.name}'s card: ${CameoGameEngine.formatCardShort(card)} (${CameoGameEngine.getCardPoints(card)}pt)")
            }
            PowerStep.BLIND_OWN -> {
                if (targetPlayerId != currentUserId) {
                    showToast("Step 1: First select one of YOUR cards to swap.")
                    return
                }
                _localUi.update { it.copy(selectedOwnIdx = cardIdx, powerStep = PowerStep.BLIND_OPP) }
            }
            PowerStep.BLIND_OPP -> {
                if (targetPlayerId == currentUserId) {
                    _localUi.update { it.copy(selectedOwnIdx = cardIdx) }
                    return
                }
                val opp = room.players.find { it.id == targetPlayerId } ?: return
                if (opp.calledCameo) {
                    showToast("${opp.name} called Cameo — their hand is locked!", isError = true)
                    return
                }
                val ownIdx = _localUi.value.selectedOwnIdx ?: return
                executePowerSwap(room, ownIdx, targetPlayerId, cardIdx, isBlind = true)
            }
            PowerStep.KING_OWN -> {
                if (targetPlayerId != currentUserId) {
                    showToast("Step 1: Tap one of YOUR OWN cards to inspect.")
                    return
                }
                val card = room.players.find { it.id == currentUserId }?.cards?.getOrNull(cardIdx) ?: return
                _localUi.update {
                    it.copy(
                        selectedOwnIdx = cardIdx,
                        tempRevealedCards = it.tempRevealedCards + ("${currentUserId}_$cardIdx" to card),
                        powerStep = PowerStep.KING_OPP
                    )
                }
                showToast("👑 Your card: ${CameoGameEngine.formatCardShort(card)}. Now pick an opponent's card!")
            }
            PowerStep.KING_OPP -> {
                if (targetPlayerId == currentUserId) {
                    showToast("Step 2: Now tap an unlocked OPPONENT'S card to inspect.")
                    return
                }
                val opp = room.players.find { it.id == targetPlayerId } ?: return
                if (opp.calledCameo) {
                    showToast("${opp.name} called Cameo — their hand is locked!", isError = true)
                    return
                }
                val card = opp.cards.getOrNull(cardIdx) ?: return
                _localUi.update {
                    it.copy(
                        selectedOppId = targetPlayerId,
                        selectedOppIdx = cardIdx,
                        tempRevealedCards = it.tempRevealedCards + ("${targetPlayerId}_$cardIdx" to card),
                        powerStep = PowerStep.KING_DECIDE
                    )
                }
                showToast("👑 ${opp.name}'s card is ${CameoGameEngine.formatCardShort(card)}. Swap or Keep?")
            }
            else -> Unit
        }
    }

    fun confirmKingSwap() {
        val room = activeRoomState.value ?: return
        val ui = _localUi.value
        val ownIdx = ui.selectedOwnIdx ?: return
        val oppId = ui.selectedOppId ?: return
        val oppIdx = ui.selectedOppIdx ?: return
        executePowerSwap(room, ownIdx, oppId, oppIdx, isBlind = false)
    }

    fun finishPowerWithoutSwap() {
        val room = activeRoomState.value ?: return
        val me = room.players.find { it.id == currentUserId } ?: return
        val powerName = CameoGameEngine.formatPowerName(room.activePower).ifBlank { "power card" }
        resetLocalPlayState()
        val nextRoom = CameoGameEngine.advanceToNextTurn(
            room = room,
            players = room.players,
            deck = room.deck,
            discardPile = room.discardPile,
            eventMessage = "${me.name} completed $powerName."
        )
        viewModelScope.launch { commitRoomUpdate(nextRoom) }
    }

    private fun executePowerSwap(
        room: CameoRoom,
        ownIdx: Int,
        oppId: String,
        oppIdx: Int,
        isBlind: Boolean
    ) {
        val me = room.players.find { it.id == currentUserId } ?: return
        val opp = room.players.find { it.id == oppId } ?: return
        if (opp.calledCameo) {
            showToast("${opp.name}'s hand is locked because they called Cameo!", isError = true)
            return
        }
        val myCard = me.cards.getOrNull(ownIdx) ?: return
        val oppCard = opp.cards.getOrNull(oppIdx) ?: return

        val myNewCards = me.cards.toMutableList().apply { this[ownIdx] = oppCard }
        val oppNewCards = opp.cards.toMutableList().apply { this[oppIdx] = myCard }

        val updatedPlayers = room.players.map { p ->
            when (p.id) {
                currentUserId -> p.copy(cards = myNewCards)
                oppId -> p.copy(cards = oppNewCards)
                else -> p
            }
        }
        resetLocalPlayState()
        val powerLabel = if (isBlind) "🎀 blind-swapped" else "👑 Nutcracker-swapped"
        val nextRoom = CameoGameEngine.advanceToNextTurn(
            room = room,
            players = updatedPlayers,
            deck = room.deck,
            discardPile = room.discardPile,
            eventMessage = "${me.name} $powerLabel a card with ${opp.name}!"
        )
        showToast("Swapped card #${ownIdx + 1} with ${opp.name}'s card #${oppIdx + 1}!")
        viewModelScope.launch { commitRoomUpdate(nextRoom) }
    }

    fun toggleSnapMode() {
        val room = activeRoomState.value ?: return
        if (room.status != "playing") return
        val me = room.players.find { it.id == currentUserId } ?: return
        if (me.calledCameo) {
            showToast("Your hand is locked because you called Cameo!")
            return
        }
        if (room.discardPile.isEmpty()) {
            showToast("Discard pile is empty!")
            return
        }
        _localUi.update { it.copy(snapMode = !it.snapMode) }
    }

    fun attemptSnapCard(cardIdx: Int) {
        val room = activeRoomState.value ?: return
        if (room.status != "playing") return
        val me = room.players.find { it.id == currentUserId } ?: return
        if (me.calledCameo) return
        val topDiscard = room.discardPile.lastOrNull() ?: return
        val targetCard = me.cards.getOrNull(cardIdx) ?: return

        _localUi.update { it.copy(snapMode = false, tempRevealedCards = emptyMap()) }

        if (targetCard.rank == topDiscard.rank) {
            val newHand = me.cards.filterIndexed { index, _ -> index != cardIdx }
            val updatedPlayers = room.players.map {
                if (it.id == currentUserId) it.copy(cards = newHand) else it
            }
            val nextRoom = room.copy(
                players = updatedPlayers,
                discardPile = room.discardPile + targetCard,
                lastEvent = "SNAP! ${me.name} matched ${CameoGameEngine.formatCardShort(targetCard)}!"
            )
            showToast("SNAP! Matched ${CameoGameEngine.formatCardShort(targetCard)}!")
            viewModelScope.launch { commitRoomUpdate(nextRoom) }
        } else {
            val (ensuredDeck, ensuredDiscard) = CameoGameEngine.ensureDeckHasCards(room.deck, room.discardPile)
            if (ensuredDeck.isEmpty()) return
            val mutableDeck = ensuredDeck.toMutableList()
            val penaltyCard = mutableDeck.removeAt(mutableDeck.lastIndex)
            val updatedPlayers = room.players.map {
                if (it.id == currentUserId) it.copy(cards = it.cards + penaltyCard) else it
            }
            val nextRoom = room.copy(
                players = updatedPlayers,
                deck = mutableDeck,
                discardPile = ensuredDiscard,
                lastEvent = "${me.name} missed a snap and took +1 penalty card!"
            )
            showToast("Wrong snap! That was ${CameoGameEngine.formatCardShort(targetCard)}. +1 penalty card.", isError = true)
            viewModelScope.launch { commitRoomUpdate(nextRoom) }
        }
    }

    fun callCameo() {
        val room = activeRoomState.value ?: return
        if (!isMyTurn(room) || room.turnStep != "draw") return
        if (!room.cameoCallerId.isNullOrBlank()) {
            showToast("Cameo has already been called this round!")
            return
        }
        val me = room.players.find { it.id == currentUserId } ?: return
        val updatedPlayers = room.players.map {
            if (it.id == currentUserId) it.copy(calledCameo = true) else it
        }
        val nextIdx = (room.turnIndex + 1) % room.players.size
        val nextRoom = room.copy(
            players = updatedPlayers,
            cameoCallerId = currentUserId,
            finalTurnsRemaining = room.players.size - 1,
            turnIndex = nextIdx,
            turnStep = "draw",
            drawnCard = null,
            drawnFrom = null,
            activePower = null,
            lastEvent = "${me.name} called CAMEO! Everyone else gets 1 final turn!"
        )
        viewModelScope.launch { commitRoomUpdate(nextRoom) }
    }

    fun isMyTurn(room: CameoRoom?): Boolean {
        if (room == null || room.status != "playing") return false
        return room.players.getOrNull(room.turnIndex)?.id == currentUserId
    }

    fun clearToast() {
        _localUi.update { it.copy(toastMessage = null) }
    }

    fun showToast(message: String, isError: Boolean = false) {
        _localUi.update { it.copy(toastMessage = message, toastIsError = isError) }
    }

    private fun resetLocalPlayState() {
        _localUi.update {
            it.copy(
                tempRevealedCards = emptyMap(),
                snapMode = false,
                powerStep = null,
                selectedOwnIdx = null,
                selectedOppId = null,
                selectedOppIdx = null
            )
        }
    }

    private suspend fun commitRoomUpdate(room: CameoRoom) {
        if (repository != null) {
            repository.updateGameState(room).onFailure { err ->
                showToast(err.message ?: "Failed to sync move", isError = true)
            }
        } else {
            _localPracticeRoom.value = room
        }
    }

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
    }

    private companion object {
        const val TAG = "CameoVM"
    }
}
