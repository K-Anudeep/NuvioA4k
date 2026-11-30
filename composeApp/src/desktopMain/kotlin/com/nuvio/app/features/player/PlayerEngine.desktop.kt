package com.nuvio.app.features.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.sun.jna.Pointer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt
import kotlin.math.roundToLong

internal object DesktopActiveMpvAudio {
    @Volatile
    var activeMpv: Pointer? = null

    private val lock = Any()
    private val _audioLevel = MutableStateFlow(PlayerAudioLevel(fraction = 1f, isMuted = false))
    val audioLevel: StateFlow<PlayerAudioLevel> = _audioLevel.asStateFlow()

    @Volatile
    private var lastNonZeroFraction: Float = 1f

    fun attach(mpv: Pointer) {
        val current = _audioLevel.value
        val mpvPercent = (current.fraction.coerceIn(0f, 1f) * 100f).roundToInt()
        synchronized(lock) {
            activeMpv = mpv
            LibMpv.setPropertyString(mpv, "volume", mpvPercent.toString())
            LibMpv.setPropertyString(mpv, "mute", if (current.isMuted) "yes" else "no")
        }
    }

    fun currentVolume(): PlayerAudioLevel? {
        val handle = activeMpv ?: return null
        val level = synchronized(lock) {
            val vol = LibMpv.getPropertyString(handle, "volume")?.toDoubleOrNull() ?: 100.0
            val muted = LibMpv.getPropertyString(handle, "mute") == "yes"
            PlayerAudioLevel(
                fraction = (vol / 100.0).toFloat().coerceIn(0f, 1f),
                isMuted = muted,
            )
        }
        if (!level.isMuted && level.fraction > 0.01f) {
            lastNonZeroFraction = level.fraction
        }
        _audioLevel.value = level
        return level
    }

    fun setVolume(level: Float): PlayerAudioLevel? {
        val handle = activeMpv ?: return null
        if (!level.isFinite()) return null
        val clamped = level.coerceIn(0f, 1f)
        if (clamped > 0.01f) {
            lastNonZeroFraction = clamped
        }
        val mpvPercent = (clamped * 100f).roundToInt()
        val muted = mpvPercent <= 0
        synchronized(lock) {
            LibMpv.setPropertyString(handle, "volume", mpvPercent.toString())
            LibMpv.setPropertyString(handle, "mute", if (muted) "yes" else "no")
        }
        return PlayerAudioLevel(fraction = clamped, isMuted = muted).also {
            _audioLevel.value = it
        }
    }

    fun toggleMute(): PlayerAudioLevel? {
        val handle = activeMpv ?: return null
        val result = synchronized(lock) {
            val wasMuted = LibMpv.getPropertyString(handle, "mute") == "yes"
            val currentVol = (LibMpv.getPropertyString(handle, "volume")?.toDoubleOrNull() ?: 100.0) / 100.0
            if (wasMuted || currentVol <= 0.001) {
                val restored = lastNonZeroFraction.coerceIn(0.05f, 1f)
                val restoredPercent = (restored * 100f).roundToInt()
                LibMpv.setPropertyString(handle, "volume", restoredPercent.toString())
                LibMpv.setPropertyString(handle, "mute", "no")
                PlayerAudioLevel(fraction = restored, isMuted = false)
            } else {
                lastNonZeroFraction = currentVol.toFloat().coerceIn(0.05f, 1f)
                LibMpv.setPropertyString(handle, "mute", "yes")
                PlayerAudioLevel(fraction = currentVol.toFloat().coerceIn(0f, 1f), isMuted = true)
            }
        }
        _audioLevel.value = result
        return result
    }
}

