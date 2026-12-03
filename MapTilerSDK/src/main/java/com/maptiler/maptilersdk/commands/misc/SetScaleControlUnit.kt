/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.misc

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.JsonConfig
import com.maptiler.maptilersdk.map.types.MTScaleUnit

internal data class SetScaleControlUnit(
    val unit: MTScaleUnit,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String {
        val unitStr = JsonConfig.json.encodeToString(MTScaleUnit.serializer(), unit)
        return """
            if (${MTBridge.MAP_OBJECT}.scaleControl) {
                ${MTBridge.MAP_OBJECT}.scaleControl.setUnit($unitStr);
            }
            if (window.mapControls) {
                for (const key in window.mapControls) {
                    if (window.mapControls[key] instanceof ${MTBridge.SDK_OBJECT}.ScaleControl) {
                        window.mapControls[key].setUnit($unitStr);
                    }
                }
            }
            """.trimIndent()
    }
}
