package com.jiny.litephoto.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.repository.SettingsRepository

class DefaultSettingsRepository(
    private val context: Context
) : SettingsRepository {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("litephoto_prefs", Context.MODE_PRIVATE)

    override fun getImageFormat(): ImageFormat {
        val name = prefs.getString(KEY_IMAGE_FORMAT, ImageFormat.JPEG.name)
        return try {
            ImageFormat.valueOf(name ?: ImageFormat.JPEG.name)
        } catch (_: IllegalArgumentException) {
            ImageFormat.JPEG
        }
    }

    override fun setImageFormat(format: ImageFormat) {
        prefs.edit().putString(KEY_IMAGE_FORMAT, format.name).apply()
    }

    override fun getAppVersion(): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "1.0.0"
        } catch (_: Exception) {
            "1.0.0"
        }
    }

    companion object {
        private const val KEY_IMAGE_FORMAT = "image_format"
    }
}
