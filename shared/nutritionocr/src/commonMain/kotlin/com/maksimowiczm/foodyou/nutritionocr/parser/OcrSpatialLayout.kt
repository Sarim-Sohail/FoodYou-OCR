package com.maksimowiczm.foodyou.nutritionocr.parser

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class OcrTextLine(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val angle: Float = 0f,
) {
    val centerX: Float
        get() = (left + right) / 2f

    val centerY: Float
        get() = (top + bottom) / 2f

    val height: Float
        get() = (bottom - top).coerceAtLeast(1f)

    val width: Float
        get() = (right - left).coerceAtLeast(1f)
}

internal data class SpatialRow(
    val segments: List<OcrTextLine>,
) {
    val text: String
        get() = segments.joinToString(" ") { it.text.trim() }.trim()

    val left: Float
        get() = segments.minOfOrNull { it.left } ?: 0f

    val right: Float
        get() = segments.maxOfOrNull { it.right } ?: 0f

    val top: Float
        get() = segments.minOfOrNull { it.top } ?: 0f

    val bottom: Float
        get() = segments.maxOfOrNull { it.bottom } ?: 0f

    val centerY: Float
        get() = (top + bottom) / 2f

    val avgHeight: Float
        get() = segments.map { it.height }.average().toFloat().coerceAtLeast(1f)
}

internal object OcrSpatialLayout {

    fun reconstructRows(lines: List<OcrTextLine>): List<SpatialRow> {
        val nonBlank = lines.filter { it.text.isNotBlank() }
        if (nonBlank.isEmpty()) return emptyList()

        val deskewed = normalizeOrientation(nonBlank)

        val sortedByY = deskewed.sortedWith(compareBy<OcrTextLine> { it.centerY }.thenBy { it.left })

        val mutableRows = mutableListOf<MutableList<OcrTextLine>>()

        for (line in sortedByY) {
            val matchingRow =
                mutableRows.minByOrNull { row ->
                    val rowCenterY = row.map { it.centerY }.average().toFloat()
                    abs(line.centerY - rowCenterY)
                }

            if (matchingRow != null && belongsToRow(line, matchingRow)) {
                matchingRow.add(line)
            } else {
                mutableRows.add(mutableListOf(line))
            }
        }

        val rawRows =
            mutableRows
                .map { segments -> SpatialRow(segments.sortedBy { it.left }) }
                .sortedBy { it.centerY }

        return mergeWrappedRows(rawRows)
    }

    internal fun normalizeOrientation(lines: List<OcrTextLine>): List<OcrTextLine> {
        val angled = lines.filter { abs(it.angle) > 0.5f }
        var oriented =
            if (angled.isNotEmpty()) {
                val sumSin = angled.sumOf { sin(it.angle.toDouble() * PI / 180.0) }
                val sumCos = angled.sumOf { cos(it.angle.toDouble() * PI / 180.0) }
                val meanAngleDeg = (atan2(sumSin, sumCos) * 180.0 / PI).toFloat()
                if (abs(meanAngleDeg) > 1.5f) {
                    rotateLines(lines, -meanAngleDeg)
                } else {
                    lines
                }
            } else {
                lines
            }

        if (appearsUpsideDown(oriented)) {
            oriented = rotateLines(oriented, 180f)
        }

        val minLeft = oriented.minOf { it.left }
        val minTop = oriented.minOf { it.top }
        return if (minLeft < 0f || minTop < 0f) {
            val dx = if (minLeft < 0f) -minLeft else 0f
            val dy = if (minTop < 0f) -minTop else 0f
            oriented.map {
                it.copy(
                    left = it.left + dx,
                    top = it.top + dy,
                    right = it.right + dx,
                    bottom = it.bottom + dy,
                    angle = 0f,
                )
            }
        } else {
            oriented.map { it.copy(angle = 0f) }
        }
    }

    private fun rotateLines(lines: List<OcrTextLine>, degrees: Float): List<OcrTextLine> {
        val rad = degrees.toDouble() * PI / 180.0
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()

        return lines.map { line ->
            val corners =
                listOf(
                    line.left to line.top,
                    line.right to line.top,
                    line.right to line.bottom,
                    line.left to line.bottom,
                )
            val rotated =
                corners.map { (x, y) ->
                    val rx = x * cosA - y * sinA
                    val ry = x * sinA + y * cosA
                    rx to ry
                }
            val newLeft = rotated.minOf { it.first }
            val newRight = rotated.maxOf { it.first }
            val newTop = rotated.minOf { it.second }
            val newBottom = rotated.maxOf { it.second }

            line.copy(
                left = newLeft,
                right = newRight,
                top = newTop,
                bottom = newBottom,
            )
        }
    }

