package com.example.annavo.domain.nutrition

import com.example.annavo.domain.model.NutritionInfo
import kotlinx.serialization.Serializable

interface FoodCompositionDatabase {
    fun lookup(foodName: String): FoodEntry?
    fun search(query: String): List<FoodEntry>
    fun getAll(): List<FoodEntry>
}

@Serializable
data class FoodEntry(
    val id: String,
    val name: String,
    val aliases: List<String> = emptyList(),
    val category: String,
    val nutritionPer100g: NutritionInfo,
    val commonMeasures: Map<String, Double> = emptyMap() // measure name -> grams
) {
    fun matches(name: String): Boolean {
        val lower = name.lowercase()
        return this.name.lowercase() == lower || aliases.any { it.lowercase() == lower }
    }
}