package com.maptiler.maptilersdk.commands.style

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClusterCommandsTest {
    @Test
    fun `GetClusterExpansionZoom emits expected JS`() {
        val command = GetClusterExpansionZoom("source1", 42)
        assertEquals("map.getSource(\"source1\").getClusterExpansionZoom(42)", command.toJS())
        assertFalse(command.isPrimitiveReturnType)
        assertTrue(command.isPromiseReturnType)
    }

    @Test
    fun `GetClusterChildren emits expected JS`() {
        val command = GetClusterChildren("source2", 10)
        assertEquals("map.getSource(\"source2\").getClusterChildren(10)", command.toJS())
        assertFalse(command.isPrimitiveReturnType)
        assertTrue(command.isPromiseReturnType)
    }

    @Test
    fun `GetClusterLeaves emits expected JS`() {
        val command = GetClusterLeaves("source3", 10, 50, 100)
        assertEquals("map.getSource(\"source3\").getClusterLeaves(10, 50, 100)", command.toJS())
        assertFalse(command.isPrimitiveReturnType)
        assertTrue(command.isPromiseReturnType)
    }

    @Test
    fun `SetClusterOptions emits expected JS`() {
        val command = SetClusterOptions("source4", true, 14, 50)
        assertEquals(
            "map.getSource(\"source4\").setClusterOptions({ cluster: true, clusterMaxZoom: 14, clusterRadius: 50 })",
            command.toJS(),
        )
        assertFalse(command.isPrimitiveReturnType)
    }
}
