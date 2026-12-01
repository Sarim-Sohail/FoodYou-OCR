package com.maksimowiczm.foodyou.nutritionocr.parser

import com.maksimowiczm.foodyou.nutritionocr.model.NutritionBasis
import com.maksimowiczm.foodyou.nutritionocr.model.ParsedNutritionLabel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

object NutritionLabelParser {

    private const val KJ_PER_KCAL = 4.184

    private enum class NutrientKey {
        ENERGY,
        FATS,
        SATURATED_FATS,
        MONOUNSATURATED_FATS,
        POLYUNSATURATED_FATS,
        TRANS_FATS,
        CARBOHYDRATES,
        SUGARS,
        ADDED_SUGARS,
        DIETARY_FIBER,
        PROTEINS,
        SALT,
        SODIUM_MG,
        CHOLESTEROL_MG,
        CAFFEINE_MG,
        VITAMIN_A_UG,
        VITAMIN_B1_MG,
        VITAMIN_B2_MG,
        VITAMIN_B3_MG,
        VITAMIN_B5_MG,
        VITAMIN_B6_MG,
        VITAMIN_B7_UG,
        VITAMIN_B9_UG,
        VITAMIN_B12_UG,
        VITAMIN_C_MG,
        VITAMIN_D_UG,
        VITAMIN_E_MG,
        VITAMIN_K_UG,
        CALCIUM_MG,
        IRON_MG,
        MAGNESIUM_MG,
        POTASSIUM_MG,
        ZINC_MG,
        PHOSPHORUS_MG,
        COPPER_MG,
        MANGANESE_MG,
        SELENIUM_UG,
        IODINE_UG,
        CHROMIUM_UG,
    }

    private data class LabelSlot(
        val key: NutrientKey,
        val rowIndex: Int,
        val top: Float,
        var bottom: Float,
        val avgHeight: Float,
    ) {
        val centerY: Float
            get() = (top + bottom) / 2f
    }

    private enum class ColumnSelection {
        PRIMARY,
        SERVING,
    }

    private data class ExtractionLimits(
        val maxGrams: Double,
        val maxKcal: Double,
        val maxKj: Double,
        val allowTrailingNineAsGram: Boolean,
    )

    private data class HeaderInfo(
        val basis: NutritionBasis,
        val packageWeight: Double?,
        val servingWeight: Double?,
        val primaryColumnX: Float?,
        val servingColumnX: Float?,
        val percentColumnX: Float?,
    )

    fun parse(lines: List<OcrTextLine>, rawText: String = ""): ParsedNutritionLabel {
        val rows = OcrSpatialLayout.reconstructRows(lines)
        val reconstructedRaw = rawText.ifBlank { rows.joinToString("\n") { it.text } }

        val headerInfo = detectHeader(rows)
        val primaryLimits =
            if (headerInfo.basis == NutritionBasis.PerServing) {
                ExtractionLimits(
                    maxGrams = 1000.0,
                    maxKcal = 4000.0,
                    maxKj = 17000.0,
                    allowTrailingNineAsGram = false,
                )
            } else {
                ExtractionLimits(
                    maxGrams = 100.0,
                    maxKcal = 1200.0,
                    maxKj = 5000.0,
                    allowTrailingNineAsGram = true,
                )
            }

        val (primaryValues, primaryKj) =
            extractColumn(
                rows = rows,
                headerInfo = headerInfo,
                selection = ColumnSelection.PRIMARY,
                limits = primaryLimits,
            )

        val servingVariant =
            if (headerInfo.basis != NutritionBasis.PerServing) {
                val hasSecondColumnSignal =
                    headerInfo.servingColumnX != null ||
                        headerInfo.servingWeight != null ||
                        hasMultiColumnNumericRows(rows)

                if (hasSecondColumnSignal) {
                    val servingLimits =
                        ExtractionLimits(
                            maxGrams = 1000.0,
                            maxKcal = 4000.0,
                            maxKj = 17000.0,
                            allowTrailingNineAsGram = false,
                        )
                    val (servingValues, servingKj) =
                        extractColumn(
                            rows = rows,
                            headerInfo = headerInfo,
                            selection = ColumnSelection.SERVING,
                            limits = servingLimits,
                        )
                    val hasDistinctValues =
                        servingValues.size >= 2 &&
                            servingValues.any { (k, v) ->
                                val p = primaryValues[k]
                                p == null || abs(p - v) > 0.001
                            }
                    if (hasDistinctValues) {
                        buildLabel(
                            basis = NutritionBasis.PerServing,
                            packageWeight = headerInfo.packageWeight,
                            servingWeight = headerInfo.servingWeight,
                            values = servingValues,
                            energyKj = servingKj,
                            servingVariant = null,
                            rawText = reconstructedRaw,
                        )
                    } else {
                        null
                    }
                } else {
                    null
                }
            } else {
                null
            }

        return buildLabel(
            basis = headerInfo.basis,
            packageWeight = headerInfo.packageWeight,
            servingWeight = headerInfo.servingWeight,
            values = primaryValues,
            energyKj = primaryKj,
            servingVariant = servingVariant,
            rawText = reconstructedRaw,
        )
    }

    fun parsePlainText(rawText: String): ParsedNutritionLabel {
        val syntheticLines =
            rawText.lines().mapIndexedNotNull { idx, line ->
                val trimmed = line.trim()
                if (trimmed.isEmpty()) {
                    null
                } else {
                    val top = idx * 30f
                    OcrTextLine(
                        text = trimmed,
                        left = 0f,
                        top = top,
                        right = trimmed.length * 12f,
                        bottom = top + 20f,
                    )
                }
            }
        return parse(syntheticLines, rawText)
    }