private class DesktopMpvPlayerController(
    private val mpv: Pointer,
    private val sourceUrl: String,
    private val sourceAudioUrl: String?,
    private val sourceHeaders: Map<String, String>,
    private val externalSubtitles: List<com.nuvio.app.features.streams.StreamSubtitle>,
) : PlayerEngineController {

    private data class MpvTrackEntry(
        val id: Int,
        val type: String,
        val title: String?,
        val lang: String?,
        val codec: String?,
        val selected: Boolean,
        val forced: Boolean,
        val external: Boolean,
        val externalFilename: String?,
    )

    private val lock = Any()
    private val externalSubtitleIds = mutableListOf<Int>()

    @Volatile
    var isFileLoaded: Boolean = false

    @Volatile
    var isOpening: Boolean = true

    @Volatile
    var isEnded: Boolean = false

    override val supportsAssStyleCustomization: Boolean = true
    override val rendersAssNatively: Boolean = true
    override val supportsAudioDelay: Boolean = true
    override val supportsAudioAmplification: Boolean = true
    override val supportsNightMode: Boolean = true

    override fun play() {
        synchronized(lock) {
            if (isEnded) {
                LibMpv.setPropertyString(mpv, "time-pos", "0")
                isEnded = false
            }
            LibMpv.setPropertyString(mpv, "pause", "no")
        }
    }

    override fun pause() {
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "pause", "yes")
        }
    }

    override fun seekTo(positionMs: Long) {
        val seconds = (positionMs.coerceAtLeast(0L) / 1000.0).toString()
        synchronized(lock) {
            isEnded = false
            LibMpv.command(mpv, "seek", seconds, "absolute")
        }
    }

    override fun seekBy(offsetMs: Long) {
        val seconds = (offsetMs / 1000.0).toString()
        synchronized(lock) {
            isEnded = false
            LibMpv.command(mpv, "seek", seconds, "relative")
        }
    }

    override fun retry() {
        loadMedia(startPositionMs = currentPositionMs().coerceAtLeast(0L))
    }

    fun loadMedia(startPositionMs: Long = 0L) {
        synchronized(lock) {
            isOpening = true
            isFileLoaded = false
            isEnded = false
            applyHeaders()
            if (startPositionMs > 0L) {
                LibMpv.setPropertyString(mpv, "start", (startPositionMs / 1000.0).toString())
            } else {
                LibMpv.setPropertyString(mpv, "start", "none")
            }
            LibMpv.command(mpv, "loadfile", sourceUrl, "replace")
            sourceAudioUrl?.takeIf { it.isNotBlank() }?.let { audioUrl ->
                LibMpv.command(mpv, "audio-add", audioUrl, "select")
            }
            externalSubtitles.forEach { sub ->
                if (sub.url.isNotBlank()) {
                    LibMpv.command(mpv, "sub-add", sub.url, "auto", sub.language)
                }
            }
        }
    }

    private fun applyHeaders() {
        val sanitized = sanitizePlaybackHeaders(sourceHeaders)
        if (sanitized.isEmpty()) return
        val ua = sanitized.entries.firstOrNull { it.key.equals("User-Agent", ignoreCase = true) }?.value
        if (!ua.isNullOrBlank()) {
            LibMpv.setPropertyString(mpv, "user-agent", ua)
        }
        val referer = sanitized.entries.firstOrNull { it.key.equals("Referer", ignoreCase = true) }?.value
        if (!referer.isNullOrBlank()) {
            LibMpv.setPropertyString(mpv, "referrer", referer)
        }
        val extraHeaders = sanitized.entries
            .filterNot {
                it.key.equals("User-Agent", ignoreCase = true) ||
                    it.key.equals("Referer", ignoreCase = true)
            }
            .map { "${it.key}: ${it.value}" }
        if (extraHeaders.isNotEmpty()) {
            LibMpv.setPropertyString(mpv, "http-header-fields", extraHeaders.joinToString(","))
        }
    }

    override fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 4.0f)
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "speed", clamped.toString())
        }
    }

    override fun setMuted(muted: Boolean) {
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "mute", if (muted) "yes" else "no")
        }
    }

    override fun getAudioTracks(): List<AudioTrack> {
        val tracks = readTracks().filter { it.type == "audio" }
        return tracks.mapIndexed { index, track ->
            AudioTrack(
                index = index,
                id = track.id.toString(),
                label = track.title?.takeIf { it.isNotBlank() }
                    ?: track.lang?.takeIf { it.isNotBlank() }
                    ?: "Audio ${index + 1}",
                language = track.lang,
                isSelected = track.selected,
            )
        }
    }

    override fun getSubtitleTracks(): List<SubtitleTrack> {
        val tracks = readTracks().filter { it.type == "sub" }
        return tracks.mapIndexed { index, track ->
            SubtitleTrack(
                index = index,
                id = track.id.toString(),
                label = track.title?.takeIf { it.isNotBlank() }
                    ?: track.lang?.takeIf { it.isNotBlank() }
                    ?: "Subtitle ${index + 1}",
                language = track.lang,
                isSelected = track.selected,
                isForced = track.forced,
                formatBadge = subtitleFormatBadgeForCodec(track.codec),
            )
        }
    }

    override fun applyAudioLanguagePreferences(languages: List<String>) {
        val alang = languages.filter { it.isNotBlank() }.joinToString(",")
        if (alang.isNotBlank()) {
            synchronized(lock) {
                LibMpv.setPropertyString(mpv, "alang", alang)
            }
        }
    }

    override fun selectAudioTrack(index: Int) {
        val tracks = readTracks().filter { it.type == "audio" }
        val target = tracks.getOrNull(index) ?: return
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "aid", target.id.toString())
        }
    }

    override fun selectSubtitleTrack(index: Int) {
        if (index < 0) {
            synchronized(lock) {
                LibMpv.setPropertyString(mpv, "sid", "no")
            }
            return
        }
        val tracks = readTracks().filter { it.type == "sub" }
        val target = tracks.getOrNull(index) ?: return
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "sid", target.id.toString())
        }
    }

    override fun setSubtitleUri(url: String) {
        if (url.isBlank()) return
        synchronized(lock) {
            val beforeIds = readTracks().filter { it.type == "sub" }.map { it.id }.toSet()
            LibMpv.command(mpv, "sub-add", url, "select")
            val afterIds = readTracks().filter { it.type == "sub" }.map { it.id }
            afterIds.filter { it !in beforeIds }.forEach { externalSubtitleIds.add(it) }
        }
    }

    override fun clearExternalSubtitle() {
        synchronized(lock) {
            externalSubtitleIds.toList().forEach { id ->
                LibMpv.command(mpv, "sub-remove", id.toString())
            }
            externalSubtitleIds.clear()
        }
    }

    override fun clearExternalSubtitleAndSelect(trackIndex: Int) {
        clearExternalSubtitle()
        selectSubtitleTrack(trackIndex)
    }

    override fun applySubtitleStyle(style: SubtitleStyleState) {
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "sub-font-size", (style.fontSizeSp * 2).coerceIn(16, 120).toString())
            LibMpv.setPropertyString(mpv, "sub-color", style.textColor.toMpvColorString())
            LibMpv.setPropertyString(mpv, "sub-back-color", style.backgroundColor.toMpvColorString())
            LibMpv.setPropertyString(
                mpv,
                "sub-border-color",
                if (style.outlineEnabled) style.outlineColor.toMpvColorString() else "#00000000",
            )
            LibMpv.setPropertyString(
                mpv,
                "sub-border-size",
                if (style.outlineEnabled) style.outlineWidth.toString() else "0",
            )
            LibMpv.setPropertyString(mpv, "sub-bold", if (style.bold) "yes" else "no")
            val pos = (100 - style.bottomOffset.coerceIn(0, 80)).coerceIn(20, 100)
            LibMpv.setPropertyString(mpv, "sub-pos", pos.toString())
            LibMpv.setPropertyString(
                mpv,
                "sub-ass-override",
                if (style.appearance.customizeAss) "force" else "yes",
            )
            if (style.appearance.shadowEnabled) {
                val shadowAlpha = ((style.appearance.shadowOpacity.coerceIn(0, 100) / 100.0) * 255).toInt()
                    .toString(16).padStart(2, '0').uppercase()
                LibMpv.setPropertyString(mpv, "sub-shadow-color", "#${shadowAlpha}000000")
                LibMpv.setPropertyString(mpv, "sub-shadow-offset", style.appearance.shadowSize.toString())
            } else {
                LibMpv.setPropertyString(mpv, "sub-shadow-offset", "0")
            }
        }
    }

    override fun applySubtitlePreferences(
        preferredLanguage: String,
        secondaryPreferredLanguage: String?,
        useForcedSubtitles: Boolean,
        autoSelectionApplied: Boolean,
        hasActiveSubtitle: Boolean,
        useCustomSubtitles: Boolean,
    ) {
        val langs = listOfNotNull(
            preferredLanguage.takeIf { it.isNotBlank() },
            secondaryPreferredLanguage?.takeIf { it.isNotBlank() },
        ).joinToString(",")
        synchronized(lock) {
            if (langs.isNotBlank()) {
                LibMpv.setPropertyString(mpv, "slang", langs)
            }
            LibMpv.setPropertyString(mpv, "sub-auto", if (useForcedSubtitles) "fuzzy" else "no")
        }
    }

    override fun setSubtitleDelayMs(delayMs: Int) {
        val clamped = delayMs.coerceIn(SUBTITLE_DELAY_MIN_MS, SUBTITLE_DELAY_MAX_MS)
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "sub-delay", (clamped / 1000.0).toString())
        }
    }

    override fun setAudioDelayMs(delayMs: Int) {
        val clamped = delayMs.coerceIn(AUDIO_DELAY_MIN_MS, AUDIO_DELAY_MAX_MS)
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "audio-delay", (clamped / 1000.0).toString())
        }
    }

    override fun setAudioAmplificationDb(db: Int) {
        val gain = audioAmplificationGain(db)
        val volumePercent = (gain * 100.0).coerceIn(0.0, 400.0)
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "volume", volumePercent.toString())
        }
    }

    override fun setNightMode(mode: NightMode) {
        val filter = when (mode) {
            NightMode.OFF -> ""
            NightMode.LIGHT -> "lavfi=[acompressor=threshold=-18dB:ratio=3:attack=10:release=120:makeup=3dB]"
            NightMode.MEDIUM -> "lavfi=[acompressor=threshold=-22dB:ratio=5:attack=8:release=150:makeup=5dB]"
            NightMode.STRONG -> "lavfi=[acompressor=threshold=-26dB:ratio=8:attack=5:release=180:makeup=7dB]"
        }
        synchronized(lock) {
            LibMpv.setPropertyString(mpv, "af", filter)
        }
    }

    override suspend fun getMediaInfo(): PlayerMediaInfo = withContext(Dispatchers.IO) {
        synchronized(lock) {
            mpvMediaInfo { prop -> LibMpv.getPropertyString(mpv, prop) }
        }
    }

    override suspend fun getChapters(): List<PlayerChapter> = withContext(Dispatchers.IO) {
        synchronized(lock) {
            mpvChapters { prop -> LibMpv.getPropertyString(mpv, prop) }
        }
    }

    fun currentPositionMs(): Long = synchronized(lock) {
        ((LibMpv.getPropertyString(mpv, "time-pos")?.toDoubleOrNull() ?: 0.0) * 1000.0).roundToLong()
            .coerceAtLeast(0L)
    }

    fun readSnapshot(): PlayerPlaybackSnapshot = synchronized(lock) {
        val paused = LibMpv.getPropertyString(mpv, "pause") == "yes"
        val coreIdle = LibMpv.getPropertyString(mpv, "core-idle") == "yes"
        val eofReached = LibMpv.getPropertyString(mpv, "eof-reached") == "yes"
        val durationMs = ((LibMpv.getPropertyString(mpv, "duration")?.toDoubleOrNull() ?: 0.0) * 1000.0)
            .roundToLong().coerceAtLeast(0L)
        val positionMs = ((LibMpv.getPropertyString(mpv, "time-pos")?.toDoubleOrNull() ?: 0.0) * 1000.0)
            .roundToLong().coerceAtLeast(0L)
        val cacheDurationSec = LibMpv.getPropertyString(mpv, "demuxer-cache-duration")?.toDoubleOrNull() ?: 0.0
        val bufferedPositionMs = (positionMs + (cacheDurationSec * 1000.0).roundToLong()).coerceAtLeast(positionMs)
        val speed = LibMpv.getPropertyString(mpv, "speed")?.toFloatOrNull() ?: 1f
        val videoW = LibMpv.getPropertyString(mpv, "video-params/w")?.toIntOrNull() ?: 0
        val videoH = LibMpv.getPropertyString(mpv, "video-params/h")?.toIntOrNull() ?: 0
        if (durationMs > 0L || positionMs > 0L || videoW > 0) {
            isOpening = false
            isFileLoaded = true
        }

        PlayerPlaybackSnapshot(
            isLoading = isOpening || (!paused && coreIdle && !eofReached && !isEnded),
            isOpening = isOpening,
            isPlaying = !paused && !coreIdle && !eofReached && !isEnded,
            isEnded = isEnded || eofReached,
            durationMs = durationMs,
            positionMs = positionMs,
            bufferedPositionMs = bufferedPositionMs,
            playbackSpeed = speed,
            videoWidth = videoW,
            videoHeight = videoH,
        )
    }

    private fun readTracks(): List<MpvTrackEntry> = synchronized(lock) {
        val count = LibMpv.getPropertyString(mpv, "track-list/count")?.toIntOrNull() ?: return emptyList()
        (0 until count).mapNotNull { i ->
            val id = LibMpv.getPropertyString(mpv, "track-list/$i/id")?.toIntOrNull() ?: return@mapNotNull null
            val type = LibMpv.getPropertyString(mpv, "track-list/$i/type") ?: return@mapNotNull null
            MpvTrackEntry(
                id = id,
                type = type,
                title = LibMpv.getPropertyString(mpv, "track-list/$i/title"),
                lang = LibMpv.getPropertyString(mpv, "track-list/$i/lang"),
                codec = LibMpv.getPropertyString(mpv, "track-list/$i/codec"),
                selected = LibMpv.getPropertyString(mpv, "track-list/$i/selected") == "yes",
                forced = LibMpv.getPropertyString(mpv, "track-list/$i/forced") == "yes",
                external = LibMpv.getPropertyString(mpv, "track-list/$i/external") == "yes",
                externalFilename = LibMpv.getPropertyString(mpv, "track-list/$i/external-filename"),
            )
        }
    }
}

