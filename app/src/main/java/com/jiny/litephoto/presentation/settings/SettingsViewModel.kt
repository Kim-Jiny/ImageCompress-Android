package com.jiny.litephoto.presentation.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.jiny.litephoto.data.repository.DefaultSettingsRepository
import com.jiny.litephoto.domain.model.ImageFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SettingsUiState(
    val appVersion: String = "",
    val imageFormat: ImageFormat = ImageFormat.JPEG
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = DefaultSettingsRepository(application)

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            appVersion = settingsRepository.getAppVersion(),
            imageFormat = settingsRepository.getImageFormat()
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    fun onImageFormatChanged(format: ImageFormat) {
        settingsRepository.setImageFormat(format)
        _uiState.value = _uiState.value.copy(imageFormat = format)
    }
}
