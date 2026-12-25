package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val provider: String = "google",
    val discordId: String? = null,
    val discordUsername: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayingCard(
    val cardId: String = "",
    val rank: String = "",
    val suit: String = "",
    val joker: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "cardId" to cardId,
        "rank" to rank,
        "suit" to suit,
        "joker" to joker
    )

    val isRedSuit: Boolean
        get() = suit == "♥" || suit == "♦"
}

@Keep
@IgnoreExtraProperties
data class CameoPlayer(
    val id: String = "",
    val name: String = "",
    val avatarUrl: String = "",
    val provider: String = "google",
    val bot: Boolean = false,
    val cards: List<PlayingCard> = emptyList(),
    val peekDone: Boolean = false,
    val calledCameo: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "avatarUrl" to avatarUrl,
        "provider" to provider,
        "bot" to bot,
        "cards" to cards.map { it.toMap() },
        "peekDone" to peekDone,
        "calledCameo" to calledCameo
    )
}

@Keep
@IgnoreExtraProperties
data class CameoRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostId: String = "",
    val memberUids: List<String> = emptyList(),
    val maxPlayers: Int = 6,
    val status: String = "lobby", // lobby | peek | playing | finished
    val players: List<CameoPlayer> = emptyList(),
    val deck: List<PlayingCard> = emptyList(),
    val discardPile: List<PlayingCard> = emptyList(),
    val turnIndex: Int = 0,
    val turnStep: String = "draw", // draw | action | power
    val drawnCard: PlayingCard? = null,
    val drawnFrom: String? = null, // deck | discard
    val activePower: String? = null, // peek_own | spy_opp | blind_swap | king_swap
    val cameoCallerId: String? = null,
    val finalTurnsRemaining: Int = 0,
    val lastEvent: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PowerStep {
    PEEK_OWN,
    SPY_OPP,
    BLIND_OWN,
    BLIND_OPP,
    KING_OWN,
    KING_OPP,
    KING_DECIDE,
    DONE_PEEK
}

@Keep
@IgnoreExtraProperties
data class TournamentStanding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val provider: String = "google",
    val wins: Int = 0,
    val gamesPlayed: Int = 0,
    val tournamentPoints: Int = 0,
    val bestHandScore: Int = 99,
    val bestSingleRoundPoints: Int = 0,
    val winStreak: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class LeaderboardSort {
    POINTS,
    WINS,
    BEST_HAND
}

enum class LeaderboardTab {
    PLAYERS,
    BOTS
}

enum class BotLeaderboardSort {
    WINS,
    LOSSES,
    BEST_HAND
}

@Keep
@IgnoreExtraProperties
data class UserDevice(
    @DocumentId val id: String = "",
    val deviceId: String = "",
    val userId: String = "",
    val deviceLabel: String = "",
    val provider: String = "google",
    val discordId: String? = null,
    val discordUsername: String? = null,
    val appVersion: String = "1.0",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BotStanding(
    @DocumentId val id: String = "",
    val botId: String = "",
    val displayName: String = "",
    val wins: Int = 0,
    val losses: Int = 0,
    val gamesPlayed: Int = 0,
    val bestHandScore: Int = 99,
    val lastOutcome: String = "lost", // won | lost
    val lastHandScore: Int = 0,
    val lastWinnerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class BotRoundOutcome(
    val botId: String,
    val displayName: String,
    val wonRound: Boolean,
    val handScore: Int,
    val winnerName: String
)
