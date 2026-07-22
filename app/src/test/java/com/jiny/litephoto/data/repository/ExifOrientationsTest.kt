package com.jiny.litephoto.data.repository

import androidx.exifinterface.media.ExifInterface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExifOrientationsTest {

    @Test
    fun `normal and undefined orientations need no work`() {
        listOf(ExifInterface.ORIENTATION_NORMAL, ExifInterface.ORIENTATION_UNDEFINED).forEach {
            assertFalse(ExifOrientations.requiresTransform(it))
            assertFalse(ExifOrientations.swapsAxes(it))
            assertEquals(0f, ExifOrientations.rotationDegrees(it))
            assertFalse(ExifOrientations.isMirrored(it))
        }
    }

    @Test
    fun `quarter turns swap width and height`() {
        listOf(
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSPOSE,
            ExifInterface.ORIENTATION_TRANSVERSE
        ).forEach { assertTrue(ExifOrientations.swapsAxes(it)) }
    }

    @Test
    fun `half turns and flips keep the axes`() {
        listOf(
            ExifInterface.ORIENTATION_ROTATE_180,
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL,
            ExifInterface.ORIENTATION_FLIP_VERTICAL
        ).forEach { assertFalse(ExifOrientations.swapsAxes(it)) }
    }

    @Test
    fun `rotation degrees match the tag`() {
        assertEquals(90f, ExifOrientations.rotationDegrees(ExifInterface.ORIENTATION_ROTATE_90))
        assertEquals(180f, ExifOrientations.rotationDegrees(ExifInterface.ORIENTATION_ROTATE_180))
        assertEquals(270f, ExifOrientations.rotationDegrees(ExifInterface.ORIENTATION_ROTATE_270))
        assertEquals(90f, ExifOrientations.rotationDegrees(ExifInterface.ORIENTATION_TRANSPOSE))
        assertEquals(270f, ExifOrientations.rotationDegrees(ExifInterface.ORIENTATION_TRANSVERSE))
    }

    @Test
    fun `only the mirroring tags are mirrored`() {
        listOf(
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL,
            ExifInterface.ORIENTATION_FLIP_VERTICAL,
            ExifInterface.ORIENTATION_TRANSPOSE,
            ExifInterface.ORIENTATION_TRANSVERSE
        ).forEach { assertTrue(ExifOrientations.isMirrored(it)) }

        listOf(
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_ROTATE_180,
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_NORMAL
        ).forEach { assertFalse(ExifOrientations.isMirrored(it)) }
    }

    @Test
    fun `every rotating tag requires a transform`() {
        (2..8).forEach { assertTrue("orientation $it", ExifOrientations.requiresTransform(it)) }
    }
}
