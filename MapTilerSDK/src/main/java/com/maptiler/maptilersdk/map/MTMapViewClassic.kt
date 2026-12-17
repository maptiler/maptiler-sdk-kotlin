/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.TextView
import com.maptiler.maptilersdk.MTConfig
import com.maptiler.maptilersdk.R
import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.style.MTMapStyleVariant
import com.maptiler.maptilersdk.map.style.MTStyle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive

/**
 * Object representing the map on the screen. Used with XML.
 *
 * For Compose use [MTMapView].
 */
class MTMapViewClassic(
    context: Context,
    attrs: AttributeSet,
) : FrameLayout(context, attrs) {
    private lateinit var webView: WebView

    @Suppress("PropertyName")
    private lateinit var _referenceStyle: MTMapReferenceStyle

    @Suppress("PropertyName")
    private lateinit var _controller: MTMapViewController

    @Suppress("PropertyName")
    private lateinit var _options: MTMapOptions

    @Suppress("PropertyName")
    private var _styleVariant: MTMapStyleVariant? = null

    /**
     * Coroutine scope of the map work bound to this view, cancelled when the view is detached from the window.
     */
    var scope: CoroutineScope = createMapCoroutineScope()
        private set

    // True after the view was detached, so that attaching it again restores the map.
    private var isDetached: Boolean = false

    internal var bridge: MTBridge? = null

    fun initialize(
        referenceStyle: MTMapReferenceStyle,
        options: MTMapOptions,
        controller: MTMapViewController,
        styleVariant: MTMapStyleVariant? = null,
    ) {
        this._referenceStyle = referenceStyle
        this._options = options
        this._controller = controller
        this._styleVariant = styleVariant

        if (!scope.isActive) {
            scope = createMapCoroutineScope()
        }

        // Drop the views of a previous initialization, whose WebView was released on detach.
        removeAllViews()

        // Inflate and bind WebView first so the executor manages loading and callbacks.
        val rootView = LayoutInflater.from(context).inflate(R.layout.mtmapview_layout, this, true)
        webView = rootView.findViewById(R.id.map)
        _controller.setWebView(webView)

        val warningTextView = rootView.findViewById<TextView>(R.id.mt_api_key_warning)
        val apiKey = MTConfig.apiKey
        if (apiKey.isEmpty() || apiKey == "YOUR_API_KEY") {
            warningTextView.visibility = View.VISIBLE
        } else {
            warningTextView.visibility = View.GONE
        }
        _controller.onInvalidAPIKey = {
            warningTextView.text = MTMapViewController.INVALID_API_KEY_MESSAGE
            warningTextView.visibility = View.VISIBLE
        }
        _controller.onWebViewReplaced = { oldWebView, newWebView ->
            val parent = oldWebView.parent as? ViewGroup
            if (parent != null) {
                parent.addView(newWebView, parent.indexOfChild(oldWebView), oldWebView.layoutParams)
                parent.removeView(oldWebView)
            }
            webView = newWebView
        }

        // Configure settings only (clients + loading are handled by the executor).
        webView.apply {
            settings.javaScriptEnabled = true
            settings.allowFileAccess = true
            settings.allowFileAccessFromFileURLs = true
            settings.allowUniversalAccessFromFileURLs = true
            settings.domStorageEnabled = true
            settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true

            isVerticalScrollBarEnabled = false
        }

        // Now bind the controller (attaches JS interface) and set options/style.
        _controller.bind(scope)
        _controller.options = options

        val style = MTStyle(referenceStyle, styleVariant)
        _controller.style = style
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()

        // The map was released on detach; load it again when the same view is attached again,
        // e.g. in a ViewPager or RecyclerView.
        if (isDetached && this::_controller.isInitialized) {
            initialize(_referenceStyle, _options, _controller, _styleVariant)
        }
        isDetached = false
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()

        // Ensure we release resources and cancel background work when the view is detached.
        if (this::_controller.isInitialized) {
            _controller.onInvalidAPIKey = null
            _controller.onWebViewReplaced = null
            _controller.destroy()
        }
        scope.cancel()
        isDetached = true
    }

    // A failed map command is logged instead of cancelling the other map work.
    private fun createMapCoroutineScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.Default + MTMapViewController.commandExceptionHandler)
}
