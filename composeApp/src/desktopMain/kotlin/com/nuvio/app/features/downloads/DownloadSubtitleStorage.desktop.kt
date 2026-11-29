package com.nuvio.app.features.downloads

import java.io.File
import java.net.URI

internal actual class DownloadSubtitleStorage actual constructor(localVideoUri: String) {
    private val directory: File = run {
        val videoFile = runCatching {
            if (localVideoUri.startsWith("file:", ignoreCase = true)) File(URI(localVideoUri)) else File(localVideoUri)
        }.getOrElse { File(localVideoUri) }
        File("${videoFile.absolutePath}.subtitles")
    }

    actual fun read(fileName: String): String? {
        val target = fileFor(fileName)
        return if (target.exists()) target.readText(Charsets.UTF_8) else null
    }

    actual fun write(fileName: String, text: String) {
        directory.mkdirs()
        fileFor(fileName).writeText(text, Charsets.UTF_8)
    }

    actual fun localFileUri(fileName: String): String? {
        val target = fileFor(fileName)
        return if (target.exists()) target.toURI().toString() else null
    }

    actual fun remove() {
        directory.deleteRecursively()
    }

    private fun fileFor(fileName: String): File {
        require(fileName.isNotBlank() && '/' !in fileName && '\\' !in fileName && fileName != "." && fileName != "..")
        return File(directory, fileName)
    }
}
