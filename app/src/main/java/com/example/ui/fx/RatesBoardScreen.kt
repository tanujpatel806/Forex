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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.currency.CurrencyCatalog
import com.example.currency.CurrencyFormatter
import com.example.currency.RatesStatus
import com.example.ui.theme.FxAmber
import com.example.ui.theme.FxBorder
import com.example.ui.theme.FxBorderStrong
import com.example.ui.theme.FxEmerald
import com.example.ui.theme.FxEmeraldBright
import com.example.ui.theme.FxOnAccent
import com.example.ui.theme.FxSurface
import com.example.ui.theme.FxSurfaceElevated
import com.example.ui.theme.FxTextMuted
import com.example.ui.theme.FxTextPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun RatesBoardScreen(
    baseCode: String,
    evaluatedAmount: Double,
    rates: Map<String, Double>,
    pinnedCodes: Set<String>,
    status: RatesStatus,
    lastUpdatedText: String,
    onOpenBasePicker: () -> Unit,
    onSelectBaseAmount: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onSelectTargetAndConvert: (String) -> Unit,
    onOpenDataSources: () -> Unit = {},
    onRefresh: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val baseInfo = remember(baseCode) { CurrencyCatalog.getInfo(baseCode) }

    val sortedEntries = remember(rates, searchQuery, pinnedCodes, baseCode) {
        val q = searchQuery.trim().lowercase()
        rates.entries
            .filter { it.key != baseCode }
            .map { (code, rate) -> CurrencyCatalog.getInfo(code) to rate }
            .filter { (info, _) ->
                if (q.isEmpty()) true
                else info.code.lowercase().contains(q) ||
                    info.name.lowercase().contains(q) ||
                    info.symbol.lowercase().contains(q)
            }
            .sortedWith(
                compareByDescending<Pair<com.example.currency.CurrencyInfo, Double>> { it.first.code in pinnedCodes }
                    .thenBy {
                        val idx = CurrencyCatalog.POPULAR_CODES.indexOf(it.first.code)
                        if (idx == -1) 999 else idx
                    }
                    .thenBy { it.first.code }
            )
    }

    val pinnedItems = remember(sortedEntries, pinnedCodes) {
        sortedEntries.filter { it.first.code in pinnedCodes }
    }
    val otherItems = remember(sortedEntries, pinnedCodes) {
        sortedEntries.filter { it.first.code !in pinnedCodes }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .testTag("rates_board_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Live Rates",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FxTextPrimary
                        )
                        Text(
                            text = "${rates.size} currencies • $lastUpdatedText",
                            style = MaterialTheme.typography.bodySmall,
                            color = FxTextMuted
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveStatusBadge(status = status)
                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier.testTag("rates_refresh_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh rates", tint = FxTextPrimary)
                        }
                    }
                }
            }

            // Base Selector & Quick Multiplier
            item(key = "base_controls") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(FxSurface)
                        .border(1.dp, FxBorder, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(FxSurfaceElevated)
                                .border(1.dp, FxBorderStrong, RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenBasePicker)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("rates_base_picker"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CurrencyFlagBadge(info = baseInfo, size = 28.dp)
                            Text(
                                text = baseInfo.code,
                                style = MaterialTheme.typography.titleMedium,
                                color = FxTextPrimary
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Change base currency", tint = FxTextMuted)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "CONVERTING AMOUNT",
                                style = MaterialTheme.typography.labelSmall,
                                color = FxTextMuted
                            )
                            Text(
                                text = "${baseInfo.symbol}${CurrencyFormatter.formatAmount(evaluatedAmount)} ${baseInfo.code}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = FxEmeraldBright
                            )
                        }
                    }

                    val multPresets = listOf("1", "10", "100", "500", "1000")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(multPresets) { amount ->
                            val selected = evaluatedAmount == amount.toDouble()
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectBaseAmount(amount) },
                                label = {
                                    Text(
                                        text = "${baseInfo.symbol}$amount",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FxEmerald,
                                    selectedLabelColor = FxOnAccent,
                                    containerColor = FxSurfaceElevated,
                                    labelColor = FxTextPrimary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = FxBorder,
                                    selectedBorderColor = FxEmerald
                                )
                            )
                        }
                    }
                }
            }

            // Search bar
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter currencies (GBP, Yen, Dirham...)", color = FxTextMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FxTextMuted) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear filter", tint = FxTextMuted)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FxEmerald,
                        unfocusedBorderColor = FxBorder,
                        focusedTextColor = FxTextPrimary,
                        unfocusedTextColor = FxTextPrimary,
                        focusedContainerColor = FxSurface,
                        unfocusedContainerColor = FxSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rates_search_input")
                )
            }

            if (pinnedItems.isNotEmpty()) {
                item(key = "pinned_title") {
                    Text(
                        text = "PINNED WATCHLIST",
                        style = MaterialTheme.typography.labelSmall,
                        color = FxAmber,
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }
                items(pinnedItems, key = { "pin_${it.first.code}" }) { (info, rate) ->
                    RateRowCard(
                        info = info,
                        baseCode = baseCode,
                        unitRate = rate,
                        convertedAmount = evaluatedAmount * rate,
                        isPinned = true,
                        onTogglePin = { onTogglePin(info.code) },
                        onClick = { onSelectTargetAndConvert(info.code) }
                    )
                }
            }

            if (otherItems.isNotEmpty()) {
                item(key = "all_title") {
                    Text(
                        text = "ALL WORLD CURRENCIES (${otherItems.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = FxTextMuted,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
                items(otherItems, key = { "all_${it.first.code}" }) { (info, rate) ->
                    RateRowCard(
                        info = info,
                        baseCode = baseCode,
                        unitRate = rate,
                        convertedAmount = evaluatedAmount * rate,
                        isPinned = false,
                        onTogglePin = { onTogglePin(info.code) },
                        onClick = { onSelectTargetAndConvert(info.code) }
                    )
                }
            }

            item(key = "rates_disclaimer") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(FxSurface.copy(alpha = 0.85f))
                        .border(1.dp, FxBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenDataSources)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("rates_disclaimer_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = FxTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Indicative mid-market rates (not RBI/FBIL official). Tap for sources & official links.",
                        style = MaterialTheme.typography.bodySmall,
                        color = FxTextMuted
                    )
                }
            }

            item(key = "bottom_pad") {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun RateRowCard(
    info: com.example.currency.CurrencyInfo,
    baseCode: String,
    unitRate: Double,
    convertedAmount: Double,
    isPinned: Boolean,
    onTogglePin: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isPinned) FxSurfaceElevated.copy(alpha = 0.92f) else FxSurface)
            .border(
                1.dp,
                if (isPinned) FxAmber.copy(alpha = 0.4f) else FxBorder,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp)
            .testTag("rate_row_${info.code}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CurrencyFlagBadge(info = info, size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = info.code,
                style = MaterialTheme.typography.titleMedium,
                color = FxTextPrimary
            )
            Text(
                text = info.name,
                style = MaterialTheme.typography.bodySmall,
                color = FxTextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${info.symbol}${CurrencyFormatter.formatAmount(convertedAmount)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = FxEmeraldBright
            )
            Text(
                text = "1 $baseCode = ${CurrencyFormatter.formatRate(unitRate)}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                color = FxTextMuted
            )
        }
        IconButton(onClick = onTogglePin) {
            Icon(
                imageVector = if (isPinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                contentDescription = if (isPinned) "Unpin ${info.code}" else "Pin ${info.code}",
                tint = if (isPinned) FxAmber else FxTextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
