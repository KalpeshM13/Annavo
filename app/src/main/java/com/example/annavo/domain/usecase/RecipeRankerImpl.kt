package com.example.annavo.domain.usecase

import com.example.annavo.core.utils.roundToDecimals
import com.example.annavo.domain.model.Difficulty
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeTag
import javax.inject.Inject
import kotlin.math.abs

class RecipeRankerImpl @Inject constructor() : RecipeRanker {

    override fun rank(recipes: List<RankedRecipe>, request: GenerationRequest): List<RankedRecipe> {
        return recipes
            .map { calculateScore(it, request) }
            .sortedByDescending { it.score }
    }

    private fun calculateScore(ranked: RankedRecipe, request: GenerationRequest): RankedRecipe {
        val recipe = ranked.recipe
        var score = 0.0
        val reasons = mutableListOf<String>()

        // Nutrition fit (40% weight)
        val nutritionFit = calculateNutritionFit(recipe.nutrition, request.nutritionGoals)
        score += nutritionFit * 0.4
        if (nutritionFit > 0.8) reasons.add("Excellent nutrition match")

        // Tag matching (25% weight)
        val tagMatch = calculateTagMatch(recipe.tags, request.dietaryTags)
        score += tagMatch * 0.25
        if (tagMatch > 0.8) reasons.add("Matches dietary preferences")

        // Time constraints (15% weight)
        val timeFit = calculateTimeFit(recipe, request)
        score += timeFit * 0.15
        if (timeFit > 0.8) reasons.add("Fits time constraints")

        // Ingredient availability (10% weight)
        val ingredientFit = calculateIngredientFit(recipe, request.availableIngredients)
        score += ingredientFit * 0.1
        if (ingredientFit > 0.8) reasons.add("Uses available ingredients")

        // Skill level (10% weight)
        val skillFit = calculateSkillFit(recipe, request)
        score += skillFit * 0.1

        return ranked.copy(
            score = score,
            matchReasons = reasons
        )
    }

    private fun calculateNutritionFit(nutrition: NutritionInfo, goals: NutritionGoals): Double {
        var score = 1.0
        if (goals.dailyCalories > 0) {
            val calRatio = nutrition.calories.toDouble() / (goals.dailyCalories * 0.33)
            score *= 1.0 - abs(calRatio - 1.0).coerceAtMost(0.5) * 2
        }
        val proteinRatio = nutrition.proteinGrams / goals.proteinGrams
        score *= 1.0 - abs(proteinRatio - 1.0).coerceAtMost(0.5) * 2
        return score.coerceIn(0.0, 1.0)
    }

    private fun calculateTagMatch(recipeTags: List<RecipeTag>, preferredTags: Set<RecipeTag>): Double {
        if (preferredTags.isEmpty()) return 1.0
        val matches = preferredTags.count { it in recipeTags }
        return (matches.toDouble() / preferredTags.size).coerceIn(0.0, 1.0)
    }

    private fun calculateTimeFit(recipe: Recipe, request: GenerationRequest): Double {
        var score = 1.0
        if (request.maxPrepTimeMinutes != null) {
            val ratio = recipe.prepTimeMinutes.toDouble() / request.maxPrepTimeMinutes!!
            if (ratio > 1.0) score *= 1.0 / ratio
        }
        if (request.maxCookTimeMinutes != null) {
            val ratio = recipe.cookTimeMinutes.toDouble() / request.maxCookTimeMinutes!!
            if (ratio > 1.0) score *= 1.0 / ratio
        }
        return score.coerceIn(0.0, 1.0)
    }

    private fun calculateIngredientFit(recipe: Recipe, available: List<KitchenItem>): Double {
        if (available.isEmpty()) return 0.5
        val availableNames = available.map { it.name.lowercase() }.toSet()
        val recipeIngredients = recipe.ingredients.filterNot { it.isOptional }.map { it.name.lowercase() }
        if (recipeIngredients.isEmpty()) return 1.0
        val matches = recipeIngredients.count { ing -> availableNames.any { it.contains(ing) || ing.contains(it) } }
        return (matches.toDouble() / recipeIngredients.size).coerceIn(0.0, 1.0)
    }

    private fun calculateSkillFit(recipe: Recipe, request: GenerationRequest): Double {
        // Simplified - would use user profile in real implementation
        return when (recipe.difficulty) {
            Difficulty.Easy -> 1.0
            Difficulty.Medium -> 0.8
            Difficulty.Hard -> 0.6
        }
    }
}