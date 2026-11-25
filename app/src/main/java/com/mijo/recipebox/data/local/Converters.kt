package com.mijo.recipebox.data.local

import androidx.room.TypeConverter
import com.mijo.recipebox.data.local.entity.Aisle
import com.mijo.recipebox.data.local.entity.MeasureUnit
import com.mijo.recipebox.data.local.entity.RecipeCategory

/** Teaches Room how to store types that SQLite does not know. */
class Converters {

    @TypeConverter
    fun stepsToString(steps: List<String>): String = steps.joinToString(STEP_SEPARATOR)

    @TypeConverter
    fun stringToSteps(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split(STEP_SEPARATOR)

    @TypeConverter
    fun unitToString(unit: MeasureUnit): String = unit.name

    @TypeConverter
    fun stringToUnit(value: String): MeasureUnit =
        MeasureUnit.entries.firstOrNull { it.name == value } ?: MeasureUnit.PIECE

    @TypeConverter
    fun categoryToString(category: RecipeCategory): String = category.name

    @TypeConverter
    fun stringToCategory(value: String): RecipeCategory =
        RecipeCategory.entries.firstOrNull { it.name == value } ?: RecipeCategory.MAIN

    @TypeConverter
    fun aisleToString(aisle: Aisle): String = aisle.name

    @TypeConverter
    fun stringToAisle(value: String): Aisle =
        Aisle.entries.firstOrNull { it.name == value } ?: Aisle.OTHER

    companion object {
        /** ASCII "unit separator": never typed by a user, safe to split steps on. */
        const val STEP_SEPARATOR = "\u001F"
    }
}
