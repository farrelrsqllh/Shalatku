package com.example.shalatku

import android.annotation.SuppressLint
import android.content.Context
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LocationProvider(private val context: Context) {
    @SuppressLint("MissingPermission")
    suspend fun getLastLocation(): Pair<Double, Double> = suspendCancellableCoroutine { cont ->
        val client = LocationServices.getFusedLocationProviderClient(context)
        client.lastLocation
            .addOnSuccessListener { loc ->
                // Fallback ke koordinat Yogyakarta jika lokasi null
                val coords = loc?.let { it.latitude to it.longitude } ?: (-7.7956 to 110.3695)
                cont.resume(coords)
            }
            .addOnFailureListener {
                cont.resume(-7.7956 to 110.3695)
            }
    }
}