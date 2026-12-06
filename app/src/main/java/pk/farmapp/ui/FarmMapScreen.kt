package pk.farmapp.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import pk.farmapp.data.FarmViewModel
import pk.farmapp.data.tr
import pk.farmapp.ui.theme.RefError

/**
 * #8: in-app map (osmdroid / OpenStreetMap — free, no API key, no billing).
 * MVP scope: ONE pin — the active farm's saved location. No plot
 * boundaries, no offline tiles (internet is required for tiles).
 *
 * - No location saved yet → a message, not a blank map or a crash.
 * - Offline → the "no internet" message is shown ABOVE the map (the map
 *   itself may still render cached tiles, or an empty grid).
 * - "Meri location" centres the map on the device's last known location
 *   (permission-gated, no live tracking).
 * - Lifecycle: onResume() in the factory, onPause() in onDispose — the
 *   tile threads must not outlive the screen.
 */
@Composable
fun FarmMapScreen(vm: FarmViewModel, lang: String, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    val context = LocalContext.current
    val s = state.settings
    val activeFarm = s.farms.firstOrNull { it.id == s.activeFarmId } ?: s.farms.firstOrNull()
    // The active farm's location; fall back to the mirrored single-farm
    // fields (kept in step by syncActiveFarm), then "no location".
    val lat = activeFarm?.lat?.takeIf { it != 0.0 } ?: s.farmLat
    val lng = activeFarm?.lng?.takeIf { it != 0.0 } ?: s.farmLng
    val hasLocation = lat != 0.0 && lng != 0.0
    val farmName = activeFarm?.name?.ifBlank { s.farmName } ?: s.farmName
    var notice by remember { mutableStateOf<String?>(null) }
    var mapView by remember { mutableStateOf<MapView?>(null) }
    val online = remember {
        try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            cm.activeNetwork != null
        } catch (_: Exception) { true }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        RefSubHeader(tr(lang, "openMap"), theme = s.theme, onBack = onBack)
        if (!hasLocation) {
            Text(
                tr(lang, "noLocationSaved"),
                fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(16.dp)
            )
            return@Column
        }
        if (!online) {
            Text(
                tr(lang, "noInternetMap"),
                fontSize = 14.sp, color = RefError,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
        if (notice != null) {
            Text(
                notice!!,
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        AndroidView(
            factory = { ctx ->
                // osmdroid setup: private tile cache + a user agent (the
                // tile servers require one). Done here so no Application
                // change is needed; it runs once, before the MapView exists.
                Configuration.getInstance().load(ctx, ctx.getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
                Configuration.getInstance().userAgentValue = ctx.packageName
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    setBuiltInZoomControls(true)
                    controller.setZoom(15.0)
                    controller.setCenter(GeoPoint(lat, lng))
                    val marker = Marker(this)
                    marker.position = GeoPoint(lat, lng)
                    marker.title = farmName.ifBlank { tr(lang, "farm") }
                    marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    overlays.add(marker)
                    onResume()
                    mapView = this
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth().padding(12.dp)) {
            GreenButton(tr(lang, "myLocation")) {
                notice = null
                try {
                    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                    if (!fine && !coarse) {
                        notice = tr(lang, "locationNotFound")
                        return@GreenButton
                    }
                    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                    val loc = try {
                        lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
                            ?: lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
                    } catch (_: Exception) { null }
                    if (loc != null) {
                        mapView?.controller?.animateTo(GeoPoint(loc.latitude, loc.longitude))
                    } else {
                        notice = tr(lang, "locationNotFound")
                    }
                } catch (_: Exception) {
                    notice = tr(lang, "locationNotFound")
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
    DisposableEffect(Unit) {
        onDispose {
            try { mapView?.onPause() } catch (_: Exception) { }
        }
    }
}
