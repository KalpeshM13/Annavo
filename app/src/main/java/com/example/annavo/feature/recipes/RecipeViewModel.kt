package com.example.annavo.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeTag
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.usecase.GenerateRecipesUseCase
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.recipe.DeleteRecipeUseCase
import com.example.annavo.domain.usecase.recipe.GetRecipesUseCase
import com.example.annavo.domain.usecase.recipe.SaveRecipeUseCase
import com.example.annavo.domain.usecase.recipe.SearchRecipesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RecipeViewModel @Inject constructor(
    private val getRecipesUseCase: GetRecipesUseCase,
    private val searchRecipesUseCase: SearchRecipesUseCase,
    private val saveRecipeUseCase: SaveRecipeUseCase,
    private val deleteRecipeUseCase: DeleteRecipeUseCase,
    private val generateRecipesUseCase: GenerateRecipesUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecipeUiState())
    val uiState: StateFlow<RecipeUiState> = _uiState.asStateFlow()

    enum class SortOption(val displayName: String) {
        RECENT("Most Recent"),
        POPULAR("Most Popular"),
        TIME_ASC("Quickest First"),
        TIME_DESC("Longest First"),
        CALORIES_ASC("Lowest Calories"),
        CALORIES_DESC("Highest Calories"),
        RATING("Highest Rated"),
        ALPHABETICAL("A-Z")
    }

    sealed interface RecipeUiEvent {
        data class LoadRecipes(val forceRefresh: Boolean = false) : RecipeUiEvent
        data class SearchRecipes(val query: String) : RecipeUiEvent
        data class SetSearchQuery(val query: String) : RecipeUiEvent
        data class SetSortOption(val option: SortOption) : RecipeUiEvent
        data class AddFilter(val filter: String) : RecipeUiEvent
        data class RemoveFilter(val filter: String) : RecipeUiEvent
        data object ToggleFilter : RecipeUiEvent
        data object ToggleViewMode : RecipeUiEvent
        data object LoadMore : RecipeUiEvent
        data class SaveRecipe(val recipe: Recipe) : RecipeUiEvent
        data class DeleteRecipe(val recipeId: String) : RecipeUiEvent
        data class GenerateRecipes(val request: GenerationRequest) : RecipeUiEvent
        data class SelectRecipe(val recipe: Recipe) : RecipeUiEvent
        data object ClearError : RecipeUiEvent
    }

    data class RecipeUiState(
        val recipes: List<Recipe> = emptyList(),
        val searchQuery: String = "",
        val sortOption: SortOption = SortOption.RECENT,
        val activeFilters: List<String> = emptyList(),
        val isGridView: Boolean = false,
        val isLoading: Boolean = false,
        val isLoadingMore: Boolean = false,
        val error: String? = null,
        val lastLoadedOffset: Int = 0,
        val hasMore: Boolean = true
    ) {
        val filteredRecipes: List<Recipe>
            get() {
                var result = recipes

                if (searchQuery.isNotBlank()) {
                    val query = searchQuery.lowercase()
                    result = result.filter { recipe ->
                        recipe.title.lowercase().contains(query) ||
                            recipe.description.lowercase().contains(query) ||
                            recipe.ingredients.any { it.name.lowercase().contains(query) } ||
                            recipe.tags.any { it.displayName.lowercase().contains(query) }
                    }
                }

                activeFilters.forEach { filter ->
                    result = result.filter { recipe ->
                        when (filter) {
                            "vegetarian" -> RecipeTag.VEGETARIAN in recipe.tags
                            "vegan" -> RecipeTag.VEGAN in recipe.tags
                            "gluten-free" -> RecipeTag.GLUTEN_FREE in recipe.tags
                            "dairy-free" -> RecipeTag.DAIRY_FREE in recipe.tags
                            "quick" -> recipe.totalTimeMinutes <= 30
                            "healthy" -> recipe.nutrition.calories <= 500
                            "high-protein" -> recipe.nutrition.proteinGrams >= 20.0
                            "low-carb" -> recipe.nutrition.carbsGrams <= 30.0
                            "saved" -> recipe.isSaved
                            "generated" -> recipe.isGenerated
                            "daily" -> recipe.isDailyPick
                            else -> recipe.mealType?.name?.lowercase() == filter.lowercase()
                        }
                    }
                }

                result = result.sortedWith(
                    when (sortOption) {
                        SortOption.RECENT -> compareByDescending<Recipe> { it.createdAt }
                        SortOption.POPULAR -> compareByDescending<Recipe> { it.rating }
                        SortOption.TIME_ASC -> compareBy<Recipe> { it.totalTimeMinutes }
                        SortOption.TIME_DESC -> compareByDescending<Recipe> { it.totalTimeMinutes }
                        SortOption.CALORIES_ASC -> compareBy<Recipe> { it.nutrition.calories }
                        SortOption.CALORIES_DESC -> compareByDescending<Recipe> { it.nutrition.calories }
                        SortOption.RATING -> compareByDescending<Recipe> { it.rating }
                        SortOption.ALPHABETICAL -> compareBy<Recipe> { it.title.lowercase() }
                    }
                )

                return result
            }
    }

    init {
        loadRecipes()
    }

    fun onEvent(event: RecipeUiEvent) {
        when (event) {
            is RecipeUiEvent.LoadRecipes -> loadRecipes(event.forceRefresh)
            is RecipeUiEvent.SearchRecipes -> searchRecipes(event.query)
            is RecipeUiEvent.SetSearchQuery -> _uiState.update { it.copy(searchQuery = event.query) }
            is RecipeUiEvent.SetSortOption -> _uiState.update { it.copy(sortOption = event.option) }
            is RecipeUiEvent.AddFilter -> _uiState.update { it.copy(activeFilters = it.activeFilters + event.filter) }
            is RecipeUiEvent.RemoveFilter -> _uiState.update { it.copy(activeFilters = it.activeFilters - event.filter) }
            is RecipeUiEvent.ToggleFilter -> Unit
            is RecipeUiEvent.ToggleViewMode -> _uiState.update { it.copy(isGridView = !it.isGridView) }
            is RecipeUiEvent.LoadMore -> loadMore()
            is RecipeUiEvent.SaveRecipe -> saveRecipe(event.recipe)
            is RecipeUiEvent.DeleteRecipe -> deleteRecipe(event.recipeId)
            is RecipeUiEvent.GenerateRecipes -> generateRecipes(event.request)
            is RecipeUiEvent.SelectRecipe -> Unit
            is RecipeUiEvent.ClearError -> _uiState.update { it.copy(error = null) }
        }
    }

    private fun loadRecipes(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = getRecipesUseCase.execute(
                limit = 20,
                offset = if (forceRefresh) 0 else _uiState.value.lastLoadedOffset
            )
            result.onSuccess { recipes ->
                val currentRecipes = if (forceRefresh) emptyList() else _uiState.value.recipes
                _uiState.update {
                    it.copy(
                        recipes = currentRecipes + recipes,
                        isLoading = false,
                        lastLoadedOffset = (if (forceRefresh) 0 else it.lastLoadedOffset) + recipes.size,
                        hasMore = recipes.size >= 20,
                        error = null
                    )
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, error = error.toException().message) }
            }
        }
    }

    private fun searchRecipes(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(searchQuery = query, isLoading = true, error = null) }
            val result = searchRecipesUseCase.execute(query = query, limit = 20)
            result.onSuccess { recipes ->
                _uiState.update {
                    it.copy(
                        recipes = recipes,
                        isLoading = false,
                        lastLoadedOffset = recipes.size,
                        hasMore = recipes.size >= 20,
                        error = null
                    )
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, error = error.toException().message) }
            }
        }
    }

    private fun loadMore() {
        if (_uiState.value.isLoadingMore || !_uiState.value.hasMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val result = getRecipesUseCase.execute(
                limit = 20,
                offset = _uiState.value.lastLoadedOffset
            )
            result.onSuccess { recipes ->
                _uiState.update {
                    it.copy(
                        recipes = it.recipes + recipes,
                        isLoadingMore = false,
                        lastLoadedOffset = it.lastLoadedOffset + recipes.size,
                        hasMore = recipes.size >= 20
                    )
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoadingMore = false, error = error.toException().message) }
            }
        }
    }

    private fun saveRecipe(recipe: Recipe) {
        viewModelScope.launch {
            val uid = authRepository.currentUser?.uid ?: "guest"
            val result = saveRecipeUseCase.execute(recipe, uid)
            result.onSuccess {
                _uiState.update { state ->
                    val updated = state.recipes.map { r ->
                        if (r.id == recipe.id) r.copy(isSaved = true) else r
                    }
                    state.copy(recipes = updated)
                }
            }.onFailure { error ->
                _uiState.update { it.copy(error = "Failed to save recipe: ${error.toException().message}") }
            }
        }
    }

    private fun deleteRecipe(recipeId: String) {
        viewModelScope.launch {
            val uid = authRepository.currentUser?.uid ?: "guest"
            val result = deleteRecipeUseCase.execute(recipeId, uid)
            result.onSuccess {
                _uiState.update { state ->
                    state.copy(recipes = state.recipes.filter { it.id != recipeId })
                }
            }.onFailure { error ->
                _uiState.update { it.copy(error = "Failed to delete recipe: ${error.toException().message}") }
            }
        }
    }

    private fun generateRecipes(request: GenerationRequest) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val result = generateRecipesUseCase.execute(request)
            result.onSuccess { recipes ->
                _uiState.update { state ->
                    val updated = state.recipes + recipes
                    state.copy(
                        recipes = updated,
                        isLoading = false,
                        lastLoadedOffset = updated.size,
                        hasMore = recipes.size >= 20,
                        error = null
                    )
                }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, error = error.toException().message) }
            }
        }
    }
}
