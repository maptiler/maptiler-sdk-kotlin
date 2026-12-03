/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map.style.source

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
data class MTGeoJSONProperty(
    val key: String,
    val value: JsonElement,
)

@Serializable
data class MTGeoJSONFeatureDiff(
    val id: JsonElement,
    val newGeometry: JsonObject? = null,
    val removeAllProperties: Boolean? = null,
    val removeProperties: List<String>? = null,
    val addOrUpdateProperties: List<MTGeoJSONProperty>? = null,
)

@Serializable
data class MTGeoJSONSourceDiff(
    val removeAll: Boolean? = null,
    val remove: List<JsonElement>? = null,
    val add: List<JsonObject>? = null,
    val update: List<MTGeoJSONFeatureDiff>? = null,
)
