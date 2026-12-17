/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.bridge

import android.content.Context
import com.maptiler.maptilersdk.commands.navigation.GetZoom
import com.maptiler.maptilersdk.map.MTMapViewController
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.fail
import org.junit.Test

// Creating a WebView in local unit tests throws "Stub!", so these tests also verify that no WebView is created.
class WebViewExecutorLifecycleTest {
    private val context: Context = mockk(relaxed = true)

    @Test
    fun executeAfterDestroyFailsWithoutCreatingWebView() {
        val executor = WebViewExecutor(context)
        executor.destroy()

        assertBridgeNotLoaded { executor.execute(GetZoom()) }
    }

    @Test
    fun destroyIsIdempotent() {
        val executor = WebViewExecutor(context)

        executor.destroy("map.remove();")
        executor.destroy("map.remove();")

        assertBridgeNotLoaded { executor.execute(GetZoom()) }
    }

    @Test
    fun reloadAfterDestroyDoesNothing() {
        val executor = WebViewExecutor(context)
        executor.destroy()

        executor.reload()

        assertBridgeNotLoaded { executor.execute(GetZoom()) }
    }

    @Test
    fun promiseResultAfterDestroyIsIgnored() {
        val executor = WebViewExecutor(context)
        executor.destroy()

        executor.onPromiseResult("unknown-request", "1.0", null)
    }

    @Test
    fun commandTimeoutIsTenSeconds() {
        assertEquals(10_000L, WebViewExecutor.Constants.COMMAND_TIMEOUT_MS)
    }

    @Test
    fun controllerDestroyedTwiceRejectsCommands() {
        val controller = MTMapViewController(context)

        controller.destroy()
        controller.destroy()

        assertBridgeNotLoaded { controller.execute(GetZoom()) }
    }

    private fun assertBridgeNotLoaded(block: suspend () -> Unit) {
        runBlocking {
            try {
                block()
                fail("Expected MTError.BridgeNotLoaded")
            } catch (error: MTError) {
                assertSame(MTError.BridgeNotLoaded, error)
            }
        }
    }
}
