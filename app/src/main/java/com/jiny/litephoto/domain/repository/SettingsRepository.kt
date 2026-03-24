package com.jiny.litephoto.domain.repository

import com.jiny.litephoto.domain.model.ImageFormat

interface SettingsRepository {
    fun getImageFormat(): ImageFormat
    fun setImageFormat(format: ImageFormat)
    fun getAppVersion(): String
}
