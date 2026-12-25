package com.example.ui.fx

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.currency.CurrencyCatalog
import com.example.currency.CurrencyFormatter
import com.example.currency.CurrencyInfo
import com.example.currency.HistoricalPoint
import com.example.currency.RatesStatus
import com.example.ui.theme.FxAmber
import com.example.ui.theme.FxBackground
import com.example.ui.theme.FxBorder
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
import kotlin.math.roundToInt

@Composable
fun FxAtmosphereBackground(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(color = FxBackground)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(FxEmerald.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(FxCyan.copy(alpha = 0.11f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.3f),
                        radius = size.maxDimension * 0.45f
                    )
                )
            }
    )
}

@Composable
fun CurrencyFlagBadge(
    info: CurrencyInfo,
    size: Dp = 40.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(FxSurfaceHighlight)
            .border(1.dp, FxBorder, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = info.flag,
            fontSize = (size.value * 0.52f).sp
        )
    }
}

@Composable
fun LiveStatusBadge(
    status: RatesStatus,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    val (dotColor, bgColor, label) = when (status) {
        is RatesStatus.Live -> Triple(FxEmeraldBright, FxEmerald.copy(alpha = 0.16f), "LIVE")
        is RatesStatus.Loading -> Triple(FxCyan, FxCyan.copy(alpha = 0.16f), "SYNCING")
        is RatesStatus.Cached -> Triple(FxAmber, FxAmber.copy(alpha = 0.16f), "CACHED")
        is RatesStatus.Error -> Triple(FxRose, FxRose.copy(alpha = 0.16f), "OFFLINE")
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .alpha(if (status is RatesStatus.Live || status is RatesStatus.Loading) pulseAlpha else 1f)
                .clip(CircleShape)
                .background(dotColor)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = dotColor
        )
    }
}

