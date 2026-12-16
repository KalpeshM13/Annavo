package com.example.annavo.data.repository

import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.repository.RecipeGenerator
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.RepairHint
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocalRecipeGenerator @Inject constructor() : RecipeGenerator {
    override suspend fun generate(request: GenerationRequest, feedback: RepairHint?): Result<List<Recipe>> =
        success(emptyList())

    override suspend fun generateVariations(baseRecipe: Recipe, count: Int): Result<List<Recipe>> =
        success(emptyList())

    override suspend fun generateFromIngredients(ingredients: List<String>, request: GenerationRequest): Result<List<Recipe>> =
        success(emptyList())
}
