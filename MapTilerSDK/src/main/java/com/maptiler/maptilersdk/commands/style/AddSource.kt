/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.JSString
import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.JsonConfig
import com.maptiler.maptilersdk.helpers.formatUrlForJs
import com.maptiler.maptilersdk.helpers.toJSStringLiteral
import com.maptiler.maptilersdk.map.style.source.MTGeoJSONSource
import com.maptiler.maptilersdk.map.style.source.MTImageSource
import com.maptiler.maptilersdk.map.style.source.MTRasterDEMSource
import com.maptiler.maptilersdk.map.style.source.MTRasterTileSource
import com.maptiler.maptilersdk.map.style.source.MTSource
import com.maptiler.maptilersdk.map.style.source.MTVectorTileSource
import com.maptiler.maptilersdk.map.style.source.MTVideoSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal data class AddSource(
    val source: MTSource,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String =
        if (source is MTVectorTileSource) {
            handleMTVectorTileSource(source)
        } else if (source is MTRasterTileSource) {
            handleMTRasterTileSource(source)
        } else if (source is MTGeoJSONSource) {
            handleGeoJSONSource(source)
        } else if (source is MTRasterDEMSource) {
            handleMTRasterDEMSource(source)
        } else if (source is MTImageSource) {
            handleMTImageSource(source)
        } else if (source is MTVideoSource) {
            handleMTVideoSource(source)
        } else {
            ""
        }

    private fun handleMTVectorTileSource(source: MTVectorTileSource): JSString {
        val props = mutableListOf<String>()

        // Use serialized enum value (lowercase, per style spec)
        props += "type: '${source.type}'"
        props += "minzoom: ${source.minZoom}"
        props += "maxzoom: ${source.maxZoom}"
        props += "scheme: '${source.scheme}'"
        props += "bounds: ${source.bounds.contentToString()}"

        if (source.url != null) {
            props += "url: ${source.url!!.toString().toJSStringLiteral()}"
        } else if (source.tiles != null) {
            val urls: List<String> = source.tiles!!.map { it.toString() }
            val tilesString: JSString = JsonConfig.json.encodeToString(urls)
            props += "tiles: $tilesString"
        }

        if (source.attribution != null) {
            props += "attribution: ${source.attribution!!.toJSStringLiteral()}"
        }

        val propsString = props.joinToString(",\n            ")

        return """
        ${MTBridge.MAP_OBJECT}.addSource(${source.identifier.toJSStringLiteral()}, {
            $propsString
        });
        """
    }

    private fun handleGeoJSONSource(source: MTGeoJSONSource): JSString {
        val obj =
            buildJsonObject {
                put("type", JsonPrimitive(source.type.toString().lowercase()))

                // Set data from URL or inline JSON string
                when {
                    source.url != null -> put("data", JsonPrimitive(formatUrlForJs(source.url!!)))
                    !source.jsonString.isNullOrBlank() -> {
                        // Parse inline GeoJSON into a JsonElement so it serializes as an object, not a string
                        val dataEl = Json.parseToJsonElement(source.jsonString!!)
                        put("data", dataEl)
                    }
                }

                source.attribution?.let { put("attribution", JsonPrimitive(it)) }
                source.buffer?.let { put("buffer", JsonPrimitive(it)) }
                // Include cluster flag only when true to keep payload concise
                if (source.isCluster) put("cluster", JsonPrimitive(true))
                source.clusterMaxZoom?.let { put("clusterMaxZoom", JsonPrimitive(it)) }
                source.clusterRadius?.let { put("clusterRadius", JsonPrimitive(it)) }
                source.maxZoom?.let { put("maxzoom", JsonPrimitive(it)) }
                source.tolerance?.let { put("tolerance", JsonPrimitive(it)) }
                source.lineMetrics?.let { put("lineMetrics", JsonPrimitive(it)) }
            }

        val jsSourceString = JsonConfig.json.encodeToString(JsonObject.serializer(), obj)
        return "${MTBridge.MAP_OBJECT}.addSource(${source.identifier.toJSStringLiteral()}, $jsSourceString);"
    }

    // shared helper in helpers package

    private fun handleMTRasterTileSource(source: MTRasterTileSource): JSString {
        val props = mutableListOf<String>()

        // Use serialized enum value (lowercase, per style spec)
        props += "type: '${source.type}'"
        props += "minzoom: ${source.minZoom}"
        props += "maxzoom: ${source.maxZoom}"
        props += "scheme: '${source.scheme}'"
        props += "tileSize: ${source.tileSize}"
        props += "bounds: ${source.bounds.contentToString()}"

        if (source.url != null) {
            props += "url: ${source.url!!.toString().toJSStringLiteral()}"
        } else if (source.tiles != null) {
            val urls: List<String> = source.tiles!!.map { it.toString() }
            val tilesString: JSString = JsonConfig.json.encodeToString(urls)
            props += "tiles: $tilesString"
        }

        source.attribution?.let { props += "attribution: ${it.toJSStringLiteral()}" }

        val propsString = props.joinToString(",\n            ")

        return """
        ${MTBridge.MAP_OBJECT}.addSource(${source.identifier.toJSStringLiteral()}, {
            $propsString
        });
        """
    }

    private fun handleMTRasterDEMSource(source: MTRasterDEMSource): JSString {
        val props = mutableListOf<String>()

        props += "type: '${source.type}'"
        props += "minzoom: ${source.minZoom}"
        props += "maxzoom: ${source.maxZoom}"
        props += "tileSize: ${source.tileSize}"
        props += "bounds: ${source.bounds.contentToString()}"
        props += "encoding: '${source.encoding}'"

        if (source.url != null) {
            props += "url: ${source.url!!.toString().toJSStringLiteral()}"
        } else if (source.tiles != null) {
            val urls: List<String> = source.tiles!!.map { it.toString() }
            val tilesString: JSString = JsonConfig.json.encodeToString(urls)
            props += "tiles: $tilesString"
        }

        source.attribution?.let { props += "attribution: ${it.toJSStringLiteral()}" }

        val propsString = props.joinToString(",\n            ")

        return """
        ${MTBridge.MAP_OBJECT}.addSource(${source.identifier.toJSStringLiteral()}, {
            $propsString
        });
        """
    }

    private fun handleMTImageSource(source: MTImageSource): JSString {
        // coordinates must be encoded as array of [lng,lat] pairs
        val coords: List<List<Double>> = source.coordinates.map { listOf(it.lng, it.lat) }
        val coordsString: JSString = JsonConfig.json.encodeToString(coords)

        val props = mutableListOf<String>()
        props += "type: '${source.type}'"
        props += "url: ${source.url.toString().toJSStringLiteral()}"
        props += "coordinates: $coordsString"

        val propsString = props.joinToString(", ")
        return "${MTBridge.MAP_OBJECT}.addSource(${source.identifier.toJSStringLiteral()}, { $propsString });"
    }

    private fun handleMTVideoSource(source: MTVideoSource): JSString {
        // coordinates must be encoded as array of [lng,lat] pairs
        val coords: List<List<Double>> = source.coordinates.map { listOf(it.lng, it.lat) }
        val coordsString: JSString = JsonConfig.json.encodeToString(coords)

        // encode URLs to a compact JSON string array
        val urlStrings: List<String> = source.urls.map { it.toString() }
        val urlsJson: JSString = JsonConfig.json.encodeToString(urlStrings)

        val props = mutableListOf<String>()
        props += "type: '${source.type}'"
        props += "urls: $urlsJson"
        props += "coordinates: $coordsString"

        val propsString = props.joinToString(", ")
        return "${MTBridge.MAP_OBJECT}.addSource(${source.identifier.toJSStringLiteral()}, { $propsString });"
    }
}
