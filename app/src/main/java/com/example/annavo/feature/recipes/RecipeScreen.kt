package com.example.annavo.feature.recipes

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.domain.model.RecipeTag

@Composable
fun RecipeScreen(
    recipeId: String = "",
    viewModel: RecipeViewModel = hiltViewModel(),
    onCookClick: (Recipe) -> Unit = {},
    onRecipeClick: (Recipe) -> Unit = onCookClick,
    onRecipeLongClick: (Recipe) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RecipeScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onRecipeClick = onRecipeClick,
        onRecipeLongClick = onRecipeLongClick
    )
}

@Composable
fun RecipeScreenContent(
    uiState: RecipeViewModel.RecipeUiState,
    onEvent: (RecipeViewModel.RecipeUiEvent) -> Unit = {},
    onRecipeClick: (Recipe) -> Unit = {},
    onRecipeLongClick: (Recipe) -> Unit = {}
) {

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = uiState.searchQuery,
                        onValueChange = { onEvent(RecipeViewModel.RecipeUiEvent.SetSearchQuery(it)) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Search recipes...") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = "Search",
                                tint = ColorPalette.onSurfaceVariant
                            )
                        },
                        colors = TextFieldDefaults.colors(
                            unfocusedContainerColor = ColorPalette.surfaceContainer,
                            focusedContainerColor = ColorPalette.surfaceContainerHighest
                        )
                    )

                    Button(
                        onClick = { onEvent(RecipeViewModel.RecipeUiEvent.ToggleFilter) },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.surfaceContainer)
                    ) {
                        Icon(
                            Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = ColorPalette.primary
                        )
                    }
                }

                if (uiState.activeFilters.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        uiState.activeFilters.forEach { filter ->
                            AssistChip(
                                onClick = { onEvent(RecipeViewModel.RecipeUiEvent.RemoveFilter(filter)) },
                                label = { Text(filter, fontSize = 12.sp, color = ColorPalette.onPrimaryContainer) },
                                colors = AssistChipDefaults.assistChipColors(containerColor = ColorPalette.primaryContainer)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    var sortMenuExpanded by remember { mutableStateOf(false) }
                    Box {
                        Button(
                            onClick = { sortMenuExpanded = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.surfaceContainer)
                        ) {
                            Icon(
                                Icons.Default.Sort,
                                contentDescription = "Sort",
                                tint = ColorPalette.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                uiState.sortOption.displayName,
                                fontWeight = FontWeight.Medium,
                                color = ColorPalette.onSurface
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            RecipeViewModel.SortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.displayName) },
                                    onClick = {
                                        onEvent(RecipeViewModel.RecipeUiEvent.SetSortOption(option))
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onEvent(RecipeViewModel.RecipeUiEvent.ToggleViewMode) },
                        colors = ButtonDefaults.buttonColors(containerColor = ColorPalette.surfaceContainer)
                    ) {
                        Icon(
                            if (uiState.isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                            contentDescription = if (uiState.isGridView) "List view" else "Grid view",
                            tint = ColorPalette.onSurfaceVariant
                        )
                    }
                }
            }

            if (uiState.isLoading && uiState.recipes.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ColorPalette.primary)
                }
            } else if (uiState.error != null && uiState.recipes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = "Error",
                            tint = ColorPalette.error,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            uiState.error ?: "",
                            fontSize = 16.sp,
                            color = ColorPalette.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Button(onClick = { onEvent(RecipeViewModel.RecipeUiEvent.LoadRecipes()) }) {
                            Text("Retry")
                        }
                    }
                }
            } else if (uiState.filteredRecipes.isEmpty()) {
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
                            Icons.Default.RestaurantMenu,
                            contentDescription = "No recipes",
                            tint = ColorPalette.onSurfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = if (uiState.searchQuery.isNotEmpty()) {
                                "No recipes found for \"${uiState.searchQuery}\""
                            } else {
                                "No recipes available"
                            },
                            fontSize = 18.sp,
                            color = ColorPalette.onSurfaceVariant
                        )
                        Text(
                            text = "Try adjusting your search or filters",
                            fontSize = 14.sp,
                            color = ColorPalette.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            } else {
                if (uiState.isGridView) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 180.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        gridItems(uiState.filteredRecipes) { recipe ->
                            RecipeGridCard(
                                recipe = recipe,
                                onClick = { onRecipeClick(recipe) },
                                onLongClick = { onRecipeLongClick(recipe) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 80.dp)
                    ) {
                        items(uiState.filteredRecipes) { recipe ->
                            RecipeListCard(
                                recipe = recipe,
                                onClick = { onRecipeClick(recipe) },
                                onLongClick = { onRecipeLongClick(recipe) }
                            )
                        }
                    }
                }
            }

            if (uiState.isLoadingMore) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ColorPalette.primary)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecipeListCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ColorPalette.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (recipe.imageUrl != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ColorPalette.primaryContainer)
                    )
                } else {
                    Icon(
                        Icons.Default.RestaurantMenu,
                        contentDescription = "Recipe image",
                        tint = ColorPalette.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(40.dp)
                    )
                }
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
                Text(
                    text = recipe.description,
                    fontSize = 13.sp,
                    color = ColorPalette.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    recipe.tags.take(3).forEach { tag ->
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(tag.displayName, fontSize = 10.sp, color = ColorPalette.onSurfaceVariant)
                            },
                            colors = AssistChipDefaults.assistChipColors(containerColor = ColorPalette.surfaceContainerHighest)
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecipeStatItem(icon = Icons.Default.Timer, value = "${recipe.totalTimeMinutes} min")
                    RecipeStatItem(icon = Icons.Default.Restaurant, value = "${recipe.servings} servings")
                    RecipeStatItem(icon = Icons.Default.LocalFireDepartment, value = "${recipe.nutrition.calories} cal")
                    RecipeStatItem(icon = Icons.Default.Straighten, value = recipe.difficulty.name)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecipeGridCard(
    recipe: Recipe,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(240.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(containerColor = ColorPalette.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ColorPalette.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (recipe.imageUrl != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(ColorPalette.primaryContainer)
                    )
                } else {
                    Icon(
                        Icons.Default.RestaurantMenu,
                        contentDescription = "Recipe image",
                        tint = ColorPalette.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(48.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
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

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    recipe.tags.take(2).forEach { tag ->
                        AssistChip(
                            onClick = {},
                            label = {
                                Text(tag.displayName, fontSize = 10.sp, color = ColorPalette.onSurfaceVariant)
                            },
                            colors = AssistChipDefaults.assistChipColors(containerColor = ColorPalette.surfaceContainerHighest)
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RecipeStatItem(icon = Icons.Default.Timer, value = "${recipe.totalTimeMinutes} min")
                    RecipeStatItem(icon = Icons.Default.LocalFireDepartment, value = "${recipe.nutrition.calories} cal")
                    RecipeStatItem(icon = Icons.Default.Straighten, value = recipe.difficulty.name)
                }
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
fun RecipeScreenPreview() {
    AnnavoTheme {
        RecipeScreenContent(
            uiState = RecipeViewModel.RecipeUiState(
                recipes = listOf(
                    Recipe(
                        id = "1",
                        title = "Creamy Tomato Basil Pasta",
                        description = "Quick weeknight pasta with ripe tomatoes and fresh basil.",
                        imageUrl = null,
                        prepTimeMinutes = 10,
                        cookTimeMinutes = 20,
                        servings = 4,
                        ingredients = emptyList(),
                        steps = emptyList(),
                        tags = listOf(RecipeTag.VEGETARIAN, RecipeTag.QUICK),
                        nutrition = NutritionInfo(510, 16.0, 68.0, 18.0, 5.0, 8.0, 460),
                        equipment = emptyList(),
                        source = RecipeSource.USER_CREATED,
                        createdAt = 0L,
                        updatedAt = 0L
                    )
                )
            )
        )
    }
}
