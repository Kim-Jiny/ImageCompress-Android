package com.jiny.litephoto.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompressionPresetTest {

    @Test
    fun `screenshot preset keeps full size with high quality`() {
        assertEquals(CompressionMode.QUALITY, CompressionPreset.SCREENSHOT.mode)
        assertEquals(ImageQuality.HIGH, CompressionPreset.SCREENSHOT.quality)
        assertEquals(1.0f, CompressionPreset.SCREENSHOT.sizeScale)
    }

    @Test
    fun `document preset uses target size compression`() {
        assertEquals(CompressionMode.TARGET_SIZE, CompressionPreset.DOCUMENT.mode)
        assertTrue((CompressionPreset.DOCUMENT.targetSizeBytes ?: 0L) > 0L)
    }
}
