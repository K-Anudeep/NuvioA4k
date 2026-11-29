package com.nuvio.app.core.poster

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal actual object CustomPosterUrlStorage {
    private const val PATTERN_KEY = "custom_poster_url_pattern"
    private const val ENABLED_SCREENS_KEY = "custom_poster_enabled_screens"
    private val store = DesktopKeyValueStore.forNamespace("custom_poster_url")

    actual fun loadPattern(): String? =
        store.getString(ProfileScopedKey.of(PATTERN_KEY))

    actual fun savePattern(pattern: String?) {
        val key = ProfileScopedKey.of(PATTERN_KEY)
        if (pattern.isNullOrBlank()) {
            store.remove(key)
        } else {
            store.putString(key, pattern.trim())
        }
    }

    actual fun loadEnabledScreens(): Set<String>? {
        val raw = store.getString(ProfileScopedKey.of(ENABLED_SCREENS_KEY)) ?: return null
        return runCatching { Json.decodeFromString<List<String>>(raw).toSet() }.getOrNull()
    }

    actual fun saveEnabledScreens(keys: Set<String>?) {
        val key = ProfileScopedKey.of(ENABLED_SCREENS_KEY)
        if (keys == null) {
            store.remove(key)
        } else {
            store.putString(key, Json.encodeToString(keys.toList()))
        }
    }
}
