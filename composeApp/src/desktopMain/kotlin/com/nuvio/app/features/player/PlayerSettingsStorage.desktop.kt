package com.nuvio.app.features.player

import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.nuvio.app.core.storage.ProfileScopedKey
import com.nuvio.app.core.sync.decodeSyncBoolean
import com.nuvio.app.core.sync.decodeSyncFloat
import com.nuvio.app.core.sync.decodeSyncInt
import com.nuvio.app.core.sync.decodeSyncString
import com.nuvio.app.core.sync.decodeSyncStringSet
import com.nuvio.app.core.sync.encodeSyncBoolean
import com.nuvio.app.core.sync.encodeSyncFloat
import com.nuvio.app.core.sync.encodeSyncInt
import com.nuvio.app.core.sync.encodeSyncString
import com.nuvio.app.core.sync.encodeSyncStringSet
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject

internal actual object PlayerSettingsStorage {
    private val store = DesktopKeyValueStore.forNamespace("nuvio_player_settings")
    private val json = Json { ignoreUnknownKeys = true }

    private const val pendingExternalPlaybackKey = "pending_external_playback"
    private const val playbackBrightnessKey = "playback_brightness"
    private const val useLegacyPlayerLayoutKey = "use_legacy_player_layout"
    private const val showLoadingOverlayKey = "show_loading_overlay"
    private const val autoSwitchPlaybackEngineOnErrorKey = "auto_switch_playback_engine_on_error"
    private const val streamAutoPlayFallbackOnFailureKey = "stream_auto_play_fallback_on_failure"
    private const val streamAutoPlayFallbackMaxSourcesKey = "stream_auto_play_fallback_max_sources"
    private const val streamAutoPlayFallbackStartupTimeoutSecondsKey = "stream_auto_play_fallback_startup_timeout_seconds"
    private const val showPlayerLoadingStatusKey = "show_player_loading_status"
    private const val pauseOverlayEnabledKey = "pause_overlay_enabled"
    private const val showParentalGuideKey = "show_parental_guide"
    private const val resizeModeKey = "resize_mode"
    private const val holdToSpeedEnabledKey = "hold_to_speed_enabled"
    private const val holdToSpeedValueKey = "hold_to_speed_value"
    private const val touchGesturesEnabledKey = "touch_gestures_enabled"
    private const val externalPlayerEnabledKey = "external_player_enabled"
    private const val externalPlayerForwardSubtitlesKey = "external_player_forward_subtitles"
    private const val externalPlayerSendSkipSegmentsKey = "external_player_send_skip_segments"
    private const val externalPlayerIdKey = "external_player_id"
    private const val preferredAudioLanguageKey = "preferred_audio_language"
    private const val secondaryPreferredAudioLanguageKey = "secondary_preferred_audio_language"
    private const val preferredSubtitleLanguageKey = "preferred_subtitle_language"
    private const val secondaryPreferredSubtitleLanguageKey = "secondary_preferred_subtitle_language"
    private const val subtitleTextColorKey = "subtitle_text_color"
    private const val subtitleBackgroundColorKey = "subtitle_background_color"
    private const val subtitleAppearanceKey = "subtitle_appearance"
    private const val assSubtitleStyleKey = "subtitle_ass_style"
    private const val subtitleOutlineColorKey = "subtitle_outline_color"
    private const val subtitleOutlineEnabledKey = "subtitle_outline_enabled"
    private const val subtitleOutlineWidthKey = "subtitle_outline_width"
    private const val subtitleBoldKey = "subtitle_bold"
    private const val subtitleFontSizeSpKey = "subtitle_font_size_sp"
    private const val subtitleBottomOffsetKey = "subtitle_bottom_offset"
    private const val subtitleStripSdhKey = "subtitle_strip_sdh"
    private const val subtitleUseForcedSubtitlesKey = "subtitle_use_forced_subtitles"
    private const val subtitleShowOnlyPreferredLanguagesKey = "subtitle_show_only_preferred_languages"
    private const val streamReuseLastLinkEnabledKey = "stream_reuse_last_link_enabled"
    private const val streamReuseLastLinkCacheHoursKey = "stream_reuse_last_link_cache_hours"
    private const val androidPlaybackEngineKey = "android_playback_engine"
    private const val androidLibmpvVideoOutputKey = "android_libmpv_video_output"
    private const val androidLibmpvHardwareDecodingEnabledKey = "android_libmpv_hardware_decoding_enabled"
    private const val androidLibmpvYuv420pEnabledKey = "android_libmpv_yuv420p_enabled"
    private const val androidExoChaptersEnabledKey = "android_exo_chapters_enabled"
    private const val chapterTitleEnabledKey = "chapter_title_enabled"
    private const val rememberAudioDelayPerDeviceKey = "remember_audio_delay_per_device"
    private const val persistAudioAmplificationKey = "persist_audio_amplification"
    private const val audioAmplificationDbKey = "audio_amplification_db"
    private const val downmixEnabledKey = "downmix_enabled"
    private const val audioOutputChannelsKey = "audio_output_channels"
    private const val maintainOriginalAudioOnDownmixKey = "maintain_original_audio_on_downmix"
    private const val centerMixLevelDbKey = "center_mix_level_db"
    private const val nightModeKey = "night_mode"
    private const val decoderPriorityKey = "decoder_priority"
    private const val mapDV7ToHevcKey = "map_dv7_to_hevc"
    private const val tunnelingEnabledKey = "tunneling_enabled"
    private const val exoNativeMemoryEnabledKey = "exo_native_memory_enabled"
    private const val vodCacheEnabledKey = "vod_cache_enabled"
    private const val vodCacheSizeModeKey = "vod_cache_size_mode"
    private const val vodCacheSizeMbKey = "vod_cache_size_mb"
    private const val bufferEngineEnabledKey = "buffer_engine_enabled"
    private const val minBufferMsKey = "min_buffer_ms"
    private const val maxBufferMsKey = "max_buffer_ms"
    private const val bufferForPlaybackMsKey = "buffer_for_playback_ms"
    private const val bufferForPlaybackAfterRebufferMsKey = "buffer_for_playback_after_rebuffer_ms"
    private const val backBufferDurationMsKey = "back_buffer_duration_ms"
    private const val targetBufferSizeMbKey = "target_buffer_size_mb"
    private const val streamAutoPlayModeKey = "stream_auto_play_mode"
    private const val streamAutoPlaySourceKey = "stream_auto_play_source"
    private const val streamAutoPlaySelectedAddonsKey = "stream_auto_play_selected_addons"
    private const val streamAutoPlaySelectedPluginsKey = "stream_auto_play_selected_plugins"
    private const val streamAutoPlayRegexKey = "stream_auto_play_regex"
    private const val streamAutoPlayTimeoutSecondsKey = "stream_auto_play_timeout_seconds"
    private const val skipIntroEnabledKey = "skip_intro_enabled"
    private const val autoSkipMovieCreditsKey = "auto_skip_movie_credits"
    private const val autoSkipSegmentTypesKey = "auto_skip_segment_types"
    private const val autoSkipPostCreditsKey = "auto_skip_post_credits"
    private const val animeSkipEnabledKey = "animeskip_enabled"
    private const val animeSkipClientIdKey = "animeskip_client_id"
    private const val introDbApiKeyKey = "introdb_api_key"
    private const val introSubmitEnabledKey = "intro_submit_enabled"
    private const val streamAutoPlayNextEpisodeEnabledKey = "stream_auto_play_next_episode_enabled"
    private const val streamAutoPlayNextEpisodeFallbackEnabledKey = "stream_auto_play_next_episode_fallback_enabled"
    private const val streamAutoPlayPreferBingeGroupKey = "stream_auto_play_prefer_binge_group"
    private const val streamAutoPlayReuseBingeGroupKey = "stream_auto_play_reuse_binge_group"
    private const val nextEpisodeThresholdModeKey = "next_episode_threshold_mode"
    private const val nextEpisodeThresholdPercentKey = "next_episode_threshold_percent_v2"
    private const val nextEpisodeThresholdMinutesBeforeEndKey = "next_episode_threshold_minutes_before_end_v2"
    private const val preloadNextEpisodeSourcesKey = "preload_next_episode_sources"
    private const val useLibassKey = "use_libass"
    private const val libassRenderTypeKey = "libass_render_type"
    private const val libassRenderScaleKey = "libass_render_scale"
    private const val libassRenderModeKey = "libass_render_mode"
    private const val iosVideoOutputPresetKey = "ios_video_output_preset"
    private const val iosToneMappingModeKey = "ios_tone_mapping_mode"
    private const val iosTargetPrimariesKey = "ios_target_primaries"
    private const val iosTargetTransferKey = "ios_target_transfer"
    private const val iosHardwareDecoderModeKey = "ios_hardware_decoder_mode"
    private const val iosAudioOutputModeKey = "ios_audio_output_mode"
    private const val iosExtendedDynamicRangeEnabledKey = "ios_extended_dynamic_range_enabled"
    private const val iosTargetColorspaceHintEnabledKey = "ios_target_colorspace_hint_enabled"
    private const val iosHdrComputePeakEnabledKey = "ios_hdr_compute_peak_enabled"
    private const val iosDebandEnabledKey = "ios_deband_enabled"
    private const val iosInterpolationEnabledKey = "ios_interpolation_enabled"
    private const val iosBrightnessKey = "ios_brightness"
    private const val iosContrastKey = "ios_contrast"
    private const val iosSaturationKey = "ios_saturation"
    private const val iosGammaKey = "ios_gamma"

    private fun loadBool(key: String): Boolean? {
        val scoped = ProfileScopedKey.of(key)
        return if (store.getString(scoped) != null) store.getBoolean(scoped, false) else null
    }

    private fun saveBool(key: String, value: Boolean) {
        store.putBoolean(ProfileScopedKey.of(key), value)
    }

    private fun loadInt(key: String): Int? {
        val scoped = ProfileScopedKey.of(key)
        return if (store.getString(scoped) != null) store.getInt(scoped, 0) else null
    }

    private fun saveInt(key: String, value: Int) {
        store.putInt(ProfileScopedKey.of(key), value)
    }

    private fun loadFloat(key: String): Float? {
        val scoped = ProfileScopedKey.of(key)
        return if (store.getString(scoped) != null) store.getFloat(scoped, 0f) else null
    }

    private fun saveFloat(key: String, value: Float) {
        store.putFloat(ProfileScopedKey.of(key), value)
    }

    private fun loadStr(key: String): String? =
        store.getString(ProfileScopedKey.of(key))

    private fun saveStr(key: String, value: String) {
        store.putString(ProfileScopedKey.of(key), value)
    }

    private fun saveOptStr(key: String, value: String?) {
        val scoped = ProfileScopedKey.of(key)
        if (value.isNullOrBlank()) store.remove(scoped) else store.putString(scoped, value)
    }

    private fun loadSet(key: String): Set<String>? {
        val raw = store.getString(ProfileScopedKey.of(key)) ?: return null
        return runCatching { json.decodeFromString<Set<String>>(raw) }.getOrNull()
    }

    private fun saveSet(key: String, values: Set<String>) {
        store.putString(ProfileScopedKey.of(key), json.encodeToString(values))
    }

    actual fun loadPendingExternalPlayback(): String? = store.getString(pendingExternalPlaybackKey)
    actual fun savePendingExternalPlayback(value: String?) {
        if (value == null) store.remove(pendingExternalPlaybackKey) else store.putString(pendingExternalPlaybackKey, value)
    }

    actual fun loadPlaybackBrightness(): Float? = loadFloat(playbackBrightnessKey)
    actual fun savePlaybackBrightness(level: Float) = saveFloat(playbackBrightnessKey, level)
    actual fun loadUseLegacyPlayerLayout(): Boolean? = loadBool(useLegacyPlayerLayoutKey)
    actual fun saveUseLegacyPlayerLayout(enabled: Boolean) = saveBool(useLegacyPlayerLayoutKey, enabled)
    actual fun loadShowLoadingOverlay(): Boolean? = loadBool(showLoadingOverlayKey)
    actual fun saveShowLoadingOverlay(enabled: Boolean) = saveBool(showLoadingOverlayKey, enabled)
    actual fun loadAutoSwitchPlaybackEngineOnError(): Boolean? = loadBool(autoSwitchPlaybackEngineOnErrorKey)
    actual fun saveAutoSwitchPlaybackEngineOnError(enabled: Boolean) = saveBool(autoSwitchPlaybackEngineOnErrorKey, enabled)
    actual fun loadStreamAutoPlayFallbackOnFailure(): Boolean? = loadBool(streamAutoPlayFallbackOnFailureKey)
    actual fun saveStreamAutoPlayFallbackOnFailure(enabled: Boolean) = saveBool(streamAutoPlayFallbackOnFailureKey, enabled)
    actual fun loadStreamAutoPlayFallbackMaxSources(): Int? = loadInt(streamAutoPlayFallbackMaxSourcesKey)
    actual fun saveStreamAutoPlayFallbackMaxSources(count: Int) = saveInt(streamAutoPlayFallbackMaxSourcesKey, count)
    actual fun loadStreamAutoPlayFallbackStartupTimeoutSeconds(): Int? = loadInt(streamAutoPlayFallbackStartupTimeoutSecondsKey)
    actual fun saveStreamAutoPlayFallbackStartupTimeoutSeconds(seconds: Int) = saveInt(streamAutoPlayFallbackStartupTimeoutSecondsKey, seconds)
    actual fun loadShowPlayerLoadingStatus(): Boolean? = loadBool(showPlayerLoadingStatusKey)
    actual fun saveShowPlayerLoadingStatus(enabled: Boolean) = saveBool(showPlayerLoadingStatusKey, enabled)
    actual fun loadPauseOverlayEnabled(): Boolean? = loadBool(pauseOverlayEnabledKey)
    actual fun savePauseOverlayEnabled(enabled: Boolean) = saveBool(pauseOverlayEnabledKey, enabled)
    actual fun loadShowParentalGuide(): Boolean? = loadBool(showParentalGuideKey)
    actual fun saveShowParentalGuide(enabled: Boolean) = saveBool(showParentalGuideKey, enabled)
    actual fun loadResizeMode(): String? = loadStr(resizeModeKey)
    actual fun saveResizeMode(mode: String) = saveStr(resizeModeKey, mode)
    actual fun loadHoldToSpeedEnabled(): Boolean? = loadBool(holdToSpeedEnabledKey)
    actual fun saveHoldToSpeedEnabled(enabled: Boolean) = saveBool(holdToSpeedEnabledKey, enabled)
    actual fun loadHoldToSpeedValue(): Float? = loadFloat(holdToSpeedValueKey)
    actual fun saveHoldToSpeedValue(speed: Float) = saveFloat(holdToSpeedValueKey, speed)
    actual fun loadTouchGesturesEnabled(): Boolean? = loadBool(touchGesturesEnabledKey)
    actual fun saveTouchGesturesEnabled(enabled: Boolean) = saveBool(touchGesturesEnabledKey, enabled)
    actual fun loadExternalPlayerEnabled(): Boolean? = loadBool(externalPlayerEnabledKey)
    actual fun saveExternalPlayerEnabled(enabled: Boolean) = saveBool(externalPlayerEnabledKey, enabled)
    actual fun loadExternalPlayerForwardSubtitles(): Boolean? = loadBool(externalPlayerForwardSubtitlesKey)
    actual fun saveExternalPlayerForwardSubtitles(enabled: Boolean) = saveBool(externalPlayerForwardSubtitlesKey, enabled)
    actual fun loadExternalPlayerSendSkipSegments(): Boolean? = loadBool(externalPlayerSendSkipSegmentsKey)
    actual fun saveExternalPlayerSendSkipSegments(enabled: Boolean) = saveBool(externalPlayerSendSkipSegmentsKey, enabled)
    actual fun loadExternalPlayerId(): String? = loadStr(externalPlayerIdKey)
    actual fun saveExternalPlayerId(playerId: String?) = saveOptStr(externalPlayerIdKey, playerId)
    actual fun loadPreferredAudioLanguage(): String? = loadStr(preferredAudioLanguageKey)
    actual fun savePreferredAudioLanguage(language: String) = saveStr(preferredAudioLanguageKey, language)
    actual fun loadSecondaryPreferredAudioLanguage(): String? = loadStr(secondaryPreferredAudioLanguageKey)
    actual fun saveSecondaryPreferredAudioLanguage(language: String?) = saveOptStr(secondaryPreferredAudioLanguageKey, language)
    actual fun loadPreferredSubtitleLanguage(): String? = loadStr(preferredSubtitleLanguageKey)
    actual fun savePreferredSubtitleLanguage(language: String) = saveStr(preferredSubtitleLanguageKey, language)
    actual fun loadSecondaryPreferredSubtitleLanguage(): String? = loadStr(secondaryPreferredSubtitleLanguageKey)
    actual fun saveSecondaryPreferredSubtitleLanguage(language: String?) = saveOptStr(secondaryPreferredSubtitleLanguageKey, language)
    actual fun loadSubtitleTextColor(): String? = loadStr(subtitleTextColorKey)
    actual fun saveSubtitleTextColor(colorHex: String) = saveStr(subtitleTextColorKey, colorHex)
    actual fun loadSubtitleBackgroundColor(): String? = loadStr(subtitleBackgroundColorKey)
    actual fun saveSubtitleBackgroundColor(colorHex: String) = saveStr(subtitleBackgroundColorKey, colorHex)
    actual fun loadSubtitleAppearance(): String? = loadStr(subtitleAppearanceKey)
    actual fun saveSubtitleAppearance(value: String) = saveStr(subtitleAppearanceKey, value)
    actual fun loadAssSubtitleStyle(): String? = loadStr(assSubtitleStyleKey)
    actual fun saveAssSubtitleStyle(value: String) = saveStr(assSubtitleStyleKey, value)
    actual fun loadSubtitleOutlineColor(): String? = loadStr(subtitleOutlineColorKey)
    actual fun saveSubtitleOutlineColor(colorHex: String) = saveStr(subtitleOutlineColorKey, colorHex)
    actual fun loadSubtitleOutlineEnabled(): Boolean? = loadBool(subtitleOutlineEnabledKey)
    actual fun saveSubtitleOutlineEnabled(enabled: Boolean) = saveBool(subtitleOutlineEnabledKey, enabled)
    actual fun loadSubtitleOutlineWidth(): Int? = loadInt(subtitleOutlineWidthKey)
    actual fun saveSubtitleOutlineWidth(width: Int) = saveInt(subtitleOutlineWidthKey, width)
    actual fun loadSubtitleBold(): Boolean? = loadBool(subtitleBoldKey)
    actual fun saveSubtitleBold(enabled: Boolean) = saveBool(subtitleBoldKey, enabled)
    actual fun loadSubtitleFontSizeSp(): Int? = loadInt(subtitleFontSizeSpKey)
    actual fun saveSubtitleFontSizeSp(fontSizeSp: Int) = saveInt(subtitleFontSizeSpKey, fontSizeSp)
    actual fun loadSubtitleBottomOffset(): Int? = loadInt(subtitleBottomOffsetKey)
    actual fun saveSubtitleBottomOffset(bottomOffset: Int) = saveInt(subtitleBottomOffsetKey, bottomOffset)
    actual fun loadSubtitleStripSdh(): Boolean? = loadBool(subtitleStripSdhKey)
    actual fun saveSubtitleStripSdh(enabled: Boolean) = saveBool(subtitleStripSdhKey, enabled)
    actual fun loadSubtitleUseForcedSubtitles(): Boolean? = loadBool(subtitleUseForcedSubtitlesKey)
    actual fun saveSubtitleUseForcedSubtitles(enabled: Boolean) = saveBool(subtitleUseForcedSubtitlesKey, enabled)
    actual fun loadSubtitleShowOnlyPreferredLanguages(): Boolean? = loadBool(subtitleShowOnlyPreferredLanguagesKey)
    actual fun saveSubtitleShowOnlyPreferredLanguages(enabled: Boolean) = saveBool(subtitleShowOnlyPreferredLanguagesKey, enabled)
    actual fun loadStreamReuseLastLinkEnabled(): Boolean? = loadBool(streamReuseLastLinkEnabledKey)
    actual fun saveStreamReuseLastLinkEnabled(enabled: Boolean) = saveBool(streamReuseLastLinkEnabledKey, enabled)
    actual fun loadStreamReuseLastLinkCacheHours(): Int? = loadInt(streamReuseLastLinkCacheHoursKey)
    actual fun saveStreamReuseLastLinkCacheHours(hours: Int) = saveInt(streamReuseLastLinkCacheHoursKey, hours)
    actual fun loadAndroidPlaybackEngine(): String? = loadStr(androidPlaybackEngineKey)
    actual fun saveAndroidPlaybackEngine(engine: String) = saveStr(androidPlaybackEngineKey, engine)
    actual fun loadAndroidLibmpvVideoOutput(): String? = loadStr(androidLibmpvVideoOutputKey)
    actual fun saveAndroidLibmpvVideoOutput(output: String) = saveStr(androidLibmpvVideoOutputKey, output)
    actual fun loadAndroidLibmpvHardwareDecodingEnabled(): Boolean? = loadBool(androidLibmpvHardwareDecodingEnabledKey)
    actual fun saveAndroidLibmpvHardwareDecodingEnabled(enabled: Boolean) = saveBool(androidLibmpvHardwareDecodingEnabledKey, enabled)
    actual fun loadAndroidLibmpvYuv420pEnabled(): Boolean? = loadBool(androidLibmpvYuv420pEnabledKey)
    actual fun saveAndroidLibmpvYuv420pEnabled(enabled: Boolean) = saveBool(androidLibmpvYuv420pEnabledKey, enabled)
    actual fun loadAndroidExoChaptersEnabled(): Boolean? = loadBool(androidExoChaptersEnabledKey)
    actual fun saveAndroidExoChaptersEnabled(enabled: Boolean) = saveBool(androidExoChaptersEnabledKey, enabled)
    actual fun loadChapterTitleEnabled(): Boolean? = loadBool(chapterTitleEnabledKey)
    actual fun saveChapterTitleEnabled(enabled: Boolean) = saveBool(chapterTitleEnabledKey, enabled)
    actual fun loadRememberAudioDelayPerDevice(): Boolean? = loadBool(rememberAudioDelayPerDeviceKey)
    actual fun saveRememberAudioDelayPerDevice(enabled: Boolean) = saveBool(rememberAudioDelayPerDeviceKey, enabled)
    actual fun loadPersistAudioAmplification(): Boolean? = loadBool(persistAudioAmplificationKey)
    actual fun savePersistAudioAmplification(enabled: Boolean) = saveBool(persistAudioAmplificationKey, enabled)
    actual fun loadAudioAmplificationDb(): Int? = loadInt(audioAmplificationDbKey)
    actual fun saveAudioAmplificationDb(db: Int) = saveInt(audioAmplificationDbKey, db)
    actual fun loadDownmixEnabled(): Boolean? = loadBool(downmixEnabledKey)
    actual fun saveDownmixEnabled(enabled: Boolean) = saveBool(downmixEnabledKey, enabled)
    actual fun loadAudioOutputChannels(): String? = loadStr(audioOutputChannelsKey)
    actual fun saveAudioOutputChannels(value: String) = saveStr(audioOutputChannelsKey, value)
    actual fun loadMaintainOriginalAudioOnDownmix(): Boolean? = loadBool(maintainOriginalAudioOnDownmixKey)
    actual fun saveMaintainOriginalAudioOnDownmix(enabled: Boolean) = saveBool(maintainOriginalAudioOnDownmixKey, enabled)
    actual fun loadCenterMixLevelDb(): Int? = loadInt(centerMixLevelDbKey)
    actual fun saveCenterMixLevelDb(db: Int) = saveInt(centerMixLevelDbKey, db)
    actual fun loadNightMode(): String? = loadStr(nightModeKey)
    actual fun saveNightMode(value: String) = saveStr(nightModeKey, value)
    actual fun loadDecoderPriority(): Int? = loadInt(decoderPriorityKey)
    actual fun saveDecoderPriority(priority: Int) = saveInt(decoderPriorityKey, priority)
    actual fun loadMapDV7ToHevc(): Boolean? = loadBool(mapDV7ToHevcKey)
    actual fun saveMapDV7ToHevc(enabled: Boolean) = saveBool(mapDV7ToHevcKey, enabled)
    actual fun loadTunnelingEnabled(): Boolean? = loadBool(tunnelingEnabledKey)
    actual fun saveTunnelingEnabled(enabled: Boolean) = saveBool(tunnelingEnabledKey, enabled)
    actual fun loadExoNativeMemoryEnabled(): Boolean? = loadBool(exoNativeMemoryEnabledKey)
    actual fun saveExoNativeMemoryEnabled(enabled: Boolean) = saveBool(exoNativeMemoryEnabledKey, enabled)
    actual fun loadVodCacheEnabled(): Boolean? = loadBool(vodCacheEnabledKey)
    actual fun saveVodCacheEnabled(enabled: Boolean) = saveBool(vodCacheEnabledKey, enabled)
    actual fun loadVodCacheSizeMode(): String? = loadStr(vodCacheSizeModeKey)
    actual fun saveVodCacheSizeMode(mode: String) = saveStr(vodCacheSizeModeKey, mode)
    actual fun loadVodCacheSizeMb(): Int? = loadInt(vodCacheSizeMbKey)
    actual fun saveVodCacheSizeMb(sizeMb: Int) = saveInt(vodCacheSizeMbKey, sizeMb)
    actual fun loadBufferEngineEnabled(): Boolean? = loadBool(bufferEngineEnabledKey)
    actual fun saveBufferEngineEnabled(enabled: Boolean) = saveBool(bufferEngineEnabledKey, enabled)
    actual fun loadMinBufferMs(): Int? = loadInt(minBufferMsKey)
    actual fun saveMinBufferMs(value: Int) = saveInt(minBufferMsKey, value)
    actual fun loadMaxBufferMs(): Int? = loadInt(maxBufferMsKey)
    actual fun saveMaxBufferMs(value: Int) = saveInt(maxBufferMsKey, value)
    actual fun loadBufferForPlaybackMs(): Int? = loadInt(bufferForPlaybackMsKey)
    actual fun saveBufferForPlaybackMs(value: Int) = saveInt(bufferForPlaybackMsKey, value)
    actual fun loadBufferForPlaybackAfterRebufferMs(): Int? = loadInt(bufferForPlaybackAfterRebufferMsKey)
    actual fun saveBufferForPlaybackAfterRebufferMs(value: Int) = saveInt(bufferForPlaybackAfterRebufferMsKey, value)
    actual fun loadBackBufferDurationMs(): Int? = loadInt(backBufferDurationMsKey)
    actual fun saveBackBufferDurationMs(value: Int) = saveInt(backBufferDurationMsKey, value)
    actual fun loadTargetBufferSizeMb(): Int? = loadInt(targetBufferSizeMbKey)
    actual fun saveTargetBufferSizeMb(value: Int) = saveInt(targetBufferSizeMbKey, value)
    actual fun loadStreamAutoPlayMode(): String? = loadStr(streamAutoPlayModeKey)
    actual fun saveStreamAutoPlayMode(mode: String) = saveStr(streamAutoPlayModeKey, mode)
    actual fun loadStreamAutoPlaySource(): String? = loadStr(streamAutoPlaySourceKey)
    actual fun saveStreamAutoPlaySource(source: String) = saveStr(streamAutoPlaySourceKey, source)
    actual fun loadStreamAutoPlaySelectedAddons(): Set<String>? = loadSet(streamAutoPlaySelectedAddonsKey)
    actual fun saveStreamAutoPlaySelectedAddons(addons: Set<String>) = saveSet(streamAutoPlaySelectedAddonsKey, addons)
    actual fun loadStreamAutoPlaySelectedPlugins(): Set<String>? = loadSet(streamAutoPlaySelectedPluginsKey)
    actual fun saveStreamAutoPlaySelectedPlugins(plugins: Set<String>) = saveSet(streamAutoPlaySelectedPluginsKey, plugins)
    actual fun loadStreamAutoPlayRegex(): String? = loadStr(streamAutoPlayRegexKey)
    actual fun saveStreamAutoPlayRegex(regex: String) = saveStr(streamAutoPlayRegexKey, regex)
    actual fun loadStreamAutoPlayTimeoutSeconds(): Int? = loadInt(streamAutoPlayTimeoutSecondsKey)
    actual fun saveStreamAutoPlayTimeoutSeconds(seconds: Int) = saveInt(streamAutoPlayTimeoutSecondsKey, seconds)
    actual fun loadSkipIntroEnabled(): Boolean? = loadBool(skipIntroEnabledKey)
    actual fun saveSkipIntroEnabled(enabled: Boolean) = saveBool(skipIntroEnabledKey, enabled)
    actual fun loadAutoSkipMovieCredits(): Boolean? = loadBool(autoSkipMovieCreditsKey)
    actual fun saveAutoSkipMovieCredits(enabled: Boolean) = saveBool(autoSkipMovieCreditsKey, enabled)
    actual fun loadAutoSkipSegmentTypes(): Set<String>? = loadSet(autoSkipSegmentTypesKey)
    actual fun saveAutoSkipSegmentTypes(types: Set<String>) = saveSet(autoSkipSegmentTypesKey, types)
    actual fun loadAutoSkipPostCredits(): Boolean? = loadBool(autoSkipPostCreditsKey)
    actual fun saveAutoSkipPostCredits(enabled: Boolean) = saveBool(autoSkipPostCreditsKey, enabled)
    actual fun loadAnimeSkipEnabled(): Boolean? = loadBool(animeSkipEnabledKey)
    actual fun saveAnimeSkipEnabled(enabled: Boolean) = saveBool(animeSkipEnabledKey, enabled)
    actual fun loadAnimeSkipClientId(): String? = loadStr(animeSkipClientIdKey)
    actual fun saveAnimeSkipClientId(clientId: String) = saveStr(animeSkipClientIdKey, clientId)
    actual fun loadIntroDbApiKey(): String? = loadStr(introDbApiKeyKey)
    actual fun saveIntroDbApiKey(apiKey: String) = saveStr(introDbApiKeyKey, apiKey)
    actual fun loadIntroSubmitEnabled(): Boolean? = loadBool(introSubmitEnabledKey)
    actual fun saveIntroSubmitEnabled(enabled: Boolean) = saveBool(introSubmitEnabledKey, enabled)
    actual fun loadStreamAutoPlayNextEpisodeEnabled(): Boolean? = loadBool(streamAutoPlayNextEpisodeEnabledKey)
    actual fun saveStreamAutoPlayNextEpisodeEnabled(enabled: Boolean) = saveBool(streamAutoPlayNextEpisodeEnabledKey, enabled)
    actual fun loadStreamAutoPlayNextEpisodeFallbackEnabled(): Boolean? = loadBool(streamAutoPlayNextEpisodeFallbackEnabledKey)
    actual fun saveStreamAutoPlayNextEpisodeFallbackEnabled(enabled: Boolean) = saveBool(streamAutoPlayNextEpisodeFallbackEnabledKey, enabled)
    actual fun loadStreamAutoPlayPreferBingeGroup(): Boolean? = loadBool(streamAutoPlayPreferBingeGroupKey)
    actual fun saveStreamAutoPlayPreferBingeGroup(enabled: Boolean) = saveBool(streamAutoPlayPreferBingeGroupKey, enabled)
    actual fun loadStreamAutoPlayReuseBingeGroup(): Boolean? = loadBool(streamAutoPlayReuseBingeGroupKey)
    actual fun saveStreamAutoPlayReuseBingeGroup(enabled: Boolean) = saveBool(streamAutoPlayReuseBingeGroupKey, enabled)
    actual fun loadNextEpisodeThresholdMode(): String? = loadStr(nextEpisodeThresholdModeKey)
    actual fun saveNextEpisodeThresholdMode(mode: String) = saveStr(nextEpisodeThresholdModeKey, mode)
    actual fun loadNextEpisodeThresholdPercent(): Float? = loadFloat(nextEpisodeThresholdPercentKey)
    actual fun saveNextEpisodeThresholdPercent(percent: Float) = saveFloat(nextEpisodeThresholdPercentKey, percent)
    actual fun loadNextEpisodeThresholdMinutesBeforeEnd(): Float? = loadFloat(nextEpisodeThresholdMinutesBeforeEndKey)
    actual fun saveNextEpisodeThresholdMinutesBeforeEnd(minutes: Float) = saveFloat(nextEpisodeThresholdMinutesBeforeEndKey, minutes)
    actual fun loadPreloadNextEpisodeSources(): Boolean? = loadBool(preloadNextEpisodeSourcesKey)
    actual fun savePreloadNextEpisodeSources(enabled: Boolean) = saveBool(preloadNextEpisodeSourcesKey, enabled)
    actual fun loadUseLibass(): Boolean? = loadBool(useLibassKey)
    actual fun saveUseLibass(enabled: Boolean) = saveBool(useLibassKey, enabled)
    actual fun loadLibassRenderType(): String? = loadStr(libassRenderTypeKey)
    actual fun saveLibassRenderType(renderType: String) = saveStr(libassRenderTypeKey, renderType)
    actual fun loadLibassRenderScale(): String? = loadStr(libassRenderScaleKey)
    actual fun saveLibassRenderScale(scale: String) = saveStr(libassRenderScaleKey, scale)
    actual fun loadLibassRenderMode(): String? = loadStr(libassRenderModeKey)
    actual fun saveLibassRenderMode(mode: String) = saveStr(libassRenderModeKey, mode)
    actual fun loadIosVideoOutputPreset(): String? = loadStr(iosVideoOutputPresetKey)
    actual fun saveIosVideoOutputPreset(preset: String) = saveStr(iosVideoOutputPresetKey, preset)
    actual fun loadIosToneMappingMode(): String? = loadStr(iosToneMappingModeKey)
    actual fun saveIosToneMappingMode(mode: String) = saveStr(iosToneMappingModeKey, mode)
    actual fun loadIosTargetPrimaries(): String? = loadStr(iosTargetPrimariesKey)
    actual fun saveIosTargetPrimaries(primaries: String) = saveStr(iosTargetPrimariesKey, primaries)
    actual fun loadIosTargetTransfer(): String? = loadStr(iosTargetTransferKey)
    actual fun saveIosTargetTransfer(transfer: String) = saveStr(iosTargetTransferKey, transfer)
    actual fun loadIosHardwareDecoderMode(): String? = loadStr(iosHardwareDecoderModeKey)
    actual fun saveIosHardwareDecoderMode(mode: String) = saveStr(iosHardwareDecoderModeKey, mode)
    actual fun loadIosAudioOutputMode(): String? = loadStr(iosAudioOutputModeKey)
    actual fun saveIosAudioOutputMode(mode: String) = saveStr(iosAudioOutputModeKey, mode)
    actual fun loadIosExtendedDynamicRangeEnabled(): Boolean? = loadBool(iosExtendedDynamicRangeEnabledKey)
    actual fun saveIosExtendedDynamicRangeEnabled(enabled: Boolean) = saveBool(iosExtendedDynamicRangeEnabledKey, enabled)
    actual fun loadIosTargetColorspaceHintEnabled(): Boolean? = loadBool(iosTargetColorspaceHintEnabledKey)
    actual fun saveIosTargetColorspaceHintEnabled(enabled: Boolean) = saveBool(iosTargetColorspaceHintEnabledKey, enabled)
    actual fun loadIosHdrComputePeakEnabled(): Boolean? = loadBool(iosHdrComputePeakEnabledKey)
    actual fun saveIosHdrComputePeakEnabled(enabled: Boolean) = saveBool(iosHdrComputePeakEnabledKey, enabled)
    actual fun loadIosDebandEnabled(): Boolean? = loadBool(iosDebandEnabledKey)
    actual fun saveIosDebandEnabled(enabled: Boolean) = saveBool(iosDebandEnabledKey, enabled)
    actual fun loadIosInterpolationEnabled(): Boolean? = loadBool(iosInterpolationEnabledKey)
    actual fun saveIosInterpolationEnabled(enabled: Boolean) = saveBool(iosInterpolationEnabledKey, enabled)
    actual fun loadIosBrightness(): Int? = loadInt(iosBrightnessKey)
    actual fun saveIosBrightness(value: Int) = saveInt(iosBrightnessKey, value)
    actual fun loadIosContrast(): Int? = loadInt(iosContrastKey)
    actual fun saveIosContrast(value: Int) = saveInt(iosContrastKey, value)
    actual fun loadIosSaturation(): Int? = loadInt(iosSaturationKey)
    actual fun saveIosSaturation(value: Int) = saveInt(iosSaturationKey, value)
    actual fun loadIosGamma(): Int? = loadInt(iosGammaKey)
    actual fun saveIosGamma(value: Int) = saveInt(iosGammaKey, value)

    actual fun exportToSyncPayload(): JsonObject = buildJsonObject {
        loadShowLoadingOverlay()?.let { put(showLoadingOverlayKey, encodeSyncBoolean(it)) }
        loadShowPlayerLoadingStatus()?.let { put(showPlayerLoadingStatusKey, encodeSyncBoolean(it)) }
        loadPauseOverlayEnabled()?.let { put(pauseOverlayEnabledKey, encodeSyncBoolean(it)) }
        loadShowParentalGuide()?.let { put(showParentalGuideKey, encodeSyncBoolean(it)) }
        loadResizeMode()?.let { put(resizeModeKey, encodeSyncString(it)) }
        loadHoldToSpeedEnabled()?.let { put(holdToSpeedEnabledKey, encodeSyncBoolean(it)) }
        loadHoldToSpeedValue()?.let { put(holdToSpeedValueKey, encodeSyncFloat(it)) }
        loadTouchGesturesEnabled()?.let { put(touchGesturesEnabledKey, encodeSyncBoolean(it)) }
        loadExternalPlayerEnabled()?.let { put(externalPlayerEnabledKey, encodeSyncBoolean(it)) }
        loadExternalPlayerForwardSubtitles()?.let { put(externalPlayerForwardSubtitlesKey, encodeSyncBoolean(it)) }
        loadExternalPlayerSendSkipSegments()?.let { put(externalPlayerSendSkipSegmentsKey, encodeSyncBoolean(it)) }
        loadExternalPlayerId()?.let { put(externalPlayerIdKey, encodeSyncString(it)) }
        loadPreferredAudioLanguage()?.let { put(preferredAudioLanguageKey, encodeSyncString(it)) }
        loadSecondaryPreferredAudioLanguage()?.let { put(secondaryPreferredAudioLanguageKey, encodeSyncString(it)) }
        loadPreferredSubtitleLanguage()?.let { put(preferredSubtitleLanguageKey, encodeSyncString(it)) }
        loadSecondaryPreferredSubtitleLanguage()?.let { put(secondaryPreferredSubtitleLanguageKey, encodeSyncString(it)) }
        loadSubtitleTextColor()?.let { put(subtitleTextColorKey, encodeSyncString(it)) }
        loadSubtitleAppearance()?.let { put(subtitleAppearanceKey, encodeSyncString(it)) }
        loadAssSubtitleStyle()?.let { put(assSubtitleStyleKey, encodeSyncString(it)) }
        loadSubtitleBackgroundColor()?.let { put(subtitleBackgroundColorKey, encodeSyncString(it)) }
        loadSubtitleOutlineColor()?.let { put(subtitleOutlineColorKey, encodeSyncString(it)) }
        loadSubtitleOutlineEnabled()?.let { put(subtitleOutlineEnabledKey, encodeSyncBoolean(it)) }
        loadSubtitleOutlineWidth()?.let { put(subtitleOutlineWidthKey, encodeSyncInt(it)) }
        loadSubtitleBold()?.let { put(subtitleBoldKey, encodeSyncBoolean(it)) }
        loadSubtitleFontSizeSp()?.let { put(subtitleFontSizeSpKey, encodeSyncInt(it)) }
        loadSubtitleBottomOffset()?.let { put(subtitleBottomOffsetKey, encodeSyncInt(it)) }
        loadSubtitleStripSdh()?.let { put(subtitleStripSdhKey, encodeSyncBoolean(it)) }
        loadSubtitleUseForcedSubtitles()?.let { put(subtitleUseForcedSubtitlesKey, encodeSyncBoolean(it)) }
        loadSubtitleShowOnlyPreferredLanguages()?.let { put(subtitleShowOnlyPreferredLanguagesKey, encodeSyncBoolean(it)) }
        loadStreamReuseLastLinkEnabled()?.let { put(streamReuseLastLinkEnabledKey, encodeSyncBoolean(it)) }
        loadStreamReuseLastLinkCacheHours()?.let { put(streamReuseLastLinkCacheHoursKey, encodeSyncInt(it)) }
        loadAndroidPlaybackEngine()?.let { put(androidPlaybackEngineKey, encodeSyncString(it)) }
        loadAutoSwitchPlaybackEngineOnError()?.let { put(autoSwitchPlaybackEngineOnErrorKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayFallbackOnFailure()?.let { put(streamAutoPlayFallbackOnFailureKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayFallbackMaxSources()?.let { put(streamAutoPlayFallbackMaxSourcesKey, encodeSyncInt(it)) }
        loadStreamAutoPlayFallbackStartupTimeoutSeconds()?.let { put(streamAutoPlayFallbackStartupTimeoutSecondsKey, encodeSyncInt(it)) }
        loadAndroidLibmpvVideoOutput()?.let { put(androidLibmpvVideoOutputKey, encodeSyncString(it)) }
        loadAndroidLibmpvHardwareDecodingEnabled()?.let { put(androidLibmpvHardwareDecodingEnabledKey, encodeSyncBoolean(it)) }
        loadAndroidLibmpvYuv420pEnabled()?.let { put(androidLibmpvYuv420pEnabledKey, encodeSyncBoolean(it)) }
        loadAndroidExoChaptersEnabled()?.let { put(androidExoChaptersEnabledKey, encodeSyncBoolean(it)) }
        loadChapterTitleEnabled()?.let { put(chapterTitleEnabledKey, encodeSyncBoolean(it)) }
        loadRememberAudioDelayPerDevice()?.let { put(rememberAudioDelayPerDeviceKey, encodeSyncBoolean(it)) }
        loadPersistAudioAmplification()?.let { put(persistAudioAmplificationKey, encodeSyncBoolean(it)) }
        loadAudioAmplificationDb()?.let { put(audioAmplificationDbKey, encodeSyncInt(it)) }
        loadDownmixEnabled()?.let { put(downmixEnabledKey, encodeSyncBoolean(it)) }
        loadAudioOutputChannels()?.let { put(audioOutputChannelsKey, encodeSyncString(it)) }
        loadMaintainOriginalAudioOnDownmix()?.let { put(maintainOriginalAudioOnDownmixKey, encodeSyncBoolean(it)) }
        loadCenterMixLevelDb()?.let { put(centerMixLevelDbKey, encodeSyncInt(it)) }
        loadNightMode()?.let { put(nightModeKey, encodeSyncString(it)) }
        loadDecoderPriority()?.let { put(decoderPriorityKey, encodeSyncInt(it)) }
        loadMapDV7ToHevc()?.let { put(mapDV7ToHevcKey, encodeSyncBoolean(it)) }
        loadTunnelingEnabled()?.let { put(tunnelingEnabledKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayMode()?.let { put(streamAutoPlayModeKey, encodeSyncString(it)) }
        loadStreamAutoPlaySource()?.let { put(streamAutoPlaySourceKey, encodeSyncString(it)) }
        loadStreamAutoPlaySelectedAddons()?.let { put(streamAutoPlaySelectedAddonsKey, encodeSyncStringSet(it)) }
        loadStreamAutoPlaySelectedPlugins()?.let { put(streamAutoPlaySelectedPluginsKey, encodeSyncStringSet(it)) }
        loadStreamAutoPlayRegex()?.let { put(streamAutoPlayRegexKey, encodeSyncString(it)) }
        loadStreamAutoPlayTimeoutSeconds()?.let { put(streamAutoPlayTimeoutSecondsKey, encodeSyncInt(it)) }
        loadSkipIntroEnabled()?.let { put(skipIntroEnabledKey, encodeSyncBoolean(it)) }
        loadAutoSkipMovieCredits()?.let { put(autoSkipMovieCreditsKey, encodeSyncBoolean(it)) }
        loadAutoSkipSegmentTypes()?.let { put(autoSkipSegmentTypesKey, encodeSyncStringSet(it)) }
        loadAutoSkipPostCredits()?.let { put(autoSkipPostCreditsKey, encodeSyncBoolean(it)) }
        loadAnimeSkipEnabled()?.let { put(animeSkipEnabledKey, encodeSyncBoolean(it)) }
        loadAnimeSkipClientId()?.let { put(animeSkipClientIdKey, encodeSyncString(it)) }
        loadIntroDbApiKey()?.let { put(introDbApiKeyKey, encodeSyncString(it)) }
        loadIntroSubmitEnabled()?.let { put(introSubmitEnabledKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayNextEpisodeEnabled()?.let { put(streamAutoPlayNextEpisodeEnabledKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayNextEpisodeFallbackEnabled()?.let { put(streamAutoPlayNextEpisodeFallbackEnabledKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayPreferBingeGroup()?.let { put(streamAutoPlayPreferBingeGroupKey, encodeSyncBoolean(it)) }
        loadStreamAutoPlayReuseBingeGroup()?.let { put(streamAutoPlayReuseBingeGroupKey, encodeSyncBoolean(it)) }
        loadNextEpisodeThresholdMode()?.let { put(nextEpisodeThresholdModeKey, encodeSyncString(it)) }
        loadNextEpisodeThresholdPercent()?.let { put(nextEpisodeThresholdPercentKey, encodeSyncFloat(it)) }
        loadNextEpisodeThresholdMinutesBeforeEnd()?.let { put(nextEpisodeThresholdMinutesBeforeEndKey, encodeSyncFloat(it)) }
        loadPreloadNextEpisodeSources()?.let { put(preloadNextEpisodeSourcesKey, encodeSyncBoolean(it)) }
        loadUseLibass()?.let { put(useLibassKey, encodeSyncBoolean(it)) }
        loadLibassRenderType()?.let { put(libassRenderTypeKey, encodeSyncString(it)) }
        loadIosVideoOutputPreset()?.let { put(iosVideoOutputPresetKey, encodeSyncString(it)) }
        loadIosToneMappingMode()?.let { put(iosToneMappingModeKey, encodeSyncString(it)) }
        loadIosTargetPrimaries()?.let { put(iosTargetPrimariesKey, encodeSyncString(it)) }
        loadIosTargetTransfer()?.let { put(iosTargetTransferKey, encodeSyncString(it)) }
        loadIosHardwareDecoderMode()?.let { put(iosHardwareDecoderModeKey, encodeSyncString(it)) }
        loadIosAudioOutputMode()?.let { put(iosAudioOutputModeKey, encodeSyncString(it)) }
        loadIosExtendedDynamicRangeEnabled()?.let { put(iosExtendedDynamicRangeEnabledKey, encodeSyncBoolean(it)) }
        loadIosTargetColorspaceHintEnabled()?.let { put(iosTargetColorspaceHintEnabledKey, encodeSyncBoolean(it)) }
        loadIosHdrComputePeakEnabled()?.let { put(iosHdrComputePeakEnabledKey, encodeSyncBoolean(it)) }
        loadIosDebandEnabled()?.let { put(iosDebandEnabledKey, encodeSyncBoolean(it)) }
        loadIosInterpolationEnabled()?.let { put(iosInterpolationEnabledKey, encodeSyncBoolean(it)) }
        loadIosBrightness()?.let { put(iosBrightnessKey, encodeSyncInt(it)) }
        loadIosContrast()?.let { put(iosContrastKey, encodeSyncInt(it)) }
        loadIosSaturation()?.let { put(iosSaturationKey, encodeSyncInt(it)) }
        loadIosGamma()?.let { put(iosGammaKey, encodeSyncInt(it)) }
    }

    actual fun replaceFromSyncPayload(payload: JsonObject) {
        val allSyncedKeys = listOf(
            showLoadingOverlayKey, showPlayerLoadingStatusKey, pauseOverlayEnabledKey,
            showParentalGuideKey, resizeModeKey, holdToSpeedEnabledKey, holdToSpeedValueKey,
            touchGesturesEnabledKey, externalPlayerEnabledKey, externalPlayerForwardSubtitlesKey,
            externalPlayerSendSkipSegmentsKey, externalPlayerIdKey, preferredAudioLanguageKey,
            secondaryPreferredAudioLanguageKey, preferredSubtitleLanguageKey,
            secondaryPreferredSubtitleLanguageKey, subtitleTextColorKey, subtitleAppearanceKey,
            assSubtitleStyleKey, subtitleBackgroundColorKey, subtitleOutlineColorKey,
            subtitleOutlineEnabledKey, subtitleOutlineWidthKey, subtitleBoldKey,
            subtitleFontSizeSpKey, subtitleBottomOffsetKey, subtitleStripSdhKey,
            subtitleUseForcedSubtitlesKey, subtitleShowOnlyPreferredLanguagesKey,
            streamReuseLastLinkEnabledKey, streamReuseLastLinkCacheHoursKey,
            androidPlaybackEngineKey, autoSwitchPlaybackEngineOnErrorKey,
            streamAutoPlayFallbackOnFailureKey, streamAutoPlayFallbackMaxSourcesKey,
            streamAutoPlayFallbackStartupTimeoutSecondsKey, androidLibmpvVideoOutputKey,
            androidLibmpvHardwareDecodingEnabledKey, androidLibmpvYuv420pEnabledKey,
            androidExoChaptersEnabledKey, chapterTitleEnabledKey, rememberAudioDelayPerDeviceKey,
            persistAudioAmplificationKey, audioAmplificationDbKey, downmixEnabledKey,
            audioOutputChannelsKey, maintainOriginalAudioOnDownmixKey, centerMixLevelDbKey,
            nightModeKey, decoderPriorityKey, mapDV7ToHevcKey, tunnelingEnabledKey,
            streamAutoPlayModeKey, streamAutoPlaySourceKey, streamAutoPlaySelectedAddonsKey,
            streamAutoPlaySelectedPluginsKey, streamAutoPlayRegexKey, streamAutoPlayTimeoutSecondsKey,
            skipIntroEnabledKey, autoSkipMovieCreditsKey, autoSkipSegmentTypesKey,
            autoSkipPostCreditsKey, animeSkipEnabledKey, animeSkipClientIdKey,
            introDbApiKeyKey, introSubmitEnabledKey, streamAutoPlayNextEpisodeEnabledKey,
            streamAutoPlayNextEpisodeFallbackEnabledKey, streamAutoPlayPreferBingeGroupKey,
            streamAutoPlayReuseBingeGroupKey, nextEpisodeThresholdModeKey,
            nextEpisodeThresholdPercentKey, nextEpisodeThresholdMinutesBeforeEndKey,
            preloadNextEpisodeSourcesKey, useLibassKey, libassRenderTypeKey,
            iosVideoOutputPresetKey, iosToneMappingModeKey, iosTargetPrimariesKey,
            iosTargetTransferKey, iosHardwareDecoderModeKey, iosAudioOutputModeKey,
            iosExtendedDynamicRangeEnabledKey, iosTargetColorspaceHintEnabledKey,
            iosHdrComputePeakEnabledKey, iosDebandEnabledKey, iosInterpolationEnabledKey,
            iosBrightnessKey, iosContrastKey, iosSaturationKey, iosGammaKey,
        )
        allSyncedKeys.forEach { store.remove(ProfileScopedKey.of(it)) }

        payload.decodeSyncBoolean(showLoadingOverlayKey)?.let(::saveShowLoadingOverlay)
        payload.decodeSyncBoolean(showPlayerLoadingStatusKey)?.let(::saveShowPlayerLoadingStatus)
        payload.decodeSyncBoolean(pauseOverlayEnabledKey)?.let(::savePauseOverlayEnabled)
        payload.decodeSyncBoolean(showParentalGuideKey)?.let(::saveShowParentalGuide)
        payload.decodeSyncString(resizeModeKey)?.let(::saveResizeMode)
        payload.decodeSyncBoolean(holdToSpeedEnabledKey)?.let(::saveHoldToSpeedEnabled)
        payload.decodeSyncFloat(holdToSpeedValueKey)?.let(::saveHoldToSpeedValue)
        payload.decodeSyncBoolean(touchGesturesEnabledKey)?.let(::saveTouchGesturesEnabled)
        payload.decodeSyncBoolean(externalPlayerEnabledKey)?.let(::saveExternalPlayerEnabled)
        payload.decodeSyncBoolean(externalPlayerForwardSubtitlesKey)?.let(::saveExternalPlayerForwardSubtitles)
        payload.decodeSyncBoolean(externalPlayerSendSkipSegmentsKey)?.let(::saveExternalPlayerSendSkipSegments)
        payload.decodeSyncString(externalPlayerIdKey)?.let(::saveExternalPlayerId)
        payload.decodeSyncString(preferredAudioLanguageKey)?.let(::savePreferredAudioLanguage)
        payload.decodeSyncString(secondaryPreferredAudioLanguageKey)?.let(::saveSecondaryPreferredAudioLanguage)
        payload.decodeSyncString(preferredSubtitleLanguageKey)?.let(::savePreferredSubtitleLanguage)
        payload.decodeSyncString(secondaryPreferredSubtitleLanguageKey)?.let(::saveSecondaryPreferredSubtitleLanguage)
        payload.decodeSyncString(subtitleTextColorKey)?.let(::saveSubtitleTextColor)
        payload.decodeSyncString(subtitleAppearanceKey)?.let(::saveSubtitleAppearance)
        payload.decodeSyncString(assSubtitleStyleKey)?.let(::saveAssSubtitleStyle)
        payload.decodeSyncString(subtitleBackgroundColorKey)?.let(::saveSubtitleBackgroundColor)
        payload.decodeSyncString(subtitleOutlineColorKey)?.let(::saveSubtitleOutlineColor)
        payload.decodeSyncBoolean(subtitleOutlineEnabledKey)?.let(::saveSubtitleOutlineEnabled)
        payload.decodeSyncInt(subtitleOutlineWidthKey)?.let(::saveSubtitleOutlineWidth)
        payload.decodeSyncBoolean(subtitleBoldKey)?.let(::saveSubtitleBold)
        payload.decodeSyncInt(subtitleFontSizeSpKey)?.let(::saveSubtitleFontSizeSp)
        payload.decodeSyncInt(subtitleBottomOffsetKey)?.let(::saveSubtitleBottomOffset)
        payload.decodeSyncBoolean(subtitleStripSdhKey)?.let(::saveSubtitleStripSdh)
        payload.decodeSyncBoolean(subtitleUseForcedSubtitlesKey)?.let(::saveSubtitleUseForcedSubtitles)
        payload.decodeSyncBoolean(subtitleShowOnlyPreferredLanguagesKey)?.let(::saveSubtitleShowOnlyPreferredLanguages)
        payload.decodeSyncBoolean(streamReuseLastLinkEnabledKey)?.let(::saveStreamReuseLastLinkEnabled)
        payload.decodeSyncInt(streamReuseLastLinkCacheHoursKey)?.let(::saveStreamReuseLastLinkCacheHours)
        payload.decodeSyncString(androidPlaybackEngineKey)?.let(::saveAndroidPlaybackEngine)
        payload.decodeSyncBoolean(autoSwitchPlaybackEngineOnErrorKey)?.let(::saveAutoSwitchPlaybackEngineOnError)
        payload.decodeSyncBoolean(streamAutoPlayFallbackOnFailureKey)?.let(::saveStreamAutoPlayFallbackOnFailure)
        payload.decodeSyncInt(streamAutoPlayFallbackMaxSourcesKey)?.let(::saveStreamAutoPlayFallbackMaxSources)
        payload.decodeSyncInt(streamAutoPlayFallbackStartupTimeoutSecondsKey)?.let(::saveStreamAutoPlayFallbackStartupTimeoutSeconds)
        payload.decodeSyncString(androidLibmpvVideoOutputKey)?.let(::saveAndroidLibmpvVideoOutput)
        payload.decodeSyncBoolean(androidLibmpvHardwareDecodingEnabledKey)?.let(::saveAndroidLibmpvHardwareDecodingEnabled)
        payload.decodeSyncBoolean(androidLibmpvYuv420pEnabledKey)?.let(::saveAndroidLibmpvYuv420pEnabled)
        payload.decodeSyncBoolean(androidExoChaptersEnabledKey)?.let(::saveAndroidExoChaptersEnabled)
        payload.decodeSyncBoolean(chapterTitleEnabledKey)?.let(::saveChapterTitleEnabled)
        payload.decodeSyncBoolean(rememberAudioDelayPerDeviceKey)?.let(::saveRememberAudioDelayPerDevice)
        payload.decodeSyncBoolean(persistAudioAmplificationKey)?.let(::savePersistAudioAmplification)
        payload.decodeSyncInt(audioAmplificationDbKey)?.let(::saveAudioAmplificationDb)
        payload.decodeSyncBoolean(downmixEnabledKey)?.let(::saveDownmixEnabled)
        payload.decodeSyncString(audioOutputChannelsKey)?.let(::saveAudioOutputChannels)
        payload.decodeSyncBoolean(maintainOriginalAudioOnDownmixKey)?.let(::saveMaintainOriginalAudioOnDownmix)
        payload.decodeSyncInt(centerMixLevelDbKey)?.let(::saveCenterMixLevelDb)
        payload.decodeSyncString(nightModeKey)?.let(::saveNightMode)
        payload.decodeSyncInt(decoderPriorityKey)?.let(::saveDecoderPriority)
        payload.decodeSyncBoolean(mapDV7ToHevcKey)?.let(::saveMapDV7ToHevc)
        payload.decodeSyncBoolean(tunnelingEnabledKey)?.let(::saveTunnelingEnabled)
        payload.decodeSyncString(streamAutoPlayModeKey)?.let(::saveStreamAutoPlayMode)
        payload.decodeSyncString(streamAutoPlaySourceKey)?.let(::saveStreamAutoPlaySource)
        payload.decodeSyncStringSet(streamAutoPlaySelectedAddonsKey)?.let(::saveStreamAutoPlaySelectedAddons)
        payload.decodeSyncStringSet(streamAutoPlaySelectedPluginsKey)?.let(::saveStreamAutoPlaySelectedPlugins)
        payload.decodeSyncString(streamAutoPlayRegexKey)?.let(::saveStreamAutoPlayRegex)
        payload.decodeSyncInt(streamAutoPlayTimeoutSecondsKey)?.let(::saveStreamAutoPlayTimeoutSeconds)
        payload.decodeSyncBoolean(skipIntroEnabledKey)?.let(::saveSkipIntroEnabled)
        payload.decodeSyncBoolean(autoSkipMovieCreditsKey)?.let(::saveAutoSkipMovieCredits)
        payload.decodeSyncStringSet(autoSkipSegmentTypesKey)?.let(::saveAutoSkipSegmentTypes)
        payload.decodeSyncBoolean(autoSkipPostCreditsKey)?.let(::saveAutoSkipPostCredits)
        payload.decodeSyncBoolean(animeSkipEnabledKey)?.let(::saveAnimeSkipEnabled)
        payload.decodeSyncString(animeSkipClientIdKey)?.let(::saveAnimeSkipClientId)
        payload.decodeSyncString(introDbApiKeyKey)?.let(::saveIntroDbApiKey)
        payload.decodeSyncBoolean(introSubmitEnabledKey)?.let(::saveIntroSubmitEnabled)
        payload.decodeSyncBoolean(streamAutoPlayNextEpisodeEnabledKey)?.let(::saveStreamAutoPlayNextEpisodeEnabled)
        payload.decodeSyncBoolean(streamAutoPlayNextEpisodeFallbackEnabledKey)?.let(::saveStreamAutoPlayNextEpisodeFallbackEnabled)
        payload.decodeSyncBoolean(streamAutoPlayPreferBingeGroupKey)?.let(::saveStreamAutoPlayPreferBingeGroup)
        payload.decodeSyncBoolean(streamAutoPlayReuseBingeGroupKey)?.let(::saveStreamAutoPlayReuseBingeGroup)
        payload.decodeSyncString(nextEpisodeThresholdModeKey)?.let(::saveNextEpisodeThresholdMode)
        payload.decodeSyncFloat(nextEpisodeThresholdPercentKey)?.let(::saveNextEpisodeThresholdPercent)
        payload.decodeSyncFloat(nextEpisodeThresholdMinutesBeforeEndKey)?.let(::saveNextEpisodeThresholdMinutesBeforeEnd)
        payload.decodeSyncBoolean(preloadNextEpisodeSourcesKey)?.let(::savePreloadNextEpisodeSources)
        payload.decodeSyncBoolean(useLibassKey)?.let(::saveUseLibass)
        payload.decodeSyncString(libassRenderTypeKey)?.let(::saveLibassRenderType)
        payload.decodeSyncString(iosVideoOutputPresetKey)?.let(::saveIosVideoOutputPreset)
        payload.decodeSyncString(iosToneMappingModeKey)?.let(::saveIosToneMappingMode)
        payload.decodeSyncString(iosTargetPrimariesKey)?.let(::saveIosTargetPrimaries)
        payload.decodeSyncString(iosTargetTransferKey)?.let(::saveIosTargetTransfer)
        payload.decodeSyncString(iosHardwareDecoderModeKey)?.let(::saveIosHardwareDecoderMode)
        payload.decodeSyncString(iosAudioOutputModeKey)?.let(::saveIosAudioOutputMode)
        payload.decodeSyncBoolean(iosExtendedDynamicRangeEnabledKey)?.let(::saveIosExtendedDynamicRangeEnabled)
        payload.decodeSyncBoolean(iosTargetColorspaceHintEnabledKey)?.let(::saveIosTargetColorspaceHintEnabled)
        payload.decodeSyncBoolean(iosHdrComputePeakEnabledKey)?.let(::saveIosHdrComputePeakEnabled)
        payload.decodeSyncBoolean(iosDebandEnabledKey)?.let(::saveIosDebandEnabled)
        payload.decodeSyncBoolean(iosInterpolationEnabledKey)?.let(::saveIosInterpolationEnabled)
        payload.decodeSyncInt(iosBrightnessKey)?.let(::saveIosBrightness)
        payload.decodeSyncInt(iosContrastKey)?.let(::saveIosContrast)
        payload.decodeSyncInt(iosSaturationKey)?.let(::saveIosSaturation)
        payload.decodeSyncInt(iosGammaKey)?.let(::saveIosGamma)
    }
}
