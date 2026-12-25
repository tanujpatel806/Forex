package com.example.currency

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface OpenErApiService {
    @GET("v6/latest/{base}")
    suspend fun getLatestRates(
        @Path("base") baseCurrency: String
    ): OpenErApiResponse
}

interface FrankfurterApiService {
    @GET("{range}")
    suspend fun getHistoricalRates(
        @Path(value = "range", encoded = true) dateRange: String,
        @Query("from") fromCurrency: String,
        @Query("to") toCurrency: String
    ): FrankfurterTimeseriesResponse
}
