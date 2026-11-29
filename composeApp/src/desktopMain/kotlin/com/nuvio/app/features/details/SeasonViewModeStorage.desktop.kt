package com.nuvio.app.features.details

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object SeasonViewModeStorage {
    private val store = DesktopKeyValueStore.forNamespace("season_view_mode")
    private const val viewModeKey = "season_view_mode"

    actual fun load(): SeasonViewMode? =
        SeasonViewMode.parse(store.getString(ProfileScopedKey.of(viewModeKey)))

    actual fun save(mode: SeasonViewMode) {
        store.putString(ProfileScopedKey.of(viewModeKey), SeasonViewMode.persist(mode))
    }
}
