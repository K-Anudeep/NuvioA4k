package com.nuvio.app.features.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.DesktopDisplaySettings
import com.nuvio.app.core.window.DesktopAppFullscreen
import com.nuvio.app.core.ui.DialogButton
import com.nuvio.app.core.ui.DialogButtons
import com.nuvio.app.core.ui.DialogOption
import com.nuvio.app.core.ui.DialogSurface
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.SettingsGroup
import com.nuvio.app.features.settings.SettingsGroupDivider
import com.nuvio.app.features.settings.SettingsNavigationRow
import com.nuvio.app.features.settings.SettingsSection
import com.nuvio.app.features.settings.SettingsSwitchRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage

internal object DesktopPlayerShortcutRegistry {
    @Volatile
    var active: DesktopPlayerShortcutCallbacks? = null
}

internal actual fun registerDesktopPlayerShortcuts(callbacks: DesktopPlayerShortcutCallbacks?) {
    DesktopPlayerShortcutRegistry.active = callbacks
}

internal actual fun toggleDesktopFullscreen() {
    DesktopAppFullscreen.toggle()
}

internal actual fun toggleDesktopMute(): PlayerAudioLevel? =
    DesktopActiveMpvAudio.toggleMute()

private val desktopOverlayDialogOpenFlow = MutableStateFlow(false)

private val BlankDesktopPointerIcon: PointerIcon by lazy {
    val image = BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB)
    val cursor = Toolkit.getDefaultToolkit().createCustomCursor(
        image,
        Point(0, 0),
        "nuvio_blank_cursor",
    )
    PointerIcon(cursor)
}

internal actual fun Modifier.desktopPlayerHideCursor(hideCursor: Boolean): Modifier =
    if (hideCursor) pointerHoverIcon(BlankDesktopPointerIcon, overrideDescendants = true) else this

@Composable
internal actual fun rememberDesktopPcDialogOpen(): Boolean =
    desktopOverlayDialogOpenFlow.collectAsStateWithLifecycle().value

