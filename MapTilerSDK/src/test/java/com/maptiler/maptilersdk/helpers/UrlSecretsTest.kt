/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.helpers

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlSecretsTest {
    private val apiKey = "abcDEF123456"

    @Test
    fun `url key and session id are redacted`() {
        val text = "Failed: https://api.maptiler.com/tiles/v3/0/0/0.pbf?key=abc123&mtsid=xyz&lang=en"

        assertEquals(
            "Failed: https://api.maptiler.com/tiles/v3/0/0/0.pbf?key=REDACTED&mtsid=REDACTED&lang=en",
            redactUrlSecrets(text),
        )
    }

    @Test
    fun `bare api key is redacted`() {
        val text = "Bridging error occurred for InitializeMap(apiKey=$apiKey, options=null): boom"

        assertEquals(
            "Bridging error occurred for InitializeMap(apiKey=REDACTED, options=null): boom",
            redactSecrets(text, apiKey),
        )
    }

    @Test
    fun `url and bare api key are both redacted`() {
        val text = "key $apiKey at https://api.maptiler.com/maps/streets/style.json?key=$apiKey"

        assertEquals(
            "key REDACTED at https://api.maptiler.com/maps/streets/style.json?key=REDACTED",
            redactSecrets(text, apiKey),
        )
    }

    @Test
    fun `empty or short api key only redacts url secrets`() {
        val text = "test value ?key=test"

        assertEquals("test value ?key=REDACTED", redactSecrets(text, ""))
        assertEquals("test value ?key=REDACTED", redactSecrets(text, "test"))
    }
}
