package com.jiny.litephoto.domain.model

import android.graphics.Bitmap

enum class ImageFormat(val displayName: String, val mimeType: String, val extension: String) {
    JPEG("JPEG", "image/jpeg", "jpg"),
    PNG("PNG", "image/png", "png");

    fun toBitmapCompressFormat(): Bitmap.CompressFormat = when (this) {
        JPEG -> Bitmap.CompressFormat.JPEG
        PNG -> Bitmap.CompressFormat.PNG
    }
}
