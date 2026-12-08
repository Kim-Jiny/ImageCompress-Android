package com.jiny.litephoto.presentation.settings

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jiny.litephoto.R
import com.jiny.litephoto.data.ads.AdmobManager
import com.jiny.litephoto.data.ads.ConsentManager
import com.jiny.litephoto.domain.model.ImageFormat
import com.jiny.litephoto.presentation.components.AdBanner

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 20.dp)
    ) {
        Text(
            text = stringResource(R.string.setting),
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 0.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Version info
        SettingsCard(
            icon = Icons.Default.Info,
            title = stringResource(R.string.current_version, uiState.appVersion),
            subtitle = stringResource(R.string.latest_version),
            onClick = null
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Image format
        var formatMenuExpanded by remember { mutableStateOf(false) }
        SettingsCard(
            icon = Icons.Default.Image,
            title = stringResource(R.string.photo_extension_settings),
            subtitle = uiState.imageFormat.displayName,
            onClick = { formatMenuExpanded = true }
        ) {
            DropdownMenu(
                expanded = formatMenuExpanded,
                onDismissRequest = { formatMenuExpanded = false }
            ) {
                ImageFormat.entries.forEach { format ->
                    DropdownMenuItem(
                        text = { Text(format.displayName) },
                        onClick = {
                            viewModel.onImageFormatChanged(format)
                            formatMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Metadata preservation
        SettingsCard(
            icon = Icons.Default.PhotoCamera,
            title = stringResource(R.string.preserve_metadata),
            subtitle = stringResource(
                if (uiState.preserveMetadata) {
                    R.string.preserve_metadata_on
                } else {
                    R.string.preserve_metadata_off
                }
            ),
            onClick = { viewModel.onPreserveMetadataChanged(!uiState.preserveMetadata) }
        ) {
            Switch(
                checked = uiState.preserveMetadata,
                onCheckedChange = { viewModel.onPreserveMetadataChanged(it) }
            )
        }

        if (uiState.privacyOptionsRequired) {
            Spacer(modifier = Modifier.height(12.dp))

            // Ad consent (required by AdMob wherever a CMP applies)
            SettingsCard(
                icon = Icons.Default.PrivacyTip,
                title = stringResource(R.string.privacy_options),
                subtitle = stringResource(R.string.privacy_options_body),
                onClick = {
                    (context as? Activity)?.let { ConsentManager.showPrivacyOptionsForm(it) }
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Contact us
        SettingsCard(
            icon = Icons.AutoMirrored.Filled.HelpOutline,
            title = stringResource(R.string.contact_us),
            subtitle = "kjinyz@naver.com",
            onClick = {
                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_EMAIL, arrayOf("kjinyz@naver.com"))
                    putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.email_title))
                    putExtra(Intent.EXTRA_TEXT, context.getString(R.string.email_body))
                }
                if (emailIntent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(emailIntent)
                } else {
                    context.startActivity(Intent.createChooser(emailIntent, null))
                }
            }
        )

        Spacer(modifier = Modifier.weight(1f))
        AdBanner(adUnitId = AdmobManager.getSettingsBannerAdUnitId())
        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun SettingsCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)?,
    content: @Composable (() -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (content != null) {
                Spacer(modifier = Modifier.width(12.dp))
                content()
            }
        }
    }
}
