package com.example.annavo.feature.daily

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette
import com.example.annavo.domain.model.MealType
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.domain.model.RecipeTag
import com.example.annavo.domain.usecase.RankedRecipe
import kotlin.math.roundToInt

@Composable
fun DailyScreen(
    viewModel: DailyViewModel = hiltViewModel(),
    onRecipeClick: (Recipe) -> Unit = {},
    onUpgradeGuestClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DailyScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onRecipeClick = onRecipeClick,
        onUpgradeGuestClick = onUpgradeGuestClick
    )
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DailyScreenContent(
    uiState: DailyUiState,
    onEvent: (DailyUiEvent) -> Unit = {},
    onRecipeClick: (Recipe) -> Unit = {},
    onUpgradeGuestClick: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "What's cooking today?",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = ColorPalette.onSurface
            )
            Text(
                text = "Recipes tailored to your saved kitchen, cuisines, and macros.",
                fontSize = 14.sp,
                color = ColorPalette.onSurfaceVariant
            )
        }

        if (uiState.isGuest) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (uiState.isGuestLimitReached) {
                            ColorPalette.errorContainer
                        } else {
                            ColorPalette.secondaryContainer
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (uiState.isGuestLimitReached) {
                                    "Guest AI limit reached (5/5 used)"
                                } else {
                                    "Guest Mode: ${uiState.guestGenerationsRemaining} of ${DailyUiState.MAX_GUEST_GENERATIONS} AI generations left"
                                },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (uiState.isGuestLimitReached) {
                                    ColorPalette.onErrorContainer
                                } else {
                                    ColorPalette.onSecondaryContainer
                                }
                            )
                            Text(
                                text = "Sign up or use Google to unlock unlimited recipes.",
                                fontSize = 12.sp,
                                color = if (uiState.isGuestLimitReached) {
                                    ColorPalette.onErrorContainer
                                } else {
                                    ColorPalette.onSecondaryContainer
                                }
                            )
                        }
                        TextButton(onClick = onUpgradeGuestClick) {
                            Text("Sign In", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TextField(
                        value = uiState.craving,
                        onValueChange = { onEvent(DailyUiEvent.UpdateCraving(it)) },
                        label = { Text("What's on your mind today? (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MealType.entries) { mealType ->
                            FilterChip(
                                selected = mealType == uiState.selectedMealType,
                                onClick = { onEvent(DailyUiEvent.SetMealType(mealType)) },
                                label = { Text(mealType.displayName) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Servings", fontWeight = FontWeight.Medium, color = ColorPalette.onSurface)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onEvent(DailyUiEvent.SetServings(uiState.servings - 1)) }) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease servings")
                            }
                            Text(
                                text = uiState.servings.toString(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = ColorPalette.onSurface
                            )
                            IconButton(onClick = { onEvent(DailyUiEvent.SetServings(uiState.servings + 1)) }) {
                                Icon(Icons.Default.Add, contentDescription = "Increase servings")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextField(
                            value = uiState.ingredientInput,
                            onValueChange = { onEvent(DailyUiEvent.UpdateIngredientInput(it)) },
                            label = { Text("Available ingredients today") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = { onEvent(DailyUiEvent.AddIngredient(uiState.ingredientInput)) },
                            enabled = uiState.ingredientInput.isNotBlank()
                        ) {
                            Text("Add")
                        }
                    }

                    if (uiState.ingredientSuggestions.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            uiState.ingredientSuggestions.forEach { suggestion ->
                                AssistChip(
                                    onClick = { onEvent(DailyUiEvent.AddIngredient(suggestion)) },
                                    label = { Text("+ $suggestion", fontSize = 12.sp) }
                                )
                            }
                        }
                    }

                    if (uiState.selectedIngredients.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            uiState.selectedIngredients.forEach { ing ->
                                InputChip(
                                    selected = true,
                                    onClick = { onEvent(DailyUiEvent.RemoveIngredient(ing)) },
                                    label = { Text(ing) },
                                    trailingIcon = {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                                    }
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Allow extra ingredients (0–3)", fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (0..3).forEach { count ->
                                FilterChip(
                                    selected = uiState.maxExtraIngredients == count,
                                    onClick = { onEvent(DailyUiEvent.SetMaxExtras(count)) },
                                    label = { Text(count.toString()) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Per-serving nutrition targets", fontWeight = FontWeight.Medium)
                        Switch(
                            checked = uiState.useNutritionTargets,
                            onCheckedChange = { onEvent(DailyUiEvent.ToggleNutritionTargets) }
                        )
                    }

                    if (uiState.useNutritionTargets) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TextField(
                                value = uiState.caloriesTarget,
                                onValueChange = { onEvent(DailyUiEvent.UpdateCalories(it)) },
                                label = { Text("kcal") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            TextField(
                                value = uiState.proteinTarget,
                                onValueChange = { onEvent(DailyUiEvent.UpdateProtein(it)) },
                                label = { Text("Pro(g)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            TextField(
                                value = uiState.carbsTarget,
                                onValueChange = { onEvent(DailyUiEvent.UpdateCarbs(it)) },
                                label = { Text("Carb(g)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            TextField(
                                value = uiState.fatTarget,
                                onValueChange = { onEvent(DailyUiEvent.UpdateFat(it)) },
                                label = { Text("Fat(g)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (uiState.isGuestLimitReached) {
                                onUpgradeGuestClick()
                            } else {
                                onEvent(DailyUiEvent.GenerateRecipes)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !uiState.isLoading
                    ) {
                        if (uiState.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = ColorPalette.onPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Generating & Verifying...")
                        } else if (uiState.isGuestLimitReached) {
                            Text("Sign In to Generate More Recipes", fontWeight = FontWeight.SemiBold)
                        } else {
                            Text("Generate Recipes", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        if (uiState.error != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = ColorPalette.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = ColorPalette.error)
                        Text(uiState.error, color = ColorPalette.onErrorContainer, fontSize = 14.sp)
                    }
                }
            }
        }

        if (uiState.statusMessage != null) {
            item {
                Text(uiState.statusMessage, color = ColorPalette.onSurfaceVariant, fontSize = 14.sp)
            }
        }

        items(uiState.rankedRecipes, key = { it.recipe.id }) { ranked ->
            DailyRecipeCard(
                rankedRecipe = ranked,
                onClick = {
                    onEvent(DailyUiEvent.OpenRecipe(ranked.recipe))
                    onRecipeClick(ranked.recipe)
                },
                onSave = { onEvent(DailyUiEvent.ToggleSave(ranked.recipe)) },
                onFlag = { onEvent(DailyUiEvent.FlagRecipe(ranked.recipe, "User flagged recipe")) }
            )
        }

        item {
            Text(
                text = "Safety note: Generated recipes are suggestions only. Always check ingredient labels for allergens. Not medical advice.",
                fontSize = 12.sp,
                color = ColorPalette.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyRecipeCard(
    rankedRecipe: RankedRecipe,
    onClick: () -> Unit,
    onSave: () -> Unit,
    onFlag: () -> Unit = {}
) {
    val recipe = rankedRecipe.recipe
    val fitPct = (rankedRecipe.score * 100).roundToInt().coerceIn(0, 100)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = recipe.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorPalette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = recipe.description,
                        fontSize = 13.sp,
                        color = ColorPalette.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row {
                    IconButton(onClick = onSave) {
                        Icon(
                            if (recipe.isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = if (recipe.isSaved) "Saved" else "Save",
                            tint = if (recipe.isSaved) ColorPalette.primary else ColorPalette.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onFlag) {
                        Icon(Icons.Default.Flag, contentDescription = "Flag recipe", tint = ColorPalette.onSurfaceVariant)
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                AssistChip(
                    onClick = {},
                    label = { Text("Fit $fitPct%", fontSize = 11.sp) },
                    colors = AssistChipDefaults.assistChipColors(containerColor = ColorPalette.primaryContainer)
                )
                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            if (recipe.nutritionVerified) "Verified macros" else "Estimated macros",
                            fontSize = 11.sp
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (recipe.nutritionVerified) ColorPalette.secondaryContainer else ColorPalette.tertiaryContainer
                    )
                )
                if (recipe.cuisine.isNotBlank()) {
                    AssistChip(onClick = {}, label = { Text(recipe.cuisine, fontSize = 11.sp) })
                }
            }

            if (recipe.missingIngredients.isNotEmpty()) {
                Text(
                    text = "Extra needed: ${recipe.missingIngredients.joinToString(", ")}",
                    fontSize = 12.sp,
                    color = ColorPalette.warning
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RecipeStatItem(Icons.Default.Timer, "${recipe.totalTimeMinutes} min")
                RecipeStatItem(Icons.Default.Restaurant, "${recipe.servings} servings")
                RecipeStatItem(Icons.Default.LocalFireDepartment, "${recipe.nutrition.calories} kcal")
                Text(
                    text = "P:${recipe.nutrition.proteinGrams}g C:${recipe.nutrition.carbsGrams}g F:${recipe.nutrition.fatGrams}g",
                    fontSize = 12.sp,
                    color = ColorPalette.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun RecipeStatItem(
    icon: ImageVector,
    value: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = "", tint = ColorPalette.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(value, fontSize = 12.sp, color = ColorPalette.onSurfaceVariant, fontWeight = FontWeight.Medium)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun DailyScreenPreview() {
    AnnavoTheme {
        val sample = Recipe(
            id = "1",
            title = "Palak Paneer Bhurji",
            description = "High-protein crumbled paneer sautéed with spinach and warm spices.",
            imageUrl = null,
            prepTimeMinutes = 10,
            cookTimeMinutes = 15,
            servings = 2,
            ingredients = emptyList(),
            steps = emptyList(),
            tags = listOf(RecipeTag.VEGETARIAN, RecipeTag.HIGH_PROTEIN),
            nutrition = NutritionInfo(420, 26.0, 12.0, 28.0, 4.0, 3.0, 380),
            equipment = emptyList(),
            source = RecipeSource.AI_GENERATED,
            createdAt = 0L,
            updatedAt = 0L,
            cuisine = "Indian",
            nutritionVerified = true
        )
        DailyScreenContent(
            uiState = DailyUiState(
                selectedIngredients = listOf("Paneer", "Spinach", "Tomato"),
                rankedRecipes = listOf(RankedRecipe(sample, 0.92, 0.95, 0.8, listOf("High protein")))
            )
        )
    }
}
