/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptilerdemo.maptilermobiledemo

import android.content.Context
import android.graphics.BitmapFactory
import android.location.Location
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maptiler.maptilersdk.MTConfig
import com.maptiler.maptilersdk.annotations.MTMarker
import com.maptiler.maptilersdk.annotations.MTTextPopup
import com.maptiler.maptilersdk.events.MTEvent
import com.maptiler.maptilersdk.location.MTLocationError
import com.maptiler.maptilersdk.location.MTLocationManager
import com.maptiler.maptilersdk.location.MTLocationManagerDelegate
import com.maptiler.maptilersdk.map.LngLat
import com.maptiler.maptilersdk.map.MTMapOptions
import com.maptiler.maptilersdk.map.MTMapView
import com.maptiler.maptilersdk.map.MTMapViewController
import com.maptiler.maptilersdk.map.MTMapViewDelegate
import com.maptiler.maptilersdk.map.options.MTCameraOptions
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.style.MTStyleError
import com.maptiler.maptilersdk.map.style.layer.MTLayerType
import com.maptiler.maptilersdk.map.style.layer.fill.MTFillLayer
import com.maptiler.maptilersdk.map.style.layer.line.MTLineLayer
import com.maptiler.maptilersdk.map.style.layer.raster.MTRasterLayer
import com.maptiler.maptilersdk.map.style.layer.symbol.MTSymbolLayer
import com.maptiler.maptilersdk.map.style.source.MTRasterTileSource
import com.maptiler.maptilersdk.map.style.source.MTVectorTileSource
import com.maptiler.maptilersdk.map.types.MTData
import com.maptiler.maptilersdk.map.options.MTSpace
import com.maptiler.maptilersdk.map.options.MTSpacePreset
import com.maptiler.maptilersdk.map.options.MTSpaceOption
import java.net.URL

