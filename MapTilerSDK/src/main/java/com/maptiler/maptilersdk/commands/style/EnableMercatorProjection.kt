/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand

internal class EnableMercatorProjection : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    // Persisted, so the JS SDK keeps the projection when the style changes.
    override fun toJS(): String = "${MTBridge.MAP_OBJECT}.setProjection('mercator', { persist: true });"
}
