package com.example.annavo.data.local.room.converters

import androidx.room.TypeConverter
import com.example.annavo.domain.model.Difficulty
import com.example.annavo.domain.model.Equipment
import com.example.annavo.domain.model.Ingredient
import com.example.annavo.domain.model.MealType
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.domain.model.RecipeStep
import com.example.annavo.domain.model.RecipeTag
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RecipeConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromIngredientList(value: String?): List<Ingredient> {
        if (value.isNullOrEmpty()) return emptyList()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toIngredientList(list: List<Ingredient>?): String {
        return json.encodeToString(list ?: emptyList())
    }

    @TypeConverter
    fun fromStepList(value: String?): List<RecipeStep> {
        if (value.isNullOrEmpty()) return emptyList()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toStepList(list: List<RecipeStep>?): String {
        return json.encodeToString(list ?: emptyList())
    }

    @TypeConverter
    fun fromEquipmentList(value: String?): List<Equipment> {
        if (value.isNullOrEmpty()) return emptyList()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toEquipmentList(list: List<Equipment>?): String {
        return json.encodeToString(list ?: emptyList())
    }

    @TypeConverter
    fun fromNutritionInfo(value: String?): NutritionInfo {
        if (value.isNullOrEmpty()) return NutritionInfo(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0)
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toNutritionInfo(info: NutritionInfo?): String {
        return json.encodeToString(info ?: NutritionInfo(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0))
    }

    @TypeConverter
    fun fromTagList(value: String?): List<RecipeTag> {
        if (value.isNullOrEmpty()) return emptyList()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toTagList(list: List<RecipeTag>?): String {
        return json.encodeToString(list ?: emptyList())
    }

    @TypeConverter
    fun fromDifficulty(value: String?): Difficulty {
        return Difficulty.valueOf(value ?: Difficulty.Easy.name)
    }

    @TypeConverter
    fun toDifficulty(difficulty: Difficulty?): String {
        return difficulty?.name ?: Difficulty.Easy.name
    }

    @TypeConverter
    fun fromSource(value: String?): RecipeSource {
        return RecipeSource.valueOf(value ?: "USER_CREATED")
    }

    @TypeConverter
    fun toSource(source: RecipeSource?): String {
        return source?.name ?: "USER_CREATED"
    }

    @TypeConverter
    fun fromMealType(value: String?): MealType {
        return MealType.valueOf(value ?: "DINNER")
    }

    @TypeConverter
    fun toMealType(mealType: MealType?): String {
        return mealType?.name ?: "DINNER"
    }
}
