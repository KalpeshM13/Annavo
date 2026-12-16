package com.example.annavo.domain.usecase.recipe

import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.repository.RecipeRepository
import javax.inject.Inject

class SearchRecipesUseCase @Inject constructor(
    private val repository: RecipeRepository
) {
    suspend fun execute(query: String, limit: Int): Result<List<Recipe>> {
        // Search is implemented locally in the ViewModel for now
        // In a real app, this could be a server-side search
        return repository.getRecipes(limit = limit, offset = 0)
    }
}