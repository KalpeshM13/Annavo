package com.example.annavo.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.domain.model.CookingSkill
import com.example.annavo.domain.model.DefaultKitchenCatalog
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.DietaryPreferences
import com.example.annavo.domain.model.EquipmentCategory
import com.example.annavo.domain.model.KitchenEquipmentItem
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.PantryStaple
import com.example.annavo.domain.model.UserProfile
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.KitchenRepository
import com.example.annavo.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

enum class NutritionPreset(
    val displayName: String,
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
) {
    MAINTAIN("Maintain", 2000, 130, 220, 65),
    LOSE_FAT("Lose Fat", 1650, 145, 140, 52),
    BUILD_MUSCLE("Build Muscle", 2450, 175, 280, 72)
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
    private val kitchenRepository: KitchenRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun onEvent(event: OnboardingUiEvent) {
        when (event) {
            is OnboardingUiEvent.NextStep -> _uiState.update { it.copy(currentStep = (it.currentStep + 1).coerceAtMost(4)) }
            is OnboardingUiEvent.PreviousStep -> _uiState.update { it.copy(currentStep = (it.currentStep - 1).coerceAtLeast(1)) }
            is OnboardingUiEvent.SetRegion -> _uiState.update { it.copy(region = event.region) }
            is OnboardingUiEvent.ToggleCuisine -> _uiState.update {
                it.copy(
                    preferredCuisines = if (event.cuisine in it.preferredCuisines) {
                        it.preferredCuisines - event.cuisine
                    } else {
                        it.preferredCuisines + event.cuisine
                    }
                )
            }
            is OnboardingUiEvent.SetDietType -> _uiState.update { it.copy(dietType = event.dietType) }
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
            is OnboardingUiEvent.ToggleEquipment -> _uiState.update { state ->
                state.copy(
                    equipment = state.equipment.map { eq ->
                        if (eq.id == event.equipmentId) eq.copy(available = !eq.available) else eq
                    }
                )
            }
            is OnboardingUiEvent.AddCustomEquipment -> {
                val trimmed = event.name.trim()
                if (trimmed.isNotEmpty()) {
                    val custom = KitchenEquipmentItem(
                        id = "eq_custom_${UUID.randomUUID()}",
                        name = trimmed,
                        category = event.category,
                        available = true,
                        isCustom = true
                    )
                    _uiState.update { it.copy(equipment = it.equipment + custom) }
                }
            }
            is OnboardingUiEvent.ToggleStaple -> _uiState.update { state ->
                val exists = state.staples.any { it.name.equals(event.name, ignoreCase = true) }
                val updated = if (exists) {
                    state.staples.filterNot { it.name.equals(event.name, ignoreCase = true) }
                } else {
                    state.staples + PantryStaple("st_${UUID.randomUUID()}", event.name)
                }
                state.copy(staples = updated)
            }
            is OnboardingUiEvent.SelectNutritionPreset -> _uiState.update {
                it.copy(
                    selectedPreset = event.preset,
                    dailyCalories = event.preset.calories,
                    dailyProtein = event.preset.protein,
                    dailyCarbs = event.preset.carbs,
                    dailyFat = event.preset.fat
                )
            }
            is OnboardingUiEvent.AdjustGoal -> _uiState.update { current ->
                when (event.goal) {
                    "Daily Calories" -> current.copy(dailyCalories = (current.dailyCalories + event.delta).coerceAtLeast(800))
                    "Protein (g)" -> current.copy(dailyProtein = (current.dailyProtein + event.delta).coerceAtLeast(0))
                    "Carbs (g)" -> current.copy(dailyCarbs = (current.dailyCarbs + event.delta).coerceAtLeast(0))
                    "Fat (g)" -> current.copy(dailyFat = (current.dailyFat + event.delta).coerceAtLeast(0))
                    else -> current
                }
            }
            is OnboardingUiEvent.SetCookingSkill -> _uiState.update { it.copy(cookingSkill = event.skill) }
            is OnboardingUiEvent.Complete -> completeOnboarding()
        }
    }

    private fun completeOnboarding() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val state = _uiState.value
            val diets = state.dietaryPreferences + state.dietType
            val customRestrictions = buildSet {
                if (DietType.HALAL in diets) add("HALAL")
                if (DietType.KOSHER in diets) add("KOSHER")
                if (DietType.EGGETARIAN in diets) add("EGGETARIAN")
            }

            val authUser = authRepository.currentUser
            val uid = authUser?.uid ?: "guest"
            val profile = UserProfile(
                uid = uid,
                email = authUser?.email.orEmpty(),
                displayName = authUser?.displayName.orEmpty(),
                region = state.region,
                dietType = state.dietType,
                dietaryPreferences = DietaryPreferences(
                    isVegetarian = state.dietType == DietType.VEGETARIAN || DietType.VEGETARIAN in diets,
                    isVegan = state.dietType == DietType.VEGAN || DietType.VEGAN in diets,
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
                householdSize = 1,
                preferredCuisines = state.preferredCuisines.ifEmpty { setOf("Indian") }
            )

            val result = userProfileRepository.createProfile(profile)
            state.equipment.forEach { eq ->
                kitchenRepository.saveEquipmentItem(uid, eq)
            }
            state.staples.forEach { staple ->
                kitchenRepository.addStaple(uid, staple)
            }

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
    val region: String = "India",
    val preferredCuisines: Set<String> = setOf("Indian"),
    val dietType: DietType = DietType.VEGETARIAN,
    val dietaryPreferences: Set<DietType> = emptySet(),
    val allergiesInput: String = "",
    val equipment: List<KitchenEquipmentItem> = DefaultKitchenCatalog.equipment,
    val staples: List<PantryStaple> = DefaultKitchenCatalog.staples,
    val selectedPreset: NutritionPreset = NutritionPreset.MAINTAIN,
    val dailyCalories: Int = 2000,
    val dailyProtein: Int = 130,
    val dailyCarbs: Int = 220,
    val dailyFat: Int = 65,
    val cookingSkill: CookingSkill? = CookingSkill.BEGINNER,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isComplete: Boolean = false
)

sealed interface OnboardingUiEvent {
    data object NextStep : OnboardingUiEvent
    data object PreviousStep : OnboardingUiEvent
    data class SetRegion(val region: String) : OnboardingUiEvent
    data class ToggleCuisine(val cuisine: String) : OnboardingUiEvent
    data class SetDietType(val dietType: DietType) : OnboardingUiEvent
    data class ToggleDiet(val dietType: DietType) : OnboardingUiEvent
    data class UpdateAllergies(val allergies: String) : OnboardingUiEvent
    data class ToggleEquipment(val equipmentId: String) : OnboardingUiEvent
    data class AddCustomEquipment(val name: String, val category: EquipmentCategory) : OnboardingUiEvent
    data class ToggleStaple(val name: String) : OnboardingUiEvent
    data class SelectNutritionPreset(val preset: NutritionPreset) : OnboardingUiEvent
    data class AdjustGoal(val goal: String, val delta: Int) : OnboardingUiEvent
    data class SetCookingSkill(val skill: CookingSkill) : OnboardingUiEvent
    data object Complete : OnboardingUiEvent
}
