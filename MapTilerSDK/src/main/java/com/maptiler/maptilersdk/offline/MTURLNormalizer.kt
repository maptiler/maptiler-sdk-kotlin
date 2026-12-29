/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.offline

import android.net.Uri
import com.maptiler.maptilersdk.MTConfig
import java.net.URLDecoder

/**
 * Normalizes MapTiler URLs for offline usage.
 */
internal object MTURLNormalizer {
    /**
     * Normalizes a URL by ensuring it uses the HTTPS scheme, points to the correct MapTiler API host,
     * and includes the API key from [MTConfig] if it isn't already present.
     *
     * @param url The URL to normalize.
     * @return The normalized URL.
     */
    fun normalize(url: String): String {
        val apiKey = MTConfig.apiKey
        return normalize(url, apiKey)
    }

    /**
     * Normalizes a URL by ensuring it uses the HTTPS scheme, points to the correct MapTiler API host,
     * and includes the provided API key as a query parameter if it isn't already present.
     * URLs of other hosts are returned unchanged, so the API key and session id are never sent to them.
     *
     * @param url The URL to normalize.
     * @param apiKey The MapTiler API key.
     * @param sessionId Optional session ID to include in the URL.
     * @return The normalized URL.
     */
    fun normalize(
        url: String,
        apiKey: String,
        sessionId: String? = null,
    ): String {
        if (!isMapTilerUrl(url)) {
            return url
        }

        var uri = Uri.parse(url)

        // Handle custom maptiler:// scheme
        if (uri.scheme == "maptiler") {
            val originalHost = uri.host ?: ""
            val originalPath = uri.path ?: ""

            // Map maptiler://<host>/<path> to https://<MTConfig.apiHost>/<host>/<path>
            val builder =
                Uri.Builder()
                    .scheme("https")
                    .authority(MTConfig.apiHost)

            var newPath = "/$originalHost"
            if (originalPath.isNotEmpty()) {
                if (!originalPath.startsWith("/")) {
                    newPath += "/"
                }
                newPath += originalPath
            }
            builder.encodedPath(newPath)
            builder.encodedQuery(uri.encodedQuery)
            builder.fragment(uri.fragment)
            uri = builder.build()
        }

        val builder = uri.buildUpon()

        // Ensure query parameter "key" is present
        if (uri.getQueryParameter("key") == null) {
            builder.appendQueryParameter("key", apiKey)
        }

        // Ensure query parameter "mtsid" is present if sessionId is provided
        if (sessionId != null && sessionId.isNotEmpty() && uri.getQueryParameter("mtsid") == null) {
            builder.appendQueryParameter("mtsid", sessionId)
        }

        return builder.build().toString()
    }

    /**
     * Removes the API key and session id from a MapTiler URL or URL template, so it can be stored on disk.
     * They are added back by [normalize] when the URL is requested. URLs of other hosts are returned unchanged.
     *
     * Only the [MTConfig] key ([apiKey]) is removed: a different key, e.g. one in a custom style URL, would be
     * replaced by the [MTConfig] key on download, which may not have access to the resource.
     */
    fun removingCredentials(
        url: String,
        apiKey: String,
    ): String {
        if (!isMapTilerUrl(url)) {
            return url
        }

        val parts = url.split("?", limit = 2)
        if (parts.size != 2) {
            return url
        }

        val query =
            parts[1].split("&").filter { item ->
                when {
                    item.isEmpty() || item.startsWith("mtsid=") -> false
                    item.startsWith("key=") -> apiKey.isEmpty() || decodedValue(item.removePrefix("key=")) != apiKey
                    else -> true
                }
            }
        return if (query.isEmpty()) parts[0] else "${parts[0]}?${query.joinToString("&")}"
    }

    private fun decodedValue(value: String): String =
        try {
            URLDecoder.decode(value, "UTF-8")
        } catch (e: IllegalArgumentException) {
            value
        }

    /**
     * Whether the URL (or URL template) points to MapTiler, so it may carry the API key.
     */
    fun isMapTilerUrl(url: String): Boolean {
        if (url.startsWith("maptiler://")) {
            return true
        }
        val host = hostOf(url)?.lowercase() ?: return false
        return host == MTConfig.apiHost.lowercase() ||
            MAPTILER_DOMAINS.any { host == it || host.endsWith(".$it") }
    }

    // The host of a URL string, also for URL templates that cannot be parsed as URIs (e.g. containing `{z}`).
    private fun hostOf(url: String): String? {
        val schemeEnd = url.indexOf("://")
        if (schemeEnd < 0) {
            return null
        }
        val authority = url.substring(schemeEnd + 3).takeWhile { it != '/' && it != '?' && it != '#' }
        return authority.substringAfterLast('@').substringBefore(':').ifEmpty { null }
    }

    private val MAPTILER_DOMAINS = listOf("maptiler.com", "maptiler.eu")
}
