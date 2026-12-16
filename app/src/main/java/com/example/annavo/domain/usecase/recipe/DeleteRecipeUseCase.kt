package com.example.annavo.domain.usecase.recipe

import com.example.annavo.core.Result
import com.example.annavo.domain.repository.RecipeRepository
import javax.inject.Inject

class DeleteRecipeUseCase @Inject constructor(
    private val repository: RecipeRepository
) {
    suspend fun execute(recipeId: String, userId: String = "guest"): Result<Unit> {
        return repository.deleteRecipe(recipeId, userId)
    }
}
