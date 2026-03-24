package com.jiny.litephoto.data.repository

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.repository.ImageSaveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class DefaultImageSaveRepository(
    private val context: Context
) : ImageSaveRepository {

    override suspend fun saveToGallery(image: CompressedImage): Uri =
        withContext(Dispatchers.IO) {
            val contentValues = ContentValues().apply {
                val baseName = image.name.substringBeforeLast(".")
                val extension = image.format.extension
                put(MediaStore.Images.Media.DISPLAY_NAME, "${baseName}_compressed.${extension}")
                put(MediaStore.Images.Media.MIME_TYPE, image.format.mimeType)
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/LitePhoto"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val uri = context.contentResolver.insert(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                contentValues
            ) ?: throw IllegalStateException("Failed to create MediaStore entry")

            context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                outputStream.write(image.compressedData)
            } ?: throw IllegalStateException("Failed to open output stream")

            contentValues.clear()
            contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, contentValues, null, null)

            uri
        }

    override suspend fun getShareUri(image: CompressedImage): Uri =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, "shared_images").apply { mkdirs() }
            val baseName = image.name.substringBeforeLast(".")
            val extension = image.format.extension
            val file = File(cacheDir, "${baseName}_compressed.${extension}")
            file.writeBytes(image.compressedData)

            androidx.core.content.FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        }
}
