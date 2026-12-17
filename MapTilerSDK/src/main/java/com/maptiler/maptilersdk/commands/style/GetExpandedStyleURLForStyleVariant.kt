/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.toJSStringLiteral
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.style.MTMapStyleVariant

internal data class GetExpandedStyleURLForStyleVariant(
    val referenceStyle: MTMapReferenceStyle,
    val styleVariant: MTMapStyleVariant,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = true

    override fun toJS(): String {
        val refName = referenceStyle.getName().toJSStringLiteral()
        val variantName = styleVariant.value.toJSStringLiteral()
        return "${MTBridge.SDK_OBJECT}.${MTBridge.STYLE_OBJECT}[$refName].getVariant($variantName).getExpandedStyleURL();"
    }
}
