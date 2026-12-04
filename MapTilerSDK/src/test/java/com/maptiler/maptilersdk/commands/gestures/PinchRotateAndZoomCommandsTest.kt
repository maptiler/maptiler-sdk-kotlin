/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.gestures

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinchRotateAndZoomCommandsTest {
    @Test
    fun `isPinchRotateAndZoomEnabled command emits expected invocation`() {
        val command = IsPinchRotateAndZoomEnabled()

        assertEquals("map.touchZoomRotate.isEnabled();", command.toJS())
        assertTrue(command.isPrimitiveReturnType)
    }

    @Test
    fun `isPinchRotateAndZoomActive command emits expected invocation`() {
        val command = IsPinchRotateAndZoomActive()

        assertEquals("map.touchZoomRotate.isActive();", command.toJS())
        assertTrue(command.isPrimitiveReturnType)
    }
}
