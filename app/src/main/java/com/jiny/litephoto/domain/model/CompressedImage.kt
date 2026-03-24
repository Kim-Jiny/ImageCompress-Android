package com.jiny.litephoto.domain.model

import android.net.Uri

data class CompressedImage(
    val uri: Uri,
    val originalSize: Long,
    val compressedSize: Long,
    val compressedData: ByteArray,
    val name: String,
    val date: String,
    val format: ImageFormat,
    val width: Int = 0,
    val height: Int = 0
) {
    val compressionRatio: Float
        get() = if (originalSize > 0) compressedSize.toFloat() / originalSize else 1f

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CompressedImage) return false
        return uri == other.uri
    }

    override fun hashCode(): Int = uri.hashCode()
}
