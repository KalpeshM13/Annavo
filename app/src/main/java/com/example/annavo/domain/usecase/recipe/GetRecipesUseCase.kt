package com.example.annavo.domain.usecase.recipe

import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.repository.RecipeRepository
import javax.inject.Inject

class GetRecipesUseCase @Inject constructor(
    private val repository: RecipeRepository
) {
    suspend fun execute(limit: Int, offset: Int): Result<List<Recipe>> {
        return repository.getRecipes(limit = limit, offset = offset)
    }
}