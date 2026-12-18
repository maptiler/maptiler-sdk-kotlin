/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.annotations

import android.graphics.Color
import com.maptiler.maptilersdk.annotations.MTMarker
import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTCommand
import com.maptiler.maptilersdk.helpers.ImageHelper
import com.maptiler.maptilersdk.helpers.JsonConfig
import com.maptiler.maptilersdk.helpers.toHexString
import com.maptiler.maptilersdk.helpers.toJSStringLiteral

/**
 * @param sharedIconVar Name of a variable holding an already loaded `Image` whose `src` is reused as the
 * marker element. Used by [AddMarkers] so a single icon is encoded only once for the whole batch.
 */
internal data class AddMarker(
    val marker: MTMarker,
    val sharedIconVar: String? = null,
) : MTCommand {
    override val isPrimitiveReturnType: Boolean = false

    override fun toJS(): String {
        val color =
            if (marker.color != null) {
                marker.color!!.toHexString()
            } else {
                Color.BLUE.toHexString()
            }

        val draggable =
            if (marker.draggable != null) {
                marker.draggable!!
            } else {
                false
            }

        val anchor = marker.anchor.value
        val pitchAlignment = marker.pitchAlignment.value
        val rotation = marker.rotation
        val scale = marker.scale
        val rotationAlignment = marker.rotationAlignment.value
        val offset = marker.offset
        val opacity = marker.opacity
        val opacityWhenCovered = marker.opacityWhenCovered
        val subpixelPositioning = marker.subpixelPositioning

        var iconInit = ""
        var iconData = ""
        val popupAttachment =
            if (marker.popup != null) {
                val popup = marker.popup!!

                val offset =
                    if (popup.offset != null) {
                        popup.offset
                    } else {
                        0.0
                    }

                val closeButton = popup.closeButton?.let { ", closeButton: $it" } ?: ""
                val closeOnClick = popup.closeOnClick?.let { ", closeOnClick: $it" } ?: ""
                val closeOnMove = popup.closeOnMove?.let { ", closeOnMove: $it" } ?: ""
                val focusAfterOpen = popup.focusAfterOpen?.let { ", focusAfterOpen: $it" } ?: ""

                val textJson = popup.text.toJSStringLiteral()
                val maxWidth = popup.maxWidth?.let { JsonConfig.json.encodeToString("${it}px") }
                val setMaxWidth =
                    if (maxWidth != null) {
                        ".setMaxWidth($maxWidth)\n                "
                    } else {
                        ""
                    }

                """
                const ${popup.identifier} = new maptilersdk.Popup({ offset: $offset$closeButton$closeOnClick$closeOnMove$focusAfterOpen });

                // Attach open/close event forwarding for marker's popup
                const handle${popup.identifier}Event = (eventName) => () => {
                    const lngLat = ${popup.identifier}.getLngLat();
                    const data = {
                        id: ${popup.identifier.toJSStringLiteral()},
                        lngLat: {
                            lng: lngLat.lng,
                            lat: lngLat.lat
                        }
                    };
                    Android.onEvent(eventName, JSON.stringify(data));
                };

                ${popup.identifier}.on('open', handle${popup.identifier}Event('popup.open'));
                ${popup.identifier}.on('close', handle${popup.identifier}Event('popup.close'));

                ${popup.identifier}
                $setMaxWidth.setText($textJson)
                """
            } else {
                ""
            }

        val popupString =
            if (marker.popup != null) {
                "${marker.identifier}.setPopup(${marker.popup!!.identifier})"
            } else {
                ""
            }

        if (sharedIconVar != null) {
            iconInit = """
            var icon${marker.identifier} = document.createElement('img');
            icon${marker.identifier}.src = $sharedIconVar.src;
        """

            iconData = "element: icon${marker.identifier}"
        } else if (marker.icon != null) {
            val encoded = ImageHelper.encodeImageWithMime(marker.icon!!)
            iconInit = """
            var icon${marker.identifier} = new Image();
            icon${marker.identifier}.src = 'data:${encoded.mimeType};base64,${encoded.base64}';
        """

            iconData = "element: icon${marker.identifier}"
        }

        val markerOptions =
            buildString {
                append("color: '$color'")
                append(",\n                scale: $scale")
                append(",\n                draggable: $draggable")
                append(",\n                anchor: '$anchor'")
                append(",\n                pitchAlignment: '$pitchAlignment'")
                append(",\n                rotation: $rotation")
                append(",\n                rotationAlignment: '$rotationAlignment'")
                append(",\n                offset: $offset")
                append(",\n                opacity: $opacity")
                append(",\n                opacityWhenCovered: $opacityWhenCovered")
                append(",\n                subpixelPositioning: $subpixelPositioning")
                if (iconData.isNotBlank()) {
                    append(",\n                $iconData")
                }
            }

        return """
            $popupAttachment
            
            $iconInit
            
            const ${marker.identifier} = new maptilersdk.Marker({
                $markerOptions
            });
            
            $popupString

            ${marker.identifier}
            .setLngLat([${marker.coordinates.lng}, ${marker.coordinates.lat}])
            .addTo(${MTBridge.MAP_OBJECT});

            const handle${marker.identifier}DragEvent = (eventName) => (event) => {
                const lngLat = ${marker.identifier}.getLngLat();
                const point = event && event.point ? { x: event.point.x, y: event.point.y } : null;
                const data = {
                    id: ${marker.identifier.toJSStringLiteral()},
                    lngLat: {
                        lng: lngLat.lng,
                        lat: lngLat.lat
                    },
                    point
                };

                Android.onEvent(eventName, JSON.stringify(data));
            };

            ${marker.identifier}.on('drag', handle${marker.identifier}DragEvent('marker.drag'));
            ${marker.identifier}.on('dragend', handle${marker.identifier}DragEvent('marker.dragend'));
            ${marker.identifier}.on('dragstart', handle${marker.identifier}DragEvent('marker.dragstart'));

            ${marker.identifier}.getElement().addEventListener('click', (event) => {
                const lngLat = ${marker.identifier}.getLngLat();
                const data = {
                    id: ${marker.identifier.toJSStringLiteral()},
                    lngLat: {
                        lng: lngLat.lng,
                        lat: lngLat.lat
                    }
                };
                Android.onEvent('marker.click', JSON.stringify(data));
            });
            """
    }
}
