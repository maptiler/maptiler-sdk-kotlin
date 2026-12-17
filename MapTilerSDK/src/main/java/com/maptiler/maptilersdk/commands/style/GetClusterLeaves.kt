package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.toJSStringLiteral

internal class GetClusterLeaves(
    private val sourceId: String,
    private val clusterId: Int,
    private val limit: Int,
    private val offset: Int,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false
    override val isPromiseReturnType: Boolean = true

    override fun toJS(): String =
        "${MTBridge.MAP_OBJECT}.getSource(${sourceId.toJSStringLiteral()}).getClusterLeaves($clusterId, $limit, $offset)"
}
