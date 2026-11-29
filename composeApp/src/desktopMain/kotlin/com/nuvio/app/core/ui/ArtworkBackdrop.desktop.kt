package com.nuvio.app.core.ui

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import coil3.Image
import coil3.toBitmap
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.FilterTileMode
import org.jetbrains.skia.Image as SkiaImage
import org.jetbrains.skia.ImageFilter
import org.jetbrains.skia.Paint
import org.jetbrains.skia.Rect
import org.jetbrains.skia.SamplingMode
import org.jetbrains.skia.Surface

internal actual fun prepareArtworkBackdrop(image: Image): ImageBitmap {
    val source = image.toBitmap()
    val dstW = (source.width / 4).coerceAtLeast(1)
    val dstH = (source.height / 4).coerceAtLeast(1)
    val surface = Surface.makeRasterN32Premul(dstW, dstH)
    val skiaImage = SkiaImage.makeFromBitmap(source)
    val paint = Paint().apply {
        imageFilter = ImageFilter.makeBlur(12f, 12f, FilterTileMode.CLAMP)
    }
    try {
        surface.canvas.drawImageRect(
            image = skiaImage,
            src = Rect.makeWH(source.width.toFloat(), source.height.toFloat()),
            dst = Rect.makeWH(dstW.toFloat(), dstH.toFloat()),
            samplingMode = SamplingMode.LINEAR,
            paint = paint,
            strict = true,
        )
        val snapshot = surface.makeImageSnapshot()
        try {
            return Bitmap.makeFromImage(snapshot).asComposeImageBitmap()
        } finally {
            snapshot.close()
        }
    } finally {
        paint.close()
        skiaImage.close()
        surface.close()
    }
}
