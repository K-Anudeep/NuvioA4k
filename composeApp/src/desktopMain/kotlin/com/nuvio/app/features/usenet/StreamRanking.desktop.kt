package com.nuvio.app.features.usenet

internal actual fun isValidRankingPattern(value: String): Boolean =
    runCatching { Regex(value, RegexOption.IGNORE_CASE) }.isSuccess
