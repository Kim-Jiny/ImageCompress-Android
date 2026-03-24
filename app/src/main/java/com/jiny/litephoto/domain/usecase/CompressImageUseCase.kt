package com.jiny.litephoto.domain.usecase

import android.net.Uri
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository

class CompressImageUseCase(
    private val repository: ImageProcessingRepository
) {
    suspend operator fun invoke(
        uri: Uri,
        quality: ImageQuality,
        sizeScale: Float,
        format: ImageFormat
    ): Result<CompressedImage> = runCatching {
        repository.compressImage(uri, quality, sizeScale, format)
    }
}
