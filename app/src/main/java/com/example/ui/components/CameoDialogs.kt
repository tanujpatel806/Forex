package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.auth.DiscordAuthManager
import com.example.data.CameoGameEngine
import com.example.data.CameoRoom
import com.example.ui.theme.CardInkDark
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.HolidayCrimson
import com.example.ui.theme.HolidayEmerald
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

@Composable
fun RulesDialog(onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp)
                .border(1.5.dp, HolidayGold.copy(alpha = 0.4f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = SlateSurface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "🎄 How to Play Cameo",
                        style = MaterialTheme.typography.titleLarge,
                        color = SnowWhite
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close rules", tint = SlateMutedText)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RuleSection(
                        title = "OBJECTIVE",
                        body = "Finish the round with the lowest total points across your face-down cards. At the start, peek at your bottom 2 cards and memorize them!"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WinterNightBg)
                            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "CARD POINT VALUES",
                            style = MaterialTheme.typography.labelSmall,
                            color = HolidayEmerald
                        )
                        PointRow("♥/♦ Red King (Santa King)", "-1 pt", HolidayEmerald)
                        PointRow("🎅 Santa Joker", "0 pts", HolidayEmerald)
                        PointRow("⭐ Ace (North Star)", "1 pt", SnowWhite)
                        PointRow("🔢 2 – 10", "Face value", SnowWhite)
                        PointRow("👑 Jack / Queen / ♠♣ Black King", "10 pts", HolidayGoldText)
                    }

                    RuleSection(
                        title = "POWER CARDS (WHEN DRAWN & DISCARDED)",
                        body = "• 7 or 8 (Peek): Secretly view 1 of your own cards.\n" +
                            "• 9 or 10 (Spy): Secretly view 1 of an opponent's cards.\n" +
                            "• Jack or Queen (Blind Swap): Swap 1 of your cards with an opponent's without looking.\n" +
                            "• Black King (Look & Swap): Inspect 1 of your cards and 1 opponent's card, then choose whether to swap."
                    )

                    RuleSection(
                        title = "⚡ SNAPPING & 🔥 CALLING CAMEO",
                        body = "When the top discard card matches one of your face-down cards in rank, tap Snap Match and tap your card to discard it permanently (a wrong guess adds a +1 penalty card). Call Cameo at the start of your turn when you think you have the lowest score!"
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("close_rules_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = HolidayEmerald, contentColor = WinterNightBg)
                ) {
                    Text("Got It!", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun RuleSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = HolidayEmerald
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = SnowWhite.copy(alpha = 0.88f)
        )
    }
}

@Composable
private fun PointRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = SnowWhite)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.ExtraBold, color = valueColor)
    }
}