    private fun extractColumn(
        rows: List<SpatialRow>,
        headerInfo: HeaderInfo,
        selection: ColumnSelection,
        limits: ExtractionLimits,
    ): Pair<Map<NutrientKey, Double>, Double?> {
        val values = mutableMapOf<NutrientKey, Double>()
        var energyKj: Double? = null

        val consumedValueRowIndices = mutableSetOf<Int>()
        val labelSlots = mutableListOf<LabelSlot>()
        var lastSlot: LabelSlot? = null

        for ((idx, row) in rows.withIndex()) {
            val normalized = normalizeLabelText(row.text)
            if (isReferenceDisclaimerRow(normalized)) {
                lastSlot = null
                continue
            }

            if (isHeaderOnlyRow(normalized)) {
                lastSlot = null
                continue
            }

            val key = classifyNutrientRow(normalized)
            if (key != null) {
                val existingSlot = labelSlots.find { it.key == key }
                if (existingSlot != null) {
                    if (
                        row.top - existingSlot.bottom <=
                            max(existingSlot.avgHeight, row.avgHeight) * 2.5f
                    ) {
                        existingSlot.bottom = max(existingSlot.bottom, row.bottom)
                    }
                    lastSlot = existingSlot
                } else {
                    val slot =
                        LabelSlot(
                            key = key,
                            rowIndex = idx,
                            top = row.top,
                            bottom = row.bottom,
                            avgHeight = row.avgHeight,
                        )
                    labelSlots.add(slot)
                    lastSlot = slot
                }

                if (key == NutrientKey.ENERGY) {
                    if (NutrientKey.ENERGY !in values) {
                        val (kcal, kj) = extractEnergy(row, headerInfo, selection, limits)
                        if (kcal != null || kj != null) {
                            if (kcal != null) values[NutrientKey.ENERGY] = kcal
                            if (kj != null) energyKj = kj
                            consumedValueRowIndices.add(idx)
                        }
                    }
                } else if (key !in values) {
                    val extracted = extractValueForKey(key, row, headerInfo, selection, limits)
                    if (extracted != null) {
                        values[key] = extracted
                        consumedValueRowIndices.add(idx)
                    }
                }
            } else if (matchesIgnoredCarbSubrow(normalized)) {
                lastSlot = null
            } else {
                val slot = lastSlot
                if (
                    slot != null &&
                        !containsDigit(row.text) &&
                        row.top - slot.bottom <= max(slot.avgHeight, row.avgHeight) * 1.8f
                ) {
                    slot.bottom = max(slot.bottom, row.bottom)
                }
            }
        }

        val unmatchedValueRows =
            rows
                .mapIndexedNotNull { idx, row ->
                    if (idx in consumedValueRowIndices) return@mapIndexedNotNull null
                    val normalized = normalizeLabelText(row.text)
                    if (isReferenceDisclaimerRow(normalized)) return@mapIndexedNotNull null
                    if (isHeaderOnlyRow(normalized)) return@mapIndexedNotNull null
                    if (!containsDigit(row.text)) return@mapIndexedNotNull null
                    if (classifyNutrientRow(normalized) != null) return@mapIndexedNotNull null
                    if (!isValueCandidateRow(row.text)) return@mapIndexedNotNull null
                    idx to row
                }
                .toMutableList()

        if (NutrientKey.ENERGY !in values && energyKj == null) {
            val energyValIdx =
                unmatchedValueRows.indexOfFirst { (_, row) ->
                    val (kcal, kj) = extractEnergy(row, headerInfo, selection, limits)
                    kcal != null || kj != null
                }
            if (energyValIdx >= 0) {
                val (_, energyRow) = unmatchedValueRows.removeAt(energyValIdx)
                val (kcal, kj) = extractEnergy(energyRow, headerInfo, selection, limits)
                if (kcal != null) values[NutrientKey.ENERGY] = kcal
                if (kj != null) energyKj = kj
            }
        }

        val unmatchedSlots =
            labelSlots.filter { it.key != NutrientKey.ENERGY && it.key !in values }.toMutableList()

        if (unmatchedSlots.isNotEmpty() && unmatchedValueRows.isNotEmpty()) {
            val matchedSlotKeys = mutableSetOf<NutrientKey>()
            val matchedValueIndices = mutableSetOf<Int>()

            data class OverlapCandidate(
                val slot: LabelSlot,
                val valueRowIndex: Int,
                val valueRow: SpatialRow,
                val distanceY: Float,
            )

            val overlapCandidates = mutableListOf<OverlapCandidate>()
            for (slot in unmatchedSlots) {
                val margin = slot.avgHeight * 0.9f
                for ((valIdx, valRow) in unmatchedValueRows) {
                    val vY = valRow.centerY
                    if (vY in (slot.top - margin)..(slot.bottom + margin)) {
                        val dist =
                            if (vY in slot.top..slot.bottom) {
                                abs(vY - slot.centerY) * 0.5f
                            } else {
                                minOf(abs(vY - slot.top), abs(vY - slot.bottom))
                            }
                        overlapCandidates.add(OverlapCandidate(slot, valIdx, valRow, dist))
                    }
                }
            }

            for (candidate in overlapCandidates.sortedBy { it.distanceY }) {
                if (candidate.slot.key in matchedSlotKeys) continue
                if (candidate.valueRowIndex in matchedValueIndices) continue
                val extracted =
                    extractValueForKey(
                        key = candidate.slot.key,
                        row = candidate.valueRow,
                        headerInfo = headerInfo,
                        selection = selection,
                        limits = limits,
                    )
                if (extracted != null) {
                    values[candidate.slot.key] = extracted
                    matchedSlotKeys.add(candidate.slot.key)
                    matchedValueIndices.add(candidate.valueRowIndex)
                }
            }

            unmatchedSlots.removeAll { it.key in matchedSlotKeys }
            unmatchedValueRows.removeAll { it.first in matchedValueIndices }

            if (
                selection == ColumnSelection.PRIMARY &&
                    unmatchedSlots.isNotEmpty() &&
                    unmatchedValueRows.isNotEmpty()
            ) {
                val remainingSlotsOrdered = unmatchedSlots.sortedBy { it.centerY }
                val remainingValuesOrdered =
                    unmatchedValueRows
                        .filter { (_, row) ->
                            val lower = row.text.lowercase()
                            !lower.contains("kcal") && !lower.contains("kj")
                        }
                        .sortedBy { it.second.centerY }

                if (
                    remainingValuesOrdered.isNotEmpty() &&
                        remainingValuesOrdered.size <= remainingSlotsOrdered.size + 2
                ) {
                    val pairCount = minOf(remainingSlotsOrdered.size, remainingValuesOrdered.size)
                    for (i in 0 until pairCount) {
                        val slot = remainingSlotsOrdered[i]
                        val (_, valRow) = remainingValuesOrdered[i]
                        val extracted =
                            extractValueForKey(
                                key = slot.key,
                                row = valRow,
                                headerInfo = headerInfo,
                                selection = selection,
                                limits = limits,
                            )
                        if (extracted != null) {
                            values[slot.key] = extracted
                        }
                    }
                }
            }
        }

        if (NutrientKey.ENERGY !in values && energyKj != null) {
            values[NutrientKey.ENERGY] = round(energyKj / KJ_PER_KCAL)
        }

        return values to energyKj
    }

    private fun hasMultiColumnNumericRows(rows: List<SpatialRow>): Boolean {
        var multiCount = 0
        for (row in rows) {
            val normalized = normalizeLabelText(row.text)
            if (classifyNutrientRow(normalized) == null) continue
            val massCount = collectMassCandidates(row).size
            if (massCount >= 2) {
                multiCount++
                if (multiCount >= 2) return true
            }
        }
        return false
    }

