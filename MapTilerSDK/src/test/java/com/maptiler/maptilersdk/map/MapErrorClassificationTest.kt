/*
 * Copyright (c) 2026, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapErrorClassificationTest {
    @Test
    fun requestErrorWithUrl_IsResourceLoadFailure() {
        assertTrue(
            MTMapViewController.isResourceLoadFailure(
                "Not Found",
                "https://api.maptiler.com/maps/streets-v4/style.json",
            ),
        )
    }

    @Test
    fun fetchFailureWithoutUrl_IsResourceLoadFailure() {
        assertTrue(MTMapViewController.isResourceLoadFailure("Failed to fetch", ""))
    }

    @Test
    fun mapLogicError_IsNotResourceLoadFailure() {
        assertFalse(
            MTMapViewController.isResourceLoadFailure("Cannot remove non-existing layer \"Halo Layer\".", ""),
        )
    }
}
