package com.example.annavo.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.usecase.recipe.GetRecipesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SavedViewModel @Inject constructor(
    private val getRecipesUseCase: GetRecipesUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(SavedUiState())
    val uiState: StateFlow<SavedUiState> = _uiState.asStateFlow()

    init {
        loadSavedRecipes()
    }

    fun onEvent(event: SavedUiEvent) {
        when (event) {
            is SavedUiEvent.OpenRecipe -> Unit
            is SavedUiEvent.ShowRecipeOptions -> Unit
            is SavedUiEvent.UnsaveRecipe -> unsaveRecipe(event.recipe)
        }
    }

    private fun loadSavedRecipes() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = getRecipesUseCase.execute(limit = 100, offset = 0)
            _uiState.update { current ->
                current.copy(
                    isLoading = false,
                    savedRecipes = when (result) {
                        is Result.Success -> result.value.filter { it.isSaved }
                        is Result.Failure -> emptyList()
                    },
                    error = when (result) {
                        is Result.Success -> null
                        is Result.Failure -> result.error.toException().message
                    }
                )
            }
        }
    }

    private fun unsaveRecipe(recipe: Recipe) {
        _uiState.update { current ->
            current.copy(savedRecipes = current.savedRecipes.filter { it.id != recipe.id })
        }
    }
}

data class SavedUiState(
    val savedRecipes: List<Recipe> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed interface SavedUiEvent {
    data class OpenRecipe(val recipe: Recipe) : SavedUiEvent
    data class ShowRecipeOptions(val recipe: Recipe) : SavedUiEvent
    data class UnsaveRecipe(val recipe: Recipe) : SavedUiEvent
}
