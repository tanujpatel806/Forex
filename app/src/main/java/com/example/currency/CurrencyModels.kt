package com.example.currency

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

enum class AppTab(val label: String) {
    CONVERT("Convert"),
    RATES("Rates"),
    TRENDS("Trends")
}

enum class ChartTimeframe(val label: String, val days: Int) {
    D7("7D", 7),
    D30("30D", 30),
    D90("90D", 90)
}

data class CurrencyInfo(
    val code: String,
    val name: String,
    val symbol: String,
    val flag: String
)

@JsonClass(generateAdapter = true)
data class OpenErApiResponse(
    @Json(name = "result") val result: String = "",
    @Json(name = "base_code") val baseCode: String = "",
    @Json(name = "time_last_update_utc") val timeLastUpdateUtc: String = "",
    @Json(name = "time_last_update_unix") val timeLastUpdateUnix: Long = 0L,
    @Json(name = "time_next_update_utc") val timeNextUpdateUtc: String = "",
    @Json(name = "rates") val rates: Map<String, Double> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class FrankfurterTimeseriesResponse(
    @Json(name = "base") val base: String = "",
    @Json(name = "start_date") val startDate: String = "",
    @Json(name = "end_date") val endDate: String = "",
    @Json(name = "rates") val rates: Map<String, Map<String, Double>> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class CachedRatesPayload(
    @Json(name = "base_code") val baseCode: String,
    @Json(name = "time_last_update_utc") val timeLastUpdateUtc: String,
    @Json(name = "time_last_update_unix") val timeLastUpdateUnix: Long,
    @Json(name = "fetched_at_millis") val fetchedAtMillis: Long,
    @Json(name = "rates") val rates: Map<String, Double>
)

data class RateSnapshot(
    val baseCode: String,
    val rates: Map<String, Double>,
    val lastUpdateUtc: String,
    val lastUpdateUnix: Long,
    val fetchedAtMillis: Long,
    val isCached: Boolean
)

data class HistoricalPoint(
    val date: String,
    val rate: Double
)

sealed interface HistoryState {
    data object Idle : HistoryState
    data object Loading : HistoryState
    data class Success(
        val fromCode: String,
        val toCode: String,
        val timeframe: ChartTimeframe,
        val points: List<HistoricalPoint>,
        val high: Double,
        val low: Double,
        val average: Double,
        val changePercent: Double,
        val startDate: String,
        val endDate: String
    ) : HistoryState
    data class Unavailable(val message: String) : HistoryState
}

sealed interface RatesStatus {
    data object Loading : RatesStatus
    data object Live : RatesStatus
    data class Cached(val reason: String) : RatesStatus
    data class Error(val message: String) : RatesStatus
}
