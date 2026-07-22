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

    // Defaults to off: copying the source EXIF also copies GPS coordinates, so
    // the privacy-preserving choice is the one the user has to opt out of.
    override fun getPreserveMetadata(): Boolean =
        prefs.getBoolean(KEY_PRESERVE_METADATA, false)

    override fun setPreserveMetadata(preserve: Boolean) {
        prefs.edit().putBoolean(KEY_PRESERVE_METADATA, preserve).apply()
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
        private const val KEY_PRESERVE_METADATA = "preserve_metadata"
    }
}
