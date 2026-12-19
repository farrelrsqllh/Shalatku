package com.example.shalatku

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class TimingsResponse(val data: TimingsData)
data class TimingsData(val timings: Map<String, String>)

data class QiblaResponse(val data: QiblaData)
data class QiblaData(val latitude: Double, val longitude: Double, val direction: Double)

interface PrayerScheduleApiService {
    @GET("v1/timings/{date}")
    suspend fun getTimings(
        @Path("date") date: String,
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("method") method: Int = 20 // 20 = Kemenag RI (atau 2 = ISNA)
    ): TimingsResponse

    @GET("v1/qibla/{latitude}/{longitude}")
    suspend fun getQibla(
        @Path("latitude") latitude: Double,
        @Path("longitude") longitude: Double
    ): QiblaResponse
}

object AladhanClient {
    val api: PrayerScheduleApiService = Retrofit.Builder()
        .baseUrl("https://api.aladhan.com/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(PrayerScheduleApiService::class.java)
}