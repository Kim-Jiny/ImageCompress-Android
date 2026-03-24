package com.jiny.litephoto.domain.usecase

import android.net.Uri
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.repository.ImageSaveRepository

class SaveImageUseCase(
    private val repository: ImageSaveRepository
) {
    suspend operator fun invoke(image: CompressedImage): Result<Uri> = runCatching {
        repository.saveToGallery(image)
    }
}
