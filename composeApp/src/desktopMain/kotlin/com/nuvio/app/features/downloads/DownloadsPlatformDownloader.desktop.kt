package com.nuvio.app.features.downloads

import com.nuvio.app.core.storage.DesktopAppPaths
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.download_failed
import nuvio.composeapp.generated.resources.network_request_failed_http
import org.jetbrains.compose.resources.getString
import java.awt.Desktop
import java.io.File
import java.io.RandomAccessFile
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.concurrent.atomic.AtomicBoolean

private const val PROGRESS_MIN_INTERVAL_MS = 500L
private const val PROGRESS_MIN_BYTE_DELTA = 512L * 1024L

private val downloadsHttpClient: HttpClient by lazy {
    HttpClient(OkHttp) {
        followRedirects = true
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = 30_000
            socketTimeoutMillis = 60_000
            requestTimeoutMillis = Long.MAX_VALUE
        }
    }
}

internal actual object DownloadsPlatformDownloader {
    actual fun start(
        request: DownloadPlatformRequest,
        onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
        onSuccess: (localFileUri: String, totalBytes: Long?) -> Unit,
        onFailure: (message: String) -> Unit,
        onPaused: () -> Unit,
    ): DownloadsTaskHandle {
        val job = SupervisorJob()
        val scope = CoroutineScope(job + Dispatchers.IO)
        val handle = DesktopDownloadsTaskHandle(job)

        scope.launch {
            val downloadsDir = DesktopAppPaths.downloadsDir.apply { mkdirs() }
            val destinationFile = File(downloadsDir, request.destinationFileName)
            val tempFile = File(downloadsDir, "${request.destinationFileName}.part")

            try {
                DownloadSubtitles.prepare(request.item, destinationFile.toURI().toString())
                var resumeFromBytes = if (tempFile.exists()) tempFile.length().coerceAtLeast(0L) else 0L
                var attemptedRangeRequest = resumeFromBytes > 0L

                var result = performDownloadRequest(
                    request = request,
                    rangeStart = if (attemptedRangeRequest) resumeFromBytes else null,
                    resumeFromBytes = resumeFromBytes,
                    tempFile = tempFile,
                    handle = handle,
                    onProgress = onProgress,
                )

                if (attemptedRangeRequest && result.statusCode == 416) {
                    tempFile.delete()
                    resumeFromBytes = 0L
                    attemptedRangeRequest = false
                    result = performDownloadRequest(
                        request = request,
                        rangeStart = null,
                        resumeFromBytes = 0L,
                        tempFile = tempFile,
                        handle = handle,
                        onProgress = onProgress,
                    )
                }

                if (handle.isPaused.get()) {
                    onPaused()
                    return@launch
                }

                if (result.statusCode !in 200..299) {
                    error(runBlocking { getString(Res.string.network_request_failed_http, result.statusCode) })
                }

                val isPartialResume = attemptedRangeRequest && result.statusCode == 206 && resumeFromBytes > 0L
                val startingBytes = if (isPartialResume) resumeFromBytes else 0L
                val totalBytes = resolveTotalBytes(
                    statusCode = result.statusCode,
                    contentRange = result.contentRange,
                    contentLength = result.contentLength,
                    startingBytes = startingBytes,
                )

                Files.move(
                    tempFile.toPath(),
                    destinationFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                )
                onSuccess(destinationFile.toURI().toString(), totalBytes ?: destinationFile.length())
            } catch (_: CancellationException) {
                if (handle.isPaused.get()) {
                    onPaused()
                }
            } catch (error: Throwable) {
                if (handle.isPaused.get()) {
                    onPaused()
                } else {
                    onFailure(error.message ?: runBlocking { getString(Res.string.download_failed) })
                }
            }
        }

        return handle
    }

    actual fun restoreItem(item: DownloadItem): DownloadItem =
        if (item.status == DownloadStatus.Downloading) {
            item.copy(status = DownloadStatus.Paused, errorMessage = null)
        } else {
            item
        }

    actual fun removeFile(localFileUri: String?): Boolean {
        if (localFileUri.isNullOrBlank()) return false
        val file = localFileUri.toLocalFile() ?: return false
        if (file.exists()) {
            return file.delete()
        }
        val fileName = file.name.takeIf { it.isNotBlank() } ?: return false
        val fallback = File(DesktopAppPaths.downloadsDir, fileName)
        return fallback.exists() && fallback.delete()
    }

    actual fun removePartialFile(destinationFileName: String): Boolean {
        val destinationFile = File(DesktopAppPaths.downloadsDir, destinationFileName)
        DownloadSubtitleStorage(destinationFile.toURI().toString()).remove()
        val tempFile = File(DesktopAppPaths.downloadsDir, "$destinationFileName.part")
        return tempFile.exists() && tempFile.delete()
    }

    actual fun resolveLocalFileUri(localFileUri: String?, destinationFileName: String): String? {
        localFileUri?.toLocalFile()
            ?.takeIf { it.exists() }
            ?.let { return it.toURI().toString() }

        val fileName = destinationFileName.trim().takeIf { it.isNotBlank() }
            ?: localFileUri?.toLocalFile()?.name?.takeIf { it.isNotBlank() }
            ?: return null
        val currentFile = File(DesktopAppPaths.downloadsDir, fileName)
        return if (currentFile.exists()) currentFile.toURI().toString() else null
    }

    actual fun openDownloadsDirectory(): Boolean =
        runCatching {
            val dir = DesktopAppPaths.downloadsDir.apply { mkdirs() }
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(dir)
                true
            } else {
                false
            }
        }.getOrDefault(false)
}

