/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.bridge

import android.content.Context
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.maptiler.maptilersdk.MTConfig
import com.maptiler.maptilersdk.helpers.MTDeviceProfile
import com.maptiler.maptilersdk.logging.MTLogLevel
import com.maptiler.maptilersdk.logging.MTLogType
import com.maptiler.maptilersdk.logging.MTLogger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

internal interface WebViewExecutorDelegate {
    fun onNavigationFinished(url: String)

    /**
     * Called on the main thread when the renderer process of the map WebView is gone and the WebView
     * was replaced by [newWebView]. The caller must put [newWebView] in place of [oldWebView] in its
     * view hierarchy, after which the map page is loaded again.
     */
    fun onWebViewReplaced(
        oldWebView: WebView,
        newWebView: WebView,
    )
}

internal class WebViewExecutor(
    private val context: Context,
) : MTCommandExecutable {
    object Constants {
        object Error {
            const val HANDLER = "errorHandler"
            const val MESSAGE = "message"
            const val UNKNOWN = "Unknown Error"
        }

        object Map {
            const val HANDLER = "mapHandler"
            const val EVENT = "event"
            const val DATA = "data"
        }

        object JSResources {
            const val MAPTILER_MAP = "MapTilerMap"
            const val MAPTILER_SDK = "maptiler-sdk.umd.min"
            const val MAPTILER_STYLESHEET = "maptiler-sdk"

            const val HTML_EXTENSION = "html"
            const val JS_EXTENSION = "js"
            const val CSS_EXTENSION = "css"
        }

        // Renderer process losses tolerated since the map was last ready before the page stops being reloaded.
        const val MAX_RENDER_PROCESS_RECOVERIES = 3
    }

    private var _webView: WebView? = null
    private var hasLoadedContent: Boolean = false
    private var jsInterfaceAdded: Boolean = false
    private var jsInterface: MTJavaScriptInterface? = null
    private var renderProcessGoneCount: Int = 0
    private var isContentLoadingSuspended: Boolean = false
    private var assetLoader: Any? = null
    private val promiseRegistry = ConcurrentHashMap<String, CompletableDeferred<MTBridgeReturnType>>()
    internal val webView: WebView
        get() {
            if (_webView == null) {
                initWebViewIfNeeded(context)
            }

            return _webView!!
        }

    var delegate: WebViewExecutorDelegate? = null

    private fun initWebViewIfNeeded(context: Context) {
        if (_webView == null) {
            _webView =
                WebView(context).apply {
                    val tier = MTDeviceProfile.detectTier(context)

                    setLayerType(View.LAYER_TYPE_HARDWARE, null)

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        // Offscreen pre-rasterization consumes significant VRAM.
                        // Disable it on low-end devices to prevent frequent GC and tile eviction.
                        settings.setOffscreenPreRaster(tier != MTDeviceProfile.Tier.LOW)
                    }
                    settings.javaScriptEnabled = true
                    settings.allowFileAccess = true
                    settings.allowFileAccessFromFileURLs = true
                    settings.allowUniversalAccessFromFileURLs = true
                    settings.domStorageEnabled = true
                    // Allow autoplay for HTML5 media (needed for video sources)
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.cacheMode = WebSettings.LOAD_CACHE_ELSE_NETWORK
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true

                    settings.userAgentString = "${settings.userAgentString} ${MTConfig.customUserAgent}"

                    isVerticalScrollBarEnabled = false

                    webChromeClient = MTWebChromeClient(context)
                    webViewClient = MapWebViewClient()

                    layoutParams =
                        ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )

                    // Defer loading until JS interface is attached and the view is attached.
                    // This prevents early page load causing "Android is not defined" on some devices.
                    if (isAttachedToWindow) {
                        ensureContentLoadedIfReady(this)
                    } else {
                        addOnAttachStateChangeListener(
                            object : View.OnAttachStateChangeListener {
                                override fun onViewAttachedToWindow(v: View) {
                                    ensureContentLoadedIfReady(this@apply)
                                    removeOnAttachStateChangeListener(this)
                                }

                                override fun onViewDetachedFromWindow(v: View) = Unit
                            },
                        )
                    }
                }
        }
    }

    internal fun setWebView(webView: WebView) {
        this._webView = webView
        val tier = MTDeviceProfile.detectTier(context)

        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            webView.setRendererPriorityPolicy(WebView.RENDERER_PRIORITY_IMPORTANT, true)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            webView.settings.setOffscreenPreRaster(tier != MTDeviceProfile.Tier.LOW)
        }
        // Allow autoplay for HTML5 media when a custom WebView is supplied
        webView.settings.mediaPlaybackRequiresUserGesture = false
        webView.settings.userAgentString = "${webView.settings.userAgentString} ${MTConfig.customUserAgent}"
        // Ensure our clients are attached so navigation callbacks work consistently.
        webView.webChromeClient = MTWebChromeClient(context)
        webView.webViewClient = MapWebViewClient()

        // If provided WebView is already attached, try loading if ready.
        if (webView.isAttachedToWindow) {
            ensureContentLoadedIfReady(webView)
        } else {
            webView.addOnAttachStateChangeListener(
                object : View.OnAttachStateChangeListener {
                    override fun onViewAttachedToWindow(v: View) {
                        ensureContentLoadedIfReady(webView)
                        webView.removeOnAttachStateChangeListener(this)
                    }

                    override fun onViewDetachedFromWindow(v: View) = Unit
                },
            )
        }
    }

    internal fun getAttachableWebView(): WebView? = webView

    override suspend fun execute(command: MTCommand): MTBridgeReturnType =
        withContext(Dispatchers.Main) {
            val webView = webView ?: throw MTError.BridgeNotLoaded
            val isVerbose = MTConfig.logLevel == MTLogLevel.Debug(true)

            val deferred = CompletableDeferred<MTBridgeReturnType>()

            if (command.isPromiseReturnType) {
                val requestId = UUID.randomUUID().toString()
                promiseRegistry[requestId] = deferred

                val asyncWrapper =
                    """
                    (async () => {
                        try {
                            const result = await (${command.toJS()});
                            Android.onPromiseResult('$requestId', JSON.stringify(result), null);
                        } catch (e) {
                            Android.onPromiseResult('$requestId', null, e.message || String(e));
                        }
                    })();
                    """.trimIndent()

                webView.evaluateJavascript(asyncWrapper, null)

                try {
                    return@withContext withTimeout(10000) { deferred.await() }
                } catch (e: TimeoutCancellationException) {
                    promiseRegistry.remove(requestId)
                    throw MTError.Timeout("Command ${command.javaClass.simpleName} timed out after 10000ms")
                }
            } else if (command.isPrimitiveReturnType) {
                webView.evaluateJavascript(command.toJS()) { result ->
                    try {
                        if (result == null || result == "null") {
                            if (isVerbose) {
                                MTLogger.log("$command completed with unsupported return type.", MTLogType.WARNING)
                            }

                            deferred.complete(MTBridgeReturnType.UnsupportedType)
                        } else {
                            try {
                                val parsedResult = MTBridgeReturnType.from(result)
                                deferred.complete(parsedResult)
                            } catch (e: Exception) {
                                deferred.completeExceptionally(MTError.InvalidResultType(result))
                            }
                        }
                    } catch (e: Exception) {
                        if (isVerbose) {
                            MTLogger.log("Bridging error occurred for $command: ${e.message}", MTLogType.ERROR)
                        }

                        deferred.completeExceptionally(MTError.Unknown(e.message ?: "Unknown error"))
                    }
                }
            } else {
                webView.evaluateJavascript(command.toJS(), null)
                deferred.complete(MTBridgeReturnType.UnsupportedType)
            }

            return@withContext deferred.await()
        }

    internal fun onPromiseResult(
        requestId: String,
        result: String?,
        error: String?,
    ) {
        val deferred = promiseRegistry.remove(requestId) ?: return
        if (error != null) {
            deferred.completeExceptionally(MTError.PromiseRejected(error))
        } else {
            try {
                if (result == null || result == "null") {
                    deferred.complete(MTBridgeReturnType.UnsupportedType)
                } else {
                    val parsedResult = MTBridgeReturnType.from(result)
                    deferred.complete(parsedResult)
                }
            } catch (e: Exception) {
                deferred.completeExceptionally(MTError.InvalidResultType(result ?: "null"))
            }
        }
    }

    internal fun destroy() {
        _webView?.destroy()
        _webView = null
    }

    internal fun addJSInterface(jsInterface: MTJavaScriptInterface) {
        this.jsInterface = jsInterface
        webView.addJavascriptInterface(jsInterface, "Android")
        jsInterfaceAdded = true
        // Attempt to load content now that the interface is ready.
        ensureContentLoadedIfReady(webView)
    }

    internal fun reload() {
        if (isContentLoadingSuspended) {
            isContentLoadingSuspended = false
            ensureContentLoadedIfReady(webView)
        } else {
            webView.reload()
        }
    }

    /**
     * Resets the renderer process loss counter, called once the map is ready.
     */
    internal fun onMapReady() {
        renderProcessGoneCount = 0
    }

    /**
     * Replaces [crashedWebView], whose renderer process is gone and which cannot be used anymore,
     * with a new WebView that loads the map page again once the delegate attaches it.
     */
    private fun recoverFromRenderProcessGone(
        crashedWebView: WebView,
        detail: RenderProcessGoneDetail?,
    ) {
        val reason = if (detail?.didCrash() == true) "crashed" else "was killed by the system"
        renderProcessGoneCount += 1
        isContentLoadingSuspended = renderProcessGoneCount > Constants.MAX_RENDER_PROCESS_RECOVERIES

        if (isContentLoadingSuspended) {
            MTLogger.log(
                "Map WebView renderer process $reason repeatedly, not reloading. Call reload() to try again.",
                MTLogType.CRITICAL_ERROR,
            )
        } else {
            MTLogger.log("Map WebView renderer process $reason, reloading the map.", MTLogType.ERROR)
        }

        // Commands awaiting a result from the lost page would otherwise wait until they time out.
        promiseRegistry.values.forEach { it.completeExceptionally(MTError.BridgeNotLoaded) }
        promiseRegistry.clear()

        _webView = null
        hasLoadedContent = false
        initWebViewIfNeeded(context)
        val newWebView = _webView!!
        jsInterface?.let { newWebView.addJavascriptInterface(it, "Android") }

        delegate?.onWebViewReplaced(crashedWebView, newWebView)

        (crashedWebView.parent as? ViewGroup)?.removeView(crashedWebView)
        crashedWebView.destroy()
    }

    private inner class MapWebViewClient : WebViewClient() {
        override fun onPageFinished(
            view: WebView?,
            url: String?,
        ) {
            url?.let { delegate?.onNavigationFinished(it) }
        }

        // Without handling this, the system kills the whole app when the WebView renderer process is gone.
        override fun onRenderProcessGone(
            view: WebView?,
            detail: RenderProcessGoneDetail?,
        ): Boolean {
            if (view != null && view === _webView) {
                recoverFromRenderProcessGone(view, detail)
            } else {
                // Not the current map WebView, e.g. one already replaced; it only has to be released.
                (view?.parent as? ViewGroup)?.removeView(view)
                view?.destroy()
            }

            return true
        }
    }

    private fun ensureContentLoadedIfReady(webView: WebView) {
        if (!hasLoadedContent && !isContentLoadingSuspended && jsInterfaceAdded && webView.isAttachedToWindow) {
            hasLoadedContent = true
            webView.loadUrl(
                "file:///android_asset/${Constants.JSResources.MAPTILER_MAP}.${Constants.JSResources.HTML_EXTENSION}",
            )
        }
    }
}
