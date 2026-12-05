package com.simats.stocksense.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

object ShopLocationHelper {

    fun hasCoarsePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    suspend fun detectAreaAndCity(context: Context): Result<String> {
        if (!hasCoarsePermission(context)) {
            return Result.failure(Exception("Location permission was denied. You can type your area and city manually."))
        }

        val location = getApproximateLocation(context)
            ?: return Result.failure(Exception("Could not get your location right now. Please type your area and city manually."))

        val formatted = reverseGeocodeAreaAndCity(context, location.latitude, location.longitude)
        return if (!formatted.isNullOrBlank()) {
            Result.success(formatted)
        } else {
            Result.failure(Exception("Could not look up your area and city. Please type it manually."))
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getApproximateLocation(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val provider = when {
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) ->
                LocationManager.FUSED_PROVIDER
            else -> null
        }

        if (provider != null) {
            val fresh = withTimeoutOrNull(10_000L) {
                suspendCancellableCoroutine<Location?> { cont ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val signal = CancellationSignal()
                        cont.invokeOnCancellation { signal.cancel() }
                        try {
                            manager.getCurrentLocation(
                                provider,
                                signal,
                                ContextCompat.getMainExecutor(context)
                            ) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    } else {
                        val listener = object : LocationListener {
                            override fun onLocationChanged(loc: Location) {
                                manager.removeUpdates(this)
                                if (cont.isActive) cont.resume(loc)
                            }
                            @Deprecated("Deprecated in Java")
                            override fun onStatusChanged(p: String?, status: Int, extras: Bundle?) {}
                            override fun onProviderEnabled(p: String) {}
                            override fun onProviderDisabled(p: String) {}
                        }
                        cont.invokeOnCancellation {
                            try { manager.removeUpdates(listener) } catch (_: Exception) {}
                        }
                        try {
                            @Suppress("DEPRECATION")
                            manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
            }
            if (fresh != null) return fresh
        }

        return try {
            manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                ?: manager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun reverseGeocodeAreaAndCity(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale.ENGLISH)

        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            withTimeoutOrNull(8_000L) {
                suspendCancellableCoroutine { cont ->
                    try {
                        geocoder.getFromLocation(latitude, longitude, 1) { list ->
                            if (cont.isActive) cont.resume(list.firstOrNull())
                        }
                    } catch (_: Exception) {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            } catch (_: Exception) {
                null
            }
        }

        formatAddress(address)
    }

    private fun formatAddress(address: Address?): String? {
        if (address == null) return null
        val area = address.subLocality?.trim()?.takeIf { it.isNotEmpty() }
            ?: address.thoroughfare?.trim()?.takeIf { it.isNotEmpty() }
            ?: ""
        val city = address.locality?.trim()?.takeIf { it.isNotEmpty() }
            ?: address.subAdminArea?.trim()?.takeIf { it.isNotEmpty() }
            ?: address.adminArea?.trim()?.takeIf { it.isNotEmpty() }
            ?: ""

        return when {
            area.isNotEmpty() && city.isNotEmpty() && !area.equals(city, ignoreCase = true) -> "$area, $city"
            area.isNotEmpty() -> area
            city.isNotEmpty() -> city
            else -> null
        }
    }
}
