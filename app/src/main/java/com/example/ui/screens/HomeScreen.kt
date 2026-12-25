package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.DiscordAuthManager
import com.example.data.CameoRoom
import com.example.data.InviteLinkManager
import com.example.data.TournamentStanding
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AvatarCircle
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.HolidayEmerald
import com.example.ui.theme.HolidayEmeraldDark
import com.example.ui.theme.HolidayGold
import com.example.ui.theme.HolidayGoldText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.WinterNightBg

@Composable
fun HomeScreen(
    profile: UserProfile,
    myRoomsState: UiState<List<CameoRoom>>,
    leaderboardState: UiState<List<TournamentStanding>>,
    currentUserId: String,
    pendingInviteCode: String?,
    isCloudMode: Boolean,
    isBusy: Boolean,
    onCreateRoom: (Int) -> Unit,
    onJoinRoom: (String) -> Unit,
    onOpenRoom: (String) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onSyncProfile: () -> Unit,
    onClearInviteCode: () -> Unit,
    onToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var selectedMaxPlayers by remember { mutableIntStateOf(6) }
    var roomCodeInput by remember { mutableStateOf("") }

    LaunchedEffect(pendingInviteCode) {
        if (!pendingInviteCode.isNullOrBlank()) {
            roomCodeInput = pendingInviteCode
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Authenticated Profile Card + Connect Discord button
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SlateSurface.copy(alpha = 0.90f))
                    .border(1.2.dp, HolidayEmerald.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        AvatarCircle(
                            avatarUrl = profile.avatarUrl,
                            displayName = profile.displayName,
                            provider = profile.provider,
                            sizeDp = 46
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = profile.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = SnowWhite
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(
                                            if (profile.provider == "discord") DiscordBlurple.copy(alpha = 0.3f)
                                            else HolidayEmerald.copy(alpha = 0.2f)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = profile.provider.uppercase(),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (profile.provider == "discord") Color(0xFFB4BCFF) else HolidayEmerald
                                    )
                                }
                            }
                            Text(
                                text = if (isCloudMode) "Live Cloud Multiplayer Ready" else "Discord Practice Mode (vs Bots)",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMutedText
                            )
                        }
                    }
                    IconButton(
                        onClick = onSyncProfile,
                        modifier = Modifier.testTag("sync_profile_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync Google or Discord profile",
                            tint = HolidayEmerald
                        )
                    }
                }

                if (profile.provider != "discord") {
                    OutlinedButton(
                        onClick = {
                            DiscordAuthManager.launchDiscordOAuth(context)
                                .onFailure { onToast(it.message ?: "Discord launch failed", true) }
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("connect_discord_profile_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_discord_logo),
                            contentDescription = "Discord logo",
                            modifier = Modifier.size(width = 20.dp, height = 16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sync Discord Avatar & Name", color = SnowWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Holiday Tournament Leaderboard Entry Card
            val standings = (leaderboardState as? UiState.Success)?.data.orEmpty()
            val myRankIndex = remember(standings, currentUserId) {
                standings.indexOfFirst { it.userId == currentUserId }
            }
            val myStanding = if (myRankIndex >= 0) standings[myRankIndex] else null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SlateSurface.copy(alpha = 0.92f))
                    .border(1.4.dp, HolidayGold.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenLeaderboard)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("home_leaderboard_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(HolidayEmeraldDark.copy(alpha = 0.55f))
                            .border(1.dp, HolidayGold.copy(alpha = 0.6f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Holiday Tournament Trophy",
                            tint = HolidayGold,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Holiday Tournament Leaderboard",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = SnowWhite
                        )
                        Text(
                            text = when {
                                !isCloudMode -> "View tournament scoring & rankings"
                                myStanding != null -> "Rank #${myRankIndex + 1} • ${myStanding.wins}W • ${myStanding.tournamentPoints} pts"
                                standings.isNotEmpty() -> "${standings.size} players ranked • Tap to join!"
                                else -> "Live wins, high scores & festive rankings"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = HolidayGoldText
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Open leaderboard",
                    tint = HolidayGold
                )
            }

            // Invite Link Detected Banner
            if (!pendingInviteCode.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(DiscordBlurple.copy(alpha = 0.22f))
                        .border(1.dp, DiscordBlurple.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "INVITE LINK DETECTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB4BCFF)
                        )
                        Text(
                            text = "Room $pendingInviteCode",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = SnowWhite
                        )
                    }
                    Button(
                        onClick = {
                            onJoinRoom(pendingInviteCode)
                            onClearInviteCode()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DiscordBlurple, contentColor = SnowWhite)
                    ) {
                        Text("Join Now", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Create & Join Game Room Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(SlateSurface.copy(alpha = 0.90f))
                    .border(1.5.dp, HolidayGold.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "🎄 Start a Holiday Table",
                    style = MaterialTheme.typography.titleLarge,
                    color = SnowWhite
                )

                Text(
                    text = "MAX ROOM SIZE (4–8 PLAYERS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMutedText
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(4, 5, 6, 7, 8).forEach { count ->
                        val selected = selectedMaxPlayers == count
                        FilterChip(
                            selected = selected,
                            onClick = { selectedMaxPlayers = count },
                            label = {
                                Text(
                                    text = "$count",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = HolidayEmerald,
                                selectedLabelColor = WinterNightBg,
                                containerColor = WinterNightBg,
                                labelColor = SnowWhite
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Button(
                    onClick = { onCreateRoom(selectedMaxPlayers) },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("create_room_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HolidayEmerald,
                        contentColor = WinterNightBg
                    )
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WinterNightBg, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isCloudMode) "Create New Game Room" else "Start Practice Room vs Bots",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                if (isCloudMode) {
                    HorizontalDivider(color = SlateBorder)

                    Text(
                        text = "OR JOIN WITH ROOM CODE OR HTTPS INVITE LINK",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMutedText
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = { roomCodeInput = InviteLinkManager.extractRoomCodeFromInput(it) },
                            placeholder = { Text("ABC123 or paste invite link", fontFamily = JetBrainsMonoFontFamily, color = SlateMutedText) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 2.sp,
                                color = SnowWhite
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = HolidayGold,
                                unfocusedBorderColor = SlateBorder,
                                focusedContainerColor = WinterNightBg,
                                unfocusedContainerColor = WinterNightBg
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).testTag("room_code_input")
                        )

                        Button(
                            onClick = { onJoinRoom(roomCodeInput) },
                            enabled = !isBusy && roomCodeInput.length >= 4,
                            modifier = Modifier.height(54.dp).testTag("join_room_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SlateSurfaceElevated,
                                contentColor = SnowWhite
                            )
                        ) {
                            Text("Join", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Direct App Download & Separate Share Link Card
            val appDownloadUrl = remember { InviteLinkManager.getAppDownloadUrl(context) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(SlateSurface.copy(alpha = 0.90f))
                    .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "DOWNLOAD OR SHARE THE APP DIRECTLY",
                    style = MaterialTheme.typography.labelSmall,
                    color = HolidayGoldText
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(WinterNightBg)
                        .border(1.dp, SlateBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = appDownloadUrl,
                        fontSize = 11.sp,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = HolidayEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            copyToClipboard(context, "Cameo App Download Link", appDownloadUrl)
                            onToast("App download link copied!", false)
                        },
                        modifier = Modifier.testTag("home_copy_download_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy direct app download link",
                            tint = HolidayGoldText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (!InviteLinkManager.openExternalHttpsUrl(context, appDownloadUrl)) {
                                onToast("Could not open download link", true)
                            }
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("home_download_app_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, tint = HolidayGold, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Download App", color = SnowWhite, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = {
                            InviteLinkManager.shareViaWhatsAppOrChooser(
                                context = context,
                                message = InviteLinkManager.buildAppDownloadShareMessage(appDownloadUrl),
                                chooserTitle = "Share Cameo App Download Link"
                            )
                        },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("home_share_download_link_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DiscordBlurple, contentColor = SnowWhite)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Share Download", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Active Cloud Rooms List (Rejoin open rooms)
            if (isCloudMode) {
                when (myRoomsState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = HolidayGold, strokeWidth = 2.dp)
                        }
                    }
                    is UiState.Error -> {
                        Text(
                            text = myRoomsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFDA4AF),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                    is UiState.Success -> {
                        if (myRoomsState.data.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(SlateSurface.copy(alpha = 0.88f))
                                    .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Groups, contentDescription = null, tint = HolidayGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "YOUR RECENT ROOMS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = HolidayGoldText
                                    )
                                }
                                myRoomsState.data.take(5).forEach { room ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(WinterNightBg)
                                            .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
                                            .clickable { onOpenRoom(room.roomCode) }
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(
                                                text = room.roomCode,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                color = SnowWhite
                                            )
                                            Text(
                                                text = "${room.players.size}/${room.maxPlayers} players • ${room.status.uppercase()}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SlateMutedText
                                            )
                                        }
                                        Text(
                                            text = "Resume →",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = HolidayEmerald
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
