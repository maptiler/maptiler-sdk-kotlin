/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MTURLNormalizerTest {
    @Test
    fun recognizesMapTilerHosts() {
        assertTrue(MTURLNormalizer.isMapTilerUrl("https://api.maptiler.com/tiles/v3/tiles.json"))
        assertTrue(MTURLNormalizer.isMapTilerUrl("https://api.maptiler.eu/tiles/v3/{z}/{x}/{y}?key=K"))
        assertTrue(MTURLNormalizer.isMapTilerUrl("https://cdn.maptiler.com/x"))
        assertTrue(MTURLNormalizer.isMapTilerUrl("maptiler://maps/streets-v4/style.json"))

        assertFalse(MTURLNormalizer.isMapTilerUrl("https://tiles.example.com/style.json"))
        assertFalse(MTURLNormalizer.isMapTilerUrl("https://maptiler.com.example.com/style.json"))
        assertFalse(MTURLNormalizer.isMapTilerUrl("https://user@example.com:443/style.json"))
        assertFalse(MTURLNormalizer.isMapTilerUrl("style.json"))
    }

    @Test
    fun otherHostsGetNoCredentials() {
        val url = "https://tiles.example.com/style.json?foo=bar"
        assertEquals(url, MTURLNormalizer.normalize(url, "MY_KEY", "SESSION"))
    }

    @Test
    fun removingCredentials() {
        assertEquals(
            "https://api.maptiler.com/tiles/v3/{z}/{x}/{y}?foo=bar",
            MTURLNormalizer.removingCredentials("https://api.maptiler.com/tiles/v3/{z}/{x}/{y}?key=K&mtsid=S&foo=bar", "K"),
        )
        assertEquals(
            "https://api.maptiler.eu/fonts/{fontstack}/{range}.pbf",
            MTURLNormalizer.removingCredentials("https://api.maptiler.eu/fonts/{fontstack}/{range}.pbf?key=K", "K"),
        )
        // Other providers keep their own credentials, since they are not added back on download.
        val other = "https://tiles.example.com/{z}/{x}/{y}.png?key=THEIR_KEY"
        assertEquals(other, MTURLNormalizer.removingCredentials(other, "THEIR_KEY"))
    }

    @Test
    fun removingCredentialsKeepsOtherKeys() {
        // A key other than the MTConfig one (e.g. from a custom style URL) is kept, so downloads use it.
        assertEquals(
            "https://api.maptiler.com/maps/custom/style.json?key=STYLE_KEY",
            MTURLNormalizer.removingCredentials(
                "https://api.maptiler.com/maps/custom/style.json?key=STYLE_KEY&mtsid=S",
                "CONFIG_KEY",
            ),
        )
        // Without an MTConfig key there is nothing to add back, so the URL keeps its key.
        val url = "https://api.maptiler.com/tiles/v3/{z}/{x}/{y}?key=K"
        assertEquals(url, MTURLNormalizer.removingCredentials(url, ""))
    }
}
