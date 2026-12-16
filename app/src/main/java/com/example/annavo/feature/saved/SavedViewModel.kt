package com.example.annavo.feature.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.core.Result
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.RecipeRepository
import com.example.annavo.domain.usecase.recipe.DeleteRecipeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SavedViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val deleteRecipeUseCase: DeleteRecipeUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SavedUiState())
    val uiState: StateFlow<SavedUiState> = _uiState.asStateFlow()

    private fun currentUserId(): String = authRepository.currentUser?.uid ?: "guest"

    init {
        observeSavedRecipes()
        refreshSavedRecipes()
    }

    fun onEvent(event: SavedUiEvent) {
        when (event) {
            is SavedUiEvent.OpenRecipe -> Unit
            is SavedUiEvent.ShowRecipeOptions -> Unit
            is SavedUiEvent.UnsaveRecipe -> unsaveRecipe(event.recipe)
        }
    }

    private fun observeSavedRecipes() {
        recipeRepository.observeSavedRecipes(currentUserId())
            .onEach { result ->
                _uiState.update { current ->
                    when (result) {
                        is Result.Success -> current.copy(
                            isLoading = false,
                            savedRecipes = result.value,
                            error = null
                        )
                        is Result.Failure -> current.copy(
                            isLoading = false,
                            error = result.error.toException().message
                        )
                    }
                }
            }
            .launchIn(viewModelScope)
    }

    private fun refreshSavedRecipes() {
        val uid = authRepository.currentUser?.uid ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val result = recipeRepository.getSavedRecipes(uid)
            _uiState.update { current ->
                when (result) {
                    is Result.Success -> current.copy(
                        isLoading = false,
                        savedRecipes = result.value,
                        error = null
                    )
                    is Result.Failure -> current.copy(
                        isLoading = false,
                        error = result.error.toException().message
                    )
                }
            }
        }
    }

    private fun unsaveRecipe(recipe: Recipe) {
        viewModelScope.launch {
            deleteRecipeUseCase.execute(recipe.id, currentUserId())
            _uiState.update { current ->
                current.copy(savedRecipes = current.savedRecipes.filter { it.id != recipe.id })
            }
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