@Composable
fun OAuthSetupDialog(
    onDismiss: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var clientIdInput by remember { mutableStateOf(DiscordAuthManager.getSavedClientId(context)) }
    var selectedRedirectUri by remember { mutableStateOf(DiscordAuthManager.getSavedRedirectUri(context)) }
    val previewUrl = remember(clientIdInput, selectedRedirectUri) {
        DiscordAuthManager.buildAuthorizeUrlPreview(
            clientId = clientIdInput,
            redirectUri = selectedRedirectUri
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 680.dp)
                .border(1.5.dp, DiscordBlurple.copy(alpha = 0.55f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            color = SlateSurface
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Google & Discord Sign-In",
                            style = MaterialTheme.typography.titleLarge,
                            color = SnowWhite
                        )
                        Text(
                            text = "Discord OAuth2 Redirect URL & Client ID",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMutedText
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close setup", tint = SlateMutedText)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Google Sign-In Status
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WinterNightBg)
                            .border(1.dp, HolidayEmerald.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "1. GOOGLE SIGN-IN — ACTIVE & READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = HolidayEmerald
                            )
                            Text(
                                text = "Pre-provisioned with Firebase Auth & Jetpack Credential Manager. No extra setup needed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SnowWhite.copy(alpha = 0.85f)
                            )
                        }
                    }

                    // 2. Discord Redirect URL (Loopback HTTP Recommended)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WinterNightBg)
                            .border(1.dp, DiscordBlurple.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "2. DISCORD REDIRECT URL (ADD IN DISCORD DEVELOPER PORTAL)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFB4BCFF)
                            )
                            Text(
                                text = "Paste this exact URL in Discord Developer Portal → Your App → OAuth2 → Redirects and click Save Changes:",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMutedText
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = selectedRedirectUri == DiscordAuthManager.CUSTOM_SCHEME_REDIRECT_URI,
                                    onClick = {
                                        selectedRedirectUri = DiscordAuthManager.CUSTOM_SCHEME_REDIRECT_URI
                                        DiscordAuthManager.saveRedirectUri(context, selectedRedirectUri)
                                    },
                                    label = { Text("App Scheme (Default)", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DiscordBlurple,
                                        selectedLabelColor = SnowWhite,
                                        containerColor = SlateSurfaceElevated,
                                        labelColor = SlateMutedText
                                    ),
                                    modifier = Modifier.weight(1f).testTag("redirect_scheme_chip")
                                )
                                FilterChip(
                                    selected = selectedRedirectUri == DiscordAuthManager.LOOPBACK_REDIRECT_URI,
                                    onClick = {
                                        selectedRedirectUri = DiscordAuthManager.LOOPBACK_REDIRECT_URI
                                        DiscordAuthManager.saveRedirectUri(context, selectedRedirectUri)
                                    },
                                    label = { Text("HTTP Loopback", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DiscordBlurple,
                                        selectedLabelColor = SnowWhite,
                                        containerColor = SlateSurfaceElevated,
                                        labelColor = SlateMutedText
                                    ),
                                    modifier = Modifier.weight(1f).testTag("redirect_loopback_chip")
                                )
                            }
                            CopyableUrlRow(
                                url = selectedRedirectUri,
                                onCopy = {
                                    copyToClipboard(context, "Discord Redirect URL", selectedRedirectUri)
                                    onToast("Copied: $selectedRedirectUri")
                                }
                            )
                            Text(
                                text = "Add this redirect URI (cameoholiday26://oauth/discord) in Discord Developer Portal → OAuth2 → Redirects so login returns directly to the app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = HolidayGoldText
                            )
                        }
                    }

                    // 3. Discord Application Client ID Input
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "3. YOUR DISCORD APPLICATION CLIENT ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateMutedText
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = clientIdInput,
                                onValueChange = { clientIdInput = it.filter { ch -> ch.isDigit() } },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("discord_client_id_input"),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = SnowWhite
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = DiscordBlurple,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedContainerColor = WinterNightBg,
                                    unfocusedContainerColor = WinterNightBg
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = {
                                    DiscordAuthManager.saveClientId(context, clientIdInput)
                                    DiscordAuthManager.saveRedirectUri(context, selectedRedirectUri)
                                    clientIdInput = DiscordAuthManager.getSavedClientId(context)
                                    onToast("Discord OAuth settings saved!")
                                },
                                modifier = Modifier.height(52.dp).testTag("save_discord_client_id_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DiscordBlurple, contentColor = SnowWhite)
                            ) {
                                Text("Save")
                            }
                        }
                    }

                    // 4. Full Generated OAuth URL Preview (Copyable)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WinterNightBg)
                            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                            .padding(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "GENERATED DISCORD AUTHORIZE URL",
                                style = MaterialTheme.typography.labelSmall,
                                color = HolidayGold
                            )
                            CopyableUrlRow(
                                url = previewUrl,
                                onCopy = {
                                    copyToClipboard(context, "Discord OAuth URL", previewUrl)
                                    onToast("Copied full Discord OAuth URL!")
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f).height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Close", color = SnowWhite, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            DiscordAuthManager.saveClientId(context, clientIdInput)
                            DiscordAuthManager.saveRedirectUri(context, selectedRedirectUri)
                            onDismiss()
                            DiscordAuthManager.launchDiscordOAuth(context)
                                .onFailure { onToast(it.message ?: "Discord sign-in failed") }
                        },
                        modifier = Modifier.weight(1.3f).height(48.dp).testTag("test_discord_oauth_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DiscordBlurple, contentColor = SnowWhite)
                    ) {
                        Text("Test Discord Login", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun CopyableUrlRow(url: String, onCopy: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SlateSurfaceElevated)
            .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = url,
            fontSize = 11.sp,
            fontFamily = JetBrainsMonoFontFamily,
            color = HolidayEmerald,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onCopy) {
            Icon(Icons.Default.ContentCopy, contentDescription = "Copy redirect URL", tint = SnowWhite)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreboardDialog(
    room: CameoRoom,
    isHost: Boolean,
    onPlayAgain: () -> Unit,
    onReturnToLobby: () -> Unit,
    onOpenLeaderboard: (() -> Unit)? = null
) {
    val ranked = remember(room.players) {
        room.players
            .map { player -> player to CameoGameEngine.getHandScore(player.cards) }
            .sortedBy { it.second }
    }
    val winner = ranked.firstOrNull()

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 660.dp)
                .border(2.dp, HolidayGold.copy(alpha = 0.65f), RoundedCornerShape(26.dp)),
            shape = RoundedCornerShape(26.dp),
            color = SlateSurface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(HolidayRose.copy(alpha = 0.2f))
                        .border(1.dp, HolidayGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "🎅 HOLIDAY ROUND COMPLETE",
                        style = MaterialTheme.typography.labelSmall,
                        color = HolidayGoldText
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = winner?.let { "🏆 ${it.first.name} Wins (${it.second} pts)!" } ?: "Round Complete!",
                    style = MaterialTheme.typography.headlineSmall,
                    color = SnowWhite
                )
                Text(
                    text = if (winner?.first?.id == room.cameoCallerId) {
                        "${winner?.first?.name} called Cameo and locked in the lowest score!"
                    } else {
                        "Lowest total card value wins the round."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMutedText
                )

                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ranked.forEachIndexed { idx, (player, score) ->
                        val isWinner = idx == 0
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isWinner) HolidayEmerald.copy(alpha = 0.16f) else WinterNightBg)
                                .border(
                                    1.dp,
                                    if (isWinner) HolidayEmerald.copy(alpha = 0.55f) else SlateBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(if (isWinner) HolidayGold else SlateSurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (isWinner) WinterNightBg else SnowWhite
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                AvatarCircle(
                                    avatarUrl = player.avatarUrl,
                                    displayName = player.name,
                                    provider = player.provider,
                                    sizeDp = 34
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = player.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = SnowWhite
                                        )
                                        if (player.id == room.cameoCallerId) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "CAMEO",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                color = HolidayGold,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(HolidayGold.copy(alpha = 0.18f))
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        player.cards.forEach { card ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(SnowWhite)
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = if (card.joker) "🎅JOKER" else "${card.rank}${card.suit}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (card.isRedSuit) HolidayCrimson else CardInkDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "$score",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (isWinner) HolidayEmerald else SnowWhite
                                )
                                Text(
                                    text = "pts",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMutedText
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReturnToLobby,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("scoreboard_lobby_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Back to Lobby", color = SnowWhite, fontWeight = FontWeight.Bold)
                    }
                    if (isHost) {
                        Button(
                            onClick = onPlayAgain,
                            modifier = Modifier.weight(1f).height(48.dp).testTag("scoreboard_play_again_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = HolidayEmerald, contentColor = WinterNightBg)
                        ) {
                            Text("Play Again", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }

                if (onOpenLeaderboard != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("scoreboard_leaderboard_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = HolidayGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "View Holiday Tournament Leaderboard",
                            color = HolidayGoldText,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}
