package com.nuvio.app.features.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

private const val HASH_CHUNK_SIZE = 65536L // 64 KB
private const val HASH_LONG_SIZE = 8
private const val HASH_CONNECT_TIMEOUT_MS = 5_000
private const val HASH_READ_TIMEOUT_MS = 5_000

internal actual suspend fun computeVideoHash(
    url: String,
    headers: Map<String, String>,
): Pair<String, Long>? = withContext(Dispatchers.IO) {
    runCatching {
        val fileSize = getContentLength(url, headers) ?: return@withContext null
        if (fileSize < HASH_CHUNK_SIZE * 2) return@withContext null

        val headSum = readChunkSum(url, headers, offset = 0L, length = HASH_CHUNK_SIZE)
            ?: return@withContext null
        val tailSum = readChunkSum(url, headers, offset = fileSize - HASH_CHUNK_SIZE, length = HASH_CHUNK_SIZE)
            ?: return@withContext null

        val hash = "%016x".format(fileSize + headSum + tailSum)
        hash to fileSize
    }.getOrNull()
}

private fun openHttpConnection(
    url: String,
    headers: Map<String, String>,
    method: String,
    range: String? = null,
): HttpURLConnection {
    val conn = (URL(url).openConnection() as HttpURLConnection).apply {
        requestMethod = method
        connectTimeout = HASH_CONNECT_TIMEOUT_MS
        readTimeout = HASH_READ_TIMEOUT_MS
        instanceFollowRedirects = true
        headers.forEach { (k, v) ->
            if (!k.equals("Range", ignoreCase = true)) {
                setRequestProperty(k, v)
            }
        }
        if (range != null) {
            setRequestProperty("Range", range)
        }
    }
    return conn
}

private fun getContentLength(url: String, headers: Map<String, String>): Long? {
    val connection = openHttpConnection(url, headers, "HEAD")
    return try {
        val code = connection.responseCode
        if (code !in 200..299) return null
        val acceptRanges = connection.getHeaderField("Accept-Ranges")
        if (acceptRanges.equals("none", ignoreCase = true)) return null
        val len = connection.getHeaderField("Content-Length")?.toLongOrNull()
            ?: connection.contentLengthLong.takeIf { it >= 0L }
        if (len != null && len > 0L) len else null
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}

private fun readChunkSum(
    url: String,
    headers: Map<String, String>,
    offset: Long,
    length: Long,
): Long? {
    val connection = openHttpConnection(
        url = url,
        headers = headers,
        method = "GET",
        range = "bytes=$offset-${offset + length - 1}",
    )
    return try {
        if (connection.responseCode != 206) return null
        val stream: InputStream = connection.inputStream ?: return null
        val buf = ByteArray(HASH_LONG_SIZE)
        var sum = 0L
        var consumed = 0L
        while (consumed < length) {
            var read = 0
            while (read < HASH_LONG_SIZE) {
                val n = stream.read(buf, read, HASH_LONG_SIZE - read)
                if (n < 0) return null
                read += n
            }
            var leLong = 0L
            for (i in 0 until HASH_LONG_SIZE) {
                leLong = leLong or ((buf[i].toLong() and 0xFFL) shl (i * 8))
            }
            sum += leLong
            consumed += HASH_LONG_SIZE
        }
        sum
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}
