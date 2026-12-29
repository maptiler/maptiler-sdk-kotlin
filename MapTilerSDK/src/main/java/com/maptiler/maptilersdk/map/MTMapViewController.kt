/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map

import android.content.Context
import android.webkit.WebView
import com.maptiler.maptilersdk.MTConfig
import com.maptiler.maptilersdk.annotations.MTAnchor
import com.maptiler.maptilersdk.annotations.MTMarker
import com.maptiler.maptilersdk.annotations.MTRotationAlignment
import com.maptiler.maptilersdk.annotations.MTTextPopup
import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTBridgeReturnType
import com.maptiler.maptilersdk.bridge.MTJavaScriptInterface
import com.maptiler.maptilersdk.bridge.MTJavascriptDelegate
import com.maptiler.maptilersdk.bridge.WebViewExecutor
import com.maptiler.maptilersdk.bridge.WebViewExecutorDelegate
import com.maptiler.maptilersdk.commands.InitializeMap
import com.maptiler.maptilersdk.commands.annotations.CloseTextPopup
import com.maptiler.maptilersdk.commands.annotations.OpenTextPopup
import com.maptiler.maptilersdk.commands.annotations.RemoveMarker
import com.maptiler.maptilersdk.commands.annotations.RemoveTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetAnchorToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetCloseButtonToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetCloseOnClickToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetCloseOnMoveToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetCoordinatesToMarker
import com.maptiler.maptilersdk.commands.annotations.SetCoordinatesToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetFocusAfterOpenToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetMarkerDraggable
import com.maptiler.maptilersdk.commands.annotations.SetMarkerOffset
import com.maptiler.maptilersdk.commands.annotations.SetMarkerRotation
import com.maptiler.maptilersdk.commands.annotations.SetMarkerRotationAlignment
import com.maptiler.maptilersdk.commands.annotations.SetMaxWidthToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetOffsetToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetSubpixelPositioningToTextPopup
import com.maptiler.maptilersdk.commands.annotations.SetTextToTextPopup
import com.maptiler.maptilersdk.commands.annotations.ToggleMarkerPopup
import com.maptiler.maptilersdk.commands.annotations.TrackTextPopupPointer
import com.maptiler.maptilersdk.commands.gestures.CooperativeGesturesDisable
import com.maptiler.maptilersdk.commands.gestures.CooperativeGesturesEnable
import com.maptiler.maptilersdk.commands.gestures.IsCooperativeGesturesEnabled
import com.maptiler.maptilersdk.commands.misc.GetMaptilerSessionId
import com.maptiler.maptilersdk.commands.misc.GpxToGeoJSON
import com.maptiler.maptilersdk.commands.misc.KmlToGeoJSON
import com.maptiler.maptilersdk.commands.misc.MapOnLoadAsync
import com.maptiler.maptilersdk.commands.misc.MapOnLoadWithTerrainAsync
import com.maptiler.maptilersdk.commands.misc.MapOnReadyAsync
import com.maptiler.maptilersdk.commands.misc.Redraw
import com.maptiler.maptilersdk.commands.misc.Repaint
import com.maptiler.maptilersdk.commands.misc.Resize
import com.maptiler.maptilersdk.commands.misc.TriggerRepaint
import com.maptiler.maptilersdk.commands.style.SetSecondaryLanguage
import com.maptiler.maptilersdk.events.EventProcessor
import com.maptiler.maptilersdk.events.EventProcessorDelegate
import com.maptiler.maptilersdk.events.MTEvent
import com.maptiler.maptilersdk.logging.MTLogLevel
import com.maptiler.maptilersdk.logging.MTLogType
import com.maptiler.maptilersdk.logging.MTLogger
import com.maptiler.maptilersdk.map.gestures.MTGestureService
import com.maptiler.maptilersdk.map.options.MTAnimationOptions
import com.maptiler.maptilersdk.map.options.MTCameraOptions
import com.maptiler.maptilersdk.map.options.MTFitBoundsOptions
import com.maptiler.maptilersdk.map.options.MTFlyToOptions
import com.maptiler.maptilersdk.map.options.MTPaddingOptions
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.style.MTMapStyleVariant
import com.maptiler.maptilersdk.map.style.MTStyle
import com.maptiler.maptilersdk.map.types.MTBounds
import com.maptiler.maptilersdk.map.types.MTData
import com.maptiler.maptilersdk.map.types.MTLanguage
import com.maptiler.maptilersdk.map.types.MTMapCorner
import com.maptiler.maptilersdk.map.types.MTPoint
import com.maptiler.maptilersdk.map.types.MTProjectionType
import com.maptiler.maptilersdk.map.types.MTRTLTextPluginStatus
import com.maptiler.maptilersdk.map.types.MTScaleUnit
import com.maptiler.maptilersdk.map.workers.navigable.MTNavigable
import com.maptiler.maptilersdk.map.workers.navigable.NavigableWorker
import com.maptiler.maptilersdk.map.workers.zoomable.MTZoomable
import com.maptiler.maptilersdk.map.workers.zoomable.ZoomableWorker
import com.maptiler.maptilersdk.offline.MTOfflineHTTPServer
import com.maptiler.maptilersdk.offline.MTOfflinePack
import com.maptiler.maptilersdk.offline.MTOfflinePackState
import com.maptiler.maptilersdk.offline.MTOfflineRegionDefinition
import com.maptiler.maptilersdk.offline.MTOfflineStorage
import com.maptiler.maptilersdk.offline.MTOfflineStoragePaths
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

interface MTMapViewDelegate {
    fun onMapViewInitialized()

    fun onEventTriggered(
        event: MTEvent,
        data: MTData?,
    )
}

/**
 * Object exposing methods and properties that enable changes to the map,
 * and events that can be interacted with.
 */
