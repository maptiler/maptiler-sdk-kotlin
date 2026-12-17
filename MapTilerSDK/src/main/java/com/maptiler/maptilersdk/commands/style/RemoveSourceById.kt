/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.toJSStringLiteral

internal data class RemoveSourceById(
    val sourceId: String,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String {
        val id = sourceId.toJSStringLiteral()
        return "${MTBridge.MAP_OBJECT}.getSource($id) && ${MTBridge.MAP_OBJECT}.removeSource($id);"
    }
}
