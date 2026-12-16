package com.example.annavo.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.annavo.data.local.room.converters.RecipeConverters

@Entity(tableName = "recipes")
@TypeConverters(RecipeConverters::class)
data class RecipeEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    val description: String,
    val ingredientsJson: String,
    val stepsJson: String,
    val equipmentJson: String,
    val nutritionJson: String,
    val tagsJson: String,
    val prepTimeMinutes: Int,
    val cookTimeMinutes: Int,
    val servings: Int,
    val difficulty: String,
    val source: String,
    val createdAt: Long,
    val updatedAt: Long,
    val isSaved: Boolean,
    val isGenerated: Boolean,
    val isDailyPick: Boolean,
    val imageUrl: String?
)