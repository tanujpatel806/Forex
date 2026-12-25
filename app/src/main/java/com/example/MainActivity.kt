package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.CurrencyExchange
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.currency.AppTab
import com.example.currency.CurrencyRepository
import com.example.currency.CurrencyViewModel
import com.example.ui.fx.ConvertScreen
import com.example.ui.fx.CurrencyPickerSheet
import com.example.ui.fx.CustomFeeDialog
import com.example.ui.fx.CustomRateOverrideDialog
import com.example.ui.fx.DataSourcesDialog
import com.example.ui.fx.FxAtmosphereBackground
import com.example.ui.fx.RatesBoardScreen
import com.example.ui.fx.TrendsScreen
import com.example.ui.theme.FxBorder
import com.example.ui.theme.FxEmerald
import com.example.ui.theme.FxEmeraldBright
import com.example.ui.theme.FxOnAccent
import com.example.ui.theme.FxPulseTheme
import com.example.ui.theme.FxSurface
import com.example.ui.theme.FxTextMuted
import com.example.ui.theme.FxTextPrimary
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FxPulseTheme {
                FxPulseApp()
            }
        }
    }
}

private enum class PickerTarget {
    FROM,
    TO
}

@Composable
private fun FxPulseApp() {
    val vm: CurrencyViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                CurrencyViewModel(CurrencyRepository(app))
            }
        }
    )

    val state by vm.state.collectAsStateWithLifecycle()
    var activePicker by remember { mutableStateOf<PickerTarget?>(null) }
    var showCustomFeeDialog by remember { mutableStateOf(false) }
    var showCustomRateDialog by remember { mutableStateOf(false) }
    var showDataSourcesDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = state.activeTab != AppTab.CONVERT) {
        vm.selectTab(AppTab.CONVERT)
    }

    LaunchedEffect(state.toastMessage) {
        if (state.toastMessage != null) {
            delay(2400L)
            vm.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        FxAtmosphereBackground()

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                NavigationBar(
                    containerColor = FxSurface.copy(alpha = 0.96f),
                    contentColor = FxTextPrimary,
                    windowInsets = WindowInsets.navigationBars,
                    modifier = Modifier.border(0.5.dp, FxBorder)
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab
                        val icon = when (tab) {
                            AppTab.CONVERT -> if (selected) Icons.Filled.CurrencyExchange else Icons.Outlined.CurrencyExchange
                            AppTab.RATES -> if (selected) Icons.Filled.ViewList else Icons.Outlined.ViewList
                            AppTab.TRENDS -> if (selected) Icons.Filled.ShowChart else Icons.Outlined.ShowChart
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { vm.selectTab(tab) },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = FxOnAccent,
                                selectedTextColor = FxEmeraldBright,
                                indicatorColor = FxEmerald,
                                unselectedIconColor = FxTextMuted,
                                unselectedTextColor = FxTextMuted
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (state.activeTab) {
                    AppTab.CONVERT -> {
                        ConvertScreen(
                            fromCode = state.fromCode,
                            toCode = state.toCode,
                            amountText = state.amountText,
                            evaluatedAmount = state.evaluatedAmount,
                            exchangeRate = state.currentRate,
                            liveMarketRate = state.liveMarketRate,
                            customRateOverride = state.customRateOverride,
                            feePercent = state.feePercent,
                            status = state.status,
                            lastUpdatedText = state.lastUpdatedText,
                            historyState = state.historyState,
                            onAmountChange = { vm.setAmountText(it) },
                            onAppendToken = { vm.appendToken(it) },
                            onBackspace = { vm.backspace() },
                            onClearAmount = { vm.clearAmount() },
                            onSwapCurrencies = { vm.swapCurrencies() },
                            onOpenFromPicker = { activePicker = PickerTarget.FROM },
                            onOpenToPicker = { activePicker = PickerTarget.TO },
                            onSelectFeePercent = { vm.setFeePercent(it) },
                            onOpenCustomFee = { showCustomFeeDialog = true },
                            onOpenCustomRate = { showCustomRateDialog = true },
                            onClearCustomRate = { vm.clearCustomRateOverride() },
                            onOpenDataSources = { showDataSourcesDialog = true },
                            onRefresh = { vm.refreshRates(showFeedback = true) },
                            onOpenTrendsTab = { vm.selectTab(AppTab.TRENDS) },
                            onToast = { vm.showToast(it) }
                        )
                    }

                    AppTab.RATES -> {
                        RatesBoardScreen(
                            baseCode = state.fromCode,
                            evaluatedAmount = state.evaluatedAmount,
                            rates = state.rates,
                            pinnedCodes = state.pinnedCodes,
                            status = state.status,
                            lastUpdatedText = state.lastUpdatedText,
                            onOpenBasePicker = { activePicker = PickerTarget.FROM },
                            onSelectBaseAmount = { vm.setAmountText(it) },
                            onTogglePin = { vm.togglePin(it) },
                            onSelectTargetAndConvert = { vm.selectTargetAndOpenConvert(it) },
                            onOpenDataSources = { showDataSourcesDialog = true },
                            onRefresh = { vm.refreshRates(showFeedback = true) }
                        )
                    }

                    AppTab.TRENDS -> {
                        TrendsScreen(
                            fromCode = state.fromCode,
                            toCode = state.toCode,
                            exchangeRate = state.currentRate,
                            timeframe = state.timeframe,
                            historyState = state.historyState,
                            onSelectTimeframe = { vm.selectTimeframe(it) },
                            onSwapCurrencies = { vm.swapCurrencies() },
                            onOpenFromPicker = { activePicker = PickerTarget.FROM },
                            onOpenToPicker = { activePicker = PickerTarget.TO }
                        )
                    }
                }
            }
        }

        // Toast pill
        AnimatedVisibility(
            visible = state.toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(FxSurface.copy(alpha = 0.96f))
                    .border(1.dp, FxEmerald.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = state.toastMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = FxTextPrimary
                )
            }
        }

        // Currency Picker Modal Sheet
        activePicker?.let { target ->
            CurrencyPickerSheet(
                title = if (target == PickerTarget.FROM) "Select Base Currency" else "Select Target Currency",
                availableCodes = state.availableCodes,
                selectedCode = if (target == PickerTarget.FROM) state.fromCode else state.toCode,
                pinnedCodes = state.pinnedCodes,
                baseRates = state.rates,
                baseCode = state.fromCode,
                onSelect = { code ->
                    if (target == PickerTarget.FROM) vm.selectFromCurrency(code)
                    else vm.selectToCurrency(code)
                },
                onTogglePin = { vm.togglePin(it) },
                onDismiss = { activePicker = null }
            )
        }

        // Custom Fee Dialog
        if (showCustomFeeDialog) {
            CustomFeeDialog(
                currentFeePercent = state.feePercent,
                onApply = { vm.setFeePercent(it) },
                onDismiss = { showCustomFeeDialog = false }
            )
        }

        // Custom Rate Override Dialog
        if (showCustomRateDialog) {
            CustomRateOverrideDialog(
                fromCode = state.fromCode,
                toCode = state.toCode,
                liveRate = state.liveMarketRate,
                currentCustomRate = state.customRateOverride,
                onApply = { vm.setCustomRateOverride(it) },
                onResetToLive = { vm.clearCustomRateOverride() },
                onDismiss = { showCustomRateDialog = false }
            )
        }

        // Data Sources & Official Reference Links Dialog
        if (showDataSourcesDialog) {
            DataSourcesDialog(
                lastUpdatedText = state.lastUpdatedText,
                onToast = { vm.showToast(it) },
                onDismiss = { showDataSourcesDialog = false }
            )
        }
    }
}
