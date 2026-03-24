package com.jiny.litephoto.presentation.compress

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.jiny.litephoto.R
import com.jiny.litephoto.data.ads.AdmobManager
import com.jiny.litephoto.data.repository.DefaultImageSaveRepository
import com.jiny.litephoto.presentation.components.AdBanner
import com.jiny.litephoto.presentation.components.ImageThumbnailRow
import com.jiny.litephoto.presentation.components.QualitySelector
import com.jiny.litephoto.presentation.components.SizeSelector
import kotlinx.coroutines.launch

@Composable
fun CompressScreen(
    viewModel: CompressViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onImagesSelected(uris)
        }
    }

    LaunchedEffect(uiState.saveSuccess) {
        if (uiState.saveSuccess) {
            Toast.makeText(
                context,
                context.getString(R.string.download_complete_body),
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

            Spacer(modifier = Modifier.height(16.dp))

            // Quality selector
            Text(
                text = stringResource(R.string.image_weight),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Text(
                text = stringResource(R.string.image_weight_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            QualitySelector(
                selected = uiState.quality,
                onQualitySelected = { viewModel.onQualityChanged(it) }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Size selector
            Text(
                text = stringResource(R.string.image_size),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Text(
                text = stringResource(R.string.image_size_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            SizeSelector(
                selectedScale = uiState.sizeScale,
                onScaleSelected = { viewModel.onSizeScaleChanged(it) }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.compress_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action buttons
            ActionButtons(
                isCompressing = uiState.isCompressing,
                isSaving = uiState.isSaving,
                hasImages = uiState.selectedImages.isNotEmpty(),
                onChangePhoto = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onShare = {
                    scope.launch {
                        val compressed = viewModel.getCurrentCompressedImage() ?: return@launch
                        val saveRepo = DefaultImageSaveRepository(context)
                        val shareUri = saveRepo.getShareUri(compressed)
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_STREAM, shareUri)
                            type = compressed.format.mimeType
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    }
                },
                onSave = {
                    val activity = context as? Activity
                    if (activity != null) {
                        AdmobManager.showRewardedInterstitialAd(activity) {
                            viewModel.saveCurrentImage()
                        }
                    } else {
                        viewModel.saveCurrentImage()
                    }
                }
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        AdBanner(adUnitId = AdmobManager.getCompressBannerAdUnitId())
        Spacer(modifier = Modifier.height(8.dp))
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
        if (currentUri != null) {
            Card(
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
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
                Text(
                    text = "→ ${formatFileSize(it.compressedSize)} (${(it.compressionRatio * 100).toInt()}%)",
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
private fun ActionButtons(
    isCompressing: Boolean,
    isSaving: Boolean,
    hasImages: Boolean,
    onChangePhoto: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit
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
            enabled = hasImages && !isCompressing && !isSaving,
            modifier = Modifier.weight(1f),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        ) {
            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text(stringResource(R.string.share), style = MaterialTheme.typography.labelMedium)
        }

        Button(
            onClick = onSave,
            enabled = hasImages && !isCompressing && !isSaving,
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
            Text(stringResource(R.string.save), style = MaterialTheme.typography.labelMedium)
        }
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes >= 1_000_000 -> String.format("%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000 -> String.format("%.1f KB", bytes / 1_000.0)
        else -> "$bytes B"
    }
}
