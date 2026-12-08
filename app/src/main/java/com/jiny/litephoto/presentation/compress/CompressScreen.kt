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
import androidx.compose.ui.graphics.Color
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import com.jiny.litephoto.presentation.components.AppCard
import com.jiny.litephoto.presentation.components.SavedPill
import com.jiny.litephoto.presentation.components.SavingsBar
import com.jiny.litephoto.presentation.components.SectionLabel
import java.util.Locale

private data class TargetOption(val label: String?, val bytes: Long?)

private val targetOptions = listOf(
    TargetOption(null, null),
    TargetOption("200KB", 200_000L),
    TargetOption("500KB", 500_000L),
    TargetOption("1MB", 1_000_000L),
    TargetOption("2MB", 2_000_000L),
    TargetOption("5MB", 5_000_000L)
)

@Composable
fun CompressScreen(
    viewModel: CompressViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var appendMode by remember { mutableStateOf(false) }
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            if (appendMode) viewModel.addImages(uris) else viewModel.onImagesSelected(uris)
        }
        appendMode = false
    }

    val replaceImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.replaceCurrentImage(uri)
    }

    fun launchPicker(append: Boolean) {
        appendMode = append
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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

    val hasImages = uiState.selectedImages.isNotEmpty()
    val multi = uiState.selectedImages.size > 1

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            CompressHeader(
                hasImages = hasImages,
                onAdd = { launchPicker(append = true) },
                onReplace = {
                    replaceImageLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onClear = { viewModel.clearImages() }
            )

            if (!hasImages) {
                EmptyState(onAddPhoto = { launchPicker(append = false) })
            } else {
                ImagePreviewSection(
                    uiState = uiState,
                    onPrevious = {
                        if (uiState.currentIndex > 0) viewModel.onCurrentIndexChanged(uiState.currentIndex - 1)
                    },
                    onNext = {
                        if (uiState.currentIndex < uiState.selectedImages.size - 1) {
                            viewModel.onCurrentIndexChanged(uiState.currentIndex + 1)
                        }
                    }
                )

                if (multi) {
                    Spacer(modifier = Modifier.height(12.dp))
                    ImageThumbnailRow(
                        images = uiState.selectedImages,
                        selectedIndex = uiState.currentIndex,
                        onImageSelected = { viewModel.onCurrentIndexChanged(it) },
                        horizontalPadding = 0.dp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                SummaryCard(uiState = uiState, onRemove = { viewModel.removeCurrentImage() })

                Spacer(modifier = Modifier.height(16.dp))
                SettingsCard(
                    uiState = uiState,
                    advancedExpanded = advancedExpanded,
                    onToggleAdvanced = { advancedExpanded = !advancedExpanded },
                    onPresetSelected = viewModel::onPresetSelected,
                    onTargetSelected = viewModel::onTargetSelected,
                    onQualityChanged = viewModel::onQualityChanged,
                    onSizeScaleChanged = viewModel::onSizeScaleChanged
                )

                if (uiState.isCompressing && uiState.totalProgress > 0) {
                    Spacer(modifier = Modifier.height(12.dp))
                    CompressionProgressSection(uiState = uiState)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (hasImages) {
            BottomActionBar(
                isCompressing = uiState.isCompressing,
                isSaving = uiState.isSaving,
                hasCompressedImages = uiState.compressedImages.isNotEmpty(),
                isMultiSelection = multi,
                onShare = {
                    scope.launch {
                        val sendIntent = if (multi) {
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
                    val save = {
                        if (multi) viewModel.saveAllImages() else viewModel.saveCurrentImage()
                    }
                    val activity = context as? Activity
                    if (activity != null) {
                        AdmobManager.showRewardedInterstitialAd(activity) { save() }
                    } else {
                        save()
                    }
                },
                onCancelSave = { viewModel.cancelSaving() }
            )
        }

        AdBanner(adUnitId = AdmobManager.getCompressBannerAdUnitId())
    }
}

@Composable
private fun CompressHeader(
    hasImages: Boolean,
    onAdd: () -> Unit,
    onReplace: () -> Unit,
    onClear: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 20.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.compress),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.weight(1f)
        )
        if (hasImages) {
            FilledTonalIconButton(
                onClick = onAdd,
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = stringResource(R.string.add_images))
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, contentDescription = null)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.replace_current)) },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = { menuOpen = false; onReplace() }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.clear_all)) },
                        leadingIcon = { Icon(Icons.Default.ClearAll, contentDescription = null) },
                        onClick = { menuOpen = false; onClear() }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyState(onAddPhoto: () -> Unit) {
    AppCard(contentPadding = 32) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Photo,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.add_photo_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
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
                modifier = Modifier.height(54.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.select_images), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun ImagePreviewSection(
    uiState: CompressUiState,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val currentUri = uiState.selectedImages.getOrNull(uiState.currentIndex) ?: return
    val compressed = uiState.compressedImages[currentUri]

    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            if (compressed != null) {
                ComparePreview(originalUri = currentUri, compressedBytes = compressed.compressedData)
            } else {
                AsyncImage(
                    model = currentUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(3f / 2f)
                        .clip(RoundedCornerShape(20.dp))
                )
            }
        }

        if (uiState.selectedImages.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PreviewArrow(Icons.Default.ChevronLeft, uiState.currentIndex > 0, onPrevious)
                PreviewArrow(
                    Icons.Default.ChevronRight,
                    uiState.currentIndex < uiState.selectedImages.size - 1,
                    onNext
                )
            }
        }
    }
}

