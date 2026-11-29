package com.nuvio.app.features.trakt

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object TraktAuthStorage {
    private val store = DesktopKeyValueStore.forNamespace("trakt_auth")
    private const val keyPrefix = "trakt_auth_profile_"

    actual fun loadPayload(profileId: Int): String? =
        store.getString("$keyPrefix$profileId")

    actual fun savePayload(profileId: Int, payload: String) {
        store.putString("$keyPrefix$profileId", payload)
    }

    actual fun removeProfile(profileId: Int) {
        store.remove("$keyPrefix$profileId")
    }
}