    private fun buildLabel(
        basis: NutritionBasis,
        packageWeight: Double?,
        servingWeight: Double?,
        values: Map<NutrientKey, Double>,
        energyKj: Double?,
        servingVariant: ParsedNutritionLabel?,
        rawText: String,
    ): ParsedNutritionLabel =
        ParsedNutritionLabel(
            basis = basis,
            packageWeight = packageWeight,
            servingWeight = servingWeight,
            energyKcal = values[NutrientKey.ENERGY],
            energyKj = energyKj,
            proteins = values[NutrientKey.PROTEINS],
            carbohydrates = values[NutrientKey.CARBOHYDRATES],
            sugars = values[NutrientKey.SUGARS],
            addedSugars = values[NutrientKey.ADDED_SUGARS],
            dietaryFiber = values[NutrientKey.DIETARY_FIBER],
            fats = values[NutrientKey.FATS],
            saturatedFats = values[NutrientKey.SATURATED_FATS],
            monounsaturatedFats = values[NutrientKey.MONOUNSATURATED_FATS],
            polyunsaturatedFats = values[NutrientKey.POLYUNSATURATED_FATS],
            transFats = values[NutrientKey.TRANS_FATS],
            salt = values[NutrientKey.SALT],
            sodiumMg = values[NutrientKey.SODIUM_MG],
            cholesterolMg = values[NutrientKey.CHOLESTEROL_MG],
            caffeineMg = values[NutrientKey.CAFFEINE_MG],
            vitaminAUg = values[NutrientKey.VITAMIN_A_UG],
            vitaminB1Mg = values[NutrientKey.VITAMIN_B1_MG],
            vitaminB2Mg = values[NutrientKey.VITAMIN_B2_MG],
            vitaminB3Mg = values[NutrientKey.VITAMIN_B3_MG],
            vitaminB5Mg = values[NutrientKey.VITAMIN_B5_MG],
            vitaminB6Mg = values[NutrientKey.VITAMIN_B6_MG],
            vitaminB7Ug = values[NutrientKey.VITAMIN_B7_UG],
            vitaminB9Ug = values[NutrientKey.VITAMIN_B9_UG],
            vitaminB12Ug = values[NutrientKey.VITAMIN_B12_UG],
            vitaminCMg = values[NutrientKey.VITAMIN_C_MG],
            vitaminDUg = values[NutrientKey.VITAMIN_D_UG],
            vitaminEMg = values[NutrientKey.VITAMIN_E_MG],
            vitaminKUg = values[NutrientKey.VITAMIN_K_UG],
            calciumMg = values[NutrientKey.CALCIUM_MG],
            ironMg = values[NutrientKey.IRON_MG],
            magnesiumMg = values[NutrientKey.MAGNESIUM_MG],
            potassiumMg = values[NutrientKey.POTASSIUM_MG],
            zincMg = values[NutrientKey.ZINC_MG],
            phosphorusMg = values[NutrientKey.PHOSPHORUS_MG],
            copperMg = values[NutrientKey.COPPER_MG],
            manganeseMg = values[NutrientKey.MANGANESE_MG],
            seleniumUg = values[NutrientKey.SELENIUM_UG],
            iodineUg = values[NutrientKey.IODINE_UG],
            chromiumUg = values[NutrientKey.CHROMIUM_UG],
            servingVariant = servingVariant,
            rawText = rawText,
        )

    private fun classifyNutrientRow(normalized: String): NutrientKey? =
        when {
            matchesEnergy(normalized) -> NutrientKey.ENERGY
            matchesMonounsaturatedFats(normalized) -> NutrientKey.MONOUNSATURATED_FATS
            matchesPolyunsaturatedFats(normalized) -> NutrientKey.POLYUNSATURATED_FATS
            matchesSaturatedFats(normalized) -> NutrientKey.SATURATED_FATS
            matchesTransFats(normalized) -> NutrientKey.TRANS_FATS
            matchesTotalFats(normalized) -> NutrientKey.FATS
            matchesAddedSugars(normalized) -> NutrientKey.ADDED_SUGARS
            matchesSugars(normalized) -> NutrientKey.SUGARS
            matchesIgnoredCarbSubrow(normalized) -> null
            matchesCarbohydrates(normalized) -> NutrientKey.CARBOHYDRATES
            matchesDietaryFiber(normalized) -> NutrientKey.DIETARY_FIBER
            matchesProteins(normalized) -> NutrientKey.PROTEINS
            matchesSalt(normalized) -> NutrientKey.SALT
            matchesSodium(normalized) -> NutrientKey.SODIUM_MG
            matchesCholesterol(normalized) -> NutrientKey.CHOLESTEROL_MG
            matchesCaffeine(normalized) -> NutrientKey.CAFFEINE_MG
            matchesVitaminB12(normalized) -> NutrientKey.VITAMIN_B12_UG
            matchesVitaminB1(normalized) -> NutrientKey.VITAMIN_B1_MG
            matchesVitaminB2(normalized) -> NutrientKey.VITAMIN_B2_MG
            matchesVitaminB3(normalized) -> NutrientKey.VITAMIN_B3_MG
            matchesVitaminB5(normalized) -> NutrientKey.VITAMIN_B5_MG
            matchesVitaminB6(normalized) -> NutrientKey.VITAMIN_B6_MG
            matchesVitaminB7(normalized) -> NutrientKey.VITAMIN_B7_UG
            matchesVitaminB9(normalized) -> NutrientKey.VITAMIN_B9_UG
            matchesVitaminA(normalized) -> NutrientKey.VITAMIN_A_UG
            matchesVitaminC(normalized) -> NutrientKey.VITAMIN_C_MG
            matchesVitaminD(normalized) -> NutrientKey.VITAMIN_D_UG
            matchesVitaminE(normalized) -> NutrientKey.VITAMIN_E_MG
            matchesVitaminK(normalized) -> NutrientKey.VITAMIN_K_UG
            matchesCalcium(normalized) -> NutrientKey.CALCIUM_MG
            matchesIron(normalized) -> NutrientKey.IRON_MG
            matchesMagnesium(normalized) -> NutrientKey.MAGNESIUM_MG
            matchesPotassium(normalized) -> NutrientKey.POTASSIUM_MG
            matchesZinc(normalized) -> NutrientKey.ZINC_MG
            matchesPhosphorus(normalized) -> NutrientKey.PHOSPHORUS_MG
            matchesCopper(normalized) -> NutrientKey.COPPER_MG
            matchesManganese(normalized) -> NutrientKey.MANGANESE_MG
            matchesSelenium(normalized) -> NutrientKey.SELENIUM_UG
            matchesIodine(normalized) -> NutrientKey.IODINE_UG
            matchesChromium(normalized) -> NutrientKey.CHROMIUM_UG
            else -> null
        }

    private fun extractValueForKey(
        key: NutrientKey,
        row: SpatialRow,
        headerInfo: HeaderInfo,
        selection: ColumnSelection,
        limits: ExtractionLimits,
    ): Double? {
        return when (key) {
            NutrientKey.ENERGY -> extractEnergy(row, headerInfo, selection, limits).first
            NutrientKey.FATS,
            NutrientKey.SATURATED_FATS,
            NutrientKey.MONOUNSATURATED_FATS,
            NutrientKey.POLYUNSATURATED_FATS,
            NutrientKey.TRANS_FATS,
            NutrientKey.CARBOHYDRATES,
            NutrientKey.SUGARS,
            NutrientKey.ADDED_SUGARS,
            NutrientKey.DIETARY_FIBER,
            NutrientKey.PROTEINS,
            NutrientKey.SALT ->
                extractMassInGrams(
                    row = row,
                    headerInfo = headerInfo,
                    selection = selection,
                    maxGrams = limits.maxGrams,
                    allowTrailingNineAsGram = limits.allowTrailingNineAsGram,
                )

            NutrientKey.SODIUM_MG,
            NutrientKey.CHOLESTEROL_MG,
            NutrientKey.CAFFEINE_MG,
            NutrientKey.VITAMIN_B1_MG,
            NutrientKey.VITAMIN_B2_MG,
            NutrientKey.VITAMIN_B3_MG,
            NutrientKey.VITAMIN_B5_MG,
            NutrientKey.VITAMIN_B6_MG,
            NutrientKey.VITAMIN_C_MG,
            NutrientKey.VITAMIN_E_MG,
            NutrientKey.CALCIUM_MG,
            NutrientKey.IRON_MG,
            NutrientKey.MAGNESIUM_MG,
            NutrientKey.POTASSIUM_MG,
            NutrientKey.ZINC_MG,
            NutrientKey.PHOSPHORUS_MG,
            NutrientKey.COPPER_MG,
            NutrientKey.MANGANESE_MG ->
                extractMassInUnit(
                    row = row,
                    headerInfo = headerInfo,
                    selection = selection,
                    targetUnit = TargetUnit.MILLIGRAM,
                    defaultUnit = MassUnit.MILLIGRAM,
                )

            NutrientKey.VITAMIN_A_UG,
            NutrientKey.VITAMIN_B7_UG,
            NutrientKey.VITAMIN_B9_UG,
            NutrientKey.VITAMIN_B12_UG,
            NutrientKey.VITAMIN_D_UG,
            NutrientKey.VITAMIN_K_UG,
            NutrientKey.SELENIUM_UG,
            NutrientKey.IODINE_UG,
            NutrientKey.CHROMIUM_UG ->
                extractMassInUnit(
                    row = row,
                    headerInfo = headerInfo,
                    selection = selection,
                    targetUnit = TargetUnit.MICROGRAM,
                    defaultUnit = MassUnit.MICROGRAM,
                )
        }
    }

