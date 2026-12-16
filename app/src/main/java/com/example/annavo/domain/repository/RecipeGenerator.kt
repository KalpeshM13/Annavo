package com.example.annavo.domain.repository

import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.RepairHint

interface RecipeGenerator {
    suspend fun generate(request: GenerationRequest, feedback: RepairHint?): Result<List<Recipe>>
    suspend fun generateVariations(baseRecipe: Recipe, count: Int): Result<List<Recipe>>
    suspend fun generateFromIngredients(ingredients: List<String>, request: GenerationRequest): Result<List<Recipe>>
}