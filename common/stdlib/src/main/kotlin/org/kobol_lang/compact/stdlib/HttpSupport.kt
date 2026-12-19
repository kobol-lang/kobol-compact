package org.kobol_lang.compact.stdlib

internal const val DEFAULT_HTTP_TIMEOUT_MS = 30_000

/** Parse `Name: value` lines. Blank lines and lines without a colon are ignored. */
internal fun parseHeaders(headers: String?): List<Pair<String, String>> =
    headers?.lines().orEmpty().mapNotNull { line ->
        val colon = line.indexOf(':')
        if (colon <= 0) null
        else line.substring(0, colon).trim() to line.substring(colon + 1).trim()
    }.filter { it.first.isNotEmpty() }

internal fun timeoutMs(timeoutSecs: Long): Int =
    if (timeoutSecs > 0) (timeoutSecs * 1_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    else DEFAULT_HTTP_TIMEOUT_MS
