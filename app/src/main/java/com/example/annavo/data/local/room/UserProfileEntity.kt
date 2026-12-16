package com.example.annavo.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.annavo.data.local.room.converters.UserProfileConverters

@Entity(tableName = "user_profiles")
@TypeConverters(UserProfileConverters::class)
data class UserProfileEntity(
    @PrimaryKey
    val userId: String,
    val dietaryPreferencesJson: String,
    val nutritionGoalsJson: String,
    val cookingSkill: String,
    val householdSize: Int,
    val preferredCuisinesJson: String,
    val updatedAt: Long
)