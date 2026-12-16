package com.example.annavo.domain.model

import com.example.annavo.core.utils.roundToDecimals
import kotlinx.serialization.Serializable

@Serializable
enum class DietType(val displayName: String) {
    VEGETARIAN("Vegetarian"),
    VEGAN("Vegan"),
    EGGETARIAN("Eggetarian"),
    NON_VEG("Non-Veg"),
    GLUTEN_FREE("Gluten-Free"),
    DAIRY_FREE("Dairy-Free"),
    KETO("Keto"),
    PALEO("Paleo"),
    HALAL("Halal"),
    KOSHER("Kosher")
}

@Serializable
data class UserProfile(
    val uid: String,
    val email: String,
    val displayName: String,
    val photoUrl: String? = null,
    val region: String = "India",
    val dietType: DietType = DietType.VEGETARIAN,
    val dietaryPreferences: DietaryPreferences = DietaryPreferences(),
    val nutritionGoals: NutritionGoals = NutritionGoals.default(),
    val allergies: Set<String> = emptySet(),
    val dislikedIngredients: Set<String> = emptySet(),
    val preferredCuisines: Set<String> = emptySet(),
    val cookingSkill: CookingSkill = CookingSkill.BEGINNER,
    val householdSize: Int = 1,
    val mealPlanDays: Int = 7,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class DietaryPreferences(
    val isVegetarian: Boolean = false,
    val isVegan: Boolean = false,
    val isGlutenFree: Boolean = false,
    val isDairyFree: Boolean = false,
    val isNutFree: Boolean = false,
    val isLowCarb: Boolean = false,
    val isKeto: Boolean = false,
    val isPaleo: Boolean = false,
    val customRestrictions: Set<String> = emptySet()
) {
    val activeTags: Set<RecipeTag>
        get() = buildSet {
            if (isVegetarian) add(RecipeTag.VEGETARIAN)
            if (isVegan) add(RecipeTag.VEGAN)
            if (isGlutenFree) add(RecipeTag.GLUTEN_FREE)
            if (isDairyFree) add(RecipeTag.DAIRY_FREE)
            if (isNutFree) add(RecipeTag.NUT_FREE)
            if (isLowCarb) add(RecipeTag.LOW_CARB)
            if (isKeto) add(RecipeTag.KETO)
            if (isPaleo) add(RecipeTag.PALEO)
            customRestrictions.forEach { add(RecipeTag.valueOf(it.uppercase())) }
        }
}

@Serializable
data class NutritionGoals(
    val dailyCalories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val fiberGrams: Double,
    val sugarGramsMax: Double,
    val sodiumMgMax: Int
) {
    companion object {
        fun default(): NutritionGoals = NutritionGoals(
            dailyCalories = 2000,
            proteinGrams = 150.0,
            carbsGrams = 200.0,
            fatGrams = 67.0,
            fiberGrams = 28.0,
            sugarGramsMax = 50.0,
            sodiumMgMax = 2300
        )

        fun fromTDEE(
            tdee: Int,
            proteinRatio: Double = 0.3,
            carbRatio: Double = 0.4,
            fatRatio: Double = 0.3
        ): NutritionGoals {
            val calories = tdee
            val protein = (calories * proteinRatio / 4).roundToDecimals(1)
            val carbs = (calories * carbRatio / 4).roundToDecimals(1)
            val fat = (calories * fatRatio / 9).roundToDecimals(1)
            return NutritionGoals(
                dailyCalories = calories,
                proteinGrams = protein,
                carbsGrams = carbs,
                fatGrams = fat,
                fiberGrams = 28.0,
                sugarGramsMax = 50.0,
                sodiumMgMax = 2300
            )
        }
    }

    fun fits(nutrition: NutritionInfo): Boolean = nutrition.let {
        it.calories <= dailyCalories * 1.1 &&
        it.proteinGrams >= proteinGrams * 0.8 &&
        it.carbsGrams <= carbsGrams * 1.2 &&
        it.fatGrams <= fatGrams * 1.2 &&
        it.fiberGrams >= fiberGrams * 0.7 &&
        it.sugarGrams <= sugarGramsMax &&
        it.sodiumMg <= sodiumMgMax
    }
}

@Serializable
enum class CookingSkill(
    val displayName: String,
    val description: String
) {
    BEGINNER("Beginner", "Just starting out"),
    INTERMEDIATE("Intermediate", "Comfortable with basics"),
    ADVANCED("Advanced", "Experienced home cook"),
    EXPERT("Expert", "Professional level")
}