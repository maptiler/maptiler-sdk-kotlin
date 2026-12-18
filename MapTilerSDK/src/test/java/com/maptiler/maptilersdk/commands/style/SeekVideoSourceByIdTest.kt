/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import com.maptiler.maptilersdk.bridge.MTBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SeekVideoSourceByIdTest {
    @Test
    fun seekVideoSourceById_toJS_CallsSeek() {
        val sourceId = "my-video-source"
        val seconds = 15.5
        val command = SeekVideoSourceById(sourceId, seconds)

        assertFalse(command.isPrimitiveReturnType)

        val js = command.toJS()

        assertEquals("${MTBridge.MAP_OBJECT}.getSource(\"$sourceId\").seek($seconds);", js)
    }
}
