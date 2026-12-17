/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.annotations

import com.maptiler.maptilersdk.bridge.MTBridge
import com.maptiler.maptilersdk.bridge.MTBridgeReturnType
import com.maptiler.maptilersdk.commands.annotations.GetTextPopupAnchor
import com.maptiler.maptilersdk.commands.annotations.GetTextPopupLngLat
import com.maptiler.maptilersdk.commands.annotations.IsTextPopupOpen
import com.maptiler.maptilersdk.helpers.JsonConfig
import com.maptiler.maptilersdk.helpers.requireJSIdentifier
import com.maptiler.maptilersdk.map.LngLat
import com.maptiler.maptilersdk.map.MTMapViewController
import java.util.UUID

/**
 * Text popup that can be added to the map.
 *
 * @param identifier Unique identifier of the popup. It must start with a letter,
 * `_` or `$` and contain only letters, digits, `_` or `$`. Defaults to a generated identifier.
 * @throws IllegalArgumentException if [identifier] does not follow these rules.
 */
class MTTextPopup(
    override val identifier: String = "mark${UUID.randomUUID().toString().replace("-", "")}",
    private var _coordinates: LngLat,
) : MTAnnotation {
    init {
        requireJSIdentifier(identifier)
    }

    /**
     * Position of the popup on the map.
     */
    override val coordinates: LngLat
        get() = _coordinates

    /**
     * Text content of the popup.
     */
    var text: String = ""

    /**
     * Anchor used to align the popup relative to its coordinates.
     */
    var anchor: MTAnchor? = null

    /**
     * The pixel distance from the popup's coordinates.
     */
    var offset: Double? = 0.0

    /**
     * Max width of the popup container in pixels.
     */
    var maxWidth: Int? = null

    /**
     * Enables subpixel positioning for the popup.
     */
    var subpixelPositioning: Boolean? = null

    /**
     * Boolean indicating whether the popup has a close button.
     */
    var closeButton: Boolean? = null

    /**
     * Boolean indicating whether the popup closes when the map is clicked.
     */
    var closeOnClick: Boolean? = null

    /**
     * Boolean indicating whether the popup closes when the map is moved.
     */
    var closeOnMove: Boolean? = null

    /**
     * Boolean indicating whether to focus the popup when it is opened.
     */
    var focusAfterOpen: Boolean? = null

    /**
     * Boolean indicating whether the popup is currently displayed on the map.
     */
    var isOpen: Boolean = false
        private set

    private var boundBridge: MTBridge? = null

    constructor(
        coordinates: LngLat,
        text: String,
    ) : this(identifier = "mark${UUID.randomUUID().toString().replace("-", "")}", _coordinates = coordinates) {
        this.text = text
    }

    constructor(
        coordinates: LngLat,
        text: String,
        offset: Double,
    ) : this(identifier = "mark${UUID.randomUUID().toString().replace("-", "")}", _coordinates = coordinates) {
        this.text = text
        this.offset = offset
    }

    constructor(
        coordinates: LngLat,
        text: String,
        offset: Double,
        maxWidth: Int?,
    ) : this(identifier = "mark${UUID.randomUUID().toString().replace("-", "")}", _coordinates = coordinates) {
        this.text = text
        this.offset = offset
        this.maxWidth = maxWidth
    }

    /**
     * Sets coordinates for the popup.
     *
     * @param coordinates Position of the popup.
     */
    override fun setCoordinates(
        coordinates: LngLat,
        mapViewController: MTMapViewController,
    ) {
        this._coordinates = coordinates
        subpixelPositioning = null

        mapViewController.setCoordinatesToTextPopup(this)
    }

    /**
     * Sets the geographical location of the popup.
     *
     * @param lngLat Position of the popup.
     */
    fun setLngLat(
        lngLat: LngLat,
        mapViewController: MTMapViewController,
    ) = setCoordinates(lngLat, mapViewController)

    /**
     * Sets the max width for the popup and updates it on the map.
     */
    fun setMaxWidth(
        maxWidth: Int,
        mapViewController: MTMapViewController,
    ) {
        this.maxWidth = maxWidth

        mapViewController.setMaxWidthToTextPopup(this)
    }

    /**
     * Sets the popup anchor and updates it on the map.
     */
    fun setAnchor(
        anchor: MTAnchor?,
        mapViewController: MTMapViewController,
    ) {
        this.anchor = anchor

        mapViewController.setAnchorToTextPopup(this, anchor)
    }

    /**
     * Sets the popup's pixel offset from its anchor.
     */
    fun setOffset(
        offset: Double?,
        mapViewController: MTMapViewController,
    ) {
        this.offset = offset

        mapViewController.setOffsetToTextPopup(this, offset)
    }

    /**
     * Sets the popup text content and updates it on the map.
     */
    fun setText(
        text: String,
        mapViewController: MTMapViewController,
    ) {
        this.text = text

        mapViewController.setTextToTextPopup(this, text)
    }

    /**
     * Enables or disables subpixel positioning on the popup.
     */
    fun setSubpixelPositioning(
        subpixelPositioning: Boolean,
        mapViewController: MTMapViewController,
    ) {
        this.subpixelPositioning = subpixelPositioning

        mapViewController.setSubpixelPositioningToTextPopup(this, subpixelPositioning)
    }

    /**
     * Shows or hides the close button on the popup.
     */
    fun setCloseButton(
        closeButton: Boolean,
        mapViewController: MTMapViewController,
    ) {
        this.closeButton = closeButton

        mapViewController.setCloseButtonToTextPopup(this, closeButton)
    }

    /**
     * Enables or disables closing the popup when the map is clicked.
     */
    fun setCloseOnClick(
        closeOnClick: Boolean,
        mapViewController: MTMapViewController,
    ) {
        this.closeOnClick = closeOnClick

        mapViewController.setCloseOnClickToTextPopup(this, closeOnClick)
    }

    /**
     * Enables or disables closing the popup when the map is moved.
     */
    fun setCloseOnMove(
        closeOnMove: Boolean,
        mapViewController: MTMapViewController,
    ) {
        this.closeOnMove = closeOnMove

        mapViewController.setCloseOnMoveToTextPopup(this, closeOnMove)
    }

    /**
     * Enables or disables focusing the popup when it is opened.
     */
    fun setFocusAfterOpen(
        focusAfterOpen: Boolean,
        mapViewController: MTMapViewController,
    ) {
        this.focusAfterOpen = focusAfterOpen

        mapViewController.setFocusAfterOpenToTextPopup(this, focusAfterOpen)
    }

    /**
     * Tracks the popup anchor to the pointer position.
     */
    fun trackPointer(mapViewController: MTMapViewController) {
        mapViewController.trackTextPopupPointer(this)
    }

    /**
     * Opens the popup on the map.
     */
    fun open(mapViewController: MTMapViewController) {
        mapViewController.openTextPopup(this)
    }

    /**
     * Closes the popup on the map.
     */
    fun close(mapViewController: MTMapViewController) {
        mapViewController.closeTextPopup(this)
    }

    /**
     * Removes the popup from the map.
     */
    fun remove(mapViewController: MTMapViewController) {
        mapViewController.removeTextPopup(this)
    }

    /**
     * Returns the current coordinates of the popup.
     */
    suspend fun getLngLat(): LngLat {
        val bridge = boundBridge ?: return coordinates

        val returnTypeValue = bridge.execute(GetTextPopupLngLat(this))
        val parsed =
            when (returnTypeValue) {
                is MTBridgeReturnType.StringValue ->
                    runCatching { JsonConfig.json.decodeFromString<LngLat>(returnTypeValue.value) }.getOrNull()
                is MTBridgeReturnType.StringDoubleDict ->
                    returnTypeValue.value["lng"]?.let { lng ->
                        returnTypeValue.value["lat"]?.let { lat -> LngLat(lng, lat) }
                    }
                else -> null
            } ?: coordinates

        _coordinates = parsed
        return parsed
    }

    /**
     * Refreshes the open state of the popup from the map.
     */
    suspend fun refreshIsOpen(): Boolean {
        val bridge = boundBridge ?: return isOpen

        val returnTypeValue = bridge.execute(IsTextPopupOpen(this))
        val parsed = parseBooleanValue(returnTypeValue, isOpen)

        isOpen = parsed
        return parsed
    }

    /**
     * Returns the anchor alignment of the popup.
     */
    suspend fun getAnchor(): MTAnchor? {
        val bridge = boundBridge ?: return anchor

        val returnTypeValue = bridge.execute(GetTextPopupAnchor(this))
        val parsed = parseAnchor(returnTypeValue) ?: anchor

        anchor = parsed
        return parsed
    }

    internal fun bindBridge(bridge: MTBridge) {
        boundBridge = bridge
    }

    internal fun setOpenState(isOpen: Boolean) {
        this.isOpen = isOpen
    }

    private fun parseAnchor(returnTypeValue: MTBridgeReturnType?): MTAnchor? {
        if (returnTypeValue !is MTBridgeReturnType.StringValue) {
            return null
        }

        val normalized = returnTypeValue.value.trim('"').trim().lowercase()

        return MTAnchor.values().firstOrNull { it.value == normalized }
    }

    private fun parseBooleanValue(
        returnTypeValue: MTBridgeReturnType?,
        defaultValue: Boolean,
    ): Boolean =
        when (returnTypeValue) {
            is MTBridgeReturnType.BoolValue -> returnTypeValue.value
            is MTBridgeReturnType.DoubleValue -> returnTypeValue.value != 0.0
            is MTBridgeReturnType.StringValue -> {
                val normalized = returnTypeValue.value.trim('"').trim().lowercase()
                when (normalized) {
                    "true" -> true
                    "false" -> false
                    else -> normalized.toDoubleOrNull()?.let { it != 0.0 } ?: defaultValue
                }
            }
            else -> defaultValue
        }
}
