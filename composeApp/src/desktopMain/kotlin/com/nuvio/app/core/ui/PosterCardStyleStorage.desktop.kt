package com.nuvio.app.core.ui

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object PosterCardStyleStorage {
    private const val PAYLOAD_KEY = "poster_card_style_payload"
    private val store = DesktopKeyValueStore.forNamespace("poster_card_style")

    actual fun loadPayload(): String? =
        store.getString(ProfileScopedKey.of(PAYLOAD_KEY))

    actual fun savePayload(payload: String) {
        store.putString(ProfileScopedKey.of(PAYLOAD_KEY), payload)
    }
}
