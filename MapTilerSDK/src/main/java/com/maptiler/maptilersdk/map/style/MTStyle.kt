/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map.style

import android.graphics.Bitmap
import com.maptiler.maptilersdk.annotations.MTMarker
import com.maptiler.maptilersdk.annotations.MTTextPopup
import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTError
import com.maptiler.maptilersdk.colorramp.MTArrayColorRampStop
import com.maptiler.maptilersdk.colorramp.MTColorRamp
import com.maptiler.maptilersdk.colorramp.MTColorRampCollection
import com.maptiler.maptilersdk.colorramp.MTColorRampOptions
import com.maptiler.maptilersdk.commands.style.LayerPropertyKind
import com.maptiler.maptilersdk.helpers.MTHeatmapLayerHelper
import com.maptiler.maptilersdk.helpers.MTHeatmapLayerOptions
import com.maptiler.maptilersdk.helpers.MTPointLayerHelper
import com.maptiler.maptilersdk.helpers.MTPointLayerOptions
import com.maptiler.maptilersdk.helpers.MTPolygonLayerHelper
import com.maptiler.maptilersdk.helpers.MTPolygonLayerOptions
import com.maptiler.maptilersdk.helpers.MTPolylineLayerHelper
import com.maptiler.maptilersdk.helpers.MTPolylineLayerOptions
import com.maptiler.maptilersdk.map.style.dsl.PropertyValue
import com.maptiler.maptilersdk.map.style.image.MTAddImageOptions
import com.maptiler.maptilersdk.map.style.layer.MTLayer
import com.maptiler.maptilersdk.map.style.layer.MTLayerType
import com.maptiler.maptilersdk.map.style.source.MTImageSource
import com.maptiler.maptilersdk.map.style.source.MTSource
import com.maptiler.maptilersdk.map.style.source.MTVideoSource
import com.maptiler.maptilersdk.map.types.MTLanguage
import com.maptiler.maptilersdk.map.types.MTProjectionType
import com.maptiler.maptilersdk.map.workers.stylable.MTStylable
import com.maptiler.maptilersdk.map.workers.stylable.StylableWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import java.lang.ref.WeakReference
import java.net.URL

/**
 * The proxy object for the current map style.
 *
 * Set of convenience methods for style, sources and layers manipulation.
 * MTStyle is null until map loading is complete.
 */
