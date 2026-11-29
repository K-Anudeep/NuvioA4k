package com.nuvio.app.core.ui

import coil3.PlatformContext
import coil3.request.ImageRequest
import coil3.size.Scale
import coil3.size.Size

internal fun upgradeBackdropUrlForDesktop(url: String): String {
    if (url.contains("image.tmdb.org/t/p/")) {
        return url
            .replace("/t/p/w300/", "/t/p/original/")
            .replace("/t/p/w500/", "/t/p/original/")
            .replace("/t/p/w780/", "/t/p/original/")
            .replace("/t/p/w1280/", "/t/p/original/")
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

internal fun buildDesktopBackdropImageRequest(
    context: PlatformContext,
    url: String,
): ImageRequest =
    ImageRequest.Builder(context)
        .data(upgradeBackdropUrlForDesktop(url))
        .size(Size(1920, 1080))
        .scale(Scale.FILL)
        .build()

internal fun buildDesktopLogoImageRequest(
    context: PlatformContext,
    url: String,
): ImageRequest =
    ImageRequest.Builder(context)
        .data(upgradeBackdropUrlForDesktop(url))
        .size(Size(1280, 512))
        .scale(Scale.FIT)
        .build()
