package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.HolidayCrimson
import com.example.ui.theme.HolidayEmerald
import com.example.ui.theme.HolidayEmeraldDark
import com.example.ui.theme.HolidayGold
import com.example.ui.theme.HolidayGoldText
import com.example.ui.theme.HolidayRose
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SnowWhite

@Composable
fun CameoTopBar(
    displayName: String?,
    avatarUrl: String?,
    provider: String?,
    inRoom: Boolean,
    festiveEnabled: Boolean,
    musicEnabled: Boolean,
    onToggleFestive: () -> Unit,
    onToggleMusic: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenOAuthSetup: () -> Unit,
    onOpenLeaderboard: (() -> Unit)? = null,
    onLeaveRoom: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SlateSurface.copy(alpha = 0.92f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Festive Cameo Emblem + Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_cameo_app_logo),
                    contentDescription = "Cameo app logo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "CAMEO",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = SnowWhite
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(HolidayRose.copy(alpha = 0.2f))
                                .border(1.dp, HolidayGold.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "🎄 Holiday",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = HolidayGoldText
                            )
                        }
                    }
                    if (!displayName.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (!avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = avatarUrl,
                                    contentDescription = "Player avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, HolidayEmerald, CircleShape)
                                )
                            }
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = SnowWhite.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(90.dp)
                            )
                            if (!provider.isNullOrBlank()) {
                                val badgeBg = if (provider == "discord") DiscordBlurple.copy(alpha = 0.3f) else HolidayEmerald.copy(alpha = 0.2f)
                                val badgeText = if (provider == "discord") Color(0xFFB4BCFF) else HolidayEmerald
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(badgeBg)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = provider.uppercase(),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Black,
                                        color = badgeText
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "4–8 Player Card Game",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Right: Compact Action Buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onToggleMusic,
                    modifier = Modifier.testTag("toggle_music_button")
                ) {
                    Icon(
                        imageVector = if (musicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                        contentDescription = if (musicEnabled) "Mute Merry Christmas background music" else "Play Merry Christmas background music",
                        tint = if (musicEnabled) HolidayGoldText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onToggleFestive,
                    modifier = Modifier.testTag("toggle_snow_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AcUnit,
                        contentDescription = if (festiveEnabled) "Disable Santa and snow animations" else "Enable Santa and snow animations",
                        tint = if (festiveEnabled) HolidayGoldText else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (onOpenLeaderboard != null && !inRoom) {
                    IconButton(
                        onClick = onOpenLeaderboard,
                        modifier = Modifier.testTag("open_leaderboard_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = "Open Holiday Tournament Leaderboard",
                            tint = HolidayGold
                        )
                    }
                }

                IconButton(
                    onClick = onOpenOAuthSetup,
                    modifier = Modifier.testTag("oauth_setup_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Google and Discord OAuth setup",
                        tint = SnowWhite
                    )
                }

                IconButton(
                    onClick = onOpenRules,
                    modifier = Modifier.testTag("rules_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = "How to play rules and card points",
                        tint = SnowWhite
                    )
                }

                if (inRoom && onLeaveRoom != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(HolidayRose.copy(alpha = 0.2f))
                            .border(1.dp, HolidayRose.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable(onClick = onLeaveRoom)
                            .testTag("leave_room_button")
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Leave",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDA4AF)
                        )
                    }
                } else if (onSignOut != null) {
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = "Sign out",
                            tint = Color(0xFFFDA4AF)
                        )
                    }
                }
            }
        }

        // Bottom golden border & twinkling string lights garland
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(HolidayGold.copy(alpha = 0.3f))
                .padding(top = 1.dp)
        )
        TwinklingStringLightsGarland(visible = festiveEnabled)
    }
}

@Composable
fun AvatarCircle(
    avatarUrl: String?,
    displayName: String,
    provider: String,
    sizeDp: Int = 36
) {
    val bg = when (provider) {
        "discord" -> DiscordBlurple
        "google" -> HolidayEmeraldDark
        "bot" -> Color(0xFFD97706)
        else -> SlateSurfaceElevated
    }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.5.dp, SlateBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = "$displayName avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(sizeDp.dp).clip(CircleShape)
            )
        } else {
            Text(
                text = displayName.firstOrNull()?.uppercase() ?: "P",
                fontSize = (sizeDp * 0.42f).sp,
                fontWeight = FontWeight.ExtraBold,
                color = SnowWhite
            )
        }
    }
}
