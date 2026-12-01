package com.maksimowiczm.foodyou.nutritionocr.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.maksimowiczm.foodyou.nutritionocr.model.ParsedNutritionLabel

@Composable
expect fun NutritionLabelScannerScreen(
    onApply: (ParsedNutritionLabel) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
)
