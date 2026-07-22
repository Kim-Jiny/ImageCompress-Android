package com.jiny.litephoto.presentation.convert

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jiny.litephoto.LitePhotoApp
import com.jiny.litephoto.R
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FormatConvertUiState(
    val selectedImages: List<Uri> = emptyList(),
    val currentIndex: Int = 0,
    val outputFormat: ImageFormat = ImageFormat.JPEG,
    val quality: ImageQuality = ImageQuality.HIGH,
    val isConverting: Boolean = false,
    val progress: Float = 0f,
    val currentProgress: Int = 0,
    val totalProgress: Int = 0,
    val saveSuccess: Boolean = false,
    val savedCount: Int = 0,
    val failedCount: Int = 0,
    val errorMessage: String? = null
)

class FormatConvertViewModel(application: Application) : AndroidViewModel(application) {

    private val convertUseCase = (application as LitePhotoApp).container.convertFormatUseCase
    private var convertJob: Job? = null

    private val _uiState = MutableStateFlow(FormatConvertUiState())
    val uiState: StateFlow<FormatConvertUiState> = _uiState.asStateFlow()

    fun onImagesSelected(uris: List<Uri>) {
        _uiState.update { state ->
            state.copy(
                selectedImages = uris,
                currentIndex = 0,
                saveSuccess = false,
                savedCount = 0,
                failedCount = 0,
                errorMessage = null
            )
        }
    }

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _uiState.update { state ->
            val merged = (state.selectedImages + uris).distinct()
            state.copy(
                selectedImages = merged,
                currentIndex = state.currentIndex.coerceIn(0, merged.lastIndex),
                saveSuccess = false,
                errorMessage = null
            )
        }
    }

    fun onCurrentIndexChanged(index: Int) {
        _uiState.update { it.copy(currentIndex = index) }
    }

    fun replaceCurrentImage(uri: Uri) {
        _uiState.update { state ->
            if (state.selectedImages.isEmpty()) return@update state
            val updated = state.selectedImages.toMutableList()
            updated[state.currentIndex.coerceIn(updated.indices)] = uri
            val deduped = updated.distinct()
            state.copy(
                selectedImages = deduped,
                currentIndex = state.currentIndex.coerceIn(0, deduped.lastIndex),
                saveSuccess = false,
                errorMessage = null
            )
        }
    }

    fun removeCurrentImage() {
        _uiState.update { state ->
            if (state.selectedImages.isEmpty()) return@update state
            val updated = state.selectedImages.toMutableList()
            updated.removeAt(state.currentIndex.coerceIn(updated.indices))
            if (updated.isEmpty()) {
                FormatConvertUiState(
                    outputFormat = state.outputFormat,
                    quality = state.quality
                )
            } else {
                state.copy(
                    selectedImages = updated,
                    currentIndex = state.currentIndex.coerceIn(0, updated.lastIndex),
                    saveSuccess = false,
                    errorMessage = null
                )
            }
        }
    }

    fun onOutputFormatChanged(format: ImageFormat) {
        _uiState.update { it.copy(outputFormat = format) }
    }

    fun onQualityChanged(quality: ImageQuality) {
        _uiState.update { it.copy(quality = quality) }
    }

    fun convertAndSave() {
        val state = _uiState.value
        if (state.selectedImages.isEmpty() || state.isConverting) return

        _uiState.update {
            it.copy(
                isConverting = true,
                progress = 0f,
                saveSuccess = false,
                savedCount = 0,
                failedCount = 0,
                errorMessage = null
            )
        }

        convertJob = viewModelScope.launch {
            val result = convertUseCase.convert(
                uris = state.selectedImages,
                format = state.outputFormat,
                quality = state.quality,
                onProgress = { current, total ->
                    _uiState.update {
                        it.copy(
                            progress = current.toFloat() / total,
                            currentProgress = current,
                            totalProgress = total
                        )
                    }
                }
            )
            val app = getApplication<Application>()
            _uiState.update {
                it.copy(
                    isConverting = false,
                    saveSuccess = result.savedUris.isNotEmpty(),
                    savedCount = result.savedUris.size,
                    failedCount = result.failureCount,
                    progress = 1f,
                    errorMessage = when {
                        result.failureCount == 0 -> null
                        result.savedUris.isEmpty() -> app.getString(R.string.error_convert_all_failed)
                        else -> app.getString(
                            R.string.error_convert_partial_failed,
                            result.failureCount
                        )
                    }
                )
            }
        }
    }

    fun cancelConversion() {
        convertJob?.cancel()
        convertJob = null
        _uiState.update { it.copy(isConverting = false, progress = 0f) }
    }

    fun clearSaveSuccess() {
        _uiState.update { it.copy(saveSuccess = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearImages() {
        convertJob?.cancel()
        convertJob = null
        _uiState.value = FormatConvertUiState()
    }
}
