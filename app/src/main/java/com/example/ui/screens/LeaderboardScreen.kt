package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BotLeaderboardSort
import com.example.data.BotStanding
import com.example.data.LeaderboardSort
import com.example.data.LeaderboardTab
import com.example.data.TournamentStanding
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AvatarCircle
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.HolidayCrimson
import com.example.ui.theme.HolidayEmerald
import com.example.ui.theme.HolidayEmeraldDark
import com.example.ui.theme.HolidayGold
import com.example.ui.theme.HolidayGoldText
import com.example.ui.theme.HolidayRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.WinterNightBg

private val SilverMedal = Color(0xFFCBD5E1)
private val BronzeMedal = Color(0xFFD97706)

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<TournamentStanding>>,
    botLeaderboardState: UiState<List<BotStanding>> = UiState.Success(emptyList()),
    currentUserId: String,
    profile: UserProfile,
    isCloudMode: Boolean,
    isBusy: Boolean,
    onJoinTournament: () -> Unit,
    onBack: () -> Unit
) {
    var activeTab by remember { mutableStateOf(LeaderboardTab.PLAYERS) }
    var sortBy by remember { mutableStateOf(LeaderboardSort.POINTS) }
    var botSortBy by remember { mutableStateOf(BotLeaderboardSort.WINS) }

    val sortedStandings = remember(leaderboardState, sortBy) {
        val raw = (leaderboardState as? UiState.Success)?.data.orEmpty()
        when (sortBy) {
            LeaderboardSort.POINTS -> raw.sortedWith(
                compareByDescending<TournamentStanding> { it.tournamentPoints }
                    .thenByDescending { it.wins }
                    .thenBy { if (it.gamesPlayed > 0) it.bestHandScore else Int.MAX_VALUE }
            )
            LeaderboardSort.WINS -> raw.sortedWith(
                compareByDescending<TournamentStanding> { it.wins }
                    .thenByDescending { it.tournamentPoints }
                    .thenBy { if (it.gamesPlayed > 0) it.bestHandScore else Int.MAX_VALUE }
            )
            LeaderboardSort.BEST_HAND -> raw.sortedWith(
                compareBy<TournamentStanding> { if (it.gamesPlayed > 0) 0 else 1 }
                    .thenBy { it.bestHandScore }
                    .thenByDescending { it.wins }
                    .thenByDescending { it.tournamentPoints }
            )
        }
    }

    val sortedBots = remember(botLeaderboardState, botSortBy) {
        val raw = (botLeaderboardState as? UiState.Success)?.data.orEmpty()
        when (botSortBy) {
            BotLeaderboardSort.WINS -> raw.sortedWith(
                compareByDescending<BotStanding> { it.wins }
                    .thenBy { it.losses }
                    .thenBy { if (it.gamesPlayed > 0) it.bestHandScore else Int.MAX_VALUE }
            )
            BotLeaderboardSort.LOSSES -> raw.sortedWith(
                compareByDescending<BotStanding> { it.losses }
                    .thenBy { it.wins }
                    .thenByDescending { it.lastHandScore }
            )
            BotLeaderboardSort.BEST_HAND -> raw.sortedWith(
                compareBy<BotStanding> { if (it.gamesPlayed > 0) 0 else 1 }
                    .thenBy { it.bestHandScore }
                    .thenByDescending { it.wins }
            )
        }
    }

    val myRankIndex = remember(sortedStandings, currentUserId) {
        sortedStandings.indexOfFirst { it.userId == currentUserId }
    }
    val myStanding = if (myRankIndex >= 0) sortedStandings[myRankIndex] else null

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .testTag("leaderboard_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(SlateSurface.copy(alpha = 0.85f))
                                .border(1.dp, SlateBorder, CircleShape)
                                .testTag("leaderboard_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to home",
                                tint = SnowWhite
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "🏆 Holiday Tournament",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Black,
                                color = SnowWhite
                            )
                            Text(
                                text = "Live Global Wins, High Scores & Rankings",
                                style = MaterialTheme.typography.bodySmall,
                                color = HolidayGoldText
                            )
                        }
                    }

                    val badgeCount = if (activeTab == LeaderboardTab.PLAYERS) {
                        if (leaderboardState is UiState.Success) "${sortedStandings.size} Ranked" else null
                    } else {
                        if (botLeaderboardState is UiState.Success) "${sortedBots.size} Bots" else null
                    }
                    if (badgeCount != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(HolidayEmerald.copy(alpha = 0.18f))
                                .border(1.dp, HolidayEmerald.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = badgeCount,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = HolidayEmerald
                            )
                        }
                    }
                }
            }

            // Players | Bots Segmented Tab Toggle
            item(key = "tab_toggle") {
                LeaderboardTabToggle(
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it }
                )
            }

            if (activeTab == LeaderboardTab.BOTS) {
                botLeaderboardItems(
                    botState = botLeaderboardState,
                    sortedBots = sortedBots,
                    sortBy = botSortBy,
                    isCloudMode = isCloudMode,
                    onSortChange = { botSortBy = it }
                )
            } else {
            // Player's Own Standing or Join CTA
            item(key = "my_standing") {
                if (!isCloudMode) {
                    CloudModeRequiredBanner()
                } else if (myStanding != null) {
                    MyTournamentStandingCard(
                        standing = myStanding,
                        rank = myRankIndex + 1,
                        sortBy = sortBy
                    )
                } else {
                    JoinTournamentBanner(
                        displayName = profile.displayName,
                        isBusy = isBusy,
                        onJoinTournament = onJoinTournament
                    )
                }
            }

            // Sort Mode Chips
            if (isCloudMode) {
                item(key = "sort_chips") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LeaderboardSortChip(
                            label = "🏆 High Score",
                            selected = sortBy == LeaderboardSort.POINTS,
                            onClick = { sortBy = LeaderboardSort.POINTS },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sort_points_chip")
                        )
                        LeaderboardSortChip(
                            label = "👑 Most Wins",
                            selected = sortBy == LeaderboardSort.WINS,
                            onClick = { sortBy = LeaderboardSort.WINS },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sort_wins_chip")
                        )
                        LeaderboardSortChip(
                            label = "⭐ Best Hand",
                            selected = sortBy == LeaderboardSort.BEST_HAND,
                            onClick = { sortBy = LeaderboardSort.BEST_HAND },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sort_best_hand_chip")
                        )
                    }
                }
            }

            // Body Content Based on Firestore State
            if (isCloudMode) {
                when (leaderboardState) {
                    is UiState.Loading -> {
                        item(key = "loading") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(SlateSurface.copy(alpha = 0.88f))
                                    .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                                    .padding(vertical = 36.dp, horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = HolidayGold, strokeWidth = 3.dp)
                                Text(
                                    text = "Fetching live Holiday Tournament standings...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SlateMutedText
                                )
                            }
                        }
                    }

                    is UiState.Error -> {
                        item(key = "error") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(SlateSurface.copy(alpha = 0.90f))
                                    .border(1.dp, HolidayRose.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Could Not Load Rankings",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFFDA4AF)
                                )
                                Text(
                                    text = leaderboardState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMutedText,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        if (sortedStandings.isEmpty()) {
                            item(key = "empty") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(SlateSurface.copy(alpha = 0.88f))
                                        .border(1.dp, HolidayGold.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = HolidayGold,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = "No Tournament Players Yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SnowWhite
                                    )
                                    Text(
                                        text = "Tap Join Holiday Tournament above or finish any online Cameo round to claim the #1 festive crown!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMutedText,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            // Top-3 Festive Podium
                            if (sortedStandings.size >= 2) {
                                item(key = "podium") {
                                    HolidayPodium(
                                        topThree = sortedStandings.take(3),
                                        sortBy = sortBy
                                    )
                                }
                            }

                            // Section Header
                            item(key = "standings_title") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "SEASON STANDINGS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HolidayGoldText
                                    )
                                    Text(
                                        text = when (sortBy) {
                                            LeaderboardSort.POINTS -> "Sorted by Tournament Pts"
                                            LeaderboardSort.WINS -> "Sorted by Total Wins"
                                            LeaderboardSort.BEST_HAND -> "Lowest Hand Wins"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMutedText
                                    )
                                }
                            }

                            // Ranked Player Rows
                            itemsIndexed(
                                items = sortedStandings,
                                key = { _, standing -> standing.userId.ifBlank { standing.id } }
                            ) { index, standing ->
                                LeaderboardStandingRow(
                                    rank = index + 1,
                                    standing = standing,
                                    isCurrentUser = standing.userId == currentUserId,
                                    sortBy = sortBy
                                )
                            }

                            // Scoring Breakdown Legend
                            item(key = "scoring_legend") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(WinterNightBg.copy(alpha = 0.85f))
                                        .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "🎄 HOW TOURNAMENT POINTS WORK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HolidayEmerald
                                    )
                                    Text(
                                        text = "Finish any cloud Cameo round: +100 pts for a Win (+25 pts for completing a round), plus a Low-Hand Bonus (+5 pts for every point below 20). Lower Best Hand is better!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SlateMutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun LeaderboardSortChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = HolidayGold,
            selectedLabelColor = WinterNightBg,
            containerColor = SlateSurface.copy(alpha = 0.9f),
            labelColor = SnowWhite
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = SlateBorder,
            selectedBorderColor = HolidayGold
        ),
        modifier = modifier
    )
}

