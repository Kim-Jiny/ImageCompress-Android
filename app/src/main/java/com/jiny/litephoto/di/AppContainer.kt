package com.jiny.litephoto.di

import android.content.Context
import com.jiny.litephoto.data.repository.DefaultImageProcessingRepository
import com.jiny.litephoto.data.repository.DefaultImageSaveRepository
import com.jiny.litephoto.data.repository.DefaultSettingsRepository
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import com.jiny.litephoto.domain.repository.ImageSaveRepository
import com.jiny.litephoto.domain.repository.SettingsRepository
import com.jiny.litephoto.domain.usecase.ConvertFormatUseCase
import com.jiny.litephoto.domain.usecase.CreateCompressedImageUseCase
import com.jiny.litephoto.domain.usecase.GetShareUriUseCase
import com.jiny.litephoto.domain.usecase.SaveImageUseCase

class AppContainer(context: Context) {
    val settingsRepository: SettingsRepository =
        DefaultSettingsRepository(context)

    val imageProcessingRepository: ImageProcessingRepository =
        DefaultImageProcessingRepository(context, settingsRepository)

    val imageSaveRepository: ImageSaveRepository =
        DefaultImageSaveRepository(context)

    val createCompressedImageUseCase = CreateCompressedImageUseCase(imageProcessingRepository)
    val saveImageUseCase = SaveImageUseCase(imageSaveRepository)
    val getShareUriUseCase = GetShareUriUseCase(imageSaveRepository)
    val convertFormatUseCase = ConvertFormatUseCase(imageProcessingRepository, imageSaveRepository)
}
