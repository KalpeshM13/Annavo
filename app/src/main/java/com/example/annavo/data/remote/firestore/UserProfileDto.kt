package com.example.annavo.data.remote.firestore

import com.example.annavo.domain.model.CookingSkill
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.DietaryPreferences
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.UserProfile
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class UserProfileDto(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val region: String = "India",
    val dietType: String = DietType.VEGETARIAN.name,
    val dietaryPreferences: DietaryPreferencesDto = DietaryPreferencesDto(),
    val nutritionGoals: NutritionGoalsDto = NutritionGoalsDto.default(),
    val allergies: List<String> = emptyList(),
    val dislikedIngredients: List<String> = emptyList(),
    val preferredCuisines: List<String> = emptyList(),
    val cookingSkill: String = "BEGINNER",
    val householdSize: Int = 1,
    val mealPlanDays: Int = 7,
    @ServerTimestamp val createdAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
) {
    fun toDomain(): UserProfile = UserProfile(
        uid = uid,
        email = email,
        displayName = displayName,
        photoUrl = photoUrl,
        region = region,
        dietType = DietType.entries.firstOrNull { it.name == dietType } ?: DietType.VEGETARIAN,
        dietaryPreferences = dietaryPreferences.toDomain(),
        nutritionGoals = nutritionGoals.toDomain(),
        allergies = allergies.toSet(),
        dislikedIngredients = dislikedIngredients.toSet(),
        preferredCuisines = preferredCuisines.toSet(),
        cookingSkill = CookingSkill.valueOf(cookingSkill),
        householdSize = householdSize,
        mealPlanDays = mealPlanDays,
        createdAt = createdAt?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.time ?: System.currentTimeMillis()
    )

    companion object {
        fun fromDomain(profile: UserProfile): UserProfileDto = UserProfileDto(
            uid = profile.uid,
            email = profile.email,
            displayName = profile.displayName,
            photoUrl = profile.photoUrl,
            region = profile.region,
            dietType = profile.dietType.name,
            dietaryPreferences = DietaryPreferencesDto.fromDomain(profile.dietaryPreferences),
            nutritionGoals = NutritionGoalsDto.fromDomain(profile.nutritionGoals),
            allergies = profile.allergies.toList(),
            dislikedIngredients = profile.dislikedIngredients.toList(),
            preferredCuisines = profile.preferredCuisines.toList(),
            cookingSkill = profile.cookingSkill.name,
            householdSize = profile.householdSize,
            mealPlanDays = profile.mealPlanDays
        )
    }
}

data class DietaryPreferencesDto(
    val isVegetarian: Boolean = false,
    val isVegan: Boolean = false,
    val isGlutenFree: Boolean = false,
    val isDairyFree: Boolean = false,
    val isNutFree: Boolean = false,
    val isLowCarb: Boolean = false,
    val isKeto: Boolean = false,
    val isPaleo: Boolean = false,
    val customRestrictions: List<String> = emptyList()
) {
    fun toDomain(): DietaryPreferences = DietaryPreferences(
        isVegetarian = isVegetarian,
        isVegan = isVegan,
        isGlutenFree = isGlutenFree,
        isDairyFree = isDairyFree,
        isNutFree = isNutFree,
        isLowCarb = isLowCarb,
        isKeto = isKeto,
        isPaleo = isPaleo,
        customRestrictions = customRestrictions.toSet()
    )

    companion object {
        fun fromDomain(prefs: DietaryPreferences): DietaryPreferencesDto = DietaryPreferencesDto(
            isVegetarian = prefs.isVegetarian,
            isVegan = prefs.isVegan,
            isGlutenFree = prefs.isGlutenFree,
            isDairyFree = prefs.isDairyFree,
            isNutFree = prefs.isNutFree,
            isLowCarb = prefs.isLowCarb,
            isKeto = prefs.isKeto,
            isPaleo = prefs.isPaleo,
            customRestrictions = prefs.customRestrictions.toList()
        )
    }
}

data class NutritionGoalsDto(
    val dailyCalories: Int = 2000,
    val proteinGrams: Double = 150.0,
    val carbsGrams: Double = 200.0,
    val fatGrams: Double = 67.0,
    val fiberGrams: Double = 28.0,
    val sugarGramsMax: Double = 50.0,
    val sodiumMgMax: Int = 2300
) {
    fun toDomain(): NutritionGoals = NutritionGoals(
        dailyCalories = dailyCalories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatGrams = fatGrams,
        fiberGrams = fiberGrams,
        sugarGramsMax = sugarGramsMax,
        sodiumMgMax = sodiumMgMax
    )

    companion object {
        fun default(): NutritionGoalsDto = NutritionGoalsDto()
        fun fromDomain(goals: NutritionGoals): NutritionGoalsDto = NutritionGoalsDto(
            dailyCalories = goals.dailyCalories,
            proteinGrams = goals.proteinGrams,
            carbsGrams = goals.carbsGrams,
            fatGrams = goals.fatGrams,
            fiberGrams = goals.fiberGrams,
            sugarGramsMax = goals.sugarGramsMax,
            sodiumMgMax = goals.sodiumMgMax
        )
    }
}