    private val per100MlRegex = Regex("""(?i)\b100\s*ml\b""")
    private val per100GRegex = Regex("""(?i)\b100\s*g\b""")
    private val per100LooseRegex = Regex("""(?i)(?:pro|je|per|na\s*/\s*w|na|w)\s*100\b""")
    private val servingHeaderKeywordRegex =
        Regex(
            """(?i)\b(?:portion(?:en)?|porc[ie]|serving|riegel|st[üu]ck|scheibe|becher|wrap|pizza|bar|dose|flasche)\b"""
        )
    private val percentHeaderRegex = Regex("""(?i)%|\b(?:rm|ri|nrv|dv)\b""")
    private val servingWeightRegex =
        Regex(
            """(?i)(?:portion(?:en)?|porc[ie]|serving|riegel|st[üu]ck|scheibe|becher|packung|wrap|pizza|bar|cup|dose|flasche)[^0-9\n]{0,24}(\d+(?:[.,]\d+)?)\s*(?:g|ml)\b"""
        )
    private val parenWeightRegex = Regex("""(?i)\(\s*(\d+(?:[.,]\d+)?)\s*(?:g|ml)\s*\)""")
    private val netWeightLabelRegex =
        Regex(
            """(?i)(?:netto(?:f[üu]llmenge|gewicht|inhalt)?|f[üu]llmenge|inhalt|abtropfgewicht|net\s*(?:wt\.?|weight)|poids\s*net|peso\s*neto)[^0-9\n]{0,16}(\d+(?:[.,]\d+)?)\s*(kg|g|ml|l)\b"""
        )
    private val eMarkWeightRegex =
        Regex(
            """(?i)(?:\be\s*(\d+(?:[.,]\d+)?)\s*(kg|g|ml|l)\b|\b(\d+(?:[.,]\d+)?)\s*(kg|g|ml|l)\s*e\b)"""
        )
    private val multiPackRegex =
        Regex("""(?i)\b(\d{1,2})\s*[x×]\s*(\d+(?:[.,]\d+)?)\s*(g|ml)\b""")
    private val packPortionsWithWeightRegex =
        Regex(
            """(?i)(?:enth[äa]lt|contient|obsahuje|contains)[^0-9\n]{0,16}(?:ca\.?\s*)?(\d{1,2})\s*(?:portion(?:en)?|porc[ie]|servings?)[^0-9\n]{0,16}(\d+(?:[.,]\d+)?)\s*(g|ml)\b"""
        )
    private val packPortionsCountRegex =
        Regex(
            """(?i)(?:enth[äa]lt|contient|obsahuje|contains)[^0-9\n]{0,16}(?:ca\.?\s*)?(\d+(?:[.,]\d+)?)\s*(?:portion(?:en)?|porc[ie]|servings?)\b"""
        )

    private fun detectHeader(rows: List<SpatialRow>): HeaderInfo {
        var found100Ml = false
        var found100G = false
        var foundServing = false
        var packageWeight: Double? = null
        var servingWeight: Double? = null
        var primaryColumnX: Float? = null
        var servingColumnX: Float? = null
        var percentColumnX: Float? = null

        val headerRows = rows.take(10)
        for (row in headerRows) {
            val rowText = row.text
            val lower = normalizeLabelText(rowText)

            if (servingWeight == null) {
                servingWeight = extractServingWeight(rowText)
            }

            if (servingHeaderKeywordRegex.containsMatchIn(lower)) {
                foundServing = true
            }

            for (seg in row.segments) {
                if (percentHeaderRegex.containsMatchIn(seg.text)) {
                    if (percentColumnX == null && seg.left > 0f) {
                        percentColumnX = seg.centerX
                    }
                    continue
                }

                val mlMatch = per100MlRegex.find(seg.text)
                val gMatch = per100GRegex.find(seg.text)
                val loose100Match = per100LooseRegex.find(seg.text)
                if (mlMatch != null) {
                    found100Ml = true
                    if (primaryColumnX == null && (seg.left > 0f || mlMatch.range.first > 0)) {
                        primaryColumnX = estimateMatchX(seg, mlMatch.range.first)
                    }
                } else if (gMatch != null) {
                    found100G = true
                    if (primaryColumnX == null && (seg.left > 0f || gMatch.range.first > 0)) {
                        primaryColumnX = estimateMatchX(seg, gMatch.range.first)
                    }
                } else if (loose100Match != null) {
                    found100G = true
                    if (primaryColumnX == null && (seg.left > 0f || loose100Match.range.first > 0)) {
                        primaryColumnX = estimateMatchX(seg, loose100Match.range.first)
                    }
                }

                val servingMatch = servingHeaderKeywordRegex.find(seg.text)
                if (servingMatch != null) {
                    val candidateX = estimateMatchX(seg, servingMatch.range.first)
                    val isDifferentFromPrimary =
                        primaryColumnX == null || abs(candidateX - primaryColumnX) > 20f
                    if (servingColumnX == null && isDifferentFromPrimary && (seg.left > 0f || servingMatch.range.first > 0)) {
                        servingColumnX = candidateX
                    }
                }
            }
        }

        if (servingWeight == null && foundServing) {
            for (row in headerRows) {
                val m = parenWeightRegex.find(row.text)
                if (m != null) {
                    val v = parseGermanNumber(m.groupValues[1])
                    if (v != null && v in 1.0..5000.0 && v != 100.0) {
                        servingWeight = v
                        break
                    }
                }
            }
        }

        val fullJoined = rows.joinToString("\n") { it.text }
        val (detectedPackWeight, detectedServingFromPack) =
            extractPackageAndServingWeights(fullJoined, servingWeight)
        if (servingWeight == null && detectedServingFromPack != null) {
            servingWeight = detectedServingFromPack
        }
        if (servingWeight == null) {
            for (row in rows) {
                servingWeight = extractServingWeight(row.text)
                if (servingWeight != null) break
            }
        }
        packageWeight =
            detectedPackWeight
                ?: extractPackageAndServingWeights(fullJoined, servingWeight).first

        val basis =
            when {
                found100Ml -> NutritionBasis.Per100ml
                found100G -> NutritionBasis.Per100g
                foundServing -> NutritionBasis.PerServing
                else -> NutritionBasis.Per100g
            }

        return HeaderInfo(
            basis = basis,
            packageWeight = packageWeight,
            servingWeight = servingWeight,
            primaryColumnX = primaryColumnX,
            servingColumnX = servingColumnX,
            percentColumnX = percentColumnX,
        )
    }

