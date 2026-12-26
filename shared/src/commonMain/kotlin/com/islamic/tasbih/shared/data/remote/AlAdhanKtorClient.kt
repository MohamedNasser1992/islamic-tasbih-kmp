package com.islamic.tasbih.shared.data.remote

import com.islamic.tasbih.shared.currentTimeMillis
import com.islamic.tasbih.shared.domain.model.SharedPrayerTimes
import com.islamic.tasbih.shared.domain.util.SharedArabicFormatter
import com.islamic.tasbih.shared.domain.util.SharedPrayerTimeCalculator
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class AlAdhanTimingsResponseDto(
    val code: Int = 0,
    val data: AlAdhanDataDto? = null
)

@Serializable
private data class AlAdhanDataDto(
    val timings: AlAdhanTimingsDto? = null
)

@Serializable
private data class AlAdhanTimingsDto(
    @SerialName("Fajr") val fajr: String = "",
    @SerialName("Sunrise") val sunrise: String = "",
    @SerialName("Dhuhr") val dhuhr: String = "",
    @SerialName("Asr") val asr: String = "",
    @SerialName("Maghrib") val maghrib: String = "",
    @SerialName("Isha") val isha: String = ""
)

class AlAdhanKtorClient(
    private val httpClient: HttpClient = createDefaultHttpClient()
) {
    suspend fun fetchPrayerTimes(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        methodId: Int,
        locationLabel: String
    ): Result<SharedPrayerTimes> = runCatching {
        val dateKey = "${SharedArabicFormatter.formatTwoDigits(date.dayOfMonth)}-" +
            "${SharedArabicFormatter.formatTwoDigits(date.monthNumber)}-${date.year}"
        val response: AlAdhanTimingsResponseDto =
            httpClient.get("https://api.aladhan.com/v1/timings/$dateKey") {
                parameter("latitude", latitude)
                parameter("longitude", longitude)
                if (methodId > 0) {
                    parameter("method", methodId)
                }
            }.body()

        val t = response.data?.timings
            ?: error("Missing timings payload from AlAdhan API")

        SharedPrayerTimes(
            dateKey = dateKey,
            fajr = SharedPrayerTimeCalculator.stripTimezone(t.fajr),
            sunrise = SharedPrayerTimeCalculator.stripTimezone(t.sunrise),
            dhuhr = SharedPrayerTimeCalculator.stripTimezone(t.dhuhr),
            asr = SharedPrayerTimeCalculator.stripTimezone(t.asr),
            maghrib = SharedPrayerTimeCalculator.stripTimezone(t.maghrib),
            isha = SharedPrayerTimeCalculator.stripTimezone(t.isha),
            methodId = methodId,
            locationLabel = locationLabel,
            lastUpdatedMillis = currentTimeMillis()
        )
    }

    companion object {
        fun createDefaultHttpClient(): HttpClient = HttpClient {
            install(ContentNegotiation) {
                json(
                    Json {
                        ignoreUnknownKeys = true
                        isLenient = true
                    }
                )
            }
        }
    }
}
