package com.maksimowiczm.foodyou.app.ui.food.product

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.maksimowiczm.foodyou.app.ui.common.form.FormField
import com.maksimowiczm.foodyou.common.compose.utility.formatClipZeros
import com.maksimowiczm.foodyou.common.domain.measurement.Measurement
import com.maksimowiczm.foodyou.nutritionocr.model.NutritionBasis
import com.maksimowiczm.foodyou.nutritionocr.model.ParsedNutritionLabel

internal fun ProductFormState.applyNutritionLabel(label: ParsedNutritionLabel) {
    when (label.basis) {
        NutritionBasis.Per100g -> {
            isLiquid = false
            measurement = Measurement.Gram(100.0)
        }

        NutritionBasis.Per100ml -> {
            isLiquid = true
            measurement = Measurement.Milliliter(100.0)
        }

        NutritionBasis.PerServing -> {
            measurement = Measurement.Serving(1.0)
        }
    }

    val detectedServing = label.servingWeight
    if (
        detectedServing != null &&
            (label.basis == NutritionBasis.PerServing || servingWeight.textFieldState.text.isBlank())
    ) {
        servingWeight.setIfNotNull(detectedServing)
    }

    val energyKcal = label.energyKcal
    if (energyKcal != null) {
        autoCalculateEnergy = false
        val formattedEnergy = energyFormatter.fromKcal(energyKcal).formatClipZeros()
        energy.textFieldState.setTextAndPlaceCursorAtEnd(formattedEnergy)
    }

    proteins.setIfNotNull(label.proteins)
    carbohydrates.setIfNotNull(label.carbohydrates)
    fats.setIfNotNull(label.fats)

    saturatedFats.setIfNotNull(label.saturatedFats)
    monounsaturatedFats.setIfNotNull(label.monounsaturatedFats)
    polyunsaturatedFats.setIfNotNull(label.polyunsaturatedFats)
    transFats.setIfNotNull(label.transFats)

    sugars.setIfNotNull(label.sugars)
    addedSugars.setIfNotNull(label.addedSugars)
    dietaryFiber.setIfNotNull(label.dietaryFiber)

    salt.setIfNotNull(label.salt)
    sodiumMilli.setIfNotNull(label.sodiumMg)
    cholesterolMilli.setIfNotNull(label.cholesterolMg)
    caffeineMilli.setIfNotNull(label.caffeineMg)

    vitaminAMicro.setIfNotNull(label.vitaminAUg)
    vitaminB1Milli.setIfNotNull(label.vitaminB1Mg)
    vitaminB2Milli.setIfNotNull(label.vitaminB2Mg)
    vitaminB3Milli.setIfNotNull(label.vitaminB3Mg)
    vitaminB5Milli.setIfNotNull(label.vitaminB5Mg)
    vitaminB6Milli.setIfNotNull(label.vitaminB6Mg)
    vitaminB7Micro.setIfNotNull(label.vitaminB7Ug)
    vitaminB9Micro.setIfNotNull(label.vitaminB9Ug)
    vitaminB12Micro.setIfNotNull(label.vitaminB12Ug)
    vitaminCMilli.setIfNotNull(label.vitaminCMg)
    vitaminDMicro.setIfNotNull(label.vitaminDUg)
    vitaminEMilli.setIfNotNull(label.vitaminEMg)
    vitaminKMicro.setIfNotNull(label.vitaminKUg)

    calciumMilli.setIfNotNull(label.calciumMg)
    ironMilli.setIfNotNull(label.ironMg)
    magnesiumMilli.setIfNotNull(label.magnesiumMg)
    potassiumMilli.setIfNotNull(label.potassiumMg)
    zincMilli.setIfNotNull(label.zincMg)
    phosphorusMilli.setIfNotNull(label.phosphorusMg)
    copperMilli.setIfNotNull(label.copperMg)
    manganeseMilli.setIfNotNull(label.manganeseMg)
    seleniumMicro.setIfNotNull(label.seleniumUg)
    iodineMicro.setIfNotNull(label.iodineUg)
    chromiumMicro.setIfNotNull(label.chromiumUg)
}

private fun FormField<Float?, ProductFormFieldError>.setIfNotNull(value: Double?) {
    if (value != null) {
        textFieldState.setTextAndPlaceCursorAtEnd(value.formatClipZeros("%.4f"))
    }
}