    private fun extractPackageAndServingWeights(
        text: String,
        existingServingWeight: Double?,
    ): Pair<Double?, Double?> {
        var packWeight: Double? = null
        var servingFromPack: Double? = null

        val netMatch = netWeightLabelRegex.find(text)
        if (netMatch != null) {
            packWeight = toGramsOrMl(netMatch.groupValues[1], netMatch.groupValues[2])
        }

        val packWithWeight = packPortionsWithWeightRegex.find(text)
        if (packWithWeight != null) {
            val count = packWithWeight.groupValues[1].toDoubleOrNull()
            val each = parseGermanNumber(packWithWeight.groupValues[2])
            if (count != null && each != null && count in 1.0..50.0 && each in 1.0..5000.0) {
                servingFromPack = each
                if (packWeight == null) {
                    packWeight = count * each
                }
            }
        }

        val multiMatch = multiPackRegex.find(text)
        if (multiMatch != null) {
            val count = multiMatch.groupValues[1].toDoubleOrNull()
            val each = parseGermanNumber(multiMatch.groupValues[2])
            if (count != null && each != null && count in 2.0..50.0 && each in 5.0..5000.0) {
                if (servingFromPack == null) {
                    servingFromPack = each
                }
                if (packWeight == null) {
                    packWeight = count * each
                }
            }
        }

        if (packWeight == null) {
            val eMatch = eMarkWeightRegex.find(text)
            if (eMatch != null) {
                val num = eMatch.groupValues[1].ifBlank { eMatch.groupValues[3] }
                val unit = eMatch.groupValues[2].ifBlank { eMatch.groupValues[4] }
                val weight = toGramsOrMl(num, unit)
                if (weight != null && weight in 5.0..10000.0 && weight != 100.0) {
                    packWeight = weight
                }
            }
        }

        val effectiveServing = existingServingWeight ?: servingFromPack
        if (packWeight == null && effectiveServing != null) {
            val countMatch = packPortionsCountRegex.find(text)
            if (countMatch != null) {
                val count = parseGermanNumber(countMatch.groupValues[1])
                if (count != null && count in 1.0..50.0) {
                    packWeight = round(count * effectiveServing * 10.0) / 10.0
                }
            }
        }

        return packWeight to servingFromPack
    }

    private fun toGramsOrMl(rawNum: String, rawUnit: String): Double? {
        val value = parseGermanNumber(rawNum) ?: return null
        val scaled =
            when (rawUnit.lowercase()) {
                "kg", "l" -> value * 1000.0
                else -> value
            }
        return scaled.takeIf { it in 1.0..20000.0 }
    }

    private fun extractServingWeight(text: String): Double? {
        val m1 = servingWeightRegex.find(text)
        if (m1 != null) {
            val value = parseGermanNumber(m1.groupValues[1])
            if (value != null && value in 1.0..5000.0 && value != 100.0) return value
        }
        val lower = text.lowercase()
        if (servingHeaderKeywordRegex.containsMatchIn(lower)) {
            val m2 = parenWeightRegex.find(text)
            if (m2 != null) {
                val value = parseGermanNumber(m2.groupValues[1])
                if (value != null && value in 1.0..5000.0 && value != 100.0) return value
            }
        }
        return null
    }

    private fun isHeaderOnlyRow(normalized: String): Boolean {
        if (classifyNutrientRow(normalized) != null) return false
        return normalized.contains("nahrwert") ||
            normalized.contains("durchschnittlich") ||
            normalized.contains("durchschnitlich") ||
            normalized.contains("valeurs nutritionnelles") ||
            normalized.contains("nutrition facts") ||
            normalized.contains("informacja") ||
            normalized.contains("hranljiv") ||
            normalized.contains("hronjiv") ||
            normalized.contains("vyzivov") ||
            normalized.contains("packung enthalt") ||
            normalized.contains("emballage contient") ||
            normalized.contains("baleni obsahuje") ||
            per100MlRegex.containsMatchIn(normalized) ||
            per100GRegex.containsMatchIn(normalized) ||
            per100LooseRegex.containsMatchIn(normalized) ||
            (servingHeaderKeywordRegex.containsMatchIn(normalized) &&
                !normalized.contains("kcal") &&
                !normalized.contains("kj"))
    }

    private fun isReferenceDisclaimerRow(normalized: String): Boolean {
        return normalized.contains("referenzmenge") ||
            normalized.contains("8400") ||
            normalized.contains("8.400") ||
            normalized.contains("2000 kcal") ||
            normalized.contains("2.000 kcal") ||
            normalized.contains("erwachsenen") ||
            normalized.contains("adulte-type") ||
            normalized.contains("reference intake") ||
            normalized.contains("daily value")
    }

    private fun isValueCandidateRow(text: String): Boolean {
        val trimmed = text.trim()
        if (Regex("""^\d+(?:[.,]\d+)?\s*%$""").matches(trimmed)) return false
        return massValueRegex.containsMatchIn(trimmed) ||
            kcalRegex.containsMatchIn(trimmed) ||
            kjRegex.containsMatchIn(trimmed)
    }

    private data class PositionedNumber(
        val value: Double,
        val x: Float,
        val unit: String,
        val hasExplicitUnit: Boolean = unit.isNotEmpty(),
    )

    private val kcalRegex =
        Regex("""(?i)(?<![a-z0-9])(\d{1,4}(?:[.,]\d{1,2})?)\s*(?:kcal|kca1|kcai|keal|cal)\b""")
    private val kjRegex =
        Regex("""(?i)(?<![a-z0-9])(\d(?:\.\d{3}|\s\d{3})|\d{2,5}(?:[.,]\d{1,2})?)\s*(?:kj|k\s*j)\b""")
    private val plainEnergyPairRegex = Regex("""(?i)(\d{3,5})\s*/\s*(\d{1,4})\b""")

