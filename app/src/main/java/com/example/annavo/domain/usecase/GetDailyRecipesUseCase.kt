package com.example.annavo.domain.usecase

import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.repository.RecipeRepository
import javax.inject.Inject

class GetDailyRecipesUseCase @Inject constructor(
    private val recipeRepository: RecipeRepository
) {
    suspend operator fun invoke(): Result<List<Recipe>> {
        return recipeRepository.getDailyRecipes()
    }
}