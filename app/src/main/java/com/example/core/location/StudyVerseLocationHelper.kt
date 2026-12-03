package com.example.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedDeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val accuracyMeters: Float? = null
)

object StudyVerseLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineGranted || coarseGranted
    }

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): Result<ResolvedDeviceLocation> {
        val appContext = context.applicationContext
        if (!hasLocationPermission(appContext)) {
            return Result.failure(SecurityException("Location permission is required to share location."))
        }

        val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("Location service is unavailable on this device."))

        val fineGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val gpsEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
        }.getOrDefault(false)
        val networkEnabled = runCatching {
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)

        val lastKnown = findBestLastKnownLocation(locationManager, fineGranted)
        val nowMs = System.currentTimeMillis()
        val isLastKnownVeryFresh = lastKnown != null && (nowMs - lastKnown.time) <= 25_000L

        val resolvedFix: Location? = if (isLastKnownVeryFresh) {
            lastKnown
        } else {
            val candidateProviders = buildList {
                if (fineGranted && gpsEnabled) add(LocationManager.GPS_PROVIDER)
                if (networkEnabled) add(LocationManager.NETWORK_PROVIDER)
                if (!fineGranted && gpsEnabled) add(LocationManager.GPS_PROVIDER)
            }.distinct()

            var fresh: Location? = null
            for (provider in candidateProviders) {
                fresh = requestSingleFix(appContext, locationManager, provider, timeoutMs = 2_800L)
                if (fresh != null) break
            }
            fresh ?: lastKnown
        }

        if (resolvedFix == null) {
            val message = if (!gpsEnabled && !networkEnabled) {
                "Location services are turned off. Please enable GPS in device settings."
            } else {
                "Unable to acquire your current GPS fix right now. Try again outdoors or near a window."
            }
            return Result.failure(IllegalStateException(message))
        }

        val label = reverseGeocodeLabel(
            context = appContext,
            latitude = resolvedFix.latitude,
            longitude = resolvedFix.longitude
        )

        return Result.success(
            ResolvedDeviceLocation(
                latitude = resolvedFix.latitude,
                longitude = resolvedFix.longitude,
                label = label,
                accuracyMeters = if (resolvedFix.hasAccuracy()) resolvedFix.accuracy else null
            )
        )
    }

    @SuppressLint("MissingPermission")
    private fun findBestLastKnownLocation(
        locationManager: LocationManager,
        fineGranted: Boolean
    ): Location? {
        val providers = buildList {
            if (fineGranted) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        return providers.mapNotNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }.maxWithOrNull(
            compareBy<Location> { it.time }
                .thenByDescending { if (it.hasAccuracy()) it.accuracy else Float.MAX_VALUE }
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        context: Context,
        locationManager: LocationManager,
        provider: String,
        timeoutMs: Long
    ): Location? {
        return withTimeoutOrNull(timeoutMs) {
            suspendCancellableCoroutine { continuation ->
                val cancellationSignal = CancellationSignal()
                continuation.invokeOnCancellation { cancellationSignal.cancel() }
                runCatching {
                    LocationManagerCompat.getCurrentLocation(
                        locationManager,
                        provider,
                        cancellationSignal,
                        ContextCompat.getMainExecutor(context)
                    ) { location ->
                        if (continuation.isActive) {
                            continuation.resume(location)
                        }
                    }
                }.onFailure {
                    if (continuation.isActive) {
                        continuation.resume(null)
                    }
                }
            }
        }
    }

    suspend fun reverseGeocodeLabel(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String {
        val fallback = formatCoordinates(latitude, longitude)
        if (!Geocoder.isPresent()) return fallback

        return withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    withTimeoutOrNull(2_000L) {
                        suspendCancellableCoroutine<Address?> { continuation ->
                            geocoder.getFromLocation(
                                latitude,
                                longitude,
                                1
                            ) { addresses ->
                                if (continuation.isActive) {
                                    continuation.resume(addresses.firstOrNull())
                                }
                            }
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
                formatAddressLabel(address) ?: fallback
            }.getOrDefault(fallback)
        }
    }

    fun formatCoordinates(latitude: Double, longitude: Double): String {
        return String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
    }

    private fun formatAddressLabel(address: Address?): String? {
        if (address == null) return null
        val parts = buildList {
            val street = listOfNotNull(
                address.subThoroughfare?.takeIf { it.isNotBlank() },
                address.thoroughfare?.takeIf { it.isNotBlank() }
            ).joinToString(" ").trim()
            if (street.isNotEmpty()) {
                add(street)
            } else {
                address.featureName?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
            address.subLocality?.takeIf { it.isNotBlank() && it !in this }?.let { add(it) }
            address.locality?.takeIf { it.isNotBlank() && it !in this }?.let { add(it) }
            if (isEmpty()) {
                address.adminArea?.takeIf { it.isNotBlank() }?.let { add(it) }
                address.countryName?.takeIf { it.isNotBlank() }?.let { add(it) }
            }
        }
        return parts.take(3).joinToString(", ").take(180).ifBlank { null }
    }
}
