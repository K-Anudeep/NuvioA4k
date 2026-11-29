package com.nuvio.app.features.search

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object DiscoverSelectionStorage {
    private val store = DesktopKeyValueStore.forNamespace("discover_selection")
    private const val catalogKey = "discover_selected_catalog_key"

    actual fun loadCatalogKey(): String? = store.getString(ProfileScopedKey.of(catalogKey))

    actual fun saveCatalogKey(catalogKey: String) {
        store.putString(ProfileScopedKey.of(this.catalogKey), catalogKey)
    }
}
