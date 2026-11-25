package com.mijo.recipebox.domain.shopping

import com.mijo.recipebox.data.local.entity.MeasureUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/** Scaling, unit normalization and human-friendly formatting of quantities. */
object Quantities {

    fun scaleFactor(baseServings: Int, targetServings: Int): Double =
        if (baseServings <= 0 || targetServings <= 0) 1.0 else targetServings.toDouble() / baseServings

    fun scale(quantity: Double, baseServings: Int, targetServings: Int): Double =
        quantity * scaleFactor(baseServings, targetServings)

    /** kg -> g and l -> ml so that quantities of the same ingredient can be added up. */
    fun normalize(quantity: Double, unit: MeasureUnit): Pair<Double, MeasureUnit> = when (unit) {
        MeasureUnit.KILOGRAM -> quantity * 1000 to MeasureUnit.GRAM
        MeasureUnit.LITER -> quantity * 1000 to MeasureUnit.MILLILITER
        else -> quantity to unit
    }

    /** 200.0 GRAM -> "200 g", 1500 GRAM -> "1.5 kg", 0.5 PIECE -> "½ pc", 2 PIECE -> "2 pcs". */
    fun format(quantity: Double, unit: MeasureUnit): String {
        var value = quantity
        var displayUnit = unit
        if (displayUnit == MeasureUnit.GRAM && value >= 1000) {
            value /= 1000; displayUnit = MeasureUnit.KILOGRAM
        }
        if (displayUnit == MeasureUnit.MILLILITER && value >= 1000) {
            value /= 1000; displayUnit = MeasureUnit.LITER
        }
        val label = if (value > 1.0 + 1e-6) displayUnit.plural else displayUnit.short
        return "${formatNumber(value, displayUnit)} $label"
    }

    fun formatNumber(value: Double, unit: MeasureUnit): String {
        if (unit == MeasureUnit.GRAM || unit == MeasureUnit.MILLILITER) {
            return if (value < 10) decimal(value) else value.roundToInt().toString()
        }
        if (unit == MeasureUnit.KILOGRAM || unit == MeasureUnit.LITER) return decimal(value)

        val whole = floor(value).toInt()
        val fraction = value - whole
        val symbol = when {
            fraction < 0.06 -> ""
            abs(fraction - 0.25) < 0.06 -> "¼"
            abs(fraction - 0.33) < 0.05 -> "⅓"
            abs(fraction - 0.5) < 0.06 -> "½"
            abs(fraction - 0.67) < 0.05 -> "⅔"
            abs(fraction - 0.75) < 0.06 -> "¾"
            fraction > 0.94 -> return (whole + 1).toString()
            else -> return decimal(value)
        }
        return when {
            whole == 0 && symbol.isEmpty() -> "0"
            whole == 0 -> symbol
            else -> "$whole$symbol"
        }
    }

    /** Parses what a user types: "2", "1.5", "0,5", "1/2", "1 1/2", "½". Returns null if invalid. */
    fun parse(input: String): Double? {
        val text = input.trim()
            .replace(',', '.')
            .replace("½", " 1/2").replace("¼", " 1/4").replace("¾", " 3/4")
            .replace("⅓", " 1/3").replace("⅔", " 2/3")
            .trim()
        if (text.isEmpty()) return null
        var total = 0.0
        for (part in text.split(Regex("\\s+"))) {
            total += if ("/" in part) {
                val (num, den) = part.split("/", limit = 2)
                val n = num.toDoubleOrNull() ?: return null
                val d = den.toDoubleOrNull() ?: return null
                if (d == 0.0) return null
                n / d
            } else {
                part.toDoubleOrNull() ?: return null
            }
        }
        return total.takeIf { it > 0 }
    }

    private fun decimal(value: Double): String =
        String.format(Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
}
