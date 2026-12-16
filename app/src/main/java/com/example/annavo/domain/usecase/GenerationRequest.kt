package com.example.annavo.domain.usecase

import com.example.annavo.core.utils.roundToDecimals
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.Equipment
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeTag
import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.roundToInt

@Serializable
data class GenerationRequest(
    val userId: String,
    val craving: String = "",
    val mealType: MealType = MealType.ANY,
    val cuisinePreferences: Set<String> = emptySet(),
    val dietType: DietType? = null,
    val dietaryTags: Set<RecipeTag> = emptySet(),
    val availableIngredients: List<KitchenItem> = emptyList(),
    val availableStaples: List<String> = emptyList(),
    val maxExtraIngredients: Int = 2,
    val maxPrepTimeMinutes: Int? = null,
    val maxCookTimeMinutes: Int? = null,
    val servings: Int = 2,
    val nutritionGoals: NutritionGoals = NutritionGoals.default(),
    val excludeAllergens: Set<String> = emptySet(),
    val excludeDisliked: Set<String> = emptySet(),
    val requireEquipment: Set<Equipment> = emptySet(),
    val forbiddenEquipment: Set<Equipment> = emptySet(),
    val inspirationRecipe: Recipe? = null,
    val variationCount: Int = 3
)

@Serializable
enum class MealType {
    BREAKFAST, LUNCH, DINNER, SNACK, DESSERT, APPETIZER, ANY
}

@Serializable
data class RepairHint(
    val missingNutrients: Map<String, Double> = emptyMap(),
    val excessNutrients: Map<String, Double> = emptyMap(),
    val missingTags: Set<RecipeTag> = emptySet(),
    val forbiddenTags: Set<RecipeTag> = emptySet(),
    val equipmentIssues: List<String> = emptyList(),
    val ingredientIssues: List<String> = emptyList(),
    val generalFeedback: String = ""
) {
    companion object {
        fun from(recipes: List<RankedRecipe>, goals: NutritionGoals): RepairHint {
            val avgNutrition = recipes.map { it.recipe.nutrition }.averageNutrition()
            return RepairHint(
                missingNutrients = calculateDeficits(avgNutrition, goals),
                excessNutrients = calculateExcess(avgNutrition, goals),
                generalFeedback = buildFeedback(avgNutrition, goals)
            )
        }

        private fun calculateDeficits(avg: NutritionInfo, goals: NutritionGoals): Map<String, Double> = mapOf(
            "protein" to max(0.0, goals.proteinGrams - avg.proteinGrams),
            "fiber" to max(0.0, goals.fiberGrams - avg.fiberGrams),
            "calories" to max(0.0, goals.dailyCalories * 0.3 - avg.calories)
        ).filter { it.value > 0 }

        private fun calculateExcess(avg: NutritionInfo, goals: NutritionGoals): Map<String, Double> = mapOf(
            "sugar" to max(0.0, avg.sugarGrams - goals.sugarGramsMax),
            "sodium" to max(0.0, avg.sodiumMg.toDouble() - goals.sodiumMgMax),
            "fat" to max(0.0, avg.fatGrams - goals.fatGrams * 1.2),
            "carbs" to max(0.0, avg.carbsGrams - goals.carbsGrams * 1.2)
        ).filter { it.value > 0 }

        private fun buildFeedback(avg: NutritionInfo, goals: NutritionGoals): String {
            val parts = mutableListOf<String>()
            if (avg.proteinGrams < goals.proteinGrams * 0.8) parts.add("${(goals.proteinGrams - avg.proteinGrams).roundToDecimals(1)}g short on protein")
            if (avg.fiberGrams < goals.fiberGrams * 0.8) parts.add("${(goals.fiberGrams - avg.fiberGrams).roundToDecimals(1)}g short on fiber")
            if (avg.sugarGrams > goals.sugarGramsMax) parts.add("${(avg.sugarGrams - goals.sugarGramsMax).roundToDecimals(1)}g over sugar limit")
            if (avg.sodiumMg > goals.sodiumMgMax) parts.add("${avg.sodiumMg - goals.sodiumMgMax}mg over sodium limit")
            return parts.joinToString("; ")
        }
    }
}

@Serializable
data class RankedRecipe(
    val recipe: Recipe,
    val score: Double,
    val fitScore: Double,
    val noveltyScore: Double,
    val matchReasons: List<String>
)

private fun List<NutritionInfo>.averageNutrition(): NutritionInfo {
    if (isEmpty()) return NutritionInfo(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0)
    val sum = fold(NutritionInfo(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0)) { acc, n -> acc + n }
    return sum.perServing(size)
}