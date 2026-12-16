package com.example.annavo.feature.cook

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FormatListNumbered
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NoteAlt
import androidx.compose.material.icons.filled.OilBarrel
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette
import com.example.annavo.domain.model.Equipment
import com.example.annavo.domain.model.Ingredient
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.domain.model.RecipeStep
import com.example.annavo.domain.model.Unit as MeasurementUnit
import kotlin.math.max

@Composable
fun CookScreen(
    recipeId: String = "",
    recipe: Recipe? = null,
    viewModel: CookViewModel = hiltViewModel(),
    onBackClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val view = LocalView.current

    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = previous
        }
    }

    LaunchedEffect(recipeId, recipe) {
        when {
            recipe != null -> viewModel.setRecipe(recipe)
            recipeId.isNotBlank() -> viewModel.loadRecipe(recipeId)
        }
    }

    val activeRecipe = uiState.recipe ?: recipe
    if (uiState.isLoading && activeRecipe == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = ColorPalette.primary)
        }
        return
    }

    if (activeRecipe == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = uiState.error ?: "Recipe not found",
                color = ColorPalette.onSurfaceVariant,
                fontSize = 16.sp
            )
        }
        return
    }

    CookScreenContent(
        recipe = activeRecipe,
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onBackClick = onBackClick,
        onToggleSave = viewModel::toggleSave
    )
}

