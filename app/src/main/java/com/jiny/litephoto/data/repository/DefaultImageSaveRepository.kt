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

            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(image.compressedData)
                } ?: throw IllegalStateException("Failed to open output stream")

                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                context.contentResolver.update(uri, contentValues, null, null)

                uri
            } catch (error: Throwable) {
                context.contentResolver.delete(uri, null, null)
                throw error
            }
        }

    override suspend fun getShareUri(image: CompressedImage): Uri =
        withContext(Dispatchers.IO) {
            val cacheDir = File(context.cacheDir, SHARE_CACHE_DIR).apply { mkdirs() }
            pruneShareCache(cacheDir)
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

    /**
     * Files handed to other apps through the FileProvider cannot be deleted right
     * after sharing, so they are evicted on a later share instead.
     *
     * Only entries older than [MIN_EVICTION_AGE_MILLIS] are eligible: sharing a
     * multi-image selection writes one file per image through this method, and
     * evicting on size alone would delete files the very same share still points at.
     */
    private fun pruneShareCache(cacheDir: File) {
        val files = cacheDir.listFiles() ?: return
        val now = System.currentTimeMillis()
        var totalBytes = files.sumOf { it.length() }

        files.filter { now - it.lastModified() > MIN_EVICTION_AGE_MILLIS }
            .sortedBy { it.lastModified() }
            .forEach { file ->
                val expired = now - file.lastModified() > SHARE_CACHE_TTL_MILLIS
                if (!expired && totalBytes <= MAX_SHARE_CACHE_BYTES) return
                val length = file.length()
                if (file.delete()) totalBytes -= length
            }
    }

    private companion object {
        const val SHARE_CACHE_DIR = "shared_images"
        const val MAX_SHARE_CACHE_BYTES = 50L * 1024 * 1024
        const val SHARE_CACHE_TTL_MILLIS = 24L * 60 * 60 * 1000
        const val MIN_EVICTION_AGE_MILLIS = 10L * 60 * 1000
    }
}
