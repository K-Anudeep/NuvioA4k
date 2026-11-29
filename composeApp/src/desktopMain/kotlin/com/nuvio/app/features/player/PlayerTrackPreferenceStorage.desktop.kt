package com.nuvio.app.features.player

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey

internal actual object PlayerTrackPreferenceStorage {
    private val store = DesktopKeyValueStore.forNamespace("nuvio_player_track_preferences")

    private const val subtitleTypeKey = "subtitle_type"
    private const val subtitleLanguageKey = "subtitle_language"
    private const val subtitleNameKey = "subtitle_name"
    private const val subtitleTrackIdKey = "subtitle_track_id"
    private const val addonSubtitleIdKey = "addon_subtitle_id"
    private const val addonSubtitleUrlKey = "addon_subtitle_url"
    private const val addonSubtitleAddonNameKey = "addon_subtitle_addon_name"
    private const val audioLanguageKey = "audio_language"
    private const val audioNameKey = "audio_name"
    private const val audioTrackIdKey = "audio_track_id"
    private const val subtitleIsForcedKey = "subtitle_is_forced"
    private const val subtitleDelayMsKey = "subtitle_delay_ms"
    private const val audioDelayMsKey = "audio_delay_ms"

    actual fun load(contentId: String): PersistedPlayerTrackPreference? {
        val id = contentId.normalizedStorageId() ?: return null
        val preference = PersistedPlayerTrackPreference(
            subtitleType = loadString(subtitleTypeKey, id),
            subtitleLanguage = loadString(subtitleLanguageKey, id),
            subtitleName = loadString(subtitleNameKey, id),
            subtitleTrackId = loadString(subtitleTrackIdKey, id),
            addonSubtitleId = loadString(addonSubtitleIdKey, id),
            addonSubtitleUrl = loadString(addonSubtitleUrlKey, id),
            addonSubtitleAddonName = loadString(addonSubtitleAddonNameKey, id),
            audioLanguage = loadString(audioLanguageKey, id),
            audioName = loadString(audioNameKey, id),
            audioTrackId = loadString(audioTrackIdKey, id),
            subtitleIsForced = loadBoolean(subtitleIsForcedKey, id),
        )
        return preference.takeIf {
            listOf(
                it.subtitleType,
                it.subtitleLanguage,
                it.subtitleName,
                it.subtitleTrackId,
                it.addonSubtitleId,
                it.addonSubtitleUrl,
                it.addonSubtitleAddonName,
                it.audioLanguage,
                it.audioName,
                it.audioTrackId,
            ).any { value -> !value.isNullOrBlank() } || it.subtitleIsForced != null
        }
    }

    actual fun save(contentId: String, preference: PersistedPlayerTrackPreference) {
        val id = contentId.normalizedStorageId() ?: return
        putOptionalString(subtitleTypeKey, id, preference.subtitleType)
        putOptionalString(subtitleLanguageKey, id, preference.subtitleLanguage)
        putOptionalString(subtitleNameKey, id, preference.subtitleName)
        putOptionalString(subtitleTrackIdKey, id, preference.subtitleTrackId)
        putOptionalString(addonSubtitleIdKey, id, preference.addonSubtitleId)
        putOptionalString(addonSubtitleUrlKey, id, preference.addonSubtitleUrl)
        putOptionalString(addonSubtitleAddonNameKey, id, preference.addonSubtitleAddonName)
        putOptionalString(audioLanguageKey, id, preference.audioLanguage)
        putOptionalString(audioNameKey, id, preference.audioName)
        putOptionalString(audioTrackIdKey, id, preference.audioTrackId)
        putOptionalBoolean(subtitleIsForcedKey, id, preference.subtitleIsForced)
    }

    actual fun loadSubtitleDelayMs(videoId: String): Int? {
        val id = videoId.normalizedStorageId() ?: return null
        val key = scopedKey(subtitleDelayMsKey, id)
        return if (store.getString(key) != null) store.getInt(key, 0) else null
    }

    actual fun saveSubtitleDelayMs(videoId: String, delayMs: Int) {
        val id = videoId.normalizedStorageId() ?: return
        store.putInt(
            scopedKey(subtitleDelayMsKey, id),
            delayMs.coerceIn(SUBTITLE_DELAY_MIN_MS, SUBTITLE_DELAY_MAX_MS),
        )
    }

    actual fun loadAudioDelayMs(audioOutputKey: String): Int? {
        val id = audioOutputKey.normalizedStorageId() ?: return null
        val key = scopedKey(audioDelayMsKey, id)
        return if (store.getString(key) != null) store.getInt(key, 0) else null
    }

    actual fun saveAudioDelayMs(audioOutputKey: String, delayMs: Int) {
        val id = audioOutputKey.normalizedStorageId() ?: return
        store.putInt(
            scopedKey(audioDelayMsKey, id),
            delayMs.coerceIn(AUDIO_DELAY_MIN_MS, AUDIO_DELAY_MAX_MS),
        )
    }

    private fun loadString(baseKey: String, id: String): String? =
        store.getString(scopedKey(baseKey, id))

    private fun loadBoolean(baseKey: String, id: String): Boolean? {
        val key = scopedKey(baseKey, id)
        return if (store.getString(key) != null) store.getBoolean(key, false) else null
    }

    private fun putOptionalString(baseKey: String, id: String, value: String?) {
        val key = scopedKey(baseKey, id)
        if (value.isNullOrBlank()) store.remove(key) else store.putString(key, value)
    }

    private fun putOptionalBoolean(baseKey: String, id: String, value: Boolean?) {
        val key = scopedKey(baseKey, id)
        if (value == null) store.remove(key) else store.putBoolean(key, value)
    }

    private fun scopedKey(baseKey: String, id: String): String =
        ProfileScopedKey.of("${baseKey}_$id")

    private fun String.normalizedStorageId(): String? =
        trim().takeIf { it.isNotEmpty() }
}