    private fun extractEnergy(
        row: SpatialRow,
        headerInfo: HeaderInfo,
        selection: ColumnSelection,
        limits: ExtractionLimits,
    ): Pair<Double?, Double?> {
        val kcalCandidates = mutableListOf<PositionedNumber>()
        val kjCandidates = mutableListOf<PositionedNumber>()

        for (seg in row.segments) {
            val segText = fixEnergyNumberOcr(seg.text)

            for (m in kcalRegex.findAll(segText)) {
                val v = parseGermanNumber(m.groupValues[1])
                if (v != null && v in 0.0..limits.maxKcal) {
                    val approxX = estimateMatchX(seg, m.range.first)
                    kcalCandidates.add(PositionedNumber(v, approxX, "kcal", hasExplicitUnit = true))
                }
            }

            for (m in kjRegex.findAll(segText)) {
                val v = parseKjNumber(m.groupValues[1])
                if (v != null && v in 0.0..limits.maxKj) {
                    val approxX = estimateMatchX(seg, m.range.first)
                    kjCandidates.add(PositionedNumber(v, approxX, "kJ", hasExplicitUnit = true))
                }
            }
        }

        if (kcalCandidates.isEmpty() || kjCandidates.isEmpty()) {
            val joined = fixEnergyNumberOcr(row.text)
            if (kcalCandidates.isEmpty()) {
                for (m in kcalRegex.findAll(joined)) {
                    val v = parseGermanNumber(m.groupValues[1])
                    if (v != null && v in 0.0..limits.maxKcal) {
                        kcalCandidates.add(
                            PositionedNumber(v, m.range.first.toFloat(), "kcal", hasExplicitUnit = true)
                        )
                    }
                }
            }
            if (kjCandidates.isEmpty()) {
                for (m in kjRegex.findAll(joined)) {
                    val v = parseKjNumber(m.groupValues[1])
                    if (v != null && v in 0.0..limits.maxKj) {
                        kjCandidates.add(
                            PositionedNumber(v, m.range.first.toFloat(), "kJ", hasExplicitUnit = true)
                        )
                    }
                }
            }
        }

        if (
            kcalCandidates.isEmpty() &&
                kjCandidates.isEmpty() &&
                selection == ColumnSelection.PRIMARY &&
                matchesEnergy(normalizeLabelText(row.text))
        ) {
            val m = plainEnergyPairRegex.find(row.text)
            if (m != null) {
                val first = m.groupValues[1].toDoubleOrNull()
                val second = m.groupValues[2].toDoubleOrNull()
                if (first != null && second != null && first > second * 3.0 && first < second * 5.0) {
                    return second to first
                }
            }
            val bare = extractBareNumberAfterLabel(row, headerInfo, selection, maxVal = limits.maxKcal)
            if (bare != null) {
                return bare to null
            }
        }

        val chosenKcal = pickByColumn(kcalCandidates, headerInfo, selection)?.value
        val chosenKj = pickByColumn(kjCandidates, headerInfo, selection)?.value
        return chosenKcal to chosenKj
    }

    private enum class MassUnit {
        GRAM,
        MILLIGRAM,
        MICROGRAM,
    }

    private enum class TargetUnit {
        GRAM,
        MILLIGRAM,
        MICROGRAM,
    }

    private data class PositionedMass(
        val value: Double,
        val rawNumber: String,
        val unit: MassUnit?,
        val x: Float,
    )

    private val massValueRegex =
        Regex(
            """(?i)(?:[<≤]\s*)?(\d+(?:[.,]\d+)?)\s*(mg|µg|μg|ug|mcg|gr|g)?(?![a-zA-Z0-9%.,])"""
        )

    private fun extractMassInGrams(
        row: SpatialRow,
        headerInfo: HeaderInfo,
        selection: ColumnSelection,
        maxGrams: Double,
        allowTrailingNineAsGram: Boolean,
    ): Double? {
        val candidates =
            collectMassCandidates(row).mapNotNull { candidate ->
                val rawGrams =
                    when (candidate.unit) {
                        MassUnit.GRAM, null -> candidate.value
                        MassUnit.MILLIGRAM -> candidate.value / 1_000.0
                        MassUnit.MICROGRAM -> candidate.value / 1_000_000.0
                    }

                val grams =
                    if (
                        rawGrams > maxGrams &&
                            allowTrailingNineAsGram &&
                            candidate.unit == null &&
                            candidate.rawNumber.length >= 2 &&
                            candidate.rawNumber.endsWith("9") &&
                            !candidate.rawNumber.contains('.') &&
                            !candidate.rawNumber.contains(',')
                    ) {
                        candidate.rawNumber.dropLast(1).toDoubleOrNull()
                    } else {
                        rawGrams
                    }

                if (grams != null && grams in 0.0..maxGrams) {
                    PositionedNumber(
                        value = grams,
                        x = candidate.x,
                        unit = "g",
                        hasExplicitUnit = candidate.unit != null,
                    )
                } else {
                    null
                }
            }

        if (candidates.isEmpty()) {
            if (selection == ColumnSelection.PRIMARY && normalizeLabelText(row.text).contains("spuren")) {
                return 0.0
            }
            return null
        }

        return pickByColumn(candidates, headerInfo, selection)?.value
    }

    private fun extractMassInUnit(
        row: SpatialRow,
        headerInfo: HeaderInfo,
        selection: ColumnSelection,
        targetUnit: TargetUnit,
        defaultUnit: MassUnit,
    ): Double? {
        val candidates =
            collectMassCandidates(row).mapNotNull { candidate ->
                val unit = candidate.unit ?: defaultUnit
                val converted = convertMass(candidate.value, from = unit, to = targetUnit)
                if (converted >= 0.0) {
                    PositionedNumber(
                        value = converted,
                        x = candidate.x,
                        unit = targetUnit.name,
                        hasExplicitUnit = candidate.unit != null,
                    )
                } else {
                    null
                }
            }

        return pickByColumn(candidates, headerInfo, selection)?.value
    }

    private fun convertMass(value: Double, from: MassUnit, to: TargetUnit): Double {
        val inGrams =
            when (from) {
                MassUnit.GRAM -> value
                MassUnit.MILLIGRAM -> value / 1_000.0
                MassUnit.MICROGRAM -> value / 1_000_000.0
            }
        return when (to) {
            TargetUnit.GRAM -> inGrams
            TargetUnit.MILLIGRAM -> inGrams * 1_000.0
            TargetUnit.MICROGRAM -> inGrams * 1_000_000.0
        }
    }

    private fun collectMassCandidates(row: SpatialRow): List<PositionedMass> {
        val result = mutableListOf<PositionedMass>()

        for ((segIdx, seg) in row.segments.withIndex()) {
            val cleaned = stripLabelNumbers(seg.text)
            if (cleaned.isBlank()) continue

            for (m in massValueRegex.findAll(cleaned)) {
                val endIndex = m.range.last + 1
                val trailing = cleaned.substring(endIndex).trimStart()
                if (
                    trailing.startsWith("%") ||
                        trailing.startsWith("kj", ignoreCase = true) ||
                        trailing.startsWith("kcal", ignoreCase = true)
                ) {
                    continue
                }

                val unitToken = m.groupValues[2].lowercase()
                if (
                    unitToken.isEmpty() &&
                        segIdx == 0 &&
                        row.segments.size > 1 &&
                        hasLetters(cleaned)
                ) {
                    continue
                }

                val rawNumber = m.groupValues[1]
                val value = parseGermanNumber(rawNumber) ?: continue
                val unit =
                    when (unitToken) {
                        "g", "gr" -> MassUnit.GRAM
                        "mg" -> MassUnit.MILLIGRAM
                        "µg", "μg", "ug", "mcg" -> MassUnit.MICROGRAM
                        else -> null
                    }

                val approxX = estimateMatchX(seg, m.range.first)
                result.add(
                    PositionedMass(value = value, rawNumber = rawNumber, unit = unit, x = approxX)
                )
            }
        }

        val withUnit = result.filter { it.unit != null }
        return if (withUnit.isNotEmpty()) withUnit else result
    }

