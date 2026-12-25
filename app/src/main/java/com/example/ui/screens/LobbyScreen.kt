package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameoRoom
import com.example.data.InviteLinkManager
import com.example.ui.components.AvatarCircle
import com.example.ui.components.copyToClipboard
import com.example.ui.theme.DiscordBlurple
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
import com.example.ui.theme.WhatsAppGreen
import com.example.ui.theme.WinterNightBg

@Composable
fun LobbyScreen(
    room: CameoRoom,
    currentUserId: String,
    isCloudMode: Boolean,
    onAddBot: () -> Unit,
    onStartGame: () -> Unit,
    onToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val isHost = room.hostId == currentUserId
    var downloadUrl by remember { mutableStateOf(InviteLinkManager.getAppDownloadUrl(context)) }
    var isEditingDownloadUrl by remember { mutableStateOf(false) }
    var downloadUrlInput by remember(downloadUrl) { mutableStateOf(downloadUrl) }
    val inviteLink = remember(room.roomCode) { InviteLinkManager.buildHttpsInviteLink(room.roomCode) }
    val shareMessage = remember(room.roomCode, downloadUrl) {
        InviteLinkManager.buildWhatsAppInviteMessage(room.roomCode, downloadUrl)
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
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(SlateSurface.copy(alpha = 0.92f))
                .border(1.5.dp, HolidayGold.copy(alpha = 0.4f), RoundedCornerShape(26.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Room Code Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "🎄 HOLIDAY GAME LOBBY",
                        style = MaterialTheme.typography.labelSmall,
                        color = HolidayGoldText
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = room.roomCode,
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 2.sp,
                            color = SnowWhite
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(HolidayRose.copy(alpha = 0.25f))
                                .border(1.dp, HolidayGold.copy(alpha = 0.4f), RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${room.players.size} / ${room.maxPlayers}",
                                style = MaterialTheme.typography.labelSmall,
                                color = HolidayGoldText
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Deck Setup",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMutedText
                    )
                    Text(
                        text = if (room.players.size >= 5) "2 Decks + 4 Jokers" else "1 Deck + 2 Jokers",
                        style = MaterialTheme.typography.labelSmall,
                        color = HolidayEmerald
                    )
                }
            }

            HorizontalDivider(color = SlateBorder)

            // WhatsApp HTTPS Room Invite + Separate Direct App Download Link
            if (isCloudMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(WinterNightBg)
                        .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Invite Friends — Clickable HTTPS link opens straight into Room ${room.roomCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SnowWhite.copy(alpha = 0.9f)
                    )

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
                            text = inviteLink,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = HolidayEmerald,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                copyToClipboard(context, "Cameo HTTPS Invite Link", inviteLink)
                                onToast("Copied HTTPS invite link!", false)
                            },
                            modifier = Modifier.testTag("copy_https_invite_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Copy HTTPS invite link",
                                tint = HolidayGoldText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                copyToClipboard(context, "Cameo Room Code", room.roomCode)
                                onToast("Room code ${room.roomCode} copied!", false)
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("copy_room_code_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = SnowWhite, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Code", color = SnowWhite, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                InviteLinkManager.shareViaWhatsAppOrChooser(
                                    context = context,
                                    message = shareMessage,
                                    chooserTitle = "Invite to Cameo"
                                )
                            },
                            modifier = Modifier.weight(1.25f).height(48.dp).testTag("whatsapp_share_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = WinterNightBg)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp Invite", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    HorizontalDivider(color = SlateBorder)

                    // Separate Direct App Download Link
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DIRECT APP DOWNLOAD LINK",
                            style = MaterialTheme.typography.labelSmall,
                            color = HolidayGoldText
                        )
                        IconButton(
                            onClick = {
                                isEditingDownloadUrl = !isEditingDownloadUrl
                                downloadUrlInput = downloadUrl
                            },
                            modifier = Modifier.testTag("edit_download_link_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit direct app download URL",
                                tint = HolidayGoldText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (isEditingDownloadUrl) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = downloadUrlInput,
                                onValueChange = { downloadUrlInput = it },
                                placeholder = { Text("https://...", color = SlateMutedText) },
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("custom_download_url_input"),
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    color = SnowWhite
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HolidayGold,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedContainerColor = SlateSurfaceElevated,
                                    unfocusedContainerColor = SlateSurfaceElevated
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            Button(
                                onClick = {
                                    InviteLinkManager.saveAppDownloadUrl(context, downloadUrlInput)
                                        .onSuccess { saved ->
                                            downloadUrl = saved
                                            isEditingDownloadUrl = false
                                            onToast("Download link saved!", false)
                                        }
                                        .onFailure { err ->
                                            onToast(err.message ?: "Invalid https:// link", true)
                                        }
                                },
                                modifier = Modifier.height(48.dp).testTag("save_download_url_button"),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HolidayGold, contentColor = WinterNightBg)
                            ) {
                                Text("Save", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    } else {
                        Text(
                            text = downloadUrl,
                            fontSize = 11.sp,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = SlateMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (!InviteLinkManager.openExternalHttpsUrl(context, downloadUrl)) {
                                    onToast("Could not open download link", true)
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("download_app_direct_button"),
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
                                    message = InviteLinkManager.buildAppDownloadShareMessage(downloadUrl),
                                    chooserTitle = "Share Cameo App Download Link"
                                )
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("share_app_download_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DiscordBlurple, contentColor = SnowWhite)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share App Link", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Connected Players List
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PLAYERS AT THE TABLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMutedText
                    )
                    if (isHost && room.players.size < room.maxPlayers) {
                        OutlinedButton(
                            onClick = onAddBot,
                            modifier = Modifier.height(36.dp).testTag("add_bot_button"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.SmartToy, contentDescription = null, tint = HolidayGold, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("+ Practice Bot", fontSize = 12.sp, color = HolidayGoldText, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                room.players.forEach { player ->
                    val isMe = player.id == currentUserId
                    val isRoomHost = player.id == room.hostId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isMe) HolidayEmerald.copy(alpha = 0.12f) else WinterNightBg)
                            .border(
                                1.dp,
                                if (isMe) HolidayEmerald.copy(alpha = 0.45f) else SlateBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            AvatarCircle(
                                avatarUrl = player.avatarUrl,
                                displayName = player.name,
                                provider = player.provider,
                                sizeDp = 38
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = player.name + if (isMe) " (You)" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SnowWhite
                                    )
                                    if (player.provider == "discord" || player.provider == "google") {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = player.provider.uppercase(),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (player.provider == "discord") Color(0xFFB4BCFF) else HolidayEmerald,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(
                                                    if (player.provider == "discord") DiscordBlurple.copy(alpha = 0.25f)
                                                    else HolidayEmerald.copy(alpha = 0.2f)
                                                )
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (player.bot) "Practice Holiday Bot" else "Ready to play",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SlateMutedText
                                )
                            }
                        }

                        if (isRoomHost) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(HolidayGold.copy(alpha = 0.2f))
                                    .border(1.dp, HolidayGold.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text("HOST", fontSize = 10.sp, fontWeight = FontWeight.Black, color = HolidayGold)
                            }
                        }
                    }
                }
            }

            // Host Start Button or Guest Waiting Banner
            if (isHost) {
                val canStart = room.players.size >= 2
                Button(
                    onClick = onStartGame,
                    enabled = canStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_game_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HolidayEmerald,
                        contentColor = WinterNightBg,
                        disabledContainerColor = SlateSurfaceElevated,
                        disabledContentColor = SlateMutedText
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canStart) "Start Game (${room.players.size} Players)" else "Add a Bot or Wait for 1 Friend...",
                        fontWeight = FontWeight.Black
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateSurfaceElevated)
                        .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Waiting for the host to deal the holiday deck...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SnowWhite,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
