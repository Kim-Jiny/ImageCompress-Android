package com.jiny.litephoto.presentation.compress

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.util.Log
import com.jiny.litephoto.LitePhotoApp
import com.jiny.litephoto.R
import com.jiny.litephoto.domain.model.CompressedImage
import com.jiny.litephoto.domain.model.CompressionMode
import com.jiny.litephoto.domain.model.CompressionPreset
import com.jiny.litephoto.domain.model.CompressionRequest
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.domain.model.ImageQuality
import com.jiny.litephoto.domain.repository.ImageProcessingRepository
import com.jiny.litephoto.domain.usecase.CreateCompressedImageUseCase
import com.jiny.litephoto.domain.usecase.GetShareUriUseCase
import com.jiny.litephoto.domain.usecase.SaveImageUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.coroutineContext

data class CompressUiState(
    val selectedImages: List<Uri> = emptyList(),
    val currentIndex: Int = 0,
    val imageInfos: Map<Uri, ImageProcessingRepository.ImageInfo> = emptyMap(),
    val compressedImages: Map<Uri, CompressedImage> = emptyMap(),
    val selectedPreset: CompressionPreset = CompressionPreset.CUSTOM,
    val compressionMode: CompressionMode = CompressionMode.QUALITY,
    val quality: ImageQuality = ImageQuality.HIGH,
    val targetSizeBytes: Long = 200_000L,
    val sizeScale: Float = 1.0f,
    val format: ImageFormat = ImageFormat.JPEG,
    val isCompressing: Boolean = false,
    val currentProgress: Int = 0,
    val totalProgress: Int = 0,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    val savePartialSuccess: Boolean = false,
    val savedCount: Int = 0,
    val saveFailureCount: Int = 0,
    val errorMessage: String? = null
)

class CompressViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "CompressViewModel"

        /**
         * Each retained entry holds the full encoded image in a ByteArray, so the
         * cache is bounded to keep large multi-selections off the heap.
         */
        private const val MAX_CACHED_RESULTS = 4
    }

    private val container = (application as LitePhotoApp).container
    private val processingRepository = container.imageProcessingRepository
    private val settingsRepository = container.settingsRepository
    private val createCompressedImageUseCase = container.createCompressedImageUseCase
    private val getShareUriUseCase = container.getShareUriUseCase
    private val saveUseCase = container.saveImageUseCase
    private var compressJob: Job? = null
    private var saveJob: Job? = null
    private var infoJob: Job? = null

    private val _uiState = MutableStateFlow(
        CompressUiState(format = settingsRepository.getImageFormat())
    )
    val uiState: StateFlow<CompressUiState> = _uiState.asStateFlow()

    fun onImagesSelected(uris: List<Uri>) {
        _uiState.update { state ->
            state.copy(
                selectedImages = uris,
                currentIndex = 0,
                compressedImages = emptyMap(),
                imageInfos = emptyMap(),
                saveSuccess = false,
                savePartialSuccess = false,
                savedCount = 0,
                saveFailureCount = 0,
                errorMessage = null
            )
        }
        loadImageInfos(uris)
        compressCurrentPreview(showError = false)
    }

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val merged = _uiState.updateAndGetImages { state ->
            (state.selectedImages + uris).distinct()
        }
        loadImageInfos(merged)
        compressCurrentPreview(showError = false)
    }

    fun replaceCurrentImage(uri: Uri) {
        if (_uiState.value.selectedImages.isEmpty()) return
        val updated = _uiState.updateAndGetImages { state ->
            state.selectedImages.toMutableList()
                .apply { this[state.currentIndex.coerceIn(indices)] = uri }
                .distinct()
        }
        loadImageInfos(updated)
        compressCurrentPreview(showError = false)
    }

    fun removeCurrentImage() {
        if (_uiState.value.selectedImages.isEmpty()) return
        val updated = _uiState.updateAndGetImages { state ->
            state.selectedImages.toMutableList()
                .apply { removeAt(state.currentIndex.coerceIn(indices)) }
        }
        if (updated.isEmpty()) {
            clearImages()
            return
        }
        loadImageInfos(updated)
        compressCurrentPreview(showError = false)
    }

    /**
     * Recomputes the selection inside a single atomic update so a concurrent
     * compression result cannot be clobbered by a stale snapshot.
     */
    private inline fun MutableStateFlow<CompressUiState>.updateAndGetImages(
        transform: (CompressUiState) -> List<Uri>
    ): List<Uri> {
        var result: List<Uri> = emptyList()
        update { state ->
            result = transform(state)
            state.copy(
                selectedImages = result,
                currentIndex = if (result.isEmpty()) 0 else {
                    state.currentIndex.coerceIn(0, result.lastIndex)
                },
                compressedImages = emptyMap(),
                imageInfos = emptyMap(),
                errorMessage = null
            )
        }
        return result
    }

    private fun loadImageInfos(uris: List<Uri>) {
        infoJob?.cancel()
        infoJob = viewModelScope.launch {
            val infos = mutableMapOf<Uri, ImageProcessingRepository.ImageInfo>()
            uris.forEach { uri ->
                coroutineContext.ensureActive()
                try {
                    infos[uri] = processingRepository.getImageInfo(uri)
                } catch (error: Exception) {
                    Log.w(TAG, "Unable to read image info for $uri", error)
                }
            }
            _uiState.update { it.copy(imageInfos = infos) }
        }
    }

    fun onCurrentIndexChanged(index: Int) {
        _uiState.update { it.copy(currentIndex = index) }
        compressCurrentPreview(showError = false)
    }

    fun onQualityChanged(quality: ImageQuality) {
        updateCompressionSettings { it.copy(quality = quality) }
    }

    fun onCompressionModeChanged(mode: CompressionMode) {
        updateCompressionSettings { it.copy(compressionMode = mode) }
    }

    fun onTargetSizeChanged(targetSizeBytes: Long) {
        updateCompressionSettings { it.copy(targetSizeBytes = targetSizeBytes) }
    }

    /** null = no target (quality mode), otherwise fit each photo under [bytes]. */
    fun onTargetSelected(bytes: Long?) {
        updateCompressionSettings { state ->
            if (bytes == null) {
                state.copy(compressionMode = CompressionMode.QUALITY)
            } else {
                state.copy(compressionMode = CompressionMode.TARGET_SIZE, targetSizeBytes = bytes)
            }
        }
    }

    fun onSizeScaleChanged(scale: Float) {
        updateCompressionSettings { it.copy(sizeScale = scale) }
    }

    private inline fun updateCompressionSettings(
        crossinline transform: (CompressUiState) -> CompressUiState
    ) {
        _uiState.update { state ->
            transform(state).copy(
                compressedImages = emptyMap(),
                selectedPreset = CompressionPreset.CUSTOM
            )
        }
        compressCurrentPreview(showError = false)
    }

    fun onPresetSelected(preset: CompressionPreset) {
        if (preset == CompressionPreset.CUSTOM) {
            _uiState.update { it.copy(selectedPreset = preset) }
            return
        }

        _uiState.update { state ->
            state.copy(
                selectedPreset = preset,
                compressionMode = preset.mode ?: state.compressionMode,
                quality = preset.quality ?: state.quality,
                targetSizeBytes = preset.targetSizeBytes ?: state.targetSizeBytes,
                sizeScale = preset.sizeScale ?: state.sizeScale,
                compressedImages = emptyMap()
            )
        }
        compressCurrentPreview(showError = false)
    }

    private fun compressCurrentPreview(showError: Boolean) {
        val state = _uiState.value
        if (state.selectedImages.isEmpty()) return
        val currentUri = state.selectedImages.getOrNull(state.currentIndex) ?: return
        if (state.compressedImages.containsKey(currentUri) && !state.isCompressing) return

        compressJob?.cancel()
        _uiState.update {
            it.copy(
                isCompressing = true,
                currentProgress = 0,
                totalProgress = 1,
                errorMessage = null
            )
        }

        compressJob = viewModelScope.launch {
            val result = createCompressedImageUseCase(createCompressionRequest(state, currentUri))
            result.onFailure { Log.e(TAG, "Preview compression failed for $currentUri", it) }
            _uiState.update { current ->
                current.copy(
                    compressedImages = result.getOrNull()
                        ?.let { current.compressedImages.plusBounded(currentUri, it) }
                        ?: current.compressedImages,
                    isCompressing = false,
                    currentProgress = 1,
                    errorMessage = result.exceptionOrNull()
                        ?.takeIf { showError }
                        ?.toReadableMessage(R.string.error_compress_current_failed)
                        ?: current.errorMessage
                )
            }
        }
    }

    fun saveCurrentImage() {
        val state = _uiState.value
        val currentUri = state.selectedImages.getOrNull(state.currentIndex) ?: return
        if (state.isSaving) return

        _uiState.update {
            it.copy(
                isSaving = true,
                saveSuccess = false,
                savePartialSuccess = false,
                savedCount = 0,
                saveFailureCount = 0
            )
        }

        saveJob = viewModelScope.launch {
            val compressed = state.compressedImages[currentUri]
                ?: createCompressedImageUseCase(createCompressionRequest(state, currentUri)).getOrElse {
                    Log.e(TAG, "Save current compression failed for $currentUri", it)
                    _uiState.update { current ->
                        current.copy(
                            isSaving = false,
                            errorMessage = it.toReadableMessage(R.string.error_compress_current_failed)
                        )
                    }
                    return@launch
                }
            saveUseCase(compressed)
                .onSuccess {
                    _uiState.update { current ->
                        current.copy(
                            isSaving = false,
                            saveSuccess = true,
                            savedCount = 1,
                            saveFailureCount = 0
                        )
                    }
                }
                .onFailure { error ->
                    Log.e(TAG, "Save current failed for $currentUri", error)
                    _uiState.update { current ->
                        current.copy(
                            isSaving = false,
                            errorMessage = error.toReadableMessage(R.string.error_save_all_failed)
                        )
                    }
                }
        }
    }

    fun saveAllImages() {
        val state = _uiState.value
        if (state.selectedImages.isEmpty() || state.isSaving) return

        _uiState.update {
            it.copy(
                isSaving = true,
                saveSuccess = false,
                savePartialSuccess = false,
                savedCount = 0,
                saveFailureCount = 0
            )
        }

        saveJob = viewModelScope.launch {
            var successCount = 0
            var failureCount = 0
            val total = state.selectedImages.size

            state.selectedImages.forEach { uri ->
                coroutineContext.ensureActive()
                // Results are intentionally not cached here: holding every encoded
                // image in the UI state is what makes large batches run out of memory.
                val compressed = _uiState.value.compressedImages[uri]
                    ?: createCompressedImageUseCase(createCompressionRequest(state, uri)).getOrElse {
                        Log.e(TAG, "Save all compression failed for $uri", it)
                        failureCount++
                        return@forEach
                    }
                saveUseCase(compressed)
                    .onSuccess { successCount++ }
                    .onFailure { error ->
                        Log.e(TAG, "Save all failed for $uri", error)
                        failureCount++
                    }
            }

            val app = getApplication<Application>()
            _uiState.update { current ->
                current.copy(
                    isSaving = false,
                    saveSuccess = successCount == total && successCount > 0,
                    savePartialSuccess = successCount in 1 until total,
                    savedCount = successCount,
                    saveFailureCount = failureCount,
                    // Partial results are already surfaced by the savePartialSuccess
                    // toast, so only a total failure needs an error message here.
                    errorMessage = if (successCount == 0 && failureCount > 0) {
                        app.getString(R.string.error_save_all_failed)
                    } else {
                        null
                    }
                )
            }
        }
    }

    fun cancelSaving() {
        saveJob?.cancel()
        saveJob = null
        _uiState.update { it.copy(isSaving = false) }
    }

    suspend fun getCurrentShareUri(): Uri? {
        val state = _uiState.value
        val currentUri = state.selectedImages.getOrNull(state.currentIndex) ?: return null
        val compressed = state.compressedImages[currentUri]
            ?: createCompressedImageUseCase(createCompressionRequest(state, currentUri)).getOrElse {
                Log.e(TAG, "Share current compression failed for $currentUri", it)
                return null
            }
        return getShareUriUseCase(compressed).getOrNull()
    }

    suspend fun getSelectedShareUris(): ArrayList<Uri>? {
        val state = _uiState.value
        if (state.selectedImages.isEmpty()) return null
        val shareUris = ArrayList<Uri>(state.selectedImages.size)
        // Share URIs are resolved one at a time so only a single encoded image is
        // resident at any point, instead of the whole selection.
        state.selectedImages.forEach { uri ->
            coroutineContext.ensureActive()
            val compressed = state.compressedImages[uri]
                ?: createCompressedImageUseCase(createCompressionRequest(state, uri)).getOrElse {
                    Log.e(TAG, "Share all compression failed for $uri", it)
                    return@forEach
                }
            getShareUriUseCase(compressed).getOrNull()?.let { shareUris += it }
        }
        return shareUris.takeIf { it.isNotEmpty() }
    }

    fun getCurrentCompressedImage(): CompressedImage? {
        val state = _uiState.value
        val currentUri = state.selectedImages.getOrNull(state.currentIndex) ?: return null
        return state.compressedImages[currentUri]
    }

    fun clearSaveSuccess() {
        _uiState.update {
            it.copy(
                saveSuccess = false,
                savePartialSuccess = false,
                saveFailureCount = 0
            )
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun clearImages() {
        compressJob?.cancel()
        saveJob?.cancel()
        infoJob?.cancel()
        compressJob = null
        saveJob = null
        infoJob = null
        _uiState.value = CompressUiState(format = settingsRepository.getImageFormat())
    }

    private fun Map<Uri, CompressedImage>.plusBounded(
        uri: Uri,
        image: CompressedImage
    ): Map<Uri, CompressedImage> {
        val merged = LinkedHashMap(this)
        merged.remove(uri)
        merged[uri] = image
        while (merged.size > MAX_CACHED_RESULTS) {
            merged.remove(merged.keys.first())
        }
        return merged
    }

    private fun createCompressionRequest(
        state: CompressUiState,
        uri: Uri
    ): CompressionRequest = CompressionRequest(
        uri = uri,
        mode = state.compressionMode,
        quality = state.quality,
        targetSizeBytes = state.targetSizeBytes,
        sizeScale = state.sizeScale,
        format = state.format
    )

    private fun Throwable.toReadableMessage(defaultResId: Int): String {
        val app = getApplication<Application>()
        val defaultMessage = app.getString(defaultResId)
        val detail = message?.takeIf { it.isNotBlank() }
            ?: cause?.message?.takeIf { it.isNotBlank() }
        return if (detail == null) {
            defaultMessage
        } else {
            "$defaultMessage\n${app.getString(R.string.error_cause_format, detail)}"
        }
    }
}
