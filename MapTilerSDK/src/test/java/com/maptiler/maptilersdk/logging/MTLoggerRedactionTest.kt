/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.logging

import com.maptiler.maptilersdk.MTConfig
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class MTLoggerRedactionTest {
    private val apiKey = "abcDEF123456"
    private val messages = mutableListOf<String>()
    private var previousApiKey = ""

    @Before
    fun setup() {
        previousApiKey = MTConfig.apiKey
        MTConfig.apiKey = apiKey
        MTLogger.setCustomLogger(
            object : MTLoggable {
                override fun log(
                    message: String,
                    type: MTLogType,
                ) {
                    messages.add(message)
                }
            },
        )
    }

    @After
    fun tearDown() {
        MTConfig.apiKey = previousApiKey
        MTLogger.setCustomLogger(OSLogger())
    }

    @Test
    fun `custom logger never receives the api key`() {
        MTLogger.log("Map error: https://api.maptiler.com/maps/streets/style.json?key=$apiKey", MTLogType.ERROR)
        MTLogger.log("JavaScript console: apiKey is $apiKey", MTLogType.INFO)

        assertEquals(
            listOf(
                "Map error: https://api.maptiler.com/maps/streets/style.json?key=REDACTED",
                "JavaScript console: apiKey is REDACTED",
            ),
            messages,
        )
    }
}
