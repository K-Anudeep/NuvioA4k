package com.nuvio.app.features.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import com.nuvio.app.core.storage.DesktopAppPaths
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.swing.JFileChooser
import javax.swing.filechooser.FileNameExtensionFilter

internal actual object SubtitleFontStorage {
    actual fun defaultFamily(): FontFamily = FontFamily.SansSerif

    private fun file(name: String): File {
        require(name == "fonts.json" || name.matches(Regex("custom-[a-f0-9-]{36}")))
        return DesktopAppPaths.subtitleFontsDir.resolve(name)
    }

    actual fun read(name: String): ByteArray? = file(name).takeIf {
        it.isFile && it.length() <= MaxSubtitleFontBytes
    }?.readBytes()

    actual fun write(name: String, bytes: ByteArray) {
        val target = file(name)
        target.parentFile?.mkdirs()
        val temporary = File(target.path + ".tmp")
        temporary.writeBytes(bytes)
        Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }

    actual fun remove(name: String) {
        file(name).delete()
    }

    actual fun fontFamily(id: String): FontFamily? = file(id).takeIf { it.isFile }?.let { fontFile ->
        runCatching { FontFamily(Font(fontFile)) }.getOrNull()
    }
}

@Composable
internal actual fun rememberSubtitleFontImporter(onResult: (Result<SubtitleFont>) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val latestResult = rememberUpdatedState(onResult)
    return {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val chooser = JFileChooser().apply {
                        dialogTitle = "Select Subtitle Font (.ttf / .otf)"
                        fileFilter = FileNameExtensionFilter("Font files (*.ttf, *.otf)", "ttf", "otf")
                        isAcceptAllFileFilterUsed = false
                    }
                    val chosen = chooser.showOpenDialog(null)
                    if (chosen != JFileChooser.APPROVE_OPTION) {
                        error("Font selection cancelled")
                    }
                    val selected = chooser.selectedFile ?: error("No font file selected")
                    require(selected.length() <= MaxSubtitleFontBytes) { "Font file exceeds 10 MB limit" }
                    SubtitleFonts.import(selected.name, selected.readBytes())
                }
            }
            latestResult.value(result)
        }
    }
}
