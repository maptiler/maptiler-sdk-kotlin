/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.misc

import com.maptiler.maptilersdk.bridge.MTCommand

internal class GetRTLTextPluginStatus : MTCommand {
    override val isPrimitiveReturnType: Boolean = true

    override fun toJS(): String = "maptilersdk.getRTLTextPluginStatus();"
}
