/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.commands.misc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GetMaxParallelImageRequestsTest {
    @Test
    fun `getMaxParallelImageRequests emits expected invocation`() {
        val command = GetMaxParallelImageRequests()

        assertEquals("maptilersdk.getMaxParallelImageRequests();", command.toJS())
        assertTrue(command.isPrimitiveReturnType)
    }
}
