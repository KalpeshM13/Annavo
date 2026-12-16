package com.example.annavo.domain.usecase.recipe

import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.repository.RecipeRepository
import javax.inject.Inject

class SaveRecipeUseCase @Inject constructor(
    private val repository: RecipeRepository
) {
    suspend fun execute(recipe: Recipe, userId: String = "guest"): Result<Recipe> {
        return repository.saveRecipe(recipe, userId)
    }
}
