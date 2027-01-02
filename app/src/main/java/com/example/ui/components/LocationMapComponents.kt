// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.domain.model.buildGeoIntentUri
import com.example.domain.model.buildOpenStreetMapUrl
import com.example.domain.model.defaultNigeriaMapCenter
import com.example.domain.model.formatCoordinates
import com.example.domain.model.isValidCoordinates
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun hasAnyLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
fun captureDeviceLocation(
    context: Context,
    onSuccess: (latitude: Double, longitude: Double, isApproximate: Boolean) -> Unit,
    onError: (String) -> Unit
) {
    val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    if (!hasFine && !hasCoarse) {
        onError("Location permission denied. Allow location access or enter coordinates manually.")
        return
    }
    val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    if (locationManager == null) {
        onError("Location service is unavailable on this device.")
        return
    }
    val isApprox = !hasFine && hasCoarse

    val gpsEnabled = runCatching { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
    val netEnabled = runCatching { locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
    val passiveEnabled = runCatching { locationManager.isProviderEnabled(LocationManager.PASSIVE_PROVIDER) }.getOrDefault(false)

    val provider = when {
        hasFine && gpsEnabled -> LocationManager.GPS_PROVIDER
        netEnabled -> LocationManager.NETWORK_PROVIDER
        gpsEnabled -> LocationManager.GPS_PROVIDER
        passiveEnabled -> LocationManager.PASSIVE_PROVIDER
        else -> null
    }

    val lastKnownBest: Location? = listOfNotNull(
        runCatching { if (hasFine) locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) else null }.getOrNull(),
        runCatching { locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull(),
        runCatching { locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER) }.getOrNull()
    ).maxByOrNull { it.time }

    if (provider == null) {
        if (lastKnownBest != null && isValidCoordinates(lastKnownBest.latitude, lastKnownBest.longitude)) {
            onSuccess(lastKnownBest.latitude, lastKnownBest.longitude, isApprox)
        } else {
            onError("Device GPS/Location is turned off. Enable Location or pick a pin on the map.")
        }
        return
    }

    val mainHandler = Handler(Looper.getMainLooper())
    var completed = false

    fun finishError(msg: String) {
        if (completed) return
        if (lastKnownBest != null && isValidCoordinates(lastKnownBest.latitude, lastKnownBest.longitude)) {
            completed = true
            onSuccess(lastKnownBest.latitude, lastKnownBest.longitude, isApprox)
        } else {
            completed = true
            onError(msg)
        }
    }

    fun finishSuccess(loc: Location) {
        if (completed) return
        if (!isValidCoordinates(loc.latitude, loc.longitude)) {
            finishError("Received invalid coordinates. Try again or pick on the map.")
            return
        }
        completed = true
        onSuccess(loc.latitude, loc.longitude, isApprox)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val signal = CancellationSignal()
        val timeoutRunnable = Runnable {
            runCatching { signal.cancel() }
            finishError("GPS lookup timed out. Move to an open area or pick your pin on the map.")
        }
        mainHandler.postDelayed(timeoutRunnable, 12_000L)
        try {
            locationManager.getCurrentLocation(
                provider,
                signal,
                ContextCompat.getMainExecutor(context)
            ) { location ->
                mainHandler.removeCallbacks(timeoutRunnable)
                if (location != null) {
                    finishSuccess(location)
                } else {
                    finishError("Could not acquire a GPS fix right now. Try picking your pin on the map.")
                }
            }
        } catch (e: Exception) {
            mainHandler.removeCallbacks(timeoutRunnable)
            finishError("GPS lookup failed: ${e.message ?: "unknown error"}")
        }
    } else {
        var listenerRef: LocationListener? = null
        val timeoutRunnable = Runnable {
            listenerRef?.let { l -> runCatching { locationManager.removeUpdates(l) } }
            finishError("GPS lookup timed out. Move to an open area or pick your pin on the map.")
        }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                mainHandler.removeCallbacks(timeoutRunnable)
                runCatching { locationManager.removeUpdates(this) }
                finishSuccess(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
        }
        listenerRef = listener
        mainHandler.postDelayed(timeoutRunnable, 12_000L)
        try {
            @Suppress("DEPRECATION")
            locationManager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        } catch (e: Exception) {
            mainHandler.removeCallbacks(timeoutRunnable)
            runCatching { locationManager.removeUpdates(listener) }
            finishError("GPS lookup failed: ${e.message ?: "unknown error"}")
        }
    }
}

fun openExternalMap(context: Context, latitude: Double, longitude: Double, label: String = "") {
    if (!isValidCoordinates(latitude, longitude)) return
    val geoUri = Uri.parse(buildGeoIntentUri(latitude, longitude, label))
    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
    val launchedGeo = runCatching { context.startActivity(geoIntent) }.isSuccess
    if (!launchedGeo) {
        val webUri = Uri.parse(buildOpenStreetMapUrl(latitude, longitude))
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
    }
}

fun formatLocationUpdatedAt(epochMs: Long): String {
    if (epochMs <= 0L) return ""
    return runCatching {
        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(epochMs))
    }.getOrDefault("")
}

