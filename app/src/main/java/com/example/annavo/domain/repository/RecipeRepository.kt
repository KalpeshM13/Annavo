package com.example.annavo.domain.repository

import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeTag
import com.example.annavo.domain.usecase.GenerationRequest
import kotlinx.coroutines.flow.Flow

interface RecipeRepository {
    suspend fun getRecipe(id: String): Result<Recipe>
    suspend fun getRecipes(limit: Int, offset: Int): Result<List<Recipe>>
    suspend fun getRecipesByTags(tags: Set<RecipeTag>, limit: Int): Result<List<Recipe>>
    suspend fun getSavedRecipes(userId: String): Result<List<Recipe>>
    suspend fun getGeneratedRecipes(userId: String, limit: Int): Result<List<Recipe>>
    suspend fun getDailyRecipes(): Result<List<Recipe>>
    suspend fun saveRecipe(recipe: Recipe, userId: String): Result<Recipe>
    suspend fun deleteRecipe(recipeId: String, userId: String): Result<Unit>
    suspend fun isRecipeSaved(recipeId: String, userId: String): Result<Boolean>
    suspend fun saveGenerationSession(userId: String, request: GenerationRequest): Result<Unit>
    suspend fun getGuestGenerationsCount(userId: String): Result<Int>
    suspend fun incrementGuestGenerationCount(userId: String): Result<Int>
    suspend fun flagRecipe(userId: String, recipeId: String, reason: String): Result<Unit>
    suspend fun cacheRecipes(recipes: List<Recipe>)
    fun observeSavedRecipes(userId: String): Flow<Result<List<Recipe>>>
    fun observeGeneratedRecipes(userId: String): Flow<Result<List<Recipe>>>
}