@Composable
private fun PreviewArrow(icon: androidx.compose.ui.graphics.vector.ImageVector, enabled: Boolean, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .alpha(if (enabled) 1f else 0f)
            .size(40.dp)
            .background(Color.Black.copy(alpha = 0.4f), CircleShape)
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
    }
}

@Composable
private fun SummaryCard(uiState: CompressUiState, onRemove: () -> Unit) {
    val uri = uiState.selectedImages.getOrNull(uiState.currentIndex) ?: return
    val info = uiState.imageInfos[uri]
    val compressed = uiState.compressedImages[uri]
    val multi = uiState.selectedImages.size > 1

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = info?.name.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = info?.date.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (multi) {
                Text(
                    text = "${uiState.currentIndex + 1} / ${uiState.selectedImages.size}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.DeleteOutline, contentDescription = stringResource(R.string.remove_current))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = compressed?.let { formatFileSize(it.compressedSize) } ?: "—",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )
            if (info != null) {
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = formatFileSize(info.size),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = TextDecoration.LineThrough,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            if (compressed != null) {
                val saved = (100 - (compressed.compressionRatio * 100)).toInt()
                if (saved > 0) SavedPill(percent = saved)
            }
            if (uiState.isCompressing) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            }
        }

        if (compressed != null) {
            Spacer(modifier = Modifier.height(10.dp))
            SavingsBar(ratio = compressed.compressionRatio)
        }

        info?.let {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${it.width} × ${it.height} · ${uiState.format.displayName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (compressed != null && uiState.compressionMode == CompressionMode.TARGET_SIZE) {
            val matched = compressed.compressedSize <= uiState.targetSizeBytes
            Text(
                text = "${stringResource(if (matched) R.string.target_matched else R.string.target_closest_result)} " +
                    formatFileSize(uiState.targetSizeBytes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (multi) {
            val infos = uiState.selectedImages.mapNotNull { uiState.imageInfos[it] }
            val results = uiState.selectedImages.mapNotNull { uiState.compressedImages[it] }
            if (results.isNotEmpty() && infos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        R.string.summary_sizes,
                        formatFileSize(infos.sumOf { it.size }),
                        formatFileSize(results.sumOf { it.compressedSize })
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun SettingsCard(
    uiState: CompressUiState,
    advancedExpanded: Boolean,
    onToggleAdvanced: () -> Unit,
    onPresetSelected: (CompressionPreset) -> Unit,
    onTargetSelected: (Long?) -> Unit,
    onQualityChanged: (com.jiny.litephoto.domain.model.ImageQuality) -> Unit,
    onSizeScaleChanged: (Float) -> Unit
) {
    val targetActive = uiState.compressionMode == CompressionMode.TARGET_SIZE

    AppCard {
        SectionLabel(stringResource(R.string.presets))
        Spacer(modifier = Modifier.height(10.dp))
        PresetSelector(selectedPreset = uiState.selectedPreset, onPresetSelected = onPresetSelected)

        Spacer(modifier = Modifier.height(20.dp))
        SectionLabel(stringResource(R.string.target_file_size))
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            targetOptions.forEach { option ->
                val selected = if (option.bytes == null) !targetActive
                else targetActive && uiState.targetSizeBytes == option.bytes
                FilterChip(
                    selected = selected,
                    onClick = { onTargetSelected(option.bytes) },
                    label = { Text(option.label ?: stringResource(R.string.target_off)) }
                )
            }
        }
        if (targetActive) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.target_file_size_body, formatFileSize(uiState.targetSizeBytes)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        TextButton(onClick = onToggleAdvanced, modifier = Modifier.padding(top = 4.dp)) {
            Text(stringResource(R.string.advanced_settings), fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.size(4.dp))
            Icon(
                imageVector = if (advancedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = advancedExpanded) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                Column(modifier = Modifier.alpha(if (targetActive) 0.4f else 1f)) {
                    SectionLabel(stringResource(R.string.image_weight))
                    Spacer(modifier = Modifier.height(8.dp))
                    QualitySelector(selected = uiState.quality, onQualitySelected = onQualityChanged)
                }
                Spacer(modifier = Modifier.height(20.dp))
                SectionLabel(stringResource(R.string.image_size))
                Spacer(modifier = Modifier.height(8.dp))
                SizeSelector(selectedScale = uiState.sizeScale, onScaleSelected = onSizeScaleChanged)
            }
        }
    }
}

@Composable
private fun PresetSelector(
    selectedPreset: CompressionPreset,
    onPresetSelected: (CompressionPreset) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
private fun BottomActionBar(
    isCompressing: Boolean,
    isSaving: Boolean,
    hasCompressedImages: Boolean,
    isMultiSelection: Boolean,
    onShare: () -> Unit,
    onSave: () -> Unit,
    onCancelSave: () -> Unit
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilledTonalIconButton(
                onClick = onShare,
                enabled = hasCompressedImages && !isCompressing && !isSaving,
                modifier = Modifier.size(54.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(
                    Icons.Default.Share,
                    contentDescription = stringResource(if (isMultiSelection) R.string.share_all else R.string.share)
                )
            }

            // While a batch is running the same button becomes the way out of it.
            Button(
                onClick = if (isSaving) onCancelSave else onSave,
                enabled = isSaving || (hasCompressedImages && !isCompressing),
                modifier = Modifier.weight(1f).height(54.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    stringResource(
                        when {
                            isSaving -> R.string.cancel
                            isMultiSelection -> R.string.save_all
                            else -> R.string.save
                        }
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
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
                .aspectRatio(3f / 2f)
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

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_000_000 -> String.format(Locale.getDefault(), "%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000 -> String.format(Locale.getDefault(), "%.1f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }
}
