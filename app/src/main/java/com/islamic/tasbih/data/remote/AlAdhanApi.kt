package com.islamic.tasbih.data.remote

import com.islamic.tasbih.data.remote.dto.AlAdhanGToHResponse
import com.islamic.tasbih.data.remote.dto.AlAdhanTimingsResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface AlAdhanApi {
    /**
     * Fetches daily prayer timings by coordinates.
     * Date format: DD-MM-YYYY.
     * When method is null, AlAdhan automatically selects the regional calculation method.
     */
    @GET("v1/timings/{date}")
    suspend fun getTimings(
        @Path("date") date: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int? = null
    ): AlAdhanTimingsResponse

    /**
     * Fallback endpoint when device location is disabled/unavailable and user picks a city.
     */
    @GET("v1/timingsByCity/{date}")
    suspend fun getTimingsByCity(
        @Path("date") date: String,
        @Query("city") city: String,
        @Query("country") country: String,
        @Query("method") method: Int? = null
    ): AlAdhanTimingsResponse

    /**
     * Converts a Gregorian date (DD-MM-YYYY) to Hijri (Umm al-Qura / HJCoSA).
     */
    @GET("v1/gToH/{date}")
    suspend fun convertGregorianToHijri(
        @Path("date") date: String
    ): AlAdhanGToHResponse
}