@Suppress("FunctionName")
@Composable
fun HomeScreen(
    navController: NavController,
    context: Context,
) {
    val mapController = remember(context) { MapController(context) }
    val locationManager = remember(context) { MTLocationManager(context) }
    val userMarker: MutableState<MTMarker?> = remember { mutableStateOf(null) }
    val isTrackingLocation = remember { mutableStateOf(false) }
    val isTerrainEnabled = remember { mutableStateOf(false) }
    val isGlobeEnabled = remember { mutableStateOf(false) }
    val isLegendVisible = remember { mutableStateOf(false) }
    val buildingDimmer = remember { BuildingDimmer() }

    // Initialize projection toggle state
    LaunchedEffect(Unit) {
        try {
            val proj = mapController.controller.getProjection()
            isGlobeEnabled.value = (proj == com.maptiler.maptilersdk.map.types.MTProjectionType.GLOBE)
            if (isGlobeEnabled.value) {
                mapController.controller.style?.setSpace(MTSpace(preset = MTSpacePreset.MILKYWAY))
            }
        } catch (_: Throwable) {
            isGlobeEnabled.value = false
        }
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { grants ->
            val granted =
                (grants[android.Manifest.permission.ACCESS_FINE_LOCATION] == true) ||
                    (grants[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true)
            if (granted) {
                isTrackingLocation.value = true
                locationManager.startLocationUpdates()
            } else {
                Log.w("Demo App", "Location permission denied by user")
            }
        }

    DisposableEffect(Unit) {
        // Wire delegate; stop on dispose
        locationManager.delegate =
            object : MTLocationManagerDelegate {
                override fun didUpdateLocation(location: Location) {
                    val lngLat = LngLat(location.longitude, location.latitude)
                    val marker = userMarker.value
                    if (marker == null) {
                        val newMarker = MTMarker(lngLat, Color.Blue.toArgb())
                        userMarker.value = newMarker
                        mapController.controller.style?.addMarker(newMarker)

                        mapController.controller.easeTo(MTCameraOptions((lngLat)))
                    } else {
                        marker.setCoordinates(lngLat, mapController.controller)
                    }
                }

                override fun didFailWithError(error: Throwable) {
                    if (error is MTLocationError) {
                        Log.e("Demo App", "Location error: ${error.message}")
                    } else {
                        Log.e("Demo App", "Location error: $error")
                    }
                }
            }
        onDispose {
            locationManager.stopLocationUpdates()
            locationManager.delegate = null
        }
    }

    val options = MTMapOptions(space = MTSpaceOption.Enabled)
    options.setMapTilerLogoIsVisible(false)

    CompositionLocalProvider(LocalContentColor provides Color.Black) {
    Box(modifier = Modifier.fillMaxSize()) {
        MTMapView(
            MTMapReferenceStyle.STREETS,
            options,
            mapController.controller,
            modifier =
                Modifier
                    .fillMaxSize(),
        ) {
            // Declarative content: added when the map is ready.
            val prague = LngLat(14.4378, 50.0755)
            MTMapMarker(position = prague, color = Color.Red)
        }

        if (isLegendVisible.value) {
            LegendSheet(
                controller = mapController.controller,
                buildingDimmer = buildingDimmer,
                onDismiss = { isLegendVisible.value = false },
                onOpenShowcase = {
                    isLegendVisible.value = false
                    navController.navigate("layers")
                },
            )
        }

        // Long press on CustomViewControl reveals the Benchmark button
        val showBenchmark = remember { mutableStateOf(false) }
        CustomViewControl(
            modifier = Modifier,
            controller = mapController.controller,
            position = LngLat(-75.500000, 39.000000),
            onLongPress = { showBenchmark.value = true },
        )

        if (showBenchmark.value) {
            Button(
                onClick = {
                    showBenchmark.value = false
                    navController.navigate("benchmark")
                },
                modifier = Modifier.align(Alignment.TopCenter).padding(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE0E0E0), contentColor = Color.Black),
            ) {
                Text("Benchmark", color = Color.Black)
            }
        }

        // Top-left: Menu + Terrain/Projection in a row
        Row(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LayerControl(
                onSelect = { type: MTLayerType ->
                    if (type == MTLayerType.SYMBOL) {
                        try {
                            val mapTilerIcon =
                                BitmapFactory.decodeResource(
                                    context.resources,
                                    R.drawable.maptiler_marker_icon,
                                )
                            val layer = MTSymbolLayer("symbolLayer", "openmapsource", mapTilerIcon)
                            layer.sourceLayer = "place"
                            mapController.controller.style?.addLayer(layer)
                        } catch (error: MTStyleError) {
                            Log.e("MTStyleError", "Symbol Layer already exists.")
                        }
                    } else if (type == MTLayerType.FILL) {
                        try {
                            val layer = MTFillLayer("fillLayer", "openmapsource")
                            layer.color = Color.Blue.toArgb()
                            layer.outlineColor = Color.Cyan.toArgb()
                            layer.sourceLayer = "aeroway"
                            mapController.controller.style?.addLayer(layer)
                        } catch (error: MTStyleError) {
                            Log.e("MTStyleError", "Fill Layer already exists.")
                        }
                    } else if (type == MTLayerType.LINE) {
                        try {
                            val layer = MTLineLayer("lineLayer", "openmapsource")
                            layer.color = Color.Blue.toArgb()
                            layer.sourceLayer = "water"
                            mapController.controller.style?.addLayer(layer)
                        } catch (error: MTStyleError) {
                            Log.e("MTStyleError", "Line Layer already exists.")
                        }
                    } else if (type == MTLayerType.RASTER) {
                        val mapTilerAPIKey = MTConfig.apiKey
                        val rasterUrl = URL("${MTConfig.apiURL}tiles/satellite/tiles.json?key=$mapTilerAPIKey")
                        val rasterSourceId = "satellitesource"

                        // Add or reuse the raster source
                        try {
                            val rasterSource = MTRasterTileSource(rasterSourceId, rasterUrl)
                            mapController.controller.style?.addSource(rasterSource)
                        } catch (error: MTStyleError) {
                            Log.e("MTStyleError", "Raster Source already exists.")
                        }

                        // Add the raster layer (set opacity 0.7)
                        try {
                            val rasterLayer = MTRasterLayer("rasterLayer", rasterSourceId)
                            rasterLayer.opacity = 0.7
                            mapController.controller.style?.addLayer(rasterLayer)
                        } catch (error: MTStyleError) {
                            Log.e("MTStyleError", "Raster Layer already exists.")
                        }
                    }
                },
            )

            TerrainGlobeControl(
                onTerrain = {
                    if (isTerrainEnabled.value) {
                        mapController.controller.style?.disableTerrain()
                    } else {
                        mapController.controller.style?.enableTerrain()
                    }
                    isTerrainEnabled.value = !isTerrainEnabled.value
                },
                onGlobe = {
                    if (isGlobeEnabled.value) {
                        mapController.controller.style?.enableMercatorProjection()
                    } else {
                        mapController.controller.style?.enableGlobeProjection()
                        // Show Milky Way spacebox when globe is active
                        mapController.controller.style?.setSpace(MTSpace(preset = MTSpacePreset.MILKYWAY))
                    }
                    isGlobeEnabled.value = !isGlobeEnabled.value
                },
            )
        }

        Column(
            modifier =
                Modifier
                    .align(Alignment.TopEnd),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.End,
        ) {
            JumpControl(
                onJump = { coordinates: LngLat ->

                    val cameraOptions = MTCameraOptions(coordinates)
                    mapController.controller.jumpTo(cameraOptions)
                },
                modifier =
                    Modifier
                        .padding(5.dp),
            )

            ZoomControl(
                onZoomIn = { mapController.controller.zoomIn() },
                onZoomOut = { mapController.controller.zoomOut() },
                modifier =
                    Modifier
                        .padding(10.dp),
            )

            LocationControl(
                isTracking = isTrackingLocation.value,
                onToggle = {
                    if (isTrackingLocation.value) {
                        // Stop tracking; the next start recenters on the first update
                        isTrackingLocation.value = false
                        locationManager.stopLocationUpdates()
                        userMarker.value?.let { mapController.controller.style?.removeMarker(it) }
                        userMarker.value = null
                    } else if (locationManager.hasLocationPermission()) {
                        isTrackingLocation.value = true
                        locationManager.startLocationUpdates()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                android.Manifest.permission.ACCESS_FINE_LOCATION,
                                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                },
                modifier =
                    Modifier
                        .padding(10.dp),
            )

            LegendControl(
                onClick = { isLegendVisible.value = true },
                modifier =
                    Modifier
                        .padding(10.dp),
            )

            // Terrain/Projection moved to top-left below menu
        }

        NavigationControl(
            onFlyTo = {
                val unterageriCoordinates = LngLat(8.581651, 47.137765)
                val cameraOptions = MTCameraOptions(unterageriCoordinates)
                mapController.controller.flyTo(cameraOptions, null)
            },
            onEaseTo = {
                val brnoCoordinates = LngLat(16.626576, 49.212596)
                val cameraOptions = MTCameraOptions(brnoCoordinates, zoom = 14.0)
                mapController.controller.easeTo(cameraOptions)
            },
            modifier =
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(20.dp),
        )
    }
    }
}

class MapController(
    private val context: Context,
) : MTMapViewDelegate {
    val controller: MTMapViewController =
        MTMapViewController(context).apply {
            delegate = this@MapController
        }

    override fun onMapViewInitialized() {
        Log.i("Demo App", "Map View Initialized.")

        val mapTilerAPIKey = MTConfig.apiKey

        val unterageriCoordinates = LngLat(8.581651, 47.137765)
        val brnoCoordinates = LngLat(16.626576, 49.212596)

        val mapTilerIcon = BitmapFactory.decodeResource(context.resources, R.drawable.maptiler_marker_icon)
        val unterageriMarker = MTMarker(unterageriCoordinates, mapTilerIcon)
        controller.style?.addMarker(unterageriMarker)

        val brnoPopup = MTTextPopup(brnoCoordinates, "Brno Development Hub")
        val brnoMarker = MTMarker(brnoCoordinates, brnoPopup)
        controller.style?.addMarker(brnoMarker)

        val sourceURL = URL("${MTConfig.apiURL}tiles/v3-openmaptiles/tiles.json?key=$mapTilerAPIKey")
        val source = MTVectorTileSource("openmapsource", sourceURL)
        controller.style?.addSource(source)
    }

    override fun onEventTriggered(
        event: MTEvent,
        data: MTData?,
    ) {
        Log.i("Demo App", "Map View Event Triggered: $event.")
    }
}
