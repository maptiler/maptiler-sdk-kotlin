/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map.types

import org.junit.Assert.assertEquals
import org.junit.Test

class MTRTLTextPluginStatusTest {
    @Test
    fun `MTRTLTextPluginStatus from valid string maps correctly`() {
        assertEquals(MTRTLTextPluginStatus.UNAVAILABLE, MTRTLTextPluginStatus.from("unavailable"))
        assertEquals(MTRTLTextPluginStatus.DEFERRED, MTRTLTextPluginStatus.from("deferred"))
        assertEquals(MTRTLTextPluginStatus.LOADING, MTRTLTextPluginStatus.from("loading"))
        assertEquals(MTRTLTextPluginStatus.LOADED, MTRTLTextPluginStatus.from("loaded"))
        assertEquals(MTRTLTextPluginStatus.ERROR, MTRTLTextPluginStatus.from("error"))
    }

    @Test
    fun `MTRTLTextPluginStatus from invalid string defaults to UNAVAILABLE`() {
        assertEquals(MTRTLTextPluginStatus.UNAVAILABLE, MTRTLTextPluginStatus.from("unknown"))
        assertEquals(MTRTLTextPluginStatus.UNAVAILABLE, MTRTLTextPluginStatus.from(""))
    }
}
