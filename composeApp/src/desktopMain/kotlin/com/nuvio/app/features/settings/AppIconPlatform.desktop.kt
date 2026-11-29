package com.nuvio.app.features.settings

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object AppIconPlatform {
    private val store = DesktopKeyValueStore.forNamespace("app_icon")
    private const val selectedIconKey = "selected_app_icon_key"

    actual val requiresCloseConfirmation: Boolean = false

    actual fun loadSelectedIconKey(): String? = store.getString(selectedIconKey)

    actual fun saveSelectedIconKey(key: String) {
        store.putString(selectedIconKey, key)
    }

    actual fun currentIconName(): String? = null

    actual suspend fun activateIcon(name: String?): Boolean = false
}
