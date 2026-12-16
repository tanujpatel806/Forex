package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.DiscordAuthManager
import com.example.auth.DiscordSession
import com.example.auth.attemptAutoSignIn
import com.example.auth.findActivity
import com.example.auth.onGoogleSignInClicked
import com.example.ui.components.AvatarCircle
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.HolidayEmerald
import com.example.ui.theme.HolidayGold
import com.example.ui.theme.HolidayGoldText
import com.example.ui.theme.HolidayRose
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.WinterNightBg
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    pendingInviteCode: String?,
    onAuthSuccess: () -> Unit,
    onStartDiscordPracticeMode: (DiscordSession) -> Unit,
    onOpenOAuthSetup: () -> Unit,
    onToast: (String, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isGoogleLoading by remember { mutableStateOf(false) }
    val discordSession by DiscordAuthManager.discordSession.collectAsState()
    val isDiscordAuthorizing by DiscordAuthManager.isAuthorizing.collectAsState()

    // Silent Google auto-sign-in attempt on startup
    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(SlateSurface.copy(alpha = 0.90f))
                .border(1.5.dp, HolidayGold.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_cameo_app_logo),
                contentDescription = "Cameo Holiday Edition logo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(96.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(HolidayRose.copy(alpha = 0.2f))
                    .border(1.dp, HolidayGold.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "🎅 Holiday Party Edition • 4–8 Players",
                    style = MaterialTheme.typography.labelSmall,
                    color = HolidayGoldText
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Play Cameo Online",
                style = MaterialTheme.typography.displaySmall,
                color = SnowWhite,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Sign in with Google or Discord to create festive rooms, invite friends on WhatsApp, and outsmart the table with the lowest score.",
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMutedText,
                textAlign = TextAlign.Center
            )

            if (!pendingInviteCode.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(DiscordBlurple.copy(alpha = 0.18f))
                        .border(1.dp, DiscordBlurple.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "Invite detected for Room $pendingInviteCode — sign in to join instantly!",
                        style = MaterialTheme.typography.bodySmall,
                        color = SnowWhite,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Active Discord Profile Card if signed in via Discord OAuth2
            if (discordSession != null) {
                val ds = discordSession!!
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(WinterNightBg)
                        .border(1.5.dp, DiscordBlurple.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            AvatarCircle(
                                avatarUrl = ds.avatarUrl,
                                displayName = ds.displayName,
                                provider = "discord",
                                sizeDp = 44
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = ds.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = SnowWhite
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "DISCORD",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFB4BCFF),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(DiscordBlurple.copy(alpha = 0.3f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "@${ds.username} • Connected",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HolidayEmerald
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                scope.launch {
                                    DiscordAuthManager.refreshDiscordProfile()
                                        .onSuccess { onToast("Synced Discord profile!", false) }
                                }
                            }
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sync Discord", tint = HolidayEmerald, modifier = Modifier.size(18.dp))
                        }
                    }

                    Button(
                        onClick = { onStartDiscordPracticeMode(ds) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("discord_play_practice_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HolidayEmerald, contentColor = WinterNightBg)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Play Holiday Table vs Bots", fontWeight = FontWeight.ExtraBold)
                    }

                    Button(
                        onClick = {
                            isGoogleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isGoogleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isGoogleLoading = false
                                    onToast(msg, true)
                                },
                                scope = scope,
                                onAuthCancelled = { isGoogleLoading = false }
                            )
                        },
                        enabled = !isGoogleLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("link_google_cloud_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SnowWhite, contentColor = WinterNightBg)
                    ) {
                        if (isGoogleLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = WinterNightBg, strokeWidth = 2.dp)
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.ic_google_logo),
                                contentDescription = "Google logo",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Link Google for Live Cloud Rooms", fontWeight = FontWeight.Bold)
                        }
                    }

                    OutlinedButton(
                        onClick = { DiscordAuthManager.clearDiscordSession(context) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Disconnect Discord", color = Color(0xFFFDA4AF))
                    }
                }
            } else {
                // Primary Google Sign-In Button (Jetpack Credential Manager)
                Button(
                    onClick = {
                        isGoogleLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isGoogleLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isGoogleLoading = false
                                onToast(msg, true)
                            },
                            scope = scope,
                            onAuthCancelled = { isGoogleLoading = false }
                        )
                    },
                    enabled = !isGoogleLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SnowWhite,
                        contentColor = WinterNightBg
                    )
                ) {
                    if (isGoogleLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = WinterNightBg,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_google_logo),
                            contentDescription = "Google logo",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Continue with Google",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Active Discord OAuth2 Sign-In Button
                Button(
                    onClick = {
                        val activity = context.findActivity()
                        if (activity != null) {
                            // Launch Discord OAuth2 deep-link callback (`cameoholiday26://oauth/discord`)
                            DiscordAuthManager.launchDiscordOAuth(context)
                                .onFailure { err ->
                                    onToast(err.message ?: "Discord sign-in failed", true)
                                }
                        }
                    },
                    enabled = !isDiscordAuthorizing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("discord_sign_in_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DiscordBlurple,
                        contentColor = SnowWhite
                    )
                ) {
                    if (isDiscordAuthorizing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = SnowWhite,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_discord_logo),
                            contentDescription = "Discord logo",
                            modifier = Modifier.size(width = 24.dp, height = 19.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Continue with Discord",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = SlateBorder)
                    Text(
                        text = "  REAL-TIME SYNC  ",
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateMutedText
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = SlateBorder)
                }

                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = onOpenOAuthSetup,
                    modifier = Modifier.testTag("open_redirect_guide_button")
                ) {
                    Text(
                        text = "Configure Discord Client ID & Redirect URL",
                        style = MaterialTheme.typography.bodySmall,
                        color = HolidayGoldText
                    )
                }
            }
        }
    }
}