private fun Color.toMpvColorString(): String = toStorageHexString()

@Composable
actual fun PlatformPlayerSurface(
    sourceUrl: String,
    sourceAudioUrl: String?,
    sourceHeaders: Map<String, String>,
    sourceResponseHeaders: Map<String, String>,
    externalSubtitles: List<com.nuvio.app.features.streams.StreamSubtitle>,
    streamType: String?,
    useYoutubeChunkedPlayback: Boolean,
    modifier: Modifier,
    playWhenReady: Boolean,
    initialPositionMs: Long?,
    initialPositionRequestKey: String?,
    resizeMode: PlayerResizeMode,
    playbackEngine: AndroidPlaybackEngine?,
    useNativeController: Boolean,
    onInitialPositionHandled: (key: String, handled: Boolean) -> Unit,
    onControllerReady: (PlayerEngineController) -> Unit,
    onSnapshot: (PlayerPlaybackSnapshot) -> Unit,
    onError: (String?) -> Unit,
) {
    val latestOnControllerReady by rememberUpdatedState(onControllerReady)
    val latestOnSnapshot by rememberUpdatedState(onSnapshot)
    val latestOnError by rememberUpdatedState(onError)
    val latestOnInitialPosHandled by rememberUpdatedState(onInitialPositionHandled)

    val mpvSession = remember(sourceUrl, sourceAudioUrl) {
        if (!LibMpv.isAvailable) {
            null
        } else {
            runCatching {
                val lib = LibMpv.native()
                val handle = lib.mpv_create() ?: error("mpv_create returned null")
                LibMpv.setOptionString(handle, "vo", "libmpv")
                LibMpv.setOptionString(handle, "hwdec", "auto-copy")
                LibMpv.setOptionString(handle, "keep-open", "yes")
                LibMpv.setOptionString(handle, "volume-max", "400")
                LibMpv.setOptionString(handle, "sub-ass", "yes")
                LibMpv.setOptionString(handle, "demuxer-max-bytes", "64MiB")
                LibMpv.setOptionString(handle, "demuxer-max-back-bytes", "20MiB")
                LibMpv.setOptionString(handle, "pause", if (playWhenReady) "no" else "yes")
                DesktopAudioPassthrough.applyToMpv(handle, reloadAo = false)
                val initialShaders = DesktopAnime4kState.buildShaderList()
                if (initialShaders.isNotBlank()) {
                    LibMpv.setOptionString(handle, "glsl-shaders", initialShaders)
                }
                val initRc = lib.mpv_initialize(handle)
                if (initRc < 0) {
                    lib.mpv_terminate_destroy(handle)
                    error("mpv_initialize failed: ${LibMpv.errorString(initRc)}")
                }
                val renderer = DesktopMpvRenderer(handle).apply { start() }
                val controller = DesktopMpvPlayerController(
                    mpv = handle,
                    sourceUrl = sourceUrl,
                    sourceAudioUrl = sourceAudioUrl,
                    sourceHeaders = sourceHeaders,
                    externalSubtitles = externalSubtitles,
                )
                Triple(handle, renderer, controller)
            }.onFailure { err ->
                latestOnError(err.message ?: "Failed to initialize libmpv")
            }.getOrNull()
        }
    }

    if (mpvSession == null) {
        LaunchedEffect(Unit) {
            if (!LibMpv.isAvailable) {
                val prefix = if (com.nuvio.app.core.storage.DesktopAppPaths.isWindows) {
                    "libmpv-2.dll not found or failed to load"
                } else {
                    "libmpv not found or failed to load (install mpv / libmpv2)"
                }
                latestOnError("$prefix: ${LibMpv.loadError?.message ?: "unknown error"}")
            }
        }
        Box(modifier = modifier.fillMaxSize().background(Color.Black))
        return
    }

    val (mpvHandle, renderer, controller) = mpvSession

    DisposableEffect(mpvHandle) {
        val running = AtomicBoolean(true)

        val eventThread = Thread({
            val lib = LibMpv.native()
            while (running.get()) {
                val event = lib.mpv_wait_event(mpvHandle, 0.2) ?: continue
                when (event.event_id) {
                    LibMpv.MPV_EVENT_SHUTDOWN -> break
                    LibMpv.MPV_EVENT_FILE_LOADED -> {
                        controller.isOpening = false
                        controller.isFileLoaded = true
                        controller.isEnded = false
                    }
                    LibMpv.MPV_EVENT_PLAYBACK_RESTART -> {
                        controller.isOpening = false
                    }
                    LibMpv.MPV_EVENT_END_FILE -> {
                        val endData = event.data?.let { MpvEventEndFile(it) }
                        when (endData?.reason) {
                            LibMpv.MPV_END_FILE_REASON_EOF -> {
                                controller.isEnded = true
                                controller.isOpening = false
                            }
                            LibMpv.MPV_END_FILE_REASON_ERROR -> {
                                controller.isOpening = false
                                latestOnError(LibMpv.errorString(endData.error))
                            }
                        }
                    }
                }
            }
        }, "Nuvio-libmpv-events").apply {
            isDaemon = true
            start()
        }

        controller.loadMedia(startPositionMs = initialPositionMs ?: 0L)
        DesktopActiveMpvAudio.attach(mpvHandle)

        onDispose {
            if (DesktopActiveMpvAudio.activeMpv === mpvHandle) {
                DesktopActiveMpvAudio.activeMpv = null
            }
            running.set(false)
            runCatching { LibMpv.native().mpv_wakeup(mpvHandle) }
            eventThread.join(1_500L)
            renderer.stop()
            runCatching { LibMpv.native().mpv_terminate_destroy(mpvHandle) }
        }
    }

    // Emit controller ready after BindPlayerRuntimeEffects' LaunchedEffect resets playerController = null.
    LaunchedEffect(mpvHandle) {
        kotlinx.coroutines.yield()
        latestOnControllerReady(controller)
    }

    // Handle initialPositionRequestKey callback once file is loaded.
    LaunchedEffect(mpvHandle, initialPositionRequestKey) {
        val key = initialPositionRequestKey ?: return@LaunchedEffect
        while (isActive && !controller.isFileLoaded) {
            delay(50L)
        }
        if (isActive && controller.isFileLoaded) {
            if (initialPositionMs != null && initialPositionMs > 0L) {
                controller.seekTo(initialPositionMs)
            }
            latestOnInitialPosHandled(key, true)
        }
    }

    // Live-react to Anime4K preset changes.
    LaunchedEffect(mpvHandle) {
        DesktopAnime4kState.activePreset.collectLatest { preset ->
            val shaderList = DesktopAnime4kState.buildShaderList(preset)
            LibMpv.setPropertyString(mpvHandle, "glsl-shaders", shaderList)
        }
    }

    // Live-react to WASAPI audio passthrough & device changes.
    LaunchedEffect(mpvHandle) {
        var first = true
        DesktopAudioPassthrough.settings.collectLatest { audioSettings ->
            if (first) {
                first = false
            } else {
                DesktopAudioPassthrough.applyToMpv(mpvHandle, reloadAo = true, config = audioSettings)
            }
        }
    }

    // Snapshot polling loop.
    LaunchedEffect(mpvHandle) {
        var lastSnapshot: PlayerPlaybackSnapshot? = null
        while (isActive) {
            val snapshot = withContext(Dispatchers.IO) { controller.readSnapshot() }
            if (snapshot != lastSnapshot) {
                lastSnapshot = snapshot
                latestOnSnapshot(snapshot)
            }
            delay(if (snapshot.isPlaying || snapshot.isLoading) 250L else 500L)
        }
    }

    val frameState = remember(renderer) { mutableStateOf<DesktopVideoFrame?>(null) }
    LaunchedEffect(renderer) {
        renderer.frameBitmap.collect { frameState.value = it }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .clipToBounds()
            .onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) {
                    renderer.setViewportSize(size.width, size.height)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val currentFrame = frameState.value ?: return@Canvas
            @Suppress("UNUSED_VARIABLE")
            val frameTick = currentFrame.frameId
            val srcW = currentFrame.width.toFloat()
            val srcH = currentFrame.height.toFloat()
            val dstW = size.width
            val dstH = size.height
            if (srcW <= 0f || srcH <= 0f || dstW <= 0f || dstH <= 0f) return@Canvas

            val (drawW, drawH) = when (resizeMode) {
                PlayerResizeMode.Fit -> {
                    val scale = minOf(dstW / srcW, dstH / srcH)
                    (srcW * scale).roundToInt() to (srcH * scale).roundToInt()
                }
                PlayerResizeMode.Fill -> {
                    dstW.roundToInt() to dstH.roundToInt()
                }
                PlayerResizeMode.Zoom -> {
                    val scale = maxOf(dstW / srcW, dstH / srcH)
                    (srcW * scale).roundToInt() to (srcH * scale).roundToInt()
                }
            }
            val offsetX = ((dstW - drawW) / 2f).roundToInt()
            val offsetY = ((dstH - drawH) / 2f).roundToInt()

            drawImage(
                image = currentFrame.bitmap,
                dstOffset = IntOffset(offsetX, offsetY),
                dstSize = IntSize(drawW.coerceAtLeast(1), drawH.coerceAtLeast(1)),
                filterQuality = FilterQuality.Medium,
            )
        }
    }
}
