/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.map.types

enum class MTRTLTextPluginStatus(
    val value: String,
) {
    UNAVAILABLE("unavailable"),
    DEFERRED("deferred"),
    LOADING("loading"),
    LOADED("loaded"),
    ERROR("error"),
    ;

    companion object {
        fun from(value: String): MTRTLTextPluginStatus = entries.find { it.value == value } ?: UNAVAILABLE
    }
}
