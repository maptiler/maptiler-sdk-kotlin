package com.maptiler.maptilersdk.commands.misc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ResizeTest {
    @Test
    fun `resize emits expected invocation`() {
        val command = Resize()

        assertEquals("map.resize();", command.toJS())
        assertFalse(command.isPrimitiveReturnType)
    }
}
