package com.maksimowiczm.foodyou.nutritionocr.parser

import com.maksimowiczm.foodyou.nutritionocr.model.NutritionBasis
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NutritionLabelParserTest {

    @Test
    fun parsesStandardGermanNaehrwerttabellePlainText() {
        val text =
            """
            Durchschnittliche Nährwerte pro 100 g
            Brennwert 1.520 kJ / 360 kcal
            Fett 3,2 g
            davon gesättigte Fettsäuren 0,5 g
            Kohlenhydrate 68,5 g
            davon Zucker 1,2 g
            Ballaststoffe 8,5 g
            Eiweiß 12,0 g
            Salz 0,02 g
            """
                .trimIndent()

        val result = NutritionLabelParser.parsePlainText(text)

        assertEquals(NutritionBasis.Per100g, result.basis)
        assertEquals(360.0, result.energyKcal)
        assertEquals(1520.0, result.energyKj)
        assertEquals(3.2, result.fats)
        assertEquals(0.5, result.saturatedFats)
        assertEquals(68.5, result.carbohydrates)
        assertEquals(1.2, result.sugars)
        assertEquals(8.5, result.dietaryFiber)
        assertEquals(12.0, result.proteins)
        assertEquals(0.02, result.salt)
    }

    @Test
    fun parsesTwoColumnSplitBlocksGermanTableWithPortionAndPercentRm() {
        val lines =
            listOf(
                OcrTextLine("Nährwerte", left = 10f, top = 10f, right = 180f, bottom = 30f),
                OcrTextLine("pro 100 g", left = 360f, top = 10f, right = 480f, bottom = 30f),
                OcrTextLine(
                    "pro Portion (30 g)",
                    left = 520f,
                    top = 10f,
                    right = 720f,
                    bottom = 30f,
                ),
                OcrTextLine("% RM*", left = 760f, top = 10f, right = 840f, bottom = 30f),
                OcrTextLine("Energie", left = 10f, top = 50f, right = 140f, bottom = 72f),
                OcrTextLine("Fett", left = 10f, top = 110f, right = 90f, bottom = 132f),
                OcrTextLine("davon gesättigte", left = 10f, top = 145f, right = 230f, bottom = 165f),
                OcrTextLine("Fettsäuren", left = 10f, top = 168f, right = 160f, bottom = 188f),
                OcrTextLine("Kohlenhydrate", left = 10f, top = 205f, right = 200f, bottom = 227f),
                OcrTextLine("davon Zucker", left = 10f, top = 240f, right = 190f, bottom = 262f),
                OcrTextLine("Ballaststoffe", left = 10f, top = 275f, right = 180f, bottom = 297f),
                OcrTextLine("Eiweiß", left = 10f, top = 310f, right = 110f, bottom = 332f),
                OcrTextLine("Salz", left = 10f, top = 345f, right = 80f, bottom = 367f),
                OcrTextLine("1840 kJ", left = 365f, top = 48f, right = 475f, bottom = 70f),
                OcrTextLine("438 kcal", left = 365f, top = 74f, right = 475f, bottom = 96f),
                OcrTextLine("14,5 g", left = 370f, top = 110f, right = 460f, bottom = 132f),
                OcrTextLine("2,1 g", left = 370f, top = 168f, right = 460f, bottom = 188f),
                OcrTextLine("62,0 g", left = 370f, top = 205f, right = 460f, bottom = 227f),
                OcrTextLine("18,4 g", left = 370f, top = 240f, right = 460f, bottom = 262f),
                OcrTextLine("6,8 g", left = 370f, top = 275f, right = 460f, bottom = 297f),
                OcrTextLine("11,2 g", left = 370f, top = 310f, right = 460f, bottom = 332f),
                OcrTextLine("0,65 g", left = 370f, top = 345f, right = 460f, bottom = 367f),
                OcrTextLine("552 kJ", left = 540f, top = 48f, right = 640f, bottom = 70f),
                OcrTextLine("131 kcal", left = 540f, top = 74f, right = 640f, bottom = 96f),
                OcrTextLine("4,4 g", left = 545f, top = 110f, right = 630f, bottom = 132f),
                OcrTextLine("0,6 g", left = 545f, top = 168f, right = 630f, bottom = 188f),
                OcrTextLine("18,6 g", left = 545f, top = 205f, right = 630f, bottom = 227f),
                OcrTextLine("5,5 g", left = 545f, top = 240f, right = 630f, bottom = 262f),
                OcrTextLine("2,0 g", left = 545f, top = 275f, right = 630f, bottom = 297f),
                OcrTextLine("3,4 g", left = 545f, top = 310f, right = 630f, bottom = 332f),
                OcrTextLine("0,20 g", left = 545f, top = 345f, right = 630f, bottom = 367f),
                OcrTextLine("7%", left = 770f, top = 50f, right = 820f, bottom = 72f),
                OcrTextLine("6%", left = 770f, top = 110f, right = 820f, bottom = 132f),
                OcrTextLine(
                    "*Referenzmenge für einen durchschnittlichen Erwachsenen (8400 kJ / 2000 kcal)",
                    left = 10f,
                    top = 390f,
                    right = 840f,
                    bottom = 412f,
                ),
            )

        val result = NutritionLabelParser.parse(lines)

        assertEquals(NutritionBasis.Per100g, result.basis)
        assertEquals(30.0, result.servingWeight)
        assertEquals(438.0, result.energyKcal)
        assertEquals(1840.0, result.energyKj)
        assertEquals(14.5, result.fats)
        assertEquals(2.1, result.saturatedFats)
        assertEquals(62.0, result.carbohydrates)
        assertEquals(18.4, result.sugars)
        assertEquals(6.8, result.dietaryFiber)
        assertEquals(11.2, result.proteins)
        assertEquals(0.65, result.salt)

        val serving = result.servingVariant
        assertTrue(serving != null)
        assertEquals(NutritionBasis.PerServing, serving.basis)
        assertEquals(30.0, serving.servingWeight)
        assertEquals(131.0, serving.energyKcal)
        assertEquals(552.0, serving.energyKj)
        assertEquals(4.4, serving.fats)
        assertEquals(0.6, serving.saturatedFats)
        assertEquals(18.6, serving.carbohydrates)
        assertEquals(5.5, serving.sugars)
        assertEquals(2.0, serving.dietaryFiber)
        assertEquals(3.4, serving.proteins)
        assertEquals(0.20, serving.salt)
    }

    @Test
    fun parsesGermanLiquidLabelWithTraceLessThanAndFortifiedVitamins() {
        val text =
            """
            Nährwerte je 100 ml
            Energie 192 kJ / 46 kcal
            Fett 1,5 g
            davon gesättigte Fettsäuren 0,2 g
            Kohlenhydrate 6,7 g
            davon Zucker < 0,5 g
            Ballaststoffe 0,8 g
            EiweiB 1,0 g
            Salz 0,10 g
            Calcium 120 mg (15% NRV)
            Vitamin D 0,75 µg (15%)
            Vitamin B12 0,38 µg (15%)
            Vitamin B2 0,21 mg
            """
                .trimIndent()

        val result = NutritionLabelParser.parsePlainText(text)

        assertEquals(NutritionBasis.Per100ml, result.basis)
        assertEquals(46.0, result.energyKcal)
        assertEquals(192.0, result.energyKj)
        assertEquals(1.5, result.fats)
        assertEquals(0.2, result.saturatedFats)
        assertEquals(6.7, result.carbohydrates)
        assertEquals(0.5, result.sugars)
        assertEquals(0.8, result.dietaryFiber)
        assertEquals(1.0, result.proteins)
        assertEquals(0.10, result.salt)
        assertEquals(120.0, result.calciumMg)
        assertEquals(0.75, result.vitaminDUg)
        assertEquals(0.38, result.vitaminB12Ug)
        assertEquals(0.21, result.vitaminB2Mg)
    }

    @Test
    fun derivesKcalFromKjWhenOnlyKjIsPresent() {
        val text =
            """
            pro 100 g
            Energie 837 kJ
            Fett 0,0 g
            Kohlenhydrate 45 g
            Eiweiß 5 g
            """
                .trimIndent()

        val result = NutritionLabelParser.parsePlainText(text)

        assertEquals(837.0, result.energyKj)
        assertEquals(200.0, result.energyKcal)
        assertEquals(0.0, result.fats)
        assertEquals(45.0, result.carbohydrates)
        assertEquals(5.0, result.proteins)
    }

    @Test
    fun parsesEnglishNutritionLabelAndServingBasis() {
        val text =
            """
            Nutrition Facts
            Serving size 40g
            Calories 190
            Total Fat 7g 9%
            Saturated Fat 1.5g 8%
            Trans Fat 0g
            Cholesterol 15mg 5%
            Sodium 210mg 9%
            Total Carbohydrate 24g 9%
            Dietary Fiber 3g 11%
            Total Sugars 8g
            Added Sugars 5g 10%
            Protein 9g
            Iron 1.8mg 10%
            """
                .trimIndent()

        val result = NutritionLabelParser.parsePlainText(text)

        assertEquals(NutritionBasis.PerServing, result.basis)
        assertEquals(40.0, result.servingWeight)
        assertEquals(190.0, result.energyKcal)
        assertEquals(7.0, result.fats)
        assertEquals(1.5, result.saturatedFats)
        assertEquals(0.0, result.transFats)
        assertEquals(15.0, result.cholesterolMg)
        assertEquals(210.0, result.sodiumMg)
        assertEquals(24.0, result.carbohydrates)
        assertEquals(3.0, result.dietaryFiber)
        assertEquals(8.0, result.sugars)
        assertEquals(5.0, result.addedSugars)
        assertEquals(9.0, result.proteins)
        assertEquals(1.8, result.ironMg)
        assertNull(result.salt)
        assertTrue(result.hasAnyNutritionValue)
    }

    @Test
    fun handlesCommonOcrTyposAndSwissTerms() {
        val text =
            """
            Nahrwerte pro 100g
            Brennwert 1 255 kJ / 300 kca1
            Fett 10,0 g
            davon gesattigte Fettsauren 2,5 g
            davon einfach ungesättigte Fettsäuren 5,0 g
            davon mehrfach ungesättigte Fettsäuren 2,5 g
            Kohlenhydrate 40 g
            davon Zucker O,5 g
            Nahrungsfasern 4,2 g
            Eiweiss 15 g
            Natrium 0,4 g
            """
                .trimIndent()

        val result = NutritionLabelParser.parsePlainText(text)

        assertEquals(300.0, result.energyKcal)
        assertEquals(1255.0, result.energyKj)
        assertEquals(10.0, result.fats)
        assertEquals(2.5, result.saturatedFats)
        assertEquals(5.0, result.monounsaturatedFats)
        assertEquals(2.5, result.polyunsaturatedFats)
        assertEquals(40.0, result.carbohydrates)
        assertEquals(0.5, result.sugars)
        assertEquals(4.2, result.dietaryFiber)
        assertEquals(15.0, result.proteins)
        assertEquals(400.0, result.sodiumMg)
    }

    @Test
    fun parsesUpsideDownMultilingualGermanCzechCroatianPolishLabel() {
        val text =
            """
            Salz /Sül / Sol/ Sál
            Eiweiß/ Bilkoviny /Bjelančevine /Biako
            109
            18 g
            Boliaststoffe /Viakning /Vlokna / Blonnik
            dovon Zucker /z toho cukry / od kojih šećeri /
            wtym cukry
            Kohlenhydrate /
            Socharidy /Ugjikohidrati / Węglowodany
            Wtym kwasy thuszcZOwe nasycone
            Od kojh zosićene mosne kiseline/
            dovon gesüttigte Fettsöuren / z toho nasycené
            mastně kyseliny /
            61g
            309
            39 g
            Fett / Tuky / Masti / TuszCZ
            Brennwert I
            Energetická hodnota
            /Energja / Wartość
            energetyczna
            Prosječne hronjive vrijednosti / Informacja-o
            wartości odżywczej
            Durchschnitliche Nahrwerte /
            Výživové
            üdaje /
            11g
            67g
            1340 KJ / 319 kcal
            Na /W 100
            """
                .trimIndent()

        val result = NutritionLabelParser.parsePlainText(text)

        assertEquals(NutritionBasis.Per100g, result.basis)
        assertEquals(319.0, result.energyKcal)
        assertEquals(1340.0, result.energyKj)
        assertTrue(result.matchedFieldCount >= 6)
        assertTrue(result.fats != null)
        assertTrue(result.saturatedFats != null)
        assertTrue(result.carbohydrates != null)
        assertTrue(result.sugars != null)
        assertTrue(result.dietaryFiber != null)
        assertTrue(result.proteins != null)
        assertTrue(result.salt != null)
    }

    @Test
    fun parsesMultilingualWrappedTableWithDeskewAngle() {
        fun upright(text: String, l: Float, t: Float, r: Float, b: Float): OcrTextLine {
            val left = -b
            val right = -t
            val top = l
            val bottom = r
            return OcrTextLine(
                text = text,
                left = left,
                top = top,
                right = right,
                bottom = bottom,
                angle = 90f,
            )
        }

        val lines =
            listOf(
                upright("Durchschnittliche Nährwerte", 20f, 10f, 300f, 32f),
                upright("pro 100 g", 380f, 10f, 480f, 32f),
                upright("Brennwert / Energetická hodnota", 20f, 50f, 300f, 72f),
                upright("Wartość energetyczna", 20f, 75f, 260f, 95f),
                upright("1340 kJ / 319 kcal", 380f, 65f, 520f, 87f),
                upright("Fett / Tuky / Masti", 20f, 115f, 260f, 137f),
                upright("11 g", 380f, 115f, 440f, 137f),
                upright("davon gesättigte Fettsäuren /", 20f, 155f, 300f, 175f),
                upright("W tym kwasy tłuszczowe nasycone", 20f, 178f, 300f, 198f),
                upright("3,0 g", 380f, 178f, 440f, 198f),
                upright("Kohlenhydrate / Sacharidy", 20f, 220f, 290f, 242f),
                upright("Węglowodany", 20f, 245f, 200f, 265f),
                upright("39 g", 380f, 232f, 440f, 254f),
                upright("davon Zucker / z toho cukry", 20f, 285f, 290f, 307f),
                upright("6,1 g", 380f, 285f, 440f, 307f),
                upright("Ballaststoffe / Błonnik", 20f, 325f, 270f, 347f),
                upright("6,7 g", 380f, 325f, 440f, 347f),
                upright("Eiweiß / Białko", 20f, 365f, 230f, 387f),
                upright("18 g", 380f, 365f, 440f, 387f),
                upright("Salz / Sól", 20f, 405f, 180f, 427f),
                upright("1,0 g", 380f, 405f, 440f, 427f),
            )

        val result = NutritionLabelParser.parse(lines)

        assertEquals(NutritionBasis.Per100g, result.basis)
        assertEquals(319.0, result.energyKcal)
        assertEquals(1340.0, result.energyKj)
        assertEquals(11.0, result.fats)
        assertEquals(3.0, result.saturatedFats)
        assertEquals(39.0, result.carbohydrates)
        assertEquals(6.1, result.sugars)
        assertEquals(6.7, result.dietaryFiber)
        assertEquals(18.0, result.proteins)
        assertEquals(1.0, result.salt)
    }

    @Test
    fun parsesDualColumnPizzaTableWithPer100gAndPerServingAndSkipsPercentages() {
        val lines =
            listOf(
                OcrTextLine("je / pour / na:", left = 10f, top = 10f, right = 140f, bottom = 30f),
                OcrTextLine("100 g", left = 370f, top = 10f, right = 450f, bottom = 30f),
                OcrTextLine("1 Portion /", left = 520f, top = 10f, right = 640f, bottom = 30f),
                OcrTextLine("%*", left = 690f, top = 10f, right = 740f, bottom = 30f),
                OcrTextLine("porci (340 g)", left = 515f, top = 32f, right = 650f, bottom = 52f),
                OcrTextLine("(340 g)", left = 685f, top = 32f, right = 755f, bottom = 52f),
                OcrTextLine(
                    "Energie / Énergie / Energetická hodnota",
                    left = 10f,
                    top = 65f,
                    right = 310f,
                    bottom = 85f,
                ),
                OcrTextLine("1212 kJ / 289 kcal", left = 325f, top = 65f, right = 475f, bottom = 85f),
                OcrTextLine("4121 kJ / 982 kcal", left = 490f, top = 65f, right = 655f, bottom = 85f),
                OcrTextLine("49%", left = 695f, top = 65f, right = 745f, bottom = 85f),
                OcrTextLine("Fett / Matières grasses / Tuky", left = 10f, top = 100f, right = 260f, bottom = 120f),
                OcrTextLine("12,0 g", left = 395f, top = 100f, right = 465f, bottom = 120f),
                OcrTextLine("40,8 g", left = 585f, top = 100f, right = 655f, bottom = 120f),
                OcrTextLine("58%", left = 695f, top = 100f, right = 745f, bottom = 120f),
                OcrTextLine("- davon gesättigte Fettsäuren / dont acides", left = 10f, top = 135f, right = 340f, bottom = 155f),
                OcrTextLine("gras saturés / z toho nasycené mastné kyseliny", left = 10f, top = 157f, right = 350f, bottom = 177f),
                OcrTextLine("5,4 g", left = 405f, top = 135f, right = 465f, bottom = 155f),
                OcrTextLine("18,4 g", left = 585f, top = 135f, right = 655f, bottom = 155f),
                OcrTextLine("92%", left = 695f, top = 135f, right = 745f, bottom = 155f),
                OcrTextLine("Kohlenhydrate / Glucides / Sacharidy", left = 10f, top = 190f, right = 300f, bottom = 210f),
                OcrTextLine("32,8 g", left = 395f, top = 190f, right = 465f, bottom = 210f),
                OcrTextLine("111,5 g", left = 575f, top = 190f, right = 655f, bottom = 210f),
                OcrTextLine("43%", left = 695f, top = 190f, right = 745f, bottom = 210f),
                OcrTextLine("- davon Zucker / dont sucres / z toho cukry", left = 10f, top = 225f, right = 330f, bottom = 245f),
                OcrTextLine("2,4 g", left = 405f, top = 225f, right = 465f, bottom = 245f),
                OcrTextLine("8,2 g", left = 595f, top = 225f, right = 655f, bottom = 245f),
                OcrTextLine("9%", left = 700f, top = 225f, right = 745f, bottom = 245f),
                OcrTextLine("Ballaststoffe / Fibres alimentaires / Vláknina", left = 10f, top = 260f, right = 340f, bottom = 280f),
                OcrTextLine("0,8 g", left = 405f, top = 260f, right = 465f, bottom = 280f),
                OcrTextLine("2,7 g", left = 595f, top = 260f, right = 655f, bottom = 280f),
                OcrTextLine("Eiweiß / Protéines / Bílkoviny", left = 10f, top = 295f, right = 260f, bottom = 315f),
                OcrTextLine("12,0 g", left = 395f, top = 295f, right = 465f, bottom = 315f),
                OcrTextLine("40,8 g", left = 585f, top = 295f, right = 655f, bottom = 315f),
                OcrTextLine("82%", left = 695f, top = 295f, right = 745f, bottom = 315f),
                OcrTextLine("Salz / Sel / Sůl", left = 10f, top = 330f, right = 180f, bottom = 350f),
                OcrTextLine("1,03 g", left = 395f, top = 330f, right = 465f, bottom = 350f),
                OcrTextLine("3,51 g", left = 585f, top = 330f, right = 655f, bottom = 350f),
                OcrTextLine("59%", left = 695f, top = 330f, right = 745f, bottom = 350f),
            )

        val result = NutritionLabelParser.parse(lines)

        assertEquals(NutritionBasis.Per100g, result.basis)
        assertEquals(340.0, result.servingWeight)
        assertEquals(289.0, result.energyKcal)
        assertEquals(1212.0, result.energyKj)
        assertEquals(12.0, result.fats)
        assertEquals(5.4, result.saturatedFats)
        assertEquals(32.8, result.carbohydrates)
        assertEquals(2.4, result.sugars)
        assertEquals(0.8, result.dietaryFiber)
        assertEquals(12.0, result.proteins)
        assertEquals(1.03, result.salt)

        val serving = result.servingVariant
        assertTrue(serving != null)
        assertEquals(NutritionBasis.PerServing, serving.basis)
        assertEquals(340.0, serving.servingWeight)
        assertEquals(982.0, serving.energyKcal)
        assertEquals(4121.0, serving.energyKj)
        assertEquals(40.8, serving.fats)
        assertEquals(18.4, serving.saturatedFats)
        assertEquals(111.5, serving.carbohydrates)
        assertEquals(8.2, serving.sugars)
        assertEquals(2.7, serving.dietaryFiber)
        assertEquals(40.8, serving.proteins)
        assertEquals(3.51, serving.salt)
    }

    @Test
    fun parsesPackageWeightFromMultiPortionsAndGermanNetWeightLabels() {
        val pizzaFooter =
            """
            Nährwerte pro 100 g
            Energie 1212 kJ / 289 kcal
            Fett 12,0 g
            Kohlenhydrate 32,8 g
            Eiweiß 12,0 g
            Packung enthält 2 Portionen à 340 g
            """
                .trimIndent()

        val pizzaResult = NutritionLabelParser.parsePlainText(pizzaFooter)
        assertEquals(340.0, pizzaResult.servingWeight)
        assertEquals(680.0, pizzaResult.packageWeight)

        val chipsLabel =
            """
            Nährwerte pro 100 g pro Portion (30 g)
            Energie 2200 kJ / 527 kcal 660 kJ / 158 kcal
            Fett 32 g 9,6 g
            Kohlenhydrate 52 g 15,6 g
            Eiweiß 6,0 g 1,8 g
            Diese Packung enthält ca. 5 Portionen
            """
                .trimIndent()

        val chipsResult = NutritionLabelParser.parsePlainText(chipsLabel)
        assertEquals(30.0, chipsResult.servingWeight)
        assertEquals(150.0, chipsResult.packageWeight)

        val smallPacket =
            """
            Nettofüllmenge: 80 g
            Nährwerte pro 100 g
            Energie 502 kJ / 120 kcal
            Fett 4,5 g
            Kohlenhydrate 18 g
            Eiweiß 2,0 g
            """
                .trimIndent()

        val smallResult = NutritionLabelParser.parsePlainText(smallPacket)
        assertEquals(80.0, smallResult.packageWeight)
        assertEquals(120.0, smallResult.energyKcal)
    }
}
