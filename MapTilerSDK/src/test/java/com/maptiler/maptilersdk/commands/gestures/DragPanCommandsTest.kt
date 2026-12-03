/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.gestures

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DragPanCommandsTest {
    @Test
    fun `isDragPanEnabled command emits expected invocation`() {
        val command = IsDragPanEnabled()

        assertEquals("map.dragPan.isEnabled();", command.toJS())
        assertTrue(command.isPrimitiveReturnType)
    }

    @Test
    fun `isDragPanActive command emits expected invocation`() {
        val command = IsDragPanActive()

        assertEquals("map.dragPan.isActive();", command.toJS())
        assertTrue(command.isPrimitiveReturnType)
    }
}
