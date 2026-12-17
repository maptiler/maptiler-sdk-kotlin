/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.JsonConfig
import com.maptiler.maptilersdk.helpers.toJSStringLiteral
import com.maptiler.maptilersdk.map.style.source.MTGeoJSONSource
import com.maptiler.maptilersdk.map.style.source.MTGeoJSONSourceDiff
import kotlinx.serialization.encodeToString

internal data class UpdateGeoJSONSourceData(
    val diff: MTGeoJSONSourceDiff,
    val source: MTGeoJSONSource,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String {
        val diffString = JsonConfig.json.encodeToString(diff)
        return "${MTBridge.MAP_OBJECT}.getSource(${source.identifier.toJSStringLiteral()}).updateData($diffString);"
    }
}
