package com.nuvio.app.features.p2p

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object P2pSettingsStorage {
    private val store = DesktopKeyValueStore.forNamespace("p2p_settings")
    private const val p2pEnabledKey = "p2p_enabled"
    private const val enableUploadKey = "p2p_enable_upload"
    private const val hideTorrentStatsKey = "p2p_hide_torrent_stats"
    private const val torrentProfileKey = "p2p_torrent_profile"
    private const val cacheSizeKey = "p2p_cache_size"

    actual fun loadP2pEnabled(): Boolean? =
        store.getString(ProfileScopedKey.of(p2pEnabledKey))?.toBooleanStrictOrNull()

    actual fun saveP2pEnabled(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(p2pEnabledKey), enabled)
    }

    actual fun loadEnableUpload(): Boolean? =
        store.getString(ProfileScopedKey.of(enableUploadKey))?.toBooleanStrictOrNull()

    actual fun saveEnableUpload(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(enableUploadKey), enabled)
    }

    actual fun loadHideTorrentStats(): Boolean? =
        store.getString(ProfileScopedKey.of(hideTorrentStatsKey))?.toBooleanStrictOrNull()

    actual fun saveHideTorrentStats(enabled: Boolean) {
        store.putBoolean(ProfileScopedKey.of(hideTorrentStatsKey), enabled)
    }

    actual fun loadTorrentProfile(): String? =
        store.getString(ProfileScopedKey.of(torrentProfileKey))

    actual fun saveTorrentProfile(profile: String) {
        store.putString(ProfileScopedKey.of(torrentProfileKey), profile)
    }

    actual fun loadCacheSize(): String? =
        store.getString(ProfileScopedKey.of(cacheSizeKey))

    actual fun saveCacheSize(size: String) {
        store.putString(ProfileScopedKey.of(cacheSizeKey), size)
    }
}
