package com.nuvio.app.core.ui

import com.nuvio.app.core.storage.DesktopKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

internal data class DesktopUiScalePreset(
    val scale: Float,
    val label: String,
    val description: String,
)

internal object DesktopDisplaySettings {
    private const val KEY_UI_SCALE = "ui_scale"
    internal const val DEFAULT_UI_SCALE = 1.20f
    private const val MIN_UI_SCALE = 0.90f
    private const val MAX_UI_SCALE = 1.50f

    val presets: List<DesktopUiScalePreset> = listOf(
        DesktopUiScalePreset(1.00f, "100% — Compact", "Native 1:1 mobile/tablet density"),
        DesktopUiScalePreset(1.10f, "110% — Standard", "Slightly larger text and cards"),
        DesktopUiScalePreset(1.20f, "120% — Recommended", "Balanced scaling for 1080p / 1440p monitors"),
        DesktopUiScalePreset(1.30f, "130% — Large", "Comfortable viewing from a distance"),
        DesktopUiScalePreset(1.40f, "140% — Extra Large", "Maximum readability on 4K / TV displays"),
    )

    private val store = DesktopKeyValueStore.forNamespace("desktop_display")

    private val _uiScale = MutableStateFlow(loadUiScale())
    val uiScale: StateFlow<Float> = _uiScale.asStateFlow()

    fun setUiScale(scale: Float) {
        val clamped = clampScale(scale)
        store.putString(KEY_UI_SCALE, clamped.toString())
        _uiScale.value = clamped
    }

    fun labelFor(scale: Float): String {
        val preset = presets.firstOrNull { kotlin.math.abs(it.scale - scale) < 0.02f }
        return preset?.label ?: "${(scale * 100f).roundToInt()}%"
    }

    internal fun reloadFromStore(): Float {
        val loaded = loadUiScale()
        _uiScale.value = loaded
        return loaded
    }

    private fun loadUiScale(): Float {
        val raw = store.getString(KEY_UI_SCALE)?.toFloatOrNull() ?: return DEFAULT_UI_SCALE
        return clampScale(raw)
    }

    private fun clampScale(scale: Float): Float {
        if (!scale.isFinite()) return DEFAULT_UI_SCALE
        return scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
    }
}
