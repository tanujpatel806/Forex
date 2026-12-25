package com.example.ui.fx

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.currency.CurrencyCatalog
import com.example.currency.CurrencyFormatter
import com.example.currency.CurrencyInfo
import com.example.currency.ExpressionEvaluator
import com.example.currency.HistoryState
import com.example.currency.RatesStatus
import com.example.ui.theme.FxAmber
import com.example.ui.theme.FxBackground
import com.example.ui.theme.FxBorder
import com.example.ui.theme.FxBorderStrong
import com.example.ui.theme.FxCyan
import com.example.ui.theme.FxEmerald
import com.example.ui.theme.FxEmeraldBright
import com.example.ui.theme.FxOnAccent
import com.example.ui.theme.FxRose
import com.example.ui.theme.FxSurface
import com.example.ui.theme.FxSurfaceElevated
import com.example.ui.theme.FxSurfaceHighlight
import com.example.ui.theme.FxTextMuted
import com.example.ui.theme.FxTextPrimary
import com.example.ui.theme.FxTextSecondary
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ConvertScreen(
    fromCode: String,
    toCode: String,
    amountText: String,
    evaluatedAmount: Double,
    exchangeRate: Double?,
    liveMarketRate: Double? = exchangeRate,
    customRateOverride: Double? = null,
    feePercent: Double,
    status: RatesStatus,
    lastUpdatedText: String,
    historyState: HistoryState,
    onAmountChange: (String) -> Unit,
    onAppendToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onClearAmount: () -> Unit,
    onSwapCurrencies: () -> Unit,
    onOpenFromPicker: () -> Unit,
    onOpenToPicker: () -> Unit,
    onSelectFeePercent: (Double) -> Unit,
    onOpenCustomFee: () -> Unit,
    onOpenCustomRate: () -> Unit = {},
    onClearCustomRate: () -> Unit = {},
    onOpenDataSources: () -> Unit = {},
    onRefresh: () -> Unit,
    onOpenTrendsTab: () -> Unit,
    onToast: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val fromInfo = remember(fromCode) { CurrencyCatalog.getInfo(fromCode) }
    val toInfo = remember(toCode) { CurrencyCatalog.getInfo(toCode) }

    var swapSpinCount by remember { mutableStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapSpinCount * 180f,
        animationSpec = spring(stiffness = 380f),
        label = "swap_rotation"
    )
    var showKeypad by remember { mutableStateOf(false) }

    val grossConverted = if (exchangeRate != null) evaluatedAmount * exchangeRate else null
    val feeAmount = if (grossConverted != null && feePercent > 0.0) {
        grossConverted * (feePercent / 100.0)
    } else 0.0
    val netConverted = grossConverted?.minus(feeAmount)
    val inverseRate = if (exchangeRate != null && exchangeRate > 0.0) 1.0 / exchangeRate else null
    val hasExpr = remember(amountText) { ExpressionEvaluator.hasOperator(amountText) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .testTag("convert_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Brand Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FX Pulse",
                            style = MaterialTheme.typography.headlineMedium,
                            color = FxTextPrimary
                        )
                        Text(
                            text = when (status) {
                                is RatesStatus.Loading -> "Fetching live mid-market rates..."
                                is RatesStatus.Error -> status.message
                                is RatesStatus.Cached -> "Offline cache • $lastUpdatedText"
                                is RatesStatus.Live -> "Updated $lastUpdatedText"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (status is RatesStatus.Cached || status is RatesStatus.Error) FxAmber else FxTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiveStatusBadge(status = status)
                        IconButton(
                            onClick = onOpenDataSources,
                            modifier = Modifier.testTag("data_sources_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = "Data sources and disclaimer",
                                tint = FxTextSecondary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        IconButton(
                            onClick = onRefresh,
                            enabled = status !is RatesStatus.Loading,
                            modifier = Modifier.testTag("refresh_rates_button")
                        ) {
                            if (status is RatesStatus.Loading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = FxEmeraldBright,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh live rates",
                                    tint = FxTextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Stacked From / To Cards with Overlapping Swap Button
            item(key = "converter_cards") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // FROM Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(FxSurface)
                                .border(1.2.dp, FxBorder, RoundedCornerShape(22.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "YOU SEND",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FxTextMuted
                                )
                                if (hasExpr) {
                                    Text(
                                        text = "= ${CurrencyFormatter.formatAmount(evaluatedAmount)} ${fromInfo.code}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = FxCyan
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CurrencySelectorPill(
                                    info = fromInfo,
                                    onClick = onOpenFromPicker,
                                    testTag = "from_currency_button"
                                )

                                BasicTextField(
                                    value = amountText,
                                    onValueChange = { raw ->
                                        val cleaned = raw.filter {
                                            it.isDigit() || it == '.' || it == '+' || it == '-' || it == '*' || it == '/' || it == '×' || it == '÷'
                                        }.take(24)
                                        onAmountChange(cleaned)
                                    },
                                    singleLine = true,
                                    cursorBrush = SolidColor(FxEmeraldBright),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 26.sp,
                                        color = FxTextPrimary,
                                        textAlign = TextAlign.End
                                    ),
                                    decorationBox = { inner ->
                                        Box(
                                            modifier = Modifier.fillMaxWidth(),
                                            contentAlignment = Alignment.CenterEnd
                                        ) {
                                            if (amountText.isEmpty()) {
                                                Text(
                                                    text = "0.00",
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 26.sp,
                                                    color = FxTextMuted.copy(alpha = 0.5f)
                                                )
                                            }
                                            inner()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("amount_input_field")
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${fromInfo.name} (${fromInfo.symbol})",
                                style = MaterialTheme.typography.bodySmall,
                                color = FxTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // TO Card
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            FxEmerald.copy(alpha = 0.14f),
                                            FxSurface
                                        )
                                    )
                                )
                                .border(1.3.dp, FxEmerald.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (feePercent > 0.0) "RECIPIENT GETS (NET)" else "CONVERTED AMOUNT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FxEmeraldBright
                                )
                                if (netConverted != null) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val formatted = "${CurrencyFormatter.formatAmount(netConverted)} ${toInfo.code}"
                                                clipboard.setText(AnnotatedString(formatted))
                                                onToast("Copied $formatted")
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy converted amount",
                                            tint = FxEmeraldBright,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Copy",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = FxEmeraldBright
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CurrencySelectorPill(
                                    info = toInfo,
                                    onClick = onOpenToPicker,
                                    testTag = "to_currency_button"
                                )

                                Text(
                                    text = if (netConverted != null) {
                                        CurrencyFormatter.formatAmount(netConverted)
                                    } else {
                                        "—"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 26.sp,
                                    color = FxEmeraldBright,
                                    textAlign = TextAlign.End,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("converted_amount_text")
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${toInfo.name} (${toInfo.symbol})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FxTextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (feePercent > 0.0 && grossConverted != null) {
                                    Text(
                                        text = "Fee: -${CurrencyFormatter.formatAmount(feeAmount)} ${toInfo.code}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 10.sp,
                                        color = FxRose
                                    )
                                }
                            }
                        }
                    }

                    // Overlapping Circular Swap Button
                    Surface(
                        onClick = {
                            swapSpinCount++
                            onSwapCurrencies()
                        },
                        shape = CircleShape,
                        color = FxEmerald,
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(48.dp)
                            .border(3.dp, FxBackground, CircleShape)
                            .testTag("swap_currencies_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SwapVert,
                                contentDescription = "Swap currencies",
                                tint = FxOnAccent,
                                modifier = Modifier
                                    .size(24.dp)
                                    .rotate(swapRotation)
                            )
                        }
                    }
                }
            }

            // Unit Rate, Custom Override & Inverse Strip
            item(key = "rate_strip") {
                val isCustomRate = customRateOverride != null && fromCode != toCode
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(FxSurfaceElevated.copy(alpha = 0.85f))
                        .border(
                            1.dp,
                            if (isCustomRate) FxCyan.copy(alpha = 0.55f) else FxBorder,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isCustomRate) {
                                    Text(
                                        text = "CUSTOM",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        color = FxOnAccent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(FxCyan)
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                Text(
                                    text = if (exchangeRate != null) {
                                        "1 $fromCode = ${CurrencyFormatter.formatRate(exchangeRate)} $toCode"
                                    } else {
                                        "Mid-market rate unavailable"
                                    },
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCustomRate) FxCyan else FxTextPrimary,
                                    modifier = Modifier.testTag("unit_rate_text")
                                )
                            }
                            if (isCustomRate && liveMarketRate != null && liveMarketRate > 0.0) {
                                val diffPct = ((customRateOverride!! - liveMarketRate) / liveMarketRate) * 100.0
                                val sign = if (diffPct >= 0) "+" else ""
                                Text(
                                    text = "Live: ${CurrencyFormatter.formatRate(liveMarketRate)} ($sign${CurrencyFormatter.formatAmount(diffPct, 2)}%)",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    color = FxTextMuted
                                )
                            } else if (inverseRate != null) {
                                Text(
                                    text = "Inverse: 1 $toCode = ${CurrencyFormatter.formatRate(inverseRate)} $fromCode",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = FxTextMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Toggle Inline Calculator Keypad
                        Surface(
                            onClick = { showKeypad = !showKeypad },
                            shape = RoundedCornerShape(12.dp),
                            color = if (showKeypad) FxEmerald else FxSurfaceHighlight,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .border(1.dp, if (showKeypad) FxEmerald else FxBorderStrong, RoundedCornerShape(12.dp))
                                .testTag("toggle_keypad_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Calculate,
                                    contentDescription = "Toggle calculator keypad",
                                    tint = if (showKeypad) FxOnAccent else FxTextPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (showKeypad) "Hide" else "Calc",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (showKeypad) FxOnAccent else FxTextPrimary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onOpenCustomRate,
                            shape = RoundedCornerShape(10.dp),
                            color = FxCyan.copy(alpha = 0.14f),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .weight(1f)
                                .border(1.dp, FxCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                .testTag("edit_custom_rate_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    tint = FxCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isCustomRate) "Edit Custom Rate" else "Set Official / Custom Rate",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FxCyan,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (isCustomRate) {
                            Surface(
                                onClick = onClearCustomRate,
                                shape = RoundedCornerShape(10.dp),
                                color = FxRose.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .border(1.dp, FxRose.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                    .testTag("clear_custom_rate_button")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Reset",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FxRose
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Inline Calculator Keypad
            item(key = "calc_keypad") {
                AnimatedVisibility(visible = showKeypad) {
                    InlineCalculatorKeypad(
                        onAppend = onAppendToken,
                        onBackspace = onBackspace,
                        onClear = onClearAmount
                    )
                }
            }

            // Quick Amount Chips
            item(key = "quick_amounts") {
                val presets = listOf("10", "50", "100", "500", "1000", "5000")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(presets) { preset ->
                        val active = amountText == preset
                        FilterChip(
                            selected = active,
                            onClick = { onAmountChange(preset) },
                            label = {
                                Text(
                                    text = "${fromInfo.symbol}${preset}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FxEmerald,
                                selectedLabelColor = FxOnAccent,
                                containerColor = FxSurface,
                                labelColor = FxTextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = FxBorder,
                                selectedBorderColor = FxEmerald
                            ),
                            modifier = Modifier.testTag("preset_amount_$preset")
                        )
                    }
                }
            }

            // Bank / Card Fee Estimator Chips
            item(key = "fee_selector") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(FxSurface)
                        .border(1.dp, FxBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "TRANSFER / CARD FEE ESTIMATOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = FxTextMuted
                        )
                        Text(
                            text = if (feePercent == 0.0) "Mid-market (0%)" else "${CurrencyFormatter.formatInputClean(feePercent)}% fee",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (feePercent == 0.0) FxEmeraldBright else FxAmber
                        )
                    }
                    val feeOptions = listOf(0.0, 0.5, 1.0, 2.0, 3.0)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(feeOptions) { pct ->
                            val selected = feePercent == pct
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectFeePercent(pct) },
                                label = {
                                    Text(
                                        text = if (pct == 0.0) "0%" else "${CurrencyFormatter.formatInputClean(pct)}%",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (pct == 0.0) FxEmerald else FxAmber,
                                    selectedLabelColor = FxOnAccent,
                                    containerColor = FxSurfaceElevated,
                                    labelColor = FxTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = FxBorder,
                                    selectedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("fee_chip_${pct.toString().replace('.', '_')}")
                            )
                        }
                        item {
                            val isCustom = feePercent !in feeOptions
                            FilterChip(
                                selected = isCustom,
                                onClick = onOpenCustomFee,
                                label = {
                                    Text(
                                        text = if (isCustom) "${CurrencyFormatter.formatInputClean(feePercent)}%" else "Custom",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FxCyan,
                                    selectedLabelColor = FxOnAccent,
                                    containerColor = FxSurfaceElevated,
                                    labelColor = FxTextSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isCustom,
                                    borderColor = FxBorder,
                                    selectedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.testTag("fee_chip_custom")
                            )
                        }
                    }

                    if (feePercent > 0.0 && grossConverted != null && netConverted != null) {
                        HorizontalDivider(color = FxBorder.copy(alpha = 0.7f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Mid-market value", style = MaterialTheme.typography.bodySmall, color = FxTextMuted)
                            Text(
                                "${CurrencyFormatter.formatAmount(grossConverted)} $toCode",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = FxTextSecondary
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Estimated fee (${CurrencyFormatter.formatInputClean(feePercent)}%)", style = MaterialTheme.typography.bodySmall, color = FxTextMuted)
                            Text(
                                "-${CurrencyFormatter.formatAmount(feeAmount)} $toCode",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = FxRose
                            )
                        }
                    }
                }
            }

            // Mini Historical Sparkline Card
            item(key = "mini_chart") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(FxSurface)
                        .border(1.dp, FxBorder, RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenTrendsTab)
                        .padding(14.dp)
                        .testTag("mini_chart_card"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = FxCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "$fromCode / $toCode Trend",
                                style = MaterialTheme.typography.titleMedium,
                                color = FxTextPrimary
                            )
                        }
                        if (historyState is HistoryState.Success &&
                            historyState.fromCode == fromCode &&
                            historyState.toCode == toCode
                        ) {
                            val isPos = historyState.changePercent >= 0
                            val sign = if (isPos) "+" else ""
                            Text(
                                text = "$sign${CurrencyFormatter.formatAmount(historyState.changePercent, 2)}% (${historyState.timeframe.label})",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isPos) FxEmeraldBright else FxRose
                            )
                        } else {
                            Text(
                                text = "View chart →",
                                style = MaterialTheme.typography.labelSmall,
                                color = FxCyan
                            )
                        }
                    }

                    if (historyState is HistoryState.Success &&
                        historyState.fromCode == fromCode &&
                        historyState.toCode == toCode
                    ) {
                        var dummyIdx by remember { mutableStateOf<Int?>(null) }
                        RateTrendCanvas(
                            points = historyState.points,
                            isPositive = historyState.changePercent >= 0,
                            selectedIndex = dummyIdx,
                            onSelectIndex = { dummyIdx = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(86.dp)
                        )
                    } else if (historyState is HistoryState.Loading) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = FxCyan,
                                strokeWidth = 2.dp
                            )
                        }
                    } else {
                        Text(
                            text = "Tap to explore historical exchange rate trends and conversion tables.",
                            style = MaterialTheme.typography.bodySmall,
                            color = FxTextMuted
                        )
                    }
                }
            }

            // Honest Disclaimer & Official INR Reference Footer
            item(key = "disclaimer_footer") {
                val involvesInr = fromCode == "INR" || toCode == "INR"
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(FxSurface.copy(alpha = 0.85f))
                        .border(1.dp, FxBorder, RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenDataSources)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("disclaimer_footer_card"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = if (involvesInr) FxAmber else FxTextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (involvesInr) {
                            "Indicative mid-market rates (not RBI/FBIL official). Tap for official FBIL & RBI reference links."
                        } else {
                            "Indicative mid-market rates for reference only. Tap for data sources & official links."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = FxTextMuted,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item(key = "bottom_space") {
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CurrencySelectorPill(
    info: CurrencyInfo,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(FxSurfaceElevated)
            .border(1.dp, FxBorderStrong, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CurrencyFlagBadge(info = info, size = 30.dp)
        Text(
            text = info.code,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = FxTextPrimary
        )
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = "Select currency",
            tint = FxTextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun InlineCalculatorKeypad(
    onAppend: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit
) {
    val rows = listOf(
        listOf("7", "8", "9", "÷"),
        listOf("4", "5", "6", "×"),
        listOf("1", "2", "3", "-"),
        listOf(".", "0", "C", "+")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(FxSurface)
            .border(1.dp, FxBorder, RoundedCornerShape(20.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    val isOp = key in listOf("÷", "×", "-", "+")
                    val isClear = key == "C"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                when {
                                    isOp -> FxCyan.copy(alpha = 0.16f)
                                    isClear -> FxRose.copy(alpha = 0.16f)
                                    else -> FxSurfaceElevated
                                }
                            )
                            .border(
                                1.dp,
                                when {
                                    isOp -> FxCyan.copy(alpha = 0.45f)
                                    isClear -> FxRose.copy(alpha = 0.45f)
                                    else -> FxBorder
                                },
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (isClear) onClear() else onAppend(key)
                            }
                            .testTag("keypad_btn_$key"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = key,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isOp -> FxCyan
                                isClear -> FxRose
                                else -> FxTextPrimary
                            }
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FxSurfaceHighlight)
                    .border(1.dp, FxBorder, RoundedCornerShape(12.dp))
                    .clickable { onAppend("00") },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "00",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = FxTextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(FxSurfaceHighlight)
                    .border(1.dp, FxBorder, RoundedCornerShape(12.dp))
                    .clickable(onClick = onBackspace)
                    .testTag("keypad_btn_backspace"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Backspace,
                    contentDescription = "Backspace",
                    tint = FxTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
