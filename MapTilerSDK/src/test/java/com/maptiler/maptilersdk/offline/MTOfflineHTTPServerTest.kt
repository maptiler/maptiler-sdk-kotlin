/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import com.maptiler.maptilersdk.logging.MTLogType
import com.maptiler.maptilersdk.logging.MTLoggable
import com.maptiler.maptilersdk.logging.MTLogger
import io.mockk.every
import io.mockk.mockk
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URL

class MTOfflineHTTPServerTest {
    private val openSockets = mutableListOf<ServerSocket>()

    @Before
    fun setUp() {
        MTLogger.setCustomLogger(
            object : MTLoggable {
                override fun log(
                    message: String,
                    type: MTLogType,
                ) = Unit
            },
        )
    }

    @After
    fun tearDown() {
        MTOfflineHTTPServer.stop()
        openSockets.forEach { it.close() }
    }

    @Test
    fun testServerSocketBindsToIPv4Loopback() {
        val socket = MTOfflineHTTPServer.createServerSocket(0).also { openSockets += it }

        assertEquals("127.0.0.1", socket.inetAddress.hostAddress)
    }

    @Test
    fun testFallbackServerSocketBindsToIPv4Loopback() {
        val occupied = MTOfflineHTTPServer.createServerSocket(0).also { openSockets += it }

        val socket = MTOfflineHTTPServer.createServerSocket(occupied.localPort).also { openSockets += it }

        assertNotEquals(occupied.localPort, socket.localPort)
        assertEquals("127.0.0.1", socket.inetAddress.hostAddress)
    }

    @Test
    fun testServerSocketAcceptsLoopbackConnection() {
        val socket = MTOfflineHTTPServer.createServerSocket(0).also { openSockets += it }

        Socket().use { client ->
            client.connect(InetSocketAddress("127.0.0.1", socket.localPort), CONNECT_TIMEOUT_MS)
            assertTrue(client.isConnected)
        }
    }

    @Test
    fun testServerSocketRejectsNonLoopbackConnection() {
        val lanAddress =
            NetworkInterface
                .getNetworkInterfaces()
                .toList()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && !it.isLoopbackAddress && !it.isLinkLocalAddress }
        assumeTrue("No non-loopback IPv4 address available", lanAddress != null)

        val socket = MTOfflineHTTPServer.createServerSocket(0).also { openSockets += it }

        val connected =
            try {
                Socket().use { client ->
                    client.connect(InetSocketAddress(lanAddress, socket.localPort), CONNECT_TIMEOUT_MS)
                    true
                }
            } catch (e: IOException) {
                false
            }

        assertFalse("Server must not be reachable via $lanAddress", connected)
    }

    @Test
    fun testStartedServerRespondsOnBaseURL() {
        val context = mockk<Context>()
        every { context.applicationContext } returns context

        MTOfflineHTTPServer.start(context, preferredPort = 0)

        val response = awaitHealthResponse()

        assertEquals(200, response)
    }

    @Test
    fun testRequestsWithoutSecretPrefixAreRejected() {
        val context = mockk<Context>()
        every { context.applicationContext } returns context

        MTOfflineHTTPServer.start(context, preferredPort = 0)
        assertEquals(200, awaitHealthResponse())

        val baseURL = MTOfflineHTTPServer.baseURLString()
        val origin = baseURL.substringBeforeLast('/')
        for (path in listOf("/health", "/offline/pack/style.json", "/wrong-token/health")) {
            val connection = URL("$origin$path").openConnection() as HttpURLConnection
            try {
                assertEquals("$path must not be served", 404, connection.responseCode)
            } finally {
                connection.disconnect()
            }
        }
    }

    @Test
    fun testSecretPrefixChangesOnRestart() {
        val context = mockk<Context>()
        every { context.applicationContext } returns context

        MTOfflineHTTPServer.start(context, preferredPort = 0)
        val first = MTOfflineHTTPServer.baseURLString()
        MTOfflineHTTPServer.stop()
        MTOfflineHTTPServer.start(context, preferredPort = 0)

        assertNotEquals(first.substringAfterLast('/'), MTOfflineHTTPServer.baseURLString().substringAfterLast('/'))
    }

    private fun awaitHealthResponse(): Int {
        val deadline = System.currentTimeMillis() + CONNECT_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            val baseURL = MTOfflineHTTPServer.baseURLString()
            if (!baseURL.endsWith(":0")) {
                try {
                    val connection = URL("$baseURL/health").openConnection() as HttpURLConnection
                    connection.connectTimeout = CONNECT_TIMEOUT_MS
                    try {
                        return connection.responseCode
                    } finally {
                        connection.disconnect()
                    }
                } catch (e: ConnectException) {
                    // Server not accepting yet.
                }
            }
            Thread.sleep(POLL_INTERVAL_MS)
        }
        throw AssertionError("Offline server did not respond within ${CONNECT_TIMEOUT_MS}ms")
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 2000
        const val POLL_INTERVAL_MS = 20L
    }
}
