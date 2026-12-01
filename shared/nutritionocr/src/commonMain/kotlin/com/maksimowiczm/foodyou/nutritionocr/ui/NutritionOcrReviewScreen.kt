package com.maksimowiczm.foodyou.nutritionocr.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.maksimowiczm.foodyou.nutritionocr.model.NutritionBasis
import com.maksimowiczm.foodyou.nutritionocr.model.ParsedNutritionLabel
import foodyou.app.generated.resources.*
import kotlin.math.roundToLong
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private enum class ReviewFieldKey(
    val labelRes: StringResource,
    val unitRes: StringResource,
) {
    ENERGY_KCAL(Res.string.unit_energy, Res.string.unit_kcal),
    FATS(Res.string.nutriment_fats, Res.string.unit_gram_short),
    SATURATED_FATS(Res.string.nutriment_saturated_fats, Res.string.unit_gram_short),
    MONOUNSATURATED_FATS(Res.string.nutriment_monounsaturated_fats, Res.string.unit_gram_short),
    POLYUNSATURATED_FATS(Res.string.nutriment_polyunsaturated_fats, Res.string.unit_gram_short),
    TRANS_FATS(Res.string.nutriment_trans_fats, Res.string.unit_gram_short),
    CARBOHYDRATES(Res.string.nutriment_carbohydrates, Res.string.unit_gram_short),
    SUGARS(Res.string.nutriment_sugars, Res.string.unit_gram_short),
    ADDED_SUGARS(Res.string.nutriment_added_sugars, Res.string.unit_gram_short),
    DIETARY_FIBER(Res.string.nutriment_fiber, Res.string.unit_gram_short),
    PROTEINS(Res.string.nutriment_proteins, Res.string.unit_gram_short),
    SALT(Res.string.nutriment_salt, Res.string.unit_gram_short),
    SODIUM_MG(Res.string.mineral_sodium, Res.string.unit_milligram_short),
    CHOLESTEROL_MG(Res.string.nutriment_cholesterol, Res.string.unit_milligram_short),
    CAFFEINE_MG(Res.string.nutriment_caffeine, Res.string.unit_milligram_short),
    CALCIUM_MG(Res.string.mineral_calcium, Res.string.unit_milligram_short),
    IRON_MG(Res.string.mineral_iron, Res.string.unit_milligram_short),
    MAGNESIUM_MG(Res.string.mineral_magnesium, Res.string.unit_milligram_short),
    POTASSIUM_MG(Res.string.mineral_potassium, Res.string.unit_milligram_short),
    ZINC_MG(Res.string.mineral_zinc, Res.string.unit_milligram_short),
    PHOSPHORUS_MG(Res.string.mineral_phosphorus, Res.string.unit_milligram_short),
    COPPER_MG(Res.string.mineral_copper, Res.string.unit_milligram_short),
    MANGANESE_MG(Res.string.mineral_manganese, Res.string.unit_milligram_short),
    SELENIUM_UG(Res.string.mineral_selenium, Res.string.unit_microgram_short),
    IODINE_UG(Res.string.mineral_iodine, Res.string.unit_microgram_short),
    CHROMIUM_UG(Res.string.mineral_chromium, Res.string.unit_microgram_short),
    VITAMIN_A_UG(Res.string.vitamin_a, Res.string.unit_microgram_short),
    VITAMIN_B1_MG(Res.string.vitamin_b1, Res.string.unit_milligram_short),
    VITAMIN_B2_MG(Res.string.vitamin_b2, Res.string.unit_milligram_short),
    VITAMIN_B3_MG(Res.string.vitamin_b3, Res.string.unit_milligram_short),
    VITAMIN_B5_MG(Res.string.vitamin_b5, Res.string.unit_milligram_short),
    VITAMIN_B6_MG(Res.string.vitamin_b6, Res.string.unit_milligram_short),
    VITAMIN_B7_UG(Res.string.vitamin_b7, Res.string.unit_microgram_short),
    VITAMIN_B9_UG(Res.string.vitamin_b9, Res.string.unit_microgram_short),
    VITAMIN_B12_UG(Res.string.vitamin_b12, Res.string.unit_microgram_short),
    VITAMIN_C_MG(Res.string.vitamin_c, Res.string.unit_milligram_short),
    VITAMIN_D_UG(Res.string.vitamin_d, Res.string.unit_microgram_short),
    VITAMIN_E_MG(Res.string.vitamin_e, Res.string.unit_milligram_short),
    VITAMIN_K_UG(Res.string.vitamin_k, Res.string.unit_microgram_short),
}

