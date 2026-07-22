package com.jiny.litephoto.domain.usecase

import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.CompressionMode
import com.jiny.litephoto.domain.model.CompressionRequest
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import kotlinx.coroutines.CancellationException

class CreateCompressedImageUseCase(
    private val repository: ImageProcessingRepository
) {
    suspend operator fun invoke(request: CompressionRequest): Result<CompressedImage> = try {
        Result.success(
            when (request.mode) {
                CompressionMode.QUALITY -> repository.compressImage(
                    uri = request.uri,
                    quality = request.quality,
                    sizeScale = request.sizeScale,
                    format = request.format
                )
                CompressionMode.TARGET_SIZE -> repository.compressImageToTargetSize(
                    uri = request.uri,
                    targetBytes = request.targetSizeBytes,
                    sizeScale = request.sizeScale,
                    format = request.format
                )
            }
        )
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Result.failure(error)
    }
}
