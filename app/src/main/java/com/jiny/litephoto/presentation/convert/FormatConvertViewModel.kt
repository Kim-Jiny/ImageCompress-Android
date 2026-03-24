package com.jiny.litephoto.presentation.convert

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jiny.litephoto.data.repository.DefaultImageProcessingRepository
import com.jiny.litephoto.data.repository.DefaultImageSaveRepository
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.usecase.ConvertFormatUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FormatConvertUiState(
    val selectedImages: List<Uri> = emptyList(),
    val outputFormat: ImageFormat = ImageFormat.JPEG,
    val quality: ImageQuality = ImageQuality.HIGH,
    val isConverting: Boolean = false,
    val progress: Float = 0f,
    val currentProgress: Int = 0,
    val totalProgress: Int = 0,
    val saveSuccess: Boolean = false,
    val savedCount: Int = 0,
    val errorMessage: String? = null
)

class FormatConvertViewModel(application: Application) : AndroidViewModel(application) {

    private val processingRepository = DefaultImageProcessingRepository(application)
    private val saveRepository = DefaultImageSaveRepository(application)
    private val convertUseCase = ConvertFormatUseCase(processingRepository, saveRepository)

    private val _uiState = MutableStateFlow(FormatConvertUiState())
    val uiState: StateFlow<FormatConvertUiState> = _uiState.asStateFlow()

    fun onImagesSelected(uris: List<Uri>) {
        _uiState.value = _uiState.value.copy(
            selectedImages = uris,
            saveSuccess = false,
            errorMessage = null
        )
    }

    fun onOutputFormatChanged(format: ImageFormat) {
        _uiState.value = _uiState.value.copy(outputFormat = format)
    }

    fun onQualityChanged(quality: ImageQuality) {
        _uiState.value = _uiState.value.copy(quality = quality)
    }

    fun convertAndSave() {
        val state = _uiState.value
        if (state.selectedImages.isEmpty()) return

        _uiState.value = state.copy(
            isConverting = true,
            progress = 0f,
            saveSuccess = false,
            errorMessage = null
        )

        viewModelScope.launch {
            convertUseCase.convert(
                uris = state.selectedImages,
                format = state.outputFormat,
                quality = state.quality,
                onProgress = { current, total ->
                    _uiState.value = _uiState.value.copy(
                        progress = current.toFloat() / total,
                        currentProgress = current,
                        totalProgress = total
                    )
                }
            ).onSuccess { savedUris ->
                _uiState.value = _uiState.value.copy(
                    isConverting = false,
                    saveSuccess = true,
                    savedCount = savedUris.size,
                    progress = 1f
                )
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    isConverting = false,
                    errorMessage = error.message
                )
            }
        }
    }

    fun clearSaveSuccess() {
        _uiState.value = _uiState.value.copy(saveSuccess = false)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun clearImages() {
        _uiState.value = FormatConvertUiState()
    }
}