@Composable
internal actual fun DesktopPlayerVolumeControl(onInteraction: () -> Unit) {
    val audio by DesktopActiveMpvAudio.audioLevel.collectAsStateWithLifecycle()
    val effectiveVolume = if (audio.isMuted) 0f else audio.fraction
    val volumeIcon = when {
        audio.isMuted || audio.fraction <= 0.001f -> Icons.AutoMirrored.Rounded.VolumeOff
        audio.fraction < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
        else -> Icons.AutoMirrored.Rounded.VolumeUp
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        IconButton(
            onClick = {
                onInteraction()
                DesktopActiveMpvAudio.toggleMute()
            },
            modifier = Modifier.size(44.dp),
        ) {
            Icon(
                imageVector = volumeIcon,
                contentDescription = if (audio.isMuted) "Unmute" else "Mute",
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        Slider(
            value = effectiveVolume,
            onValueChange = { value ->
                onInteraction()
                DesktopActiveMpvAudio.setVolume(value)
            },
            valueRange = 0f..1f,
            modifier = Modifier.width(104.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.28f),
            ),
        )
    }
}

@Composable
internal actual fun DesktopPlayerFullscreenButton(onInteraction: () -> Unit) {
    val isFullscreen by DesktopAppFullscreen.isFullscreen.collectAsStateWithLifecycle()
    IconButton(
        onClick = {
            onInteraction()
            DesktopAppFullscreen.toggle()
        },
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
            contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
            tint = Color.White,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
internal actual fun DesktopAppearanceDisplaySettings(isTablet: Boolean) {
    val uiScale by DesktopDisplaySettings.uiScale.collectAsStateWithLifecycle()
    var showScaleDialog by remember { mutableStateOf(false) }

    SettingsGroupDivider(isTablet = isTablet)
    SettingsNavigationRow(
        title = "Desktop UI Scale",
        description = DesktopDisplaySettings.labelFor(uiScale),
        isTablet = isTablet,
        onClick = { showScaleDialog = true },
    )

    if (showScaleDialog) {
        DialogSurface(
            onDismissRequest = { showScaleDialog = false },
            title = "Desktop UI Scale",
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesktopDisplaySettings.presets.forEach { preset ->
                    DialogOption(
                        text = preset.label,
                        description = preset.description,
                        selected = kotlin.math.abs(uiScale - preset.scale) < 0.02f,
                        onClick = {
                            DesktopDisplaySettings.setUiScale(preset.scale)
                            showScaleDialog = false
                        },
                    )
                }
            }
            DialogButtons {
                DialogButton(text = "Done", onClick = { showScaleDialog = false })
            }
        }
    }
}

@Composable
internal actual fun DesktopPcVideoSettingsSection(isTablet: Boolean) {
    val config by DesktopAnime4kState.config.collectAsStateWithLifecycle()
    var showPresetDialog by remember { mutableStateOf(false) }
    var showTierDialog by remember { mutableStateOf(false) }

    SettingsSection(
        title = "Anime4K GPU Upscaling (PC)",
        isTablet = isTablet,
    ) {
        SettingsGroup(isTablet = isTablet) {
            SettingsNavigationRow(
                title = "Default Anime4K Preset",
                description = "${config.defaultPreset.label} — ${config.defaultPreset.description}",
                isTablet = isTablet,
                onClick = { showPresetDialog = true },
            )
            SettingsGroupDivider(isTablet = isTablet)
            SettingsNavigationRow(
                title = "Shader Quality Tier",
                description = if (config.tier == DesktopAnime4kTier.Hq) {
                    "High-End (HQ) — Recommended for dedicated GPUs"
                } else {
                    "Low-End (Fast) — Optimized for integrated / mobile GPUs"
                },
                isTablet = isTablet,
                onClick = { showTierDialog = true },
            )
            SettingsGroupDivider(isTablet = isTablet)
            SettingsSwitchRow(
                title = "Auto-Enable for Anime",
                description = "Automatically apply Anime4K Mode A when playing anime content",
                checked = config.autoEnableForAnime,
                isTablet = isTablet,
                onCheckedChange = DesktopAnime4kState::setAutoEnableForAnime,
            )
        }
    }

    if (showPresetDialog) {
        Anime4kPresetDialog(
            selected = config.defaultPreset,
            onSelect = {
                DesktopAnime4kState.setDefaultPreset(it)
                showPresetDialog = false
            },
            onDismiss = { showPresetDialog = false },
        )
    }

    if (showTierDialog) {
        DialogSurface(
            onDismissRequest = { showTierDialog = false },
            title = "Anime4K Shader Tier",
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesktopAnime4kTier.entries.forEach { tier ->
                    DialogOption(
                        text = if (tier == DesktopAnime4kTier.Hq) "High-End (HQ)" else "Low-End (Fast)",
                        description = if (tier == DesktopAnime4kTier.Hq) {
                            "VL + M neural network shaders for maximum sharpness"
                        } else {
                            "M + S shaders for lower GPU load"
                        },
                        selected = config.tier == tier,
                        onClick = {
                            DesktopAnime4kState.setTier(tier)
                            showTierDialog = false
                        },
                    )
                }
            }
            DialogButtons {
                DialogButton(text = "Done", onClick = { showTierDialog = false })
            }
        }
    }
}

@Composable
internal actual fun DesktopPcAudioSettingsSection(isTablet: Boolean) {
    val audio by DesktopAudioPassthrough.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<DesktopAudioDevice>>(emptyList()) }
    var showDeviceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        devices = withContext(Dispatchers.IO) {
            DesktopAudioPassthrough.enumerateWasapiDevices()
        }
    }

    val selectedDeviceLabel = devices.firstOrNull { it.name == audio.outputDevice }?.description
        ?: audio.outputDevice

    SettingsSection(
        title = "Desktop Audio Bitstream Passthrough",
        isTablet = isTablet,
    ) {
        SettingsGroup(isTablet = isTablet) {
            if (com.nuvio.app.core.storage.DesktopAppPaths.isWindows) {
                SettingsSwitchRow(
                    title = "WASAPI Exclusive Mode",
                    description = "Bit-perfect hardware output bypassing Windows audio mixer",
                    checked = audio.wasapiExclusive,
                    isTablet = isTablet,
                    onCheckedChange = { checked ->
                        DesktopAudioPassthrough.update { it.copy(wasapiExclusive = checked) }
                    },
                )
                SettingsGroupDivider(isTablet = isTablet)
            }
            SettingsSwitchRow(
                title = "Passthrough ALL Audio Formats",
                description = "Bitstream AC3, E-AC3, DTS, DTS-HD MA / DTS:X, TrueHD / Atmos (lossless PCM for FLAC/AAC)",
                checked = audio.passthroughAll,
                isTablet = isTablet,
                onCheckedChange = { checked ->
                    DesktopAudioPassthrough.update { it.copy(passthroughAll = checked) }
                },
            )
            if (!audio.passthroughAll) {
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = "AC3 (Dolby Digital)",
                    description = "Bitstream AC3 over S/PDIF / HDMI",
                    checked = audio.ac3,
                    isTablet = isTablet,
                    onCheckedChange = { v -> DesktopAudioPassthrough.update { it.copy(ac3 = v) } },
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = "E-AC3 (Dolby Digital Plus)",
                    description = "Bitstream E-AC3 / DD+ Atmos",
                    checked = audio.eac3,
                    isTablet = isTablet,
                    onCheckedChange = { v -> DesktopAudioPassthrough.update { it.copy(eac3 = v) } },
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = "DTS",
                    description = "Bitstream DTS core",
                    checked = audio.dts,
                    isTablet = isTablet,
                    onCheckedChange = { v -> DesktopAudioPassthrough.update { it.copy(dts = v) } },
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = "DTS-HD MA / DTS:X",
                    description = "Bitstream lossless DTS-HD Master Audio & DTS:X",
                    checked = audio.dtsHd,
                    isTablet = isTablet,
                    onCheckedChange = { v -> DesktopAudioPassthrough.update { it.copy(dtsHd = v) } },
                )
                SettingsGroupDivider(isTablet = isTablet)
                SettingsSwitchRow(
                    title = "Dolby TrueHD / Atmos",
                    description = "Bitstream lossless TrueHD & Dolby Atmos",
                    checked = audio.truehd,
                    isTablet = isTablet,
                    onCheckedChange = { v -> DesktopAudioPassthrough.update { it.copy(truehd = v) } },
                )
            }
            SettingsGroupDivider(isTablet = isTablet)
            SettingsNavigationRow(
                title = if (com.nuvio.app.core.storage.DesktopAppPaths.isWindows) "WASAPI Output Device" else "Audio Output Device",
                description = selectedDeviceLabel,
                isTablet = isTablet,
                onClick = {
                    scope.launch {
                        devices = withContext(Dispatchers.IO) {
                            DesktopAudioPassthrough.enumerateWasapiDevices()
                        }
                    }
                    showDeviceDialog = true
                },
            )
        }
    }

    if (showDeviceDialog) {
        WasapiDeviceDialog(
            devices = devices,
            selectedDevice = audio.outputDevice,
            onSelect = { dev ->
                DesktopAudioPassthrough.update { it.copy(outputDevice = dev) }
                showDeviceDialog = false
            },
            onRefresh = {
                scope.launch {
                    devices = withContext(Dispatchers.IO) {
                        DesktopAudioPassthrough.enumerateWasapiDevices()
                    }
                }
            },
            onDismiss = { showDeviceDialog = false },
        )
    }
}