@Composable
private fun CloudModeRequiredBanner() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SlateSurface.copy(alpha = 0.92f))
            .border(1.5.dp, HolidayGold.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.EmojiEvents,
            contentDescription = null,
            tint = HolidayGold,
            modifier = Modifier.size(36.dp)
        )
        Text(
            text = "Google Sign-In Required for Cloud Leaderboard",
            style = MaterialTheme.typography.titleMedium,
            color = SnowWhite,
            textAlign = TextAlign.Center
        )
        Text(
            text = "You are currently in offline Discord Practice Mode. Sign in with Google to sync wins, high scores, and compete on the live Firebase Firestore Holiday Tournament leaderboard.",
            style = MaterialTheme.typography.bodySmall,
            color = SlateMutedText,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun JoinTournamentBanner(
    displayName: String,
    isBusy: Boolean,
    onJoinTournament: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        HolidayEmeraldDark.copy(alpha = 0.42f),
                        SlateSurface.copy(alpha = 0.95f)
                    )
                )
            )
            .border(1.5.dp, HolidayGold.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(HolidayGold.copy(alpha = 0.2f))
                    .border(1.dp, HolidayGold.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = HolidayGold,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Enter the Holiday Tournament",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = SnowWhite
                )
                Text(
                    text = "Register $displayName on the live leaderboard now, or complete any cloud match to earn points automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SnowWhite.copy(alpha = 0.8f)
                )
            }
        }

        Button(
            onClick = onJoinTournament,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("join_tournament_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = HolidayGold,
                contentColor = WinterNightBg
            )
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = WinterNightBg,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "🎄 Join Holiday Tournament",
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun MyTournamentStandingCard(
    standing: TournamentStanding,
    rank: Int,
    sortBy: LeaderboardSort
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        HolidayEmeraldDark.copy(alpha = 0.45f),
                        SlateSurface.copy(alpha = 0.94f)
                    )
                )
            )
            .border(1.5.dp, HolidayEmerald.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            .padding(16.dp)
            .testTag("my_tournament_standing_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(rankBadgeColor(rank))
                        .border(1.5.dp, SnowWhite.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = if (rank <= 3) WinterNightBg else SnowWhite
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                AvatarCircle(
                    avatarUrl = standing.avatarUrl,
                    displayName = standing.displayName,
                    provider = standing.provider,
                    sizeDp = 40
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "YOUR RANKING",
                        style = MaterialTheme.typography.labelSmall,
                        color = HolidayEmerald
                    )
                    Text(
                        text = standing.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = SnowWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (standing.winStreak > 0) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HolidayCrimson.copy(alpha = 0.25f))
                        .border(1.dp, HolidayGold.copy(alpha = 0.5f), RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocalFireDepartment,
                        contentDescription = null,
                        tint = HolidayGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${standing.winStreak} Streak",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = HolidayGoldText
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StandingStatTile(
                label = "PTS",
                value = "${standing.tournamentPoints}",
                highlighted = sortBy == LeaderboardSort.POINTS,
                modifier = Modifier.weight(1f)
            )
            StandingStatTile(
                label = "WINS",
                value = "${standing.wins}/${standing.gamesPlayed}",
                highlighted = sortBy == LeaderboardSort.WINS,
                modifier = Modifier.weight(1f)
            )
            StandingStatTile(
                label = "BEST RD",
                value = "${standing.bestSingleRoundPoints}",
                highlighted = false,
                modifier = Modifier.weight(1f)
            )
            StandingStatTile(
                label = "LOW HAND",
                value = if (standing.gamesPlayed > 0) "${standing.bestHandScore}pt" else "—",
                highlighted = sortBy == LeaderboardSort.BEST_HAND,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StandingStatTile(
    label: String,
    value: String,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(WinterNightBg.copy(alpha = 0.85f))
            .border(
                1.dp,
                if (highlighted) HolidayGold.copy(alpha = 0.7f) else SlateBorder,
                RoundedCornerShape(12.dp)
            )
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) HolidayGoldText else SlateMutedText
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            fontFamily = JetBrainsMonoFontFamily,
            color = if (highlighted) HolidayGold else SnowWhite,
            maxLines = 1
        )
    }
}

@Composable
private fun HolidayPodium(
    topThree: List<TournamentStanding>,
    sortBy: LeaderboardSort
) {
    val first = topThree.getOrNull(0) ?: return
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(SlateSurface.copy(alpha = 0.88f))
            .border(1.2.dp, HolidayGold.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        if (second != null) {
            PodiumSlot(
                standing = second,
                rank = 2,
                medalColor = SilverMedal,
                podiumHeightDp = 64,
                metricLabel = formatPrimaryMetric(second, sortBy),
                modifier = Modifier.weight(1f)
            )
        }
        PodiumSlot(
            standing = first,
            rank = 1,
            medalColor = HolidayGold,
            podiumHeightDp = 86,
            metricLabel = formatPrimaryMetric(first, sortBy),
            modifier = Modifier.weight(1.15f)
        )
        if (third != null) {
            PodiumSlot(
                standing = third,
                rank = 3,
                medalColor = BronzeMedal,
                podiumHeightDp = 50,
                metricLabel = formatPrimaryMetric(third, sortBy),
                modifier = Modifier.weight(1f)
            )
        } else {
            Spacer(modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PodiumSlot(
    standing: TournamentStanding,
    rank: Int,
    medalColor: Color,
    podiumHeightDp: Int,
    metricLabel: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = when (rank) {
                1 -> "👑"
                2 -> "🥈"
                else -> "🥉"
            },
            fontSize = if (rank == 1) 22.sp else 18.sp
        )
        AvatarCircle(
            avatarUrl = standing.avatarUrl,
            displayName = standing.displayName,
            provider = standing.provider,
            sizeDp = if (rank == 1) 52 else 42
        )
        Text(
            text = standing.displayName,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.ExtraBold,
            color = SnowWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(podiumHeightDp.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 8.dp, bottomEnd = 8.dp))
                .background(medalColor.copy(alpha = 0.22f))
                .border(
                    1.2.dp,
                    medalColor.copy(alpha = 0.65f),
                    RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = 8.dp, bottomEnd = 8.dp)
                )
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "#$rank",
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                fontFamily = JetBrainsMonoFontFamily,
                color = medalColor
            )
            Text(
                text = metricLabel,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = JetBrainsMonoFontFamily,
                color = SnowWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LeaderboardStandingRow(
    rank: Int,
    standing: TournamentStanding,
    isCurrentUser: Boolean,
    sortBy: LeaderboardSort
) {
    val borderColor = when {
        isCurrentUser -> HolidayEmerald.copy(alpha = 0.7f)
        rank == 1 -> HolidayGold.copy(alpha = 0.65f)
        rank == 2 -> SilverMedal.copy(alpha = 0.45f)
        rank == 3 -> BronzeMedal.copy(alpha = 0.45f)
        else -> SlateBorder
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (isCurrentUser) HolidayEmerald.copy(alpha = 0.14f)
                else SlateSurface.copy(alpha = 0.90f)
            )
            .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("leaderboard_row_${standing.userId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(rankBadgeColor(rank)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (rank <= 3) WinterNightBg else SnowWhite
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            AvatarCircle(
                avatarUrl = standing.avatarUrl,
                displayName = standing.displayName,
                provider = standing.provider,
                sizeDp = 38
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = standing.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SnowWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isCurrentUser) {
                        Text(
                            text = "YOU",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = WinterNightBg,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(HolidayEmerald)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        )
                    }
                    val badgeBg = if (standing.provider == "discord") {
                        DiscordBlurple.copy(alpha = 0.3f)
                    } else {
                        HolidayEmerald.copy(alpha = 0.2f)
                    }
                    val badgeColor = if (standing.provider == "discord") {
                        Color(0xFFB4BCFF)
                    } else {
                        HolidayEmerald
                    }
                    Text(
                        text = standing.provider.uppercase(),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = badgeColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(badgeBg)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${standing.wins}W / ${standing.gamesPlayed}G",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMutedText
                    )
                    Text(
                        text = "Low: ${if (standing.gamesPlayed > 0) "${standing.bestHandScore}pt" else "—"}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HolidayEmerald
                    )
                    if (standing.bestSingleRoundPoints > 0) {
                        Text(
                            text = "Hi: ${standing.bestSingleRoundPoints}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HolidayGoldText
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (rank == 1) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = HolidayGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                }
                Text(
                    text = when (sortBy) {
                        LeaderboardSort.POINTS -> "${standing.tournamentPoints}"
                        LeaderboardSort.WINS -> "${standing.wins}"
                        LeaderboardSort.BEST_HAND -> if (standing.gamesPlayed > 0) "${standing.bestHandScore}" else "—"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = if (rank == 1) HolidayGold else SnowWhite
                )
            }
            Text(
                text = when (sortBy) {
                    LeaderboardSort.POINTS -> "pts"
                    LeaderboardSort.WINS -> if (standing.wins == 1) "win" else "wins"
                    LeaderboardSort.BEST_HAND -> "best hand"
                },
                fontSize = 10.sp,
                color = SlateMutedText
            )
        }
    }
}

private fun rankBadgeColor(rank: Int): Color = when (rank) {
    1 -> HolidayGold
    2 -> SilverMedal
    3 -> BronzeMedal
    else -> SlateSurfaceElevated
}

private fun formatPrimaryMetric(standing: TournamentStanding, sortBy: LeaderboardSort): String {
    return when (sortBy) {
        LeaderboardSort.POINTS -> "${standing.tournamentPoints} pts"
        LeaderboardSort.WINS -> "${standing.wins} wins"
        LeaderboardSort.BEST_HAND -> if (standing.gamesPlayed > 0) "${standing.bestHandScore} pt" else "—"
    }
}
