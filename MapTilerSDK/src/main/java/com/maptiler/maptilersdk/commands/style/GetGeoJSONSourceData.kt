/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.toJSStringLiteral

internal class GetGeoJSONSourceData(
    private val sourceId: String,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = true
    override val isPromiseReturnType: Boolean = true

    override fun toJS(): String = "${MTBridge.MAP_OBJECT}.getSource(${sourceId.toJSStringLiteral()}).getData()"
}
