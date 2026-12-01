package com.maksimowiczm.foodyou.app.ui.common.component

import androidx.compose.runtime.Composable
import com.maksimowiczm.foodyou.common.compose.component.FullScreenDialog
import com.maksimowiczm.foodyou.nutritionocr.model.ParsedNutritionLabel
import com.maksimowiczm.foodyou.nutritionocr.ui.NutritionLabelScannerScreen

@Composable
fun FullScreenNutritionLabelScanner(
    onApply: (ParsedNutritionLabel) -> Unit,
    onClose: () -> Unit,
) {
    FullScreenDialog(onDismissRequest = onClose) {
        NutritionLabelScannerScreen(onApply = onApply, onClose = onClose)
    }
}

@Composable
fun FullScreenNutritionLabelScanner(
    visible: Boolean,
    onApply: (ParsedNutritionLabel) -> Unit,
    onClose: () -> Unit,
) {
    if (visible) {
        FullScreenNutritionLabelScanner(onApply = onApply, onClose = onClose)
    }
}
