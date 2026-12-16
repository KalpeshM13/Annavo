package com.example.annavo.data.local.room.converters

import androidx.room.TypeConverter
import com.example.annavo.domain.model.CookingSkill
import com.example.annavo.domain.model.DietaryPreferences
import com.example.annavo.domain.model.NutritionGoals
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class UserProfileConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromDietaryPreferences(value: String?): DietaryPreferences {
        if (value.isNullOrEmpty()) return DietaryPreferences()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toDietaryPreferences(prefs: DietaryPreferences?): String {
        return json.encodeToString(prefs ?: DietaryPreferences())
    }

    @TypeConverter
    fun fromNutritionGoals(value: String?): NutritionGoals {
        if (value.isNullOrEmpty()) return NutritionGoals.default()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toNutritionGoals(goals: NutritionGoals?): String {
        return json.encodeToString(goals ?: NutritionGoals.default())
    }

    @TypeConverter
    fun fromCookingSkill(value: String?): CookingSkill {
        return CookingSkill.valueOf(value ?: "BEGINNER")
    }

    @TypeConverter
    fun toCookingSkill(skill: CookingSkill?): String {
        return skill?.name ?: "BEGINNER"
    }

    @TypeConverter
    fun fromCuisineList(value: String?): List<String> {
        if (value.isNullOrEmpty()) return emptyList()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toCuisineList(list: List<String>?): String {
        return json.encodeToString(list ?: emptyList())
    }
}
