/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.content.Context
import com.maptiler.maptilersdk.logging.MTLogType
import com.maptiler.maptilersdk.logging.MTLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.Executors

/**
 * A lightweight HTTP server for serving offline map assets.
 */
internal object MTOfflineHTTPServer {
    // Max pending connections queued before accept(); 50 is the JDK default used by ServerSocket(port).
    private const val BACKLOG = 50
    private val LOOPBACK_ADDRESS: InetAddress = InetAddress.getByAddress(byteArrayOf(127, 0, 0, 1))

    private var serverSocket: ServerSocket? = null
    private var port: Int = 18080
    private var isRunning = false
    private val serverExecutor = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val requestExecutor = Executors.newFixedThreadPool(4).asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + serverExecutor)

    /**
     * Starts the server on the specified port.
     *
     * @param context Android context.
     * @param preferredPort The port to listen on. Defaults to 18080.
     */
    fun start(
        context: Context,
        preferredPort: Int = 18080,
    ) {
        synchronized(this) {
            if (isRunning) return
            isRunning = true
        }

        scope.launch {
            try {
                serverSocket = createServerSocket(preferredPort)

                port = serverSocket?.localPort ?: 0
                MTLogger.log("Offline server ready on port $port", MTLogType.INFO)

                val router = MTOfflineRouter(context.applicationContext)

                while (isRunning) {
                    val clientSocket = serverSocket?.accept() ?: break
                    launch(requestExecutor) {
                        handleClient(clientSocket, router)
                    }
                }
            } catch (e: Exception) {
                if (isRunning) {
                    MTLogger.log("Offline server error: ${e.message}", MTLogType.ERROR)
                }
            } finally {
                stop()
            }
        }
    }

    /**
     * Stops the server and releases the port.
     */
    fun stop() {
        synchronized(this) {
            if (!isRunning) return
            isRunning = false
        }
        try {
            serverSocket?.close()
        } catch (e: Exception) {
            // Ignore
        }
        serverSocket = null
        MTLogger.log("Offline server stopped", MTLogType.INFO)
    }

    /**
     * Opens a server socket bound to the IPv4 loopback interface.
     *
     * @param preferredPort The port to listen on. Falls back to any available port if it is in use.
     */
    internal fun createServerSocket(preferredPort: Int): ServerSocket =
        try {
            ServerSocket(preferredPort, BACKLOG, LOOPBACK_ADDRESS)
        } catch (e: Exception) {
            MTLogger.log("Port $preferredPort is in use, falling back to any available port", MTLogType.INFO)
            ServerSocket(0, BACKLOG, LOOPBACK_ADDRESS)
        }

    /**
     * Returns the base URL string for the server.
     */
    fun baseURLString(): String {
        return "http://127.0.0.1:$port"
    }

    private fun handleClient(
        socket: Socket,
        router: MTOfflineRouter,
    ) {
        try {
            val reader = BufferedReader(InputStreamReader(socket.getInputStream()))
            val firstLine = reader.readLine() ?: return
            val parts = firstLine.split(" ")
            if (parts.size < 2) return

            val method = parts[0]
            val path = parts[1]

            if (method != "GET") {
                sendResponse(socket, 405, "Method Not Allowed".toByteArray(), "text/plain")
                return
            }

            if (path == "/health" || path == "/health/") {
                sendResponse(socket, 200, "OK".toByteArray(), "text/plain")
                return
            }

            val resolved = router.resolve(path)
            if (resolved == null) {
                sendResponse(socket, 404, "Not Found".toByteArray(), "text/plain")
                return
            }

            if (resolved.file == null) {
                sendResponse(socket, 200, ByteArray(0), resolved.mimeType)
                return
            }

            if (resolved.file.name == "style.json") {
                handleStyleJSON(socket, resolved.file, router.context)
                return
            }

            if (resolved.file.exists()) {
                sendResponse(socket, 200, resolved.file.readBytes(), resolved.mimeType)
            } else {
                sendResponse(socket, 404, "Not Found".toByteArray(), "text/plain")
            }
        } catch (e: Exception) {
            // Ignore socket errors
        } finally {
            try {
                socket.close()
            } catch (e: Exception) {
            }
        }
    }

    private fun handleStyleJSON(
        socket: Socket,
        file: File,
        context: Context,
    ) {
        try {
            val fileData = file.readText()
            val jsonObject = com.maptiler.maptilersdk.helpers.JsonConfig.json.decodeFromString<JsonObject>(fileData)

            val pathParts = file.parentFile?.name ?: ""
            val packId = pathParts

            var downloadedMaxZoom: Int? = null
            var isTerrainEnabled = false
            // Load manifest to get metadata
            val manifestFile = MTOfflineStoragePaths.getManifestFile(context, packId)
            if (manifestFile.exists()) {
                try {
                    val manifestJson = manifestFile.readText()
                    val manifest = com.maptiler.maptilersdk.helpers.JsonConfig.json.decodeFromString<JsonObject>(manifestJson)
                    val metadata = manifest["metadata"]?.jsonObject
                    downloadedMaxZoom = metadata?.get("maxZoom")?.jsonPrimitive?.content?.toIntOrNull()
                    isTerrainEnabled = metadata?.get("isTerrainEnabled")?.jsonPrimitive?.content?.toBoolean() ?: false
                } catch (e: Exception) {
                }
            }

            val processor = MTStyleProcessor(baseURLString(), packId)
            val transformed = processor.transform(jsonObject, downloadedMaxZoom, isTerrainEnabled)
            val transformedData = com.maptiler.maptilersdk.helpers.JsonConfig.json.encodeToString(JsonObject.serializer(), transformed)

            sendResponse(socket, 200, transformedData.toByteArray(), "application/json")
        } catch (e: Exception) {
            sendResponse(socket, 500, "Internal Server Error".toByteArray(), "text/plain")
        }
    }

    private fun sendResponse(
        socket: Socket,
        statusCode: Int,
        body: ByteArray,
        mimeType: String,
    ) {
        val statusText =
            when (statusCode) {
                200 -> "OK"
                404 -> "Not Found"
                405 -> "Method Not Allowed"
                else -> "Internal Server Error"
            }

        val out = BufferedOutputStream(socket.getOutputStream())
        val header = StringBuilder()
        header.append("HTTP/1.1 $statusCode $statusText\r\n")
        header.append("Content-Type: $mimeType\r\n")
        header.append("Content-Length: ${body.size}\r\n")
        header.append("Access-Control-Allow-Origin: *\r\n")
        header.append("Connection: close\r\n")
        header.append("\r\n")

        out.write(header.toString().toByteArray())
        out.write(body)
        out.flush()
    }

    /**
     * Checks if the server is currently running.
     */
    fun isRunning(): Boolean = synchronized(this) { isRunning }
}
