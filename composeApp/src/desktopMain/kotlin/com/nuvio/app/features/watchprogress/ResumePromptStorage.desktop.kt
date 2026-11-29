package com.nuvio.app.features.watchprogress

import com.nuvio.app.core.storage.DesktopKeyValueStore

internal actual object ResumePromptStorage {
    private val store = DesktopKeyValueStore.forNamespace("resume_prompt")
    private const val wasInPlayerKey = "was_in_player"
    private const val lastPlayerVideoIdKey = "last_player_video_id"

    actual fun loadWasInPlayer(): Boolean =
        store.getBoolean(wasInPlayerKey, default = false)

    actual fun saveWasInPlayer(value: Boolean) {
        store.putBoolean(wasInPlayerKey, value)
    }

    actual fun loadLastPlayerVideoId(): String? =
        store.getString(lastPlayerVideoIdKey)

    actual fun saveLastPlayerVideoId(videoId: String?) {
        if (videoId == null) {
            store.remove(lastPlayerVideoIdKey)
        } else {
            store.putString(lastPlayerVideoIdKey, videoId)
        }
    }
}
