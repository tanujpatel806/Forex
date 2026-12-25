package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CameoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing cloud rooms.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertUserProfile(
        displayName: String,
        avatarUrl: String?,
        provider: String,
        discordId: String? = null,
        discordUsername: String? = null
    ): Result<Unit> {
        val sanitizedName = displayName.trim().take(30).ifBlank { "Cameo Player" }
        val sanitizedProvider = if (provider == "discord") "discord" else "google"
        val sanitizedAvatar = avatarUrl?.trim()?.take(500)?.ifBlank { null }
        val sanitizedDiscordId = discordId?.trim()?.take(64)?.ifBlank { null }
        val sanitizedDiscordUser = discordUsername?.trim()?.take(40)?.ifBlank { null }

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to sanitizedName,
                    "provider" to sanitizedProvider,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                sanitizedAvatar?.let { createPayload["avatarUrl"] = it }
                sanitizedDiscordId?.let { createPayload["discordId"] = it }
                sanitizedDiscordUser?.let { createPayload["discordUsername"] = it }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "displayName" to sanitizedName,
                    "provider" to sanitizedProvider,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (sanitizedAvatar != null) updatePayload["avatarUrl"] = sanitizedAvatar
                if (sanitizedDiscordId != null) updatePayload["discordId"] = sanitizedDiscordId
                if (sanitizedDiscordUser != null) updatePayload["discordUsername"] = sanitizedDiscordUser
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMyRooms(userId: String): Flow<List<CameoRoom>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CameoRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeRoom(roomCode: String): Flow<CameoRoom?> = flow {
        val cleanCode = roomCode.trim().uppercase()
        if (cleanCode.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "rooms/$cleanCode"
        emitAll(
            db.collection("rooms").document(cleanCode)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(CameoRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createRoom(
        hostName: String,
        hostAvatarUrl: String,
        hostProvider: String,
        maxPlayers: Int
    ): Result<String> {
        val clampedMax = maxPlayers.coerceIn(4, 8)
        val roomCode = CameoGameEngine.generateRoomCode()
        val docPath = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val safeName = hostName.trim().take(30).ifBlank { "Player" }
            val hostPlayer = CameoPlayer(
                id = uid,
                name = safeName,
                avatarUrl = hostAvatarUrl.take(500),
                provider = hostProvider,
                bot = false,
                cards = emptyList(),
                peekDone = false,
                calledCameo = false
            )
            val payload = mapOf<String, Any>(
                "roomCode" to roomCode,
                "hostId" to uid,
                "memberUids" to listOf(uid),
                "maxPlayers" to clampedMax,
                "status" to "lobby",
                "players" to listOf(hostPlayer.toMap()),
                "deck" to emptyList<Map<String, Any>>(),
                "discardPile" to emptyList<Map<String, Any>>(),
                "turnIndex" to 0,
                "turnStep" to "draw",
                "finalTurnsRemaining" to 0,
                "lastEvent" to "$safeName created the holiday room.".take(195),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(roomCode).set(payload).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinRoom(
        rawRoomCode: String,
        playerName: String,
        playerAvatarUrl: String,
        playerProvider: String
    ): Result<String> {
        val roomCode = rawRoomCode.trim().uppercase().filter { it.isLetterOrDigit() }.take(12)
        if (roomCode.length < 4) {
            return Result.failure(IllegalArgumentException("Enter a valid room code (4-12 characters)."))
        }
        val docPath = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(roomCode)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                return Result.failure(IllegalStateException("Room \"$roomCode\" not found."))
            }
            val room = snapshot.toObject(CameoRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Could not read room \"$roomCode\"."))

            val safeName = playerName.trim().take(30).ifBlank { "Player" }
            val alreadyMember = room.memberUids.contains(uid)

            if (alreadyMember) {
                val updatedPlayers = room.players.map { p ->
                    if (p.id == uid) p.copy(
                        name = safeName,
                        avatarUrl = playerAvatarUrl.take(500),
                        provider = playerProvider
                    ) else p
                }
                if (room.status == "lobby") {
                    docRef.update(
                        mapOf(
                            "players" to updatedPlayers.map { it.toMap() },
                            "lastEvent" to "$safeName rejoined the lobby.".take(195),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                return Result.success(roomCode)
            }

            if (room.status != "lobby") {
                return Result.failure(IllegalStateException("That game has already started!"))
            }
            if (room.players.size >= room.maxPlayers) {
                return Result.failure(IllegalStateException("Room is full (Max ${room.maxPlayers} players)."))
            }

            val newPlayer = CameoPlayer(
                id = uid,
                name = safeName,
                avatarUrl = playerAvatarUrl.take(500),
                provider = playerProvider,
                bot = false,
                cards = emptyList(),
                peekDone = false,
                calledCameo = false
            )
            val updatedMembers = room.memberUids + uid
            val updatedPlayers = room.players + newPlayer

            docRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "players" to updatedPlayers.map { it.toMap() },
                    "lastEvent" to "$safeName joined the lobby!".take(195),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLobbyRoster(
        roomCode: String,
        memberUids: List<String>,
        players: List<CameoPlayer>,
        lastEvent: String
    ): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "memberUids" to memberUids,
                    "players" to players.map { it.toMap() },
                    "lastEvent" to lastEvent.take(195),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateGameState(room: CameoRoom): Result<Unit> {
        val docPath = "rooms/${room.roomCode}"
        return try {
            requireUserId()
            val updateMap = mutableMapOf<String, Any?>(
                "players" to room.players.map { it.toMap() },
                "status" to room.status,
                "deck" to room.deck.map { it.toMap() },
                "discardPile" to room.discardPile.map { it.toMap() },
                "turnIndex" to room.turnIndex,
                "turnStep" to room.turnStep,
                "drawnCard" to room.drawnCard?.toMap(),
                "drawnFrom" to room.drawnFrom,
                "activePower" to room.activePower,
                "cameoCallerId" to room.cameoCallerId,
                "finalTurnsRemaining" to room.finalTurnsRemaining,
                "lastEvent" to room.lastEvent.take(195),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(room.roomCode).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteRoom(roomCode: String): Result<Unit> {
        val docPath = "rooms/$roomCode"
        return try {
            requireUserId()
            db.collection("rooms").document(roomCode).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Holiday Tournament Leaderboard ---

    fun observeLeaderboard(limit: Long = 50L): Flow<List<TournamentStanding>> = flow {
        val clampedLimit = limit.coerceIn(1L, 100L)
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .orderBy("tournamentPoints", Query.Direction.DESCENDING)
                .limit(clampedLimit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        TournamentStanding::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun joinOrSyncLeaderboard(
        displayName: String,
        avatarUrl: String?,
        provider: String
    ): Result<Unit> {
        val safeName = displayName.trim().take(30).ifBlank { "Holiday Player" }
        val safeProvider = if (provider == "discord") "discord" else "google"
        val safeAvatar = avatarUrl?.trim()?.take(500)?.ifBlank { null }

        var docPath = "leaderboard/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("leaderboard").document(uid)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "provider" to safeProvider,
                    "wins" to 0,
                    "gamesPlayed" to 0,
                    "tournamentPoints" to 0,
                    "bestHandScore" to 99,
                    "bestSingleRoundPoints" to 0,
                    "winStreak" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                safeAvatar?.let { createPayload["avatarUrl"] = it }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "provider" to safeProvider,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeAvatar != null) {
                    updatePayload["avatarUrl"] = safeAvatar
                }
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordTournamentRoundResult(
        displayName: String,
        avatarUrl: String?,
        provider: String,
        wonRound: Boolean,
        handScore: Int
    ): Result<Int> {
        val safeName = displayName.trim().take(30).ifBlank { "Holiday Player" }
        val safeProvider = if (provider == "discord") "discord" else "google"
        val safeAvatar = avatarUrl?.trim()?.take(500)?.ifBlank { null }
        val clampedHand = handScore.coerceIn(-8, 100)
        val roundPoints = ((if (wonRound) 100 else 25) + ((20 - clampedHand).coerceIn(0, 28) * 5))
            .coerceIn(0, 500)

        var docPath = "leaderboard/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("leaderboard").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()

            if (!snapshot.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "provider" to safeProvider,
                    "wins" to (if (wonRound) 1 else 0),
                    "gamesPlayed" to 1,
                    "tournamentPoints" to roundPoints,
                    "bestHandScore" to clampedHand,
                    "bestSingleRoundPoints" to roundPoints,
                    "winStreak" to (if (wonRound) 1 else 0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                safeAvatar?.let { createPayload["avatarUrl"] = it }
                docRef.set(createPayload).await()
            } else {
                val prev = snapshot.toObject(
                    TournamentStanding::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: TournamentStanding(userId = uid)

                val nextWins = (prev.wins + if (wonRound) 1 else 0).coerceAtMost(100000)
                val nextGames = (prev.gamesPlayed + 1).coerceAtLeast(nextWins).coerceAtMost(100000)
                val nextPoints = (prev.tournamentPoints + roundPoints).coerceAtMost(10000000)
                val nextBestHand = if (prev.gamesPlayed == 0) {
                    clampedHand
                } else {
                    minOf(prev.bestHandScore, clampedHand).coerceIn(-8, 100)
                }
                val nextBestRound = maxOf(prev.bestSingleRoundPoints, roundPoints).coerceIn(0, 500)
                val nextStreak = if (wonRound) (prev.winStreak + 1).coerceAtMost(1000) else 0

                val updatePayload = mutableMapOf<String, Any?>(
                    "displayName" to safeName,
                    "provider" to safeProvider,
                    "wins" to nextWins,
                    "gamesPlayed" to nextGames,
                    "tournamentPoints" to nextPoints,
                    "bestHandScore" to nextBestHand,
                    "bestSingleRoundPoints" to nextBestRound,
                    "winStreak" to nextStreak,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeAvatar != null) {
                    updatePayload["avatarUrl"] = safeAvatar
                }
                docRef.update(updatePayload).await()
            }
            Result.success(roundPoints)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- User Device Persistence ---

    suspend fun upsertUserDevice(
        deviceId: String,
        deviceLabel: String,
        provider: String,
        discordId: String? = null,
        discordUsername: String? = null,
        appVersion: String = "1.0"
    ): Result<Unit> {
        val safeDeviceId = deviceId.trim().take(128)
        if (safeDeviceId.length < 8) {
            return Result.failure(IllegalArgumentException("Invalid device ID."))
        }
        val safeLabel = deviceLabel.trim().take(60).ifBlank { "Android Device" }
        val safeProvider = if (provider == "discord") "discord" else "google"
        val safeDiscordId = discordId?.trim()?.take(64)?.ifBlank { null }
        val safeDiscordUser = discordUsername?.trim()?.take(40)?.ifBlank { null }
        val safeVersion = appVersion.trim().take(30).ifBlank { "1.0" }

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/devices/$safeDeviceId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("devices").document(safeDeviceId)
            docPath = docRef.path
            val existing = docRef.get().await()

            if (!existing.exists()) {
                val createPayload = mutableMapOf<String, Any>(
                    "deviceId" to safeDeviceId,
                    "userId" to uid,
                    "deviceLabel" to safeLabel,
                    "provider" to safeProvider,
                    "appVersion" to safeVersion,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
                safeDiscordId?.let { createPayload["discordId"] = it }
                safeDiscordUser?.let { createPayload["discordUsername"] = it }
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mutableMapOf<String, Any?>(
                    "deviceLabel" to safeLabel,
                    "provider" to safeProvider,
                    "appVersion" to safeVersion,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastSeenAt" to FieldValue.serverTimestamp()
                )
                if (safeDiscordId != null) updatePayload["discordId"] = safeDiscordId
                if (safeDiscordUser != null) updatePayload["discordUsername"] = safeDiscordUser
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Bot Win/Loss Leaderboard ---

    fun observeBotLeaderboard(limit: Long = 50L): Flow<List<BotStanding>> = flow {
        val clampedLimit = limit.coerceIn(1L, 100L)
        val path = "botLeaderboard"
        emitAll(
            db.collection("botLeaderboard")
                .orderBy("wins", Query.Direction.DESCENDING)
                .limit(clampedLimit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BotStanding::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser != null) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun recordBotRoundResults(outcomes: List<BotRoundOutcome>): Result<Unit> {
        if (outcomes.isEmpty()) return Result.success(Unit)
        var currentPath = "botLeaderboard"
        return try {
            requireUserId()
            for (outcome in outcomes) {
                val safeBotId = CameoGameEngine.botIdFor(outcome.botId.ifBlank { outcome.displayName })
                val safeName = outcome.displayName.trim().take(30).ifBlank { "Holiday Bot" }
                val safeWinner = outcome.winnerName.trim().take(30).ifBlank { "Unknown" }
                val clampedHand = outcome.handScore.coerceIn(-8, 100)
                val lastOutcomeStr = if (outcome.wonRound) "won" else "lost"

                val docRef = db.collection("botLeaderboard").document(safeBotId)
                currentPath = docRef.path
                val snapshot = docRef.get().await()

                if (!snapshot.exists()) {
                    val createPayload = mapOf<String, Any>(
                        "botId" to safeBotId,
                        "displayName" to safeName,
                        "wins" to (if (outcome.wonRound) 1 else 0),
                        "losses" to (if (outcome.wonRound) 0 else 1),
                        "gamesPlayed" to 1,
                        "bestHandScore" to clampedHand,
                        "lastOutcome" to lastOutcomeStr,
                        "lastHandScore" to clampedHand,
                        "lastWinnerName" to safeWinner,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.set(createPayload).await()
                } else {
                    val prev = snapshot.toObject(
                        BotStanding::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: BotStanding(botId = safeBotId, displayName = safeName)

                    val nextWins = (prev.wins + if (outcome.wonRound) 1 else 0).coerceAtMost(100000)
                    val nextLosses = (prev.losses + if (outcome.wonRound) 0 else 1).coerceAtMost(100000)
                    val nextGames = (nextWins + nextLosses).coerceAtMost(200000)
                    val nextBestHand = if (prev.gamesPlayed == 0) {
                        clampedHand
                    } else {
                        minOf(prev.bestHandScore, clampedHand).coerceIn(-8, 100)
                    }

                    val updatePayload = mapOf<String, Any>(
                        "displayName" to safeName,
                        "wins" to nextWins,
                        "losses" to nextLosses,
                        "gamesPlayed" to nextGames,
                        "bestHandScore" to nextBestHand,
                        "lastOutcome" to lastOutcomeStr,
                        "lastHandScore" to clampedHand,
                        "lastWinnerName" to safeWinner,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    docRef.update(updatePayload).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }
}

