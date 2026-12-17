/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.style

import org.junit.Assert.assertEquals
import org.junit.Test

class IdentifierEscapingTest {
    private val trickyId = "it's \"my\" \\ id\nnext"
    private val trickyIdLiteral = "\"it's \\\"my\\\" \\\\ id\\nnext\""

    @Test
    fun `layer id with quotes, backslash and newline is a single literal`() {
        assertEquals(
            "map.getLayer($trickyIdLiteral) && map.removeLayer($trickyIdLiteral);",
            RemoveLayerById(trickyId).toJS(),
        )
    }

    @Test
    fun `layer id and property name are escaped in setFilter and setLayoutProperty`() {
        assertEquals(
            "JSON.stringify(map.getFilter($trickyIdLiteral));",
            GetFilter(trickyId).toJS(),
        )
        assertEquals(
            "map.setLayerZoomRange($trickyIdLiteral, 1.0, 2.0);",
            SetLayerZoomRange(trickyId, 1.0, 2.0).toJS(),
        )
    }

    @Test
    fun `source id with quotes, backslash and newline is a single literal`() {
        assertEquals(
            "map.getSource($trickyIdLiteral) && map.removeSource($trickyIdLiteral);",
            RemoveSourceById(trickyId).toJS(),
        )
        assertEquals(
            "map.isSourceLoaded($trickyIdLiteral);",
            IsSourceLoaded(trickyId).toJS(),
        )
    }

    @Test
    fun `injection attempt in source id cannot break out of the call`() {
        assertEquals(
            "!!map.getSource(\"'); alert(1); ('\");",
            SourceExists("'); alert(1); ('").toJS(),
        )
    }
}
