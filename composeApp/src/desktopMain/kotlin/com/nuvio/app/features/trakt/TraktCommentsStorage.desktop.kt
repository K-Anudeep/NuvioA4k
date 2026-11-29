package com.nuvio.app.features.trakt

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncBoolean
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

internal actual object TraktCommentsStorage {
    private val store = DesktopKeyValueStore.forNamespace("trakt_comments")
    private const val enabledKey = "comments_enabled"
    private val syncKeys = listOf(enabledKey)

    actual fun loadEnabled(): Boolean? =
        store.getString(ProfileScopedKey.of(enabledKey))?.toBooleanStrictOrNull()

    actual fun saveEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(enabledKey), enabled)
    }

    actual fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadEnabled()?.let { put(enabledKey, encodeSyncBoolean(it)) }
    }

    actual fun replaceFromSyncPayload(payload: JsonObject) {
        syncKeys.forEach { key ->
            store.remove(ProfileScopedKey.of(key))
        }
        payload.decodeSyncBoolean(enabledKey)?.let(::saveEnabled)
    }
}
