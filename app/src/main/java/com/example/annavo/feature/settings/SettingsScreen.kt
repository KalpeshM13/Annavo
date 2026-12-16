package com.example.annavo.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.UserProfile

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    onRequestUpgradeAccount: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.requestUpgradeAccount) {
        if (uiState.requestUpgradeAccount) {
            viewModel.onEvent(SettingsUiEvent.ConsumeUpgradeRequest)
            onRequestUpgradeAccount()
        }
    }

    SettingsScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onDismissDialogs = { viewModel.onEvent(SettingsUiEvent.DismissDialogs) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onEvent: (SettingsUiEvent) -> Unit = {},
    onDismissDialogs: () -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            TopAppBar(
                modifier = Modifier.fillMaxWidth(),
                title = {
                    Text(
                        text = "Settings",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorPalette.onSurface
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ColorPalette.surfaceContainer,
                    titleContentColor = ColorPalette.onSurface
                )
            )

            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (uiState.errorMessage != null || uiState.statusMessage != null) {
                val isError = uiState.errorMessage != null
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isError) ColorPalette.errorContainer else ColorPalette.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.errorMessage ?: uiState.statusMessage.orEmpty(),
                            fontSize = 13.sp,
                            color = if (isError) ColorPalette.onErrorContainer else ColorPalette.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onEvent(SettingsUiEvent.ClearMessage) }) {
                            Text("OK")
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 32.dp)
            ) {
                items(uiState.sections, key = { it.title }) { section ->
                    SettingsSection(
                        section = section,
                        onItemClick = { onEvent(SettingsUiEvent.OnItemClick(it)) }
                    )
                }
            }
        }

        if (uiState.showDeleteDialog) {
            AlertDialog(
                onDismissRequest = onDismissDialogs,
                title = { Text("Delete Account?") },
                text = {
                    Text("This will permanently delete your account, saved recipes, kitchen setup, and profile data.")
                },
                confirmButton = {
                    Button(
                        onClick = { onEvent(SettingsUiEvent.DeleteAccount) },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.error)
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onDismissDialogs) {
                        Text("Cancel")
                    }
                }
            )
        }

        if (uiState.showEditProfileDialog && uiState.userProfile != null) {
            EditProfileDialog(
                profile = uiState.userProfile,
                onDismiss = onDismissDialogs,
                onSave = { onEvent(it) }
            )
        }

        if (uiState.infoDialogTitle != null && uiState.infoDialogBody != null) {
            AlertDialog(
                onDismissRequest = onDismissDialogs,
                title = { Text(uiState.infoDialogTitle) },
                text = { Text(uiState.infoDialogBody, fontSize = 14.sp) },
                confirmButton = {
                    TextButton(onClick = onDismissDialogs) {
                        Text("Close")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onSave: (SettingsUiEvent.SaveProfileEdits) -> Unit
) {
    val regions = listOf("India", "North America", "Europe", "East Asia", "Global")
    val cuisines = listOf("Indian", "American", "French", "Italian", "Chinese", "Japanese")
    val diets = listOf(DietType.VEGETARIAN, DietType.VEGAN, DietType.EGGETARIAN, DietType.NON_VEG)

    var displayName by remember(profile) { mutableStateOf(profile.displayName) }
    var selectedRegion by remember(profile) { mutableStateOf(profile.region.ifBlank { "India" }) }
    var selectedDiet by remember(profile) { mutableStateOf(profile.dietType) }
    var selectedCuisines by remember(profile) { mutableStateOf(profile.preferredCuisines) }
    var allergiesText by remember(profile) { mutableStateOf(profile.allergies.joinToString(", ")) }
    var caloriesText by remember(profile) { mutableStateOf(profile.nutritionGoals.dailyCalories.toString()) }
    var proteinText by remember(profile) { mutableStateOf(profile.nutritionGoals.proteinGrams.toInt().toString()) }
    var carbsText by remember(profile) { mutableStateOf(profile.nutritionGoals.carbsGrams.toInt().toString()) }
    var fatText by remember(profile) { mutableStateOf(profile.nutritionGoals.fatGrams.toInt().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile & Targets") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Region", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    regions.forEach { region ->
                        FilterChip(
                            selected = selectedRegion == region,
                            onClick = { selectedRegion = region },
                            label = { Text(region, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Diet Type", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    diets.forEach { diet ->
                        FilterChip(
                            selected = selectedDiet == diet,
                            onClick = { selectedDiet = diet },
                            label = { Text(diet.displayName, fontSize = 12.sp) }
                        )
                    }
                }

                Text("Preferred Cuisines", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    cuisines.forEach { cuisine ->
                        FilterChip(
                            selected = cuisine in selectedCuisines,
                            onClick = {
                                selectedCuisines = if (cuisine in selectedCuisines) {
                                    selectedCuisines - cuisine
                                } else {
                                    selectedCuisines + cuisine
                                }
                            },
                            label = { Text(cuisine, fontSize = 12.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = allergiesText,
                    onValueChange = { allergiesText = it },
                    label = { Text("Allergies (comma-separated)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Daily Nutrition Goals", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it },
                        label = { Text("kcal") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = { Text("Pro(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = { Text("Carb(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = { Text("Fat(g)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        SettingsUiEvent.SaveProfileEdits(
                            displayName = displayName,
                            region = selectedRegion,
                            dietType = selectedDiet,
                            cuisines = selectedCuisines,
                            allergiesInput = allergiesText,
                            dailyCalories = caloriesText.toIntOrNull() ?: profile.nutritionGoals.dailyCalories,
                            proteinGrams = proteinText.toDoubleOrNull() ?: profile.nutritionGoals.proteinGrams,
                            carbsGrams = carbsText.toDoubleOrNull() ?: profile.nutritionGoals.carbsGrams,
                            fatGrams = fatText.toDoubleOrNull() ?: profile.nutritionGoals.fatGrams
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SettingsSection(
    section: SettingsUiState.Section,
    onItemClick: (SettingsUiState.SettingItem) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (section.title.isNotEmpty()) {
            Text(
                text = section.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = ColorPalette.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp)
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
        ) {
            Column(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                section.items.forEachIndexed { index, item ->
                    SettingItem(
                        item = item,
                        isFirst = index == 0,
                        isLast = index == section.items.lastIndex,
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
fun SettingItem(
    item: SettingsUiState.SettingItem,
    isFirst: Boolean,
    isLast: Boolean,
    onClick: () -> Unit
) {
    val shape = when {
        isFirst && isLast -> RoundedCornerShape(12.dp)
        isFirst -> RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
        isLast -> RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp)
        else -> RectangleShape
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(shape)
            .clickable(onClick = onClick),
        color = ColorPalette.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.icon != null) {
                    Icon(
                        item.icon,
                        contentDescription = "",
                        tint = if (item.type == SettingsUiState.SettingType.Selection && item.checked == true) {
                            ColorPalette.primary
                        } else {
                            ColorPalette.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = item.title,
                        fontSize = 16.sp,
                        color = ColorPalette.onSurface
                    )
                    item.subtitle?.let {
                        Text(
                            text = it,
                            fontSize = 12.sp,
                            color = ColorPalette.onSurfaceVariant
                        )
                    }
                }
            }

            when (item.type) {
                SettingsUiState.SettingType.Toggle -> {
                    Switch(
                        checked = item.checked ?: false,
                        onCheckedChange = { onClick() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ColorPalette.primary,
                            checkedTrackColor = ColorPalette.primaryContainer
                        )
                    )
                }
                SettingsUiState.SettingType.Selection -> {
                    Icon(
                        if (item.checked == true) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                        contentDescription = if (item.checked == true) "Selected" else "Not selected",
                        tint = if (item.checked == true) ColorPalette.primary else ColorPalette.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
                SettingsUiState.SettingType.Navigation -> {
                    Icon(
                        Icons.Default.ChevronRight,
                        contentDescription = "",
                        tint = ColorPalette.onSurfaceVariant,
                        modifier = Modifier.size(24.dp)
                    )
                }
                SettingsUiState.SettingType.Action -> Unit
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SettingsScreenPreview() {
    AnnavoTheme {
        SettingsScreenContent(
            uiState = SettingsUiState(
                sections = listOf(
                    SettingsUiState.Section(
                        title = "Appearance",
                        items = listOf(
                            SettingsUiState.SettingItem(
                                id = "dark_mode",
                                title = "Dark Mode",
                                subtitle = "Use dark theme",
                                type = SettingsUiState.SettingType.Toggle,
                                checked = false
                            )
                        )
                    ),
                    SettingsUiState.Section(
                        title = "Account",
                        items = listOf(
                            SettingsUiState.SettingItem(
                                id = "profile",
                                title = "Edit Profile",
                                subtitle = "Update your personal information",
                                type = SettingsUiState.SettingType.Navigation
                            )
                        )
                    )
                )
            )
        )
    }
}
