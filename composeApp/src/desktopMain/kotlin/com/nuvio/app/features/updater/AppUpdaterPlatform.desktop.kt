package com.nuvio.app.features.updater

import com.nuvio.app.core.network.DesktopIPv4FirstDns
import com.nuvio.app.core.storage.DesktopAppPaths
import com.nuvio.app.core.storage.DesktopKeyValueStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread
import kotlin.system.exitProcess

actual object AppUpdaterPlatform {
    private const val KEY_IGNORED_TAG = "ignored_tag"
    private const val KEY_UPDATE_CHANNEL = "update_channel"

    private val store by lazy { DesktopKeyValueStore.forNamespace("desktop_updater") }

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .dns(DesktopIPv4FirstDns())
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    actual val isSupported: Boolean = true
    actual val isDebugBuild: Boolean = false

    actual fun getSupportedAbis(): List<String> =
        if (DesktopAppPaths.isLinux) listOf("linux-x64", "appimage", "x64") else listOf("windows-x64", "x64")

    actual fun getIgnoredTag(): String? = store.getString(KEY_IGNORED_TAG)

    actual fun setIgnoredTag(tag: String?) {
        if (tag.isNullOrBlank()) {
            store.remove(KEY_IGNORED_TAG)
        } else {
            store.putString(KEY_IGNORED_TAG, tag)
        }
    }

    actual fun getUpdateChannel(): String? = store.getString(KEY_UPDATE_CHANNEL)

    actual fun setUpdateChannel(channel: String) {
        store.putString(KEY_UPDATE_CHANNEL, channel)
    }

    actual fun deleteDownloadedApk(path: String) {
        runCatching {
            val file = File(path)
            if (file.exists()) file.delete()
        }
    }

    actual suspend fun downloadApk(
        assetUrl: String,
        assetName: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        val downloadContext = currentCoroutineContext()
        runCatching {
            val updatesDir = File(DesktopAppPaths.cacheDir, "updates").apply { mkdirs() }
            val safeName = assetName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "nuvio-update.zip" }
            val destFile = File(updatesDir, safeName)
            val tmpFile = File(updatesDir, "$safeName.part")
            if (tmpFile.exists()) tmpFile.delete()

            val request = Request.Builder()
                .url(assetUrl)
                .header("User-Agent", "NuvioA4k-Windows")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Download failed with HTTP ${response.code}")
                }
                val body = response.body ?: error("Empty download response")
                val totalBytes = body.contentLength().takeIf { it > 0L }
                var downloaded = 0L
                var lastReported = 0L

                body.byteStream().use { input ->
                    tmpFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            downloadContext.ensureActive()
                            val read = input.read(buffer)
                            if (read < 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (downloaded - lastReported >= 64 * 1024 || (totalBytes != null && downloaded >= totalBytes)) {
                                lastReported = downloaded
                                onProgress(downloaded, totalBytes)
                            }
                        }
                    }
                }
            }

            if (destFile.exists()) destFile.delete()
            if (!tmpFile.renameTo(destFile)) {
                tmpFile.copyTo(destFile, overwrite = true)
                tmpFile.delete()
            }
            destFile.absolutePath
        }
    }

    actual fun canRequestPackageInstalls(): Boolean = true

    actual fun openUnknownSourcesSettings() = Unit

    actual fun installDownloadedApk(path: String): Result<Unit> = runCatching {
        val packageFile = File(path)
        require(packageFile.isFile) { "Downloaded update package not found: $path" }

        if (DesktopAppPaths.isLinux) {
            val appImagePath = System.getenv("APPIMAGE")?.takeIf { it.isNotBlank() }?.let(::File)
            if (appImagePath == null) {
                ProcessBuilder("xdg-open", packageFile.parentFile?.absolutePath ?: packageFile.absolutePath).start()
                return@runCatching
            }
            packageFile.setExecutable(true, false)
            val targetBackup = File(appImagePath.parentFile, "${appImagePath.name}.bak")
            if (targetBackup.exists()) targetBackup.delete()
            appImagePath.renameTo(targetBackup)
            try {
                packageFile.copyTo(appImagePath, overwrite = true)
                appImagePath.setExecutable(true, false)
                targetBackup.delete()
            } catch (e: Throwable) {
                if (targetBackup.exists() && !appImagePath.exists()) {
                    targetBackup.renameTo(appImagePath)
                }
                throw e
            }
            ProcessBuilder(appImagePath.absolutePath).start()
            thread(isDaemon = true, name = "nuvio-update-exit") {
                Thread.sleep(300L)
                exitProcess(0)
            }
            return@runCatching
        }

        val zipFile = packageFile
        val appExeFile = System.getProperty("jpackage.app-path")
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.isFile }

        if (appExeFile == null) {
            // Dev mode: open Explorer pointing at the downloaded archive.
            ProcessBuilder("explorer.exe", "/select,${zipFile.absolutePath}").start()
            return@runCatching
        }

        val installDir = appExeFile.parentFile ?: error("Missing portable install directory")
        val pid = ProcessHandle.current().pid()
        val tempDir = File(System.getProperty("java.io.tmpdir"))
        val scriptFile = File(tempDir, "nuvio-apply-update-$pid.ps1")
        val extractDir = File(tempDir, "nuvio-update-extract-$pid")

        val psScript = buildSelfUpdatePowerShell(
            pid = pid,
            zipPath = zipFile.absolutePath,
            extractDir = extractDir.absolutePath,
            installDir = installDir.absolutePath,
            exePath = appExeFile.absolutePath,
            scriptPath = scriptFile.absolutePath,
        )
        scriptFile.writeText(psScript, Charsets.UTF_8)

        ProcessBuilder(
            "powershell.exe",
            "-NoProfile",
            "-WindowStyle",
            "Hidden",
            "-ExecutionPolicy",
            "Bypass",
            "-File",
            scriptFile.absolutePath,
        ).start()

        thread(isDaemon = true, name = "nuvio-update-exit") {
            Thread.sleep(300L)
            exitProcess(0)
        }
        Unit
    }

    private fun buildSelfUpdatePowerShell(
        pid: Long,
        zipPath: String,
        extractDir: String,
        installDir: String,
        exePath: String,
        scriptPath: String,
    ): String {
        fun q(v: String) = "'" + v.replace("'", "''") + "'"
        return """
            ${'$'}ErrorActionPreference = 'Stop'
            ${'$'}pidToWait = $pid
            ${'$'}zipPath = ${q(zipPath)}
            ${'$'}extractDir = ${q(extractDir)}
            ${'$'}installDir = ${q(installDir)}
            ${'$'}exePath = ${q(exePath)}
            ${'$'}scriptPath = ${q(scriptPath)}

            for (${'$'}i = 0; ${'$'}i -lt 60; ${'$'}i++) {
                if (-not (Get-Process -Id ${'$'}pidToWait -ErrorAction SilentlyContinue)) { break }
                Start-Sleep -Milliseconds 500
            }

            if (Test-Path ${'$'}extractDir) { Remove-Item ${'$'}extractDir -Recurse -Force }
            Add-Type -AssemblyName System.IO.Compression.FileSystem
            [System.IO.Compression.ZipFile]::ExtractToDirectory(${'$'}zipPath, ${'$'}extractDir)

            ${'$'}sourceRoot = ${'$'}extractDir
            if (-not (Test-Path (Join-Path ${'$'}sourceRoot 'NuvioA4k.exe')) -and -not (Test-Path (Join-Path ${'$'}sourceRoot 'Nuvio.exe'))) {
                foreach (${'$'}candidate in @('NuvioA4k', 'Nuvio')) {
                    ${'$'}nested = Join-Path ${'$'}extractDir ${'$'}candidate
                    if ((Test-Path (Join-Path ${'$'}nested 'NuvioA4k.exe')) -or (Test-Path (Join-Path ${'$'}nested 'Nuvio.exe'))) {
                        ${'$'}sourceRoot = ${'$'}nested
                        break
                    }
                }
            }

            foreach (${'$'}name in @('app', 'runtime', 'desktop-assets')) {
                ${'$'}src = Join-Path ${'$'}sourceRoot ${'$'}name
                ${'$'}dst = Join-Path ${'$'}installDir ${'$'}name
                if (Test-Path ${'$'}src) {
                    if (Test-Path ${'$'}dst) { Remove-Item ${'$'}dst -Recurse -Force }
                    Copy-Item -Path ${'$'}src -Destination ${'$'}dst -Recurse -Force
                }
            }

            ${'$'}srcExe = Join-Path ${'$'}sourceRoot 'NuvioA4k.exe'
            if (-not (Test-Path ${'$'}srcExe)) {
                ${'$'}srcExe = Join-Path ${'$'}sourceRoot 'Nuvio.exe'
            }
            if (Test-Path ${'$'}srcExe) {
                Copy-Item -Path ${'$'}srcExe -Destination ${'$'}exePath -Force
            }

            Remove-Item ${'$'}extractDir -Recurse -Force -ErrorAction SilentlyContinue
            Remove-Item ${'$'}zipPath -Force -ErrorAction SilentlyContinue

            Start-Process -FilePath ${'$'}exePath -WorkingDirectory ${'$'}installDir
            Remove-Item ${'$'}scriptPath -Force -ErrorAction SilentlyContinue
        """.trimIndent()
    }
}
