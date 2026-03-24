package com.jiny.litephoto.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DefaultImageProcessingRepository(
    private val context: Context
) : ImageProcessingRepository {

    override suspend fun compressImage(
        uri: Uri,
        quality: ImageQuality,
        sizeScale: Float,
        format: ImageFormat
    ): CompressedImage = withContext(Dispatchers.IO) {
        val info = getImageInfo(uri)
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Cannot open image URI")

        val originalBitmap = BitmapFactory.decodeStream(inputStream)
        inputStream.close()

        val scaledBitmap = if (sizeScale < 1.0f) {
            val newWidth = (originalBitmap.width * sizeScale).toInt()
            val newHeight = (originalBitmap.height * sizeScale).toInt()
            Bitmap.createScaledBitmap(originalBitmap, newWidth, newHeight, true).also {
                if (it !== originalBitmap) originalBitmap.recycle()
            }
        } else {
            originalBitmap
        }

        val outputStream = ByteArrayOutputStream()
        val compressQuality = when (format) {
            ImageFormat.JPEG -> (quality.value * 100).toInt()
            ImageFormat.PNG -> {
                // PNG is lossless, but we compress to JPEG first then convert to PNG
                // to achieve lossy-like compression similar to iOS behavior
                if (quality != ImageQuality.ORIGINAL) {
                    val jpegStream = ByteArrayOutputStream()
                    scaledBitmap.compress(
                        Bitmap.CompressFormat.JPEG,
                        (quality.value * 100).toInt(),
                        jpegStream
                    )
                    val jpegBytes = jpegStream.toByteArray()
                    val jpegBitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                    jpegBitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)
                    jpegBitmap.recycle()

                    val compressedData = outputStream.toByteArray()
                    scaledBitmap.recycle()
                    return@withContext CompressedImage(
                        uri = uri,
                        originalSize = info.size,
                        compressedSize = compressedData.size.toLong(),
                        compressedData = compressedData,
                        name = info.name,
                        date = info.date,
                        format = format,
                        width = scaledBitmap.width,
                        height = scaledBitmap.height
                    )
                }
                100
            }
        }

        scaledBitmap.compress(format.toBitmapCompressFormat(), compressQuality, outputStream)
        val compressedData = outputStream.toByteArray()

        val result = CompressedImage(
            uri = uri,
            originalSize = info.size,
            compressedSize = compressedData.size.toLong(),
            compressedData = compressedData,
            name = info.name,
            date = info.date,
            format = format,
            width = scaledBitmap.width,
            height = scaledBitmap.height
        )

        if (scaledBitmap !== originalBitmap) {
            // already recycled above
        } else {
            scaledBitmap.recycle()
        }

        result
    }

    override suspend fun getImageInfo(uri: Uri): ImageProcessingRepository.ImageInfo =
        withContext(Dispatchers.IO) {
            var name = "image"
            var size = 0L

            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex >= 0) name = cursor.getString(nameIndex) ?: "image"
                    if (sizeIndex >= 0) size = cursor.getLong(sizeIndex)
                }
            }

            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

            ImageProcessingRepository.ImageInfo(
                name = name,
                size = size,
                width = options.outWidth,
                height = options.outHeight,
                date = dateFormat.format(Date()),
                mimeType = mimeType
            )
        }
}
