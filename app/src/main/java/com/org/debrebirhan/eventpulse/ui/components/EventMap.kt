package com.org.debrebirhan.eventpulse.ui.components

import android.content.Context
import android.preference.PreferenceManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

/**
 * Initializes OsmDroid configuration user agent.
 */
private fun initOsmDroid(context: Context) {
    Configuration.getInstance().load(context, PreferenceManager.getDefaultSharedPreferences(context))
    Configuration.getInstance().userAgentValue = context.packageName
}

// Default coordinates: Debre Berhan, Ethiopia
private const val DEFAULT_LAT = 9.6781
private const val DEFAULT_LNG = 39.5312

/**
 * Embedded map preview for Event details screen.
 */
@Composable
fun EventMapPreview(
    latitude: Double,
    longitude: Double,
    title: String = "",
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(200.dp)
        .clip(RoundedCornerShape(12.dp))
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        initOsmDroid(context)
    }

    AndroidView(
        factory = { ctx ->
            MapView(ctx).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                zoomController.setVisibility(org.osmdroid.views.CustomZoomButtonsController.Visibility.NEVER)

                val geoPoint = GeoPoint(latitude, longitude)
                controller.setZoom(16.0)
                controller.setCenter(geoPoint)

                val marker = Marker(this).apply {
                    position = geoPoint
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                    if (title.isNotBlank()) {
                        this.title = title
                    }
                }
                overlays.add(marker)
            }
        },
        update = { mapView ->
            val geoPoint = GeoPoint(latitude, longitude)
            mapView.controller.setCenter(geoPoint)
            mapView.overlays.removeAll { it is Marker }
            val marker = Marker(mapView).apply {
                position = geoPoint
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                if (title.isNotBlank()) {
                    this.title = title
                }
            }
            mapView.overlays.add(marker)
            mapView.invalidate()
        },
        modifier = modifier
    )
}

/**
 * Interactive OsmDroid Map Location Picker Dialog for organizers when creating or updating an event.
 */
@Composable
fun EventMapPickerDialog(
    initialLatitude: Double?,
    initialLongitude: Double?,
    onLocationSelected: (Double, Double) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        initOsmDroid(context)
    }

    var selectedLat by remember { mutableStateOf(initialLatitude ?: DEFAULT_LAT) }
    var selectedLng by remember { mutableStateOf(initialLongitude ?: DEFAULT_LNG) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.85f),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "Select Venue Location",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            "Tap on map to place venue pin",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Map View Container with center pin overlay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AndroidView(
                        factory = { ctx ->
                            MapView(ctx).apply {
                                setTileSource(TileSourceFactory.MAPNIK)
                                setMultiTouchControls(true)

                                val startPoint = GeoPoint(selectedLat, selectedLng)
                                controller.setZoom(15.0)
                                controller.setCenter(startPoint)

                                val eventsReceiver = object : MapEventsReceiver {
                                    override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                        p?.let {
                                            selectedLat = it.latitude
                                            selectedLng = it.longitude
                                        }
                                        return true
                                    }

                                    override fun longPressHelper(p: GeoPoint?): Boolean {
                                        p?.let {
                                            selectedLat = it.latitude
                                            selectedLng = it.longitude
                                        }
                                        return true
                                    }
                                }
                                overlays.add(MapEventsOverlay(eventsReceiver))

                                val marker = Marker(this).apply {
                                    position = startPoint
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                    title = "Venue Location"
                                }
                                overlays.add(marker)
                            }
                        },
                        update = { mapView ->
                            val currentPoint = GeoPoint(selectedLat, selectedLng)
                            mapView.overlays.removeAll { it is Marker }
                            val marker = Marker(mapView).apply {
                                position = currentPoint
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                title = "Venue Location"
                            }
                            mapView.overlays.add(marker)
                            mapView.invalidate()
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Coordinate Display Badge overlay
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Black.copy(alpha = 0.75f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color(0xFFD35400),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                String.format("%.5f, %.5f", selectedLat, selectedLng),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                // Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel")
                    }

                    Button(
                        onClick = {
                            onLocationSelected(selectedLat, selectedLng)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1.5f),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD35400))
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Confirm Location", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
