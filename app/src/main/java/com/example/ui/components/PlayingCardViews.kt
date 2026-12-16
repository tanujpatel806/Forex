package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CameoGameEngine
import com.example.data.PlayingCard
import com.example.ui.theme.CardInkDark
import com.example.ui.theme.CardIvoryLight
import com.example.ui.theme.CardIvoryWarm
import com.example.ui.theme.CardJokerGreen
import com.example.ui.theme.CardJokerRed
import com.example.ui.theme.HolidayCrimson
import com.example.ui.theme.HolidayCrimsonDark
import com.example.ui.theme.HolidayCrimsonDeep
import com.example.ui.theme.HolidayEmerald
import com.example.ui.theme.HolidayEmeraldDark
import com.example.ui.theme.HolidayGold
import com.example.ui.theme.HolidayGoldBright
import com.example.ui.theme.HolidayGoldDeep
import com.example.ui.theme.HolidayGoldText
import com.example.ui.theme.HolidayRose
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SnowWhite

enum class CardHighlight {
    NONE,
    ACTION_GLOW,
    SNAP_TARGET,
    SELECTED
}

@Composable
fun HolidayPlayingCard(
    card: PlayingCard?,
    faceUp: Boolean,
    slotLabel: String = "",
    badgeText: String? = null,
    highlight: CardHighlight = CardHighlight.NONE,
    enabled: Boolean = false,
    width: Dp = 78.dp,
    height: Dp = 112.dp,
    testTag: String = "playing_card",
    onClick: () -> Unit = {}
) {
    val shape = RoundedCornerShape(14.dp)
    val borderColor = when (highlight) {
        CardHighlight.ACTION_GLOW -> HolidayGoldBright
        CardHighlight.SNAP_TARGET -> HolidayRose
        CardHighlight.SELECTED -> HolidayEmerald
        CardHighlight.NONE -> when {
            !faceUp -> HolidayGold
            card?.joker == true -> HolidayGold
            card?.isRedSuit == true -> HolidayCrimson
            else -> HolidayGoldDeep
        }
    }
    val borderWidth = if (highlight != CardHighlight.NONE) 2.5.dp else 1.8.dp
    val elevation = if (highlight != CardHighlight.NONE) 10.dp else 4.dp

    val backgroundBrush = when {
        !faceUp -> Brush.linearGradient(
            colors = listOf(HolidayCrimsonDeep, HolidayCrimsonDark, Color(0xFF14532D))
        )
        card?.joker == true -> Brush.linearGradient(
            colors = listOf(Color(0xFFFEFCE8), CardJokerGreen, CardJokerRed)
        )
        else -> Brush.radialGradient(
            colors = listOf(CardIvoryLight, CardIvoryWarm)
        )
    }

    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .shadow(elevation = elevation, shape = shape, ambientColor = borderColor, spotColor = borderColor)
            .clip(shape)
            .background(backgroundBrush)
            .border(width = borderWidth, color = borderColor, shape = shape)
            .then(
                if (enabled) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else Modifier
            )
            .testTag(testTag)
            .padding(6.dp)
    ) {
        if (!faceUp || card == null) {
            // Ornate Crimson, Pine & Gold Holiday Card Back
            Text(
                text = "❄",
                fontSize = 9.sp,
                color = HolidayGoldText.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.TopStart)
            )
            Text(
                text = "❄",
                fontSize = 9.sp,
                color = HolidayGoldText.copy(alpha = 0.7f),
                modifier = Modifier.align(Alignment.BottomEnd)
            )
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(text = "🎁", fontSize = 18.sp)
                if (slotLabel.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = slotLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = HolidayGoldText,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            // Festive Ivory Parchment Card Front
            val inkColor = when {
                card.joker -> HolidayEmeraldDark
                card.isRedSuit -> HolidayCrimson
                else -> CardInkDark
            }
            val pts = CameoGameEngine.getCardPoints(card)
            val emblem = CameoGameEngine.getHolidayCardEmblem(card)
            val royalTitle = CameoGameEngine.getHolidayRoyalTitle(card)

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (card.joker) "🎄" else "${card.rank}${card.suit}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = inkColor
                    )
                    Text(
                        text = if (card.joker) "★" else if (card.isRedSuit) "❄" else "🎄",
                        fontSize = 10.sp,
                        color = inkColor
                    )
                }

                val powerBadge = CameoGameEngine.getPowerShortBadge(card)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = emblem,
                        fontSize = if (powerBadge != null) 20.sp else 24.sp,
                        color = inkColor
                    )
                    if (powerBadge != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(HolidayCrimson.copy(alpha = 0.16f))
                                .border(0.8.dp, HolidayCrimson.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = powerBadge,
                                fontSize = 7.sp,
                                fontWeight = FontWeight.Black,
                                color = HolidayCrimson,
                                maxLines = 1
                            )
                        }
                    } else if (royalTitle != null) {
                        Text(
                            text = royalTitle,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = inkColor,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (pts <= 0) HolidayEmeraldDark else Color(0xCCFDE68A))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "${pts}pt",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pts <= 0) HolidayGoldText else CardInkDark
                        )
                    }
                    if (!badgeText.isNullOrBlank()) {
                        Text(
                            text = badgeText,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = HolidayCrimson
                        )
                    } else if (!card.joker) {
                        Text(
                            text = card.rank,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = inkColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MiniOpponentCard(
    card: PlayingCard?,
    revealed: Boolean,
    index: Int,
    targetable: Boolean,
    selected: Boolean = false,
    locked: Boolean = false,
    testTag: String = "opp_card_$index",
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val borderColor = when {
        selected -> HolidayEmerald
        targetable -> HolidayGoldBright
        locked -> HolidayGold.copy(alpha = 0.35f)
        else -> HolidayGold.copy(alpha = 0.7f)
    }
    val borderWidth = when {
        selected -> 2.5.dp
        targetable -> 2.dp
        else -> 1.dp
    }
    val bgBrush = if (revealed && card != null) {
        Brush.linearGradient(listOf(CardIvoryLight, CardIvoryWarm))
    } else {
        Brush.linearGradient(listOf(HolidayCrimsonDeep, Color(0xFF14532D)))
    }

    Box(
        modifier = Modifier
            .width(48.dp)
            .height(62.dp)
            .shadow(if (selected || targetable) 8.dp else 2.dp, shape, spotColor = borderColor)
            .clip(shape)
            .background(bgBrush)
            .border(borderWidth, borderColor, shape)
            .then(
                if (targetable) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
            .testTag(testTag)
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        if (revealed && card != null) {
            val inkColor = if (card.isRedSuit) HolidayCrimson else CardInkDark
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (card.joker) "🎅" else card.rank,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = inkColor
                )
                Text(
                    text = if (card.joker) "0pt" else card.suit,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkColor
                )
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        locked -> "🔒"
                        targetable -> "🎯"
                        else -> "🎄"
                    },
                    fontSize = 12.sp
                )
                Text(
                    text = "#${index + 1}",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = HolidayGoldText
                )
            }
        }
    }
}

@Composable
fun DrawPileCardButton(
    deckCount: Int,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val borderColor = if (enabled) HolidayGoldBright else HolidayGold.copy(alpha = 0.65f)
    Box(
        modifier = Modifier
            .width(82.dp)
            .height(116.dp)
            .shadow(if (enabled) 12.dp else 4.dp, shape, spotColor = HolidayGold)
            .clip(shape)
            .background(Brush.linearGradient(listOf(HolidayCrimsonDeep, HolidayCrimsonDark, Color(0xFF14532D))))
            .border(if (enabled) 2.5.dp else 1.8.dp, borderColor, shape)
            .then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .testTag("draw_pile_button")
            .padding(6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "🎄", fontSize = 18.sp)
            Text(
                text = "CAMEO",
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                color = HolidayGoldText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xCC08121E))
                    .border(1.dp, HolidayGold.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "$deckCount",
                    fontSize = 11.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = HolidayGold
                )
            }
        }
    }
}
