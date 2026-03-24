package com.jiny.litephoto.domain.model

import com.jiny.litephoto.R

enum class ImageQuality(val value: Float, val labelResId: Int) {
    ORIGINAL(1.0f, R.string.original),
    HIGH(0.8f, R.string.high),
    NORMAL(0.5f, R.string.normal),
    LOW(0.3f, R.string.low),
    MINIMUM(0.1f, R.string.minimum)
}
