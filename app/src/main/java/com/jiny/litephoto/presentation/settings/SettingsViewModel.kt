package com.jiny.litephoto.presentation.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jiny.litephoto.LitePhotoApp
import com.jiny.litephoto.data.ads.ConsentManager
import com.jiny.litephoto.domain.model.ImageFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val appVersion: String = "",
    val imageFormat: ImageFormat = ImageFormat.JPEG,
    val preserveMetadata: Boolean = false,
    val privacyOptionsRequired: Boolean = false
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = (application as LitePhotoApp).container.settingsRepository

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            appVersion = settingsRepository.getAppVersion(),
            imageFormat = settingsRepository.getImageFormat(),
            preserveMetadata = settingsRepository.getPreserveMetadata()
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            ConsentManager.privacyOptionsRequired.collect { required ->
                _uiState.update { it.copy(privacyOptionsRequired = required) }
            }
        }
    }

    fun onImageFormatChanged(format: ImageFormat) {
        settingsRepository.setImageFormat(format)
        _uiState.update { it.copy(imageFormat = format) }
    }

    fun onPreserveMetadataChanged(preserve: Boolean) {
        settingsRepository.setPreserveMetadata(preserve)
        _uiState.update { it.copy(preserveMetadata = preserve) }
    }
}
