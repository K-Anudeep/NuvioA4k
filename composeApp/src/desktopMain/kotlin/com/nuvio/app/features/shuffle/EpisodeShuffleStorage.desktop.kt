package com.nuvio.app.features.shuffle

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object EpisodeShuffleStorage {
    private val store = DesktopKeyValueStore.forNamespace("episode_shuffle")
    private const val keyPrefix = "episode_shuffle_profile_"

    actual fun load(profileId: Int): String? = store.getString("$keyPrefix$profileId")

    actual fun save(profileId: Int, payload: String) {
        store.putString("$keyPrefix$profileId", payload)
    }
}