@Composable
fun RateTrendCanvas(
    points: List<HistoricalPoint>,
    isPositive: Boolean,
    selectedIndex: Int?,
    onSelectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    if (points.size < 2) return
    val lineColor = if (isPositive) FxEmeraldBright else FxRose
    val minRate = remember(points) { points.minOf { it.rate } }
    val maxRate = remember(points) { points.maxOf { it.rate } }
    val range = (maxRate - minRate).coerceAtLeast(minRate * 0.0001).coerceAtLeast(1e-6)

    Box(
        modifier = modifier
            .pointerInput(points) {
                detectTapGestures { offset ->
                    val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                        .roundToInt()
                        .coerceIn(0, points.lastIndex)
                    onSelectIndex(idx)
                }
            }
            .pointerInput(points) {
                detectHorizontalDragGestures(
                    onDragEnd = { onSelectIndex(null) },
                    onDragCancel = { onSelectIndex(null) }
                ) { change, _ ->
                    change.consume()
                    val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                        .roundToInt()
                        .coerceIn(0, points.lastIndex)
                    onSelectIndex(idx)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val padTop = 14.dp.toPx()
            val padBottom = 14.dp.toPx()
            val chartHeight = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val stepX = size.width / (points.size - 1).toFloat()

            // Subtle horizontal grid lines
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 10f), 0f)
            for (i in 0..2) {
                val y = padTop + chartHeight * (i / 2f)
                drawLine(
                    color = FxBorder.copy(alpha = 0.7f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = idx * stepX
                val normalized = ((pt.rate - minRate) / range).toFloat()
                val y = padTop + chartHeight * (1f - normalized)
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    val prev = coords[i - 1]
                    val curr = coords[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, size.height)
                lineTo(coords.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                    startY = padTop,
                    endY = size.height
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Active scrubber or latest point dot
            val activeIdx = selectedIndex?.coerceIn(0, coords.lastIndex) ?: coords.lastIndex
            val activePt = coords[activeIdx]
            if (selectedIndex != null) {
                drawLine(
                    color = FxTextMuted.copy(alpha = 0.65f),
                    start = Offset(activePt.x, 0f),
                    end = Offset(activePt.x, size.height),
                    strokeWidth = 1.2.dp.toPx(),
                    pathEffect = dash
                )
            }
            drawCircle(
                color = lineColor.copy(alpha = 0.28f),
                radius = 10.dp.toPx(),
                center = activePt
            )
            drawCircle(
                color = lineColor,
                radius = 4.5.dp.toPx(),
                center = activePt
            )
            drawCircle(
                color = FxBackground,
                radius = 2.dp.toPx(),
                center = activePt
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CurrencyPickerSheet(
    title: String,
    availableCodes: List<String>,
    selectedCode: String,
    pinnedCodes: Set<String>,
    baseRates: Map<String, Double>,
    baseCode: String,
    onSelect: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }

    val allCurrencies = remember(availableCodes) {
        availableCodes.map { CurrencyCatalog.getInfo(it) }
            .sortedBy { it.code }
    }

    val filtered = remember(allCurrencies, searchQuery, pinnedCodes) {
        val q = searchQuery.trim().lowercase()
        val matches = if (q.isEmpty()) {
            allCurrencies
        } else {
            allCurrencies.filter {
                it.code.lowercase().contains(q) ||
                    it.name.lowercase().contains(q) ||
                    it.symbol.lowercase().contains(q)
            }
        }
        matches.sortedWith(
            compareByDescending<CurrencyInfo> { it.code in pinnedCodes }
                .thenBy { CurrencyCatalog.POPULAR_CODES.indexOf(it.code).let { idx -> if (idx == -1) 999 else idx } }
                .thenBy { it.code }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = FxSurface,
        contentColor = FxTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(540.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = FxTextPrimary
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("picker_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = FxTextMuted)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search code or currency (e.g., INR, Euro)", color = FxTextMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = FxTextMuted) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear search", tint = FxTextMuted)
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
                    focusedContainerColor = FxSurfaceElevated,
                    unfocusedContainerColor = FxSurfaceElevated
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("currency_search_input")
            )

            if (searchQuery.isBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(CurrencyCatalog.POPULAR_CODES.filter { it in availableCodes }) { code ->
                        val info = CurrencyCatalog.getInfo(code)
                        val isSel = code == selectedCode
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (isSel) FxEmerald else FxSurfaceElevated)
                                .border(1.dp, if (isSel) FxEmerald else FxBorder, RoundedCornerShape(50))
                                .clickable {
                                    onSelect(code)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = "${info.flag} ${info.code}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSel) FxOnAccent else FxTextPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.code }) { info ->
                    val isSelected = info.code == selectedCode
                    val isPinned = info.code in pinnedCodes
                    val rate = baseRates[info.code]

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isSelected) FxEmerald.copy(alpha = 0.14f) else FxSurfaceElevated.copy(alpha = 0.7f)
                            )
                            .border(
                                1.dp,
                                if (isSelected) FxEmerald.copy(alpha = 0.6f) else Color.Transparent,
                                RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onSelect(info.code)
                                onDismiss()
                            }
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                            .testTag("picker_currency_${info.code}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CurrencyFlagBadge(info = info, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = info.code,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = FxTextPrimary
                                )
                                Text(
                                    text = info.symbol,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FxEmeraldBright
                                )
                            }
                            Text(
                                text = info.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = FxTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (rate != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = CurrencyFormatter.formatRate(rate),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FxTextSecondary
                                )
                                Text(
                                    text = "per 1 $baseCode",
                                    fontSize = 9.sp,
                                    color = FxTextMuted
                                )
                            }
                        }
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = FxEmeraldBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = { onTogglePin(info.code) }) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                contentDescription = if (isPinned) "Unpin ${info.code}" else "Pin ${info.code}",
                                tint = if (isPinned) FxAmber else FxTextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomFeeDialog(
    currentFeePercent: Double,
    onApply: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember {
        mutableStateOf(
            if (currentFeePercent == 0.0) "" else CurrencyFormatter.formatInputClean(currentFeePercent)
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = FxSurface,
        title = { Text("Bank / Card Fee (%)", color = FxTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a foreign transaction fee or exchange spread to calculate your net amount.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FxTextMuted
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) text = cleaned
                    },
                    placeholder = { Text("e.g., 1.75", color = FxTextMuted) },
                    suffix = { Text("%", color = FxEmeraldBright, fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FxEmerald,
                        unfocusedBorderColor = FxBorder,
                        focusedTextColor = FxTextPrimary,
                        unfocusedTextColor = FxTextPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_fee_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = text.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 0.0
                    onApply(value)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = FxEmerald, contentColor = FxOnAccent),
                modifier = Modifier.testTag("custom_fee_apply_button")
            ) {
                Text("Apply", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = FxTextMuted)
            }
        }
    )
}
