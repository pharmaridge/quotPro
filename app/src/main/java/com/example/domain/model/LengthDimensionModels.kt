// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.domain.model

import java.util.UUID
import kotlin.math.abs

/**
 * Simple multi-dimension measurement row for Auto Calculate.
 * Supports mixed units (mm, cm, m, ft, in), optional width for area/perimeter, and piece count.
 */
data class LengthDimensionEntry(
    val id: String = UUID.randomUUID().toString(),
    val label: String = "Section 1",
    val length: Double = 6.0,
    val unit: DimensionUnit = DimensionUnit.M,
    val quantity: Int = 1,
    val width: Double = 0.0,
    val widthUnit: DimensionUnit = DimensionUnit.M
) {
    val safeQty: Int get() = quantity.coerceAtLeast(1)
    val singleLengthMeters: Double get() = unit.toMeters(length.coerceAtLeast(0.0))
    val totalLengthMeters: Double get() = singleLengthMeters * safeQty
    val totalLengthFeet: Double get() = DimensionUnit.FT.fromMeters(totalLengthMeters)
    val singleWidthMeters: Double get() = widthUnit.toMeters(width.coerceAtLeast(0.0))
    val totalAreaSqMeters: Double
        get() = if (singleWidthMeters > 0.0) {
            singleLengthMeters * singleWidthMeters * safeQty
        } else {
            0.0
        }
}

data class LengthDimensionSummary(
    val rowCount: Int,
    val totalPieces: Int,
    val totalLengthMeters: Double,
    val totalLengthFeet: Double,
    val totalAreaSqMeters: Double,
    val breakdownText: String
)

fun computeLengthDimensionSummary(entries: List<LengthDimensionEntry>): LengthDimensionSummary {
    if (entries.isEmpty()) {
        return LengthDimensionSummary(
            rowCount = 0,
            totalPieces = 0,
            totalLengthMeters = 0.0,
            totalLengthFeet = 0.0,
            totalAreaSqMeters = 0.0,
            breakdownText = "No dimensions added yet"
        )
    }
    val valid = entries.filter { it.length > 0.0 }
    val totalPieces = valid.sumOf { it.safeQty }
    val totalMeters = valid.sumOf { it.totalLengthMeters }
    val totalFeet = DimensionUnit.FT.fromMeters(totalMeters)
    val totalArea = valid.sumOf { it.totalAreaSqMeters }
    val breakdown = valid.joinToString(" + ") { e ->
        val rawLen = formatCompactDim(e.length)
        val unitLbl = e.unit.shortLabel
        if (e.safeQty > 1) "${e.safeQty}×$rawLen$unitLbl" else "$rawLen$unitLbl"
    }.ifBlank { "No valid lengths" }
    return LengthDimensionSummary(
        rowCount = valid.size,
        totalPieces = totalPieces,
        totalLengthMeters = totalMeters,
        totalLengthFeet = totalFeet,
        totalAreaSqMeters = totalArea,
        breakdownText = breakdown
    )
}

private fun formatCompactDim(value: Double): String {
    return if (abs(value - value.toLong().toDouble()) < 0.001) {
        value.toLong().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
