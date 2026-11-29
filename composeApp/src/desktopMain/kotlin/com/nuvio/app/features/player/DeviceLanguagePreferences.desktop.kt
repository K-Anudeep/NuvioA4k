package com.nuvio.app.features.player

import java.util.Locale

internal actual object DeviceLanguagePreferences {
    actual fun preferredLanguageCodes(): List<String> {
        val locale = Locale.getDefault()
        val lang = locale.language.takeIf { it.isNotBlank() } ?: return listOf("en")
        val country = locale.country.takeIf { it.isNotBlank() }
        return if (country != null) {
            listOf("$lang-$country", lang)
        } else {
            listOf(lang)
        }
    }
}
