package com.jiny.litephoto.domain.repository

import android.net.Uri
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality

interface ImageProcessingRepository {
    suspend fun compressImage(
        uri: Uri,
        quality: ImageQuality,
        sizeScale: Float,
        format: ImageFormat
    ): CompressedImage

    suspend fun compressImageToTargetSize(
        uri: Uri,
        targetBytes: Long,
        sizeScale: Float,
        format: ImageFormat
    ): CompressedImage

    suspend fun getImageInfo(uri: Uri): ImageInfo

    data class ImageInfo(
        val name: String,
        val size: Long,
        val width: Int,
        val height: Int,
        val date: String,
        val mimeType: String
    )
}
