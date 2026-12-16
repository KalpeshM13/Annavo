package com.example.annavo.data.remote.firestore

import com.example.annavo.domain.model.KitchenCategory
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.StorageLocation
import com.example.annavo.domain.model.Unit
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class KitchenItemDto(
    val id: String = "",
    val name: String = "",
    val quantity: Double = 0.0,
    val unit: String = "PIECE",
    val category: String = "OTHER",
    val expiryDate: Long? = null,
    val location: String = "PANTRY",
    val notes: String? = null,
    @ServerTimestamp val addedAt: Date? = null,
    @ServerTimestamp val updatedAt: Date? = null
) {
    fun toDomain(): KitchenItem = KitchenItem(
        id = id,
        name = name,
        quantity = quantity,
        unit = Unit.valueOf(unit),
        category = KitchenCategory.valueOf(category),
        expiryDate = expiryDate,
        location = StorageLocation.valueOf(location),
        notes = notes,
        addedAt = addedAt?.time ?: System.currentTimeMillis(),
        updatedAt = updatedAt?.time ?: System.currentTimeMillis()
    )

    companion object {
        fun fromDomain(item: KitchenItem): KitchenItemDto = KitchenItemDto(
            id = item.id,
            name = item.name,
            quantity = item.quantity,
            unit = item.unit.name,
            category = item.category.name,
            expiryDate = item.expiryDate,
            location = item.location.name,
            notes = item.notes
        )
    }
}