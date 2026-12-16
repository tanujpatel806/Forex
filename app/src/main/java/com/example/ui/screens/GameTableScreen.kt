package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameoGameEngine
import com.example.data.CameoRoom
import com.example.data.PowerStep
import com.example.ui.LocalPlayUiState
import com.example.ui.components.AvatarCircle
import com.example.ui.components.CardHighlight
import com.example.ui.components.DrawPileCardButton
import com.example.ui.components.HolidayPlayingCard
import com.example.ui.components.MiniOpponentCard
import com.example.ui.theme.DiscordBlurple
import com.example.ui.theme.FeltCenterGreen
import com.example.ui.theme.FeltEdgeDark
import com.example.ui.theme.FeltMidGreen
import com.example.ui.theme.HolidayCrimson
import com.example.ui.theme.HolidayEmerald
import com.example.ui.theme.HolidayGold
import com.example.ui.theme.HolidayGoldText
import com.example.ui.theme.HolidayRose
import com.example.ui.theme.HolidaySky
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateMutedText
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import com.example.ui.theme.SnowWhite
import com.example.ui.theme.WinterNightBg

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GameTableScreen(
    room: CameoRoom,
    currentUserId: String,
    localUi: LocalPlayUiState,
    onConfirmInitialPeek: () -> Unit,
    onClickDrawPile: () -> Unit,
    onClickDiscardPile: () -> Unit,
    onDiscardDrawnCard: () -> Unit,
    onSwapOwnCard: (Int) -> Unit,
    onPowerCardTapped: (String, Int) -> Unit,
    onConfirmKingSwap: () -> Unit,
    onFinishPowerWithoutSwap: () -> Unit,
    onToggleSnapMode: () -> Unit,
    onAttemptSnapCard: (Int) -> Unit,
    onCallCameo: () -> Unit
) {
    val me = room.players.find { it.id == currentUserId } ?: return
    val activePlayer = room.players.getOrNull(room.turnIndex)
    val myTurn = room.status == "playing" && activePlayer?.id == currentUserId
    val effectivePowerStep = localUi.powerStep ?: CameoGameEngine.initialPowerStepFor(room.activePower)

    val (pillLabel, pillColor, instructionText) = when {
        room.status == "peek" -> Triple(
            "INITIAL PEEK",
            DiscordBlurple,
            if (me.peekDone) "Waiting for other players to finish memorizing..."
            else "Memorize your bottom 2 cards below, then tap 'I Memorized Them'."
        )
        localUi.snapMode -> Triple(
            "⚡ SNAP MODE",
            HolidayGold,
            "Tap one of YOUR cards that matches the top discard rank!"
        )
        myTurn && room.turnStep == "power" -> Triple(
            "${CameoGameEngine.getPowerEmoji(room.activePower)} POWER ACTIVE",
            HolidayCrimson,
            CameoGameEngine.getPowerInstructionText(effectivePowerStep)
        )
        myTurn -> {
            val text = when (room.turnStep) {
                "draw" -> "Draw from the Deck, take the Discard card, or Call Cameo!"
                "action" -> {
                    val drawnPower = if (room.drawnFrom == "deck") CameoGameEngine.getPowerType(room.drawnCard) else null
                    if (drawnPower != null) {
                        "${CameoGameEngine.getPowerEmoji(drawnPower)} Power Card drawn! Discard it to activate ${CameoGameEngine.formatPowerName(drawnPower)}, or tap your hand to swap."
                    } else {
                        "Tap one of your cards below to SWAP, or discard the drawn card."
                    }
                }
                else -> room.lastEvent
            }
            Triple("YOUR TURN", HolidayEmerald, text)
        }
        room.status == "playing" && room.turnStep == "power" && !room.activePower.isNullOrBlank() -> Triple(
            "${CameoGameEngine.getPowerEmoji(room.activePower)} POWER PLAY",
            HolidayGold,
            "${activePlayer?.name ?: "Player"} is using ${CameoGameEngine.formatPowerName(room.activePower)}..."
        )
        else -> Triple(
            "${activePlayer?.name ?: "Player"}'s Turn",
            SlateSurfaceElevated,
            room.lastEvent.ifBlank { "Waiting for ${activePlayer?.name ?: "next player"}..." }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Top Status & Instruction Bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(SlateSurface.copy(alpha = 0.92f))
                .border(1.dp, SlateBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(pillColor.copy(alpha = 0.25f))
                        .border(1.dp, pillColor.copy(alpha = 0.65f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = pillLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pillColor == SlateSurfaceElevated) SnowWhite else SnowWhite
                    )
                }
                Text(
                    text = "Room: ${room.roomCode}",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = HolidayGoldText
                )
            }
            Text(
                text = instructionText,
                style = MaterialTheme.typography.bodyMedium,
                color = SnowWhite
            )
        }

        // 2. Opponents Section
        val opponents = room.players.mapIndexedNotNull { idx, p -> if (p.id == currentUserId) null else idx to p }
        val isSpyStep = myTurn && room.turnStep == "power" && effectivePowerStep == PowerStep.SPY_OPP
        val isSwapOppStep = myTurn && room.turnStep == "power" &&
            (effectivePowerStep == PowerStep.BLIND_OPP || effectivePowerStep == PowerStep.KING_OPP)

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            maxItemsInEachRow = 2
        ) {
            opponents.forEach { (playerIdx, opponent) ->
                val isTheirTurn = room.status == "playing" && room.turnIndex == playerIdx
                val canTargetThisOpp = isSpyStep || (isSwapOppStep && !opponent.calledCameo)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(SlateSurface.copy(alpha = 0.88f))
                        .border(
                            if (canTargetThisOpp || isTheirTurn) 1.5.dp else 1.dp,
                            when {
                                canTargetThisOpp -> HolidayGold
                                isTheirTurn -> HolidayEmerald
                                else -> SlateBorder
                            },
                            RoundedCornerShape(16.dp)
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            AvatarCircle(
                                avatarUrl = opponent.avatarUrl,
                                displayName = opponent.name,
                                provider = opponent.provider,
                                sizeDp = 24
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = opponent.name,
                                style = MaterialTheme.typography.labelMedium,
                                color = SnowWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (opponent.calledCameo) {
                            Text(
                                text = "🔒 CAMEO",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = HolidayGold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(HolidayGold.copy(alpha = 0.2f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        } else if (isTheirTurn) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(HolidayEmerald)
                            )
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        opponent.cards.forEachIndexed { cardIdx, card ->
                            val revealKey = "${opponent.id}_$cardIdx"
                            val revealedCard = if (room.status == "finished") card else localUi.tempRevealedCards[revealKey]
                            val isSelectedOpp = localUi.selectedOppId == opponent.id && localUi.selectedOppIdx == cardIdx
                            MiniOpponentCard(
                                card = revealedCard,
                                revealed = revealedCard != null,
                                index = cardIdx,
                                targetable = canTargetThisOpp,
                                selected = isSelectedOpp,
                                locked = isSwapOppStep && opponent.calledCameo,
                                testTag = "opp_${opponent.id}_card_$cardIdx",
                                onClick = { onPowerCardTapped(opponent.id, cardIdx) }
                            )
                        }
                    }
                }
            }
        }

        // 3. Center Cozy Holiday Pine Felt Table
        val canDraw = myTurn && room.turnStep == "draw" && !me.calledCameo
        val topDiscard = room.discardPile.lastOrNull()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(FeltCenterGreen, FeltMidGreen, FeltEdgeDark)
                    )
                )
                .border(2.dp, HolidayGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Draw Pile
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    DrawPileCardButton(
                        deckCount = room.deck.size,
                        enabled = canDraw,
                        onClick = onClickDrawPile
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Draw Pile", style = MaterialTheme.typography.bodySmall, color = HolidayGoldText)
                }

                // Active Drawn Card Staging Area (Only shown to active player during action step)
                if (myTurn && room.turnStep == "action" && room.drawnCard != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        HolidayPlayingCard(
                            card = room.drawnCard,
                            faceUp = true,
                            highlight = CardHighlight.ACTION_GLOW,
                            width = 82.dp,
                            height = 116.dp,
                            testTag = "drawn_card_preview"
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Drawn Card", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = HolidayGold)
                    }
                }

                // Discard Pile
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (topDiscard != null) {
                        HolidayPlayingCard(
                            card = topDiscard,
                            faceUp = true,
                            highlight = if (canDraw) CardHighlight.ACTION_GLOW else CardHighlight.NONE,
                            enabled = canDraw,
                            width = 82.dp,
                            height = 116.dp,
                            testTag = "discard_pile_button",
                            onClick = onClickDiscardPile
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .width(82.dp)
                                .height(116.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(WinterNightBg.copy(alpha = 0.45f))
                                .border(1.5.dp, HolidayGold.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Empty", style = MaterialTheme.typography.bodySmall, color = HolidayGoldText.copy(alpha = 0.6f))
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Discard Pile", style = MaterialTheme.typography.bodySmall, color = HolidayGoldText)
                }
            }

            // Contextual Center Action & Holiday Power Card Controls
            when {
                room.status == "peek" && !me.peekDone -> {
                    Button(
                        onClick = onConfirmInitialPeek,
                        modifier = Modifier.height(48.dp).testTag("confirm_peek_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HolidayEmerald, contentColor = WinterNightBg)
                    ) {
                        Text("✓ I Memorized My Bottom 2 Cards", fontWeight = FontWeight.ExtraBold)
                    }
                }
                myTurn && room.turnStep == "action" && room.drawnCard != null -> {
                    if (room.drawnFrom == "deck") {
                        val power = CameoGameEngine.getPowerType(room.drawnCard)
                        if (power != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(WinterNightBg.copy(alpha = 0.72f))
                                    .border(1.2.dp, HolidayGold.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${CameoGameEngine.getPowerEmoji(power)} Holiday Power: ${CameoGameEngine.formatPowerName(power)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Black,
                                    color = HolidayGold
                                )
                                Text(
                                    text = CameoGameEngine.getPowerSummary(power),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SnowWhite
                                )
                                Button(
                                    onClick = onDiscardDrawnCard,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("discard_drawn_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = HolidayCrimson, contentColor = SnowWhite)
                                ) {
                                    Text(
                                        "✨ Discard & Activate ${CameoGameEngine.formatPowerName(power)}",
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        } else {
                            Button(
                                onClick = onDiscardDrawnCard,
                                modifier = Modifier.height(48.dp).testTag("discard_drawn_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = HolidayCrimson, contentColor = SnowWhite)
                            ) {
                                Text("Discard Drawn Card", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    } else {
                        Text(
                            text = "Tap one of your cards below to swap with this discard card",
                            style = MaterialTheme.typography.bodySmall,
                            color = HolidayGoldText
                        )
                    }
                }
                myTurn && room.turnStep == "power" -> {
                    val activePower = room.activePower
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(WinterNightBg.copy(alpha = 0.78f))
                            .border(1.5.dp, HolidayGold, RoundedCornerShape(18.dp))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${CameoGameEngine.getPowerEmoji(activePower)} ${CameoGameEngine.formatPowerName(activePower).uppercase()}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Black,
                            color = HolidayGold
                        )

                        when (effectivePowerStep) {
                            PowerStep.DONE_PEEK -> {
                                val revealedEntry = localUi.tempRevealedCards.entries.lastOrNull()
                                if (revealedEntry != null) {
                                    val c = revealedEntry.value
                                    Text(
                                        text = "Revealed: ${CameoGameEngine.formatCardShort(c)} (${CameoGameEngine.getCardPoints(c)} pts)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SnowWhite
                                    )
                                }
                                Button(
                                    onClick = onFinishPowerWithoutSwap,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("finish_peek_power_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = HolidaySky, contentColor = WinterNightBg)
                                ) {
                                    Text("✓ Done Looking (End Turn)", fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            PowerStep.KING_DECIDE -> {
                                val ownCard = localUi.selectedOwnIdx?.let { localUi.tempRevealedCards["${currentUserId}_$it"] }
                                val oppCard = if (localUi.selectedOppId != null && localUi.selectedOppIdx != null) {
                                    localUi.tempRevealedCards["${localUi.selectedOppId}_${localUi.selectedOppIdx}"]
                                } else null
                                val oppName = room.players.find { it.id == localUi.selectedOppId }?.name ?: "Opponent"

                                if (ownCard != null && oppCard != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("Your Card", style = MaterialTheme.typography.labelSmall, color = HolidayGoldText)
                                            Text(
                                                "${CameoGameEngine.formatCardShort(ownCard)} (${CameoGameEngine.getCardPoints(ownCard)}pt)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black,
                                                color = SnowWhite
                                            )
                                        }
                                        Text("⇄", fontSize = 20.sp, color = HolidayGold)
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(oppName, style = MaterialTheme.typography.labelSmall, color = HolidayGoldText)
                                            Text(
                                                "${CameoGameEngine.formatCardShort(oppCard)} (${CameoGameEngine.getCardPoints(oppCard)}pt)",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Black,
                                                color = SnowWhite
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = onConfirmKingSwap,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("king_swap_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = HolidayEmerald, contentColor = WinterNightBg)
                                    ) {
                                        Text("⇄ Swap Cards", fontWeight = FontWeight.ExtraBold)
                                    }
                                    OutlinedButton(
                                        onClick = onFinishPowerWithoutSwap,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("king_keep_button"),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text("Keep As Is", color = SnowWhite, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            else -> {
                                Text(
                                    text = CameoGameEngine.getPowerInstructionText(effectivePowerStep),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SnowWhite
                                )
                                OutlinedButton(
                                    onClick = onFinishPowerWithoutSwap,
                                    modifier = Modifier.height(40.dp).testTag("skip_power_button"),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Skip Power & End Turn", fontSize = 12.sp, color = HolidayGoldText)
                                }
                            }
                        }
                    }
                }
                room.status == "playing" -> {
                    // Compact Festive Holiday Power Legend Strip
                    Text(
                        text = "🎁 7/8 Peek  •  ❄️ 9/10 Spy  •  🎀 J/Q Blind Swap  •  👑 Black K Look & Swap",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HolidayGoldText.copy(alpha = 0.85f)
                    )
                }
            }
        }

        // 4. Current Player's Hand & Controls Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(SlateSurface.copy(alpha = 0.94f))
                .border(1.2.dp, SlateBorder, RoundedCornerShape(24.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    AvatarCircle(
                        avatarUrl = me.avatarUrl,
                        displayName = me.name,
                        provider = me.provider,
                        sizeDp = 30
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "${me.name} (You)",
                            style = MaterialTheme.typography.titleMedium,
                            color = SnowWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (me.calledCameo) {
                            Text(
                                text = "CAMEO CALLED (LOCKED)",
                                style = MaterialTheme.typography.labelSmall,
                                color = HolidayGold
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val canSnap = !me.calledCameo && room.status == "playing" && room.discardPile.isNotEmpty()
                    OutlinedButton(
                        onClick = onToggleSnapMode,
                        enabled = canSnap,
                        modifier = Modifier.height(40.dp).testTag("snap_mode_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (localUi.snapMode) "✕ Cancel" else "⚡ Snap",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (localUi.snapMode) HolidayRose else HolidayGold
                        )
                    }

                    val canCallCameo = myTurn && room.turnStep == "draw" && room.cameoCallerId.isNullOrBlank() && !me.calledCameo
                    Button(
                        onClick = onCallCameo,
                        enabled = canCallCameo,
                        modifier = Modifier.height(40.dp).testTag("call_cameo_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HolidayRose,
                            contentColor = SnowWhite,
                            disabledContainerColor = SlateSurfaceElevated,
                            disabledContentColor = SlateMutedText
                        )
                    ) {
                        Text("🔥 Cameo!", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }

            // Player Cards Grid
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                me.cards.forEachIndexed { idx, card ->
                    val isInitialPeekCard = room.status == "peek" && !me.peekDone && (idx == 2 || idx == 3)
                    val tempCard = localUi.tempRevealedCards["${currentUserId}_$idx"]
                    val showFace = room.status == "finished" || isInitialPeekCard || tempCard != null

                    val canSwapHere = myTurn && room.turnStep == "action" && room.drawnCard != null
                    val canPowerOwnHere = myTurn && room.turnStep == "power" &&
                        (effectivePowerStep == PowerStep.PEEK_OWN ||
                            effectivePowerStep == PowerStep.BLIND_OWN ||
                            effectivePowerStep == PowerStep.BLIND_OPP ||
                            effectivePowerStep == PowerStep.KING_OWN)
                    val isSelectedOwn = localUi.selectedOwnIdx == idx &&
                        (effectivePowerStep == PowerStep.BLIND_OPP ||
                            effectivePowerStep == PowerStep.KING_OPP ||
                            effectivePowerStep == PowerStep.KING_DECIDE ||
                            effectivePowerStep == PowerStep.DONE_PEEK)

                    val isInteractive = localUi.snapMode || canSwapHere || canPowerOwnHere
                    val highlight = when {
                        localUi.snapMode -> CardHighlight.SNAP_TARGET
                        isSelectedOwn -> CardHighlight.SELECTED
                        canSwapHere || canPowerOwnHere -> CardHighlight.ACTION_GLOW
                        else -> CardHighlight.NONE
                    }

                    HolidayPlayingCard(
                        card = tempCard ?: card,
                        faceUp = showFace,
                        slotLabel = "#${idx + 1}\n${if (idx < 2) "Top" else "Bottom"}",
                        badgeText = if (isInitialPeekCard) "PEEK" else null,
                        highlight = highlight,
                        enabled = isInteractive,
                        width = 76.dp,
                        height = 110.dp,
                        testTag = "my_card_$idx",
                        onClick = {
                            when {
                                localUi.snapMode -> onAttemptSnapCard(idx)
                                canSwapHere -> onSwapOwnCard(idx)
                                canPowerOwnHere -> onPowerCardTapped(currentUserId, idx)
                            }
                        }
                    )
                }
            }
        }
    }
}
