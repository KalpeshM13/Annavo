package com.example.annavo.domain.usecase

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.nutrition.NutritionCalculator
import com.example.annavo.domain.repository.RecipeGenerator
import javax.inject.Inject

class GenerateRecipesUseCase @Inject constructor(
    private val generator: RecipeGenerator,
    private val validators: List<@JvmSuppressWildcards RecipeValidator>,
    private val nutrition: NutritionCalculator,
    private val ranker: RecipeRanker,
) {
    companion object {
        const val MAX_REPAIRS = 2
    }

    suspend operator fun invoke(request: GenerationRequest): Result<List<RankedRecipe>> {
        var attempt = 0
        var feedback: RepairHint? = null

        while (attempt <= MAX_REPAIRS) {
            val draftsResult = generator.generate(request, feedback)
            if (draftsResult is Result.Failure) return draftsResult
            val drafts = (draftsResult as Result.Success).value

            if (drafts.isEmpty()) {
                if (attempt == MAX_REPAIRS) {
                    return failure(DomainError.NoValidRecipe("Generator returned no recipes"))
                }
                attempt++
                continue
            }

            val valid = drafts.filter { draft ->
                validators.all { validator ->
                    validator.check(draft, request).isValid
                }
            }

            if (valid.isNotEmpty()) {
                val scored = valid.map { nutrition.compute(it) }
                val fits = scored.filter { it.fitsGoals(request.nutritionGoals) }

                val candidates = if (fits.isNotEmpty()) fits else scored
                return success(ranker.rank(candidates.map { RankedRecipe(it, 0.0, 0.0, 0.0, emptyList()) }, request))
            }

            // No valid recipes, try repair
            feedback = RepairHint.from(drafts.map { RankedRecipe(it, 0.0, 0.0, 0.0, emptyList()) }, request.nutritionGoals)
            attempt++
        }

        return failure(DomainError.NoValidRecipe("Could not generate valid recipe after $MAX_REPAIRS attempts"))
    }

    suspend fun execute(request: GenerationRequest): Result<List<Recipe>> =
        invoke(request).map { ranked -> ranked.map { it.recipe } }
}