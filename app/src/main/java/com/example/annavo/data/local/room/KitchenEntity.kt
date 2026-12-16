package com.example.annavo.data.local.room

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.example.annavo.data.local.room.converters.KitchenConverters

@Entity(tableName = "kitchen")
@TypeConverters(KitchenConverters::class)
data class KitchenEntity(
    @PrimaryKey
    val userId: String,
    val itemsJson: String,
    val updatedAt: Long
)