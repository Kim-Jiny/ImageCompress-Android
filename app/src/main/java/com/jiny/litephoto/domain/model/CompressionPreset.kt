package com.jiny.litephoto.domain.model

import com.jiny.litephoto.R

enum class CompressionPreset(
    val labelResId: Int,
    val mode: CompressionMode?,
    val quality: ImageQuality?,
    val targetSizeBytes: Long?,
    val sizeScale: Float?
) {
    CUSTOM(
        labelResId = R.string.preset_custom,
        mode = null,
        quality = null,
        targetSizeBytes = null,
        sizeScale = null
    ),
    EMAIL(
        labelResId = R.string.preset_email,
        mode = CompressionMode.TARGET_SIZE,
        quality = ImageQuality.NORMAL,
        targetSizeBytes = 500_000L,
        sizeScale = 0.75f
    ),
    INSTAGRAM(
        labelResId = R.string.preset_instagram,
        mode = CompressionMode.QUALITY,
        quality = ImageQuality.HIGH,
        targetSizeBytes = null,
        sizeScale = 0.85f
    ),
    MARKETPLACE(
        labelResId = R.string.preset_marketplace,
        mode = CompressionMode.QUALITY,
        quality = ImageQuality.ORIGINAL,
        targetSizeBytes = null,
        sizeScale = 1.0f
    ),
    SCREENSHOT(
        labelResId = R.string.preset_screenshot,
        mode = CompressionMode.QUALITY,
        quality = ImageQuality.HIGH,
        targetSizeBytes = null,
        sizeScale = 1.0f
    ),
    DOCUMENT(
        labelResId = R.string.preset_document,
        mode = CompressionMode.TARGET_SIZE,
        quality = ImageQuality.NORMAL,
        targetSizeBytes = 300_000L,
        sizeScale = 0.75f
    )
}
