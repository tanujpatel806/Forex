package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.LeaderboardTab
import com.example.data.UiState
import com.example.ui.components.AvatarCircle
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

private val SilverBotMedal = Color(0xFFCBD5E1)
private val BronzeBotMedal = Color(0xFFD97706)
private val BotAmberAccent = Color(0xFFF59E0B)

@Composable
internal fun LeaderboardTabToggle(
    activeTab: LeaderboardTab,
    onSelectTab: (LeaderboardTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WinterNightBg.copy(alpha = 0.88f))
            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        TabSegmentButton(
            label = "🏆 Players",
            selected = activeTab == LeaderboardTab.PLAYERS,
            onClick = { onSelectTab(LeaderboardTab.PLAYERS) },
            modifier = Modifier
                .weight(1f)
                .testTag("leaderboard_tab_players")
        )
        TabSegmentButton(
            label = "🤖 Bots (W/L)",
            selected = activeTab == LeaderboardTab.BOTS,
            onClick = { onSelectTab(LeaderboardTab.BOTS) },
            modifier = Modifier
                .weight(1f)
                .testTag("leaderboard_tab_bots")
        )
    }
}

@Composable
private fun TabSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) HolidayGold else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (selected) WinterNightBg else SnowWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

internal fun LazyListScope.botLeaderboardItems(
    botState: UiState<List<BotStanding>>,
    sortedBots: List<BotStanding>,
    sortBy: BotLeaderboardSort,
    isCloudMode: Boolean,
    onSortChange: (BotLeaderboardSort) -> Unit
) {
    // Info badge for local vs cloud mode
    item(key = "bot_mode_banner") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isCloudMode) HolidayEmeraldDark.copy(alpha = 0.28f)
                    else BotAmberAccent.copy(alpha = 0.14f)
                )
                .border(
                    1.dp,
                    if (isCloudMode) HolidayEmerald.copy(alpha = 0.45f)
                    else BotAmberAccent.copy(alpha = 0.45f),
                    RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.SmartToy,
                contentDescription = null,
                tint = if (isCloudMode) HolidayEmerald else HolidayGold,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = if (isCloudMode) {
                    "Live bot win/loss record synced from completed holiday rooms."
                } else {
                    "Showing bots from this practice session. Sign in with Google to save & view global bot stats."
                },
                style = MaterialTheme.typography.bodySmall,
                color = SnowWhite.copy(alpha = 0.9f)
            )
        }
    }

    // Sort chips
    item(key = "bot_sort_chips") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BotSortChip(
                label = "👑 Most Wins",
                selected = sortBy == BotLeaderboardSort.WINS,
                onClick = { onSortChange(BotLeaderboardSort.WINS) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bot_sort_wins_chip")
            )
            BotSortChip(
                label = "❄️ Most Losses",
                selected = sortBy == BotLeaderboardSort.LOSSES,
                onClick = { onSortChange(BotLeaderboardSort.LOSSES) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bot_sort_losses_chip")
            )
            BotSortChip(
                label = "⭐ Best Hand",
                selected = sortBy == BotLeaderboardSort.BEST_HAND,
                onClick = { onSortChange(BotLeaderboardSort.BEST_HAND) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("bot_sort_best_hand_chip")
            )
        }
    }

    when (botState) {
        is UiState.Loading -> {
            item(key = "bot_loading") {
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
                        text = "Loading bot win/loss standings...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMutedText
                    )
                }
            }
        }

        is UiState.Error -> {
            item(key = "bot_error") {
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
                        text = "Could Not Load Bot Standings",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFDA4AF)
                    )
                    Text(
                        text = botState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        is UiState.Success -> {
            if (sortedBots.isEmpty()) {
                item(key = "bot_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(SlateSurface.copy(alpha = 0.88f))
                            .border(1.dp, BotAmberAccent.copy(alpha = 0.4f), RoundedCornerShape(24.dp))
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SmartToy,
                            contentDescription = null,
                            tint = HolidayGold,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "No Bot Matches Recorded Yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = SnowWhite
                        )
                        Text(
                            text = "Finish any round with bots like DasherBot, CometAce, or Frosty7 to track which bot won or lost!",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                // Highlights: Top Winner Bot & Most Losses Bot
                val topWinner = sortedBots.maxByOrNull { it.wins }
                val mostLost = sortedBots.maxByOrNull { it.losses }
                if (topWinner != null && mostLost != null) {
                    item(key = "bot_highlights") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BotHighlightCard(
                                title = "TOP WINNER BOT",
                                botName = topWinner.displayName,
                                metric = "${topWinner.wins}W / ${topWinner.losses}L",
                                accent = HolidayEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            BotHighlightCard(
                                title = "MOST LOSSES",
                                botName = mostLost.displayName,
                                metric = "${mostLost.losses}L / ${mostLost.wins}W",
                                accent = HolidayRose,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Section header
                item(key = "bot_section_title") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "BOT STANDINGS",
                            style = MaterialTheme.typography.labelSmall,
                            color = HolidayGoldText
                        )
                        Text(
                            text = when (sortBy) {
                                BotLeaderboardSort.WINS -> "Sorted by Total Wins"
                                BotLeaderboardSort.LOSSES -> "Sorted by Total Losses"
                                BotLeaderboardSort.BEST_HAND -> "Lowest Hand Wins"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedText
                        )
                    }
                }

                itemsIndexed(
                    items = sortedBots,
                    key = { _, bot -> "bot_${bot.botId.ifBlank { bot.id }}" }
                ) { index, bot ->
                    BotStandingRow(
                        rank = index + 1,
                        bot = bot,
                        sortBy = sortBy
                    )
                }
            }
        }
    }
}

@Composable
private fun BotSortChip(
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
private fun BotHighlightCard(
    title: String,
    botName: String,
    metric: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = 0.22f),
                        SlateSurface.copy(alpha = 0.94f)
                    )
                )
            )
            .border(1.2.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = accent
        )
        Text(
            text = botName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = SnowWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = metric,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = JetBrainsMonoFontFamily,
            color = HolidayGoldText
        )
    }
}

