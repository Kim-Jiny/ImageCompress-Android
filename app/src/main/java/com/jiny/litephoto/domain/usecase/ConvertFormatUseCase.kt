package com.jiny.litephoto.domain.usecase

import android.net.Uri
import android.util.Log
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import com.jiny.litephoto.domain.repository.ImageSaveRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlin.coroutines.coroutineContext

class ConvertFormatUseCase(
    private val processingRepository: ImageProcessingRepository,
    private val saveRepository: ImageSaveRepository
) {
    data class Result(
        val savedUris: List<Uri>,
        val failureCount: Int
    )

    /**
     * One unreadable image no longer discards the whole batch: successes are kept
     * and the caller decides how to report the failures.
     */
    suspend fun convert(
        uris: List<Uri>,
        format: ImageFormat,
        quality: ImageQuality,
        onProgress: (current: Int, total: Int) -> Unit
    ): Result {
        val savedUris = mutableListOf<Uri>()
        var failureCount = 0

        uris.forEachIndexed { index, uri ->
            coroutineContext.ensureActive()
            onProgress(index + 1, uris.size)
            try {
                val compressed = processingRepository.compressImage(uri, quality, 1.0f, format)
                savedUris += saveRepository.saveToGallery(compressed)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                failureCount++
                Log.e(TAG, "Format conversion failed for $uri", error)
            }
        }

        return Result(savedUris = savedUris, failureCount = failureCount)
    }

    private companion object {
        const val TAG = "ConvertFormatUseCase"
    }
}
