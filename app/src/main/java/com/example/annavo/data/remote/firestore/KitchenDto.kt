package com.example.annavo.data.remote.firestore

import com.example.annavo.domain.model.Kitchen
import com.google.firebase.firestore.PropertyName

data class KitchenDto(
    @PropertyName("items")
    val items: List<KitchenItemDto> = emptyList(),
    @PropertyName("updatedAt")
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun toDomain(): Kitchen = Kitchen(items = items.map { it.toDomain() })

    companion object {
        fun fromDomain(kitchen: Kitchen): KitchenDto = KitchenDto(
            items = kitchen.items.map { KitchenItemDto.fromDomain(it) },
            updatedAt = System.currentTimeMillis()
        )
    }
}
