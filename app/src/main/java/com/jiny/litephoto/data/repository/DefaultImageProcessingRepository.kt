package com.jiny.litephoto.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import com.jiny.litephoto.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DefaultImageProcessingRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) : ImageProcessingRepository {

    companion object {
        private const val TAG = "ImageProcessing"

        /**
         * Tags copied from the source image when the user opts into metadata
         * preservation. Orientation is deliberately excluded: rotation is baked
         * into the pixels, so the output is always [ExifInterface.ORIENTATION_NORMAL].
         */
        private val PRESERVED_EXIF_TAGS = arrayOf(
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            ExifInterface.TAG_OFFSET_TIME,
            ExifInterface.TAG_OFFSET_TIME_ORIGINAL,
            ExifInterface.TAG_SUBSEC_TIME,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_SOFTWARE,
            ExifInterface.TAG_ARTIST,
            ExifInterface.TAG_COPYRIGHT,
            ExifInterface.TAG_USER_COMMENT,
            ExifInterface.TAG_IMAGE_DESCRIPTION,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_EXPOSURE_PROGRAM,
            ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
            ExifInterface.TAG_METERING_MODE,
            ExifInterface.TAG_FLASH,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM,
            ExifInterface.TAG_WHITE_BALANCE,
            ExifInterface.TAG_SCENE_CAPTURE_TYPE,
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_GPS_TIMESTAMP,
            ExifInterface.TAG_GPS_DATESTAMP,
            ExifInterface.TAG_GPS_PROCESSING_METHOD
        )
    }

    override suspend fun compressImage(
        uri: Uri,
        quality: ImageQuality,
        sizeScale: Float,
        format: ImageFormat
    ): CompressedImage = withContext(Dispatchers.IO) {
        val info = getImageInfo(uri)
        val scaledBitmap = loadScaledBitmap(uri, sizeScale)
        val result = try {
            compressBitmap(
                bitmap = scaledBitmap,
                uri = uri,
                info = info,
                format = format,
                qualityPercent = (quality.value * 100).toInt()
            )
        } finally {
            scaledBitmap.recycle()
        }
        withPreservedMetadata(result)
    }

    override suspend fun compressImageToTargetSize(
        uri: Uri,
        targetBytes: Long,
        sizeScale: Float,
        format: ImageFormat
    ): CompressedImage = withContext(Dispatchers.IO) {
        require(targetBytes > 0) { "Target size must be positive" }

        val info = getImageInfo(uri)
        val scaleCandidates = listOf(1.0f, 0.9f, 0.8f, 0.7f, 0.6f, 0.5f, 0.4f, 0.3f)
            .map { it * sizeScale }
            .distinct()
            .filter { it > 0f }

        var bestResult: CompressedImage? = null
        var lastError: Throwable? = null
        val attemptErrors = mutableListOf<String>()

        for (candidateScale in scaleCandidates) {
            try {
                val bitmap = loadScaledBitmap(uri, candidateScale)
                try {
                    val candidate = when (format) {
                        ImageFormat.JPEG, ImageFormat.WEBP ->
                            compressJpegToTarget(bitmap, uri, info, format, targetBytes)
                        ImageFormat.PNG -> compressBitmap(bitmap, uri, info, format, 100)
                    }

                    if (bestResult == null || candidate.compressedSize < bestResult!!.compressedSize) {
                        bestResult = candidate
                    }
                    if (candidate.compressedSize <= targetBytes) {
                        return@withContext withPreservedMetadata(candidate)
                    }
                } finally {
                    bitmap.recycle()
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                lastError = error
                val message = "scale=$candidateScale failed: ${error.message ?: error::class.java.simpleName}"
                attemptErrors += message
                Log.w(TAG, "Target compression attempt failed for $uri: $message", error)
            }
        }

        withPreservedMetadata(
            bestResult ?: fallbackCompressResult(
                uri = uri,
                info = info,
                baseScale = sizeScale,
                format = format,
                lastError = lastError,
                attemptErrors = attemptErrors
            )
        )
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
            decodeBounds(uri, options)

            // Report the dimensions the user will actually see, i.e. after the
            // EXIF rotation has been applied.
            val swapsAxes = ExifOrientations.swapsAxes(readExifOrientation(uri))
            val width = if (swapsAxes) options.outHeight else options.outWidth
            val height = if (swapsAxes) options.outWidth else options.outHeight

            val mimeType = context.contentResolver.getType(uri) ?: "image/jpeg"
            val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())

            ImageProcessingRepository.ImageInfo(
                name = name,
                size = size,
                width = width,
                height = height,
                date = dateFormat.format(Date()),
                mimeType = mimeType
            )
    }

    /**
     * Cameras usually store the sensor readout unrotated and record the intended
     * rotation in EXIF. [BitmapFactory] ignores that tag, so it has to be applied
     * by hand or portrait shots come out sideways.
     */
    private fun readExifOrientation(uri: Uri): Int = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
    } catch (error: CancellationException) {
        throw error
    } catch (error: Throwable) {
        Log.w(TAG, "Unable to read EXIF orientation for $uri", error)
        ExifInterface.ORIENTATION_NORMAL
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        if (!ExifOrientations.requiresTransform(orientation)) return bitmap

        val matrix = Matrix().apply {
            setRotate(ExifOrientations.rotationDegrees(orientation))
            if (ExifOrientations.isMirrored(orientation)) {
                if (orientation == ExifInterface.ORIENTATION_FLIP_VERTICAL) {
                    postScale(1f, -1f)
                } else {
                    postScale(-1f, 1f)
                }
            }
        }

        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun loadScaledBitmap(uri: Uri, sizeScale: Float): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        decodeBounds(uri, bounds)

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalStateException(
                "Invalid image bounds: ${bounds.outWidth}x${bounds.outHeight}"
            )
        }

        val requestedWidth = (bounds.outWidth * sizeScale).toInt().coerceAtLeast(1)
        val requestedHeight = (bounds.outHeight * sizeScale).toInt().coerceAtLeast(1)
        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(
                width = bounds.outWidth,
                height = bounds.outHeight,
                requestedWidth = requestedWidth,
                requestedHeight = requestedHeight
            )
        }

        val decodedBitmap = decodeBitmap(uri, decodeOptions)
            ?: throw IllegalArgumentException(
                "Unable to decode image (sample=${decodeOptions.inSampleSize}, requested=${requestedWidth}x${requestedHeight})"
            )

        val needsFinalScale = decodedBitmap.width != requestedWidth || decodedBitmap.height != requestedHeight
        val scaledBitmap = if (needsFinalScale) {
            Bitmap.createScaledBitmap(
                decodedBitmap,
                requestedWidth,
                requestedHeight,
                true
            ).also {
                if (it !== decodedBitmap) decodedBitmap.recycle()
            }
        } else {
            decodedBitmap
        }

        return applyExifOrientation(scaledBitmap, readExifOrientation(uri))
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        requestedWidth: Int,
        requestedHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > requestedHeight || width > requestedWidth) {
            var halfHeight = height / 2
            var halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= requestedHeight &&
                (halfWidth / inSampleSize) >= requestedWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun decodeBounds(uri: Uri, options: BitmapFactory.Options) {
        val decoded = context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            BitmapFactory.decodeFileDescriptor(descriptor.fileDescriptor, null, options)
            true
        } ?: context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
            true
        } ?: false

        if (!decoded) {
            throw IllegalArgumentException("Cannot open image URI")
        }
    }

    private fun decodeBitmap(uri: Uri, options: BitmapFactory.Options): Bitmap? {
        return context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            BitmapFactory.decodeFileDescriptor(descriptor.fileDescriptor, null, options)
        } ?: context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }

    private fun compressJpegToTarget(
        bitmap: Bitmap,
        uri: Uri,
        info: ImageProcessingRepository.ImageInfo,
        format: ImageFormat,
        targetBytes: Long
    ): CompressedImage {
        var low = 10
        var high = 100
        var bestWithinTarget: CompressedImage? = null
        var smallestAttempt: CompressedImage? = null

        while (low <= high) {
            val mid = (low + high) / 2
            val candidate = compressBitmap(bitmap, uri, info, format, mid)

            if (smallestAttempt == null || candidate.compressedSize < smallestAttempt!!.compressedSize) {
                smallestAttempt = candidate
            }

            if (candidate.compressedSize <= targetBytes) {
                bestWithinTarget = candidate
                // Close enough to the budget that further probing is not worth
                // another full-size compression pass.
                if (candidate.compressedSize >= targetBytes * 95 / 100) break
                low = mid + 1
            } else {
                high = mid - 1
            }
        }

        return bestWithinTarget ?: smallestAttempt
        ?: throw IllegalStateException("Failed to compress image")
    }

    private fun compressBitmap(
        bitmap: Bitmap,
        uri: Uri,
        info: ImageProcessingRepository.ImageInfo,
        format: ImageFormat,
        qualityPercent: Int
    ): CompressedImage {
        val outputStream = ByteArrayOutputStream()
        val normalizedQuality = qualityPercent.coerceIn(0, 100)
        val compressedData = when (format) {
            ImageFormat.JPEG, ImageFormat.WEBP -> {
                check(
                    bitmap.compress(
                        format.toBitmapCompressFormat(),
                        normalizedQuality,
                        outputStream
                    )
                ) { "Bitmap compression returned false for ${format.name}" }
                outputStream.toByteArray()
            }
            ImageFormat.PNG -> {
                if (normalizedQuality < 100) {
                    val jpegStream = ByteArrayOutputStream()
                    check(
                        bitmap.compress(
                            Bitmap.CompressFormat.JPEG,
                            normalizedQuality,
                            jpegStream
                        )
                    ) { "Bitmap compression returned false for intermediate JPEG" }
                    val jpegBytes = jpegStream.toByteArray()
                    val jpegBitmap = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size)
                        ?: throw IllegalStateException("Failed to decode intermediate bitmap")
                    try {
                        check(jpegBitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)) {
                            "Bitmap compression returned false for PNG"
                        }
                        outputStream.toByteArray()
                    } finally {
                        jpegBitmap.recycle()
                    }
                } else {
                    check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)) {
                        "Bitmap compression returned false for PNG"
                    }
                    outputStream.toByteArray()
                }
            }
        }

        return CompressedImage(
            uri = uri,
            originalSize = info.size,
            compressedSize = compressedData.size.toLong(),
            compressedData = compressedData,
            name = info.name,
            date = info.date,
            format = format,
            width = bitmap.width,
            height = bitmap.height
        )
    }

    /**
     * Applied once to the winning candidate rather than to every probe, so the
     * target-size search does not pay for EXIF round-trips it will discard.
     */
    private fun withPreservedMetadata(image: CompressedImage): CompressedImage {
        if (!settingsRepository.getPreserveMetadata()) return image

        val tempFile = File.createTempFile("exif_", ".${image.format.extension}", context.cacheDir)
        return try {
            val source = context.contentResolver.openInputStream(image.uri)?.use { ExifInterface(it) }
                ?: return image

            tempFile.writeBytes(image.compressedData)
            val target = ExifInterface(tempFile)
            PRESERVED_EXIF_TAGS.forEach { tag ->
                source.getAttribute(tag)?.let { target.setAttribute(tag, it) }
            }
            // Rotation is baked into the pixels above, so the tag must not be
            // carried over or viewers would rotate the image a second time.
            target.setAttribute(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL.toString()
            )
            target.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, image.width.toString())
            target.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, image.height.toString())
            target.saveAttributes()

            val withMetadata = tempFile.readBytes()
            image.copy(
                compressedData = withMetadata,
                compressedSize = withMetadata.size.toLong()
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Log.w(TAG, "Unable to preserve metadata for ${image.uri}", error)
            image
        } finally {
            tempFile.delete()
        }
    }

    private fun fallbackCompressResult(
        uri: Uri,
        info: ImageProcessingRepository.ImageInfo,
        baseScale: Float,
        format: ImageFormat,
        lastError: Throwable?,
        attemptErrors: List<String>
    ): CompressedImage {
        val fallbackScales = listOf(baseScale, baseScale * 0.75f, baseScale * 0.5f, baseScale * 0.25f)
            .distinct()
            .filter { it > 0f }
        val fallbackQualities = when (format) {
            ImageFormat.PNG -> listOf(100)
            ImageFormat.JPEG, ImageFormat.WEBP -> listOf(30, 20, 10)
        }

        var bestFallback: CompressedImage? = null

        fallbackScales.forEach { scale ->
            fallbackQualities.forEach { quality ->
                try {
                    val bitmap = loadScaledBitmap(uri, scale)
                    try {
                        val candidate = compressBitmap(
                            bitmap = bitmap,
                            uri = uri,
                            info = info,
                            format = format,
                            qualityPercent = quality
                        )
                        if (bestFallback == null || candidate.compressedSize < bestFallback!!.compressedSize) {
                            bestFallback = candidate
                        }
                    } finally {
                        bitmap.recycle()
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Throwable) {
                    Log.w(
                        TAG,
                        "Fallback target compression failed for $uri at scale=$scale quality=$quality",
                        error
                    )
                }
            }
        }

        return bestFallback ?: throw IllegalStateException(
            buildString {
                append("Failed to compress image")
                if (attemptErrors.isNotEmpty()) {
                    append(" (")
                    append(attemptErrors.joinToString(limit = 3, separator = "; "))
                    if (attemptErrors.size > 3) append("; ...")
                    append(')')
                }
            },
            lastError
        )
    }
}
