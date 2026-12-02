/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.annotations

import com.maptiler.maptilersdk.map.LngLat
import com.maptiler.maptilersdk.map.MTMapViewController
import com.maptiler.maptilersdk.map.style.MTStyle
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class MTMarkerTest {
    @Test
    fun addToDelegatesToStyleAddMarker() {
        val marker = MTMarker(LngLat(0.0, 0.0))
        val controller = mockk<MTMapViewController>()
        val style = mockk<MTStyle>(relaxed = true)

        every { controller.style } returns style

        marker.addTo(controller)

        verify { style.addMarker(marker) }
    }
}
