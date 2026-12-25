package com.example.currency

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

class CurrencyRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val cacheAdapter = moshi.adapter(CachedRatesPayload::class.java)

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val openErApi: OpenErApiService = Retrofit.Builder()
        .baseUrl("https://open.er-api.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenErApiService::class.java)

    private val frankfurterApi: FrankfurterApiService = Retrofit.Builder()
        .baseUrl("https://api.frankfurter.app/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(FrankfurterApiService::class.java)

    fun loadSavedFromCode(): String =
        prefs.getString(KEY_FROM_CODE, "USD")?.uppercase(Locale.US)?.takeIf { it.length == 3 } ?: "USD"

    fun loadSavedToCode(): String =
        prefs.getString(KEY_TO_CODE, "INR")?.uppercase(Locale.US)?.takeIf { it.length == 3 } ?: "INR"

    fun loadSavedAmount(): String =
        prefs.getString(KEY_AMOUNT, "100")?.takeIf { it.isNotBlank() } ?: "100"

    fun loadSavedFeePercent(): Double =
        prefs.getString(KEY_FEE_PERCENT, "0.0")?.toDoubleOrNull()?.coerceIn(0.0, 25.0) ?: 0.0

    fun loadPinnedCodes(): Set<String> {
        val saved = prefs.getStringSet(KEY_PINNED_CODES, null)
        return if (saved.isNullOrEmpty()) CurrencyCatalog.DEFAULT_PINNED_CODES.toSet() else saved.toSet()
    }

    fun savePreferences(
        fromCode: String,
        toCode: String,
        amountText: String,
        feePercent: Double,
        pinnedCodes: Set<String>
    ) {
        prefs.edit()
            .putString(KEY_FROM_CODE, fromCode.uppercase(Locale.US))
            .putString(KEY_TO_CODE, toCode.uppercase(Locale.US))
            .putString(KEY_AMOUNT, amountText.take(32))
            .putString(KEY_FEE_PERCENT, feePercent.coerceIn(0.0, 25.0).toString())
            .putStringSet(KEY_PINNED_CODES, pinnedCodes)
            .apply()
    }

    fun loadCachedSnapshot(baseCode: String): RateSnapshot? {
        val cleanBase = baseCode.uppercase(Locale.US)
        val exactJson = prefs.getString(cacheKey(cleanBase), null)
        if (!exactJson.isNullOrBlank()) {
            parseCachedJson(exactJson)?.let { return it }
        }
        // Fallback: rebase from last cached snapshot (typically USD)
        val lastBase = prefs.getString(KEY_LAST_CACHED_BASE, null) ?: return null
        val fallbackJson = prefs.getString(cacheKey(lastBase), null) ?: return null
        val fallback = parseCachedJson(fallbackJson) ?: return null
        val divisor = fallback.rates[cleanBase] ?: return null
        if (divisor <= 0.0) return null
        val rebased = fallback.rates.mapValues { (_, rate) -> rate / divisor }
        return fallback.copy(baseCode = cleanBase, rates = rebased, isCached = true)
    }

    suspend fun fetchLiveRates(baseCode: String): Result<RateSnapshot> {
        val cleanBase = baseCode.uppercase(Locale.US)
        return try {
            val response = openErApi.getLatestRates(cleanBase)
            if (response.result != "success" || response.rates.isEmpty()) {
                return Result.failure(IllegalStateException("Live rate service returned an unexpected response."))
            }
            val now = System.currentTimeMillis()
            val normalizedRates = response.rates.mapKeys { it.key.uppercase(Locale.US) }
                .toMutableMap()
                .apply { put(cleanBase, 1.0) }

            val payload = CachedRatesPayload(
                baseCode = cleanBase,
                timeLastUpdateUtc = response.timeLastUpdateUtc,
                timeLastUpdateUnix = response.timeLastUpdateUnix,
                fetchedAtMillis = now,
                rates = normalizedRates
            )
            persistCache(payload)
            Result.success(
                RateSnapshot(
                    baseCode = cleanBase,
                    rates = normalizedRates,
                    lastUpdateUtc = formatReadableUtc(response.timeLastUpdateUtc, response.timeLastUpdateUnix),
                    lastUpdateUnix = response.timeLastUpdateUnix,
                    fetchedAtMillis = now,
                    isCached = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchHistoricalSeries(
        fromCode: String,
        toCode: String,
        timeframe: ChartTimeframe
    ): HistoryState {
        val from = fromCode.uppercase(Locale.US)
        val to = toCode.uppercase(Locale.US)
        if (from == to) {
            return HistoryState.Unavailable("Select two different currencies to view rate history.")
        }
        return try {
            val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
            val endStr = isoFormat.format(calendar.time)
            calendar.add(Calendar.DAY_OF_YEAR, -timeframe.days)
            val startStr = isoFormat.format(calendar.time)

            val response = frankfurterApi.getHistoricalRates(
                dateRange = "$startStr..$endStr",
                fromCurrency = from,
                toCurrency = to
            )
            val points = response.rates.entries
                .sortedBy { it.key }
                .mapNotNull { (date, values) ->
                    val rate = values[to] ?: values[to.lowercase(Locale.US)]
                    if (rate != null && rate > 0.0) HistoricalPoint(date = date, rate = rate) else null
                }

            if (points.size < 2) {
                return HistoryState.Unavailable(
                    "Historical ECB series is unavailable for $from/$to. Live spot rate is still active."
                )
            }
            val firstRate = points.first().rate
            val lastRate = points.last().rate
            val high = points.maxOf { it.rate }
            val low = points.minOf { it.rate }
            val avg = points.map { it.rate }.average()
            val changePct = if (firstRate > 0.0) ((lastRate - firstRate) / firstRate) * 100.0 else 0.0

            HistoryState.Success(
                fromCode = from,
                toCode = to,
                timeframe = timeframe,
                points = points,
                high = high,
                low = low,
                average = avg,
                changePercent = changePct,
                startDate = points.first().date,
                endDate = points.last().date
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            HistoryState.Unavailable(
                "Historical chart isn't available for $from/$to right now (ECB covers ~31 major currencies)."
            )
        }
    }

    private fun persistCache(payload: CachedRatesPayload) {
        val json = cacheAdapter.toJson(payload)
        prefs.edit()
            .putString(cacheKey(payload.baseCode), json)
            .putString(KEY_LAST_CACHED_BASE, payload.baseCode)
            .apply()
    }

    private fun parseCachedJson(json: String): RateSnapshot? {
        return try {
            val payload = cacheAdapter.fromJson(json) ?: return null
            if (payload.rates.isEmpty()) return null
            RateSnapshot(
                baseCode = payload.baseCode,
                rates = payload.rates,
                lastUpdateUtc = formatReadableUtc(payload.timeLastUpdateUtc, payload.timeLastUpdateUnix),
                lastUpdateUnix = payload.timeLastUpdateUnix,
                fetchedAtMillis = payload.fetchedAtMillis,
                isCached = true
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun formatReadableUtc(rawUtc: String, unixSeconds: Long): String {
        if (unixSeconds > 0L) {
            val out = SimpleDateFormat("MMM d, HH:mm 'UTC'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }
            return out.format(unixSeconds * 1000L)
        }
        return rawUtc.take(22).ifBlank { "Just now" }
    }

    fun loadCustomRateOverride(fromCode: String, toCode: String): Double? {
        val key = customRateKey(fromCode, toCode)
        val raw = prefs.getString(key, null) ?: return null
        return raw.toDoubleOrNull()?.takeIf { it > 0.0 && it.isFinite() }
    }

    fun saveCustomRateOverride(fromCode: String, toCode: String, rate: Double) {
        if (rate <= 0.0 || !rate.isFinite()) return
        prefs.edit()
            .putString(customRateKey(fromCode, toCode), rate.toString())
            .apply()
    }

    fun clearCustomRateOverride(fromCode: String, toCode: String) {
        prefs.edit()
            .remove(customRateKey(fromCode, toCode))
            .apply()
    }

    private fun customRateKey(fromCode: String, toCode: String) =
        "custom_rate_${fromCode.uppercase(Locale.US)}_${toCode.uppercase(Locale.US)}"

    private fun cacheKey(base: String) = "rates_cache_${base.uppercase(Locale.US)}"

    private companion object {
        const val PREFS_NAME = "fx_pulse_prefs"
        const val KEY_FROM_CODE = "from_code"
        const val KEY_TO_CODE = "to_code"
        const val KEY_AMOUNT = "last_amount"
        const val KEY_FEE_PERCENT = "fee_percent"
        const val KEY_PINNED_CODES = "pinned_codes"
        const val KEY_LAST_CACHED_BASE = "last_cached_base"
    }
}