@Composable
fun CookScreenContent(
    recipe: Recipe,
    uiState: CookUiState,
    onEvent: (CookUiEvent) -> Unit = {},
    onBackClick: () -> Unit = {},
    onToggleSave: () -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            CookAppBar(
                recipe = recipe,
                onBackClick = onBackClick,
                onToggleSave = onToggleSave
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        CookSectionHeader(
                            title = "Ingredients",
                            icon = Icons.Default.Kitchen,
                            action = { onEvent(CookUiEvent.ToggleIngredientsExpanded) },
                            isExpanded = uiState.ingredientsExpanded
                        )
                    }
                    item {
                        if (uiState.ingredientsExpanded) {
                            IngredientsList(
                                ingredients = recipe.ingredients,
                                servings = recipe.servings,
                                targetServings = uiState.targetServings,
                                checkedIngredients = uiState.checkedIngredients,
                                onServingsChange = { onEvent(CookUiEvent.SetTargetServings(it)) },
                                onCheckChange = { ingredient, checked ->
                                    onEvent(CookUiEvent.ToggleIngredientChecked(ingredient, checked))
                                }
                            )
                        }
                    }

                    item {
                        CookSectionHeader(
                            title = "Equipment",
                            icon = Icons.Default.Build,
                            action = { onEvent(CookUiEvent.ToggleEquipmentExpanded) },
                            isExpanded = uiState.equipmentExpanded
                        )
                    }
                    item {
                        if (uiState.equipmentExpanded) {
                            EquipmentList(equipment = recipe.equipment)
                        }
                    }

                    item {
                        CookSectionHeader(
                            title = "Steps",
                            icon = Icons.Default.FormatListNumbered,
                            action = { onEvent(CookUiEvent.ToggleStepsExpanded) },
                            isExpanded = uiState.stepsExpanded
                        )
                    }
                    item {
                        if (uiState.stepsExpanded) {
                            StepsList(
                                steps = recipe.steps,
                                currentStepIndex = uiState.currentStepIndex,
                                timers = uiState.activeTimers,
                                onStepClick = { index -> onEvent(CookUiEvent.SetCurrentStep(index)) },
                                onTimerStart = { stepIndex, duration ->
                                    onEvent(CookUiEvent.StartTimer(stepIndex, duration))
                                },
                                onTimerCancel = { stepIndex ->
                                    onEvent(CookUiEvent.CancelTimer(stepIndex))
                                }
                            )
                        }
                    }

                    if (recipe.notes.isNotEmpty()) {
                        item {
                            CookSectionHeader(
                                title = "Notes",
                                icon = Icons.Default.NoteAlt,
                                action = { onEvent(CookUiEvent.ToggleNotesExpanded) },
                                isExpanded = uiState.notesExpanded
                            )
                        }
                        if (uiState.notesExpanded) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        recipe.notes.forEach { note ->
                                            Text(
                                                text = note,
                                                fontSize = 14.sp,
                                                color = ColorPalette.onSurfaceVariant,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        CookSectionHeader(
                            title = "Nutrition (per serving)",
                            icon = Icons.Default.LocalFireDepartment,
                            action = { onEvent(CookUiEvent.ToggleNutritionExpanded) },
                            isExpanded = uiState.nutritionExpanded
                        )
                    }
                    item {
                        if (uiState.nutritionExpanded) {
                            NutritionInfoCard(nutrition = recipe.nutrition)
                        }
                    }
                }
            }

            CookBottomBar(
                recipe = recipe,
                currentStepIndex = uiState.currentStepIndex,
                activeTimers = uiState.activeTimers,
                onPreviousStep = { onEvent(CookUiEvent.PreviousStep) },
                onNextStep = { onEvent(CookUiEvent.NextStep) },
                onTimerAction = { stepIndex, action ->
                    when (action) {
                        is CookViewModel.TimerAction.Start -> {
                            val mins = recipe.steps.getOrNull(stepIndex)?.durationMinutes ?: 0
                            onEvent(CookUiEvent.StartTimer(stepIndex, mins * 60))
                        }
                        is CookViewModel.TimerAction.Cancel -> {
                            onEvent(CookUiEvent.CancelTimer(stepIndex))
                        }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookAppBar(
    recipe: Recipe,
    onBackClick: () -> Unit,
    onToggleSave: () -> Unit = {}
) {
    TopAppBar(
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(
                text = recipe.title,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ColorPalette.onSurface
            )
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = ColorPalette.onSurface
                )
            }
        },
        actions = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onToggleSave) {
                    Icon(
                        if (recipe.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = if (recipe.isSaved) "Saved" else "Save recipe",
                        tint = if (recipe.isSaved) ColorPalette.primary else ColorPalette.onSurface
                    )
                }
                Icon(
                    Icons.Default.Timer,
                    contentDescription = "Total time",
                    tint = ColorPalette.onSurface,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    "${recipe.totalTimeMinutes} min",
                    fontSize = 14.sp,
                    color = ColorPalette.onSurface,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = ColorPalette.surfaceContainer,
            titleContentColor = ColorPalette.onSurface
        )
    )
}

@Composable
fun CookSectionHeader(
    title: String,
    icon: ImageVector,
    action: () -> Unit,
    isExpanded: Boolean
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(onClick = action),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = "", tint = ColorPalette.primary, modifier = Modifier.size(24.dp))
                Text(text = title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = ColorPalette.onSurface)
            }
            Icon(
                if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = ColorPalette.onSurfaceVariant
            )
        }
    }
}

