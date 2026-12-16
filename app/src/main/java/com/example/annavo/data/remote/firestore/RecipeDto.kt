package com.example.annavo.data.remote.firestore

import com.example.annavo.domain.model.Equipment
import com.example.annavo.domain.model.FoodGroup
import com.example.annavo.domain.model.Ingredient
import com.example.annavo.domain.model.MealType
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.domain.model.RecipeStep
import com.example.annavo.domain.model.RecipeTag
import com.example.annavo.domain.model.Unit
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class RecipeDto(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String? = null,
    val prepTimeMinutes: Int = 0,
    val cookTimeMinutes: Int = 0,
    val servings: Int = 1,
    val ingredients: List<IngredientDto> = emptyList(),
    val steps: List<RecipeStepDto> = emptyList(),
    val tags: List<String> = emptyList(),
    val nutrition: NutritionInfoDto = NutritionInfoDto(),
    val equipment: List<String> = emptyList(),
    val source: String = "USER_CREATED",
    val isSaved: Boolean = false,
    val isGenerated: Boolean = false,
    val isDailyPick: Boolean = false,
    val mealType: String? = null,
    val cuisine: String = "",
    val missingIngredients: List<String> = emptyList(),
    val nutritionVerified: Boolean = true,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
) {
    fun toDomain(): Recipe = Recipe(
        id = id,
        title = title,
        description = description,
        imageUrl = imageUrl,
        prepTimeMinutes = prepTimeMinutes,
        cookTimeMinutes = cookTimeMinutes,
        servings = servings,
        ingredients = ingredients.map { it.toDomain() },
        steps = steps.map { it.toDomain() },
        tags = tags.mapNotNull { runCatching { RecipeTag.valueOf(it) }.getOrNull() },
        nutrition = nutrition.toDomain(),
        equipment = equipment.mapNotNull { runCatching { Equipment.valueOf(it) }.getOrNull() },
        source = runCatching { RecipeSource.valueOf(source) }.getOrDefault(RecipeSource.USER_CREATED),
        createdAt = createdAt?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.time ?: System.currentTimeMillis(),
        isSaved = isSaved,
        isGenerated = isGenerated,
        isDailyPick = isDailyPick,
        mealType = mealType?.let { MealType.valueOfOrNull(it) },
        cuisine = cuisine,
        missingIngredients = missingIngredients,
        nutritionVerified = nutritionVerified
    )

    companion object {
        fun fromDomain(recipe: Recipe): RecipeDto = RecipeDto(
            id = recipe.id,
            title = recipe.title,
            description = recipe.description,
            imageUrl = recipe.imageUrl,
            prepTimeMinutes = recipe.prepTimeMinutes,
            cookTimeMinutes = recipe.cookTimeMinutes,
            servings = recipe.servings,
            ingredients = recipe.ingredients.map { IngredientDto.fromDomain(it) },
            steps = recipe.steps.map { RecipeStepDto.fromDomain(it) },
            tags = recipe.tags.map { it.name },
            nutrition = NutritionInfoDto.fromDomain(recipe.nutrition),
            equipment = recipe.equipment.map { it.name },
            source = recipe.source.name,
            isSaved = recipe.isSaved,
            isGenerated = recipe.isGenerated,
            isDailyPick = recipe.isDailyPick,
            mealType = recipe.mealType?.name,
            cuisine = recipe.cuisine,
            missingIngredients = recipe.missingIngredients,
            nutritionVerified = recipe.nutritionVerified
        )
    }
}

data class IngredientDto(
    val id: String = "",
    val name: String = "",
    val amount: Double = 0.0,
    val unit: String = "PIECE",
    val notes: String? = null,
    val isOptional: Boolean = false,
    val foodGroup: String? = null
) {
    fun toDomain(): Ingredient = Ingredient(
        id = id,
        name = name,
        amount = amount,
        unit = Unit.valueOf(unit),
        notes = notes,
        isOptional = isOptional,
        foodGroup = foodGroup?.let { FoodGroup.valueOf(it) }
    )

    companion object {
        fun fromDomain(ingredient: Ingredient): IngredientDto = IngredientDto(
            id = ingredient.id,
            name = ingredient.name,
            amount = ingredient.amount,
            unit = ingredient.unit.name,
            notes = ingredient.notes,
            isOptional = ingredient.isOptional,
            foodGroup = ingredient.foodGroup?.name
        )
    }
}

data class RecipeStepDto(
    val order: Int = 0,
    val instruction: String = "",
    val durationMinutes: Int? = null,
    val temperatureCelsius: Int? = null,
    val equipmentNeeded: List<String> = emptyList(),
    val tips: List<String> = emptyList()
) {
    fun toDomain(): RecipeStep = RecipeStep(
        order = order,
        instruction = instruction,
        durationMinutes = durationMinutes,
        temperatureCelsius = temperatureCelsius,
        equipmentNeeded = equipmentNeeded,
        tips = tips
    )

    companion object {
        fun fromDomain(step: RecipeStep): RecipeStepDto = RecipeStepDto(
            order = step.order,
            instruction = step.instruction,
            durationMinutes = step.durationMinutes,
            temperatureCelsius = step.temperatureCelsius,
            equipmentNeeded = step.equipmentNeeded,
            tips = step.tips
        )
    }
}

data class NutritionInfoDto(
    val calories: Int = 0,
    val proteinGrams: Double = 0.0,
    val carbsGrams: Double = 0.0,
    val fatGrams: Double = 0.0,
    val fiberGrams: Double = 0.0,
    val sugarGrams: Double = 0.0,
    val sodiumMg: Int = 0
) {
    fun toDomain(): NutritionInfo = NutritionInfo(
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        fiberGrams = fiberGrams,
        sugarGrams = sugarGrams,
        sodiumMg = sodiumMg
    )

    companion object {
        fun fromDomain(nutrition: NutritionInfo): NutritionInfoDto = NutritionInfoDto(
            calories = nutrition.calories,
            proteinGrams = nutrition.proteinGrams,
            carbsGrams = nutrition.carbsGrams,
            fatGrams = nutrition.fatGrams,
            fiberGrams = nutrition.fiberGrams,
            sugarGrams = nutrition.sugarGrams,
            sodiumMg = nutrition.sodiumMg
        )
    }
}