@Composable
fun LocationCoordinatePickerSection(
    latitudeText: String,
    longitudeText: String,
    onCoordinatesChanged: (latText: String, lngText: String) -> Unit,
    onClearCoordinates: () -> Unit,
    modifier: Modifier = Modifier,
    stateHint: String = "",
    labelHint: String = "Shop / Workshop Location",
    locationUpdatedAtEpoch: Long = 0L,
    title: String = "GPS Coordinates & Free Map Pin (Optional)"
) {
    val context = LocalContext.current
    var isCapturingGps by remember { mutableStateOf(false) }
    var gpsStatusMessage by remember { mutableStateOf<String?>(null) }
    var gpsIsError by remember { mutableStateOf(false) }
    var showMapDialog by remember { mutableStateOf(false) }

    val parsedLat = latitudeText.trim().toDoubleOrNull()
    val parsedLng = longitudeText.trim().toDoubleOrNull()
    val hasValidPin = isValidCoordinates(parsedLat, parsedLng)
    val hasPartialInvalid = (latitudeText.isNotBlank() || longitudeText.isNotBlank()) && !hasValidPin

    fun triggerCapture() {
        isCapturingGps = true
        gpsStatusMessage = "Getting current GPS location…"
        gpsIsError = false
        captureDeviceLocation(
            context = context,
            onSuccess = { lat, lng, isApprox ->
                isCapturingGps = false
                onCoordinatesChanged(
                    String.format(Locale.US, "%.6f", lat),
                    String.format(Locale.US, "%.6f", lng)
                )
                gpsIsError = false
                gpsStatusMessage = if (isApprox) {
                    "Approximate location captured. Adjust pin on the map for exact entrance."
                } else {
                    "GPS coordinates captured."
                }
            },
            onError = { err ->
                isCapturingGps = false
                gpsIsError = true
                gpsStatusMessage = err
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val fineGranted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (fineGranted || coarseGranted) {
            triggerCapture()
        } else {
            gpsIsError = true
            gpsStatusMessage = "Location permission denied. You can still pick a pin on the map or type coordinates."
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (hasValidPin) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        tint = if (hasValidPin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (hasValidPin) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "Pinned",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Text(
                text = "Helps clients locate your workshop or shop on the free OpenStreetMap directory map.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (hasAnyLocationPermission(context)) {
                            triggerCapture()
                        } else {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                    enabled = !isCapturingGps,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("capture_gps_button")
                ) {
                    if (isCapturingGps) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = "Capture current GPS",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(if (isCapturingGps) "Locating…" else "Use GPS")
                }

                OutlinedButton(
                    onClick = { showMapDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pick_on_map_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Map,
                        contentDescription = "Pick pin on map",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Pick on Map")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = latitudeText,
                    onValueChange = { onCoordinatesChanged(it, longitudeText) },
                    label = { Text("Latitude") },
                    placeholder = { Text("e.g. 9.07650") },
                    singleLine = true,
                    isError = hasPartialInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("latitude_input")
                )
                OutlinedTextField(
                    value = longitudeText,
                    onValueChange = { onCoordinatesChanged(latitudeText, it) },
                    label = { Text("Longitude") },
                    placeholder = { Text("e.g. 7.39860") },
                    singleLine = true,
                    isError = hasPartialInvalid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("longitude_input")
                )
            }

            if (hasPartialInvalid) {
                Text(
                    text = "Enter both valid Latitude (-90 to 90) and Longitude (-180 to 180), or leave both blank.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (!gpsStatusMessage.isNullOrBlank()) {
                Text(
                    text = gpsStatusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (gpsIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            if (hasValidPin && locationUpdatedAtEpoch > 0L) {
                val formatted = remember(locationUpdatedAtEpoch) { formatLocationUpdatedAt(locationUpdatedAtEpoch) }
                if (formatted.isNotBlank()) {
                    Text(
                        text = "Last updated: $formatted",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (hasValidPin || latitudeText.isNotBlank() || longitudeText.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasValidPin) {
                        TextButton(
                            onClick = { openExternalMap(context, parsedLat!!, parsedLng!!, labelHint) },
                            modifier = Modifier.testTag("open_external_map_button")
                        ) {
                            Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Open in Maps")
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            gpsStatusMessage = null
                            onClearCoordinates()
                        },
                        modifier = Modifier.testTag("clear_coordinates_button")
                    ) {
                        Icon(Icons.Outlined.Clear, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear Pin")
                    }
                }
            }
        }
    }

    if (showMapDialog) {
        val fallbackCenter = remember(stateHint) { defaultNigeriaMapCenter(stateHint) }
        val initialLat = if (hasValidPin) parsedLat!! else fallbackCenter.first
        val initialLng = if (hasValidPin) parsedLng!! else fallbackCenter.second
        OpenStreetMapPickerDialog(
            initialLatitude = initialLat,
            initialLongitude = initialLng,
            initialZoom = if (hasValidPin) 16 else if (stateHint.isNotBlank()) 11 else 6,
            title = if (labelHint.isNotBlank()) "Pin $labelHint" else "Pick Map Pin",
            readOnly = false,
            onDismiss = { showMapDialog = false },
            onConfirmPin = { lat, lng ->
                onCoordinatesChanged(
                    String.format(Locale.US, "%.6f", lat),
                    String.format(Locale.US, "%.6f", lng)
                )
                gpsIsError = false
                gpsStatusMessage = "Map pin selected."
                showMapDialog = false
            }
        )
    }
}

@Composable
fun LocationPinSummaryCard(
    latitude: Double?,
    longitude: Double?,
    label: String,
    modifier: Modifier = Modifier,
    locationUpdatedAtEpoch: Long = 0L,
    emptyHint: String = "No GPS map pin saved yet."
) {
    val context = LocalContext.current
    var showMapDialog by remember { mutableStateOf(false) }
    val hasValid = isValidCoordinates(latitude, longitude)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (hasValid) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (hasValid) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (hasValid) Icons.Outlined.GpsFixed else Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = if (hasValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (hasValid) formatCoordinates(latitude, longitude) else emptyHint,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (hasValid) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (hasValid) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasValid && locationUpdatedAtEpoch > 0L) {
                        val updatedStr = remember(locationUpdatedAtEpoch) { formatLocationUpdatedAt(locationUpdatedAtEpoch) }
                        if (updatedStr.isNotBlank()) {
                            Text(
                                text = "Pin updated $updatedStr",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (hasValid) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = { showMapDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("view_pin_map_button")
                    ) {
                        Icon(Icons.Outlined.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("View Map")
                    }
                    OutlinedButton(
                        onClick = { openExternalMap(context, latitude!!, longitude!!, label) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("directions_map_button")
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Directions")
                    }
                }
            }
        }
    }

    if (showMapDialog && hasValid) {
        OpenStreetMapPickerDialog(
            initialLatitude = latitude!!,
            initialLongitude = longitude!!,
            initialZoom = 16,
            title = label.ifBlank { "Location Map" },
            readOnly = true,
            onDismiss = { showMapDialog = false },
            onConfirmPin = { _, _ -> showMapDialog = false }
        )
    }
}

private class LeafletBridge(private val onPinMoved: (Double, Double) -> Unit) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onPinSelected(lat: Double, lng: Double) {
        if (!isValidCoordinates(lat, lng)) return
        mainHandler.post { onPinMoved(lat, lng) }
    }
}

private fun buildLeafletMapHtml(
    latitude: Double,
    longitude: Double,
    zoom: Int,
    readOnly: Boolean
): String {
    val safeLat = String.format(Locale.US, "%.6f", latitude.coerceIn(-90.0, 90.0))
    val safeLng = String.format(Locale.US, "%.6f", longitude.coerceIn(-180.0, 180.0))
    val safeZoom = zoom.coerceIn(4, 19)
    val interactiveFlag = if (readOnly) "false" else "true"
    return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no"/>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"/>
<style>
html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #e8ece8; font-family: sans-serif; }
.fallback { padding: 24px; text-align: center; color: #334; font-size: 14px; }
</style>
</head>
<body>
<div id="map"><div class="fallback">Loading free OpenStreetMap…</div></div>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
(function() {
  var startLat = $safeLat;
  var startLng = $safeLng;
  var startZoom = $safeZoom;
  var isEditable = $interactiveFlag;
  if (typeof L === 'undefined') {
    var box = document.getElementById('map');
    box.innerHTML = '<div class="fallback">Map tiles need an internet connection. Coordinates: ' + startLat.toFixed(5) + ', ' + startLng.toFixed(5) + '</div>';
    return;
  }
  var map = L.map('map', { zoomControl: true }).setView([startLat, startLng], startZoom);
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    attribution: '&copy; OpenStreetMap contributors'
  }).addTo(map);
  var marker = L.marker([startLat, startLng], { draggable: isEditable }).addTo(map);
  function notify(ll) {
    if (window.AndroidMap && typeof window.AndroidMap.onPinSelected === 'function') {
      window.AndroidMap.onPinSelected(ll.lat, ll.lng);
    }
  }
  if (isEditable) {
    marker.on('dragend', function(e) { notify(e.target.getLatLng()); });
    map.on('click', function(e) {
      marker.setLatLng(e.latlng);
      notify(e.latlng);
    });
  }
})();
</script>
</body>
</html>
""".trimIndent()
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OpenStreetMapPickerDialog(
    initialLatitude: Double,
    initialLongitude: Double,
    initialZoom: Int,
    title: String,
    readOnly: Boolean,
    onDismiss: () -> Unit,
    onConfirmPin: (latitude: Double, longitude: Double) -> Unit
) {
    val context = LocalContext.current
    var selectedLat by remember(initialLatitude) { mutableStateOf(initialLatitude) }
    var selectedLng by remember(initialLongitude) { mutableStateOf(initialLongitude) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val mapHtml = remember(initialLatitude, initialLongitude, initialZoom, readOnly) {
        buildLeafletMapHtml(initialLatitude, initialLongitude, initialZoom, readOnly)
    }

    LaunchedEffect(Unit) {
        selectedLat = initialLatitude
        selectedLng = initialLongitude
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                removeJavascriptInterface("AndroidMap")
                destroy()
            }
            webViewRef = null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (readOnly) {
                            "${formatCoordinates(selectedLat, selectedLng)} • OpenStreetMap (Free)"
                        } else {
                            "Tap map or drag pin • ${formatCoordinates(selectedLat, selectedLng)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                ) {
                    AndroidView(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("osm_leaflet_webview"),
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowFileAccess = false
                                settings.allowContentAccess = false
                                settings.setSupportMultipleWindows(false)
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                webChromeClient = WebChromeClient()
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val url = request?.url?.toString().orEmpty()
                                        val safeUrl = com.example.util.SafeGuards.validateSafeWebUrl(url)
                                        val host = safeUrl?.let { runCatching { java.net.URI(it).host?.lowercase() }.getOrNull() }.orEmpty()
                                        if (safeUrl != null && (host == "www.openstreetmap.org" || host == "openstreetmap.org")) {
                                            runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))) }
                                            return true
                                        }
                                        return true
                                    }
                                }
                                addJavascriptInterface(
                                    LeafletBridge { lat, lng ->
                                        selectedLat = lat
                                        selectedLng = lng
                                    },
                                    "AndroidMap"
                                )
                                loadDataWithBaseURL("https://www.openstreetmap.org/", mapHtml, "text/html", "UTF-8", null)
                                webViewRef = this
                            }
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { openExternalMap(context, selectedLat, selectedLng, title) },
                        modifier = Modifier.testTag("dialog_open_maps_button")
                    ) {
                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("External")
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("dialog_map_cancel_button")
                    ) {
                        Text(if (readOnly) "Close" else "Cancel")
                    }
                    if (!readOnly) {
                        Button(
                            onClick = { onConfirmPin(selectedLat, selectedLng) },
                            modifier = Modifier.testTag("dialog_map_confirm_button")
                        ) {
                            Text("Use This Pin")
                        }
                    }
                }
            }
        }
    }
}