private class DesktopDownloadsTaskHandle(
    private val job: Job,
) : DownloadsTaskHandle {
    val isPaused = AtomicBoolean(false)

    override fun cancel() {
        isPaused.set(true)
        job.cancel()
    }
}

private data class DesktopDownloadResult(
    val statusCode: Int,
    val contentRange: String?,
    val contentLength: Long?,
)

private suspend fun performDownloadRequest(
    request: DownloadPlatformRequest,
    rangeStart: Long?,
    resumeFromBytes: Long,
    tempFile: File,
    handle: DesktopDownloadsTaskHandle,
    onProgress: (downloadedBytes: Long, totalBytes: Long?) -> Unit,
): DesktopDownloadResult =
    downloadsHttpClient.prepareGet(request.sourceUrl) {
        request.sourceHeaders.forEach { (key, value) ->
            if (!HttpHeaders.isUnsafe(key) && !key.equals(HttpHeaders.Range, ignoreCase = true)) {
                header(key, value)
            }
        }
        if (rangeStart != null && rangeStart > 0L) {
            header(HttpHeaders.Range, "bytes=$rangeStart-")
        }
    }.execute { response ->
        val statusCode = response.status.value
        val contentRange = response.headers[HttpHeaders.ContentRange]
        val contentLength = response.headers[HttpHeaders.ContentLength]?.toLongOrNull()

        if (statusCode !in 200..299) {
            return@execute DesktopDownloadResult(
                statusCode = statusCode,
                contentRange = contentRange,
                contentLength = contentLength,
            )
        }

        val isPartialResume = rangeStart != null && rangeStart > 0L && statusCode == 206
        val startingBytes = if (isPartialResume) resumeFromBytes else 0L
        val totalBytes = resolveTotalBytes(
            statusCode = statusCode,
            contentRange = contentRange,
            contentLength = contentLength,
            startingBytes = startingBytes,
        )

        tempFile.parentFile?.mkdirs()
        if (!isPartialResume && tempFile.exists()) {
            tempFile.delete()
        }

        var downloadedBytes = startingBytes
        var lastReportedBytes = startingBytes
        var lastReportedAtMs = 0L

        val channel = response.bodyAsChannel()
        val buffer = ByteArray(64 * 1024)

        RandomAccessFile(tempFile, "rw").use { raf ->
            if (isPartialResume) {
                raf.seek(startingBytes)
            } else {
                raf.setLength(0L)
            }

            while (!handle.isPaused.get()) {
                val read = channel.readAvailable(buffer, 0, buffer.size)
                if (read <= 0) break
                raf.write(buffer, 0, read)
                downloadedBytes += read

                val nowMs = System.currentTimeMillis()
                if (nowMs - lastReportedAtMs >= PROGRESS_MIN_INTERVAL_MS ||
                    downloadedBytes - lastReportedBytes >= PROGRESS_MIN_BYTE_DELTA
                ) {
                    lastReportedAtMs = nowMs
                    lastReportedBytes = downloadedBytes
                    onProgress(downloadedBytes, totalBytes)
                }
            }
        }

        onProgress(downloadedBytes, totalBytes)
        DesktopDownloadResult(
            statusCode = statusCode,
            contentRange = contentRange,
            contentLength = contentLength,
        )
    }

private fun resolveTotalBytes(
    statusCode: Int,
    contentRange: String?,
    contentLength: Long?,
    startingBytes: Long,
): Long? {
    if (statusCode == 206 && !contentRange.isNullOrBlank()) {
        val totalPart = contentRange.substringAfter('/', "").trim()
        totalPart.toLongOrNull()?.let { return it }
    }
    return contentLength?.takeIf { it > 0L }?.let { it + startingBytes }
}

private fun String.toLocalFile(): File? =
    runCatching {
        if (startsWith("file:", ignoreCase = true)) {
            File(URI(this))
        } else {
            File(this)
        }
    }.getOrNull()
