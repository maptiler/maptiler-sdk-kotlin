/*
 * Copyright (c) 2025, MapTiler
 * All rights reserved.
 * SPDX-License-Identifier: BSD 3-Clause
 */

package com.maptiler.maptilersdk.helpers

import com.maptiler.maptilersdk.bridge.JSString

private val jsIdentifierRegex = Regex("^[A-Za-z_$][A-Za-z0-9_$]*$")

/**
 * Encodes the string as a double-quoted string literal that is safe to embed in a bridge command.
 */
internal fun String.toJSStringLiteral(): JSString {
    val builder = StringBuilder(length + 2)
    builder.append('"')
    var index = 0
    while (index < length) {
        val char = this[index]
        when {
            char == '"' -> builder.append("\\\"")
            char == '\\' -> builder.append("\\\\")
            char == '\n' -> builder.append("\\n")
            char == '\r' -> builder.append("\\r")
            char == '\t' -> builder.append("\\t")
            char == '\b' -> builder.append("\\b")
            char == '\u000C' -> builder.append("\\f")
            char < ' ' || char == '\u007F' || char == ' ' || char == ' ' ->
                builder.appendUnicodeEscape(char)
            char.isHighSurrogate() && index + 1 < length && this[index + 1].isLowSurrogate() -> {
                builder.append(char).append(this[index + 1])
                index++
            }
            char.isSurrogate() -> builder.appendUnicodeEscape(char)
            else -> builder.append(char)
        }
        index++
    }
    builder.append('"')
    return builder.toString()
}

private fun StringBuilder.appendUnicodeEscape(char: Char) {
    append("\\u")
    append(char.code.toString(16).padStart(4, '0'))
}

/**
 * Throws [IllegalArgumentException] if [identifier] cannot be used as a variable name in a bridge command.
 */
internal fun requireJSIdentifier(identifier: String) {
    require(jsIdentifierRegex.matches(identifier)) {
        "Invalid identifier '$identifier': must start with a letter, '_' or '$' and contain only letters, digits, " +
            "'_' or '$'."
    }
}
