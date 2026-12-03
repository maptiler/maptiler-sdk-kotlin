/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map.style.source

import com.maptiler.maptilersdk.map.MTMapViewController
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.net.URL

/**
 * A geojson source.
 */
@Serializable
class MTGeoJSONSource : MTSource {
    companion object {
        fun fromUrl(
            identifier: String,
            url: URL,
        ): MTGeoJSONSource = MTGeoJSONSource(identifier = identifier, url = url)

        fun fromJsonString(
            identifier: String,
            json: String,
        ): MTGeoJSONSource = MTGeoJSONSource(identifier = identifier, jsonString = json)
    }

    /**
     * Unique identifier of a source.
     */
    override var identifier: String

    /**
     * Attribution to be displayed when the map is shown to a user.
     */
    var attribution: String? = null

    /**
     * A URL to a GeoJSON resource. Supported protocols are http, https.
     */
    @Serializable(with = URLAsStringSerializer::class)
    @SerialName("data")
    override var url: URL? = null

    /**
     * Type of the layer.
     */
    override var type: MTSourceType = MTSourceType.GEOJSON
        private set

    /**
     * GeoJSON String.
     *
     * GeoJSON string parses coordinates as Longitude, Latitude pairs, in that order.
     */
    var jsonString: String? = null

    /**
     * Size of the tile buffer on each side.
     *
     * Optional number between 0 and 512 inclusive. A value of 0 produces no buffer.
     * A value of 512 produces a buffer as wide as the tile itself.
     * Larger values produce fewer rendering artifacts near tile edges and slower performance.
     * Defaults to 128.
     */
    var buffer: Int? = 128

    /**
     * If the data is a collection of point features, sets the points by radius into groups.
     *
     * Defaults to false.
     */
    @SerialName("cluster")
    var isCluster: Boolean = false

    /**
     * Max zoom on which to cluster points if clustering is enabled.
     *
     * Defaults to one zoom less than maxzoom (so that last zoom features are not clustered).
     */
    var clusterMaxZoom: Double? = null

    /**
     * Radius of each cluster if clustering is enabled.
     *
     * A value of 512 indicates a radius equal to the width of a tile.
     *
     * Defaults to 50.
     */
    var clusterRadius: Double? = 50.0

    /**
     * Maximum zoom level at which to create vector tiles.
     *
     * Higher value means greater detail at high zoom levels.
     * Defaults to 18.
     */
    @SerialName("maxzoom")
    var maxZoom: Double? = 18.0

    /**
     * Douglas-Peucker simplification tolerance.
     *
     * Higher value means simpler geometries and faster performance.
     *  Defaults to 0.375
     */
    var tolerance: Double? = 0.375

    /**
     * Specifies whether to calculate line distance metrics
     */
    var lineMetrics: Boolean? = false

    constructor(
        identifier: String,
        attribution: String?,
        url: URL?,
        jsonString: String?,
        buffer: Int?,
        isCluster: Boolean,
        clusterMaxZoom: Double?,
        clusterRadius: Double?,
        maxZoom: Double?,
        tolerance: Double?,
        lineMetrics: Boolean?,
    ) {
        this.identifier = identifier
        this.attribution = attribution
        this.url = url
        this.jsonString = jsonString
        this.buffer = buffer
        this.isCluster = isCluster
        this.clusterMaxZoom = clusterMaxZoom
        this.clusterRadius = clusterRadius
        this.maxZoom = maxZoom
        this.tolerance = tolerance
        this.lineMetrics = lineMetrics
    }

    constructor(
        identifier: String,
        url: URL,
    ) {
        this.identifier = identifier
        this.url = url
    }

    constructor(
        identifier: String,
        jsonString: String,
    ) {
        this.identifier = identifier
        this.jsonString = jsonString
    }

    /**
     * Sets the data of the source.
     *
     * Used for updating the source data.
     *
     * @param data data to GeoJSON resource.
     * @param mapViewController MTMapViewController which holds the source.
     */
    fun setData(
        data: URL,
        mapViewController: MTMapViewController,
    ) {
        mapViewController.style?.setDataToSource(data, this)
    }

