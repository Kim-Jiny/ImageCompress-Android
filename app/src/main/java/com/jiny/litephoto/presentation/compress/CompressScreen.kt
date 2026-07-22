package com.jiny.litephoto.presentation.compress

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.jiny.litephoto.R
import com.jiny.litephoto.data.ads.AdmobManager
import com.jiny.litephoto.domain.model.CompressionMode
import com.jiny.litephoto.domain.model.CompressionPreset
import com.jiny.litephoto.presentation.components.AdBanner
import com.jiny.litephoto.presentation.components.ImageThumbnailRow
import com.jiny.litephoto.presentation.components.QualitySelector
import com.jiny.litephoto.presentation.components.SizeSelector
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun CompressScreen(
    viewModel: CompressViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var appendMode by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            if (appendMode) {
                viewModel.addImages(uris)
            } else {
                viewModel.onImagesSelected(uris)
            }
        }
        appendMode = false
    }

    val replaceImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.replaceCurrentImage(uri)
        }
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            Toast.makeText(
                context,
                if (uiState.savedCount > 1) {
                    context.getString(R.string.images_saved_format, uiState.savedCount)
                } else {
                    context.getString(R.string.download_complete_body)
                },
                Toast.LENGTH_SHORT
            ).show()
            viewModel.clearSaveSuccess()
        }
    }

    LaunchedEffect(uiState.savePartialSuccess) {
        if (uiState.savePartialSuccess) {
            Toast.makeText(
                context,
                context.getString(
                    R.string.images_saved_partial_with_failure_format,
                    uiState.savedCount,
                    uiState.saveFailureCount
                ),
                Toast.LENGTH_SHORT
            ).show()
            viewModel.clearSaveSuccess()
        }
    }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.clearError()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.selectedImages.isEmpty()) {
            EmptyState(
                onAddPhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
        } else {
            OverviewCard(uiState = uiState)

            Spacer(modifier = Modifier.height(12.dp))

            ImageManagementBar(
                hasImages = uiState.selectedImages.isNotEmpty(),
                onAdd = {
                    appendMode = true
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onReplace = {
                    replaceImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onRemove = { viewModel.removeCurrentImage() },
                onClear = { viewModel.clearImages() }
            )

            Spacer(modifier = Modifier.height(12.dp))

            ImagePreviewSection(
                uiState = uiState,
                onPrevious = {
                    if (uiState.currentIndex > 0) {
                        viewModel.onCurrentIndexChanged(uiState.currentIndex - 1)
                    }
                },
                onNext = {
                    if (uiState.currentIndex < uiState.selectedImages.size - 1) {
                        viewModel.onCurrentIndexChanged(uiState.currentIndex + 1)
                    }
                }
            )

            if (uiState.selectedImages.size > 1) {
                Spacer(modifier = Modifier.height(8.dp))
                ImageThumbnailRow(
                    images = uiState.selectedImages,
                    selectedIndex = uiState.currentIndex,
                    onImageSelected = { viewModel.onCurrentIndexChanged(it) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            ImageInfoSection(uiState = uiState)

            if (uiState.selectedImages.size > 1) {
                Spacer(modifier = Modifier.height(12.dp))
                SummarySection(uiState = uiState)
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsSectionCard(
                title = stringResource(R.string.presets),
                description = stringResource(R.string.presets_body)
            ) {
                PresetSelector(
                    selectedPreset = uiState.selectedPreset,
                    onPresetSelected = viewModel::onPresetSelected
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            SettingsSectionCard(
                title = stringResource(R.string.compression_mode),
                description = stringResource(R.string.compression_mode_body)
            ) {
                CompressionModeSelector(
                    selectedMode = uiState.compressionMode,
                    onModeSelected = viewModel::onCompressionModeChanged
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (uiState.compressionMode == CompressionMode.QUALITY) {
                    InlineSectionTitle(stringResource(R.string.image_weight))
                    Text(
                        text = stringResource(R.string.image_weight_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    QualitySelector(
                        selected = uiState.quality,
                        onQualitySelected = { viewModel.onQualityChanged(it) },
                        modifier = Modifier.padding(horizontal = 0.dp)
                    )
                } else {
                    InlineSectionTitle(stringResource(R.string.target_file_size))
                    Text(
                        text = stringResource(
                            R.string.target_file_size_body,
                            formatFileSize(uiState.targetSizeBytes)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    TargetSizeSelector(
                        selectedSizeBytes = uiState.targetSizeBytes,
                        onSizeSelected = viewModel::onTargetSizeChanged
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            SettingsSectionCard(
                title = stringResource(R.string.image_size),
                description = stringResource(R.string.image_size_body)
            ) {
                SizeSelector(
                    selectedScale = uiState.sizeScale,
                    onScaleSelected = { viewModel.onSizeScaleChanged(it) },
                    modifier = Modifier.padding(horizontal = 0.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = stringResource(R.string.compress_notice),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (uiState.isCompressing && uiState.totalProgress > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                CompressionProgressSection(uiState = uiState)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Action buttons
            ActionButtons(
                isCompressing = uiState.isCompressing,
                isSaving = uiState.isSaving,
                hasImages = uiState.selectedImages.isNotEmpty(),
                hasCompressedImages = uiState.compressedImages.isNotEmpty(),
                onChangePhoto = {
                    appendMode = false
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onShare = {
                    scope.launch {
                        val sendIntent = if (uiState.selectedImages.size > 1) {
                            val shareUris = viewModel.getSelectedShareUris() ?: return@launch
                            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                                putParcelableArrayListExtra(Intent.EXTRA_STREAM, shareUris)
                                type = uiState.format.mimeType
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        } else {
                            val compressed = viewModel.getCurrentCompressedImage() ?: return@launch
                            val shareUri = viewModel.getCurrentShareUri() ?: return@launch
                            Intent(Intent.ACTION_SEND).apply {
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                type = compressed.format.mimeType
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    }
                },
                onSave = {
                    val activity = context as? Activity
                    if (activity != null) {
                        AdmobManager.showRewardedInterstitialAd(activity) {
                            if (uiState.selectedImages.size > 1) {
                                viewModel.saveAllImages()
                            } else {
                                viewModel.saveCurrentImage()
                            }
                        }
                    } else {
                        if (uiState.selectedImages.size > 1) {
                            viewModel.saveAllImages()
                        } else {
                            viewModel.saveCurrentImage()
                        }
                    }
                },
                onCancelSave = { viewModel.cancelSaving() },
                isMultiSelection = uiState.selectedImages.size > 1
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        AdBanner(adUnitId = AdmobManager.getCompressBannerAdUnitId())
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageManagementBar(
    hasImages: Boolean,
    onAdd: () -> Unit,
    onReplace: () -> Unit,
    onRemove: () -> Unit,
    onClear: () -> Unit
) {
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AssistChip(
            onClick = onAdd,
            label = { Text(stringResource(R.string.add_images)) },
            leadingIcon = { Icon(Icons.Default.AddPhotoAlternate, contentDescription = null) }
        )
        AssistChip(
            onClick = onReplace,
            enabled = hasImages,
            label = { Text(stringResource(R.string.replace_current)) },
            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) }
        )
        AssistChip(
            onClick = onRemove,
            enabled = hasImages,
            label = { Text(stringResource(R.string.remove_current)) },
            leadingIcon = { Icon(Icons.Default.DeleteOutline, contentDescription = null) }
        )
        AssistChip(
            onClick = onClear,
            enabled = hasImages,
            label = { Text(stringResource(R.string.clear_all)) },
            leadingIcon = { Icon(Icons.Default.ClearAll, contentDescription = null) }
        )
    }
}

@Composable
private fun OverviewCard(uiState: CompressUiState) {
    val modeLabel = stringResource(
        if (uiState.compressionMode == CompressionMode.QUALITY) R.string.quality_mode else R.string.target_mode
    )
    val presetLabel = stringResource(uiState.selectedPreset.labelResId)
    val currentCompressed = uiState.selectedImages.getOrNull(uiState.currentIndex)
        ?.let { uiState.compressedImages[it] }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.overview_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.multi_image_selected, uiState.selectedImages.size),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    R.string.current_image_position,
                    uiState.currentIndex + 1,
                    uiState.selectedImages.size
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(label = presetLabel)
                StatusPill(label = modeLabel)
            }
            Spacer(modifier = Modifier.height(12.dp))
            val statusText = when {
                currentCompressed != null && uiState.compressionMode == CompressionMode.TARGET_SIZE -> {
                    stringResource(
                        R.string.target_result_ready,
                        formatFileSize(currentCompressed.compressedSize)
                    )
                }
                currentCompressed != null -> {
                    stringResource(
                        R.string.ready_to_save_format,
                        formatFileSize(currentCompressed.compressedSize)
                    )
                }
                uiState.compressionMode == CompressionMode.TARGET_SIZE && uiState.isCompressing -> {
                    stringResource(
                        R.string.target_result_processing,
                        formatFileSize(uiState.targetSizeBytes)
                    )
                }
                uiState.compressionMode == CompressionMode.TARGET_SIZE -> {
                    stringResource(
                        R.string.target_result_pending,
                        formatFileSize(uiState.targetSizeBytes)
                    )
                }
                else -> null
            }
            if (statusText != null) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun StatusPill(label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    description: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InlineSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun CompressionProgressSection(uiState: CompressUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        LinearProgressIndicator(
            progress = { uiState.currentProgress.toFloat() / uiState.totalProgress.toFloat() },
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(
                R.string.compress_progress_format,
                uiState.currentProgress,
                uiState.totalProgress
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EmptyState(onAddPhoto: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Photo,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.add_photo_title),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.add_photo_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAddPhoto,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
            Spacer(modifier = Modifier.size(8.dp))
            Text(stringResource(R.string.select_images))
        }
    }
}

@Composable
private fun ImagePreviewSection(
    uiState: CompressUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        val currentUri = uiState.selectedImages.getOrNull(uiState.currentIndex)
        val compressed = currentUri?.let { uiState.compressedImages[it] }
        if (currentUri != null) {
            Card(
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                if (compressed != null) {
                    ComparePreview(
                        originalUri = currentUri,
                        compressedBytes = compressed.compressedData
                    )
                } else {
                    AsyncImage(
                        model = currentUri,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }

        if (uiState.selectedImages.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = uiState.currentIndex > 0
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Previous")
                }
                IconButton(
                    onClick = onNext,
                    enabled = uiState.currentIndex < uiState.selectedImages.size - 1
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Next")
                }
            }
        }
    }
}

@Composable
private fun ComparePreview(
    originalUri: Uri,
    compressedBytes: ByteArray
) {
    val dividerPosition = remember(originalUri, compressedBytes.size) { mutableFloatStateOf(0.5f) }

    Column {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(12.dp))
        ) {
            AsyncImage(
                model = originalUri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(dividerPosition.floatValue)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                AsyncImage(
                    model = compressedBytes,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .offset {
                        IntOffset((maxWidth.roundToPx() * dividerPosition.floatValue).roundToInt(), 0)
                    }
                    .background(MaterialTheme.colorScheme.onSurface)
            )
            CompareBadge(
                text = stringResource(R.string.original),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            )
            CompareBadge(
                text = stringResource(R.string.compressed),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.compare_preview),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        Slider(
            value = dividerPosition.floatValue,
            onValueChange = { dividerPosition.floatValue = it },
            valueRange = 0.1f..0.9f,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
    }
}

@Composable
private fun CompareBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

@Composable
private fun ImageInfoSection(uiState: CompressUiState) {
    val currentUri = uiState.selectedImages.getOrNull(uiState.currentIndex) ?: return
    val info = uiState.imageInfos[currentUri]
    val compressed = uiState.compressedImages[currentUri]

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            info?.let {
                Text(
                    text = it.name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${it.width} x ${it.height} • ${formatFileSize(it.size)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            compressed?.let {
                Spacer(modifier = Modifier.height(4.dp))
                val reduction = (100 - (it.compressionRatio * 100)).toInt().coerceAtLeast(0)
                Text(
                    text = if (uiState.compressionMode == CompressionMode.TARGET_SIZE) {
                        val targetMet = it.compressedSize <= uiState.targetSizeBytes
                        val status = if (targetMet) {
                            stringResource(R.string.target_matched)
                        } else {
                            stringResource(R.string.target_closest_result)
                        }
                        "→ ${formatFileSize(it.compressedSize)} · $status ${formatFileSize(uiState.targetSizeBytes)}"
                    } else {
                        "→ ${formatFileSize(it.compressedSize)} ($reduction%)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (compressed == null && uiState.compressionMode == CompressionMode.TARGET_SIZE) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        if (uiState.isCompressing) {
                            R.string.target_result_processing
                        } else {
                            R.string.target_result_pending
                        },
                        formatFileSize(uiState.targetSizeBytes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (uiState.isCompressing) {
                Spacer(modifier = Modifier.height(4.dp))
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp
                )
            }
        }
    }
}

@Composable
private fun SummarySection(uiState: CompressUiState) {
    val selectedInfos = uiState.selectedImages.mapNotNull { uiState.imageInfos[it] }
    val selectedCompressed = uiState.selectedImages.mapNotNull { uiState.compressedImages[it] }
    if (selectedInfos.isEmpty()) return

    val totalOriginal = selectedInfos.sumOf { it.size }
    val totalCompressed = selectedCompressed.sumOf { it.compressedSize }
    val savedPercent = if (selectedCompressed.isNotEmpty() && totalOriginal > 0) {
        ((1f - (totalCompressed.toFloat() / totalOriginal.toFloat())) * 100).toInt().coerceAtLeast(0)
    } else {
        0
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(R.string.summary_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (selectedCompressed.isEmpty()) {
                    stringResource(R.string.summary_pending)
                } else {
                    stringResource(
                        R.string.summary_sizes,
                        formatFileSize(totalOriginal),
                        formatFileSize(totalCompressed)
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = if (selectedCompressed.isEmpty()) {
                    stringResource(R.string.summary_waiting)
                } else {
                    stringResource(
                        R.string.summary_status,
                        selectedCompressed.size,
                        uiState.selectedImages.size,
                        savedPercent
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

private data class TargetSizeOption(val label: String, val bytes: Long)

private val targetSizeOptions = listOf(
    TargetSizeOption("100KB", 100_000L),
    TargetSizeOption("200KB", 200_000L),
    TargetSizeOption("500KB", 500_000L),
    TargetSizeOption("1MB", 1_000_000L)
)

@Composable
private fun PresetSelector(
    selectedPreset: CompressionPreset,
    onPresetSelected: (CompressionPreset) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        CompressionPreset.entries.forEach { preset ->
            FilterChip(
                selected = preset == selectedPreset,
                onClick = { onPresetSelected(preset) },
                label = { Text(stringResource(preset.labelResId)) }
            )
        }
    }
}

@Composable
private fun CompressionModeSelector(
    selectedMode: CompressionMode,
    onModeSelected: (CompressionMode) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        CompressionMode.entries.forEachIndexed { index, mode ->
            SegmentedButton(
                selected = mode == selectedMode,
                onClick = { onModeSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = CompressionMode.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = stringResource(
                        if (mode == CompressionMode.QUALITY) R.string.quality_mode else R.string.target_mode
                    ),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun TargetSizeSelector(
    selectedSizeBytes: Long,
    onSizeSelected: (Long) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        targetSizeOptions.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option.bytes == selectedSizeBytes,
                onClick = { onSizeSelected(option.bytes) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = targetSizeOptions.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(option.label, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ActionButtons(
    isCompressing: Boolean,
    isSaving: Boolean,
    hasImages: Boolean,
    hasCompressedImages: Boolean,
    isMultiSelection: Boolean,
    onChangePhoto: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onCancelSave: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = onChangePhoto,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        ) {
            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text(stringResource(R.string.select_images), style = MaterialTheme.typography.labelMedium)
        }

        Button(
            onClick = onShare,
            enabled = hasImages && hasCompressedImages && !isCompressing && !isSaving,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                stringResource(if (isMultiSelection) R.string.share_all else R.string.share),
                style = MaterialTheme.typography.labelMedium
            )
        }

        // While a batch is running the same button becomes the way out of it,
        // so a long multi-image save is not a one-way trip.
        Button(
            onClick = if (isSaving) onCancelSave else onSave,
            enabled = isSaving || (hasImages && hasCompressedImages && !isCompressing),
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            if (isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                stringResource(
                    when {
                        isSaving -> R.string.cancel
                        isMultiSelection -> R.string.save_all
                        else -> R.string.save
                    }
                ),
                style = MaterialTheme.typography.labelMedium
            )
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_000_000 -> String.format(Locale.getDefault(), "%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }
}