@Composable
private fun BotStandingRow(
    rank: Int,
    bot: BotStanding,
    sortBy: BotLeaderboardSort
) {
    val lastWon = bot.lastOutcome == "won"
    val winRate = if (bot.gamesPlayed > 0) {
        ((bot.wins * 100f) / bot.gamesPlayed).toInt()
    } else 0

    val borderColor = when (rank) {
        1 -> HolidayGold.copy(alpha = 0.65f)
        2 -> SilverBotMedal.copy(alpha = 0.45f)
        3 -> BronzeBotMedal.copy(alpha = 0.45f)
        else -> SlateBorder
    }

    val rankBg = when (rank) {
        1 -> HolidayGold
        2 -> SilverBotMedal
        3 -> BronzeBotMedal
        else -> SlateSurfaceElevated
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(SlateSurface.copy(alpha = 0.92f))
            .border(1.2.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .testTag("bot_leaderboard_row_${bot.botId}"),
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
                    .background(rankBg),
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
                avatarUrl = null,
                displayName = bot.displayName,
                provider = "bot",
                sizeDp = 38
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = bot.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = SnowWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = if (lastWon) "WON" else "LOST",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        color = if (lastWon) WinterNightBg else Color(0xFFFDA4AF),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(
                                if (lastWon) HolidayEmerald
                                else HolidayRose.copy(alpha = 0.28f)
                            )
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${bot.wins}W / ${bot.losses}L",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = SlateMutedText
                    )
                    Text(
                        text = "$winRate%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (winRate >= 50) HolidayEmerald else Color(0xFFFDA4AF)
                    )
                    Text(
                        text = "Low: ${if (bot.gamesPlayed > 0) "${bot.bestHandScore}pt" else "—"}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HolidayGoldText
                    )
                }

                if (bot.gamesPlayed > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (lastWon) {
                            "Last: Won with ${bot.lastHandScore}pt"
                        } else {
                            "Last: Lost (${bot.lastHandScore}pt) • Winner: ${bot.lastWinnerName.ifBlank { "Opponent" }}"
                        },
                        fontSize = 10.sp,
                        color = SlateMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (rank == 1 && sortBy == BotLeaderboardSort.WINS) {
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
                        BotLeaderboardSort.WINS -> "${bot.wins}"
                        BotLeaderboardSort.LOSSES -> "${bot.losses}"
                        BotLeaderboardSort.BEST_HAND -> if (bot.gamesPlayed > 0) "${bot.bestHandScore}" else "—"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = when {
                        sortBy == BotLeaderboardSort.LOSSES -> Color(0xFFFDA4AF)
                        rank == 1 -> HolidayGold
                        else -> SnowWhite
                    }
                )
            }
            Text(
                text = when (sortBy) {
                    BotLeaderboardSort.WINS -> if (bot.wins == 1) "win" else "wins"
                    BotLeaderboardSort.LOSSES -> if (bot.losses == 1) "loss" else "losses"
                    BotLeaderboardSort.BEST_HAND -> "best hand"
                },
                fontSize = 10.sp,
                color = SlateMutedText
            )
        }
    }
}