    private fun appearsUpsideDown(lines: List<OcrTextLine>): Boolean {
        val topAnchorY =
            lines
                .filter { line ->
                    val s = line.text.lowercase()
                    s.contains("nährwert") ||
                        s.contains("nahrwert") ||
                        s.contains("brennwert") ||
                        s.contains("nutrition facts") ||
                        s.contains("energie") ||
                        s.contains("kcal")
                }
                .map { it.centerY }

        val bottomAnchorY =
            lines
                .filter { line ->
                    val s = line.text.lowercase()
                    s.contains("salz") ||
                        s.contains("eiweiß") ||
                        s.contains("eiweiss") ||
                        s.contains("ballaststoff") ||
                        s.contains("boliaststoff") ||
                        s.contains("protein") ||
                        Regex("""\bsalt\b""").containsMatchIn(s)
                }
                .map { it.centerY }

        if (topAnchorY.isEmpty() || bottomAnchorY.isEmpty()) return false
        return topAnchorY.average() > bottomAnchorY.average()
    }

    private fun belongsToRow(line: OcrTextLine, row: List<OcrTextLine>): Boolean {
        val rowTop = row.map { it.top }.average().toFloat()
        val rowBottom = row.map { it.bottom }.average().toFloat()
        val rowCenterY = (rowTop + rowBottom) / 2f
        val rowHeight = (rowBottom - rowTop).coerceAtLeast(1f)

        val overlap = min(line.bottom, rowBottom) - max(line.top, rowTop)
        val minHeight = min(line.height, rowHeight)
        if (overlap >= minHeight * 0.35f) {
            return true
        }

        val maxHeight = max(line.height, rowHeight)
        return abs(line.centerY - rowCenterY) <= maxHeight * 0.55f
    }

    private fun mergeWrappedRows(rows: List<SpatialRow>): List<SpatialRow> {
        if (rows.size <= 1) return rows

        val result = mutableListOf<SpatialRow>()
        var i = 0
        while (i < rows.size) {
            val current = rows[i]
            val next = rows.getOrNull(i + 1)

            if (next != null) {
                val verticalGap = next.top - current.bottom
                val maxGap = max(current.avgHeight, next.avgHeight) * 1.5f

                if (verticalGap <= maxGap) {
                    if (isLabelPrefixRow(current.text) && !containsNumber(current.text)) {
                        result.add(SpatialRow(current.segments + next.segments))
                        i += 2
                        continue
                    }

                    if (isEnergyRow(current.text) && isPureEnergyValueRow(next.text)) {
                        result.add(SpatialRow(current.segments + next.segments))
                        i += 2
                        continue
                    }
                }
            }

            result.add(current)
            i++
        }

        return result
    }

    private fun isLabelPrefixRow(text: String): Boolean {
        val lower = text.lowercase().trim()
        return lower == "davon" ||
            lower == "davon:" ||
            lower == "dovon" ||
            lower.startsWith("davon ges") ||
            lower.startsWith("dovon ges") ||
            lower.startsWith("davon einfach") ||
            lower.startsWith("davon mehrfach") ||
            lower.startsWith("davon unges") ||
            lower == "einfach" ||
            lower == "mehrfach" ||
            lower == "gesättigte" ||
            lower == "gesattigte" ||
            lower == "gesüttigte" ||
            lower == "of which" ||
            lower == "thereof" ||
            lower == "saturated" ||
            lower == "monounsaturated" ||
            lower == "polyunsaturated"
    }

    private fun isEnergyRow(text: String): Boolean {
        val lower = text.lowercase()
        return lower.contains("energie") ||
            lower.contains("brennwert") ||
            lower.contains("energy") ||
            lower.contains("kalorien") ||
            lower.contains("calories")
    }

    private fun isPureEnergyValueRow(text: String): Boolean {
        val lower = text.lowercase()
        val hasEnergyUnit =
            lower.contains("kcal") ||
                lower.contains("kca1") ||
                lower.contains("keal") ||
                lower.contains("kj")
        if (!hasEnergyUnit) return false
        val hasOtherNutrient =
            lower.contains("fett") ||
                lower.contains("fat") ||
                lower.contains("kohlenhydr") ||
                lower.contains("carb") ||
                lower.contains("eiwei") ||
                lower.contains("protein") ||
                lower.contains("salz") ||
                lower.contains("salt") ||
                lower.contains("zucker") ||
                lower.contains("sugar")
        return !hasOtherNutrient
    }

    private fun containsNumber(text: String): Boolean = text.any { it.isDigit() }
}