@Composable
internal actual fun DesktopPlayerPcControlsOverlay(
    controlsVisible: Boolean,
    onInteraction: () -> Unit,
) {
    val activePreset by DesktopAnime4kState.activePreset.collectAsStateWithLifecycle()
    val audio by DesktopAudioPassthrough.settings.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()

    var showAnime4kDialog by remember { mutableStateOf(false) }
    var showAudioDialog by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf<List<DesktopAudioDevice>>(emptyList()) }

    LaunchedEffect(showAnime4kDialog, showAudioDialog) {
        desktopOverlayDialogOpenFlow.value = showAnime4kDialog || showAudioDialog
    }
    DisposableEffect(Unit) {
        onDispose { desktopOverlayDialogOpenFlow.value = false }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PcHudPill(
                    text = "Anime4K: ${activePreset.label}",
                    highlighted = activePreset != DesktopAnime4kPreset.Off,
                    onClick = {
                        onInteraction()
                        showAnime4kDialog = true
                    },
                )
                val isWin = com.nuvio.app.core.storage.DesktopAppPaths.isWindows
                val audioLabel = when {
                    isWin && audio.wasapiExclusive && audio.passthroughAll -> "WASAPI EXCL · ALL"
                    isWin && audio.wasapiExclusive && audio.spdifCodecs().isNotEmpty() -> "WASAPI EXCL · BITSTREAM"
                    isWin && audio.wasapiExclusive -> "WASAPI EXCL · PCM"
                    isWin && audio.spdifCodecs().isNotEmpty() -> "WASAPI · BITSTREAM"
                    isWin -> "WASAPI"
                    audio.spdifCodecs().isNotEmpty() -> "Audio · BITSTREAM"
                    else -> "Audio"
                }
                PcHudPill(
                    text = audioLabel,
                    highlighted = (isWin && audio.wasapiExclusive) || audio.spdifCodecs().isNotEmpty(),
                    onClick = {
                        onInteraction()
                        scope.launch {
                            devices = withContext(Dispatchers.IO) {
                                DesktopAudioPassthrough.enumerateWasapiDevices()
                            }
                        }
                        showAudioDialog = true
                    },
                )
            }
        }
    }

    if (showAnime4kDialog) {
        Anime4kPresetDialog(
            selected = activePreset,
            onSelect = {
                DesktopAnime4kState.setActivePreset(it)
                showAnime4kDialog = false
            },
            onDismiss = { showAnime4kDialog = false },
        )
    }

    if (showAudioDialog) {
        val isWin = com.nuvio.app.core.storage.DesktopAppPaths.isWindows
        DialogSurface(
            onDismissRequest = { showAudioDialog = false },
            title = if (isWin) "WASAPI Audio & Passthrough" else "Audio & Passthrough",
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isWin) {
                    DialogOption(
                        text = "WASAPI Exclusive Mode",
                        description = if (audio.wasapiExclusive) "Enabled (Bit-perfect)" else "Disabled (Shared mixer)",
                        selected = audio.wasapiExclusive,
                        onClick = {
                            DesktopAudioPassthrough.update { it.copy(wasapiExclusive = !it.wasapiExclusive) }
                        },
                    )
                }
                DialogOption(
                    text = "Passthrough ALL Audio Formats",
                    description = "AC3, E-AC3, DTS, DTS-HD MA / DTS:X, TrueHD / Atmos",
                    selected = audio.passthroughAll,
                    onClick = {
                        DesktopAudioPassthrough.update { it.copy(passthroughAll = !it.passthroughAll) }
                    },
                )
                if (!audio.passthroughAll) {
                    DialogOption(
                        text = "AC3 (Dolby Digital)",
                        selected = audio.ac3,
                        onClick = { DesktopAudioPassthrough.update { it.copy(ac3 = !it.ac3) } },
                    )
                    DialogOption(
                        text = "E-AC3 (Dolby Digital Plus)",
                        selected = audio.eac3,
                        onClick = { DesktopAudioPassthrough.update { it.copy(eac3 = !it.eac3) } },
                    )
                    DialogOption(
                        text = "DTS",
                        selected = audio.dts,
                        onClick = { DesktopAudioPassthrough.update { it.copy(dts = !it.dts) } },
                    )
                    DialogOption(
                        text = "DTS-HD MA / DTS:X",
                        selected = audio.dtsHd,
                        onClick = { DesktopAudioPassthrough.update { it.copy(dtsHd = !it.dtsHd) } },
                    )
                    DialogOption(
                        text = "TrueHD / Dolby Atmos",
                        selected = audio.truehd,
                        onClick = { DesktopAudioPassthrough.update { it.copy(truehd = !it.truehd) } },
                    )
                }
                if (devices.isNotEmpty()) {
                    Text(
                        text = "Output Device",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.nuvio.colors.textSecondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    devices.forEach { dev ->
                        DialogOption(
                            text = dev.description,
                            description = dev.name,
                            selected = audio.outputDevice == dev.name,
                            onClick = {
                                DesktopAudioPassthrough.update { it.copy(outputDevice = dev.name) }
                            },
                        )
                    }
                }
            }
            DialogButtons {
                DialogButton(text = "Done", onClick = { showAudioDialog = false })
            }
        }
    }
}

