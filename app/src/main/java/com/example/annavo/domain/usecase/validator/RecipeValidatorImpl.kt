package com.example.annavo.domain.usecase.validator

import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.RecipeValidator
import com.example.annavo.domain.usecase.ValidationResult
import javax.inject.Inject

class RecipeValidatorImpl @Inject constructor(
    private val validators: List<RecipeValidator>
) : RecipeValidator {

    override val name = "CompositeValidator"

    override fun check(recipe: Recipe, request: GenerationRequest): ValidationResult {
        var allViolations = mutableListOf<String>()
        var allWarnings = mutableListOf<String>()

        for (validator in validators) {
            val result = validator.check(recipe, request)
            if (!result.isValid) {
                allViolations.addAll(result.violations)
            }
            allWarnings.addAll(result.warnings)
        }

        return ValidationResult(
            isValid = allViolations.isEmpty(),
            violations = allViolations,
            warnings = allWarnings
        )
    }
}