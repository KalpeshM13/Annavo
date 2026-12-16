package com.example.annavo.data.local.room.converters

import androidx.room.TypeConverter
import com.example.annavo.domain.model.KitchenCategory
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.StorageLocation
import com.example.annavo.domain.model.Unit
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class KitchenConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromKitchenItemList(value: String?): List<KitchenItem> {
        if (value.isNullOrEmpty()) return emptyList()
        return json.decodeFromString(value)
    }

    @TypeConverter
    fun toKitchenItemList(list: List<KitchenItem>?): String {
        return json.encodeToString(list ?: emptyList())
    }

    @TypeConverter
    fun fromKitchenCategory(value: String?): KitchenCategory {
        return KitchenCategory.valueOf(value ?: "OTHER")
    }

    @TypeConverter
    fun toKitchenCategory(category: KitchenCategory?): String {
        return category?.name ?: "OTHER"
    }

    @TypeConverter
    fun fromStorageLocation(value: String?): StorageLocation {
        return StorageLocation.valueOf(value ?: "PANTRY")
    }

    @TypeConverter
    fun toStorageLocation(location: StorageLocation?): String {
        return location?.name ?: "PANTRY"
    }

    @TypeConverter
    fun fromUnit(value: String?): Unit {
        return Unit.valueOf(value ?: "PIECE")
    }

    @TypeConverter
    fun toUnit(unit: Unit?): String {
        return unit?.name ?: "PIECE"
    }
}
