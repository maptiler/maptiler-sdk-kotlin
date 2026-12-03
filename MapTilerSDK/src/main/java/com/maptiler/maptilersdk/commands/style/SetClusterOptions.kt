package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand

internal class SetClusterOptions(
    private val sourceId: String,
    private val cluster: Boolean,
    private val clusterMaxZoom: Int,
    private val clusterRadius: Int,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String {
        return "${MTBridge.MAP_OBJECT}.getSource(\"$sourceId\")" +
            ".setClusterOptions({ cluster: $cluster, clusterMaxZoom: $clusterMaxZoom, clusterRadius: $clusterRadius })"
    }
}
