package com.example.annavo.feature.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette
import com.example.annavo.domain.model.DefaultKitchenCatalog
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.EquipmentCategory

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    onComplete: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            onComplete()
        }
    }

    OnboardingScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent
    )
}

@Composable
fun OnboardingScreenContent(
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit = {}
) {
    val currentStep = uiState.currentStep

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            (1..4).forEach { step ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .padding(end = if (step == 4) 0.dp else 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val activeColor = ColorPalette.primary
                    val inactiveColor = ColorPalette.outline
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val color = if (step <= currentStep) activeColor else inactiveColor
                        drawRect(color = color, size = size)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                when (currentStep) {
                    1 -> RegionAndCuisineStep(uiState, onEvent)
                    2 -> DietAndAllergiesStep(uiState, onEvent)
                    3 -> KitchenSetupStep(uiState, onEvent)
                    else -> NutritionGoalsStep(uiState, onEvent)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (currentStep > 1) {
                Button(
                    onClick = { onEvent(OnboardingUiEvent.PreviousStep) },
                    colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.surfaceContainer)
                ) {
                    Text("Back", fontWeight = FontWeight.Medium, color = ColorPalette.onSurface)
                }
            } else {
                Box(modifier = Modifier.width(80.dp))
            }

            if (currentStep < 4) {
                Button(
                    onClick = { onEvent(OnboardingUiEvent.NextStep) },
                    enabled = isStepValid(currentStep, uiState)
                ) {
                    Text("Next", fontWeight = FontWeight.Medium)
                }
            } else {
                Button(
                    onClick = { onEvent(OnboardingUiEvent.Complete) },
                    enabled = !uiState.isLoading && isStepValid(currentStep, uiState)
                ) {
                    Text(if (uiState.isLoading) "Saving..." else "Get Started", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun RegionAndCuisineStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit
) {
    val regions = listOf("India", "North America", "Europe", "East Asia", "Global")
    val cuisines = listOf("Indian", "American", "French", "Italian", "Chinese", "Japanese")

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Region & Cuisine", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ColorPalette.onSurface)
        Text("Pick your region and the cuisines you want to cook.", fontSize = 15.sp, color = ColorPalette.onSurfaceVariant)

        Text("Region", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ColorPalette.onSurface)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            regions.forEach { region ->
                FilterChip(
                    selected = uiState.region == region,
                    onClick = { onEvent(OnboardingUiEvent.SetRegion(region)) },
                    label = { Text(region) }
                )
            }
        }

        Text("Cuisines", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ColorPalette.onSurface)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cuisines.forEach { cuisine ->
                val isSelected = cuisine in uiState.preferredCuisines
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onEvent(OnboardingUiEvent.ToggleCuisine(cuisine)) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) ColorPalette.primaryContainer else ColorPalette.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            cuisine,
                            fontSize = 16.sp,
                            color = if (isSelected) ColorPalette.onPrimaryContainer else ColorPalette.onSurface
                        )
                        Checkbox(
                            checked = isSelected,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = ColorPalette.primary,
                                uncheckedColor = ColorPalette.outline
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DietAndAllergiesStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit
) {
    val primaryDiets = listOf(
        DietType.VEGETARIAN,
        DietType.VEGAN,
        DietType.EGGETARIAN,
        DietType.NON_VEG,
        DietType.HALAL
    )
    val extraPreferences = listOf(
        DietType.GLUTEN_FREE,
        DietType.DAIRY_FREE,
        DietType.KETO,
        DietType.PALEO,
        DietType.KOSHER
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Diet & Allergies", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ColorPalette.onSurface)
        Text("Allergens are treated as hard exclusions.", fontSize = 15.sp, color = ColorPalette.onSurfaceVariant)

        Text("Primary Diet", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ColorPalette.onSurface)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            primaryDiets.forEach { diet ->
                val isSelected = uiState.dietType == diet
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onEvent(OnboardingUiEvent.SetDietType(diet)) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) ColorPalette.primaryContainer else ColorPalette.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(diet.displayName, fontSize = 16.sp, color = ColorPalette.onSurface)
                        RadioButton(selected = isSelected, onClick = null)
                    }
                }
            }
        }

        Text("Additional Preferences", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ColorPalette.onSurface)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            extraPreferences.forEach { pref ->
                val isSelected = pref in uiState.dietaryPreferences
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onEvent(OnboardingUiEvent.ToggleDiet(pref)) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) ColorPalette.primaryContainer else ColorPalette.surfaceContainer
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(pref.displayName, fontSize = 16.sp, color = ColorPalette.onSurface)
                        Checkbox(checked = isSelected, onCheckedChange = null)
                    }
                }
            }
        }

        Text("Allergies (comma separated)", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = ColorPalette.onSurface)
        TextField(
            value = uiState.allergiesInput,
            onValueChange = { onEvent(OnboardingUiEvent.UpdateAllergies(it)) },
            label = { Text("e.g., peanuts, shellfish, sesame") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KitchenSetupStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit
) {
    var customName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("My Kitchen", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ColorPalette.onSurface)
        Text(
            "Only recipes cookable with your saved equipment will pass.",
            fontSize = 15.sp,
            color = ColorPalette.onSurfaceVariant
        )

        EquipmentCategory.entries.forEach { category ->
            Text(category.displayName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ColorPalette.onSurface)
            val categoryItems = uiState.equipment.filter { it.category == category }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categoryItems.forEach { eq ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEvent(OnboardingUiEvent.ToggleEquipment(eq.id)) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (eq.available) ColorPalette.primaryContainer else ColorPalette.surfaceContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(eq.name, fontSize = 15.sp, color = ColorPalette.onSurface)
                            Checkbox(checked = eq.available, onCheckedChange = null)
                        }
                    }
                }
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
                label = { Text("Add custom equipment") },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
            Button(
                onClick = {
                    onEvent(OnboardingUiEvent.AddCustomEquipment(customName, EquipmentCategory.APPLIANCES))
                    customName = ""
                },
                enabled = customName.isNotBlank()
            ) {
                Text("Add")
            }
        }

        Text("Pantry Staples (always available)", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = ColorPalette.onSurface)
        val stapleNames = (DefaultKitchenCatalog.staples.map { it.name } + uiState.staples.map { it.name }).distinct()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            stapleNames.forEach { name ->
                val selected = uiState.staples.any { it.name.equals(name, ignoreCase = true) }
                FilterChip(
                    selected = selected,
                    onClick = { onEvent(OnboardingUiEvent.ToggleStaple(name)) },
                    label = { Text(name) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NutritionGoalsStep(
    uiState: OnboardingUiState,
    onEvent: (OnboardingUiEvent) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Nutrition Goals", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = ColorPalette.onSurface)
        Text("Choose a preset or fine-tune your daily targets.", fontSize = 15.sp, color = ColorPalette.onSurfaceVariant)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NutritionPreset.entries.forEach { preset ->
                FilterChip(
                    selected = uiState.selectedPreset == preset,
                    onClick = { onEvent(OnboardingUiEvent.SelectNutritionPreset(preset)) },
                    label = { Text(preset.displayName) }
                )
            }
        }

        val goals = listOf(
            "Daily Calories" to uiState.dailyCalories,
            "Protein (g)" to uiState.dailyProtein,
            "Carbs (g)" to uiState.dailyCarbs,
            "Fat (g)" to uiState.dailyFat
        )

        goals.forEach { (label, value) ->
            val stepDelta = if (label == "Daily Calories") 50 else 5
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, fontSize = 16.sp, color = ColorPalette.onSurface)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onEvent(OnboardingUiEvent.AdjustGoal(label, -stepDelta)) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease")
                    }
                    Text(
                        value.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = ColorPalette.onSurface
                    )
                    IconButton(onClick = { onEvent(OnboardingUiEvent.AdjustGoal(label, stepDelta)) }) {
                        Icon(Icons.Default.Add, contentDescription = "Increase")
                    }
                }
            }
        }
    }
}

fun isStepValid(step: Int, uiState: OnboardingUiState): Boolean {
    return when (step) {
        1 -> uiState.preferredCuisines.isNotEmpty()
        2 -> true
        3 -> uiState.equipment.any { it.available }
        4 -> uiState.dailyCalories > 0
        else -> false
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun OnboardingScreenPreview() {
    AnnavoTheme {
        OnboardingScreenContent(
            uiState = OnboardingUiState(
                currentStep = 1,
                preferredCuisines = setOf("Indian", "Italian")
            )
        )
    }
}
