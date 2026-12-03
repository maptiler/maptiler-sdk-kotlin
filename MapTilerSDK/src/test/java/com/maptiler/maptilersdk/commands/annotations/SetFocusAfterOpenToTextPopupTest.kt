/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.annotations

import com.maptiler.maptilersdk.annotations.MTTextPopup
import com.maptiler.maptilersdk.map.LngLat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SetFocusAfterOpenToTextPopupTest {
    @Test
    fun isPrimitiveReturnTypeIsFalse() {
        val popup = MTTextPopup("test_id", LngLat(0.0, 0.0))
        val command = SetFocusAfterOpenToTextPopup(popup, true)

        assertFalse(command.isPrimitiveReturnType)
    }

    @Test
    fun toJSReturnsCorrectStringForTrue() {
        val popup = MTTextPopup("test_id", LngLat(0.0, 0.0))
        val command = SetFocusAfterOpenToTextPopup(popup, true)

        val js = command.toJS()

        assertEquals("test_id.setFocusAfterOpen(true);", js)
    }

    @Test
    fun toJSReturnsCorrectStringForFalse() {
        val popup = MTTextPopup("test_id", LngLat(0.0, 0.0))
        val command = SetFocusAfterOpenToTextPopup(popup, false)

        val js = command.toJS()

        assertEquals("test_id.setFocusAfterOpen(false);", js)
    }
}
