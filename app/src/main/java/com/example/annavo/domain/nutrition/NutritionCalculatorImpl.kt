package com.example.annavo.domain.nutrition

import com.example.annavo.core.utils.roundToDecimals
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.Unit
import javax.inject.Inject
import kotlin.math.roundToInt

class NutritionCalculatorImpl @Inject constructor(
    private val database: FoodCompositionDatabase
) : NutritionCalculator {

    override fun compute(recipe: Recipe): Recipe {
        var allMapped = recipe.ingredients.isNotEmpty()
        val totalNutrition = recipe.ingredients
            .mapNotNull { ingredient ->
                val food = database.lookup(ingredient.name)
                if (food == null && !ingredient.isOptional) {
                    allMapped = false
                }
                food?.nutritionPer100g?.scale(ingredient.amount / 100.0 * unitToGrams(ingredient.unit))
            }
            .fold(NutritionInfo(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0)) { acc, n -> acc + n }

        val perServing = totalNutrition.perServing(recipe.servings.coerceAtLeast(1))
        return recipe.copy(nutrition = perServing, nutritionVerified = allMapped)
    }

    private fun unitToGrams(unit: Unit): Double = when (unit) {
        Unit.GRAM -> 1.0
        Unit.KILOGRAM -> 1000.0
        Unit.MILLILITER -> 1.0
        Unit.LITER -> 1000.0
        Unit.TEASPOON -> 5.0
        Unit.TABLESPOON -> 15.0
        Unit.CUP -> 240.0
        Unit.PIECE -> 100.0
        Unit.PINCH -> 0.5
        Unit.DASH -> 1.0
        Unit.TO_TASTE -> 0.0
    }
}

private fun NutritionInfo.scale(factor: Double): NutritionInfo = NutritionInfo(
    calories = (calories * factor).roundToInt(),
    proteinGrams = (proteinGrams * factor).roundToDecimals(1),
    carbsGrams = (carbsGrams * factor).roundToDecimals(1),
    fatGrams = (fatGrams * factor).roundToDecimals(1),
    fiberGrams = (fiberGrams * factor).roundToDecimals(1),
    sugarGrams = (sugarGrams * factor).roundToDecimals(1),
    sodiumMg = (sodiumMg * factor).roundToInt()
)