@Composable
private fun PcHudPill(
    text: String,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.secondary
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlighted) accent.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) accent else Color.White.copy(alpha = 0.24f),
        ),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun Anime4kPresetDialog(
    selected: DesktopAnime4kPreset,
    onSelect: (DesktopAnime4kPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = "Anime4K GPU Shaders (Ctrl+0..6)",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DesktopAnime4kPreset.entries.forEach { preset ->
                DialogOption(
                    text = preset.label,
                    description = preset.description,
                    selected = preset == selected,
                    onClick = { onSelect(preset) },
                )
            }
        }
        DialogButtons {
            DialogButton(text = "Close", onClick = onDismiss)
        }
    }
}

@Composable
private fun WasapiDeviceDialog(
    devices: List<DesktopAudioDevice>,
    selectedDevice: String,
    onSelect: (String) -> Unit,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit,
) {
    DialogSurface(
        onDismissRequest = onDismiss,
        title = if (com.nuvio.app.core.storage.DesktopAppPaths.isWindows) "WASAPI Output Device" else "Audio Output Device",
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (devices.isEmpty()) {
                DialogOption(
                    text = "auto",
                    description = "Default System Audio Device",
                    selected = selectedDevice == "auto",
                    onClick = { onSelect("auto") },
                )
            } else {
                devices.forEach { dev ->
                    DialogOption(
                        text = dev.description,
                        description = dev.name,
                        selected = selectedDevice == dev.name,
                        onClick = { onSelect(dev.name) },
                    )
                }
            }
        }
        DialogButtons {
            DialogButton(text = "Refresh", onClick = onRefresh)
            DialogButton(text = "Done", onClick = onDismiss)
        }
    }
}
