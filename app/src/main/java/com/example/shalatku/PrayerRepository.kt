package com.example.shalatku.data

import com.example.shalatku.AladhanClient
import com.example.shalatku.Prayer
import com.example.shalatku.RetrofitClient
import com.example.shalatku.samplePrayers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerRepository {

    private val islamicReminders = listOf(
        "Reminder: Don't forget to recite Al-Fatihah with presence of heart.",
        "Reminder: The best among you are those who learn the Quran and teach it.",
        "Reminder: Pray on time — it is the most beloved deed to Allah.",
        "Reminder: Keep your tongue moist with the remembrance (dhikr) of Allah.",
        "Reminder: Seek forgiveness (Istighfar) often; it opens doors of mercy."
    )

    suspend fun getPrayers(): List<Prayer> =
        withContext(Dispatchers.IO) {
            delay(2000L)
            samplePrayers
        }

    suspend fun getPrayersWithFailure(): List<Prayer> =
        withContext(Dispatchers.IO) {
            delay(1000L)
            throw IOException("No connection")
        }

    suspend fun getReminder(id: Int? = null): String =
        withContext(Dispatchers.IO) {
            try {
                val targetId = id ?: (1..200).random()
                val apiReminder = RetrofitClient.api.getReminder(targetId)
                val quote = islamicReminders[(apiReminder.id - 1) % islamicReminders.size]
                "$quote\n(API #${apiReminder.id}: ${apiReminder.title})"
            } catch (e: IOException) {
                throw e
            }
        }

    suspend fun getPrayersFromApi(latitude: Double, longitude: Double): List<Prayer> =
        withContext(Dispatchers.IO) {
            val today = SimpleDateFormat("dd-MM-yyyy", Locale.US).format(Date())
            val response = AladhanClient.api.getTimings(today, latitude, longitude)
            val t = response.data.timings
            listOf(
                Prayer(name = "Subuh", time = t["Fajr"] ?: "--:--"),
                Prayer(name = "Dzuhur", time = t["Dhuhr"] ?: "--:--"),
                Prayer(name = "Ashar", time = t["Asr"] ?: "--:--"),
                Prayer(name = "Maghrib", time = t["Maghrib"] ?: "--:--"),
                Prayer(name = "Isya", time = t["Isha"] ?: "--:--"),
            )
        }

    suspend fun getQiblaDirection(latitude: Double = -7.7956, longitude: Double = 110.3695): Double =
        withContext(Dispatchers.IO) {
            AladhanClient.api.getQibla(latitude, longitude).data.direction
        }
}