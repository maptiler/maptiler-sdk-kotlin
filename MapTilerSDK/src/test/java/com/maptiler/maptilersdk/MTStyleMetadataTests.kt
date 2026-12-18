/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk

import com.maptiler.maptilersdk.commands.style.GetDescriptionForReferenceStyle
import com.maptiler.maptilersdk.commands.style.GetDescriptionForStyleVariant
import com.maptiler.maptilersdk.commands.style.GetExpandedStyleURLForReferenceStyle
import com.maptiler.maptilersdk.commands.style.GetExpandedStyleURLForStyleVariant
import com.maptiler.maptilersdk.commands.style.GetFullNameForReferenceStyle
import com.maptiler.maptilersdk.commands.style.GetFullNameForStyleVariant
import com.maptiler.maptilersdk.commands.style.GetIdForReferenceStyle
import com.maptiler.maptilersdk.commands.style.GetIdForStyleVariant
import com.maptiler.maptilersdk.commands.style.GetImageURLForReferenceStyle
import com.maptiler.maptilersdk.commands.style.GetImageURLForStyleVariant
import com.maptiler.maptilersdk.commands.style.GetNameForReferenceStyle
import com.maptiler.maptilersdk.commands.style.GetNameForStyleVariant
import com.maptiler.maptilersdk.commands.style.GetTypeForReferenceStyle
import com.maptiler.maptilersdk.commands.style.GetTypeForStyleVariant
import com.maptiler.maptilersdk.map.style.MTMapReferenceStyle
import com.maptiler.maptilersdk.map.style.MTMapStyleVariant
import org.junit.Assert.assertEquals
import org.junit.Test

class MTStyleMetadataTests {
    @Test
    fun `test reference style commands`() {
        val style = MTMapReferenceStyle.STREETS
        val refName = style.getName()

        val idCommand = GetIdForReferenceStyle(style)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getId();", idCommand.toJS())

        val nameCommand = GetNameForReferenceStyle(style)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getName();", nameCommand.toJS())

        val descriptionCommand = GetDescriptionForReferenceStyle(style)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getDescription();", descriptionCommand.toJS())

        val fullNameCommand = GetFullNameForReferenceStyle(style)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getFullName();", fullNameCommand.toJS())

        val imageURLCommand = GetImageURLForReferenceStyle(style)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getImageURL();", imageURLCommand.toJS())

        val expandedStyleURLCommand = GetExpandedStyleURLForReferenceStyle(style)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getExpandedStyleURL();", expandedStyleURLCommand.toJS())

        val typeCommand = GetTypeForReferenceStyle(style)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getType();", typeCommand.toJS())
    }

    @Test
    fun `test style variant commands`() {
        val style = MTMapReferenceStyle.STREETS
        val variant = MTMapStyleVariant.DARK
        val variantName = variant.value

        val idCommand = GetIdForStyleVariant(style, variant)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getVariant(\"dark\").getId();", idCommand.toJS())

        val nameCommand = GetNameForStyleVariant(style, variant)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getVariant(\"dark\").getName();", nameCommand.toJS())

        val descriptionCommand = GetDescriptionForStyleVariant(style, variant)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getVariant(\"dark\").getDescription();", descriptionCommand.toJS())

        val fullNameCommand = GetFullNameForStyleVariant(style, variant)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getVariant(\"dark\").getFullName();", fullNameCommand.toJS())

        val imageURLCommand = GetImageURLForStyleVariant(style, variant)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getVariant(\"dark\").getImageURL();", imageURLCommand.toJS())

        val expandedStyleURLCommand = GetExpandedStyleURLForStyleVariant(style, variant)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getVariant(\"dark\").getExpandedStyleURL();", expandedStyleURLCommand.toJS())

        val typeCommand = GetTypeForStyleVariant(style, variant)
        assertEquals("maptilersdk.MapStyle[\"STREETS\"].getVariant(\"dark\").getType();", typeCommand.toJS())
    }

    @Test
    fun `test reference style native getters`() {
        val style = MTMapReferenceStyle.STREETS

        val defaultVariant = style.getDefaultVariant()
        assertEquals(MTMapStyleVariant.DEFAULT_VARIANT, defaultVariant)

        val hasDark = style.hasVariant(MTMapStyleVariant.DARK)
        assertEquals(true, hasDark)

        val darkVariant = style.getVariant(MTMapStyleVariant.DARK)
        assertEquals(MTMapStyleVariant.DARK, darkVariant)

        val shinyVariant = style.getVariant(MTMapStyleVariant.SHINY)
        assertEquals(null, shinyVariant)
    }
}
