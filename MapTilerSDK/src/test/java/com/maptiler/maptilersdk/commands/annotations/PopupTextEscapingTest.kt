/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.annotations

import com.maptiler.maptilersdk.annotations.MTMarker
import com.maptiler.maptilersdk.annotations.MTTextPopup
import com.maptiler.maptilersdk.map.LngLat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PopupTextEscapingTest {
    private val trickyText = "It's \"quoted\" \\ text\nsecond line end"
    private val trickyTextLiteral = "\"It's \\\"quoted\\\" \\\\ text\\nsecond line\\u2028end\""

    @Test
    fun `setText escapes quotes, backslash and newlines`() {
        val popup = MTTextPopup("popup1", LngLat(0.0, 0.0))

        assertEquals(
            "popup1.setText($trickyTextLiteral);",
            SetTextToTextPopup(popup, trickyText).toJS(),
        )
    }

    @Test
    fun `addTextPopup escapes popup text`() {
        val popup = MTTextPopup("popup1", LngLat(0.0, 0.0))
        popup.text = trickyText

        val js = AddTextPopup(popup).toJS()

        assertTrue(js.contains(".setText($trickyTextLiteral)"))
        assertTrue(js.contains("id: \"popup1\","))
    }

    @Test
    fun `annotations reject identifiers that are not JS identifiers`() {
        assertThrows(IllegalArgumentException::class.java) {
            MTTextPopup("popup'); alert(1); ('", LngLat(0.0, 0.0))
        }
        assertThrows(IllegalArgumentException::class.java) {
            MTMarker("my-marker", LngLat(0.0, 0.0))
        }
    }

    @Test
    fun `annotations accept generated identifiers`() {
        MTTextPopup(_coordinates = LngLat(0.0, 0.0))
        MTMarker(_coordinates = LngLat(0.0, 0.0))
    }
}
