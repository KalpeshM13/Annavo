package com.example.annavo.feature.kitchen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette
import com.example.annavo.domain.model.EquipmentCategory
import com.example.annavo.domain.model.KitchenCategory
import com.example.annavo.domain.model.KitchenEquipmentItem
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.PantryStaple
import com.example.annavo.domain.model.Unit as MeasurementUnit

@Composable
fun KitchenScreen(viewModel: KitchenViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    KitchenScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KitchenScreenContent(
    uiState: KitchenUiState,
    onEvent: (KitchenUiEvent) -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My Kitchen",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = ColorPalette.onSurface
            )
            if (uiState.selectedTab == KitchenTab.PANTRY) {
                IconButton(onClick = { onEvent(KitchenUiEvent.ShowAddItem) }) {
                    Icon(Icons.Default.Add, contentDescription = "Add item", tint = ColorPalette.primary)
                }
            }
        }

        TabRow(selectedTabIndex = uiState.selectedTab.ordinal) {
            KitchenTab.entries.forEach { tab ->
                Tab(
                    selected = uiState.selectedTab == tab,
                    onClick = { onEvent(KitchenUiEvent.SelectTab(tab)) },
                    text = { Text(tab.title) }
                )
            }
        }

        when (uiState.selectedTab) {
            KitchenTab.EQUIPMENT -> EquipmentSection(
                equipment = uiState.equipment,
                onToggle = { onEvent(KitchenUiEvent.ToggleEquipment(it)) },
                onAddCustom = { name, category -> onEvent(KitchenUiEvent.AddCustomEquipment(name, category)) },
                onDelete = { onEvent(KitchenUiEvent.DeleteEquipment(it)) }
            )
            KitchenTab.STAPLES -> StaplesSection(
                staples = uiState.staples,
                onAdd = { onEvent(KitchenUiEvent.AddStaple(it)) },
                onDelete = { onEvent(KitchenUiEvent.DeleteStaple(it)) }
            )
            KitchenTab.PANTRY -> PantryItemsSection(
                uiState = uiState,
                onEvent = onEvent
            )
        }

        if (uiState.showAddItemDialog) {
            AddItemDialog(
                item = uiState.editingItem,
                onDismiss = { onEvent(KitchenUiEvent.DismissDialog) },
                onSave = { name, quantity, unit, category, expiryDate, notes ->
                    onEvent(KitchenUiEvent.SaveItem(name, quantity, unit, category, expiryDate, notes))
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EquipmentSection(
    equipment: List<KitchenEquipmentItem>,
    onToggle: (KitchenEquipmentItem) -> Unit,
    onAddCustom: (String, EquipmentCategory) -> Unit,
    onDelete: (String) -> Unit
) {
    var customName by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(EquipmentCategory.APPLIANCES) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Add Custom Equipment", fontWeight = FontWeight.SemiBold, color = ColorPalette.onSurface)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EquipmentCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("e.g., Sandwich Maker") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                onAddCustom(customName, selectedCategory)
                                customName = ""
                            },
                            enabled = customName.isNotBlank()
                        ) {
                            Text("Add")
                        }
                    }
                }
            }
        }

        EquipmentCategory.entries.forEach { category ->
            item {
                Text(
                    text = category.displayName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColorPalette.onSurface,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            val list = equipment.filter { it.category == category }
            items(list, key = { it.id }) { eq ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onToggle(eq) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (eq.available) ColorPalette.primaryContainer else ColorPalette.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(checked = eq.available, onCheckedChange = { onToggle(eq) })
                            Text(
                                text = eq.name,
                                fontSize = 15.sp,
                                color = if (eq.available) ColorPalette.onPrimaryContainer else ColorPalette.onSurface
                            )
                        }
                        if (eq.isCustom) {
                            IconButton(onClick = { onDelete(eq.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove", tint = ColorPalette.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun StaplesSection(
    staples: List<PantryStaple>,
    onAdd: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    var newStaple by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "Pantry staples are assumed available in every recipe generation.",
            fontSize = 14.sp,
            color = ColorPalette.onSurfaceVariant
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextField(
                value = newStaple,
                onValueChange = { newStaple = it },
                label = { Text("Add staple (e.g., Garam Masala)") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(
                onClick = {
                    onAdd(newStaple)
                    newStaple = ""
                },
                enabled = newStaple.isNotBlank()
            ) {
                Text("Add")
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            staples.forEach { staple ->
                InputChip(
                    selected = true,
                    onClick = { onDelete(staple.id) },
                    label = { Text(staple.name) },
                    trailingIcon = {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove staple",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun PantryItemsSection(
    uiState: KitchenUiState,
    onEvent: (KitchenUiEvent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextField(
            value = uiState.searchQuery,
            onValueChange = { onEvent(KitchenUiEvent.UpdateSearchQuery(it)) },
            label = { Text("Search ingredients...") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            leadingIcon = {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search",
                    tint = ColorPalette.onSurfaceVariant
                )
            }
        )

        val filterCategories: List<KitchenCategory?> = listOf(null) + KitchenCategory.entries
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filterCategories) { category ->
                val isSelected = category == uiState.selectedCategory
                FilterChip(
                    selected = isSelected,
                    onClick = { onEvent(KitchenUiEvent.SetCategory(category)) },
                    label = { Text(category?.displayName ?: "All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ColorPalette.primaryContainer,
                        containerColor = ColorPalette.surfaceContainer,
                        selectedLabelColor = ColorPalette.onPrimaryContainer,
                        labelColor = ColorPalette.onSurfaceVariant
                    )
                )
            }
        }

        if (uiState.filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.Kitchen,
                        contentDescription = "Empty kitchen",
                        tint = ColorPalette.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = if (uiState.searchQuery.isNotBlank()) "No items found" else "No stored ingredients",
                        fontSize = 18.sp,
                        color = ColorPalette.onSurfaceVariant
                    )
                    if (uiState.searchQuery.isBlank()) {
                        Button(
                            onClick = { onEvent(KitchenUiEvent.ShowAddItem) },
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Text("Add Item", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                items(uiState.filteredItems) { item ->
                    KitchenItemCard(
                        item = item,
                        onDelete = { onEvent(KitchenUiEvent.DeleteItem(item.id)) },
                        onEdit = { onEvent(KitchenUiEvent.EditItem(item)) }
                    )
                }
            }
        }
    }
}

@Composable
fun KitchenItemCard(
    item: KitchenItem,
    onDelete: () -> Unit,
    onEdit: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = ColorPalette.onSurface
                    )
                    if (item.quantity <= 1.0) {
                        Badge(
                            modifier = Modifier.padding(start = 4.dp),
                            containerColor = ColorPalette.error
                        ) {
                            Text("Low", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Medium)
                        }
                    }
                    if (item.isExpiringSoon) {
                        Badge(
                            modifier = Modifier.padding(start = 4.dp),
                            containerColor = ColorPalette.warning
                        ) {
                            Text("Expiring", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Medium)
                        }
                    }
                }
                Text(
                    text = "${item.displayQuantity} • ${item.category.displayName}",
                    fontSize = 14.sp,
                    color = ColorPalette.onSurfaceVariant
                )
                val expiry = item.expiryDate
                if (expiry != null) {
                    val daysUntilExpiry = (expiry - System.currentTimeMillis()) / (1000L * 60 * 60 * 24)
                    Text(
                        text = "Expires in $daysUntilExpiry day${if (daysUntilExpiry != 1L) "s" else ""}",
                        fontSize = 12.sp,
                        color = if (daysUntilExpiry <= 2) ColorPalette.error else ColorPalette.onSurfaceVariant
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = ColorPalette.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = ColorPalette.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddItemDialog(
    item: KitchenItem?,
    onDismiss: () -> Unit,
    onSave: (String, Double, MeasurementUnit, KitchenCategory, Long?, String?) -> Unit
) {
    var name by remember { mutableStateOf(item?.name ?: "") }
    var quantity by remember { mutableStateOf(item?.quantity?.toString() ?: "") }
    var unit by remember { mutableStateOf(item?.unit ?: MeasurementUnit.GRAM) }
    var category by remember { mutableStateOf(item?.category ?: KitchenCategory.OTHER) }
    var expiryDate by remember { mutableStateOf(item?.expiryDate) }
    var notes by remember { mutableStateOf(item?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (item == null) "Add Item" else "Edit Item", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .padding(8.dp)
                    .width(300.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        label = { Text("Quantity") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    TextField(
                        value = unit.abbreviation,
                        onValueChange = { input ->
                            unit = MeasurementUnit.entries.firstOrNull {
                                it.abbreviation.equals(input.trim(), ignoreCase = true) ||
                                    it.name.equals(input.trim(), ignoreCase = true)
                            } ?: unit
                        },
                        label = { Text("Unit") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
                ExposedDropdownMenuBox(
                    modifier = Modifier.fillMaxWidth(),
                    expanded = false,
                    onExpandedChange = {}
                ) {
                    TextField(
                        value = category.displayName,
                        onValueChange = {},
                        label = { Text("Category") },
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = true,
                        trailingIcon = { Icon(Icons.Default.ExpandMore, contentDescription = "Dropdown") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name,
                        quantity.toDoubleOrNull() ?: 0.0,
                        unit,
                        category,
                        expiryDate,
                        notes.ifBlank { null }
                    )
                    onDismiss()
                },
                enabled = name.isNotBlank() && quantity.toDoubleOrNull() != null
            ) {
                Text(if (item == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun KitchenScreenPreview() {
    AnnavoTheme {
        KitchenScreenContent(
            uiState = KitchenUiState(
                selectedTab = KitchenTab.EQUIPMENT
            )
        )
    }
}