@Composable
fun IngredientsList(
    ingredients: List<Ingredient>,
    servings: Int,
    targetServings: Int,
    checkedIngredients: Map<String, Boolean>,
    onServingsChange: (Int) -> Unit,
    onCheckChange: (Ingredient, Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Servings:", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = ColorPalette.onSurface)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(onClick = { onServingsChange(max(1, targetServings - 1)) }) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = "Decrease",
                            tint = ColorPalette.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = targetServings.toString(),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorPalette.onSurface,
                        modifier = Modifier
                            .width(40.dp)
                            .padding(horizontal = 8.dp)
                    )
                    Button(onClick = { onServingsChange(targetServings + 1) }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = "Increase",
                            tint = ColorPalette.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val safeServings = servings.coerceAtLeast(1)
                ingredients.forEach { ingredient ->
                    val adjustedAmount = ingredient.amount * targetServings / safeServings
                    val isChecked = checkedIngredients[ingredient.id] ?: false
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable { onCheckChange(ingredient, !isChecked) },
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { onCheckChange(ingredient, it) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = ColorPalette.primary,
                                uncheckedColor = ColorPalette.outline
                            )
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "$adjustedAmount ${ingredient.unit.abbreviation} ${ingredient.name}",
                                fontSize = 14.sp,
                                color = ColorPalette.onSurface,
                                fontWeight = if (ingredient.isOptional) FontWeight.Normal else FontWeight.Medium
                            )
                            val notes = ingredient.notes
                            if (notes != null) {
                                Text(
                                    text = "($notes)",
                                    fontSize = 12.sp,
                                    color = ColorPalette.onSurfaceVariant
                                )
                            }
                        }
                        if (ingredient.isOptional) {
                            AssistChip(
                                onClick = {},
                                label = { Text("Optional", fontSize = 10.sp, color = ColorPalette.onSurfaceVariant) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = ColorPalette.surfaceContainerHighest)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EquipmentList(equipment: List<Equipment>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            equipment.forEach { equip ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Build,
                        contentDescription = "",
                        tint = ColorPalette.primary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(text = equip.name, fontSize = 16.sp, color = ColorPalette.onSurface)
                }
            }
        }
    }
}

@Composable
fun StepsList(
    steps: List<RecipeStep>,
    currentStepIndex: Int,
    timers: Map<Int, Int>,
    onStepClick: (Int) -> Unit,
    onTimerStart: (Int, Int) -> Unit,
    onTimerCancel: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        steps.forEachIndexed { index, step ->
            val isCurrent = index == currentStepIndex
            val isCompleted = index < currentStepIndex
            val timerRemaining = timers[index]
            val durationMins = step.durationMinutes ?: 0

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onStepClick(index) },
                colors = CardDefaults.cardColors(
                    containerColor = if (isCurrent) ColorPalette.primaryContainer else ColorPalette.surfaceContainer
                ),
                elevation = if (isCurrent) CardDefaults.cardElevation(defaultElevation = 4.dp) else CardDefaults.cardElevation()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Step ${index + 1}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isCurrent) ColorPalette.onPrimaryContainer else ColorPalette.onSurfaceVariant
                            )
                            Text(
                                text = step.instruction,
                                fontSize = 16.sp,
                                color = if (isCurrent) ColorPalette.onPrimaryContainer else ColorPalette.onSurface,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        if (durationMins > 0) {
                            if (timerRemaining != null) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = formatTime(timerRemaining),
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (timerRemaining <= 10) ColorPalette.error else ColorPalette.primary,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Button(
                                        onClick = { onTimerCancel(index) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.errorContainer)
                                    ) {
                                        Text("Cancel", color = ColorPalette.onErrorContainer)
                                    }
                                }
                            } else if (isCompleted) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = ColorPalette.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "$durationMins:00",
                                        fontSize = 18.sp,
                                        color = ColorPalette.onSurfaceVariant,
                                        fontFamily = FontFamily.Monospace
                                    )
                                    Button(
                                        onClick = { onTimerStart(index, durationMins * 60) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.primary)
                                    ) {
                                        Text("Start", color = ColorPalette.onPrimary)
                                    }
                                }
                            }
                        } else if (isCompleted) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = "Completed",
                                tint = ColorPalette.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NutritionInfoCard(nutrition: NutritionInfo) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.LocalFireDepartment,
                    contentDescription = "",
                    tint = ColorPalette.error,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "${nutrition.calories} kcal",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColorPalette.onSurface
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyHorizontalGrid(
                rows = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    listOf(
                        MacroItem("Protein", "${nutrition.proteinGrams}g", Icons.Default.FitnessCenter, ColorPalette.tertiary),
                        MacroItem("Carbs", "${nutrition.carbsGrams}g", Icons.Default.Grain, ColorPalette.secondary),
                        MacroItem("Fat", "${nutrition.fatGrams}g", Icons.Default.OilBarrel, ColorPalette.primary),
                        MacroItem("Fiber", "${nutrition.fiberGrams}g", Icons.Default.Spa, ColorPalette.tertiary)
                    )
                ) { item ->
                    MacroItemCard(item)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                MicroItem("Sugar", "${nutrition.sugarGrams}g")
                MicroItem("Sodium", "${nutrition.sodiumMg}mg")
            }
        }
    }
}

