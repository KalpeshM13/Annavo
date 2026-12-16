package com.example.annavo.feature.saved

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

@Composable
fun SavedScreen(
    viewModel: SavedViewModel = hiltViewModel(),
    onRecipeClick: (Recipe) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SavedScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onRecipeClick = onRecipeClick
    )
}

@Composable
fun SavedScreenContent(
    uiState: SavedUiState,
    onEvent: (SavedUiEvent) -> Unit = {},
    onRecipeClick: (Recipe) -> Unit = {}
) {
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            SavedAppBar()

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ColorPalette.primary)
                }
            } else if (uiState.savedRecipes.isEmpty()) {
                EmptySavedState()
            } else {
                SavedRecipesList(
                    recipes = uiState.savedRecipes,
                    onRecipeClick = {
                        onEvent(SavedUiEvent.OpenRecipe(it))
                        onRecipeClick(it)
                    },
                    onRecipeLongClick = { onEvent(SavedUiEvent.ShowRecipeOptions(it)) },
                    onUnsaveClick = { onEvent(SavedUiEvent.UnsaveRecipe(it)) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedAppBar() {
    TopAppBar(
        modifier = Modifier.fillMaxWidth(),
        title = {
            Text(
                text = "Saved Recipes",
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
}

@Composable
fun EmptySavedState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                Icons.Default.BookmarkBorder,
                contentDescription = "",
                tint = ColorPalette.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = "No saved recipes yet",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = ColorPalette.onSurfaceVariant
            )
            Text(
                text = "Tap the bookmark icon on any recipe to save it here",
                fontSize = 14.sp,
                color = ColorPalette.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

@Composable
fun SavedRecipesList(
    recipes: List<Recipe>,
    onRecipeClick: (Recipe) -> Unit,
    onRecipeLongClick: (Recipe) -> Unit,
    onUnsaveClick: (Recipe) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 100.dp)
    ) {
        items(recipes) { recipe ->
            SavedRecipeCard(
                recipe = recipe,
                onClick = { onRecipeClick(recipe) },
                onLongClick = { onRecipeLongClick(recipe) },
                onUnsaveClick = { onUnsaveClick(recipe) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun SavedRecipeCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onUnsaveClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = ColorPalette.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(ColorPalette.surfaceContainerHighest)
                ) {
                    Icon(
                        Icons.Default.Restaurant,
                        contentDescription = "",
                        tint = ColorPalette.onSurfaceVariant.copy(alpha = 0.3f),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(32.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = recipe.title,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ColorPalette.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(
                                    text = recipe.mealType?.displayName ?: "Meal",
                                    fontSize = 11.sp,
                                    color = ColorPalette.onPrimaryContainer,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = ColorPalette.primaryContainer
                            )
                        )
                        if (recipe.isGenerated) {
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = "AI Generated",
                                        fontSize = 11.sp,
                                        color = ColorPalette.onTertiaryContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ColorPalette.tertiaryContainer
                                )
                            )
                        }
                        if (recipe.isDailyPick) {
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = "Daily Pick",
                                        fontSize = 11.sp,
                                        color = ColorPalette.onSecondaryContainer,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = ColorPalette.secondaryContainer
                                )
                            )
                        }
                    }
                }

                IconButton(onClick = onUnsaveClick) {
                    Icon(
                        Icons.Default.Bookmark,
                        contentDescription = "Remove from saved",
                        tint = ColorPalette.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Timer,
                        contentDescription = "",
                        tint = ColorPalette.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${recipe.totalTimeMinutes} min",
                        fontSize = 12.sp,
                        color = ColorPalette.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.People,
                        contentDescription = "",
                        tint = ColorPalette.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${recipe.servings} servings",
                        fontSize = 12.sp,
                        color = ColorPalette.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.LocalFireDepartment,
                        contentDescription = "",
                        tint = ColorPalette.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${recipe.nutrition.calories} kcal",
                        fontSize = 12.sp,
                        color = ColorPalette.error,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun SavedScreenPreview() {
    AnnavoTheme {
        SavedScreenContent(
            uiState = SavedUiState(
                savedRecipes = listOf(
                    Recipe(
                        id = "1",
                        title = "Garlic Herb Grilled Chicken",
                        description = "Juicy grilled chicken breast with fresh herbs.",
                        imageUrl = null,
                        prepTimeMinutes = 10,
                        cookTimeMinutes = 15,
                        servings = 2,
                        ingredients = emptyList(),
                        steps = emptyList(),
                        tags = emptyList(),
                        nutrition = NutritionInfo(380, 42.0, 4.0, 20.0, 1.0, 1.0, 420),
                        equipment = emptyList(),
                        source = RecipeSource.USER_CREATED,
                        createdAt = 0L,
                        updatedAt = 0L,
                        isSaved = true,
                        mealType = MealType.DINNER
                    )
                )
            )
        )
    }
}
