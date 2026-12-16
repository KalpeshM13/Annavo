package com.example.annavo.feature.cook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.core.Result
import com.example.annavo.domain.model.Ingredient
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.RecipeRepository
import com.example.annavo.domain.usecase.recipe.SaveRecipeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

@HiltViewModel
class CookViewModel @Inject constructor(
    private val recipeRepository: RecipeRepository,
    private val saveRecipeUseCase: SaveRecipeUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CookUiState())
    val uiState: StateFlow<CookUiState> = _uiState.asStateFlow()

    private val activeTimers = ConcurrentHashMap<Int, TimerState>()
    private val timerJobs = ConcurrentHashMap<Int, Job>()

    fun setRecipe(recipe: Recipe) {
        _uiState.update {
            it.copy(
                recipe = recipe,
                targetServings = recipe.servings.coerceAtLeast(1),
                isLoading = false,
                error = null
            )
        }
    }

    fun loadRecipe(recipeId: String) {
        if (recipeId.isBlank()) return
        if (_uiState.value.recipe?.id == recipeId) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val result = recipeRepository.getRecipe(recipeId)) {
                is Result.Success -> setRecipe(result.value)
                is Result.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.error.toException().message)
                }
            }
        }
    }

    fun toggleSave() {
        val current = _uiState.value.recipe ?: return
        val uid = authRepository.currentUser?.uid ?: "guest"
        viewModelScope.launch {
            val updated = current.copy(isSaved = !current.isSaved)
            if (updated.isSaved) {
                saveRecipeUseCase.execute(updated, uid)
            }
            _uiState.update { it.copy(recipe = updated) }
        }
    }

    fun onEvent(event: CookUiEvent) {
        when (event) {
            is CookUiEvent.SetTargetServings -> {
                _uiState.update { it.copy(targetServings = event.servings.coerceAtLeast(1)) }
            }
            is CookUiEvent.ToggleIngredientChecked -> {
                _uiState.update { current ->
                    val newChecked = current.checkedIngredients.toMutableMap().apply {
                        put(event.ingredient.id, event.checked)
                    }
                    current.copy(checkedIngredients = newChecked)
                }
            }
            is CookUiEvent.ToggleIngredientsExpanded -> {
                _uiState.update { it.copy(ingredientsExpanded = !it.ingredientsExpanded) }
            }
            is CookUiEvent.ToggleEquipmentExpanded -> {
                _uiState.update { it.copy(equipmentExpanded = !it.equipmentExpanded) }
            }
            is CookUiEvent.ToggleStepsExpanded -> {
                _uiState.update { it.copy(stepsExpanded = !it.stepsExpanded) }
            }
            is CookUiEvent.ToggleNotesExpanded -> {
                _uiState.update { it.copy(notesExpanded = !it.notesExpanded) }
            }
            is CookUiEvent.ToggleNutritionExpanded -> {
                _uiState.update { it.copy(nutritionExpanded = !it.nutritionExpanded) }
            }
            is CookUiEvent.SetCurrentStep -> {
                _uiState.update { it.copy(currentStepIndex = event.index.coerceAtLeast(0)) }
            }
            is CookUiEvent.PreviousStep -> {
                _uiState.update { it.copy(currentStepIndex = (it.currentStepIndex - 1).coerceAtLeast(0)) }
            }
            is CookUiEvent.NextStep -> {
                _uiState.update { current ->
                    val maxIndex = ((current.recipe?.steps?.size ?: 1) - 1).coerceAtLeast(0)
                    current.copy(currentStepIndex = (current.currentStepIndex + 1).coerceAtMost(maxIndex))
                }
            }
            is CookUiEvent.StartTimer -> startTimer(event.stepIndex, event.durationSeconds)
            is CookUiEvent.CancelTimer -> cancelTimer(event.stepIndex)
            is CookUiEvent.TimerTick -> {
                _uiState.update { current ->
                    val newTimers = current.activeTimers.toMutableMap().apply {
                        put(event.stepIndex, event.remainingSeconds)
                    }
                    current.copy(activeTimers = newTimers)
                }
            }
        }
    }

    private fun startTimer(stepIndex: Int, durationSeconds: Int) {
        cancelTimer(stepIndex)

        val timerState = TimerState(durationSeconds, durationSeconds)
        activeTimers[stepIndex] = timerState

        _uiState.update { current ->
            current.copy(activeTimers = current.activeTimers + (stepIndex to durationSeconds))
        }

        val job = viewModelScope.launch {
            var remaining = durationSeconds
            while (remaining > 0 && isActive) {
                delay(1000)
                remaining--
                if (isActive) {
                    _uiState.update { current ->
                        current.copy(activeTimers = current.activeTimers + (stepIndex to remaining))
                    }
                }
            }
            if (isActive) {
                onTimerComplete(stepIndex)
            }
        }

        timerJobs[stepIndex] = job
    }

    private fun cancelTimer(stepIndex: Int) {
        timerJobs[stepIndex]?.cancel()
        timerJobs.remove(stepIndex)
        activeTimers.remove(stepIndex)

        _uiState.update { current ->
            val newTimers = current.activeTimers.toMutableMap().apply { remove(stepIndex) }
            current.copy(activeTimers = newTimers)
        }
    }

    private fun onTimerComplete(stepIndex: Int) {
        activeTimers.remove(stepIndex)
        timerJobs.remove(stepIndex)

        _uiState.update { current ->
            val newTimers = current.activeTimers.toMutableMap().apply { remove(stepIndex) }
            current.copy(activeTimers = newTimers)
        }
    }

    override fun onCleared() {
        timerJobs.values.forEach { it.cancel() }
        super.onCleared()
    }

    sealed interface TimerAction {
        data class Start(val durationSeconds: Int) : TimerAction
        data object Cancel : TimerAction
    }

    private data class TimerState(
        val totalSeconds: Int,
        var remainingSeconds: Int
    )
}

data class CookUiState(
    val recipe: Recipe? = null,
    val targetServings: Int = 4,
    val ingredientsExpanded: Boolean = true,
    val equipmentExpanded: Boolean = false,
    val stepsExpanded: Boolean = true,
    val notesExpanded: Boolean = false,
    val nutritionExpanded: Boolean = false,
    val currentStepIndex: Int = 0,
    val checkedIngredients: Map<String, Boolean> = emptyMap(),
    val activeTimers: Map<Int, Int> = emptyMap(),
    val isLoading: Boolean = false,
    val error: String? = null
)

sealed interface CookUiEvent {
    data class SetTargetServings(val servings: Int) : CookUiEvent
    data class ToggleIngredientChecked(val ingredient: Ingredient, val checked: Boolean) : CookUiEvent
    data object ToggleIngredientsExpanded : CookUiEvent
    data object ToggleEquipmentExpanded : CookUiEvent
    data object ToggleStepsExpanded : CookUiEvent
    data object ToggleNotesExpanded : CookUiEvent
    data object ToggleNutritionExpanded : CookUiEvent
    data class SetCurrentStep(val index: Int) : CookUiEvent
    data object PreviousStep : CookUiEvent
    data object NextStep : CookUiEvent
    data class StartTimer(val stepIndex: Int, val durationSeconds: Int) : CookUiEvent
    data class CancelTimer(val stepIndex: Int) : CookUiEvent
    data class TimerTick(val stepIndex: Int, val remainingSeconds: Int) : CookUiEvent
}