    private fun extractBareNumberAfterLabel(
        row: SpatialRow,
        headerInfo: HeaderInfo,
        selection: ColumnSelection,
        maxVal: Double,
    ): Double? {
        val candidates =
            collectMassCandidates(row)
                .filter { it.unit == null && it.value in 0.0..maxVal }
                .map { PositionedNumber(it.value, it.x, "", hasExplicitUnit = false) }
        return pickByColumn(candidates, headerInfo, selection)?.value
    }

    private fun pickByColumn(
        candidates: List<PositionedNumber>,
        headerInfo: HeaderInfo,
        selection: ColumnSelection,
    ): PositionedNumber? {
        if (candidates.isEmpty()) return null

        val filtered =
            candidates
                .filterNot { candidate ->
                    val pctX = headerInfo.percentColumnX
                    val srvX = headerInfo.servingColumnX
                    pctX != null &&
                        srvX != null &&
                        !candidate.hasExplicitUnit &&
                        abs(candidate.x - pctX) < abs(candidate.x - srvX)
                }
                .sortedBy { it.x }

        if (filtered.isEmpty()) return null

        val primaryX = headerInfo.primaryColumnX
        val servingX = headerInfo.servingColumnX

        return when (selection) {
            ColumnSelection.PRIMARY -> {
                if (filtered.size == 1) {
                    filtered.first()
                } else if (primaryX != null) {
                    filtered.minByOrNull { abs(it.x - primaryX) }
                } else {
                    filtered.first()
                }
            }

            ColumnSelection.SERVING -> {
                if (filtered.size == 1) {
                    val only = filtered.first()
                    if (
                        primaryX != null &&
                            servingX != null &&
                            abs(only.x - servingX) < abs(only.x - primaryX)
                    ) {
                        only
                    } else {
                        null
                    }
                } else {
                    val primaryPick =
                        if (primaryX != null) {
                            filtered.minByOrNull { abs(it.x - primaryX) }
                        } else {
                            filtered.first()
                        }
                    val remaining = filtered.filter { it !== primaryPick }
                    if (remaining.isEmpty()) {
                        null
                    } else if (servingX != null) {
                        remaining.minByOrNull { abs(it.x - servingX) }
                    } else {
                        remaining.first()
                    }
                }
            }
        }
    }

    private fun estimateMatchX(seg: OcrTextLine, charIndex: Int): Float {
        if (seg.text.isEmpty()) return seg.centerX
        val fraction = (charIndex.toFloat() / seg.text.length.toFloat()).coerceIn(0f, 1f)
        return seg.left + seg.width * fraction
    }

    private val labelEmbeddedNumberRegex =
        Regex("""(?i)\b(?:vitamin\s*b\s*(?:12|[1-9])|b\s*(?:12|[1-9])|omega[- ]?[36])\b""")

    private fun stripLabelNumbers(text: String): String {
        val withoutVitaminNums = labelEmbeddedNumberRegex.replace(text, " ")
        return fixMassNumberOcr(withoutVitaminNums)
    }

    private fun fixEnergyNumberOcr(text: String): String {
        return text
            .replace("kca1", "kcal", ignoreCase = true)
            .replace("kcaI", "kcal", ignoreCase = true)
            .replace("keal", "kcal", ignoreCase = true)
            .replace(Regex("""(?<=\d)[oO](?=\d)"""), "0")
    }

    private fun fixMassNumberOcr(text: String): String {
        return text
            .replace(Regex("""(?i)(?<![a-z])[oO]([.,]\d)""")) { m -> "0${m.groupValues[1]}" }
            .replace(Regex("""(?i)(\d[.,])[oO](?=\s*(?:g|mg|µg|ug)\b)""")) { m ->
                "${m.groupValues[1]}0"
            }
            .replace("≤", "<")
    }

