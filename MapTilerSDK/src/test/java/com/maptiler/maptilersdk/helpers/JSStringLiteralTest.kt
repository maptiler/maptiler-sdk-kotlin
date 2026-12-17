/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.helpers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class JSStringLiteralTest {
    @Test
    fun `plain string is wrapped in double quotes`() {
        assertEquals("\"layer-1\"", "layer-1".toJSStringLiteral())
    }

    @Test
    fun `empty string becomes empty literal`() {
        assertEquals("\"\"", "".toJSStringLiteral())
    }

    @Test
    fun `single quote is passed through`() {
        assertEquals("\"it's\"", "it's".toJSStringLiteral())
    }

    @Test
    fun `double quote is escaped`() {
        assertEquals("\"say \\\"hi\\\"\"", "say \"hi\"".toJSStringLiteral())
    }

    @Test
    fun `backslash is escaped`() {
        assertEquals("\"a\\\\b\"", "a\\b".toJSStringLiteral())
    }

    @Test
    fun `newline, carriage return and tab use short escapes`() {
        assertEquals("\"a\\nb\\rc\\td\"", "a\nb\rc\td".toJSStringLiteral())
    }

    @Test
    fun `backspace and form feed use short escapes`() {
        assertEquals("\"\\b\\f\"", "\b\u000C".toJSStringLiteral())
    }

    @Test
    fun `other control characters use unicode escapes`() {
        assertEquals("\"\\u0000\\u001f\\u007f\"", "\u0000\u001F\u007F".toJSStringLiteral())
    }

    @Test
    fun `line and paragraph separators are escaped`() {
        assertEquals("\"a\\u2028b\\u2029c\"", "a b c".toJSStringLiteral())
    }

    @Test
    fun `slash, non-ASCII and emoji are passed through`() {
        assertEquals("\"https://x.y/ž 😀\"", "https://x.y/ž 😀".toJSStringLiteral())
    }

    @Test
    fun `lone surrogates are escaped`() {
        assertEquals("\"\\ud83d-\\ude00\"", "\uD83D-\uDE00".toJSStringLiteral())
    }

    @Test
    fun `injection payload stays a single literal`() {
        val payload = "'); alert(1); (\""
        assertEquals("\"'); alert(1); (\\\"\"", payload.toJSStringLiteral())
    }

    @Test
    fun `valid JS identifiers are accepted`() {
        requireJSIdentifier("mark0123abcd")
        requireJSIdentifier("_popup")
        requireJSIdentifier("\$popup1")
    }

    @Test
    fun `invalid JS identifiers are rejected`() {
        listOf("", "1abc", "my-marker", "a b", "a;alert(1)", "a'b").forEach { identifier ->
            assertThrows(IllegalArgumentException::class.java) { requireJSIdentifier(identifier) }
        }
    }
}
