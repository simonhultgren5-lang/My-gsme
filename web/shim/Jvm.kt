package com.example.data.repository

internal object System { fun nanoTime(): Long = (kotlin.js.Date.now() * 1e6).toLong() }

/** Only "%.1f" is used by the shared code. */
internal fun String.Companion.format(@Suppress("UNUSED_PARAMETER") f: String, v: Any?): String =
    (kotlin.math.round((v as Number).toDouble() * 10) / 10).toString()
