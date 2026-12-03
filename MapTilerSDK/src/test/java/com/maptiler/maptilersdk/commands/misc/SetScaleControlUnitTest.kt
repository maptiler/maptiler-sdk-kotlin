/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.misc

import com.maptiler.maptilersdk.map.types.MTScaleUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SetScaleControlUnitTest {
    @Test
    fun `toJS matches signature`() {
        val commandMetric = SetScaleControlUnit(MTScaleUnit.METRIC)
        val commandImperial = SetScaleControlUnit(MTScaleUnit.IMPERIAL)

        assertEquals(
            """
            if (map.scaleControl) {
                map.scaleControl.setUnit("metric");
            }
            if (window.mapControls) {
                for (const key in window.mapControls) {
                    if (window.mapControls[key] instanceof maptilersdk.ScaleControl) {
                        window.mapControls[key].setUnit("metric");
                    }
                }
            }
            """.trimIndent(),
            commandMetric.toJS(),
        )

        assertEquals(
            """
            if (map.scaleControl) {
                map.scaleControl.setUnit("imperial");
            }
            if (window.mapControls) {
                for (const key in window.mapControls) {
                    if (window.mapControls[key] instanceof maptilersdk.ScaleControl) {
                        window.mapControls[key].setUnit("imperial");
                    }
                }
            }
            """.trimIndent(),
            commandImperial.toJS(),
        )
    }

    @Test
    fun `isPrimitiveReturnType is false`() {
        val command = SetScaleControlUnit(MTScaleUnit.METRIC)
        assertFalse(command.isPrimitiveReturnType)
    }
}
