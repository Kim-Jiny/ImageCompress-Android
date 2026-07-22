package com.jiny.litephoto.domain.usecase

import android.net.Uri
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import com.jiny.litephoto.domain.repository.ImageSaveRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.mockito.Mockito.mock

class ConvertFormatUseCaseTest {

    // Uri is stubbed out in local unit tests, so distinct mocks stand in for it.
    private val uris = List(3) { mock(Uri::class.java) }

    @Test
    fun `keeps successes when one image fails`() = runTest {
        val useCase = ConvertFormatUseCase(
            processingRepository = FakeProcessingRepository(failingIndex = 1),
            saveRepository = FakeSaveRepository()
        )

        val result = useCase.convert(uris, ImageFormat.JPEG, ImageQuality.HIGH) { _, _ -> }

        assertEquals(2, result.savedUris.size)
        assertEquals(1, result.failureCount)
    }

    @Test
    fun `reports every image when all fail`() = runTest {
        val useCase = ConvertFormatUseCase(
            processingRepository = FakeProcessingRepository(failingIndex = -1, failAll = true),
            saveRepository = FakeSaveRepository()
        )

        val result = useCase.convert(uris, ImageFormat.JPEG, ImageQuality.HIGH) { _, _ -> }

        assertTrue(result.savedUris.isEmpty())
        assertEquals(3, result.failureCount)
    }

    @Test
    fun `cancellation is not swallowed as a failure`() = runTest {
        val useCase = ConvertFormatUseCase(
            processingRepository = FakeProcessingRepository(cancelOnIndex = 1),
            saveRepository = FakeSaveRepository()
        )

        try {
            useCase.convert(uris, ImageFormat.JPEG, ImageQuality.HIGH) { _, _ -> }
            fail("Expected the cancellation to propagate")
        } catch (_: CancellationException) {
            // Expected: cancelling the job must abort the batch, not count as a failure.
        }
    }

    @Test
    fun `progress is reported once per image`() = runTest {
        val seen = mutableListOf<Pair<Int, Int>>()
        val useCase = ConvertFormatUseCase(FakeProcessingRepository(), FakeSaveRepository())

        useCase.convert(uris, ImageFormat.JPEG, ImageQuality.HIGH) { current, total ->
            seen += current to total
        }

        assertEquals(listOf(1 to 3, 2 to 3, 3 to 3), seen)
    }

    private class FakeProcessingRepository(
        private val failingIndex: Int = -1,
        private val failAll: Boolean = false,
        private val cancelOnIndex: Int = -1
    ) : ImageProcessingRepository {
        private var calls = 0

        override suspend fun compressImage(
            uri: Uri,
            quality: ImageQuality,
            sizeScale: Float,
            format: ImageFormat
        ): CompressedImage {
            val index = calls++
            if (index == cancelOnIndex) throw CancellationException("cancelled")
            if (failAll || index == failingIndex) error("decode failed")
            return CompressedImage(
                uri = uri,
                originalSize = 100L,
                compressedSize = 50L,
                compressedData = ByteArray(50),
                name = "image.jpg",
                date = "2026-01-01 00:00:00",
                format = format
            )
        }

        override suspend fun compressImageToTargetSize(
            uri: Uri,
            targetBytes: Long,
            sizeScale: Float,
            format: ImageFormat
        ): CompressedImage = compressImage(uri, ImageQuality.HIGH, sizeScale, format)

        override suspend fun getImageInfo(uri: Uri) =
            ImageProcessingRepository.ImageInfo(
                name = "image.jpg",
                size = 100L,
                width = 10,
                height = 10,
                date = "2026-01-01 00:00:00",
                mimeType = "image/jpeg"
            )
    }

    private class FakeSaveRepository : ImageSaveRepository {
        override suspend fun saveToGallery(image: CompressedImage): Uri = image.uri
        override suspend fun getShareUri(image: CompressedImage): Uri = image.uri
    }
}
