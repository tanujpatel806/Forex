package com.example.currency

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CurrencyScreenState(
    val fromCode: String = "USD",
    val toCode: String = "INR",
    val amountText: String = "100",
    val evaluatedAmount: Double = 100.0,
    val feePercent: Double = 0.0,
    val rates: Map<String, Double> = emptyMap(),
    val availableCodes: List<String> = CurrencyCatalog.getAllKnown().map { it.code }.sorted(),
    val pinnedCodes: Set<String> = CurrencyCatalog.DEFAULT_PINNED_CODES.toSet(),
    val status: RatesStatus = RatesStatus.Loading,
    val lastUpdatedText: String = "Syncing...",
    val timeframe: ChartTimeframe = ChartTimeframe.D30,
    val historyState: HistoryState = HistoryState.Idle,
    val activeTab: AppTab = AppTab.CONVERT,
    val customRateOverride: Double? = null,
    val toastMessage: String? = null
) {
    val liveMarketRate: Double?
        get() = if (fromCode == toCode) 1.0 else rates[toCode]

    val currentRate: Double?
        get() = if (fromCode == toCode) 1.0 else (customRateOverride ?: liveMarketRate)
}

class CurrencyViewModel(
    private val repository: CurrencyRepository
) : ViewModel() {

    private val _state = MutableStateFlow(
        run {
            val savedFrom = repository.loadSavedFromCode()
            val savedTo = repository.loadSavedToCode()
            val savedAmount = repository.loadSavedAmount()
            val savedFee = repository.loadSavedFeePercent()
            val savedPinned = repository.loadPinnedCodes()
            val savedCustomRate = repository.loadCustomRateOverride(savedFrom, savedTo)
            val cached = repository.loadCachedSnapshot(savedFrom)
            CurrencyScreenState(
                fromCode = savedFrom,
                toCode = savedTo,
                amountText = savedAmount,
                evaluatedAmount = ExpressionEvaluator.evaluate(savedAmount) ?: 0.0,
                feePercent = savedFee,
                rates = cached?.rates.orEmpty(),
                availableCodes = (cached?.rates?.keys ?: CurrencyCatalog.getAllKnown().map { it.code }).sorted(),
                pinnedCodes = savedPinned,
                status = if (cached != null) RatesStatus.Cached("Cached") else RatesStatus.Loading,
                lastUpdatedText = cached?.lastUpdateUtc ?: "Connecting...",
                customRateOverride = savedCustomRate
            )
        }
    )
    val state: StateFlow<CurrencyScreenState> = _state.asStateFlow()

    private var ratesJob: Job? = null
    private var historyJob: Job? = null

    init {
        refreshRates(showFeedback = false)
        loadHistory()
    }

    fun selectTab(tab: AppTab) {
        _state.update { it.copy(activeTab = tab) }
        if (tab == AppTab.TRENDS && _state.value.historyState is HistoryState.Idle) {
            loadHistory()
        }
    }

    fun setAmountText(raw: String) {
        val evaluated = ExpressionEvaluator.evaluate(raw) ?: 0.0
        _state.update {
            it.copy(
                amountText = raw,
                evaluatedAmount = evaluated.coerceAtLeast(0.0)
            )
        }
        persistPrefs()
    }

    fun appendToken(token: String) {
        val current = _state.value.amountText
        val ops = setOf('+', '-', '*', '/', '×', '÷')
        val next = when {
            token in listOf("+", "-", "×", "÷") && current.isEmpty() -> return
            token in listOf("+", "-", "×", "÷") && current.last() in ops ->
                current.dropLast(1) + token
            token == "." -> {
                val lastSegment = current.takeLastWhile { it !in ops }
                if (lastSegment.contains('.')) current else if (lastSegment.isEmpty()) "${current}0." else "$current."
            }
            current == "0" && token != "." -> token
            else -> (current + token).take(24)
        }
        setAmountText(next)
    }

    fun backspace() {
        val current = _state.value.amountText
        if (current.isEmpty()) return
        setAmountText(current.dropLast(1))
    }

    fun clearAmount() {
        setAmountText("")
    }

    fun selectFromCurrency(code: String) {
        val clean = code.uppercase()
        if (clean == _state.value.fromCode) return
        val cachedForNewBase = repository.loadCachedSnapshot(clean)
        val instantRates = cachedForNewBase?.rates ?: rebaseInMemory(_state.value.rates, clean)

        val savedCustom = repository.loadCustomRateOverride(clean, _state.value.toCode)

        _state.update {
            it.copy(
                fromCode = clean,
                rates = instantRates ?: it.rates,
                status = RatesStatus.Loading,
                customRateOverride = savedCustom
            )
        }
        persistPrefs()
        refreshRates(showFeedback = false)
        loadHistory()
    }

    fun selectToCurrency(code: String) {
        val clean = code.uppercase()
        if (clean == _state.value.toCode) return
        val savedCustom = repository.loadCustomRateOverride(_state.value.fromCode, clean)
        _state.update {
            it.copy(
                toCode = clean,
                customRateOverride = savedCustom
            )
        }
        persistPrefs()
        loadHistory()
    }

    fun selectTargetAndOpenConvert(code: String) {
        val clean = code.uppercase()
        val savedCustom = repository.loadCustomRateOverride(_state.value.fromCode, clean)
        _state.update {
            it.copy(
                toCode = clean,
                activeTab = AppTab.CONVERT,
                customRateOverride = savedCustom
            )
        }
        persistPrefs()
        loadHistory()
    }

    fun swapCurrencies() {
        val prev = _state.value
        val newFrom = prev.toCode
        val newTo = prev.fromCode
        if (newFrom == newTo) return
        val rebased = rebaseInMemory(prev.rates, newFrom) ?: repository.loadCachedSnapshot(newFrom)?.rates
        val invertedCustom = prev.customRateOverride
            ?.takeIf { it > 0.0 }
            ?.let { 1.0 / it }
            ?: repository.loadCustomRateOverride(newFrom, newTo)
        if (prev.customRateOverride != null && invertedCustom != null) {
            repository.saveCustomRateOverride(newFrom, newTo, invertedCustom)
        }
        _state.update {
            it.copy(
                fromCode = newFrom,
                toCode = newTo,
                rates = rebased ?: it.rates,
                customRateOverride = invertedCustom
            )
        }
        persistPrefs()
        refreshRates(showFeedback = false)
        loadHistory()
    }

    fun setCustomRateOverride(rate: Double) {
        val s = _state.value
        if (s.fromCode == s.toCode) return
        if (rate <= 0.0 || !rate.isFinite()) return
        repository.saveCustomRateOverride(s.fromCode, s.toCode, rate)
        _state.update {
            it.copy(
                customRateOverride = rate,
                toastMessage = "Using custom rate: 1 ${s.fromCode} = ${CurrencyFormatter.formatRate(rate)} ${s.toCode}"
            )
        }
    }

    fun clearCustomRateOverride() {
        val s = _state.value
        repository.clearCustomRateOverride(s.fromCode, s.toCode)
        _state.update {
            it.copy(
                customRateOverride = null,
                toastMessage = "Reset to live mid-market rate"
            )
        }
    }

    fun setFeePercent(percent: Double) {
        val clamped = percent.coerceIn(0.0, 25.0)
        _state.update { it.copy(feePercent = clamped) }
        persistPrefs()
    }

    fun togglePin(code: String) {
        val clean = code.uppercase()
        _state.update { current ->
            val updated = if (clean in current.pinnedCodes) {
                current.pinnedCodes - clean
            } else {
                current.pinnedCodes + clean
            }
            current.copy(pinnedCodes = updated)
        }
        persistPrefs()
    }

    fun selectTimeframe(timeframe: ChartTimeframe) {
        if (timeframe == _state.value.timeframe) return
        _state.update { it.copy(timeframe = timeframe) }
        loadHistory()
    }

    fun refreshRates(showFeedback: Boolean = true) {
        val base = _state.value.fromCode
        ratesJob?.cancel()
        ratesJob = viewModelScope.launch {
            _state.update { it.copy(status = RatesStatus.Loading) }
            val result = repository.fetchLiveRates(base)
            result.onSuccess { snapshot ->
                _state.update { curr ->
                    if (curr.fromCode != base) curr
                    else curr.copy(
                        rates = snapshot.rates,
                        availableCodes = snapshot.rates.keys.sorted(),
                        status = RatesStatus.Live,
                        lastUpdatedText = snapshot.lastUpdateUtc,
                        toastMessage = if (showFeedback) "Rates refreshed (${snapshot.rates.size} currencies)" else curr.toastMessage
                    )
                }
            }.onFailure { err ->
                val cached = repository.loadCachedSnapshot(base)
                _state.update { curr ->
                    if (curr.fromCode != base) curr
                    else if (cached != null) {
                        curr.copy(
                            rates = cached.rates,
                            availableCodes = cached.rates.keys.sorted(),
                            status = RatesStatus.Cached("Offline"),
                            lastUpdatedText = cached.lastUpdateUtc,
                            toastMessage = if (showFeedback) "Offline — showing cached rates" else curr.toastMessage
                        )
                    } else {
                        curr.copy(
                            status = RatesStatus.Error(err.localizedMessage ?: "No internet connection"),
                            toastMessage = if (showFeedback) "Could not reach rate server" else curr.toastMessage
                        )
                    }
                }
            }
        }
    }

    fun showToast(message: String) {
        _state.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _state.update { it.copy(toastMessage = null) }
    }

    private fun loadHistory() {
        val from = _state.value.fromCode
        val to = _state.value.toCode
        val tf = _state.value.timeframe
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            _state.update { it.copy(historyState = HistoryState.Loading) }
            val result = repository.fetchHistoricalSeries(from, to, tf)
            _state.update { curr ->
                if (curr.fromCode == from && curr.toCode == to && curr.timeframe == tf) {
                    curr.copy(historyState = result)
                } else curr
            }
        }
    }

    private fun rebaseInMemory(rates: Map<String, Double>, newBase: String): Map<String, Double>? {
        val divisor = rates[newBase] ?: return null
        if (divisor <= 0.0) return null
        return rates.mapValues { (_, v) -> v / divisor }
    }

    private fun persistPrefs() {
        val s = _state.value
        repository.savePreferences(
            fromCode = s.fromCode,
            toCode = s.toCode,
            amountText = s.amountText,
            feePercent = s.feePercent,
            pinnedCodes = s.pinnedCodes
        )
    }
}