@Composable
fun MacroItemCard(item: MacroItem) {
    Card(
        modifier = Modifier
            .width(140.dp)
            .height(80.dp),
        colors = CardDefaults.cardColors(containerColor = item.color.copy(alpha = 0.15f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(item.icon, contentDescription = "", tint = item.color, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = item.label, fontSize = 12.sp, color = item.color.copy(alpha = 0.8f))
            Text(text = item.value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = item.color)
        }
    }
}

data class MacroItem(
    val label: String,
    val value: String,
    val icon: ImageVector,
    val color: Color
)

@Composable
fun MicroItem(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = label, fontSize = 11.sp, color = ColorPalette.onSurfaceVariant)
        Text(text = value, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = ColorPalette.onSurface)
    }
}

@Composable
fun CookBottomBar(
    recipe: Recipe,
    currentStepIndex: Int,
    activeTimers: Map<Int, Int>,
    onPreviousStep: () -> Unit,
    onNextStep: () -> Unit,
    onTimerAction: (Int, CookViewModel.TimerAction) -> Unit
) {
    val hasActiveTimer = activeTimers.isNotEmpty()
    val currentStep = recipe.steps.getOrNull(currentStepIndex)
    val currentStepTimer = currentStep?.let { activeTimers[currentStepIndex] }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp)
            .background(ColorPalette.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (hasActiveTimer && currentStepTimer != null) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Step ${currentStepIndex + 1} Timer", fontSize = 12.sp, color = ColorPalette.onSurfaceVariant)
                    Text(
                        formatTime(currentStepTimer),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorPalette.primary,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Button(
                    onClick = { onTimerAction(currentStepIndex, CookViewModel.TimerAction.Cancel) },
                    colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.errorContainer)
                ) {
                    Text("Cancel Timer", color = ColorPalette.onErrorContainer)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onPreviousStep, enabled = currentStepIndex > 0) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Previous",
                        tint = ColorPalette.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Previous", color = ColorPalette.onSurface)
                }
                Text(
                    "${if (recipe.steps.isEmpty()) 0 else currentStepIndex + 1} / ${recipe.steps.size}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = ColorPalette.onSurface
                )
                Button(onClick = onNextStep, enabled = currentStepIndex < recipe.steps.size - 1) {
                    Text("Next", color = ColorPalette.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Next",
                        tint = ColorPalette.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

fun formatTime(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format("%02d:%02d", mins, secs)
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun CookScreenPreview() {
    AnnavoTheme {
        val sampleRecipe = Recipe(
            id = "1",
            title = "Lemon Garlic Salmon",
            description = "Pan-seared salmon with bright lemon butter.",
            imageUrl = null,
            prepTimeMinutes = 5,
            cookTimeMinutes = 12,
            servings = 2,
            ingredients = listOf(
                Ingredient("1", "Salmon Fillet", 300.0, MeasurementUnit.GRAM),
                Ingredient("2", "Olive Oil", 1.0, MeasurementUnit.TABLESPOON)
            ),
            steps = listOf(
                RecipeStep(1, "Season salmon with salt and pepper.", durationMinutes = 2),
                RecipeStep(2, "Sear skin-side down until crisp.", durationMinutes = 5)
            ),
            tags = emptyList(),
            nutrition = NutritionInfo(420, 34.0, 2.0, 30.0, 0.0, 0.5, 390),
            equipment = listOf(Equipment.SAUTE_PAN, Equipment.SPATULA),
            source = RecipeSource.USER_CREATED,
            createdAt = 0L,
            updatedAt = 0L
        )
        CookScreenContent(
            recipe = sampleRecipe,
            uiState = CookUiState(recipe = sampleRecipe, targetServings = 2)
        )
    }
}
