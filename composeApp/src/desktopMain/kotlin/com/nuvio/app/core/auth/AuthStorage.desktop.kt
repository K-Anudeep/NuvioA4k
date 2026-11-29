package com.nuvio.app.core.auth

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object AuthStorage {
    private const val KEY_ANONYMOUS_USER_ID = "anonymous_user_id"
    private val store = DesktopKeyValueStore.forNamespace("auth")

    actual fun loadAnonymousUserId(): String? =
        store.getString(KEY_ANONYMOUS_USER_ID)

    actual fun saveAnonymousUserId(userId: String) {
        store.putString(KEY_ANONYMOUS_USER_ID, userId)
    }

    actual fun clearAnonymousUserId() {
        store.remove(KEY_ANONYMOUS_USER_ID)
    }

    actual fun loadFlag(key: String): Boolean =
        store.getBoolean(key, default = false)

    actual fun saveFlag(key: String, value: Boolean) {
        store.putBoolean(key, value)
    }
}
