package com.nuvio.app.core.ui

import coil3.ImageLoader
import coil3.annotation.ExperimentalCoilApi
import coil3.disk.DiskCache
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.network.cachecontrol.CacheControlCacheStrategy
import coil3.network.ktor3.KtorNetworkFetcherFactory
import coil3.request.ImageResult
import coil3.request.crossfade
import com.nuvio.app.core.network.DesktopIPv4FirstDns
import com.nuvio.app.core.storage.DesktopAppPaths
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import okio.Path.Companion.toOkioPath
import java.io.File

internal actual val platformProvidesImageLoader: Boolean = false

private val desktopImageHttpClient: HttpClient by lazy {
    HttpClient(OkHttp) {
        install(HttpTimeout) {
            requestTimeoutMillis = 20_000
            connectTimeoutMillis = 10_000
            socketTimeoutMillis = 20_000
        }
        engine {
            config {
                dns(DesktopIPv4FirstDns())
                followRedirects(true)
                followSslRedirects(true)
                retryOnConnectionFailure(true)
            }
        }
    }
}

internal fun upgradeTmdbArtworkUrl(url: String): String {
    if (url.contains("image.tmdb.org/t/p/")) {
        return url.replace("/t/p/w300/", "/t/p/w500/")
    }
    if (url.contains("metahub.space/")) {
        return url
            .replace("/background/small/", "/background/large/")
            .replace("/background/medium/", "/background/large/")
            .replace("/logo/small/", "/logo/large/")
            .replace("/logo/medium/", "/logo/large/")
    }
    return url
}

private class DesktopHighResArtworkInterceptor : Interceptor {
    override suspend fun intercept(chain: Interceptor.Chain): ImageResult {
        val data = chain.request.data
        if (data is String) {
            val upgraded = upgradeTmdbArtworkUrl(data)
            if (upgraded != data) {
                val updatedRequest = chain.request.newBuilder()
                    .data(upgraded)
                    .build()
                return chain.withRequest(updatedRequest).proceed()
            }
        }
        return chain.proceed()
    }
}

@OptIn(ExperimentalCoilApi::class)
internal actual fun ImageLoader.Builder.configurePlatformImageLoader(): ImageLoader.Builder =
    crossfade(120)
        .memoryCache {
            MemoryCache.Builder()
                .maxSizeBytes(72L * 1024 * 1024)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(File(DesktopAppPaths.cacheDir, "coil").toOkioPath())
                .maxSizeBytes(256L * 1024 * 1024)
                .build()
        }
        .components {
            add(DesktopHighResArtworkInterceptor())
            add(
                KtorNetworkFetcherFactory(
                    httpClient = { desktopImageHttpClient },
                    cacheStrategy = { CacheControlCacheStrategy() },
                ),
            )
        }
