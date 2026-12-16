package com.example.annavo.domain.usecase

import com.example.annavo.domain.model.Recipe
import kotlinx.serialization.Serializable

interface RecipeValidator {
    val name: String
    fun check(recipe: Recipe, request: GenerationRequest): ValidationResult
}

@Serializable
data class ValidationResult(
    val isValid: Boolean,
    val violations: List<String> = emptyList(),
    val warnings: List<String> = emptyList()
) {
    companion object {
        fun valid(): ValidationResult = ValidationResult(true)
        fun invalid(violations: List<String>): ValidationResult = ValidationResult(false, violations)
    }
}