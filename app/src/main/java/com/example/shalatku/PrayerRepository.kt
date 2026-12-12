package com.example.shalatku.data

import com.example.shalatku.Prayer
import com.example.shalatku.samplePrayers
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.IOException

class PrayerRepository {

    suspend fun getPrayers(): List<Prayer> =
        withContext(Dispatchers.IO) {
            delay(2000L) // simulasi delay jaringan 2 detik
            samplePrayers
        }

    suspend fun getPrayersWithFailure(): List<Prayer> =
        withContext(Dispatchers.IO) {
            delay(1000L)
            throw IOException("No connection")
        }

    suspend fun getReminder(): String =
        withContext(Dispatchers.IO) {
            delay(1000L) // simulasi panggilan kedua yang independen
            "Reminder: don't forget to recite Al-Fatihah with presence of heart."
        }

    suspend fun getQiblaDirection(): Double =
        withContext(Dispatchers.IO) {
            delay(1000L)
            295.0
        }
}