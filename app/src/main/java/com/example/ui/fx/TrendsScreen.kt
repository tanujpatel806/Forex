package com.example.ui.fx

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.currency.ChartTimeframe
import com.example.currency.CurrencyCatalog
import com.example.currency.CurrencyFormatter
import com.example.currency.HistoryState
import com.example.ui.theme.FxBorder
import com.example.ui.theme.FxBorderStrong
import com.example.ui.theme.FxCyan
import com.example.ui.theme.FxEmerald
import com.example.ui.theme.FxEmeraldBright
import com.example.ui.theme.FxOnAccent
import com.example.ui.theme.FxRose
import com.example.ui.theme.FxSurface
import com.example.ui.theme.FxSurfaceElevated
import com.example.ui.theme.FxTextMuted
import com.example.ui.theme.FxTextPrimary
import com.example.ui.theme.FxTextSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun TrendsScreen(
    fromCode: String,
    toCode: String,
    exchangeRate: Double?,
    timeframe: ChartTimeframe,
    historyState: HistoryState,
    onSelectTimeframe: (ChartTimeframe) -> Unit,
    onSwapCurrencies: () -> Unit,
    onOpenFromPicker: () -> Unit,
    onOpenToPicker: () -> Unit
) {
    val fromInfo = remember(fromCode) { CurrencyCatalog.getInfo(fromCode) }
    val toInfo = remember(toCode) { CurrencyCatalog.getInfo(toCode) }
    var scrubbedIndex by remember(historyState) { mutableStateOf<Int?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .testTag("trends_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column {
                    Text(
                        text = "Rate Trends",
                        style = MaterialTheme.typography.headlineMedium,
                        color = FxTextPrimary
                    )
                    Text(
                        text = "Historical exchange chart & quick conversion chart",
                        style = MaterialTheme.typography.bodySmall,
                        color = FxTextMuted
                    )
                }
            }

            // Pair Selector Row
            item(key = "pair_selector") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PairChipButton(
                        flag = fromInfo.flag,
                        code = fromInfo.code,
                        onClick = onOpenFromPicker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trends_from_button")
                    )

                    Surface(
                        onClick = onSwapCurrencies,
                        shape = CircleShape,
                        color = FxSurfaceElevated,
                        modifier = Modifier
                            .size(48.dp)
                            .border(1.dp, FxBorderStrong, CircleShape)
                            .testTag("trends_swap_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = "Swap pair",
                                tint = FxEmeraldBright
                            )
                        }
                    }

                    PairChipButton(
                        flag = toInfo.flag,
                        code = toInfo.code,
                        onClick = onOpenToPicker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("trends_to_button")
                    )
                }
            }

            // Main Chart Card
            item(key = "chart_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(FxSurface)
                        .border(1.2.dp, FxBorder, RoundedCornerShape(22.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Timeframe Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val activePoint = if (historyState is HistoryState.Success && scrubbedIndex != null) {
                                historyState.points.getOrNull(scrubbedIndex!!)
                            } else null
                            val displayRate = activePoint?.rate ?: exchangeRate
                            Text(
                                text = if (displayRate != null) {
                                    "1 $fromCode = ${CurrencyFormatter.formatRate(displayRate)} $toCode"
                                } else {
                                    "$fromCode / $toCode"
                                },
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = FxTextPrimary
                            )
                            Text(
                                text = activePoint?.date?.let { "Rate on $it" } ?: "Current mid-market rate",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (activePoint != null) FxCyan else FxTextMuted
                            )
                        }

                        if (historyState is HistoryState.Success) {
                            val isPos = historyState.changePercent >= 0
                            val sign = if (isPos) "+" else ""
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background((if (isPos) FxEmerald else FxRose).copy(alpha = 0.16f))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPos) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                                    contentDescription = null,
                                    tint = if (isPos) FxEmeraldBright else FxRose,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "$sign${CurrencyFormatter.formatAmount(historyState.changePercent, 2)}%",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPos) FxEmeraldBright else FxRose
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(FxSurfaceElevated)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ChartTimeframe.entries.forEach { tf ->
                            val selected = tf == timeframe
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) FxEmerald else Color.Transparent)
                                    .clickable { onSelectTimeframe(tf) }
                                    .testTag("timeframe_${tf.label}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tf.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) FxOnAccent else FxTextSecondary
                                )
                            }
                        }
                    }

                    when (historyState) {
                        is HistoryState.Loading, HistoryState.Idle -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = FxEmeraldBright, strokeWidth = 2.5.dp)
                            }
                        }

                        is HistoryState.Unavailable -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(FxSurfaceElevated)
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = historyState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FxTextMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        is HistoryState.Success -> {
                            RateTrendCanvas(
                                points = historyState.points,
                                isPositive = historyState.changePercent >= 0,
                                selectedIndex = scrubbedIndex,
                                onSelectIndex = { scrubbedIndex = it },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(historyState.startDate, fontSize = 10.sp, color = FxTextMuted, fontFamily = JetBrainsMonoFontFamily)
                                Text("Drag chart to inspect", fontSize = 10.sp, color = FxTextMuted)
                                Text(historyState.endDate, fontSize = 10.sp, color = FxTextMuted, fontFamily = JetBrainsMonoFontFamily)
                            }
                        }
                    }
                }
            }

            // Period Stats Row
            if (historyState is HistoryState.Success) {
                item(key = "period_stats") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatMetricCard("HIGH", CurrencyFormatter.formatRate(historyState.high), FxEmeraldBright, Modifier.weight(1f))
                        StatMetricCard("LOW", CurrencyFormatter.formatRate(historyState.low), FxRose, Modifier.weight(1f))
                        StatMetricCard("AVERAGE", CurrencyFormatter.formatRate(historyState.average), FxCyan, Modifier.weight(1f))
                    }
                }
            }

            // Quick Reference Conversion Table
            if (exchangeRate != null && exchangeRate > 0.0) {
                item(key = "conversion_table") {
                    val amounts = listOf(1.0, 5.0, 10.0, 25.0, 50.0, 100.0, 500.0, 1000.0, 5000.0)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(FxSurface)
                            .border(1.dp, FxBorder, RoundedCornerShape(20.dp))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "QUICK CONVERSION TABLE ($fromCode → $toCode)",
                            style = MaterialTheme.typography.labelSmall,
                            color = FxEmeraldBright
                        )
                        amounts.forEachIndexed { idx, amt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${fromInfo.symbol}${CurrencyFormatter.formatAmount(amt, if (amt < 10) 0 else 0)} $fromCode",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    color = FxTextSecondary
                                )
                                Text(
                                    text = "${toInfo.symbol}${CurrencyFormatter.formatAmount(amt * exchangeRate)} $toCode",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FxTextPrimary
                                )
                            }
                            if (idx != amounts.lastIndex) {
                                HorizontalDivider(color = FxBorder.copy(alpha = 0.55f))
                            }
                        }
                    }
                }
            }

            item(key = "bottom_space") {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun PairChipButton(
    flag: String,
    code: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FxSurface)
            .border(1.dp, FxBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = flag, fontSize = 20.sp)
            Text(text = code, style = MaterialTheme.typography.titleMedium, color = FxTextPrimary)
        }
        Icon(Icons.Default.ArrowDropDown, contentDescription = "Select currency", tint = FxTextMuted)
    }
}

@Composable
private fun StatMetricCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(FxSurface)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = FxTextPrimary,
            maxLines = 1
        )
    }
}
