package com.jiny.litephoto.domain.model

import android.net.Uri

data class CompressionRequest(
    val uri: Uri,
    val mode: CompressionMode,
    val quality: ImageQuality,
    val targetSizeBytes: Long,
    val sizeScale: Float,
    val format: ImageFormat
)
