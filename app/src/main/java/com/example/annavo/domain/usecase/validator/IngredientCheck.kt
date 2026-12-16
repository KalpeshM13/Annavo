package com.example.annavo.domain.usecase.validator

import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.RecipeValidator
import com.example.annavo.domain.usecase.ValidationResult
import javax.inject.Inject

class IngredientCheck @Inject constructor() : RecipeValidator {
    override val name = "IngredientCheck"

    override fun check(recipe: Recipe, request: GenerationRequest): ValidationResult {
        val violations = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val availableNames = request.availableIngredients.map { it.name.lowercase() }
        val stapleNames = request.availableStaples.map { it.lowercase() }
        var extraCount = 0

        for (ingredient in recipe.ingredients) {
            if (ingredient.isOptional) continue

            val ingName = ingredient.name.lowercase()
            val hasAvailable = availableNames.any { it.contains(ingName) || ingName.contains(it) }
            val hasStaple = stapleNames.any { it.contains(ingName) || ingName.contains(it) } || isCommonPantryItem(ingName)

            if (!hasAvailable && !hasStaple) {
                extraCount++
                warnings.add("Extra ingredient needed: ${ingredient.name}")
            }

            for (disliked in request.excludeDisliked) {
                if (ingName.contains(disliked.lowercase())) {
                    violations.add("Contains disliked ingredient: ${ingredient.name}")
                }
            }
        }

        if (availableNames.isNotEmpty() && extraCount > request.maxExtraIngredients) {
            violations.add("Requires $extraCount extra ingredients (limit: ${request.maxExtraIngredients})")
        }

        return ValidationResult(violations.isEmpty(), violations, warnings)
    }

    private fun isCommonPantryItem(name: String): Boolean {
        val pantryItems = setOf(
            "salt", "pepper", "black pepper", "olive oil", "vegetable oil", "canola oil",
            "cooking oil", "water", "garlic", "onion", "yellow onion", "white onion", "red onion",
            "flour", "all-purpose flour", "wheat flour", "atta", "sugar", "turmeric", "cumin"
        )
        return pantryItems.any { name.contains(it) }
    }
}