    private fun parseGermanNumber(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()

    private fun parseKjNumber(raw: String): Double? {
        val trimmed = raw.trim()
        if (Regex("""^\d\.\d{3}$""").matches(trimmed)) {
            return trimmed.replace(".", "").toDoubleOrNull()
        }
        if (Regex("""^\d\s+\d{3}$""").matches(trimmed)) {
            return trimmed.replace(Regex("""\s+"""), "").toDoubleOrNull()
        }
        return parseGermanNumber(trimmed)
    }

    private fun hasLetters(text: String): Boolean = text.any { it.isLetter() }

    private fun containsDigit(text: String): Boolean = text.any { it.isDigit() }

    private fun normalizeLabelText(text: String): String {
        return text
            .lowercase()
            .replace('ä', 'a')
            .replace('ö', 'o')
            .replace('ü', 'u')
            .replace('ß', 's')
            .replace('β', 's')
            .replace('á', 'a')
            .replace('à', 'a')
            .replace('é', 'e')
            .replace('è', 'e')
            .replace('ê', 'e')
            .replace('ě', 'e')
            .replace('í', 'i')
            .replace('ó', 'o')
            .replace('ú', 'u')
            .replace('ů', 'u')
            .replace('ý', 'y')
            .replace('ć', 'c')
            .replace('č', 'c')
            .replace('ł', 'l')
            .replace('ń', 'n')
            .replace('ś', 's')
            .replace('š', 's')
            .replace('ź', 'z')
            .replace('ż', 'z')
            .replace('ž', 'z')
            .replace('ę', 'e')
            .replace('ą', 'a')
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun matchesEnergy(s: String): Boolean =
        s.contains("brennwert") ||
            s.contains("energie") ||
            s.contains("energja") ||
            s.contains("energy") ||
            s.contains("energetick") ||
            s.contains("energetyczn") ||
            s.contains("kalorien") ||
            s.contains("calories") ||
            s.contains("kcal") ||
            Regex("""\bkj\b""").containsMatchIn(s)

    private fun matchesSaturatedFats(s: String): Boolean {
        if (s.contains("unges") || s.contains("unsaturated")) return false
        return Regex("""\bges[auo]e?ttigt""").containsMatchIn(s) ||
            Regex("""\bsaturated\b""").containsMatchIn(s) ||
            Regex("""\bsaturates\b""").containsMatchIn(s) ||
            s.contains("gras satures") ||
            s.contains("nasycen") ||
            s.contains("nasycon") ||
            s.contains("zasicen") ||
            s.contains("zosicen")
    }

    private fun matchesMonounsaturatedFats(s: String): Boolean =
        s.contains("einfach unges") ||
            s.contains("monounsaturated") ||
            s.contains("mono-unsaturated")

    private fun matchesPolyunsaturatedFats(s: String): Boolean =
        s.contains("mehrfach unges") ||
            s.contains("polyunsaturated") ||
            s.contains("poly-unsaturated")

    private fun matchesTransFats(s: String): Boolean =
        s.contains("trans-fett") ||
            s.contains("trans fett") ||
            s.contains("transfett") ||
            s.contains("trans fat")

    private fun matchesTotalFats(s: String): Boolean {
        if (
            s.contains("fettsaur") ||
                s.contains("fettsour") ||
                s.contains("fettsaeur") ||
                Regex("""ges[auo]e?ttigt""").containsMatchIn(s) ||
                s.contains("unges") ||
                s.contains("saturated") ||
                s.contains("gras satures") ||
                s.contains("nasycen") ||
                s.contains("nasycon") ||
                s.contains("zasicen") ||
                s.contains("zosicen") ||
                s.contains("trans")
        ) {
            return false
        }
        return Regex("""\bfett\b""").containsMatchIn(s) ||
            Regex("""\btotal\s+fat\b""").containsMatchIn(s) ||
            Regex("""\bfat\b""").containsMatchIn(s) ||
            s.contains("matieres grasses") ||
            Regex("""\btuky\b""").containsMatchIn(s) ||
            Regex("""\bmasti\b""").containsMatchIn(s) ||
            Regex("""\btl?uszcz\b""").containsMatchIn(s)
    }

    private fun matchesCarbohydrates(s: String): Boolean =
        s.contains("kohlenhydr") ||
            s.contains("kohlehydr") ||
            s.contains("carbohydr") ||
            Regex("""\bcarbs\b""").containsMatchIn(s) ||
            Regex("""\bglucides\b""").containsMatchIn(s) ||
            Regex("""\bs[ao]charid""").containsMatchIn(s) ||
            s.contains("weglowodan") ||
            s.contains("ugljikohidr") ||
            s.contains("ugjikohidr")

    private fun matchesAddedSugars(s: String): Boolean =
        s.contains("zugesetzter zucker") ||
            s.contains("zugesetzte zucker") ||
            s.contains("added sugar")

    private fun matchesSugars(s: String): Boolean {
        if (s.contains("alkohol") || s.contains("polyol")) return false
        return s.contains("zucker") ||
            Regex("""\bsugars?\b""").containsMatchIn(s) ||
            Regex("""\bsucres?\b""").containsMatchIn(s) ||
            Regex("""\bcukry\b""").containsMatchIn(s) ||
            s.contains("seceri")
    }

    private fun matchesIgnoredCarbSubrow(s: String): Boolean =
        s.contains("mehrwertige alkohol") ||
            s.contains("polyol") ||
            Regex("""\bstarke\b""").containsMatchIn(s) ||
            Regex("""\bstarch\b""").containsMatchIn(s)

    private fun matchesDietaryFiber(s: String): Boolean =
        Regex("""b[ao]l+i?aststoff""").containsMatchIn(s) ||
            s.contains("nahrungsfaser") ||
            s.contains("dietary fiber") ||
            s.contains("dietary fibre") ||
            s.contains("fibres alimentaires") ||
            Regex("""\bfib(?:er|re)s?\b""").containsMatchIn(s) ||
            s.contains("blonnik") ||
            s.contains("vlaknin") ||
            s.contains("viaknin") ||
            s.contains("vlakna") ||
            s.contains("vlokna")

    private fun matchesProteins(s: String): Boolean =
        s.contains("eiweis") ||
            s.contains("eiweib") ||
            s.contains("eiwei8") ||
            s.contains("protein") ||
            s.contains("bilkovin") ||
            s.contains("bjelancevin") ||
            s.contains("bialk") ||
            Regex("""\bbiako\b""").containsMatchIn(s)

    private fun matchesSalt(s: String): Boolean =
        Regex("""\b(?:koch)?salz\b""").containsMatchIn(s) ||
            Regex("""\bsalt\b""").containsMatchIn(s) ||
            Regex("""\bsel\b""").containsMatchIn(s) ||
            (s.contains("salz") && (s.contains("sol") || s.contains("sul"))) ||
            (Regex("""\bsul\b""").containsMatchIn(s) && Regex("""\bsol\b""").containsMatchIn(s))

    private fun matchesSodium(s: String): Boolean =
        s.contains("natrium") || s.contains("sodium")

    private fun matchesCholesterol(s: String): Boolean =
        s.contains("cholesterin") || s.contains("cholesterol")

    private fun matchesCaffeine(s: String): Boolean =
        s.contains("koffein") || s.contains("coffein") || s.contains("caffeine")

    private fun matchesVitaminA(s: String): Boolean =
        Regex("""\bvitamin\s*a\b""").containsMatchIn(s) || s.contains("retinol")

    private fun matchesVitaminB1(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*1\b""").containsMatchIn(s) || s.contains("thiamin")

    private fun matchesVitaminB2(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*2\b""").containsMatchIn(s) || s.contains("riboflavin")

    private fun matchesVitaminB3(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*3\b""").containsMatchIn(s) || s.contains("niacin")

    private fun matchesVitaminB5(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*5\b""").containsMatchIn(s) || s.contains("pantothen")

    private fun matchesVitaminB6(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*6\b""").containsMatchIn(s) || s.contains("pyridoxin")

    private fun matchesVitaminB7(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*7\b""").containsMatchIn(s) || s.contains("biotin")

    private fun matchesVitaminB9(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*9\b""").containsMatchIn(s) ||
            s.contains("folsaur") ||
            s.contains("folsaeur") ||
            s.contains("folat") ||
            s.contains("folic acid")

    private fun matchesVitaminB12(s: String): Boolean =
        Regex("""\b(?:vitamin\s*)?b\s*12\b""").containsMatchIn(s) || s.contains("cobalamin")

    private fun matchesVitaminC(s: String): Boolean =
        Regex("""\bvitamin\s*c\b""").containsMatchIn(s) || s.contains("ascorbin")

    private fun matchesVitaminD(s: String): Boolean =
        Regex("""\bvitamin\s*d\d?\b""").containsMatchIn(s)

    private fun matchesVitaminE(s: String): Boolean =
        Regex("""\bvitamin\s*e\b""").containsMatchIn(s) || s.contains("tocopherol")

    private fun matchesVitaminK(s: String): Boolean =
        Regex("""\bvitamin\s*k\d?\b""").containsMatchIn(s)

    private fun matchesCalcium(s: String): Boolean =
        s.contains("calcium") || s.contains("kalzium")

    private fun matchesIron(s: String): Boolean =
        Regex("""\beisen\b""").containsMatchIn(s) || Regex("""\biron\b""").containsMatchIn(s)

    private fun matchesMagnesium(s: String): Boolean = s.contains("magnesium")

    private fun matchesPotassium(s: String): Boolean =
        Regex("""\bkalium\b""").containsMatchIn(s) || s.contains("potassium")

    private fun matchesZinc(s: String): Boolean =
        Regex("""\bzink\b""").containsMatchIn(s) || Regex("""\bzinc\b""").containsMatchIn(s)

    private fun matchesPhosphorus(s: String): Boolean = s.contains("phosphor")

    private fun matchesCopper(s: String): Boolean =
        s.contains("kupfer") || s.contains("copper")

    private fun matchesManganese(s: String): Boolean =
        Regex("""\bmangan\b""").containsMatchIn(s) || s.contains("manganese")

    private fun matchesSelenium(s: String): Boolean =
        Regex("""\bselen\b""").containsMatchIn(s) || s.contains("selenium")

    private fun matchesIodine(s: String): Boolean =
        Regex("""\bjod\b""").containsMatchIn(s) || s.contains("iodine")

    private fun matchesChromium(s: String): Boolean =
        Regex("""\bchrom\b""").containsMatchIn(s) || s.contains("chromium")
}
