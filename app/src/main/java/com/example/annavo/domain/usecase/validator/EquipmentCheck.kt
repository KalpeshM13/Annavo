package com.example.annavo.domain.usecase.validator

import com.example.annavo.domain.model.Equipment
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.RecipeValidator
import com.example.annavo.domain.usecase.ValidationResult
import javax.inject.Inject

class EquipmentCheck @Inject constructor() : RecipeValidator {
    override val name = "EquipmentCheck"

    override fun check(recipe: Recipe, request: GenerationRequest): ValidationResult {
        val violations = mutableListOf<String>()
        val warnings = mutableListOf<String>()

        val requiredEquipment = recipe.equipment.toSet()
        val availableEquipment = request.requireEquipment
        val forbiddenEquipment = request.forbiddenEquipment

        for (equip in forbiddenEquipment) {
            if (equip in requiredEquipment) {
                violations.add("Requires forbidden equipment: ${equip.name}")
            }
        }

        if (availableEquipment.isNotEmpty()) {
            val common = commonEquipment()
            for (equip in requiredEquipment) {
                if (equip !in availableEquipment && equip !in common) {
                    violations.add("Missing required equipment: ${equip.name}")
                }
            }
        }

        return ValidationResult(violations.isEmpty(), violations, warnings)
    }

    private fun commonEquipment(): Set<Equipment> = setOf(
        Equipment.KNIFE,
        Equipment.CUTTING_BOARD,
        Equipment.MEASURING_CUPS,
        Equipment.MEASURING_SPOONS,
        Equipment.MIXING_BOWL,
        Equipment.SPATULA
    )
}
