package com.jiny.litephoto.domain.usecase

import android.net.Uri
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.repository.ImageSaveRepository
import kotlinx.coroutines.CancellationException

class GetShareUriUseCase(
    private val repository: ImageSaveRepository
) {
    suspend operator fun invoke(image: CompressedImage): Result<Uri> = try {
        Result.success(repository.getShareUri(image))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Result.failure(error)
    }
}