class MTStyle(
    reference: MTMapReferenceStyle,
    variant: MTMapStyleVariant? = null,
) : MTStylable {
    private var coroutineScope: CoroutineScope? = null
    private var bridge: MTBridge? = null

    private lateinit var stylableWorker: StylableWorker

    private val mapSources: MutableMap<String, WeakReference<MTSource>> = mutableMapOf()
    private val mapLayers: MutableMap<String, WeakReference<MTLayer>> = mutableMapOf()
    private val mapMarkers: MutableMap<String, MTMarker> = mutableMapOf()

    private val queue: MutableList<StyleTask> = mutableListOf()

    /**
     * Current reference style of the map object.
     */
    var referenceStyle: MTMapReferenceStyle = MTMapReferenceStyle.STREETS
        internal set

    /**
     * Current style variant of the map object.
     */
    var styleVariant: MTMapStyleVariant? = null
        internal set

    init {
        referenceStyle = reference
        styleVariant = variant
    }

    internal fun initWorker(
        bridge: MTBridge,
        coroutineScope: CoroutineScope,
    ) {
        this.bridge = bridge
        this.coroutineScope = coroutineScope

        stylableWorker = StylableWorker(bridge, coroutineScope)
    }

    internal fun processLayersQueueIfNeeded() {
        queue.forEach { it.execute() }
        queue.clear()
    }

    /**
     * Returns variants for the current reference style if they exist.
     */
    fun getVariantsForCurrentReferenceStyle(): List<MTMapStyleVariant>? = this.referenceStyle.getVariants()

    /**
     * Returns variants for the provided reference style if they exist.
     *
     * @param reference Reference style for which to get variants.
     */
    fun getVariantsForReferenceStyle(reference: MTMapReferenceStyle): List<MTMapStyleVariant>? = reference.getVariants()

    // STYLABLE

    /**
     * Adds the marker to the map.
     *
     * @param marker Marker to add.
     */
    override fun addMarker(marker: MTMarker) {
        mapMarkers[marker.identifier] = marker
        stylableWorker.addMarker(marker)
    }

    /**
     * Removes the marker from the map.
     *
     * @param marker Marker to remove.
     */
    override fun removeMarker(marker: MTMarker) {
        mapMarkers.remove(marker.identifier)
        stylableWorker.removeMarker(marker)
    }

    /**
     * Adds multiple markers to the map.
     *
     * Batch adding is the preferred way of adding multiple markers to the map.
     *
     * @param markers Markers to add.
     * @param withSingleIcon Optional single image to use for all markers.
     */
    override fun addMarkers(
        markers: List<MTMarker>,
        withSingleIcon: Bitmap?,
    ) {
        markers.forEach { mapMarkers[it.identifier] = it }
        stylableWorker.addMarkers(markers, withSingleIcon)
    }

    /**
     * Removes multiple markers from the map.
     *
     * Batch removing is the preferred way of removing multiple markers from the map.
     *
     * @param markers Markers to remove.
     */
    override fun removeMarkers(markers: List<MTMarker>) {
        markers.forEach { mapMarkers.remove(it.identifier) }
        stylableWorker.removeMarkers(markers)
    }

    internal fun findMarker(identifier: String): MTMarker? = mapMarkers[identifier]

    /**
     * Adds a text popup to the map.
     *
     * @param popup Popup to add.
     */
    override fun addTextPopup(popup: MTTextPopup) = stylableWorker.addTextPopup(popup)

    /**
     * Removes a text popup from the map.
     *
     * @param popup Popup to remove.
     */
    override fun removeTextPopup(popup: MTTextPopup) = stylableWorker.removeTextPopup(popup)

    /**
     * Registers an image asset that can be referenced from the style.
     *
     * @param identifier Unique name for the image in the style registry.
     * @param image Bitmap containing the image data.
     * @param options Optional image configuration such as pixel ratio or SDF toggle.
     */
    fun addImage(
        identifier: String,
        image: Bitmap,
        options: MTAddImageOptions? = null,
    ) = stylableWorker.addImage(identifier, image, options)

    /**
     * Updates an image with the given identifier.
     *
     * @param identifier Unique name for the image in the style registry.
     * @param image Bitmap containing the image data.
     */
    fun updateImage(
        identifier: String,
        image: Bitmap,
    ) = stylableWorker.updateImage(identifier, image)

    /**
     * Check whether an image exists.
     *
     * @param identifier The identifier of the image.
     * @return `true` if the image exists, `false` otherwise.
     */
    suspend fun hasImage(identifier: String): Boolean = stylableWorker.hasImage(identifier)

    /**
     * Lists all image identifiers in the style.
     *
     * @return A list of image identifiers.
     */
    suspend fun listImages(): List<String> = stylableWorker.listImages()

    /**
     * Removes a previously added image by name. Use to clean up icons no longer referenced by layers.
     *
     * @param name The name of the image.
     */
    fun removeImage(name: String) = stylableWorker.removeImage(name)

    /**
     * Registers a sprite hosted at the provided URL under the given identifier.
     *
     * @param identifier Unique name for the sprite resource.
     * @param url Fully qualified URL pointing to the sprite image.
     */
    fun addSprite(
        identifier: String,
        url: URL,
    ) = stylableWorker.addSprite(identifier, url)

    /**
     * Removes a previously added sprite by id. Use to detach a sprite and free related resources.
     *
     * @param id The ID of the sprite.
     */
    fun removeSprite(id: String) = stylableWorker.removeSprite(id)

    /**
     * Moves a layer to a different z-position.
     *
     * @param id The ID of the layer to move.
     * @param beforeId The ID of an existing layer to insert the new layer before. If this argument is omitted, the layer will be appended to the end of the layers array.
     */
    fun moveLayer(
        id: String,
        beforeId: String? = null,
    ) = stylableWorker.moveLayer(id, beforeId)

    /**
     * Removes a layer by its identifier if present.
     */
    fun removeLayerById(layerId: String) = stylableWorker.removeLayerById(layerId)

    /**
     * Sets the zoom levels at which the layer is visible.
     *
     * @param layerId The ID of the layer to update.
     * @param minzoom The minimum zoom level (inclusive).
     * @param maxzoom The maximum zoom level (exclusive).
     */
    fun setLayerZoomRange(
        layerId: String,
        minzoom: Double,
        maxzoom: Double,
    ) = stylableWorker.setLayerZoomRange(layerId, minzoom, maxzoom)

    /**
     * Sets the zoom levels at which the layer is visible.
     *
     * @param layerId The ID of the layer to update.
     * @param minzoom The minimum zoom level (inclusive).
     * @param maxzoom The maximum zoom level (exclusive).
     */
    suspend fun setLayerZoomRangeAwait(
        layerId: String,
        minzoom: Double,
        maxzoom: Double,
    ) = stylableWorker.setLayerZoomRangeAwait(layerId, minzoom, maxzoom)

    /**
     * Removes a source by its identifier if present.
     */
    fun removeSourceById(sourceId: String) = stylableWorker.removeSourceById(sourceId)

    /**
     * Adds a layer to the map.
     *
     * @param layer Layer to be added.
     * @throws MTStyleError.LayerAlreadyExists if layer with the same id is already added to the map.
     * @throws MTError.MissingParent if the layer references a source that was not added to the map.
     */
    fun addLayer(layer: MTLayer) {
        if (mapLayers.containsKey(layer.identifier)) {
            throw MTStyleError.LayerAlreadyExists
        }

        if (layer.type != MTLayerType.BACKGROUND && !mapSources.containsKey(layer.sourceIdentifier)) {
            throw MTError.MissingParent
        }

        mapLayers[layer.identifier] = WeakReference(layer)

        coroutineScope?.launch {
            // Background layers are source-less; add them immediately.
            if (layer.type == com.maptiler.maptilersdk.map.style.layer.MTLayerType.BACKGROUND) {
                stylableWorker.addLayer(layer)
                return@launch
            }

            val sourceRef = mapSources[layer.sourceIdentifier]
            if (sourceRef != null) {
                val source = sourceRef.get()

                // For non-tiled sources like image/video, add the layer immediately without waiting
                // on isSourceLoaded() to avoid a deadlock where the source never reports loaded
                // until a layer references it.
                val isImmediateAdd =
                    when (source) {
                        is MTImageSource, is MTVideoSource -> true
                        else -> false
                    }

                if (isImmediateAdd) {
                    stylableWorker.addLayer(layer)
                } else {
                    val isLoaded = isSourceLoaded(layer.sourceIdentifier)
                    if (isLoaded) {
                        stylableWorker.addLayer(layer)
                    } else {
                        val layerTask =
                            StyleTask(layer.identifier) {
                                stylableWorker.addLayer(layer)
                            }
                        queue.add(layerTask)
                    }
                }
            } else {
                throw MTError.MissingParent
            }
        }
    }

    /**
     * Removes a layer from the map.
     *
     * @param layer Layer to be removed.
     * @throws MTStyleError.LayerNotFound if layer does not exist on the map.
     */
    fun removeLayer(layer: MTLayer) {
        if (!mapLayers.containsKey(layer.identifier)) {
            throw MTStyleError.LayerNotFound
        }

        mapLayers.remove(layer.identifier)
        stylableWorker.removeLayer(layer)
    }

    /**
     * Adds multiple layers to the map.
     *
     * Batch adding is the preferred way of adding multiple layers to the map. Layers whose sources are
     * not loaded yet are queued and added once the sources load.
     *
     * @param layers Layers to be added.
     * @throws MTStyleError.LayerAlreadyExists if a layer with the same id is already added to the map.
     * @throws MTError.MissingParent if a layer references a source that was not added to the map.
     */
    fun addLayers(layers: List<MTLayer>) {
        if (layers.any { mapLayers.containsKey(it.identifier) }) {
            throw MTStyleError.LayerAlreadyExists
        }

        if (layers.any { it.type != MTLayerType.BACKGROUND && !mapSources.containsKey(it.sourceIdentifier) }) {
            throw MTError.MissingParent
        }

        layers.forEach { mapLayers[it.identifier] = WeakReference(it) }

        coroutineScope?.launch {
            val sourceLoaded = mutableMapOf<String, Boolean>()
            val readyLayers = mutableListOf<MTLayer>()

            for (layer in layers) {
                // Background layers are source-less and image/video sources never report loaded
                // until a layer references them, so we add those immediately.
                val isImmediateAdd =
                    layer.type == MTLayerType.BACKGROUND ||
                        when (mapSources[layer.sourceIdentifier]?.get()) {
                            is MTImageSource, is MTVideoSource -> true
                            else -> false
                        }

                val isReady =
                    isImmediateAdd ||
                        sourceLoaded.getOrPut(layer.sourceIdentifier) { isSourceLoaded(layer.sourceIdentifier) }

                if (isReady) {
                    readyLayers.add(layer)
                } else {
                    queue.add(
                        StyleTask(layer.identifier) {
                            stylableWorker.addLayer(layer)
                        },
                    )
                }
            }

            if (readyLayers.isNotEmpty()) {
                stylableWorker.addLayers(readyLayers)
            }
        }
    }

    /**
     * Removes multiple layers from the map.
     *
     * @param layers Layers to be removed.
     * @throws MTStyleError.LayerNotFound if any of the layers does not exist on the map.
     */
    fun removeLayers(layers: List<MTLayer>) {
        if (layers.any { !mapLayers.containsKey(it.identifier) }) {
            throw MTStyleError.LayerNotFound
        }

        layers.forEach { mapLayers.remove(it.identifier) }
        stylableWorker.removeLayers(layers)
    }

    /**
     * Adds a source to the map.
     *
     * @param source Source to be added.
     * @throws MTStyleError.SourceAlreadyExists if source with the same id is already added to the map.
     */
    fun addSource(source: MTSource) {
        if (mapSources.containsKey(source.identifier)) {
            throw MTStyleError.SourceAlreadyExists
        }

        mapSources[source.identifier] = WeakReference(source)
        stylableWorker.addSource(source)
    }

    /**
     * Removes a source from the map.
     *
     * @param source Source to be removed.
     * @throws MTStyleError.SourceNotFound if source does not exist on the map.
     */
    fun removeSource(source: MTSource) {
        if (!mapSources.containsKey(source.identifier)) {
            throw MTStyleError.SourceNotFound
        }

        mapSources.remove(source.identifier)
        stylableWorker.removeSource(source)
    }

    /**
     * Returns true once the style and its resources are fully loaded.
     * Use before manipulating layers/sources programmatically.
     */
    suspend fun isStyleLoaded(): Boolean = stylableWorker.isStyleLoaded()

    /**
     * Returns boolean value indicating whether the source with provided id is loaded.
     *
     * @param sourceId The id of the source.
     */
    suspend fun isSourceLoaded(sourceId: String): Boolean = stylableWorker.isSourceLoaded(sourceId)

    internal fun setUrlToSource(
        url: URL,
        source: MTSource,
    ) = stylableWorker.setUrlToSource(url, source)

    internal fun setTilesToSource(
        tiles: Array<URL>,
        source: MTSource,
    ) = stylableWorker.setTilesToSource(tiles, source)

    internal fun setDataToSource(
        data: URL,
        source: MTSource,
    ) = stylableWorker.setDataToSource(data, source)

    internal fun setGeoJSONSourceData(
        data: String,
        source: com.maptiler.maptilersdk.map.style.source.MTGeoJSONSource,
    ) = stylableWorker.setGeoJSONSourceData(data, source)

    internal suspend fun getGeoJSONSourceData(sourceId: String): String? = stylableWorker.getGeoJSONSourceData(sourceId)

    internal fun updateGeoJSONSourceData(
        diff: com.maptiler.maptilersdk.map.style.source.MTGeoJSONSourceDiff,
        source: com.maptiler.maptilersdk.map.style.source.MTGeoJSONSource,
    ) = stylableWorker.updateGeoJSONSourceData(diff, source)

    internal fun setCoordinatesToImageSource(
        coordinates: List<com.maptiler.maptilersdk.map.LngLat>,
        source: MTImageSource,
    ) = stylableWorker.setCoordinatesToImageSource(coordinates, source)

    internal fun updateImageSource(
        url: URL,
        coordinates: List<com.maptiler.maptilersdk.map.LngLat>,
        source: MTImageSource,
    ) = stylableWorker.updateImageSource(url, coordinates, source)

    internal fun setCoordinatesToVideoSource(
        coordinates: List<com.maptiler.maptilersdk.map.LngLat>,
        source: MTVideoSource,
    ) = stylableWorker.setCoordinatesToVideoSource(coordinates, source)

    /**
     * Starts playback for a video source by its identifier.
     *
     * @param sourceId Identifier of the video source to play.
     */
    fun playVideoSourceById(sourceId: String) = stylableWorker.playVideoSourceById(sourceId)

    /**
     * Stops (pauses) playback for a video source by its identifier.
     *
     * @param sourceId Identifier of the video source to stop.
     */
    fun stopVideoSourceById(sourceId: String) = stylableWorker.stopVideoSourceById(sourceId)

    /**
     * Seeks to a specific time in a video source by its identifier.
     *
     * @param sourceId Identifier of the video source to seek.
     * @param seconds The time to seek to, in seconds.
     */
    fun seekVideoSourceById(
        sourceId: String,
        seconds: Double,
    ) = stylableWorker.seekVideoSourceById(sourceId, seconds)

    /**
     * Enables the globe projection visualization.
     */
    fun enableGlobeProjection() = stylableWorker.enableGlobeProjection()

    /**
     * Enables the mercator projection visualization.
     */
    fun enableMercatorProjection() = stylableWorker.enableMercatorProjection()

    /**
     * Enables the 3D terrain visualization.
     *
     * @param exaggerationFactor Optional exaggeration factor to apply when enabling terrain.
     */
    fun enableTerrain(exaggerationFactor: Double? = null) {
        val styleUrl = (referenceStyle as? MTMapReferenceStyle.CUSTOM)?.url?.toString() ?: ""
        stylableWorker.enableTerrain(exaggerationFactor, styleUrl)
    }

    /**
     * Disables the 3D terrain visualization.
     */
    fun disableTerrain() = stylableWorker.disableTerrain()

    /**
     * Gets the current projection type. Defaults to [MTProjectionType.MERCATOR] when unavailable.
     */
    suspend fun getProjection(): MTProjectionType = stylableWorker.getProjection()

    /**
     * Returns true if the current projection is globe; otherwise false.
     */
    suspend fun isGlobeProjection(): Boolean = stylableWorker.isGlobeProjection()

    /**
     * Returns true if 3D terrain visualization is enabled.
     */
    suspend fun hasTerrain(): Boolean = stylableWorker.hasTerrain()

    // CONTROLS / STYLE HELPERS

    /**
     * Adds the MapTiler logo control to the map.
     *
     * @param id The identifier for the control.
     */
    fun addLogoControl(id: String = java.util.UUID.randomUUID().toString()) = stylableWorker.addLogoControl(id)

    // Adds a point visualization layer using the helper with the provided options.
    internal fun addPointLayer(options: MTPointLayerOptions) = stylableWorker.addPointLayer(options)

    // Adds a heatmap visualization layer using the helper with the provided options.
    internal fun addHeatmapLayer(options: MTHeatmapLayerOptions) = stylableWorker.addHeatmapLayer(options)

    // Adds a polyline visualization layer using the helper with the provided options.
    internal fun addPolylineLayer(options: MTPolylineLayerOptions) = stylableWorker.addPolylineLayer(options)

    // Adds a polygon visualization layer using the helper with the provided options.
    internal fun addPolygonLayer(options: MTPolygonLayerOptions) = stylableWorker.addPolygonLayer(options)

    /**
     * Returns a helper instance for adding heatmap layers.
     */
    fun heatmapHelper(): MTHeatmapLayerHelper = MTHeatmapLayerHelper(this)

    /**
     * Returns a helper instance for adding point layers.
     */
    fun pointHelper(): MTPointLayerHelper = MTPointLayerHelper(this)

    /**
     * Returns a helper instance for adding polyline layers.
     */
    fun polylineHelper(): MTPolylineLayerHelper = MTPolylineLayerHelper(this)

    /**
     * Returns a helper instance for adding polygon layers.
     */
    fun polygonHelper(): MTPolygonLayerHelper = MTPolygonLayerHelper(this)

    /**
     * Creates a custom color ramp.
     */
    suspend fun createColorRamp(options: MTColorRampOptions = MTColorRampOptions()): MTColorRamp = stylableWorker.createColorRamp(options)

    /**
     * Creates a color ramp from an array definition.
     */
    suspend fun colorRampFromArrayDefinition(stops: List<MTArrayColorRampStop>): MTColorRamp =
        stylableWorker.createColorRampFromArrayDefinition(stops)

    /**
     * Access to the collection of built-in color ramps.
     */
    fun colorRampCollection(): MTColorRampCollection = MTColorRampCollection(stylableWorker)

    /**
     * Returns SDK style id for a given reference style.
     *
     * @param reference Reference style.
     */
    suspend fun getIdForReferenceStyle(reference: MTMapReferenceStyle): String? = stylableWorker.getIdForReferenceStyle(reference)

    /**
     * Returns SDK style id for a given style variant.
     *
     * @param variant Style variant.
     */
    suspend fun getIdForStyleVariant(variant: MTMapStyleVariant): String? =
        stylableWorker.getIdForStyleVariant(this.referenceStyle, variant)

    /**
     * Returns display name for a given reference style.
     *
     * @param reference Reference style.
     */
    suspend fun getNameForReferenceStyle(reference: MTMapReferenceStyle): String? = stylableWorker.getNameForReferenceStyle(reference)

    /**
     * Returns display name for a given style variant.
     *
     * @param variant Style variant.
     */
    suspend fun getDescriptionForReferenceStyle(reference: MTMapReferenceStyle): String? =
        stylableWorker.getDescriptionForReferenceStyle(reference)

    suspend fun getDescriptionForStyleVariant(variant: MTMapStyleVariant): String? =
        stylableWorker.getDescriptionForStyleVariant(
            this.referenceStyle,
            variant,
        )

    suspend fun getDescription(): String? =
        if (styleVariant != null) {
            getDescriptionForStyleVariant(
                styleVariant!!,
            )
        } else {
            getDescriptionForReferenceStyle(referenceStyle)
        }

    suspend fun getFullNameForReferenceStyle(reference: MTMapReferenceStyle): String? =
        stylableWorker.getFullNameForReferenceStyle(
            reference,
        )

    suspend fun getFullNameForStyleVariant(variant: MTMapStyleVariant): String? =
        stylableWorker.getFullNameForStyleVariant(
            this.referenceStyle,
            variant,
        )

    suspend fun getFullName(): String? =
        if (styleVariant != null) {
            getFullNameForStyleVariant(
                styleVariant!!,
            )
        } else {
            getFullNameForReferenceStyle(referenceStyle)
        }

    suspend fun getImageURLForReferenceStyle(reference: MTMapReferenceStyle): String? =
        stylableWorker.getImageURLForReferenceStyle(
            reference,
        )

    suspend fun getImageURLForStyleVariant(variant: MTMapStyleVariant): String? =
        stylableWorker.getImageURLForStyleVariant(
            this.referenceStyle,
            variant,
        )

    suspend fun getImageURL(): String? =
        if (styleVariant != null) {
            getImageURLForStyleVariant(
                styleVariant!!,
            )
        } else {
            getImageURLForReferenceStyle(referenceStyle)
        }

    suspend fun getExpandedStyleURLForReferenceStyle(reference: MTMapReferenceStyle): String? =
        stylableWorker.getExpandedStyleURLForReferenceStyle(
            reference,
        )

    suspend fun getExpandedStyleURLForStyleVariant(variant: MTMapStyleVariant): String? =
        stylableWorker.getExpandedStyleURLForStyleVariant(
            this.referenceStyle,
            variant,
        )

    suspend fun getExpandedStyleURL(): String? =
        if (styleVariant != null) {
            getExpandedStyleURLForStyleVariant(
                styleVariant!!,
            )
        } else {
            getExpandedStyleURLForReferenceStyle(referenceStyle)
        }

    suspend fun getTypeForReferenceStyle(reference: MTMapReferenceStyle): String? = stylableWorker.getTypeForReferenceStyle(reference)

    suspend fun getTypeForStyleVariant(variant: MTMapStyleVariant): String? =
        stylableWorker.getTypeForStyleVariant(
            this.referenceStyle,
            variant,
        )

    suspend fun getType(): String? =
        if (styleVariant != null) {
            getTypeForStyleVariant(
                styleVariant!!,
            )
        } else {
            getTypeForReferenceStyle(referenceStyle)
        }

    suspend fun getId(): String? =
        if (styleVariant != null) {
            getIdForStyleVariant(
                styleVariant!!,
            )
        } else {
            getIdForReferenceStyle(referenceStyle)
        }

    suspend fun getName(): String? =
        if (styleVariant != null) {
            getNameForStyleVariant(
                styleVariant!!,
            )
        } else {
            getNameForReferenceStyle(referenceStyle)
        }

    suspend fun getNameForStyleVariant(variant: MTMapStyleVariant): String? =
        stylableWorker.getNameForStyleVariant(
            this.referenceStyle,
            variant,
        )

    /**
     * Sets the glyphs URL template.
     *
     * @param url URL template for glyphs.
     */
    fun setGlyphs(url: java.net.URL) = stylableWorker.setGlyphs(url)

    /**
     * Sets the map language.
     *
     * @param language Desired language of the map labels.
     */
    fun setLanguage(language: MTLanguage) = stylableWorker.setLanguage(language)

    /**
     * Sets the map secondary language.
     *
     * @param language Desired secondary language of the map labels.
     */
    fun setSecondaryLanguage(language: MTLanguage) = stylableWorker.setSecondaryLanguage(language)

    /**
     * Updates the sprite of the map.
     *
     * @param spriteUrl The URL string pointing to the sprite image and JSON.
     */
    fun setSprite(spriteUrl: String) = stylableWorker.setSprite(spriteUrl)

    /**
     * Sets the global light options for the current style.
     * Provide a JSON object string compatible with MapLibre GL Light specification.
     * Example: { "anchor": "viewport", "intensity": 0.5 }
     *
     * @param lightOptionsJson Raw JSON object string with light options.
     */
    fun setLight(lightOptionsJson: String) = stylableWorker.setLight(lightOptionsJson)

    /**
     * Sets the sky appearance (colors, blends, or expressions).
     * Any field not explicitly provided keeps its previous value.
     */
    fun setSky(sky: com.maptiler.maptilersdk.map.options.MTSky) = stylableWorker.setSky(sky)

    /**
     * Returns the sky configuration.
     */
    suspend fun getSky(): com.maptiler.maptilersdk.map.options.MTSky? = stylableWorker.getSky()

    /**
     * Returns the source JSON for a given id.
     */
    suspend fun getSource(id: String): String? = stylableWorker.getSource(id)

    suspend fun getClusterExpansionZoom(
        sourceId: String,
        clusterId: Int,
    ): Double? =
        stylableWorker.getClusterExpansionZoom(
            sourceId,
            clusterId,
        )

    suspend fun getClusterChildren(
        sourceId: String,
        clusterId: Int,
    ): String? = stylableWorker.getClusterChildren(sourceId, clusterId)

    suspend fun getClusterLeaves(
        sourceId: String,
        clusterId: Int,
        limit: Int,
        offset: Int,
    ): String? =
        stylableWorker.getClusterLeaves(
            sourceId,
            clusterId,
            limit,
            offset,
        )

    fun setClusterOptions(
        sourceId: String,
        cluster: Boolean,
        clusterMaxZoom: Int,
        clusterRadius: Int,
    ) = stylableWorker.setClusterOptions(
        sourceId,
        cluster,
        clusterMaxZoom,
        clusterRadius,
    )

    /**
     * Returns the sprite JSON or URL.
     */
    suspend fun getSprite(): String? = stylableWorker.getSprite()

    /**
     * Returns the style JSON.
     */
    suspend fun getStyle(): String? = stylableWorker.getStyle()

    /**
     * Returns the terrain specification.
     */
    suspend fun getTerrain(): MTTerrainSpecification? = stylableWorker.getTerrain()

    /**
     * Returns the terrain exaggeration.
     */
    suspend fun getTerrainExaggeration(): Double = stylableWorker.getTerrainExaggeration()

    /**
     * Returns true if language was updated.
     */
    suspend fun isLanguageUpdated(): Boolean = stylableWorker.isLanguageUpdated()

    /**
     * Sets the globe space background (deep space/skybox).
     * Any field not explicitly provided keeps its previous value.
     */
    fun setSpace(space: com.maptiler.maptilersdk.map.options.MTSpace) = stylableWorker.setSpace(space)

    /**
     * Sets the atmospheric halo (glow) configuration on the globe.
     */
    fun setHalo(halo: com.maptiler.maptilersdk.map.options.MTHalo) = stylableWorker.setHalo(halo)

    /** Enables halo with default gradient. */
    fun enableHalo() = stylableWorker.enableHalo()

    /** Disables halo (animates out). */
    fun disableHalo() = stylableWorker.disableHalo()

    /** Disables halo state transitions (animations). */
    fun disableHaloAnimations() = stylableWorker.disableHaloAnimations()

    /** Disables space state transitions (animations). */
    fun disableSpaceAnimations() = stylableWorker.disableSpaceAnimations()

    /**
     * Sets whether world copies should render.
     *
     * @param shouldRenderWorldCopies If true, wrap the world horizontally.
     */
    fun setRenderWorldCopies(shouldRenderWorldCopies: Boolean) = stylableWorker.setRenderWorldCopies(shouldRenderWorldCopies)

    /**
     * Sets the current style by reference style and optional variant.
     * Changing the style resets sources and layers, including those declared in
     * [com.maptiler.maptilersdk.map.MTMapView] content. Markers and popups are kept.
     *
     * @param reference Reference style.
     * @param variant Optional style variant.
     */
    fun setStyle(
        reference: MTMapReferenceStyle,
        variant: MTMapStyleVariant? = null,
    ) {
        this.referenceStyle = reference
        this.styleVariant = variant
        // Apply the new style on the JS side first.
        stylableWorker.setStyle(reference, variant)

        // After a style change, the underlying map resets sources and layers.
        // Clear local caches and any pending tasks to avoid stale state.
        mapSources.clear()
        mapLayers.clear()
        queue.clear()
    }

    // Property setters (sync)
    fun setFilter(
        layerId: String,
        filter: PropertyValue,
    ) = stylableWorker.setFilter(layerId, filter)

    fun setLayoutProperty(
        layerId: String,
        name: String,
        value: PropertyValue,
    ) = stylableWorker.setLayoutProperty(layerId, name, value)

    fun setPaintProperty(
        layerId: String,
        name: String,
        value: PropertyValue,
    ) = stylableWorker.setPaintProperty(layerId, name, value)

    // Property setters (suspend)
    suspend fun setFilterAwait(
        layerId: String,
        filter: PropertyValue,
    ) = stylableWorker.setFilterAwait(layerId, filter)

    suspend fun setLayoutPropertyAwait(
        layerId: String,
        name: String,
        value: PropertyValue,
    ) = stylableWorker.setLayoutPropertyAwait(layerId, name, value)

    suspend fun setPaintPropertyAwait(
        layerId: String,
        name: String,
        value: PropertyValue,
    ) = stylableWorker.setPaintPropertyAwait(layerId, name, value)

    /**
     * Sets the state of a feature.
     *
     * @param feature The feature identifier.
     * @param state Raw JSON object string representing the state.
     */
    fun setFeatureState(
        feature: com.maptiler.maptilersdk.map.types.MTFeatureIdentifier,
        state: String,
    ) = stylableWorker.setFeatureState(feature, state)

    /**
     * Gets the state of a feature.
     *
     * @param feature The feature identifier.
     * @return The state as a JSON element, or null.
     */
    suspend fun getFeatureState(feature: com.maptiler.maptilersdk.map.types.MTFeatureIdentifier): JsonElement? =
        stylableWorker.getFeatureState(feature)

    /**
     * Removes the state of a feature.
     *
     * @param feature The feature identifier.
     * @param key The state key to remove. If null, all states are removed.
     */
    fun removeFeatureState(
        feature: com.maptiler.maptilersdk.map.types.MTFeatureIdentifier,
        key: String? = null,
    ) = stylableWorker.removeFeatureState(feature, key)

    // Layer queries

    /**
     * Returns the layers of the current style in rendering order, including the built-in MapTiler style layers.
     *
     * The result is a fresh snapshot each call; it reflects style changes and visibility toggles.
     *
     * @param query Optional filter. When `null`, all layers are returned.
     */
    suspend fun getStyleLayers(query: MTLayerQuery? = null): List<MTStyleLayerInfo> {
        val layers = stylableWorker.getStyleLayers()
        return if (query == null) layers else layers.filter { query.matches(it) }
    }

    /**
     * Returns the raw JSON value of a layout property, or `null` if the layer does not exist or the property is unset.
     */
    suspend fun getLayoutProperty(
        layerId: String,
        name: String,
    ): JsonElement? = stylableWorker.getLayerProperty(layerId, name, LayerPropertyKind.LAYOUT)

    /**
     * Returns the raw JSON value of a paint property, or `null` if the layer does not exist or the property is unset.
     */
    suspend fun getPaintProperty(
        layerId: String,
        name: String,
    ): JsonElement? = stylableWorker.getLayerProperty(layerId, name, LayerPropertyKind.PAINT)

    /**
     * Sets a layout property on every layer matching [query] in a single bridge call.
     *
     * @return Identifiers of the affected layers.
     */
    suspend fun setLayoutProperty(
        query: MTLayerQuery,
        name: String,
        value: PropertyValue,
    ): List<String> {
        val ids = getStyleLayers(query).map { it.id }
        stylableWorker.setPropertyForLayers(ids, name, value, LayerPropertyKind.LAYOUT)
        return ids
    }

    /**
     * Sets a paint property on every layer matching [query] in a single bridge call.
     *
     * @return Identifiers of the affected layers.
     */
    suspend fun setPaintProperty(
        query: MTLayerQuery,
        name: String,
        value: PropertyValue,
    ): List<String> {
        val ids = getStyleLayers(query).map { it.id }
        stylableWorker.setPropertyForLayers(ids, name, value, LayerPropertyKind.PAINT)
        return ids
    }

    /**
     * Shows or hides every layer matching [query].
     *
     * Visibility is part of the style, so it is reset when the style changes (see [setStyle]).
     *
     * @return Identifiers of the affected layers.
     */
    suspend fun setVisibility(
        query: MTLayerQuery,
        visible: Boolean,
    ): List<String> = setLayoutProperty(query, VISIBILITY, visibilityValue(visible))

    /**
     * Shows or hides every layer of the given [category] in the current style.
     *
     * @return Identifiers of the affected layers.
     */
    suspend fun setVisibility(
        category: MTLayerCategory,
        visible: Boolean,
    ): List<String> = setVisibility(MTLayerQuery.of(category), visible)

    /**
     * Toggles the layers matching [query]: hides them all if any is visible, otherwise shows them all.
     *
     * @return The new visibility, or `null` if no layer matched.
     */
    suspend fun toggleVisibility(query: MTLayerQuery): Boolean? {
        val layers = getStyleLayers(query)
        if (layers.isEmpty()) return null

        val visible = layers.none { it.isVisible }
        stylableWorker.setPropertyForLayers(
            layers.map { it.id },
            VISIBILITY,
            visibilityValue(visible),
            LayerPropertyKind.LAYOUT,
        )
        return visible
    }

    /**
     * Toggles every layer of the given [category]. See [toggleVisibility].
     */
    suspend fun toggleVisibility(category: MTLayerCategory): Boolean? = toggleVisibility(MTLayerQuery.of(category))

    /**
     * Builds legend entries for the given categories, skipping categories with no layers in the current style.
     *
     * Each entry carries the layer ids (for toggling), the current visibility and a representative color taken from
     * the style's paint properties.
     *
     * @param categories Categories to include, in the order they should appear.
     */
    suspend fun getLegend(categories: List<MTLayerCategory> = MTLayerCategory.entries): List<MTLegendItem> {
        val layers = stylableWorker.getStyleLayers()

        return categories.mapNotNull { category ->
            val matching = layers.filter { category.matches(it) }
            if (matching.isEmpty()) return@mapNotNull null

            val color =
                MTLegendColorResolver.swatchSource(category, matching)?.let { (layer, property) ->
                    MTLegendColorResolver.firstColor(getPaintProperty(layer.id, property))
                }

            MTLegendItem(
                category = category,
                name = category.defaultName,
                layerIds = matching.map { it.id },
                isVisible = matching.any { it.isVisible },
                color = color,
            )
        }
    }

    private fun visibilityValue(visible: Boolean): PropertyValue = PropertyValue.Str(if (visible) "visible" else "none")

    private companion object {
        const val VISIBILITY = "visibility"
    }
}

internal class StyleTask(
    val name: String,
    private val action: () -> Unit,
) {
    fun execute() = action()
}
