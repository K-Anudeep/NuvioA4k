package com.nuvio.app.features.autosync

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.HttpHeaders
import io.ktor.utils.io.readAvailable
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

private val containerIndexHttpClient: HttpClient by lazy {
    HttpClient(OkHttp) {
        followRedirects = true
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = 3_000
            socketTimeoutMillis = 4_000
            requestTimeoutMillis = 5_000
        }
    }
}

private val subtitleHttpClient: HttpClient by lazy {
    HttpClient(OkHttp) {
        followRedirects = true
        expectSuccess = false
        install(HttpTimeout) {
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 30_000
            requestTimeoutMillis = 30_000
        }
    }
}

internal actual suspend fun <T> autoSyncHttpGet(
    url: String,
    headers: Map<String, String>,
    kind: AutoSyncHttpClientKind,
    timeoutMs: Long?,
    block: suspend (AutoSyncHttpResponse) -> T,
): T {
    val client = when (kind) {
        AutoSyncHttpClientKind.CONTAINER_INDEX -> containerIndexHttpClient
        AutoSyncHttpClientKind.SUBTITLE -> subtitleHttpClient
    }
    return client.prepareGet(url) {
        headers.forEach { (name, value) ->
            if (!HttpHeaders.isUnsafe(name)) header(name, value)
        }
        if (timeoutMs != null) {
            timeout { requestTimeoutMillis = timeoutMs }
        }
    }.execute { response ->
        val channel = response.bodyAsChannel()
        block(
            AutoSyncHttpResponse(
                status = response.status.value,
                statusText = response.status.description,
                finalUrl = response.call.request.url.toString(),
                headers = response.headers.entries().associate { (name, values) ->
                    name.lowercase() to values.joinToString(",")
                },
                body = object : AutoSyncHttpBody {
                    override suspend fun read(buffer: ByteArray, offset: Int, length: Int): Int =
                        channel.readAvailable(buffer, offset, length)
                },
            ),
        )
    }
}

internal actual fun autoSyncIsCharsetSupported(charsetName: String): Boolean =
    runCatching { Charset.isSupported(charsetName) }.getOrDefault(false)

internal actual fun autoSyncDecodeBytes(
    bytes: ByteArray,
    offset: Int,
    length: Int,
    charsetName: String,
    strict: Boolean,
): String? {
    val charset = runCatching { Charset.forName(charsetName) }.getOrNull() ?: return null
    if (length <= 0) return ""
    val decoder = charset.newDecoder()
    if (strict) {
        decoder.onMalformedInput(CodingErrorAction.REPORT)
        decoder.onUnmappableCharacter(CodingErrorAction.REPORT)
    } else {
        decoder.onMalformedInput(CodingErrorAction.REPLACE)
        decoder.onUnmappableCharacter(CodingErrorAction.REPLACE)
    }
    return runCatching {
        decoder.decode(ByteBuffer.wrap(bytes, offset, length)).toString()
    }.getOrNull()
}
