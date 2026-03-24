package com.jiny.litephoto.domain.usecase

import android.net.Uri
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import com.jiny.litephoto.domain.repository.ImageSaveRepository

class ConvertFormatUseCase(
    private val processingRepository: ImageProcessingRepository,
    private val saveRepository: ImageSaveRepository
) {
    suspend fun convert(
        uris: List<Uri>,
        format: ImageFormat,
        quality: ImageQuality,
        onProgress: (current: Int, total: Int) -> Unit
    ): Result<List<Uri>> = runCatching {
        val savedUris = mutableListOf<Uri>()
        uris.forEachIndexed { index, uri ->
            onProgress(index + 1, uris.size)
            val compressed = processingRepository.compressImage(uri, quality, 1.0f, format)
            val savedUri = saveRepository.saveToGallery(compressed)
            savedUris.add(savedUri)
        }
        savedUris
    }
}
