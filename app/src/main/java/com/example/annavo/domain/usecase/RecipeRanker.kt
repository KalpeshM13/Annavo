package com.example.annavo.domain.usecase

interface RecipeRanker {
    fun rank(recipes: List<RankedRecipe>, request: GenerationRequest): List<RankedRecipe>
}