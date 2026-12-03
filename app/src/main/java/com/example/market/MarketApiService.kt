package com.example.market

import com.example.data.MarketCoin
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class CoinGeckoMarketDto(
    val id: String,
    val symbol: String,
    val name: String,
    @Json(name = "current_price") val currentPrice: Double?,
    @Json(name = "price_change_percentage_24h") val priceChange24h: Double?,
    @Json(name = "high_24h") val high24h: Double?,
    @Json(name = "low_24h") val low24h: Double?,
    @Json(name = "sparkline_in_7d") val sparklineIn7d: SparklineDto?,
    @Json(name = "last_updated") val lastUpdated: String?
)

@JsonClass(generateAdapter = true)
data class SparklineDto(
    val price: List<Double>?
)

interface CoinGeckoApi {
    @GET("api/v3/coins/markets")
    suspend fun getMarkets(
        @Query("vs_currency") vsCurrency: String = "inr",
        @Query("order") order: String = "market_cap_desc",
        @Query("per_page") perPage: Int = 8,
        @Query("page") page: Int = 1,
        @Query("sparkline") sparkline: Boolean = true,
        @Query("price_change_percentage") priceChangePercentage: String = "24h"
    ): List<CoinGeckoMarketDto>
}

class MarketRepository {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val api: CoinGeckoApi = Retrofit.Builder()
        .baseUrl("https://api.coingecko.com/")
        .client(client)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(CoinGeckoApi::class.java)

    suspend fun fetchLiveInrMarkets(): List<MarketCoin> {
        return api.getMarkets().map { dto ->
            MarketCoin(
                id = dto.id,
                symbol = dto.symbol.uppercase(),
                name = dto.name,
                currentPriceInr = dto.currentPrice ?: 0.0,
                priceChange24hPct = dto.priceChange24h ?: 0.0,
                high24hInr = dto.high24h ?: 0.0,
                low24hInr = dto.low24h ?: 0.0,
                sparkline = dto.sparklineIn7d?.price?.takeLast(24).orEmpty(),
                lastUpdatedIso = dto.lastUpdated ?: "Live"
            )
        }
    }
}

object EducationalIndicators {
    fun computeSma(prices: List<Double>, period: Int = 7): Double? {
        if (prices.size < period) return null
        return prices.takeLast(period).average()
    }

    fun computeRsi(prices: List<Double>, period: Int = 14): Double? {
        if (prices.size <= period) return null
        var gainSum = 0.0
        var lossSum = 0.0
        val recent = prices.takeLast(period + 1)
        for (i in 1 until recent.size) {
            val delta = recent[i] - recent[i - 1]
            if (delta > 0) gainSum += delta else lossSum += -delta
        }
        val avgGain = gainSum / period
        val avgLoss = lossSum / period
        if (avgLoss == 0.0) return 100.0
        val rs = avgGain / avgLoss
        return 100.0 - (100.0 / (1.0 + rs))
    }
}
