package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.toJSStringLiteral

internal class SetClusterOptions(
    private val sourceId: String,
    private val cluster: Boolean,
    private val clusterMaxZoom: Int,
    private val clusterRadius: Int,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String {
        return "${MTBridge.MAP_OBJECT}.getSource(${sourceId.toJSStringLiteral()})" +
            ".setClusterOptions({ cluster: $cluster, clusterMaxZoom: $clusterMaxZoom, clusterRadius: $clusterRadius })"
    }
}
