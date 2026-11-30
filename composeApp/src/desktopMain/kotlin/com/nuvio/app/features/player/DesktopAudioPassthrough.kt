package com.nuvio.app.features.player

import com.nuvio.app.core.storage.DesktopAppPaths
import com.nuvio.app.core.storage.DesktopKeyValueStore
import com.sun.jna.Pointer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class DesktopAudioDevice(
    val name: String,
    val description: String,
)

data class DesktopAudioPassthroughSettings(
    val wasapiExclusive: Boolean = false,
    val passthroughAll: Boolean = false,
    val ac3: Boolean = false,
    val eac3: Boolean = false,
    val dts: Boolean = false,
    val dtsHd: Boolean = false,
    val truehd: Boolean = false,
    val outputDevice: String = "auto",
    val audioDelayMs: Int = 0,
) {
    fun spdifCodecs(): String {
        if (passthroughAll) return "ac3,eac3,dts,dts-hd,truehd"
        return buildList {
            if (ac3) add("ac3")
            if (eac3) add("eac3")
            if (dts) add("dts")
            if (dtsHd) add("dts-hd")
            if (truehd) add("truehd")
        }.joinToString(",")
    }
}

object DesktopAudioPassthrough {
    private val store = DesktopKeyValueStore.forNamespace("desktop_audio")
    private val json = Json { ignoreUnknownKeys = true }

    private const val KEY_WASAPI_EXCLUSIVE = "wasapi_exclusive"
    private const val KEY_PASSTHROUGH_ALL = "passthrough_all"
    private const val KEY_AC3 = "passthrough_ac3"
    private const val KEY_EAC3 = "passthrough_eac3"
    private const val KEY_DTS = "passthrough_dts"
    private const val KEY_DTS_HD = "passthrough_dts_hd"
    private const val KEY_TRUEHD = "passthrough_truehd"
    private const val KEY_OUTPUT_DEVICE = "output_device"
    private const val KEY_AUDIO_DELAY_MS = "audio_delay_ms"

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<DesktopAudioPassthroughSettings> = _settings.asStateFlow()

    private fun loadSettings(): DesktopAudioPassthroughSettings = DesktopAudioPassthroughSettings(
        wasapiExclusive = store.getBoolean(KEY_WASAPI_EXCLUSIVE, false),
        passthroughAll = store.getBoolean(KEY_PASSTHROUGH_ALL, false),
        ac3 = store.getBoolean(KEY_AC3, false),
        eac3 = store.getBoolean(KEY_EAC3, false),
        dts = store.getBoolean(KEY_DTS, false),
        dtsHd = store.getBoolean(KEY_DTS_HD, false),
        truehd = store.getBoolean(KEY_TRUEHD, false),
        outputDevice = store.getString(KEY_OUTPUT_DEVICE, "auto").ifBlank { "auto" },
        audioDelayMs = store.getInt(KEY_AUDIO_DELAY_MS, 0),
    )

    fun update(transform: (DesktopAudioPassthroughSettings) -> DesktopAudioPassthroughSettings) {
        val next = transform(_settings.value)
        store.putBoolean(KEY_WASAPI_EXCLUSIVE, next.wasapiExclusive)
        store.putBoolean(KEY_PASSTHROUGH_ALL, next.passthroughAll)
        store.putBoolean(KEY_AC3, next.ac3)
        store.putBoolean(KEY_EAC3, next.eac3)
        store.putBoolean(KEY_DTS, next.dts)
        store.putBoolean(KEY_DTS_HD, next.dtsHd)
        store.putBoolean(KEY_TRUEHD, next.truehd)
        store.putString(KEY_OUTPUT_DEVICE, next.outputDevice.ifBlank { "auto" })
        store.putInt(KEY_AUDIO_DELAY_MS, next.audioDelayMs)
        _settings.value = next
    }

    internal fun defaultAudioOutputDriver(): String =
        if (DesktopAppPaths.isWindows) "wasapi" else "pipewire,pulse,alsa"

    fun enumerateWasapiDevices(): List<DesktopAudioDevice> {
        val defaultLabel = if (DesktopAppPaths.isWindows) "Default (WASAPI Auto)" else "Default (Auto)"
        if (!LibMpv.isAvailable) return listOf(DesktopAudioDevice("auto", defaultLabel))
        val lib = LibMpv.native()
        val mpv = lib.mpv_create() ?: return listOf(DesktopAudioDevice("auto", defaultLabel))
        return try {
            LibMpv.setOptionString(mpv, "vo", "null")
            LibMpv.setOptionString(mpv, "ao", defaultAudioOutputDriver())
            LibMpv.setOptionString(mpv, "vid", "no")
            if (lib.mpv_initialize(mpv) < 0) {
                return listOf(DesktopAudioDevice("auto", defaultLabel))
            }
            val rawJson = LibMpv.getPropertyString(mpv, "audio-device-list")
            if (rawJson.isNullOrBlank()) {
                return listOf(DesktopAudioDevice("auto", defaultLabel))
            }
            val parsed = runCatching { json.decodeFromString<List<DesktopAudioDevice>>(rawJson) }
                .getOrDefault(emptyList())
            val filtered = parsed.filter {
                if (DesktopAppPaths.isWindows) {
                    it.name == "auto" || it.name.startsWith("wasapi/", ignoreCase = true)
                } else {
                    it.name == "auto" ||
                        it.name.startsWith("pipewire/", ignoreCase = true) ||
                        it.name.startsWith("pulse/", ignoreCase = true) ||
                        it.name.startsWith("alsa/", ignoreCase = true)
                }
            }
            filtered.ifEmpty { listOf(DesktopAudioDevice("auto", defaultLabel)) }
        } finally {
            lib.mpv_terminate_destroy(mpv)
        }
    }

    fun applyToMpv(
        mpvHandle: Pointer,
        reloadAo: Boolean = false,
        config: DesktopAudioPassthroughSettings = _settings.value,
    ) {
        LibMpv.setPropertyString(mpvHandle, "ao", defaultAudioOutputDriver())
        if (DesktopAppPaths.isWindows) {
            LibMpv.setPropertyString(mpvHandle, "audio-exclusive", if (config.wasapiExclusive) "yes" else "no")
        }
        LibMpv.setPropertyString(mpvHandle, "audio-spdif", config.spdifCodecs())
        LibMpv.setPropertyString(mpvHandle, "audio-channels", "auto-safe")
        LibMpv.setPropertyString(mpvHandle, "audio-device", config.outputDevice.ifBlank { "auto" })
        LibMpv.setPropertyString(mpvHandle, "audio-delay", (config.audioDelayMs / 1000.0).toString())
        if (reloadAo) {
            LibMpv.command(mpvHandle, "ao-reload")
        }
    }
}
