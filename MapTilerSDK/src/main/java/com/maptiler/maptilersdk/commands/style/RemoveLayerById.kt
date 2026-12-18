/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.toJSStringLiteral

internal data class RemoveLayerById(
    val layerId: String,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String {
        val id = layerId.toJSStringLiteral()
        return "${MTBridge.MAP_OBJECT}.getLayer($id) && ${MTBridge.MAP_OBJECT}.removeLayer($id);"
    }
}
