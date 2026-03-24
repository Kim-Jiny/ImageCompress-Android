package com.jiny.litephoto.domain.repository

import android.net.Uri
import com.jiny.litephoto.domain.model.CompressedImage

interface ImageSaveRepository {
    suspend fun saveToGallery(image: CompressedImage): Uri
    suspend fun getShareUri(image: CompressedImage): Uri
}