    /**
     * Sets the data of the source.
     *
     * Used for updating the source data.
     *
     * @param data GeoJSON string resource.
     * @param mapViewController MTMapViewController which holds the source.
     */
    fun setData(
        data: String,
        mapViewController: MTMapViewController,
    ) {
        mapViewController.style?.setGeoJSONSourceData(data, this)
    }

    /**
     * Returns the source actual GeoJSON data.
     *
     * @param mapViewController MTMapViewController which holds the source.
     * @return a promise which resolves to the source's actual GeoJSON data
     */
    suspend fun getData(mapViewController: MTMapViewController): String? {
        return mapViewController.style?.getGeoJSONSourceData(this.identifier)
    }

    /**
     * Updates the source data on a best-effort basis.
     *
     * @param diff The changes that need to be applied.
     * @param mapViewController MTMapViewController which holds the source.
     */
    fun updateData(
        diff: MTGeoJSONSourceDiff,
        mapViewController: MTMapViewController,
    ) {
        mapViewController.style?.updateGeoJSONSourceData(diff, this)
    }

    /**
     * Returns the source definition JSON.
     *
     * @param controller MTMapViewController which holds the source.
     */
    suspend fun getSource(controller: MTMapViewController): String? {
        return controller.style?.getSource(this.identifier)
    }

    /**
     * Gets the zoom level at which the cluster expands.
     *
     * @param clusterId The value of the cluster's cluster_id property.
     * @param controller MTMapViewController which holds the source.
     */
    suspend fun getClusterExpansionZoom(
        clusterId: Int,
        controller: MTMapViewController,
    ): Double? {
        return controller.style?.getClusterExpansionZoom(this.identifier, clusterId)
    }

    /**
     * Gets the children of a cluster (on the next zoom level).
     *
     * @param clusterId The value of the cluster's cluster_id property.
     * @param controller MTMapViewController which holds the source.
     */
    suspend fun getClusterChildren(
        clusterId: Int,
        controller: MTMapViewController,
    ): String? {
        return controller.style?.getClusterChildren(this.identifier, clusterId)
    }

    /**
     * Gets original points that belong to the cluster.
     *
     * @param clusterId The value of the cluster's cluster_id property.
     * @param limit The number of points to return.
     * @param offset The amount of points to skip.
     * @param controller MTMapViewController which holds the source.
     */
    suspend fun getClusterLeaves(
        clusterId: Int,
        limit: Int,
        offset: Int,
        controller: MTMapViewController,
    ): String? {
        return controller.style?.getClusterLeaves(this.identifier, clusterId, limit, offset)
    }

    /**
     * Sets the options of the cluster.
     *
     * @param cluster If the data is a collection of point features, sets the points by radius into groups.
     * @param clusterMaxZoom Max zoom on which to cluster points if clustering is enabled.
     * @param clusterRadius Radius of each cluster if clustering is enabled.
     * @param controller MTMapViewController which holds the source.
     */
    fun setClusterOptions(
        cluster: Boolean,
        clusterMaxZoom: Int,
        clusterRadius: Int,
        controller: MTMapViewController,
    ) {
        this.isCluster = cluster
        this.clusterMaxZoom = clusterMaxZoom.toDouble()
        this.clusterRadius = clusterRadius.toDouble()
        controller.style?.setClusterOptions(this.identifier, cluster, clusterMaxZoom, clusterRadius)
    }
}

object URLAsStringSerializer : KSerializer<URL> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("URL", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: URL,
    ) {
        val encoded =
            if (value.protocol.equals("file", ignoreCase = true) && (value.authority.isNullOrEmpty())) {
                // Preserve triple-slash form for file URLs (file:///path)
                "file://" + value.path
            } else {
                value.toString()
            }
        encoder.encodeString(encoded)
    }

    override fun deserialize(decoder: Decoder): URL = URL(decoder.decodeString())
}
