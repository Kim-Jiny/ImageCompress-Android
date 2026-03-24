package com.jiny.litephoto.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class SizeOption(val label: String, val scale: Float)

val sizeOptions = listOf(
    SizeOption("100%", 1.0f),
    SizeOption("75%", 0.75f),
    SizeOption("50%", 0.5f),
    SizeOption("25%", 0.25f)
)

@Composable
fun SizeSelector(
    selectedScale: Float,
    onScaleSelected: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        sizeOptions.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option.scale == selectedScale,
                onClick = { onScaleSelected(option.scale) },
                shape = SegmentedButtonDefaults.itemShape(
                    index = index,
                    count = sizeOptions.size
                ),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primary,
                    activeContentColor = MaterialTheme.colorScheme.onPrimary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text(
                    text = option.label,
                    fontSize = 12.sp
                )
            }
        }
    }
}
