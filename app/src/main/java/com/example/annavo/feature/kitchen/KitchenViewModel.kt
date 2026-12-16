package com.example.annavo.feature.kitchen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.domain.model.DefaultKitchenCatalog
import com.example.annavo.domain.model.EquipmentCategory
import com.example.annavo.domain.model.KitchenCategory
import com.example.annavo.domain.model.KitchenEquipmentItem
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.PantryStaple
import com.example.annavo.domain.model.Unit as MeasurementUnit
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.KitchenRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class KitchenTab(val title: String) {
    EQUIPMENT("Equipment"),
    STAPLES("Staples"),
    PANTRY("Ingredients")
}

@HiltViewModel
class KitchenViewModel @Inject constructor(
    private val kitchenRepository: KitchenRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private fun currentUserId(): String = authRepository.currentUser?.uid ?: "guest"

    private val _selectedTab = MutableStateFlow(KitchenTab.EQUIPMENT)
    private val _items = MutableStateFlow<List<KitchenItem>>(emptyList())
    private val _equipment = MutableStateFlow(DefaultKitchenCatalog.equipment)
    private val _staples = MutableStateFlow(DefaultKitchenCatalog.staples)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedCategory = MutableStateFlow<KitchenCategory?>(null)
    private val _showAddItemDialog = MutableStateFlow(false)
    private val _editingItem = MutableStateFlow<KitchenItem?>(null)
    private val _isLoading = MutableStateFlow(false)
    private val _error = MutableStateFlow<String?>(null)

    private val filteredItems = combine(_items, _searchQuery, _selectedCategory) { items, query, category ->
        items.filter { item ->
            val matchesQuery = query.isBlank() || item.name.lowercase().contains(query.lowercase())
            val matchesCategory = category == null || item.category == category
            matchesQuery && matchesCategory
        }
    }

    val uiState: StateFlow<KitchenUiState> = combine(
        _selectedTab,
        filteredItems,
        _equipment,
        _staples,
        _searchQuery,
        _selectedCategory,
        _showAddItemDialog,
        _editingItem,
        _isLoading,
        _error
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        KitchenUiState(
            selectedTab = values[0] as KitchenTab,
            filteredItems = values[1] as List<KitchenItem>,
            equipment = values[2] as List<KitchenEquipmentItem>,
            staples = values[3] as List<PantryStaple>,
            searchQuery = values[4] as String,
            selectedCategory = values[5] as KitchenCategory?,
            showAddItemDialog = values[6] as Boolean,
            editingItem = values[7] as KitchenItem?,
            isLoading = values[8] as Boolean,
            error = values[9] as String?
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = KitchenUiState()
    )

    init {
        loadKitchen()
    }

    private fun loadKitchen() {
        viewModelScope.launch {
            _isLoading.value = true
            val result = kitchenRepository.getInventory(currentUserId())
            result.onSuccess { kitchen ->
                _items.value = kitchen.items
                _equipment.value = kitchen.equipment.ifEmpty { DefaultKitchenCatalog.equipment }
                _staples.value = kitchen.staples.ifEmpty { DefaultKitchenCatalog.staples }
                _isLoading.value = false
            }.onFailure { error ->
                _error.value = error.toException().message
                _isLoading.value = false
            }
        }
    }

    fun onEvent(event: KitchenUiEvent) {
        when (event) {
            is KitchenUiEvent.SelectTab -> _selectedTab.value = event.tab
            is KitchenUiEvent.ToggleEquipment -> toggleEquipment(event.item)
            is KitchenUiEvent.AddCustomEquipment -> addCustomEquipment(event.name, event.category)
            is KitchenUiEvent.DeleteEquipment -> deleteEquipment(event.equipmentId)
            is KitchenUiEvent.AddStaple -> addStaple(event.name)
            is KitchenUiEvent.DeleteStaple -> deleteStaple(event.stapleId)
            is KitchenUiEvent.UpdateSearchQuery -> _searchQuery.value = event.query
            is KitchenUiEvent.SetCategory -> _selectedCategory.value = event.category
            is KitchenUiEvent.ShowAddItem -> {
                _editingItem.value = null
                _showAddItemDialog.value = true
            }
            is KitchenUiEvent.EditItem -> {
                _editingItem.value = event.item
                _showAddItemDialog.value = true
            }
            is KitchenUiEvent.DismissDialog -> {
                _showAddItemDialog.value = false
                _editingItem.value = null
            }
            is KitchenUiEvent.SaveItem -> saveItem(
                name = event.name,
                quantity = event.quantity,
                unit = event.unit,
                category = event.category,
                expiryDate = event.expiryDate,
                notes = event.notes
            )
            is KitchenUiEvent.DeleteItem -> deleteItem(event.itemId)
        }
    }

    private fun toggleEquipment(item: KitchenEquipmentItem) {
        val updated = item.copy(available = !item.available)
        _equipment.value = _equipment.value.map { if (it.id == item.id) updated else it }
        viewModelScope.launch {
            kitchenRepository.saveEquipmentItem(currentUserId(), updated)
        }
    }

    private fun addCustomEquipment(name: String, category: EquipmentCategory) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val newItem = KitchenEquipmentItem(
            id = "eq_custom_${UUID.randomUUID()}",
            name = trimmed,
            category = category,
            available = true,
            isCustom = true
        )
        _equipment.value = _equipment.value + newItem
        viewModelScope.launch {
            kitchenRepository.saveEquipmentItem(currentUserId(), newItem)
        }
    }

    private fun deleteEquipment(equipmentId: String) {
        _equipment.value = _equipment.value.filterNot { it.id == equipmentId }
        viewModelScope.launch {
            kitchenRepository.removeEquipmentItem(currentUserId(), equipmentId)
        }
    }

    private fun addStaple(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        if (_staples.value.any { it.name.equals(trimmed, ignoreCase = true) }) return
        val staple = PantryStaple(id = "st_${UUID.randomUUID()}", name = trimmed)
        _staples.value = _staples.value + staple
        viewModelScope.launch {
            kitchenRepository.addStaple(currentUserId(), staple)
        }
    }

    private fun deleteStaple(stapleId: String) {
        _staples.value = _staples.value.filterNot { it.id == stapleId }
        viewModelScope.launch {
            kitchenRepository.removeStaple(currentUserId(), stapleId)
        }
    }

    private fun saveItem(
        name: String,
        quantity: Double,
        unit: MeasurementUnit,
        category: KitchenCategory,
        expiryDate: Long?,
        notes: String?
    ) {
        val now = System.currentTimeMillis()
        val item = _editingItem.value?.copy(
            name = name,
            quantity = quantity,
            unit = unit,
            category = category,
            expiryDate = expiryDate,
            notes = notes,
            updatedAt = now
        ) ?: KitchenItem(
            id = UUID.randomUUID().toString(),
            name = name,
            quantity = quantity,
            unit = unit,
            category = category,
            expiryDate = expiryDate,
            notes = notes,
            addedAt = now,
            updatedAt = now
        )

        viewModelScope.launch {
            _isLoading.value = true
            val result = if (_editingItem.value != null) {
                kitchenRepository.updateItem(currentUserId(), item)
            } else {
                kitchenRepository.addItem(currentUserId(), item)
            }
            result.onSuccess {
                loadKitchen()
                _showAddItemDialog.value = false
                _editingItem.value = null
            }.onFailure { error ->
                _error.value = error.toException().message
                _isLoading.value = false
            }
        }
    }

    private fun deleteItem(itemId: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = kitchenRepository.removeItem(currentUserId(), itemId)
            result.onSuccess {
                loadKitchen()
            }.onFailure { error ->
                _error.value = error.toException().message
                _isLoading.value = false
            }
        }
    }
}

