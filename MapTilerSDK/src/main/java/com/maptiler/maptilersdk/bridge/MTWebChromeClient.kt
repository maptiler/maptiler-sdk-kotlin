/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.bridge

import android.content.Context
import android.webkit.ConsoleMessage
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import com.maptiler.maptilersdk.location.hasLocationPermission
import com.maptiler.maptilersdk.logging.MTLogType
import com.maptiler.maptilersdk.logging.MTLogger

/**
 * Chrome client for the map WebView.
 *
 * Answers geolocation requests from the bundled map page (used by the geolocate control)
 * based on the app's location permission. The SDK never requests the permission itself.
 *
 * Routes the page's console output through MTLogger, so it is redacted and follows the SDK log level
 * instead of reaching Logcat directly.
 */
internal class MTWebChromeClient(
    context: Context,
) : WebChromeClient() {
    private val appContext: Context = context.applicationContext ?: context

    override fun onGeolocationPermissionsShowPrompt(
        origin: String?,
        callback: GeolocationPermissions.Callback?,
    ) {
        val allow = shouldAllowGeolocation(origin, appContext.hasLocationPermission())

        if (!allow) {
            MTLogger.log(
                "Geolocation denied for map page. Declare ACCESS_COARSE_LOCATION or ACCESS_FINE_LOCATION " +
                    "in your app manifest and request it at runtime to use the geolocate control.",
                MTLogType.WARNING,
            )
        }

        // retain = false so a revoked permission is respected on the next request.
        callback?.invoke(origin, allow, false)
    }

    override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
        consoleMessage ?: return false

        MTLogger.log("JavaScript console: ${consoleMessage.message()}", logType(consoleMessage.messageLevel()))

        // Handled, so WebView does not also print the unredacted message to Logcat.
        return true
    }

    internal companion object {
        /** Origin of the bundled map page loaded from android_asset. */
        private const val MAP_PAGE_ORIGIN = "file://"

        internal fun shouldAllowGeolocation(
            origin: String?,
            hasLocationPermission: Boolean,
        ): Boolean = hasLocationPermission && origin?.startsWith(MAP_PAGE_ORIGIN) == true

        internal fun logType(level: ConsoleMessage.MessageLevel?): MTLogType =
            when (level) {
                ConsoleMessage.MessageLevel.ERROR -> MTLogType.ERROR
                ConsoleMessage.MessageLevel.WARNING -> MTLogType.WARNING
                else -> MTLogType.INFO
            }
    }
}
