package com.jiny.litephoto.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * Exercises the real decode/compress path on a device: EXIF orientation has to be
 * baked into the pixels, because [BitmapFactory] ignores the tag and a portrait
 * photo would otherwise come out lying on its side.
 */
@RunWith(AndroidJUnit4::class)
class ImageProcessingExifTest {

    private val context: Context =
        InstrumentationRegistry.getInstrumentation().targetContext

    private val created = mutableListOf<File>()

    private var preserveMetadata = false

    private val settings = object : SettingsRepository {
        override fun getImageFormat() = ImageFormat.JPEG
        override fun setImageFormat(format: ImageFormat) = Unit
        override fun getPreserveMetadata() = preserveMetadata
        override fun setPreserveMetadata(preserve: Boolean) { preserveMetadata = preserve }
        override fun getAppVersion() = "test"
    }

    private lateinit var repository: DefaultImageProcessingRepository

    @Before
    fun setUp() {
        repository = DefaultImageProcessingRepository(context, settings)
    }

    @After
    fun tearDown() {
        created.forEach { it.delete() }
        created.clear()
    }

    /** Writes a landscape JPEG whose EXIF claims it should be displayed rotated. */
    private fun writeJpeg(width: Int, height: Int, orientation: Int): Uri {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawColor(Color.rgb(20, 140, 90))
        val file = File.createTempFile("exif_src_", ".jpg", context.cacheDir)
        created += file
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        bitmap.recycle()

        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
            setAttribute(ExifInterface.TAG_MAKE, "LitePhotoTest")
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:01:02 03:04:05")
            saveAttributes()
        }
        return Uri.fromFile(file)
    }

    private fun decodeSize(data: ByteArray): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(data, 0, data.size, options)
        return options.outWidth to options.outHeight
    }

    @Test
    fun rotate90SourceIsUprightAfterCompression() = runBlocking {
        val uri = writeJpeg(width = 400, height = 200, orientation = ExifInterface.ORIENTATION_ROTATE_90)

        val result = repository.compressImage(uri, ImageQuality.HIGH, 1.0f, ImageFormat.JPEG)

        // 400x200 landscape displayed with a quarter turn becomes 200x400 portrait.
        assertEquals(200, result.width)
        assertEquals(400, result.height)
        assertEquals(200 to 400, decodeSize(result.compressedData))
    }

    @Test
    fun normalOrientationIsLeftAlone() = runBlocking {
        val uri = writeJpeg(width = 400, height = 200, orientation = ExifInterface.ORIENTATION_NORMAL)

        val result = repository.compressImage(uri, ImageQuality.HIGH, 1.0f, ImageFormat.JPEG)

        assertEquals(400, result.width)
        assertEquals(200, result.height)
    }

    @Test
    fun getImageInfoReportsRotatedDimensions() = runBlocking {
        val uri = writeJpeg(width = 400, height = 200, orientation = ExifInterface.ORIENTATION_ROTATE_270)

        val info = repository.getImageInfo(uri)

        assertEquals(200, info.width)
        assertEquals(400, info.height)
    }

    @Test
    fun rotationSurvivesTargetSizeCompression() = runBlocking {
        val uri = writeJpeg(width = 800, height = 400, orientation = ExifInterface.ORIENTATION_ROTATE_90)

        val result = repository.compressImageToTargetSize(
            uri = uri,
            targetBytes = 40_000L,
            sizeScale = 1.0f,
            format = ImageFormat.JPEG
        )

        val (width, height) = decodeSize(result.compressedData)
        assertTrue("expected a portrait result but got ${width}x$height", height > width)
    }

    @Test
    fun metadataIsStrippedWhenTheSettingIsOff() = runBlocking {
        preserveMetadata = false
        val uri = writeJpeg(400, 200, ExifInterface.ORIENTATION_NORMAL)

        val result = repository.compressImage(uri, ImageQuality.HIGH, 1.0f, ImageFormat.JPEG)

        val exif = ExifInterface(result.compressedData.inputStream())
        assertEquals(null, exif.getAttribute(ExifInterface.TAG_MAKE))
    }

    @Test
    fun metadataIsCopiedWhenTheSettingIsOn() = runBlocking {
        preserveMetadata = true
        val uri = writeJpeg(400, 200, ExifInterface.ORIENTATION_ROTATE_90)

        val result = repository.compressImage(uri, ImageQuality.HIGH, 1.0f, ImageFormat.JPEG)

        val exif = ExifInterface(result.compressedData.inputStream())
        assertEquals("LitePhotoTest", exif.getAttribute(ExifInterface.TAG_MAKE))
        assertNotNull(exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        // Rotation is already in the pixels, so the tag must not ask for it again.
        assertEquals(
            ExifInterface.ORIENTATION_NORMAL,
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, -1)
        )
    }
}
