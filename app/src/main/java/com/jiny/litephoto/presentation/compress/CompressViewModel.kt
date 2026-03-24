package com.jiny.litephoto.presentation.compress

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jiny.litephoto.data.repository.DefaultImageProcessingRepository
import com.jiny.litephoto.data.repository.DefaultImageSaveRepository
import com.jiny.litephoto.data.repository.DefaultSettingsRepository
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import com.jiny.litephoto.domain.usecase.CompressImageUseCase
import com.jiny.litephoto.domain.usecase.SaveImageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CompressUiState(
    val selectedImages: List<Uri> = emptyList(),
    val currentIndex: Int = 0,
    val imageInfos: Map<Uri, ImageProcessingRepository.ImageInfo> = emptyMap(),
    val compressedImages: Map<Uri, CompressedImage> = emptyMap(),
    val quality: ImageQuality = ImageQuality.ORIGINAL,
    val sizeScale: Float = 1.0f,
    val format: ImageFormat = ImageFormat.JPEG,
    val isCompressing: Boolean = false,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val errorMessage: String? = null
)

class CompressViewModel(application: Application) : AndroidViewModel(application) {

    private val processingRepository = DefaultImageProcessingRepository(application)
    private val saveRepository = DefaultImageSaveRepository(application)
    private val settingsRepository = DefaultSettingsRepository(application)
    private val compressUseCase = CompressImageUseCase(processingRepository)
    private val saveUseCase = SaveImageUseCase(saveRepository)

    private val _uiState = MutableStateFlow(CompressUiState(
        format = settingsRepository.getImageFormat()
    ))
    val uiState: StateFlow<CompressUiState> = _uiState.asStateFlow()

    fun onImagesSelected(uris: List<Uri>) {
        _uiState.value = _uiState.value.copy(
            selectedImages = uris,
            currentIndex = 0,
            compressedImages = emptyMap(),
            imageInfos = emptyMap(),
            saveSuccess = false,
            errorMessage = null
        )
        loadImageInfos(uris)
        compressAllImages()
    }

    private fun loadImageInfos(uris: List<Uri>) {
        viewModelScope.launch {
            val infos = mutableMapOf<Uri, ImageProcessingRepository.ImageInfo>()
            uris.forEach { uri ->
                try {
                    infos[uri] = processingRepository.getImageInfo(uri)
                } catch (_: Exception) { }
            }
            _uiState.value = _uiState.value.copy(imageInfos = infos)
        }
    }

    fun onCurrentIndexChanged(index: Int) {
        _uiState.value = _uiState.value.copy(currentIndex = index)
    }

    fun onQualityChanged(quality: ImageQuality) {
        _uiState.value = _uiState.value.copy(quality = quality)
        compressAllImages()
    }

    fun onSizeScaleChanged(scale: Float) {
        _uiState.value = _uiState.value.copy(sizeScale = scale)
        compressAllImages()
    }

    private fun compressAllImages() {
        val state = _uiState.value
        if (state.selectedImages.isEmpty()) return

        _uiState.value = state.copy(isCompressing = true)

        viewModelScope.launch {
            val compressed = mutableMapOf<Uri, CompressedImage>()
            state.selectedImages.forEach { uri ->
                compressUseCase(uri, state.quality, state.sizeScale, state.format)
                    .onSuccess { compressed[uri] = it }
            }
            _uiState.value = _uiState.value.copy(
                compressedImages = compressed,
                isCompressing = false
            )
        }
    }

    fun saveCurrentImage() {
        val state = _uiState.value
        val currentUri = state.selectedImages.getOrNull(state.currentIndex) ?: return
        val compressed = state.compressedImages[currentUri] ?: return

        _uiState.value = state.copy(isSaving = true, saveSuccess = false)

        viewModelScope.launch {
            saveUseCase(compressed)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, saveSuccess = true)
                }
                .onFailure {
                    _uiState.value = _uiState.value.copy(
                        isSaving = false,
                        errorMessage = it.message
                    )
                }
        }
    }

    fun saveAllImages() {
        val state = _uiState.value
        if (state.compressedImages.isEmpty()) return

        _uiState.value = state.copy(isSaving = true, saveSuccess = false)

        viewModelScope.launch {
            var success = true
            state.compressedImages.values.forEach { compressed ->
                saveUseCase(compressed).onFailure { success = false }
            }
            _uiState.value = _uiState.value.copy(
                isSaving = false,
                saveSuccess = success,
                errorMessage = if (!success) "Some images failed to save" else null
            )
        }
    }

    fun getShareUri(): Uri? {
        val state = _uiState.value
        val currentUri = state.selectedImages.getOrNull(state.currentIndex) ?: return null
        val compressed = state.compressedImages[currentUri] ?: return null
        var shareUri: Uri? = null
        viewModelScope.launch {
            shareUri = saveRepository.getShareUri(compressed)
        }
        return shareUri
    }

    fun getCurrentCompressedImage(): CompressedImage? {
        val state = _uiState.value
        val currentUri = state.selectedImages.getOrNull(state.currentIndex) ?: return null
        return state.compressedImages[currentUri]
    }

    fun clearSaveSuccess() {
        _uiState.value = _uiState.value.copy(saveSuccess = false)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun clearImages() {
        _uiState.value = CompressUiState(format = settingsRepository.getImageFormat())
    }
}