class MTMapViewController(
    private val context: Context,
) : WebViewExecutorDelegate,
    EventProcessorDelegate,
    MTJavascriptDelegate,
    MTZoomable,
    MTNavigable {
    private var coroutineScope: CoroutineScope? = null

    /**
     * Coroutine scope bound to the controller's lifecycle.
     */
    val scope: CoroutineScope? get() = coroutineScope

    private var bridge: MTBridge? = null
    private var eventProcessor: EventProcessor =
        EventProcessor().apply {
            delegate = this@MTMapViewController
        }
    private var webViewExecutor: WebViewExecutor? =
        WebViewExecutor(context).apply {
            delegate = this@MTMapViewController
        }

    private lateinit var zoomableWorker: ZoomableWorker
    private lateinit var navigableWorker: NavigableWorker

    private val jsInterface: MTJavaScriptInterface =
        MTJavaScriptInterface(context).apply {
            delegate = this@MTMapViewController
        }

    /**
     * Proxy style object of the map.
     */
    var style: MTStyle? = null
        set(value) {
            field = value
            onStyleUpdate()
        }

    private fun onStyleUpdate() {
        val br = bridge
        val scope = coroutineScope
        val currentStyle = style

        if (br != null && scope != null && currentStyle != null) {
            currentStyle.initWorker(br, scope)
        }
    }

    /**
     * Current options of the map object.
     */
    var options: MTMapOptions? = null

    /**
     * Delegate object responsible for event propagation
     */
    var delegate: MTMapViewDelegate? = null

    /**
     * Service responsible for gestures handling
     */
    var gestureService: MTGestureService? = null

    /**
     * Additional listeners that want to observe map events (e.g., overlay content).
     */
    private val contentDelegates: MutableSet<MTMapViewContentDelegate> = mutableSetOf()

    /**
     * Map of registered modules.
     */
    private val modules = mutableMapOf<String, MTMapModule>()

    // Map container layout (in parent coordinates, pixels). Used by Compose overlays to align.
    @Volatile
    internal var mapContainerOriginXPx: Int = 0

    @Volatile
    internal var mapContainerOriginYPx: Int = 0

    @Volatile
    internal var mapContainerWidthPx: Int = 0

    @Volatile
    internal var mapContainerHeightPx: Int = 0

    // Invoked on the main thread when MapTiler API rejects the API key (HTTP 401/403).
    internal var onInvalidAPIKey: (() -> Unit)? = null

    // Invoked on the main thread when the map WebView was replaced after its renderer process was gone.
    // The view hosting the map must swap the old WebView for the new one.
    internal var onWebViewReplaced: ((oldWebView: WebView, newWebView: WebView) -> Unit)? = null

    private val offlinePackLoadState = OfflinePackLoadState()

    @Volatile
    internal var isMapReady = false
        private set

    private val hasLoggedMissingOfflinePackHint = AtomicBoolean(false)

    init {
        bridge = MTBridge(webViewExecutor)
    }

    internal suspend fun initializeMap() {
        val apiKey = MTConfig.apiKey

        if (apiKey.isEmpty() || apiKey == "YOUR_API_KEY") {
            MTLogger.log(
                "Map Init Failed - API key not set! Set MTConfig.apiKey first.",
                MTLogType.WARNING,
            )
        }

        if (options != null) {
            MTConfig.isSessionLogicEnabled = (options!!.isSessionLogicEnabled)
        }

        val isSessionLogicEnabled = MTConfig.isSessionLogicEnabled

        val currentStyle = style ?: return

        isMapReady = false

        // Start directly with the offline style if a pack was loaded before the map was initialized.
        val pendingOfflinePack = offlinePackLoadState.onMapInitialized()
        if (pendingOfflinePack != null) {
            currentStyle.referenceStyle = pendingOfflinePack.referenceStyle
            currentStyle.styleVariant = null
        }

        // Apply device-aware lean defaults only where the developer left fields unset.
        // This keeps behavior non-breaking and favors responsiveness on low/mid devices.
        val effectiveOptions =
            options?.let { com.maptiler.maptilersdk.helpers.MTDeviceProfile.applyLeanDefaultsIfUnset(context, it) }
                ?: com.maptiler.maptilersdk.helpers.MTDeviceProfile.applyLeanDefaultsIfUnset(
                    context,
                    MTMapOptions(),
                )

        bridge!!.execute(
            InitializeMap(
                apiKey,
                effectiveOptions,
                currentStyle.referenceStyle,
                currentStyle.styleVariant,
                isSessionLogicEnabled,
                MTConfig.useEuEndpoints,
                MTConfig.isCachingEnabled,
                MTConfig.isTelemetryEnabled,
            ),
        )

        pendingOfflinePack?.region?.let { applyOfflineRegionLimits(it) }
    }

    /**
     * Loads an offline pack onto the map view.
     *
     * Without a loaded pack the map requests its style from MapTiler Cloud, so while the device is offline
     * the style never loads and [MTEvent.ON_READY] is not triggered. Call this method without waiting for
     * [MTEvent.ON_READY]. If the map is not initialized yet, the pack is applied during initialization.
     *
     * The pack's style loads asynchronously after this method returns and replaces all sources and layers.
     * Add your own sources and layers after the next [MTEvent.ON_IDLE].
     *
     * NOTE: This method requires cleartext traffic to be enabled for `127.0.0.1`.
     * The SDK includes a default `networkSecurityConfig` for this.
     *
     * @param pack The [MTOfflinePack] to load.
     * @param limitToRegion If true, limits max bounds and zoom range to the pack's region.
     */
    suspend fun loadOfflinePack(
        pack: MTOfflinePack,
        limitToRegion: Boolean = true,
    ) {
        if (pack.state != MTOfflinePackState.COMPLETED) {
            throw IllegalStateException("Offline pack ${pack.id} is not ready to load. Current state: ${pack.state}.")
        }

        val styleFile = MTOfflineStoragePaths.getStyleFile(context, pack.id)
        if (!styleFile.exists()) {
            throw IllegalStateException("Offline pack ${pack.id} is missing style.json on disk.")
        }

        if (!MTOfflineHTTPServer.isRunning()) {
            withContext(Dispatchers.IO) { MTOfflineHTTPServer.start(context) }
        }

        val baseURL = MTOfflineHTTPServer.baseURLString()
        val localStyleURL = "$baseURL/offline/${pack.id}/style.json"

        val styleUrl = URL(localStyleURL)
        val referenceStyle = MTMapReferenceStyle.CUSTOM(styleUrl)
        val region = if (limitToRegion) pack.region else null

        val isQueued = offlinePackLoadState.loadPack(OfflinePackLoadState.PendingOfflinePack(referenceStyle, region))
        if (isQueued) {
            MTLogger.log(
                "Map is not initialized yet, offline pack ${pack.id} will be applied on initialization.",
                MTLogType.INFO,
            )
            return
        }

        val currentStyle = style ?: MTStyle(referenceStyle, null)
        style = currentStyle
        currentStyle.setStyle(referenceStyle, null)

        region?.let { applyOfflineRegionLimits(it) }

        // Nudge camera to force fresh tile requests
        kotlinx.coroutines.delay(150)
        panBy(MTPoint(1.0, 1.0))
        panBy(MTPoint(-1.0, -1.0))
    }

    /**
     * Unloads the current offline pack and restores the map to an online style.
     *
     * @param fallbackStyle The reference style to load after unloading the pack.
     * @param fallbackVariant The style variant to load.
     * @param resetCameraLimits If true, clears any zoom and bounding box restrictions.
     */
    suspend fun unloadOfflinePack(
        fallbackStyle: MTMapReferenceStyle = MTMapReferenceStyle.STREETS,
        fallbackVariant: MTMapStyleVariant? = null,
        resetCameraLimits: Boolean = true,
    ) {
        offlinePackLoadState.unloadPack()

        val currentStyle = style ?: return
        currentStyle.setStyle(fallbackStyle, fallbackVariant)

        if (resetCameraLimits) {
            setMaxBounds(null)
            setMinZoom(0.0)
            setMaxZoom(24.0)
        }

        // Nudge camera to force fresh tile requests
        kotlinx.coroutines.delay(150)
        panBy(MTPoint(1.0, 1.0))
        panBy(MTPoint(-1.0, -1.0))
    }

    private fun applyOfflineRegionLimits(region: MTOfflineRegionDefinition) {
        setMaxBounds(region.bbox.toBounds())
        setMinZoom(region.minZoom.toDouble())
        setMaxZoom(region.maxZoom.toDouble())
    }

    /**
     * Logs a debug hint when the map fails to load while completed offline packs exist but none is loaded.
     * This is the typical symptom of displaying the map offline without calling [loadOfflinePack].
     */
    private fun logMissingOfflinePackHintIfNeeded() {
        if (MTConfig.logLevel !is MTLogLevel.Debug || isMapReady || offlinePackLoadState.isPackLoaded) return
        if (!hasLoggedMissingOfflinePackHint.compareAndSet(false, true)) return

        coroutineScope?.launch(Dispatchers.IO) {
            val completedPacksCount =
                runCatching { MTOfflineStorage.listMetadata(context) }
                    .getOrDefault(emptyList())
                    .count { it.state == MTOfflinePackState.COMPLETED }

            if (completedPacksCount > 0) {
                MTLogger.log(
                    "Map failed to load and no offline pack is loaded, while $completedPacksCount completed " +
                        "offline pack(s) are available. If the device is offline, call " +
                        "MTMapViewController.loadOfflinePack(pack) to display the map from a downloaded pack.",
                    MTLogType.WARNING,
                )
            }
        }
    }

    private fun initializeWorkers() {
        zoomableWorker = ZoomableWorker(bridge!!, coroutineScope!!)
        navigableWorker = NavigableWorker(bridge!!, coroutineScope!!)
    }

    internal fun bind(scope: CoroutineScope) {
        coroutineScope = scope
        gestureService = MTGestureService.create(coroutineScope!!, bridge!!, eventProcessor!!, this)

        initializeWorkers()

        webViewExecutor?.addJSInterface(jsInterface)
    }

    /**
     * Registers a module to the map view.
     *
     * @param module The module to be registered.
     */
    fun registerModule(module: MTMapModule) {
        modules[module.id] = module
        module.onAttach(this)

        // If the map is already initialized, notify the module immediately
        if (style != null && bridge != null) {
            module.onMapReady()
        }
    }

    /**
     * Executes a module bundle directly on the WebView.
     *
     * @param bundleString The raw JS content to evaluate.
     */
    suspend fun loadModuleBundle(bundleString: String) {
        bridge?.execute(com.maptiler.maptilersdk.commands.misc.LoadModuleBundle(bundleString))
    }

    /**
     * Executes a command on the bridge.
     *
     * @param command The command to execute.
     * @return The result of the command execution.
     */
    suspend fun execute(command: com.maptiler.maptilersdk.bridge.MTCommand): com.maptiler.maptilersdk.bridge.MTBridgeReturnType? =
        bridge?.execute(command)

    /**
     * Removes the map and releases its WebView. Safe to call more than once.
     *
     * Map commands executed afterwards fail with [com.maptiler.maptilersdk.bridge.MTError.BridgeNotLoaded]
     * until the controller is attached to a map view again, which loads the map anew.
     */
    fun destroy() {
        webViewExecutor?.destroy(com.maptiler.maptilersdk.commands.misc.Remove().toJS())

        isMapReady = false
        offlinePackLoadState.onMapReset()
        // Release the scope of the detached view; the next view binds its own.
        coroutineScope = null
    }

    internal fun setWebView(webView: WebView) {
        webViewExecutor?.setWebView(webView)
    }

    internal fun getAttachableWebView(): WebView = webViewExecutor!!.getAttachableWebView()

    override fun onWebViewReplaced(
        oldWebView: WebView,
        newWebView: WebView,
    ) {
        isMapReady = false
        offlinePackLoadState.onMapReset()

        // The new page starts without the sources, layers and markers tracked by the current style.
        style = style?.let { MTStyle(it.referenceStyle, it.styleVariant) }

        onWebViewReplaced?.invoke(oldWebView, newWebView)
    }

    override fun onNavigationFinished(url: String) {
        coroutineScope?.launch(Dispatchers.Default) {
            try {
                initializeMap()
            } catch (error: Exception) {
                MTLogger.log("Map Init error $error", MTLogType.ERROR)
            }
        }
    }

    fun reload() {
        webViewExecutor?.reload()
    }

    /**
     * Trigger the rendering of a single frame.
     * Use this method with custom layers to repaint the map when the layer changes.
     * Calling this multiple times before the next frame is rendered will still result in only a single frame being rendered.
     */
    fun triggerRepaint() {
        coroutineScope?.launch {
            bridge?.execute(TriggerRepaint())
        }
    }

    /**
     * Requests the map be repainted on the next animation frame.
     */
    fun repaint() {
        coroutineScope?.launch {
            bridge?.execute(Repaint())
        }
    }

    /**
     * Schedules a re-render of the map.
     * Useful before reading pixels or screenshots.
     */
    fun redraw() {
        coroutineScope?.launch {
            bridge?.execute(Redraw())
        }
    }

    /**
     * Forces the canvas to match its container when the layout changes without a window resize event.
     * Backed by map resize.
     */
    fun resize() {
        coroutineScope?.launch {
            bridge?.execute(Resize())
        }
    }

    /**
     * Switch between the default `api.maptiler.com` host and the EU-based `api.maptiler.eu` host
     * for this map and update [MTConfig.useEuEndpoints].
     * Set to `false` to switch back to the default.
     *
     * Prefer setting [MTConfig.useEuEndpoints] before the map is initialized, so the style is resolved
     * against the selected host. Changing it afterwards only affects subsequent requests.
     *
     * @param useEuEndpoints Boolean indicating whether the EU-based host should be used.
     */
    fun setUseEuEndpoints(useEuEndpoints: Boolean) {
        MTConfig.useEuEndpoints = useEuEndpoints
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.SetUseEuEndpoints(useEuEndpoints))
        }
    }

    /**
     * Returns the current SDK session UUID used for sessionized requests and telemetry.
     */
    suspend fun getMaptilerSessionId(): String = (bridge?.execute(GetMaptilerSessionId()) as? MTBridgeReturnType.StringValue)?.value ?: ""

    /**
     * Set the duration (millisec) of the terrain animation for growing or flattening.
     * Must be positive.
     *
     * @param duration The duration in milliseconds.
     */
    fun setTerrainAnimationDuration(duration: Double) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.style.SetTerrainAnimationDuration(duration))
        }
    }

    /**
     * Change the terrain exaggeration.
     *
     * @param exaggeration The new exaggeration factor.
     * @param animate If true, the transition will be animated.
     */
    fun setTerrainExaggeration(
        exaggeration: Double,
        animate: Boolean? = null,
    ) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.style.SetTerrainExaggeration(exaggeration, animate))
        }
    }

    /**
     * Returns the map's terrain exaggeration.
     */
    suspend fun getTerrainExaggeration(): Double = style?.getTerrainExaggeration() ?: 0.0

    /**
     * Set the map terrain.
     *
     * @param terrain The terrain specification or null to disable terrain.
     */
    fun setTerrain(terrain: com.maptiler.maptilersdk.map.style.MTTerrainSpecification?) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.style.SetTerrain(terrain))
        }
    }

    /**
     * Returns the map's terrain specification.
     */
    suspend fun getTerrain(): com.maptiler.maptilersdk.map.style.MTTerrainSpecification? = style?.getTerrain()

    /**
     * Updates the sprite of the map.
     *
     * @param spriteUrl The URL string pointing to the sprite image and JSON.
     */
    fun setSprite(spriteUrl: String) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.style.SetSprite(spriteUrl))
        }
    }

    /**
     * Returns the map's sprite JSON.
     */
    suspend fun getSprite(): String? = style?.getSprite()

    /**
     * Returns the map's sky configuration.
     */
    suspend fun getSky(): com.maptiler.maptilersdk.map.options.MTSky? = style?.getSky()

    /**
     * Returns the map's source JSON for a given id.
     */
    suspend fun getSource(id: String): String? = style?.getSource(id)

    /**
     * Returns the map's style JSON.
     */
    suspend fun getStyle(): String? = style?.getStyle()

    /**
     * Sets the state of a feature.
     *
     * @param feature The feature identifier.
     * @param state Raw JSON object string representing the state.
     */
    fun setFeatureState(
        feature: com.maptiler.maptilersdk.map.types.MTFeatureIdentifier,
        state: String,
    ) {
        style?.setFeatureState(feature, state)
    }

    /**
     * Gets the state of a feature.
     *
     * @param feature The feature identifier.
     * @return The state as a JSON element, or null.
     */
    suspend fun getFeatureState(feature: com.maptiler.maptilersdk.map.types.MTFeatureIdentifier): kotlinx.serialization.json.JsonElement? =
        style?.getFeatureState(feature)

    /**
     * Removes the state of a feature.
     *
     * @param feature The feature identifier.
     * @param key The state key to remove. If null, all states are removed.
     */
    fun removeFeatureState(
        feature: com.maptiler.maptilersdk.map.types.MTFeatureIdentifier,
        key: String? = null,
    ) {
        style?.removeFeatureState(feature, key)
    }

    /**
     * Returns whether the map's language was updated.
     */
    suspend fun isLanguageUpdated(): Boolean = style?.isLanguageUpdated() ?: false

    /**
     * Sets the secondary map language.
     *
     * @param language Desired secondary language of the map labels.
     */
    fun setSecondaryLanguage(language: MTLanguage) {
        coroutineScope?.launch {
            bridge?.execute(SetSecondaryLanguage(language))
        }
    }

    /**
     * Show or hide tile boundaries
     */
    fun showTileBoundaries(show: Boolean) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.ShowTileBoundaries(show))
        }
    }

    private var _navigationControlShowCompass: Boolean = true
    private var _navigationControlVisualizePitch: Boolean = false
    private var _navigationControlShowZoom: Boolean = true

    /**
     * navigationControl showCompass property adds compass visibility.
     * Backed by navigationControl showCompass to toggle compass visibility.
     */
    var navigationControlShowCompass: Boolean
        get() = _navigationControlShowCompass
        set(value) {
            _navigationControlShowCompass = value
            coroutineScope?.launch {
                bridge?.execute(
                    com.maptiler.maptilersdk.commands.misc.SetNavigationControlShowCompass(value),
                )
            }
        }

    /**
     * navigationControl showZoom property adds zoom controls visibility.
     * Backed by navigationControl showZoom to toggle zoom controls visibility.
     */
    var navigationControlShowZoom: Boolean
        get() = _navigationControlShowZoom
        set(value) {
            _navigationControlShowZoom = value
            coroutineScope?.launch {
                bridge?.execute(
                    com.maptiler.maptilersdk.commands.misc.SetNavigationControlShowZoom(value),
                )
            }
        }

    /**
     * navigationControl visualizePitch property adds pitch visualization.
     * Backed by navigationControl visualizePitch to toggle pitch visualization.
     */
    var navigationControlVisualizePitch: Boolean
        get() = _navigationControlVisualizePitch
        set(value) {
            _navigationControlVisualizePitch = value
            coroutineScope?.launch {
                bridge?.execute(
                    com.maptiler.maptilersdk.commands.misc.SetNavigationControlVisualizePitch(value),
                )
            }
        }

    /**
     * Adds the attribution control to the map.
     *
     * @param compact If `true`, forces the compact attribution.
     * @param customAttribution A string to be added to the end of the attribution.
     * @param position The position of the control.
     * @param id The identifier for the control.
     */
    fun addAttributionControl(
        compact: Boolean? = null,
        customAttribution: String? = null,
        position: MTMapCorner = MTMapCorner.BOTTOM_RIGHT,
        id: String = java.util.UUID.randomUUID().toString(),
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                com.maptiler.maptilersdk.commands.misc.AddAttributionControl(
                    compact,
                    customAttribution,
                    position,
                    id,
                ),
            )
        }
    }

    /**
     * Adds a scale control to the map.
     *
     * @param maxWidth The maximum length of the scale control in pixels.
     * @param unit Unit of the distance.
     * @param position The position of the control.
     * @param id The identifier for the control.
     */
    fun addScaleControl(
        maxWidth: Int? = null,
        unit: MTScaleUnit? = null,
        position: MTMapCorner = MTMapCorner.BOTTOM_LEFT,
        id: String = java.util.UUID.randomUUID().toString(),
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                com.maptiler.maptilersdk.commands.misc.AddScaleControl(
                    maxWidth,
                    unit,
                    position,
                    id,
                ),
            )
        }
    }

    /**
     * Set the scale control's unit.
     *
     * @param unit Unit of the distance.
     */
    fun setScaleControlUnit(unit: MTScaleUnit) {
        coroutineScope?.launch {
            bridge?.execute(
                com.maptiler.maptilersdk.commands.misc.SetScaleControlUnit(
                    unit,
                ),
            )
        }
    }

    /**
     * Adds the MapTiler navigation control to the map.
     *
     * @param position The position of the control.
     * @param showCompass Show compass button.
     * @param showZoom Show zoom buttons.
     * @param visualizePitch Visualize pitch on the compass.
     * @param id The identifier for the control.
     */
    fun addNavigationControl(
        position: MTMapCorner = MTMapCorner.TOP_RIGHT,
        showCompass: Boolean = true,
        showZoom: Boolean = true,
        visualizePitch: Boolean = false,
        id: String = java.util.UUID.randomUUID().toString(),
    ) {
        _navigationControlShowCompass = showCompass
        _navigationControlShowZoom = showZoom
        _navigationControlVisualizePitch = visualizePitch
        coroutineScope?.launch {
            bridge?.execute(
                com.maptiler.maptilersdk.commands.misc.AddNavigationControl(
                    showCompass,
                    showZoom,
                    visualizePitch,
                    position,
                    id,
                ),
            )
        }
    }

    /**
     * Adds the MapTiler terrain control to the map.
     *
     * @param position The position of the control.
     * @param id The identifier for the control.
     */
    fun addTerrainControl(
        position: MTMapCorner = MTMapCorner.TOP_RIGHT,
        id: String = java.util.UUID.randomUUID().toString(),
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                com.maptiler.maptilersdk.commands.misc.AddTerrainControl(position, id),
            )
        }
    }

    /**
     * Removes a control by its identifier.
     *
     * @param id The identifier of the control.
     */
    fun removeControl(id: String) {
        coroutineScope?.launch {
            bridge?.execute(
                com.maptiler.maptilersdk.commands.misc.RemoveControl(id),
            )
        }
    }

    /**
     * Checks if a control is on the map.
     *
     * @param id The identifier of the control.
     * @return true if the control is present, false otherwise.
     */
    suspend fun hasControl(id: String): Boolean {
        val returnTypeValue = bridge?.execute(com.maptiler.maptilersdk.commands.misc.HasControl(id))
        return when (returnTypeValue) {
            is com.maptiler.maptilersdk.bridge.MTBridgeReturnType.BoolValue -> returnTypeValue.value
            is com.maptiler.maptilersdk.bridge.MTBridgeReturnType.DoubleValue -> returnTypeValue.value != 0.0
            is com.maptiler.maptilersdk.bridge.MTBridgeReturnType.StringValue -> {
                val normalized = returnTypeValue.value.trim('"').trim().lowercase()
                when (normalized) {
                    "true" -> true
                    "false" -> false
                    else -> normalized.toDoubleOrNull()?.let { it != 0.0 } ?: false
                }
            }
            else -> false
        }
    }

    /**
     * Show or hide padding
     */
    fun showPadding(show: Boolean) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.ShowPadding(show))
        }
    }

    /**
     * Show or hide overdraw inspector
     */
    fun showOverdrawInpector(show: Boolean) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.ShowOverdrawInspector(show))
        }
    }

    /**
     * Show or hide collision boxes
     */
    fun showCollisionBoxes(show: Boolean) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.ShowCollisionBoxes(show))
        }
    }

    /**
     * Converts a GPX XML payload to a GeoJSON FeatureCollection string using the SDK converter.
     *
     * This does not mutate the map and can be used to prepare data for a `GeoJSON` source.
     *
     * @param gpxXml The GPX file contents as a string.
     * @return The GeoJSON FeatureCollection as a compact JSON string, or null on failure.
     */
    suspend fun gpxToGeoJSON(gpxXml: String): String? {
        val br = bridge ?: return null
        val result = br.execute(GpxToGeoJSON(gpxXml))
        return when (result) {
            is MTBridgeReturnType.StringValue -> result.value.trim('"')
            else -> null
        }
    }

    /**
     * Converts a KML XML payload to a GeoJSON FeatureCollection string using the SDK converter.
     *
     * This does not mutate the map and can be used to prepare data for a `GeoJSON` source.
     *
     * @param kmlXml The KML file contents as a string.
     * @return The GeoJSON FeatureCollection as a compact JSON string, or null on failure.
     */
    suspend fun kmlToGeoJSON(kmlXml: String): String? {
        val br = bridge ?: return null
        val result = br.execute(KmlToGeoJSON(kmlXml))
        return when (result) {
            is MTBridgeReturnType.StringValue -> result.value.trim('"')
            else -> null
        }
    }

    // ANNOTATIONS

    internal fun setCoordinatesToMarker(marker: MTMarker) {
        coroutineScope?.launch {
            bridge?.execute(
                SetCoordinatesToMarker(marker),
            )
        }
    }

    internal fun setCoordinatesToTextPopup(popup: MTTextPopup) {
        coroutineScope?.launch {
            bridge?.execute(
                SetCoordinatesToTextPopup(popup),
            )
        }
    }

    internal fun setAnchorToTextPopup(
        popup: MTTextPopup,
        anchor: MTAnchor?,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetAnchorToTextPopup(popup, anchor),
            )
        }
    }

    internal fun setOffsetToTextPopup(
        popup: MTTextPopup,
        offset: Double?,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetOffsetToTextPopup(popup, offset),
            )
        }
    }

    internal fun setMaxWidthToTextPopup(popup: MTTextPopup) {
        coroutineScope?.launch {
            bridge?.execute(
                SetMaxWidthToTextPopup(popup),
            )
        }
    }

    internal fun setSubpixelPositioningToTextPopup(
        popup: MTTextPopup,
        subpixelPositioning: Boolean,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetSubpixelPositioningToTextPopup(popup, subpixelPositioning),
            )
        }
    }

    internal fun setCloseButtonToTextPopup(
        popup: MTTextPopup,
        closeButton: Boolean,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetCloseButtonToTextPopup(popup, closeButton),
            )
        }
    }

    internal fun setCloseOnClickToTextPopup(
        popup: MTTextPopup,
        closeOnClick: Boolean,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetCloseOnClickToTextPopup(popup, closeOnClick),
            )
        }
    }

    internal fun setCloseOnMoveToTextPopup(
        popup: MTTextPopup,
        closeOnMove: Boolean,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetCloseOnMoveToTextPopup(popup, closeOnMove),
            )
        }
    }

    internal fun setFocusAfterOpenToTextPopup(
        popup: MTTextPopup,
        focusAfterOpen: Boolean,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetFocusAfterOpenToTextPopup(popup, focusAfterOpen),
            )
        }
    }

    internal fun setTextToTextPopup(
        popup: MTTextPopup,
        text: String,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetTextToTextPopup(popup, text),
            )
        }
    }

    internal fun trackTextPopupPointer(popup: MTTextPopup) {
        coroutineScope?.launch {
            bridge?.execute(
                TrackTextPopupPointer(popup),
            )
        }
    }

    internal fun openTextPopup(popup: MTTextPopup) {
        popup.setOpenState(true)

        coroutineScope?.launch {
            bridge?.execute(
                OpenTextPopup(popup),
            )
        }
    }

    internal fun closeTextPopup(popup: MTTextPopup) {
        coroutineScope?.launch {
            bridge?.execute(
                CloseTextPopup(popup),
            )
        }

        popup.setOpenState(false)
    }

    internal fun removeTextPopup(popup: MTTextPopup) {
        coroutineScope?.launch {
            bridge?.execute(
                RemoveTextPopup(popup),
            )
        }

        popup.setOpenState(false)
    }

    internal fun setDraggableToMarker(
        marker: MTMarker,
        draggable: Boolean,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetMarkerDraggable(marker, draggable),
            )
        }
    }

    internal fun setOffsetToMarker(
        marker: MTMarker,
        offset: Double,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetMarkerOffset(marker, offset),
            )
        }
    }

    internal fun setRotationToMarker(
        marker: MTMarker,
        rotation: Double,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetMarkerRotation(marker, rotation),
            )
        }
    }

    internal fun setRotationAlignmentToMarker(
        marker: MTMarker,
        rotationAlignment: MTRotationAlignment,
    ) {
        coroutineScope?.launch {
            bridge?.execute(
                SetMarkerRotationAlignment(marker, rotationAlignment),
            )
        }
    }

    internal fun toggleMarkerPopup(marker: MTMarker) {
        coroutineScope?.launch {
            bridge?.execute(
                ToggleMarkerPopup(marker),
            )
            marker.popup?.refreshIsOpen()
        }
    }

    internal fun removeMarker(marker: MTMarker) {
        coroutineScope?.launch {
            bridge?.execute(
                RemoveMarker(marker),
            )
        }
    }

    // EVENTS

    /**
     * Map error handler.
     *
     * @param message Error message.
     * @param status HTTP status of the failed request, 0 if not applicable.
     * @param url URL of the failed request, empty if not applicable.
     */
    override fun onError(
        message: String,
        status: Int,
        url: String,
    ) {
        MTLogger.log("Map error: $message", MTLogType.ERROR)

        val host = runCatching { URL(url).host }.getOrNull().orEmpty()
        if ((status == 401 || status == 403) && host.startsWith("api.maptiler.")) {
            MTLogger.log(INVALID_API_KEY_MESSAGE, MTLogType.CRITICAL_ERROR)
            coroutineScope?.launch(Dispatchers.Main) { onInvalidAPIKey?.invoke() }
        }

        if (isResourceLoadFailure(message, url)) {
            logMissingOfflinePackHintIfNeeded()
        }
    }

    /**
     * WebGL Context error handler
     */
    override fun onWebGLContextLost() {
        MTLogger.log("Context lost, consider calling reload on MTMapViewController", MTLogType.CRITICAL_ERROR)
    }

    override fun onEvent(
        event: MTEvent,
        data: MTData?,
    ) {
        eventProcessor.registerEvent(event, data)
    }

    override fun onModuleEvent(
        moduleId: String,
        event: String,
        data: String,
    ) {
        modules[moduleId]?.onMessageReceived(event, data.takeIf { it.isNotBlank() })
    }

    override fun onPromiseResult(
        requestId: String,
        result: String?,
        error: String?,
    ) {
        webViewExecutor?.onPromiseResult(requestId, result, error)
    }

    // ZOOMABLE

    /**
     * Increases the map's zoom level by 1.
     */
    override fun zoomIn() = zoomableWorker.zoomIn()

    /**
     * Decreases the map's zoom level by 1.
     */
    override fun zoomOut() = zoomableWorker.zoomOut()

    /**
     * Returns the map's current zoom level.
     */
    override suspend fun getZoom(): Double = zoomableWorker.getZoom()

    /**
     * Returns the map's maximum zoom level.
     */
    override suspend fun getMaxZoom(): Double = zoomableWorker.getMaxZoom()

    /**
     * Returns the map's minimum zoom level.
     */
    override suspend fun getMinZoom(): Double = zoomableWorker.getMinZoom()

    /**
     * Zooms the map to the specified zoom level, with an optional animation.
     *
     * @param zoom The zoom level to transition to.
     * @param options Options object describing the destination and animation of the transition.
     */
    override fun zoomTo(
        zoom: Double,
        options: MTAnimationOptions?,
    ) = zoomableWorker.zoomTo(zoom, options)

    /**
     * Sets the map's zoom level.
     *
     * @param zoom The zoom level to set (0-20).
     */
    override fun setZoom(zoom: Double) = zoomableWorker.setZoom(zoom)

    /**
     * Sets the map's maximum zoom.
     * @param maxZoom Desired zoom.
     */
    override fun setMaxZoom(maxZoom: Double) = zoomableWorker.setMaxZoom(maxZoom)

    /**
     * Sets the map's minimum zoom.
     * @param minZoom Desired zoom.
     */
    override fun setMinZoom(minZoom: Double) = zoomableWorker.setMinZoom(minZoom)

    // NAVIGABLE

    /**
     * Pans the map by the specified offset.
     *
     * @param offset Offset to pan by.
     */
    override fun panBy(offset: MTPoint) = navigableWorker.panBy(offset)

    /**
     * Pans the map to the specified location with an animated transition.
     *
     * @param coordinates Coordinates to pan to.
     * @param options Animation options. Set [MTAnimationOptions.experimentalPreload] to preload tiles along the path.
     */
    override fun panTo(
        coordinates: LngLat,
        options: MTAnimationOptions?,
    ) = navigableWorker.panTo(coordinates, options)

    /**
     * Stops any animated transition underway.
     */
    override fun stop() = navigableWorker.stop()

    /**
     * Resets bearing to 0 degrees.
     *
     * @param options Animation options.
     */
    override fun resetNorth(options: MTAnimationOptions?) = navigableWorker.resetNorth(options)

    /**
     * Resets bearing to 0 and pitch to default.
     *
     * @param options Animation options.
     */
    override fun resetNorthPitch(options: MTAnimationOptions?) = navigableWorker.resetNorthPitch(options)

    /**
     * Snaps the map so that north is up (bearing 0), animating the transition.
     *
     * @param options Animation options.
     */
    override fun snapToNorth(options: MTAnimationOptions?) = navigableWorker.snapToNorth(options)

    /**
     * Returns an array of GeoJSON Feature objects representing visible features at a given point.
     *
     * @param point The point at which to query for features.
     * @param layers Optional list of layer IDs to filter the query.
     * @param filter Optional filter to apply to the query (MapLibre filter expression as JSON string).
     * @return A JSON string representing the array of features.
     */
    suspend fun queryRenderedFeatures(
        point: MTPoint,
        layers: List<String>? = null,
        filter: String? = null,
    ): String? {
        val br = bridge ?: return null
        val returnTypeValue = br.execute(com.maptiler.maptilersdk.commands.style.QueryRenderedFeatures(point, layers, filter))

        return when (returnTypeValue) {
            is com.maptiler.maptilersdk.bridge.MTBridgeReturnType.StringValue ->
                returnTypeValue.value.trim('"').replace("\\\"", "\"")
            else -> null
        }
    }

    /**
     * Returns an array of GeoJSON Feature objects representing visible features within a bounding box.
     *
     * @param bbox The bounding box within which to query for features.
     * @param layers Optional list of layer IDs to filter the query.
     * @param filter Optional filter to apply to the query (MapLibre filter expression as JSON string).
     * @return A JSON string representing the array of features.
     */
    suspend fun queryRenderedFeatures(
        bbox: com.maptiler.maptilersdk.offline.MTBoundingBox,
        layers: List<String>? = null,
        filter: String? = null,
    ): String? {
        val br = bridge ?: return null
        val returnTypeValue = br.execute(com.maptiler.maptilersdk.commands.style.QueryRenderedFeatures(bbox, layers, filter))

        return when (returnTypeValue) {
            is com.maptiler.maptilersdk.bridge.MTBridgeReturnType.StringValue ->
                returnTypeValue.value.trim('"').replace("\\\"", "\"")
            else -> null
        }
    }

    /**
     * Returns an array of GeoJSON Feature objects representing features in a source.
     *
     * @param sourceId The ID of the source to query.
     * @param sourceLayer Optional source layer to filter the query.
     * @param filter Optional filter to apply to the query (MapLibre filter expression as JSON string).
     * @return A JSON string representing the array of features.
     */
    suspend fun querySourceFeatures(
        sourceId: String,
        sourceLayer: String? = null,
        filter: String? = null,
    ): String? {
        val br = bridge ?: return null
        val returnTypeValue = br.execute(com.maptiler.maptilersdk.commands.style.QuerySourceFeatures(sourceId, sourceLayer, filter))

        return when (returnTypeValue) {
            is com.maptiler.maptilersdk.bridge.MTBridgeReturnType.StringValue ->
                returnTypeValue.value.trim('"').replace("\\\"", "\"")
            else -> null
        }
    }

    /**
     * Returns the terrain elevation at the given coordinates.
     *
     * @param coordinates The coordinates to query.
     * @return The elevation at the given coordinates in meters, or null if terrain is not enabled or data is missing.
     */
    suspend fun queryTerrainElevation(coordinates: com.maptiler.maptilersdk.map.LngLat): Double? {
        val br = bridge ?: return null
        val returnTypeValue = br.execute(com.maptiler.maptilersdk.commands.style.QueryTerrainElevation(coordinates))

        return when (returnTypeValue) {
            is com.maptiler.maptilersdk.bridge.MTBridgeReturnType.DoubleValue -> returnTypeValue.value
            else -> null
        }
    }

    /**
     * Changes any combination of center, zoom, bearing, and pitch, animating the transition along a curve that evokes flight.
     *
     * @param cameraOptions Options for controlling the desired location, zoom, bearing, and pitch of the camera.
     * @param flyToOptions Options describing the destination and animation of the transition.
     */
    override fun flyTo(
        cameraOptions: MTCameraOptions,
        flyToOptions: MTFlyToOptions?,
    ) {
        // The JS flyTo skips the animation entirely when a preload is requested without
        // useExperimentalTilePreloading, so drop the preload request in that case.
        if (flyToOptions?.experimentalPreload != null && options?.useExperimentalTilePreloading != true) {
            MTLogger.log(
                "flyTo: experimentalPreload ignored. Set MTMapOptions.useExperimentalTilePreloading to true.",
                MTLogType.WARNING,
            )
            val options =
                MTFlyToOptions(
                    flyToOptions.curve,
                    flyToOptions.minZoom,
                    flyToOptions.speed,
                    flyToOptions.screenSpeed,
                    flyToOptions.maxDuration,
                )
            navigableWorker.flyTo(cameraOptions, options)
            return
        }

        navigableWorker.flyTo(cameraOptions, flyToOptions)
    }

    /**
     * Changes any combination of center, zoom, bearing, and pitch, without an animated transition
     *
     * @param cameraOptions Options for controlling the desired location, zoom, bearing, and pitch of the camera.
     */
    override fun jumpTo(cameraOptions: MTCameraOptions) = navigableWorker.jumpTo(cameraOptions)

    /**
     * Changes any combination of center, zoom, bearing and pitch with an animated transition between old and new values.
     *
     * @param cameraOptions Options for controlling the desired location, zoom, bearing, and pitch of the camera.
     * @param options Animation options. Set [MTAnimationOptions.experimentalPreload] to preload tiles along the path.
     */
    override fun easeTo(
        cameraOptions: MTCameraOptions,
        options: MTAnimationOptions?,
    ) = navigableWorker.easeTo(cameraOptions, options)

    /**
     * Rotates the map to a given bearing, with an animated transition.
     *
     * @param bearing The desired bearing in degrees.
     * @param options Animation options.
     */
    override fun rotateTo(
        bearing: Double,
        options: MTAnimationOptions?,
    ) = navigableWorker.rotateTo(bearing, options)

    /**
     * Pans, rotates and zooms the map to to fit the box made by points p0 and p1 once the map is rotated to the specified bearing.
     * To zoom without rotating, pass in the current map bearing.
     *
     * @param p0 First point on screen, in pixel coordinates.
     * @param p1 Second point on screen, in pixel coordinates.
     * @param bearing Desired map bearing at end of animation, in degrees.
     * @param options Optional animation and padding configuration.
     */
    override fun fitScreenCoordinates(
        p0: MTPoint,
        p1: MTPoint,
        bearing: Double,
        options: MTFitBoundsOptions?,
    ) = navigableWorker.fitScreenCoordinates(p0, p1, bearing, options)

    /**
     * Fits the viewport so that the supplied bounds are fully visible, applying optional padding or animation overrides.
     *
     * @param bounds Geographical box that must be visible when the transition finishes.
     * @param options Optional animation and padding configuration that fine-tunes the fitting behaviour.
     */
    override fun fitBounds(
        bounds: MTBounds,
        options: MTFitBoundsOptions?,
    ) = navigableWorker.fitBounds(bounds, options)

    /**
     * Calculates the camera options required to fit the given bounds.
     *
     * @param bounds The bounds to fit.
     * @param options Optional configuration to determine padding, offset, bearing, and pitch.
     * @return The calculated camera options, or null if the map size is zero.
     */
    override suspend fun cameraForBounds(
        bounds: MTBounds,
        options: MTFitBoundsOptions?,
    ): MTCameraOptions? = navigableWorker.cameraForBounds(bounds, options)

    /**
     * Calculates the camera options required to view the map from one position looking at another.
     *
     * @param from The position of the camera.
     * @param altitudeFrom The altitude of the camera in meters.
     * @param to The position of the target to look at.
     * @param altitudeTo The altitude of the target in meters.
     * @return The calculated camera options.
     */
    override suspend fun calculateCameraOptionsFromTo(
        from: LngLat,
        altitudeFrom: Double,
        to: LngLat,
        altitudeTo: Double,
    ): MTCameraOptions? = navigableWorker.calculateCameraOptionsFromTo(from, altitudeFrom, to, altitudeTo)

    /**
     * Calculates the camera options from a camera position, altitude, bearing, pitch, and roll.
     *
     * @param lngLat The position of the camera.
     * @param altitude The altitude of the camera in meters.
     * @param bearing The bearing of the camera.
     * @param pitch The pitch of the camera.
     * @param roll The roll of the camera.
     * @return The calculated camera options.
     */
    override suspend fun calculateCameraOptionsFromCameraLngLatAltRotation(
        lngLat: LngLat,
        altitude: Double,
        bearing: Double,
        pitch: Double,
        roll: Double,
    ): MTCameraOptions? = navigableWorker.calculateCameraOptionsFromCameraLngLatAltRotation(lngLat, altitude, bearing, pitch, roll)

    /**
     * Returns the geographical bounds currently visible within the viewport.
     */
    override suspend fun getBounds(): MTBounds = navigableWorker.getBounds()

    /**
     * Initiates an animated fit to the coarse bounds derived from the device's public IP address.
     */
    override fun fitToIpBounds() = navigableWorker.fitToIpBounds()

    /**
     * Centers the map on the coarse location inferred from the device's public IP address.
     */
    override fun centerOnIpPoint() = navigableWorker.centerOnIpPoint()

    /**
     * Returns the map's current bearing.
     */
    override suspend fun getBearing(): Double = navigableWorker.getBearing()

    /**
     * Sets bearing of the map.
     *
     * @param bearing The bearing of the map, measured in degrees counter-clockwise from north.
     */
    override fun setBearing(bearing: Double) = navigableWorker.setBearing(bearing)

    /**
     * Returns the map's current roll.
     */
    override suspend fun getRoll(): Double = navigableWorker.getRoll()

    /**
     * Sets the map's roll angle.
     *
     * @param roll Desired roll.
     */
    override fun setRoll(roll: Double) = navigableWorker.setRoll(roll)

    /**
     * Returns the map's current pitch.
     */
    override suspend fun getPitch(): Double = navigableWorker.getPitch()

    /**
     * Returns the map's maximum pitch.
     */
    override suspend fun getMaxPitch(): Double = navigableWorker.getMaxPitch()

    /**
     * Returns the map's minimum pitch.
     */
    override suspend fun getMinPitch(): Double = navigableWorker.getMinPitch()

    /**
     * Sets the map's pitch in degrees (0-85).
     */
    override fun setPitch(pitch: Double) = navigableWorker.setPitch(pitch)

    /**
     * Sets the map's maximum pitch limit in degrees (0-85).
     */
    override fun setMaxPitch(maxPitch: Double) = navigableWorker.setMaxPitch(maxPitch)

    /**
     * Sets the map's minimum pitch limit in degrees (0-85).
     */
    override fun setMinPitch(minPitch: Double) = navigableWorker.setMinPitch(minPitch)

    /**
     * Sets the map's vertical field of view in degrees (defaults to 36.87 degrees).
     */
    override fun setVerticalFieldOfView(verticalFieldOfView: Double) = navigableWorker.setVerticalFieldOfView(verticalFieldOfView)

    /**
     * Returns the map's vertical field of view in degrees.
     */
    override suspend fun getVerticalFieldOfView(): Double = navigableWorker.getVerticalFieldOfView()

    /**
     * Returns the map's current center.
     */
    override suspend fun getCenter(): LngLat = navigableWorker.getCenter()

    /**
     * Returns whether the map's center is clamped to the ground.
     */
    override suspend fun getCenterClampedToGround(): Boolean = navigableWorker.getCenterClampedToGround()

    /**
     * Returns whether the map is set to render multiple world copies.
     */
    override suspend fun getRenderWorldCopies(): Boolean = navigableWorker.getRenderWorldCopies()

    /**
     * Returns whether all currently requested tiles are loaded.
     */
    override suspend fun areTilesLoaded(): Boolean = navigableWorker.areTilesLoaded()

    /**
     * Returns true when no ongoing operations remain and all sources/tiles are loaded.
     */
    override suspend fun loaded(): Boolean = navigableWorker.loaded()

    /**
     * Returns the pixel ratio currently used to render the map.
     */
    override suspend fun getPixelRatio(): Double = navigableWorker.getPixelRatio()

    /**
     * Returns the elevation of the map's center point in meters above sea level.
     */
    override suspend fun getCenterElevation(): Double = navigableWorker.getCenterElevation()

    /**
     * Returns the elevation of the location currently targeted by the camera, in meters above sea level.
     */
    override suspend fun getCameraTargetElevation(): Double = navigableWorker.getCameraTargetElevation()

    /**
     * Returns a hash of the current camera state.
     */
    override suspend fun getCameraHash(): String = navigableWorker.getCameraHash()

    /**
     * Returns the geographical constraints currently applied to the map, if any.
     */
    override suspend fun getMaxBounds(): MTBounds? = navigableWorker.getMaxBounds()

    /**
     * Returns the current map projection type. Defaults to [MTProjectionType.MERCATOR] if unavailable.
     */
    suspend fun getProjection(): MTProjectionType = style?.getProjection() ?: MTProjectionType.MERCATOR

    /**
     * Returns true if the current projection is globe; otherwise false.
     */
    suspend fun isGlobeProjection(): Boolean = style?.isGlobeProjection() ?: false

    /**
     * Returns true once the style and its resources are fully loaded.
     * Use before manipulating layers/sources programmatically.
     */
    suspend fun isStyleLoaded(): Boolean = style?.isStyleLoaded() ?: false

    /**
     * Returns true if 3D terrain visualization is enabled.
     */
    suspend fun hasTerrain(): Boolean = style?.hasTerrain() ?: false

    /**
     * Resolves when the map is fully loaded, including style and tiles.
     * Resolves immediately if the map has already reached this state.
     */
    suspend fun onLoadAsync() {
        bridge?.execute(MapOnLoadAsync())
    }

    /**
     * Resolves when the map is ready to accept style modifications.
     * Resolves immediately if the map has already reached this state.
     */
    suspend fun onReadyAsync() {
        bridge?.execute(MapOnReadyAsync())
    }

    /**
     * Resolves when the map is fully loaded, including style, tiles, and 3D terrain.
     * Resolves immediately if the map has already reached this state.
     */
    suspend fun onLoadWithTerrainAsync() {
        bridge?.execute(MapOnLoadWithTerrainAsync())
    }

    /**
     * Registers a sprite resource that can be referenced from style layers.
     *
     * @param identifier Unique identifier for the sprite.
     * @param url Fully qualified URL to the sprite image.
     */
    fun addSprite(
        identifier: String,
        url: URL,
    ) {
        style?.addSprite(identifier, url)
    }

    /**
     * Removes a previously added sprite by id. Use to detach a sprite and free related resources.
     *
     * @param id The ID of the sprite.
     */
    fun removeSprite(id: String) {
        style?.removeSprite(id)
    }

    /**
     * Project coordinates to point on the container.
     */
    override suspend fun project(coordinates: LngLat): com.maptiler.maptilersdk.map.types.MTPoint = navigableWorker.project(coordinates)

    /**
     * Unproject a point on the container to geographical coordinates.
     */
    override suspend fun unproject(point: com.maptiler.maptilersdk.map.types.MTPoint): LngLat = navigableWorker.unproject(point)

    /**
     * Sets the geographical center of the map.
     *
     * @param center Geographical center of the map.
     */
    override fun setCenter(center: LngLat) = navigableWorker.setCenter(center)

    /**
     * Constrains map interactions to the provided bounds, or removes the constraint when null is supplied.
     *
     * @param bounds Bounding box limiting map navigation. Use null to clear existing constraints.
     */
    override fun setMaxBounds(bounds: MTBounds?) = navigableWorker.setMaxBounds(bounds)

    /**
     * Sets the center clamped to the ground.
     *
     * If true, the elevation of the center point will automatically be set to the
     * terrain elevation (or zero if terrain is not enabled). If false, the elevation
     * of the center point will default to sea level and will not automatically update.
     *
     * @param isCenterClampedToGround Boolean indicating whether center is clamped to the ground.
     */
    override fun setIsCenterClampedToGround(isCenterClampedToGround: Boolean) =
        navigableWorker.setIsCenterClampedToGround(isCenterClampedToGround)

    /**
     * Overrides the pixel ratio used to render the map.
     *
     * @param pixelRatio Desired pixel ratio. Values above `1.0` improve sharpness, values below trade detail for performance.
     */
    override fun setPixelRatio(pixelRatio: Double) = navigableWorker.setPixelRatio(pixelRatio)

    /**
     * Sets the elevation of the map's center point, in meters above sea level.
     *
     * @param elevation Desired elevation.
     */
    override fun setCenterElevation(elevation: Double) = navigableWorker.setCenterElevation(elevation)

    /**
     * Returns true while any camera movement is active.
     */
    override suspend fun isMoving(): Boolean = navigableWorker.isMoving()

    /**
     * Returns true while the map is rotating.
     */
    override suspend fun isRotating(): Boolean = navigableWorker.isRotating()

    /**
     * Returns true while the map is zooming.
     */
    override suspend fun isZooming(): Boolean = navigableWorker.isZooming()

    /**
     * Returns the current viewport padding as {top, right, bottom, left}.
     * Use to retrieve padding applied for camera transitions and UI layout.
     *
     * @return The current viewport padding.
     */
    override suspend fun getPadding(): MTPaddingOptions = navigableWorker.getPadding()

    /**
     * Sets the padding in pixels around the viewport.
     *
     * @param padding Custom options to use.
     */
    override fun setPadding(padding: MTPaddingOptions) = navigableWorker.setPadding(padding)

    /**
     * Returns a new LngLat object whose longitude is wrapped to the range (-180, 180).
     *
     * @param lngLat LngLat object to wrap.
     * @return A new LngLat object with the wrapped longitude.
     */
    override suspend fun wrap(lngLat: LngLat): LngLat = navigableWorker.wrap(lngLat)

    override suspend fun lngLatToArray(lngLat: LngLat): DoubleArray = navigableWorker.lngLatToArray(lngLat)

    override suspend fun lngLatToString(lngLat: LngLat): String = navigableWorker.lngLatToString(lngLat)

    override suspend fun pointAdd(
        point1: com.maptiler.maptilersdk.map.types.MTPoint,
        point2: com.maptiler.maptilersdk.map.types.MTPoint,
    ): com.maptiler.maptilersdk.map.types.MTPoint = navigableWorker.pointAdd(point1, point2)

    override suspend fun pointSub(
        point1: com.maptiler.maptilersdk.map.types.MTPoint,
        point2: com.maptiler.maptilersdk.map.types.MTPoint,
    ): com.maptiler.maptilersdk.map.types.MTPoint = navigableWorker.pointSub(point1, point2)

    override suspend fun pointDiv(
        point: com.maptiler.maptilersdk.map.types.MTPoint,
        scalar: Double,
    ): com.maptiler.maptilersdk.map.types.MTPoint = navigableWorker.pointDiv(point, scalar)

    override suspend fun pointDivByPoint(
        point1: com.maptiler.maptilersdk.map.types.MTPoint,
        point2: com.maptiler.maptilersdk.map.types.MTPoint,
    ): com.maptiler.maptilersdk.map.types.MTPoint = navigableWorker.pointDivByPoint(point1, point2)

    override suspend fun pointAngle(point: MTPoint): Double = navigableWorker.pointAngle(point)

    override suspend fun pointAngleTo(
        point1: MTPoint,
        point2: MTPoint,
    ): Double = navigableWorker.pointAngleTo(point1, point2)

    override suspend fun pointAngleWith(
        point1: MTPoint,
        point2: MTPoint,
    ): Double = navigableWorker.pointAngleWith(point1, point2)

    override suspend fun pointAngleWithSep(
        point: MTPoint,
        x: Double,
        y: Double,
    ): Double = navigableWorker.pointAngleWithSep(point, x, y)

    override suspend fun pointDist(
        point1: MTPoint,
        point2: MTPoint,
    ): Double = navigableWorker.pointDist(point1, point2)

    override suspend fun pointDistSqr(
        point1: MTPoint,
        point2: MTPoint,
    ): Double = navigableWorker.pointDistSqr(point1, point2)

    override suspend fun pointEquals(
        point1: MTPoint,
        point2: MTPoint,
    ): Boolean = navigableWorker.pointEquals(point1, point2)

    /**
     * Calculate magnitude of the point vector.
     *
     * @param point The point.
     * @return Magnitude of the point vector.
     */
    override suspend fun pointMag(point: MTPoint): Double = navigableWorker.pointMag(point)

    /**
     * Calculate perpendicular point.
     *
     * @param point The point.
     * @return Perpendicular point.
     */
    override suspend fun pointPerp(point: MTPoint): MTPoint = navigableWorker.pointPerp(point)

    /**
     * Calculate unit vector of this point.
     *
     * @param point The point.
     * @return A new MTPoint with the unit vector coordinates.
     */
    override suspend fun pointUnit(point: MTPoint): MTPoint = navigableWorker.pointUnit(point)

    /**
     * Multiply this point by a 4x1 transformation matrix.
     *
     * @param point The point to multiply.
     * @param matrix The transformation matrix (4 elements).
     * @return A new MTPoint with the multiplied coordinates.
     */
    override suspend fun pointMatMult(
        point: MTPoint,
        matrix: List<Double>,
    ): MTPoint = navigableWorker.pointMatMult(point, matrix)

    /**
     * Multiply this point by a scalar.
     *
     * @param point The point.
     * @param scalar The number to multiply by.
     * @return A new MTPoint with the multiplied coordinates.
     */
    override suspend fun pointMult(
        point: MTPoint,
        scalar: Double,
    ): MTPoint = navigableWorker.pointMult(point, scalar)

    /**
     * Multiply this point by another point.
     *
     * @param point1 The first point.
     * @param point2 The second point to multiply the first by.
     * @return A new MTPoint with the multiplied coordinates.
     */
    override suspend fun pointMultByPoint(
        point1: MTPoint,
        point2: MTPoint,
    ): MTPoint = navigableWorker.pointMultByPoint(point1, point2)

    /**
     * Rotate this point around the 0, 0 origin by an angle.
     *
     * @param point The point to rotate.
     * @param angle The angle to rotate by, in radians.
     * @return A new MTPoint with the rotated coordinates.
     */
    override suspend fun pointRotate(
        point: MTPoint,
        angle: Double,
    ): MTPoint = navigableWorker.pointRotate(point, angle)

    /**
     * Rotate this point around a pivot point by an angle.
     *
     * @param point The point to rotate.
     * @param angle The angle to rotate by, in radians.
     * @param pivot The pivot point to rotate around.
     * @return A new MTPoint with the rotated coordinates.
     */
    override suspend fun pointRotateAround(
        point: MTPoint,
        angle: Double,
        pivot: MTPoint,
    ): MTPoint = navigableWorker.pointRotateAround(point, angle, pivot)

    /**
     * Round point coordinates.
     *
     * @param point The point to round.
     * @return A new MTPoint with the rounded coordinates.
     */
    override suspend fun pointRound(point: MTPoint): MTPoint = navigableWorker.pointRound(point)

    /**
     * Enables cooperative gestures.
     * With cooperativeGestures on, panning needs two fingers.
     */
    fun enableCooperativeGestures() {
        coroutineScope?.launch {
            bridge?.execute(CooperativeGesturesEnable())
        }
    }

    /**
     * Disables cooperative gestures.
     */
    fun disableCooperativeGestures() {
        coroutineScope?.launch {
            bridge?.execute(CooperativeGesturesDisable())
        }
    }

    /**
     * Returns true if cooperative gestures are enabled.
     */
    suspend fun isCooperativeGesturesEnabled(): Boolean {
        val br = bridge ?: return false
        val result = br.execute(IsCooperativeGesturesEnabled())
        return (result as? com.maptiler.maptilersdk.bridge.MTBridgeReturnType.BoolValue)?.value ?: false
    }

    /**
     * Gets the maximum number of images (raster tiles, sprites, icons) to load in parallel.
     */
    suspend fun getMaxParallelImageRequests(): Int? {
        val br = bridge ?: return null
        val result = br.execute(com.maptiler.maptilersdk.commands.misc.GetMaxParallelImageRequests())
        return (result as? MTBridgeReturnType.DoubleValue)?.value?.toInt()
    }

    /**
     * Sets the maximum number of images (raster tiles, sprites, icons) to load in parallel.
     *
     * @param numRequests The maximum number of parallel image requests.
     */
    fun setMaxParallelImageRequests(numRequests: Int) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.SetMaxParallelImageRequests(numRequests))
        }
    }

    /**
     * Gets the map's RTL text plugin status.
     */
    suspend fun getRTLTextPluginStatus(): MTRTLTextPluginStatus {
        val br = bridge ?: return MTRTLTextPluginStatus.UNAVAILABLE
        val result = br.execute(com.maptiler.maptilersdk.commands.misc.GetRTLTextPluginStatus())
        val statusString = (result as? MTBridgeReturnType.StringValue)?.value ?: return MTRTLTextPluginStatus.UNAVAILABLE
        return MTRTLTextPluginStatus.from(statusString)
    }

    /**
     * Sets the map's RTL text plugin.
     * Necessary for supporting the right-to-left text direction found in languages like Arabic and Hebrew.
     *
     * @param pluginUrl URL pointing to the Mapbox RTL text plugin source.
     * @param deferred If true, the plugin will not be loaded immediately but deferred until needed.
     */
    fun setRTLTextPlugin(
        pluginUrl: String,
        deferred: Boolean = false,
    ) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.SetRTLTextPlugin(pluginUrl, deferred))
        }
    }

    /**
     * Sets the request transform rules.
     *
     * @param rules List of transform rules or null to clear them.
     */
    fun setTransformRequest(rules: List<com.maptiler.maptilersdk.map.options.MTRequestTransformRule>?) {
        coroutineScope?.launch {
            bridge?.execute(com.maptiler.maptilersdk.commands.misc.SetTransformRequest(rules))
        }
    }

    override fun onEventTriggered(
        processor: EventProcessor,
        event: MTEvent,
        data: MTData?,
    ) {
        MTLogger.log("MTEvent triggered: $event", MTLogType.EVENT)

        if (event == MTEvent.ON_READY) {
            isMapReady = true
            coroutineScope?.launch(Dispatchers.Main) { webViewExecutor?.onMapReady() }
        }

        // Skip dispatch work when there are no observers and the event isn't required for internal processing.
        val hasObservers = (delegate != null) || contentDelegates.isNotEmpty()
        val needsInternal = (event == MTEvent.ON_READY) || (event == MTEvent.ON_IDLE)
        if (!hasObservers && !needsInternal) return

        // Ensure all UI callbacks happen on the main thread.
        coroutineScope?.launch(Dispatchers.Main) {
            if (event == MTEvent.ON_MARKER_CLICK && data?.id != null) {
                val marker = style?.findMarker(data.id!!)
                marker?.onClick?.invoke(marker)
            }

            delegate?.onEventTriggered(event, data)

            if (contentDelegates.isNotEmpty()) {
                // Iterate a snapshot so a delegate can unregister itself from onEvent.
                contentDelegates.toList().forEach { it.onEvent(event, data) }
            }

            if (event == MTEvent.ON_READY) {
                modules.values.forEach { it.onMapReady() }
                delegate?.onMapViewInitialized()
            }

            if (event == MTEvent.ON_IDLE && style != null) {
                style?.processLayersQueueIfNeeded()
            }
        }
    }

    /**
     * Registers a content delegate that observes map events without replacing the primary [delegate].
     */
    fun addContentDelegate(delegate: MTMapViewContentDelegate) {
        contentDelegates.add(delegate)
    }

    /**
     * Unregisters a previously registered content delegate.
     */
    fun removeContentDelegate(delegate: MTMapViewContentDelegate) {
        contentDelegates.remove(delegate)
    }

    internal fun updateMapContainerLayout(
        originX: Int,
        originY: Int,
        width: Int,
        height: Int,
    ) {
        mapContainerOriginXPx = originX
        mapContainerOriginYPx = originY
        mapContainerWidthPx = width
        mapContainerHeightPx = height
    }

    internal companion object {
        const val INVALID_API_KEY_MESSAGE =
            "Map Init Failed - API key is invalid or not authorized! Check MTConfig.apiKey."

        /**
         * Logs failures of map commands launched on the scope bound by a map view,
         * so that a failed command neither crashes the app nor cancels the other map work.
         */
        val commandExceptionHandler =
            CoroutineExceptionHandler { _, error ->
                MTLogger.log("Map command failed: ${error::class.simpleName}: ${error.message}", MTLogType.ERROR)
            }

        /**
         * Whether a map error comes from a failed network request (style, tiles, sprites, glyphs)
         * rather than from map logic, such as removing a layer that does not exist.
         */
        internal fun isResourceLoadFailure(
            message: String,
            url: String,
        ): Boolean = url.isNotEmpty() || message.contains("Failed to fetch", ignoreCase = true)
    }
}
