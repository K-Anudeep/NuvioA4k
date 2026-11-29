package com.nuvio.app.features.player

import com.nuvio.app.core.storage.DesktopAppPaths
import com.nuvio.app.core.storage.DesktopKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

enum class DesktopAnime4kPreset(
    val label: String,
    val description: String,
    val shaderFiles: List<String>,
) {
    Off(
        label = "Off",
        description = "No Anime4K shaders",
        shaderFiles = emptyList(),
    ),
    ModeAHq(
        label = "Mode A (HQ)",
        description = "Optimized for 1080p anime (restore + upscale)",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_VL.glsl",
            "Anime4K_Upscale_CNN_x2_VL.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
        ),
    ),
    ModeBHq(
        label = "Mode B (HQ)",
        description = "Optimized for 720p anime (soft restore + upscale)",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_Soft_VL.glsl",
            "Anime4K_Upscale_CNN_x2_VL.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
        ),
    ),
    ModeCHq(
        label = "Mode C (HQ)",
        description = "Upscale + denoise for compressed/480p anime",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_VL.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
        ),
    ),
    ModeAAHq(
        label = "Mode A+A (HQ)",
        description = "Heavy perceptual restoration + upscale",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_VL.glsl",
            "Anime4K_Upscale_CNN_x2_VL.glsl",
            "Anime4K_Restore_CNN_M.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
            "Anime4K_Restore_CNN_S.glsl",
        ),
    ),
    ModeBBHq(
        label = "Mode B+B (HQ)",
        description = "Double soft restore + upscale",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_Soft_VL.glsl",
            "Anime4K_Upscale_CNN_x2_VL.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Restore_CNN_Soft_M.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
        ),
    ),
    ModeCAHq(
        label = "Mode C+A (HQ)",
        description = "Denoise + upscale + secondary restore",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_VL.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Restore_CNN_M.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
        ),
    ),
    ModeAFast(
        label = "Mode A (Fast)",
        description = "Lightweight Mode A for lower-power GPUs",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_M.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_S.glsl",
        ),
    ),
    ModeBFast(
        label = "Mode B (Fast)",
        description = "Lightweight Mode B for lower-power GPUs",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_Soft_M.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_S.glsl",
        ),
    ),
    ModeCFast(
        label = "Mode C (Fast)",
        description = "Lightweight Mode C for lower-power GPUs",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_M.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_S.glsl",
        ),
    ),
    ModeAAFast(
        label = "Mode A+A (Fast)",
        description = "Lightweight Mode A+A for lower-power GPUs",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_M.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
            "Anime4K_Restore_CNN_S.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Upscale_CNN_x2_S.glsl",
        ),
    ),
    ModeBBFast(
        label = "Mode B+B (Fast)",
        description = "Lightweight Mode B+B for lower-power GPUs",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Restore_CNN_Soft_M.glsl",
            "Anime4K_Upscale_CNN_x2_M.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Restore_CNN_Soft_S.glsl",
            "Anime4K_Upscale_CNN_x2_S.glsl",
        ),
    ),
    ModeCAFast(
        label = "Mode C+A (Fast)",
        description = "Lightweight Mode C+A for lower-power GPUs",
        shaderFiles = listOf(
            "Anime4K_Clamp_Highlights.glsl",
            "Anime4K_Upscale_Denoise_CNN_x2_M.glsl",
            "Anime4K_AutoDownscalePre_x2.glsl",
            "Anime4K_AutoDownscalePre_x4.glsl",
            "Anime4K_Restore_CNN_S.glsl",
            "Anime4K_Upscale_CNN_x2_S.glsl",
        ),
    );

    companion object {
        fun fromStoredName(name: String?): DesktopAnime4kPreset =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: Off
    }
}

enum class DesktopAnime4kTier(val label: String) {
    Hq("HQ"),
    Fast("Fast"),
    ;

    companion object {
        fun fromStoredName(name: String?): DesktopAnime4kTier =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: Hq
    }
}

data class DesktopAnime4kConfig(
    val defaultPreset: DesktopAnime4kPreset = DesktopAnime4kPreset.Off,
    val tier: DesktopAnime4kTier = DesktopAnime4kTier.Hq,
    val autoEnableForAnime: Boolean = false,
)

object DesktopAnime4kState {
    private val store = DesktopKeyValueStore.forNamespace("desktop_anime4k")
    private const val KEY_DEFAULT_PRESET = "default_preset"
    private const val KEY_TIER = "tier"
    private const val KEY_AUTO_ENABLE = "auto_enable_for_anime"

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<DesktopAnime4kConfig> = _config.asStateFlow()

    private val _activePreset = MutableStateFlow(_config.value.defaultPreset)
    val activePreset: StateFlow<DesktopAnime4kPreset> = _activePreset.asStateFlow()

    private fun loadConfig(): DesktopAnime4kConfig = DesktopAnime4kConfig(
        defaultPreset = DesktopAnime4kPreset.fromStoredName(store.getString(KEY_DEFAULT_PRESET)),
        tier = DesktopAnime4kTier.fromStoredName(store.getString(KEY_TIER)),
        autoEnableForAnime = store.getBoolean(KEY_AUTO_ENABLE, false),
    )

    fun setDefaultPreset(preset: DesktopAnime4kPreset) {
        store.putString(KEY_DEFAULT_PRESET, preset.name)
        _config.value = _config.value.copy(defaultPreset = preset)
        _activePreset.value = preset
    }

    fun setActivePreset(preset: DesktopAnime4kPreset) {
        _activePreset.value = preset
    }

    fun setTier(tier: DesktopAnime4kTier) {
        store.putString(KEY_TIER, tier.name)
        _config.value = _config.value.copy(tier = tier)
    }

    fun setAutoEnableForAnime(enabled: Boolean) {
        store.putBoolean(KEY_AUTO_ENABLE, enabled)
        _config.value = _config.value.copy(autoEnableForAnime = enabled)
    }

    fun buildShaderList(
        preset: DesktopAnime4kPreset = _activePreset.value,
        shadersDir: File = DesktopAppPaths.shadersDir,
    ): String {
        if (preset == DesktopAnime4kPreset.Off || preset.shaderFiles.isEmpty()) return ""
        if (!shadersDir.isDirectory) return ""
        return preset.shaderFiles
            .map { File(shadersDir, it) }
            .filter { it.isFile }
            .joinToString(";") { it.absolutePath }
    }
}
