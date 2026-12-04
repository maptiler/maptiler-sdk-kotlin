/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map.gestures

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTBridgeReturnType.BoolValue
import com.maptiler.maptilersdk.bridge.MTBridgeReturnType.DoubleValue
import com.maptiler.maptilersdk.bridge.MTBridgeReturnType.StringValue
import com.maptiler.maptilersdk.commands.gestures.IsDragPanActive
import com.maptiler.maptilersdk.commands.gestures.IsDragPanEnabled
import com.maptiler.maptilersdk.commands.gestures.IsPinchRotateAndZoomActive
import com.maptiler.maptilersdk.commands.gestures.IsPinchRotateAndZoomEnabled
import com.maptiler.maptilersdk.events.EventProcessor
import com.maptiler.maptilersdk.map.MTMapViewController
import com.maptiler.maptilersdk.map.options.MTDragPanOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class MTGestureService(
    val scope: CoroutineScope,
) {
    private val enabledGestures: MutableMap<MTGestureType, MTGesture> = mutableMapOf()

    private lateinit var bridge: MTBridge
    private lateinit var eventProcessor: EventProcessor
    private lateinit var mapViewController: MTMapViewController

    companion object {
        internal fun create(
            scope: CoroutineScope,
            bridge: MTBridge,
            eventProcessor: EventProcessor,
            mapViewController: MTMapViewController,
        ): MTGestureService =
            MTGestureService(scope).apply {
                this.bridge = bridge
                this.eventProcessor = eventProcessor
                this.mapViewController = mapViewController

                enabledGestures[MTGestureType.DOUBLE_TAP_ZOOM_IN] =
                    MTGestureFactory.makeGesture(MTGestureType.DOUBLE_TAP_ZOOM_IN, bridge)
                enabledGestures[MTGestureType.DRAG_PAN] =
                    MTGestureFactory.makeGesture(MTGestureType.DRAG_PAN, bridge)
                enabledGestures[MTGestureType.TWO_FINGERS_DRAG_PITCH] =
                    MTGestureFactory.makeGesture(MTGestureType.TWO_FINGERS_DRAG_PITCH, bridge)
                enabledGestures[MTGestureType.PINCH_ROTATE_AND_ZOOM] =
                    MTGestureFactory.makeGesture(MTGestureType.PINCH_ROTATE_AND_ZOOM, bridge)
            }
    }

    fun disableGesture(type: MTGestureType) {
        enabledGestures[type]?.let { gesture ->

            scope.launch {
                gesture.disable()
            }

            enabledGestures.remove(type)
        }
    }

    fun enableDoubleTapZoomInGesture() {
        val gesture = MTGestureFactory.makeGesture(MTGestureType.DOUBLE_TAP_ZOOM_IN, bridge)
        enabledGestures[MTGestureType.DOUBLE_TAP_ZOOM_IN] = gesture

        scope.launch {
            (gesture as? MTPinchRotateAndZoomGesture)?.enable()
        }
    }

    fun enableDragPanGesture(options: MTDragPanOptions? = null) {
        val gesture = MTGestureFactory.makeGesture(MTGestureType.DRAG_PAN, bridge)
        enabledGestures[MTGestureType.DRAG_PAN] = gesture

        scope.launch {
            (gesture as? MTDragPanGesture)?.let {
                if (options != null) it.enable(options) else it.enable()
            }
        }
    }

    fun enablePinchRotateAndZoomGesture() {
        val gesture = MTGestureFactory.makeGesture(MTGestureType.PINCH_ROTATE_AND_ZOOM, bridge)
        enabledGestures[MTGestureType.PINCH_ROTATE_AND_ZOOM] = gesture

        scope.launch {
            (gesture as? MTPinchRotateAndZoomGesture)?.enable()
        }
    }

    fun enableTwoFingerDragPitchGesture() {
        val gesture = MTGestureFactory.makeGesture(MTGestureType.TWO_FINGERS_DRAG_PITCH, bridge)
        enabledGestures[MTGestureType.TWO_FINGERS_DRAG_PITCH] = gesture

        scope.launch {
            (gesture as? MTTwoFingersDragPitchGesture)?.enable()
        }
    }

    /**
     * Sets the double tap sensitivity level (i.e. required time between taps).
     *
     * Default: 0.4
     */
    fun setDoubleTapSensitivity(sensitivity: Double) {
        eventProcessor.setDoubleTapSensitivity(sensitivity)
    }

    suspend fun isDragPanActive(): Boolean {
        val returnTypeValue = bridge.execute(IsDragPanActive())

        return when (returnTypeValue) {
            is BoolValue -> returnTypeValue.value
            is DoubleValue -> returnTypeValue.value != 0.0
            is StringValue -> {
                val normalized = returnTypeValue.value.trim().lowercase()
                when (normalized) {
                    "true" -> true
                    "false" -> false
                    else -> normalized.toDoubleOrNull()?.let { it != 0.0 } ?: false
                }
            }
            else -> false
        }
    }

    suspend fun isDragPanEnabled(): Boolean {
        val returnTypeValue = bridge.execute(IsDragPanEnabled())

        return when (returnTypeValue) {
            is BoolValue -> returnTypeValue.value
            is DoubleValue -> returnTypeValue.value != 0.0
            is StringValue -> {
                val normalized = returnTypeValue.value.trim().lowercase()
                when (normalized) {
                    "true" -> true
                    "false" -> false
                    else -> normalized.toDoubleOrNull()?.let { it != 0.0 } ?: false
                }
            }
            else -> false
        }
    }

    suspend fun isPinchRotateAndZoomActive(): Boolean {
        val returnTypeValue = bridge.execute(IsPinchRotateAndZoomActive())

        return when (returnTypeValue) {
            is BoolValue -> returnTypeValue.value
            is DoubleValue -> returnTypeValue.value != 0.0
            is StringValue -> {
                val normalized = returnTypeValue.value.trim().lowercase()
                when (normalized) {
                    "true" -> true
                    "false" -> false
                    else -> normalized.toDoubleOrNull()?.let { it != 0.0 } ?: false
                }
            }
            else -> false
        }
    }

    suspend fun isPinchRotateAndZoomEnabled(): Boolean {
        val returnTypeValue = bridge.execute(IsPinchRotateAndZoomEnabled())

        return when (returnTypeValue) {
            is BoolValue -> returnTypeValue.value
            is DoubleValue -> returnTypeValue.value != 0.0
            is StringValue -> {
                val normalized = returnTypeValue.value.trim().lowercase()
                when (normalized) {
                    "true" -> true
                    "false" -> false
                    else -> normalized.toDoubleOrNull()?.let { it != 0.0 } ?: false
                }
            }
            else -> false
        }
    }
}
