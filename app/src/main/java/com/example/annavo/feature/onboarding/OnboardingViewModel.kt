package com.example.annavo.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.core.uiDispatcher
import com.example.annavo.domain.model.CookingSkill
import com.example.annavo.domain.model.DietaryPreferences
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.UserProfile
import com.example.annavo.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DietType(val displayName: String) {
    VEGETARIAN("Vegetarian"),
    VEGAN("Vegan"),
    GLUTEN_FREE("Gluten-Free"),
    DAIRY_FREE("Dairy-Free"),
    KETO("Keto"),
    PALEO("Paleo"),
    HALAL("Halal"),
    KOSHER("Kosher")
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onEvent(event: OnboardingUiEvent) {
        when (event) {
            is OnboardingUiEvent.NextStep -> _uiState.update { it.copy(currentStep = it.currentStep + 1) }
            is OnboardingUiEvent.PreviousStep -> _uiState.update { it.copy(currentStep = it.currentStep - 1) }
            is OnboardingUiEvent.ToggleDiet -> _uiState.update {
                it.copy(
                    dietaryPreferences = if (event.dietType in it.dietaryPreferences) {
                        it.dietaryPreferences - event.dietType
                    } else {
                        it.dietaryPreferences + event.dietType
                    }
                )
            }
            is OnboardingUiEvent.UpdateAllergies -> _uiState.update { it.copy(allergiesInput = event.allergies) }
            is OnboardingUiEvent.AdjustGoal -> _uiState.update { current ->
                when (event.goal) {
                    "Daily Calories" -> current.copy(dailyCalories = (current.dailyCalories + event.delta).coerceAtLeast(100))
                    "Protein (g)" -> current.copy(dailyProtein = (current.dailyProtein + event.delta).coerceAtLeast(0))
                    "Carbs (g)" -> current.copy(dailyCarbs = (current.dailyCarbs + event.delta).coerceAtLeast(0))
                    "Fat (g)" -> current.copy(dailyFat = (current.dailyFat + event.delta).coerceAtLeast(0))
                    else -> current
                }
            }
            is OnboardingUiEvent.SetCookingSkill -> _uiState.update { it.copy(cookingSkill = event.skill) }
            is OnboardingUiEvent.SetHouseholdSize -> _uiState.update { it.copy(householdSize = event.size) }
            is OnboardingUiEvent.ToggleCuisine -> _uiState.update {
                it.copy(
                    preferredCuisines = if (event.cuisine in it.preferredCuisines) {
                        it.preferredCuisines - event.cuisine
                    } else {
                        it.preferredCuisines + event.cuisine
                    }
                )
            }
            is OnboardingUiEvent.Complete -> completeOnboarding()
        }
    }

    private fun completeOnboarding() {
        viewModelScope.launch(uiDispatcher) {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val state = _uiState.value
            val diets = state.dietaryPreferences
            val customRestrictions = buildSet {
                if (DietType.HALAL in diets) add("HALAL")
                if (DietType.KOSHER in diets) add("KOSHER")
            }

            val profile = UserProfile(
                uid = "current_user_id",
                email = "",
                displayName = "",
                dietaryPreferences = DietaryPreferences(
                    isVegetarian = DietType.VEGETARIAN in diets,
                    isVegan = DietType.VEGAN in diets,
                    isGlutenFree = DietType.GLUTEN_FREE in diets,
                    isDairyFree = DietType.DAIRY_FREE in diets,
                    isKeto = DietType.KETO in diets,
                    isPaleo = DietType.PALEO in diets,
                    customRestrictions = customRestrictions
                ),
                nutritionGoals = NutritionGoals(
                    dailyCalories = state.dailyCalories,
                    proteinGrams = state.dailyProtein.toDouble(),
                    carbsGrams = state.dailyCarbs.toDouble(),
                    fatGrams = state.dailyFat.toDouble(),
                    fiberGrams = 25.0,
                    sugarGramsMax = 50.0,
                    sodiumMgMax = 2300
                ),
                allergies = state.allergiesInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
                cookingSkill = state.cookingSkill ?: CookingSkill.BEGINNER,
                householdSize = state.householdSize,
                preferredCuisines = state.preferredCuisines
            )

            val result = userProfileRepository.createProfile(profile)
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false, isComplete = true) }
            }.onFailure { error ->
                _uiState.update { it.copy(isLoading = false, error = error.toException().message) }
            }
        }
    }
}

data class OnboardingUiState(
    val currentStep: Int = 1,
    val dietaryPreferences: Set<DietType> = emptySet(),
    val allergiesInput: String = "",
    val dailyCalories: Int = 2000,
    val dailyProtein: Int = 150,
    val dailyCarbs: Int = 250,
    val dailyFat: Int = 65,
    val cookingSkill: CookingSkill? = null,
    val householdSize: Int = 1,
    val preferredCuisines: Set<String> = emptySet(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val isComplete: Boolean = false
)

sealed interface OnboardingUiEvent {
    data object NextStep : OnboardingUiEvent
    data object PreviousStep : OnboardingUiEvent
    data class ToggleDiet(val dietType: DietType) : OnboardingUiEvent
    data class UpdateAllergies(val allergies: String) : OnboardingUiEvent
    data class AdjustGoal(val goal: String, val delta: Int) : OnboardingUiEvent
    data class SetCookingSkill(val skill: CookingSkill) : OnboardingUiEvent
    data class SetHouseholdSize(val size: Int) : OnboardingUiEvent
    data class ToggleCuisine(val cuisine: String) : OnboardingUiEvent
    data object Complete : OnboardingUiEvent
}
