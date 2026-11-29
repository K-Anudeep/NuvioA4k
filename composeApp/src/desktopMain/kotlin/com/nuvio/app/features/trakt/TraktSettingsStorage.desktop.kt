package com.nuvio.app.features.trakt

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object TraktSettingsStorage {
    private val store = DesktopKeyValueStore.forNamespace("trakt_settings")
    private const val payloadKey = "trakt_settings_payload"
    private const val pendingWatchProgressSourcePrefix = "trakt_pending_watch_progress_source_"

    actual fun loadPayload(): String? = store.getString(ProfileScopedKey.of(payloadKey))

    actual fun savePayload(payload: String) {
        store.putString(ProfileScopedKey.of(payloadKey), payload)
    }

    actual fun loadPendingWatchProgressSourcePayload(profileId: Int): String? =
        store.getString("$pendingWatchProgressSourcePrefix$profileId")

    actual fun savePendingWatchProgressSourcePayload(profileId: Int, payload: String) {
        store.putString("$pendingWatchProgressSourcePrefix$profileId", payload)
    }

    actual fun clearPendingWatchProgressSourcePayload(profileId: Int) {
        store.remove("$pendingWatchProgressSourcePrefix$profileId")
    }
}
