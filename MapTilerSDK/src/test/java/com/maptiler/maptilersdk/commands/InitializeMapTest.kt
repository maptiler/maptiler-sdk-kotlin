package com.maptiler.maptilersdk.commands

import com.maptiler.maptilersdk.MTConfig
import com.maptiler.maptilersdk.map.MTMapOptions
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InitializeMapTest {
    @Test
    fun `toJS matches signature with prewarm`() {
        val options = MTMapOptions(prewarm = true)
        val command = InitializeMap("apikey", options, MTMapReferenceStyle.STREETS, null, true)
        val expectedOptionsStr =
            "{\"logoPosition\":\"top-left\",\"eventLevel\":\"CAMERA_ONLY\"," +
                "\"highFrequencyEventThrottleMs\":20,\"minimap\":false,\"geolocateControl\":false," +
                "\"navigationControl\":false,\"projectionControl\":false,\"scaleControl\":false," +
                "\"terrainControl\":false,\"prewarm\":true,\"isSessionLogicEnabled\":true}"
        val expected =
            "maptilersdk.prewarm(); initializeMap(\"apikey\", maptilersdk.MapStyle.STREETS, " +
                "$expectedOptionsStr, true, 'CAMERA_ONLY', 20, false, true, true); if (typeof map !== 'undefined' " +
                "&& map.telemetry) { map.telemetry.registerModule('maptiler-sdk-android', " +
                "'${MTConfig.VERSION}'); }"
        assertEquals(expected, command.toJS())
    }

    @Test
    fun `toJS matches signature without prewarm`() {
        val options = MTMapOptions(prewarm = false)
        val command = InitializeMap("apikey", options, MTMapReferenceStyle.STREETS, null, true)
        val expectedOptionsStr =
            "{\"logoPosition\":\"top-left\",\"eventLevel\":\"CAMERA_ONLY\"," +
                "\"highFrequencyEventThrottleMs\":20,\"minimap\":false,\"geolocateControl\":false," +
                "\"navigationControl\":false,\"projectionControl\":false,\"scaleControl\":false," +
                "\"terrainControl\":false,\"prewarm\":false,\"isSessionLogicEnabled\":true}"
        val expected =
            "initializeMap(\"apikey\", maptilersdk.MapStyle.STREETS, " +
                "$expectedOptionsStr, true, 'CAMERA_ONLY', 20, false, true, true); if (typeof map !== 'undefined' " +
                "&& map.telemetry) { map.telemetry.registerModule('maptiler-sdk-android', " +
                "'${MTConfig.VERSION}'); }"
        assertEquals(expected, command.toJS())
    }

    @Test
    fun `toJS passes useEuEndpoints flag`() {
        val options = MTMapOptions(prewarm = false)
        val command = InitializeMap("apikey", options, MTMapReferenceStyle.STREETS, null, true, true)
        assertTrue(command.toJS().contains("'CAMERA_ONLY', 20, true, true, true);"))
    }

    @Test
    fun `toJS passes disabled caching flag`() {
        val options = MTMapOptions(prewarm = false)
        val command =
            InitializeMap(
                "apikey",
                options,
                MTMapReferenceStyle.STREETS,
                null,
                true,
                isCachingEnabled = false,
            )
        val js = command.toJS()
        assertTrue(js.contains("'CAMERA_ONLY', 20, false, false, true);"))
        assertTrue(js.contains("map.telemetry.registerModule"))
    }

    @Test
    fun `toJS passes disabled telemetry flag and skips module registration`() {
        val options = MTMapOptions(prewarm = false)
        val command =
            InitializeMap(
                "apikey",
                options,
                MTMapReferenceStyle.STREETS,
                null,
                true,
                isTelemetryEnabled = false,
            )
        val js = command.toJS()
        assertTrue(js.endsWith("'CAMERA_ONLY', 20, false, true, false);"))
        assertFalse(js.contains("registerModule"))
    }
}
