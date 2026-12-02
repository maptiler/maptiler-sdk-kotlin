/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.misc

import org.junit.Assert.assertEquals
import org.junit.Test

class RemoveTest {
    @Test
    fun toJs_returnsCorrectString() {
        val command = Remove()
        assertEquals("map.remove();", command.toJS())
    }
}