data class KitchenUiState(
    val selectedTab: KitchenTab = KitchenTab.EQUIPMENT,
    val filteredItems: List<KitchenItem> = emptyList(),
    val equipment: List<KitchenEquipmentItem> = DefaultKitchenCatalog.equipment,
    val staples: List<PantryStaple> = DefaultKitchenCatalog.staples,
    val searchQuery: String = "",
    val selectedCategory: KitchenCategory? = null,
    val showAddItemDialog: Boolean = false,
    val editingItem: KitchenItem? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed interface KitchenUiEvent {
    data class SelectTab(val tab: KitchenTab) : KitchenUiEvent
    data class ToggleEquipment(val item: KitchenEquipmentItem) : KitchenUiEvent
    data class AddCustomEquipment(val name: String, val category: EquipmentCategory) : KitchenUiEvent
    data class DeleteEquipment(val equipmentId: String) : KitchenUiEvent
    data class AddStaple(val name: String) : KitchenUiEvent
    data class DeleteStaple(val stapleId: String) : KitchenUiEvent
    data class UpdateSearchQuery(val query: String) : KitchenUiEvent
    data class SetCategory(val category: KitchenCategory?) : KitchenUiEvent
    data object ShowAddItem : KitchenUiEvent
    data class EditItem(val item: KitchenItem) : KitchenUiEvent
    data object DismissDialog : KitchenUiEvent
    data class SaveItem(
        val name: String,
        val quantity: Double,
        val unit: MeasurementUnit,
        val category: KitchenCategory,
        val expiryDate: Long?,
        val notes: String?
    ) : KitchenUiEvent
    data class DeleteItem(val itemId: String) : KitchenUiEvent
}