private val CoreReviewFields =
    listOf(
        ReviewFieldKey.ENERGY_KCAL,
        ReviewFieldKey.FATS,
        ReviewFieldKey.SATURATED_FATS,
        ReviewFieldKey.CARBOHYDRATES,
        ReviewFieldKey.SUGARS,
        ReviewFieldKey.DIETARY_FIBER,
        ReviewFieldKey.PROTEINS,
        ReviewFieldKey.SALT,
    )

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun NutritionOcrReviewScreen(
    parsedLabel: ParsedNutritionLabel,
    onApply: (ParsedNutritionLabel) -> Unit,
    onAdjustCrop: () -> Unit,
    onRetake: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedBasis by remember(parsedLabel) { mutableStateOf(parsedLabel.basis) }
    var packageWeightText by remember(parsedLabel) {
        mutableStateOf(parsedLabel.packageWeight?.let(::formatOcrNumber) ?: "")
    }
    var servingWeightText by remember(parsedLabel) {
        mutableStateOf(parsedLabel.servingWeight?.let(::formatOcrNumber) ?: "")
    }

    val primaryDetectedMap = remember(parsedLabel) { extractDetectedMap(parsedLabel) }
    val servingDetectedMap =
        remember(parsedLabel) { parsedLabel.servingVariant?.let(::extractDetectedMap) }

    val displayedFields =
        remember(primaryDetectedMap, servingDetectedMap) {
            buildList {
                addAll(CoreReviewFields)
                for (key in ReviewFieldKey.entries) {
                    val inPrimary = key in primaryDetectedMap
                    val inServing = servingDetectedMap?.containsKey(key) == true
                    if (key !in CoreReviewFields && (inPrimary || inServing)) {
                        add(key)
                    }
                }
            }
        }

    val primaryCheckedMap = remember(parsedLabel) {
        mutableStateMapOf<ReviewFieldKey, Boolean>().apply {
            displayedFields.forEach { key -> put(key, key in primaryDetectedMap) }
        }
    }
    val primaryTextMap = remember(parsedLabel) {
        mutableStateMapOf<ReviewFieldKey, String>().apply {
            displayedFields.forEach { key ->
                put(key, primaryDetectedMap[key]?.let(::formatOcrNumber) ?: "")
            }
        }
    }

    val servingCheckedMap = remember(parsedLabel) {
        val seed = servingDetectedMap ?: primaryDetectedMap
        mutableStateMapOf<ReviewFieldKey, Boolean>().apply {
            displayedFields.forEach { key -> put(key, key in seed) }
        }
    }
    val servingTextMap = remember(parsedLabel) {
        val seed = servingDetectedMap ?: primaryDetectedMap
        mutableStateMapOf<ReviewFieldKey, String>().apply {
            displayedFields.forEach { key ->
                put(key, seed[key]?.let(::formatOcrNumber) ?: "")
            }
        }
    }

    val packageCheckedMap = remember(parsedLabel) {
        mutableStateMapOf<ReviewFieldKey, Boolean>().apply {
            displayedFields.forEach { key -> put(key, key in primaryDetectedMap) }
        }
    }
    val packageTextMap = remember(parsedLabel) {
        mutableStateMapOf<ReviewFieldKey, String>().apply {
            val factor = (parsedLabel.packageWeight ?: 100.0) / 100.0
            displayedFields.forEach { key ->
                val scaled = primaryDetectedMap[key]?.times(factor)
                put(key, scaled?.let(::formatOcrNumber) ?: "")
            }
        }
    }

    val parsedPackageWeight = parseFlexibleNumber(packageWeightText)?.takeIf { it > 0.0 }
    val parsedServingWeight = parseFlexibleNumber(servingWeightText)?.takeIf { it > 0.0 }

    LaunchedEffect(parsedPackageWeight, selectedBasis) {
        if (selectedBasis == NutritionBasis.PerPackage && parsedPackageWeight != null) {
            val factor = parsedPackageWeight / 100.0
            displayedFields.forEach { key ->
                val baseVal = parseFlexibleNumber(primaryTextMap[key] ?: "")
                packageCheckedMap[key] = primaryCheckedMap[key] == true
                packageTextMap[key] =
                    if (baseVal != null) formatOcrNumber(baseVal * factor) else ""
            }
        }
    }

    LaunchedEffect(parsedServingWeight, selectedBasis) {
        if (
            selectedBasis == NutritionBasis.PerServing &&
                servingDetectedMap == null &&
                parsedLabel.basis != NutritionBasis.PerServing &&
                parsedServingWeight != null
        ) {
            val factor = parsedServingWeight / 100.0
            displayedFields.forEach { key ->
                val baseVal = parseFlexibleNumber(primaryTextMap[key] ?: "")
                servingCheckedMap[key] = primaryCheckedMap[key] == true
                servingTextMap[key] =
                    if (baseVal != null) formatOcrNumber(baseVal * factor) else ""
            }
        }
    }

    val activeCheckedMap =
        when (selectedBasis) {
            NutritionBasis.PerPackage -> packageCheckedMap
            NutritionBasis.PerServing ->
                if (servingDetectedMap != null || parsedServingWeight != null) {
                    servingCheckedMap
                } else {
                    primaryCheckedMap
                }

            NutritionBasis.Per100g,
            NutritionBasis.Per100ml -> primaryCheckedMap
        }

    val activeTextMap =
        when (selectedBasis) {
            NutritionBasis.PerPackage -> packageTextMap
            NutritionBasis.PerServing ->
                if (servingDetectedMap != null || parsedServingWeight != null) {
                    servingTextMap
                } else {
                    primaryTextMap
                }

            NutritionBasis.Per100g,
            NutritionBasis.Per100ml -> primaryTextMap
        }

    val activeDetectedCount =
        if (selectedBasis == NutritionBasis.PerServing && servingDetectedMap != null) {
            servingDetectedMap.size
        } else {
            primaryDetectedMap.size
        }

    var showRawText by remember(parsedLabel) { mutableStateOf(primaryDetectedMap.size < 4) }

    val validSelectedCount =
        displayedFields.count { key ->
            activeCheckedMap[key] == true &&
                parseFlexibleNumber(activeTextMap[key] ?: "")?.let { it >= 0.0 } == true
        }

    val weightUnit =
        stringResource(
            if (
                parsedLabel.basis == NutritionBasis.Per100ml ||
                    selectedBasis == NutritionBasis.Per100ml
            ) {
                Res.string.unit_milliliter_short
            } else {
                Res.string.unit_gram_short
            }
        )

    val servingChipLabel =
        if (parsedServingWeight != null) {
            "${stringResource(Res.string.neutral_ocr_basis_serving)} (${formatOcrNumber(parsedServingWeight)} $weightUnit)"
        } else {
            stringResource(Res.string.neutral_ocr_basis_serving)
        }

    val packageChipLabel =
        if (parsedPackageWeight != null) {
            "${stringResource(Res.string.neutral_ocr_basis_package)} (${formatOcrNumber(parsedPackageWeight)} $weightUnit)"
        } else {
            stringResource(Res.string.neutral_ocr_basis_package)
        }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.headline_review_nutrition_label)) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(Res.string.action_close),
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onAdjustCrop,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Crop,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(Res.string.action_adjust_crop))
                        }

                        TextButton(onClick = onRetake) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(Res.string.action_retake))
                        }
                    }

                    Button(
                        onClick = {
                            val sourceOriginal =
                                if (
                                    selectedBasis == NutritionBasis.PerServing &&
                                        parsedLabel.servingVariant != null
                                ) {
                                    parsedLabel.servingVariant
                                } else {
                                    parsedLabel
                                }
                            val edited =
                                buildEditedLabel(
                                    original = sourceOriginal,
                                    basis = selectedBasis,
                                    packageWeight = parsedPackageWeight,
                                    servingWeight = parsedServingWeight,
                                    checkedMap = activeCheckedMap,
                                    textMap = activeTextMap,
                                )
                            onApply(edited)
                        },
                        enabled = validSelectedCount > 0,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.action_apply_to_product))
                    }
                }
            }
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().imePadding(),
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = paddingValues.calculateTopPadding() + 8.dp,
                    bottom = paddingValues.calculateBottomPadding() + 16.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!parsedLabel.hasAnyNutritionValue) {
                item {
                    Card(
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                            )
                            Text(
                                text = stringResource(Res.string.neutral_ocr_no_values_found),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text =
                            stringResource(
                                Res.string.neutral_ocr_fields_detected,
                                activeDetectedCount,
                            ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FilterChip(
                        selected = selectedBasis == NutritionBasis.Per100g,
                        onClick = { selectedBasis = NutritionBasis.Per100g },
                        label = { Text(stringResource(Res.string.neutral_ocr_basis_100g)) },
                    )
                    FilterChip(
                        selected = selectedBasis == NutritionBasis.Per100ml,
                        onClick = { selectedBasis = NutritionBasis.Per100ml },
                        label = { Text(stringResource(Res.string.neutral_ocr_basis_100ml)) },
                    )
                    FilterChip(
                        selected = selectedBasis == NutritionBasis.PerServing,
                        onClick = { selectedBasis = NutritionBasis.PerServing },
                        label = { Text(servingChipLabel) },
                    )
                    FilterChip(
                        selected = selectedBasis == NutritionBasis.PerPackage,
                        onClick = { selectedBasis = NutritionBasis.PerPackage },
                        label = { Text(packageChipLabel) },
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = packageWeightText,
                        onValueChange = { packageWeightText = it },
                        label = { Text(stringResource(Res.string.product_package_weight)) },
                        suffix = { Text(weightUnit) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )

                    OutlinedTextField(
                        value = servingWeightText,
                        onValueChange = { servingWeightText = it },
                        label = { Text(stringResource(Res.string.product_serving_weight)) },
                        suffix = { Text(weightUnit) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            items(items = displayedFields, key = { it.name }) { fieldKey ->
                val checked = activeCheckedMap[fieldKey] == true
                val valueText = activeTextMap[fieldKey] ?: ""
                val parsedValue = parseFlexibleNumber(valueText)
                val isError = checked && (parsedValue == null || parsedValue < 0.0)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { activeCheckedMap[fieldKey] = it },
                    )

                    OutlinedTextField(
                        value = valueText,
                        onValueChange = { updated ->
                            activeTextMap[fieldKey] = updated
                            if (updated.isNotBlank() && activeCheckedMap[fieldKey] != true) {
                                activeCheckedMap[fieldKey] = true
                            } else if (updated.isBlank()) {
                                activeCheckedMap[fieldKey] = false
                            }
                        },
                        isError = isError,
                        label = { Text(stringResource(fieldKey.labelRes)) },
                        suffix = { Text(stringResource(fieldKey.unitRes)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (parsedLabel.rawText.isNotBlank()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Card(
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .clickable { showRawText = !showRawText }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(Res.string.headline_raw_ocr_text),
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Icon(
                                    imageVector =
                                        if (showRawText) {
                                            Icons.Default.ExpandLess
                                        } else {
                                            Icons.Default.ExpandMore
                                        },
                                    contentDescription = null,
                                )
                            }

                            AnimatedVisibility(visible = showRawText) {
                                Column {
                                    HorizontalDivider()
                                    Text(
                                        text = parsedLabel.rawText,
                                        style =
                                            MaterialTheme.typography.bodySmall.copy(
                                                fontFamily = FontFamily.Monospace
                                            ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun extractDetectedMap(label: ParsedNutritionLabel): Map<ReviewFieldKey, Double> = buildMap {
    fun putIfPresent(key: ReviewFieldKey, value: Double?) {
        if (value != null) put(key, value)
    }

    putIfPresent(ReviewFieldKey.ENERGY_KCAL, label.energyKcal)
    putIfPresent(ReviewFieldKey.FATS, label.fats)
    putIfPresent(ReviewFieldKey.SATURATED_FATS, label.saturatedFats)
    putIfPresent(ReviewFieldKey.MONOUNSATURATED_FATS, label.monounsaturatedFats)
    putIfPresent(ReviewFieldKey.POLYUNSATURATED_FATS, label.polyunsaturatedFats)
    putIfPresent(ReviewFieldKey.TRANS_FATS, label.transFats)
    putIfPresent(ReviewFieldKey.CARBOHYDRATES, label.carbohydrates)
    putIfPresent(ReviewFieldKey.SUGARS, label.sugars)
    putIfPresent(ReviewFieldKey.ADDED_SUGARS, label.addedSugars)
    putIfPresent(ReviewFieldKey.DIETARY_FIBER, label.dietaryFiber)
    putIfPresent(ReviewFieldKey.PROTEINS, label.proteins)
    putIfPresent(ReviewFieldKey.SALT, label.salt)
    putIfPresent(ReviewFieldKey.SODIUM_MG, label.sodiumMg)
    putIfPresent(ReviewFieldKey.CHOLESTEROL_MG, label.cholesterolMg)
    putIfPresent(ReviewFieldKey.CAFFEINE_MG, label.caffeineMg)
    putIfPresent(ReviewFieldKey.CALCIUM_MG, label.calciumMg)
    putIfPresent(ReviewFieldKey.IRON_MG, label.ironMg)
    putIfPresent(ReviewFieldKey.MAGNESIUM_MG, label.magnesiumMg)
    putIfPresent(ReviewFieldKey.POTASSIUM_MG, label.potassiumMg)
    putIfPresent(ReviewFieldKey.ZINC_MG, label.zincMg)
    putIfPresent(ReviewFieldKey.PHOSPHORUS_MG, label.phosphorusMg)
    putIfPresent(ReviewFieldKey.COPPER_MG, label.copperMg)
    putIfPresent(ReviewFieldKey.MANGANESE_MG, label.manganeseMg)
    putIfPresent(ReviewFieldKey.SELENIUM_UG, label.seleniumUg)
    putIfPresent(ReviewFieldKey.IODINE_UG, label.iodineUg)
    putIfPresent(ReviewFieldKey.CHROMIUM_UG, label.chromiumUg)
    putIfPresent(ReviewFieldKey.VITAMIN_A_UG, label.vitaminAUg)
    putIfPresent(ReviewFieldKey.VITAMIN_B1_MG, label.vitaminB1Mg)
    putIfPresent(ReviewFieldKey.VITAMIN_B2_MG, label.vitaminB2Mg)
    putIfPresent(ReviewFieldKey.VITAMIN_B3_MG, label.vitaminB3Mg)
    putIfPresent(ReviewFieldKey.VITAMIN_B5_MG, label.vitaminB5Mg)
    putIfPresent(ReviewFieldKey.VITAMIN_B6_MG, label.vitaminB6Mg)
    putIfPresent(ReviewFieldKey.VITAMIN_B7_UG, label.vitaminB7Ug)
    putIfPresent(ReviewFieldKey.VITAMIN_B9_UG, label.vitaminB9Ug)
    putIfPresent(ReviewFieldKey.VITAMIN_B12_UG, label.vitaminB12Ug)
    putIfPresent(ReviewFieldKey.VITAMIN_C_MG, label.vitaminCMg)
    putIfPresent(ReviewFieldKey.VITAMIN_D_UG, label.vitaminDUg)
    putIfPresent(ReviewFieldKey.VITAMIN_E_MG, label.vitaminEMg)
    putIfPresent(ReviewFieldKey.VITAMIN_K_UG, label.vitaminKUg)
}

private fun buildEditedLabel(
    original: ParsedNutritionLabel,
    basis: NutritionBasis,
    packageWeight: Double?,
    servingWeight: Double?,
    checkedMap: Map<ReviewFieldKey, Boolean>,
    textMap: Map<ReviewFieldKey, String>,
): ParsedNutritionLabel {
    fun read(key: ReviewFieldKey): Double? {
        if (checkedMap[key] != true) return null
        val parsed = parseFlexibleNumber(textMap[key] ?: "") ?: return null
        return parsed.takeIf { it >= 0.0 }
    }

    return ParsedNutritionLabel(
        basis = basis,
        packageWeight = packageWeight?.takeIf { it > 0.0 },
        servingWeight = servingWeight?.takeIf { it > 0.0 },
        energyKcal = read(ReviewFieldKey.ENERGY_KCAL),
        energyKj = if (checkedMap[ReviewFieldKey.ENERGY_KCAL] == true) original.energyKj else null,
        proteins = read(ReviewFieldKey.PROTEINS),
        carbohydrates = read(ReviewFieldKey.CARBOHYDRATES),
        sugars = read(ReviewFieldKey.SUGARS),
        addedSugars = read(ReviewFieldKey.ADDED_SUGARS),
        dietaryFiber = read(ReviewFieldKey.DIETARY_FIBER),
        fats = read(ReviewFieldKey.FATS),
        saturatedFats = read(ReviewFieldKey.SATURATED_FATS),
        monounsaturatedFats = read(ReviewFieldKey.MONOUNSATURATED_FATS),
        polyunsaturatedFats = read(ReviewFieldKey.POLYUNSATURATED_FATS),
        transFats = read(ReviewFieldKey.TRANS_FATS),
        salt = read(ReviewFieldKey.SALT),
        sodiumMg = read(ReviewFieldKey.SODIUM_MG),
        cholesterolMg = read(ReviewFieldKey.CHOLESTEROL_MG),
        caffeineMg = read(ReviewFieldKey.CAFFEINE_MG),
        vitaminAUg = read(ReviewFieldKey.VITAMIN_A_UG),
        vitaminB1Mg = read(ReviewFieldKey.VITAMIN_B1_MG),
        vitaminB2Mg = read(ReviewFieldKey.VITAMIN_B2_MG),
        vitaminB3Mg = read(ReviewFieldKey.VITAMIN_B3_MG),
        vitaminB5Mg = read(ReviewFieldKey.VITAMIN_B5_MG),
        vitaminB6Mg = read(ReviewFieldKey.VITAMIN_B6_MG),
        vitaminB7Ug = read(ReviewFieldKey.VITAMIN_B7_UG),
        vitaminB9Ug = read(ReviewFieldKey.VITAMIN_B9_UG),
        vitaminB12Ug = read(ReviewFieldKey.VITAMIN_B12_UG),
        vitaminCMg = read(ReviewFieldKey.VITAMIN_C_MG),
        vitaminDUg = read(ReviewFieldKey.VITAMIN_D_UG),
        vitaminEMg = read(ReviewFieldKey.VITAMIN_E_MG),
        vitaminKUg = read(ReviewFieldKey.VITAMIN_K_UG),
        calciumMg = read(ReviewFieldKey.CALCIUM_MG),
        ironMg = read(ReviewFieldKey.IRON_MG),
        magnesiumMg = read(ReviewFieldKey.MAGNESIUM_MG),
        potassiumMg = read(ReviewFieldKey.POTASSIUM_MG),
        zincMg = read(ReviewFieldKey.ZINC_MG),
        phosphorusMg = read(ReviewFieldKey.PHOSPHORUS_MG),
        copperMg = read(ReviewFieldKey.COPPER_MG),
        manganeseMg = read(ReviewFieldKey.MANGANESE_MG),
        seleniumUg = read(ReviewFieldKey.SELENIUM_UG),
        iodineUg = read(ReviewFieldKey.IODINE_UG),
        chromiumUg = read(ReviewFieldKey.CHROMIUM_UG),
        rawText = original.rawText,
    )
}

private fun parseFlexibleNumber(input: String): Double? =
    input.trim().replace(',', '.').toDoubleOrNull()

private fun formatOcrNumber(value: Double): String {
    val scaled = (value * 100.0).roundToLong()
    val whole = scaled / 100
    val frac = kotlin.math.abs(scaled % 100)
    return when {
        frac == 0L -> whole.toString()
        frac % 10L == 0L -> "$whole.${frac / 10}"
        else -> "$whole.${frac.toString().padStart(2, '0')}"
    }
}
