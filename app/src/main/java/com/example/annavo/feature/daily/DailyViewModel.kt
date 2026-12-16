package com.example.annavo.feature.daily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.core.Result
import com.example.annavo.domain.model.DefaultKitchenCatalog
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.Equipment
import com.example.annavo.domain.model.KitchenCategory
import com.example.annavo.domain.model.KitchenEquipmentItem
import com.example.annavo.domain.model.KitchenItem
import com.example.annavo.domain.model.MealType
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.Unit as MeasurementUnit
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.KitchenRepository
import com.example.annavo.domain.repository.RecipeRepository
import com.example.annavo.domain.repository.UserProfileRepository
import com.example.annavo.domain.usecase.GenerateRecipesUseCase
import com.example.annavo.domain.usecase.GenerationRequest
import com.example.annavo.domain.usecase.MealType as RequestMealType
import com.example.annavo.domain.usecase.RankedRecipe
import com.example.annavo.domain.usecase.recipe.SaveRecipeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class DailyViewModel @Inject constructor(
    private val generateRecipesUseCase: GenerateRecipesUseCase,
    private val userProfileRepository: UserProfileRepository,
    private val kitchenRepository: KitchenRepository,
    private val recipeRepository: RecipeRepository,
    private val saveRecipeUseCase: SaveRecipeUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DailyUiState())
    val uiState: StateFlow<DailyUiState> = _uiState.asStateFlow()

    private var profileObserverJob: Job? = null

    private fun currentUserId(): String = authRepository.currentUser?.uid ?: "guest"

    init {
        loadUserDefaults()
        authRepository.observeAuthState()
            .onEach { loadUserDefaults() }
            .launchIn(viewModelScope)
    }

    private fun loadUserDefaults() {
        val uidForObserver = authRepository.currentUser?.uid
        profileObserverJob?.cancel()
        if (uidForObserver != null) {
            profileObserverJob = userProfileRepository.observeProfile(uidForObserver)
                .onEach { result ->
                    val observed = (result as? Result.Success)?.value ?: return@onEach
                    if (observed.preferredCuisines.isNotEmpty() || observed.displayName.isNotBlank()) {
                        _uiState.update { state ->
                            state.copy(
                                caloriesTarget = observed.nutritionGoals.dailyCalories.div(3).toString(),
                                proteinTarget = observed.nutritionGoals.proteinGrams.div(3).toInt().toString(),
                                carbsTarget = observed.nutritionGoals.carbsGrams.div(3).toInt().toString(),
                                fatTarget = observed.nutritionGoals.fatGrams.div(3).toInt().toString(),
                                userCuisines = observed.preferredCuisines.ifEmpty { state.userCuisines },
                                userDietType = observed.dietType,
                                userAllergens = observed.allergies
                            )
                        }
                    }
                }
                .launchIn(viewModelScope)
        }

        viewModelScope.launch {
            val authUser = authRepository.currentUser
            val uid = authUser?.uid ?: "guest"
            val isGuest = authUser?.isAnonymous != false
            val profile = (userProfileRepository.getProfile(uid) as? Result.Success)?.value
            val kitchen = (kitchenRepository.getInventory(uid) as? Result.Success)?.value
            val guestUsed = if (authUser?.isAnonymous == true) {
                (recipeRepository.getGuestGenerationsCount(authUser.uid) as? Result.Success)?.value ?: 0
            } else {
                0
            }

            _uiState.update { state ->
                val availableIngredients = kitchen?.items?.map { it.name }.orEmpty()
                state.copy(
                    caloriesTarget = profile?.nutritionGoals?.dailyCalories?.div(3)?.toString() ?: "600",
                    proteinTarget = profile?.nutritionGoals?.proteinGrams?.div(3)?.toInt()?.toString() ?: "35",
                    carbsTarget = profile?.nutritionGoals?.carbsGrams?.div(3)?.toInt()?.toString() ?: "60",
                    fatTarget = profile?.nutritionGoals?.fatGrams?.div(3)?.toInt()?.toString() ?: "20",
                    selectedIngredients = if (state.selectedIngredients.isEmpty()) availableIngredients else state.selectedIngredients,
                    savedEquipment = kitchen?.equipment ?: DefaultKitchenCatalog.equipment,
                    savedStaples = kitchen?.staples?.map { it.name } ?: DefaultKitchenCatalog.staples.map { it.name },
                    userCuisines = profile?.preferredCuisines ?: setOf("Indian"),
                    userDietType = profile?.dietType,
                    userAllergens = profile?.allergies ?: emptySet(),
                    isGuest = isGuest,
                    guestGenerationsUsed = guestUsed,
                    error = if (!isGuest && state.isGuestLimitReached) null else state.error
                )
            }
        }
    }

    fun onEvent(event: DailyUiEvent) {
        when (event) {
            is DailyUiEvent.UpdateCraving -> _uiState.update { it.copy(craving = event.craving) }
            is DailyUiEvent.SetServings -> _uiState.update { it.copy(servings = event.servings.coerceIn(1, 10)) }
            is DailyUiEvent.UpdateIngredientInput -> _uiState.update { it.copy(ingredientInput = event.input) }
            is DailyUiEvent.AddIngredient -> addIngredient(event.name)
            is DailyUiEvent.RemoveIngredient -> _uiState.update {
                it.copy(selectedIngredients = it.selectedIngredients.filterNot { ing -> ing.equals(event.name, ignoreCase = true) })
            }
            is DailyUiEvent.SetMaxExtras -> _uiState.update { it.copy(maxExtraIngredients = event.count.coerceIn(0, 3)) }
            is DailyUiEvent.ToggleNutritionTargets -> _uiState.update { it.copy(useNutritionTargets = !it.useNutritionTargets) }
            is DailyUiEvent.UpdateCalories -> _uiState.update { it.copy(caloriesTarget = event.value) }
            is DailyUiEvent.UpdateProtein -> _uiState.update { it.copy(proteinTarget = event.value) }
            is DailyUiEvent.UpdateCarbs -> _uiState.update { it.copy(carbsTarget = event.value) }
            is DailyUiEvent.UpdateFat -> _uiState.update { it.copy(fatTarget = event.value) }
            is DailyUiEvent.SetMealType -> _uiState.update { it.copy(selectedMealType = event.mealType) }
            is DailyUiEvent.GenerateRecipes -> generateRecipes()
            is DailyUiEvent.Refresh -> generateRecipes()
            is DailyUiEvent.OpenRecipe -> Unit
            is DailyUiEvent.ToggleSave -> toggleSave(event.recipe)
            is DailyUiEvent.FlagRecipe -> flagRecipe(event.recipe, event.reason)
        }
    }

    private fun addIngredient(rawName: String) {
        val cleaned = rawName.trim()
        if (cleaned.isEmpty()) return
        _uiState.update { state ->
            val updated = if (state.selectedIngredients.any { it.equals(cleaned, ignoreCase = true) }) {
                state.selectedIngredients
            } else {
                state.selectedIngredients + cleaned
            }
            state.copy(selectedIngredients = updated, ingredientInput = "")
        }
    }

    private fun generateRecipes() {
        val state = _uiState.value
        _uiState.update { it.copy(isLoading = true, error = null, statusMessage = null) }

        viewModelScope.launch {
            val authUser = authRepository.currentUser
            val uid = authUser?.uid ?: "guest"
            val isGuest = authUser?.isAnonymous != false

            if (isGuest) {
                val remoteCount = if (authUser?.isAnonymous == true) {
                    (recipeRepository.getGuestGenerationsCount(authUser.uid) as? Result.Success)?.value
                } else null
                val usedCount = maxOf(state.guestGenerationsUsed, remoteCount ?: 0)
                if (usedCount >= DailyUiState.MAX_GUEST_GENERATIONS) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isGuest = true,
                            guestGenerationsUsed = usedCount,
                            error = "You've reached the guest limit of ${DailyUiState.MAX_GUEST_GENERATIONS} AI recipe generations. Sign up or sign in with Google to unlock unlimited generations and keep your saved data."
                        )
                    }
                    return@launch
                }
            }
            val requestMealType = RequestMealType.entries.firstOrNull {
                it.name == state.selectedMealType.name
            } ?: RequestMealType.ANY

            val ingredients = state.selectedIngredients.map { name ->
                KitchenItem(
                    id = UUID.randomUUID().toString(),
                    name = name,
                    quantity = 500.0,
                    unit = MeasurementUnit.GRAM,
                    category = KitchenCategory.PRODUCE
                )
            }

            val availableEquipEnums = mapEquipmentToEnums(state.savedEquipment.filter { it.available })
            val goals = if (state.useNutritionTargets) {
                NutritionGoals(
                    dailyCalories = (state.caloriesTarget.toIntOrNull() ?: 600) * 3,
                    proteinGrams = (state.proteinTarget.toDoubleOrNull() ?: 35.0) * 3,
                    carbsGrams = (state.carbsTarget.toDoubleOrNull() ?: 60.0) * 3,
                    fatGrams = (state.fatTarget.toDoubleOrNull() ?: 20.0) * 3,
                    fiberGrams = 25.0,
                    sugarGramsMax = 50.0,
                    sodiumMgMax = 2300
                )
            } else {
                NutritionGoals.default()
            }

            val request = GenerationRequest(
                userId = uid,
                craving = state.craving.trim(),
                mealType = requestMealType,
                cuisinePreferences = state.userCuisines,
                dietType = state.userDietType,
                availableIngredients = ingredients,
                availableStaples = state.savedStaples,
                maxExtraIngredients = state.maxExtraIngredients,
                servings = state.servings,
                nutritionGoals = goals,
                excludeAllergens = state.userAllergens,
                requireEquipment = availableEquipEnums,
                variationCount = 4
            )

            recipeRepository.saveGenerationSession(uid, request)

            when (val result = generateRecipesUseCase(request)) {
                is Result.Success -> {
                    val ranked = result.value
                    recipeRepository.cacheRecipes(ranked.map { it.recipe })
                    val updatedGuestCount = if (isGuest && ranked.isNotEmpty()) {
                        val remoteUpdated = if (authUser?.isAnonymous == true) {
                            (recipeRepository.incrementGuestGenerationCount(authUser.uid) as? Result.Success)?.value
                        } else null
                        maxOf(state.guestGenerationsUsed + 1, remoteUpdated ?: 0)
                    } else {
                        state.guestGenerationsUsed
                    }
                    _uiState.update {
                        it.copy(
                            rankedRecipes = ranked,
                            isLoading = false,
                            error = null,
                            guestGenerationsUsed = updatedGuestCount,
                            statusMessage = if (ranked.isEmpty()) {
                                "No recipes matched all kitchen, allergen, and ingredient constraints. Try adding an extra ingredient or broadening your ingredients."
                            } else {
                                null
                            }
                        )
                    }
                }
                is Result.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = result.error.toException().message
                                ?: "Could not generate recipes matching your constraints."
                        )
                    }
                }
            }
        }
    }

    private fun toggleSave(recipe: Recipe) {
        val uid = currentUserId()
        viewModelScope.launch {
            val saved = recipe.copy(isSaved = !recipe.isSaved)
            if (saved.isSaved) {
                saveRecipeUseCase.execute(saved, uid)
            } else {
                recipeRepository.deleteRecipe(recipe.id, uid)
            }
            _uiState.update { state ->
                state.copy(
                    rankedRecipes = state.rankedRecipes.map { ranked ->
                        if (ranked.recipe.id == recipe.id) ranked.copy(recipe = saved) else ranked
                    }
                )
            }
        }
    }

    private fun flagRecipe(recipe: Recipe, reason: String) {
        val uid = currentUserId()
        viewModelScope.launch {
            recipeRepository.flagRecipe(uid, recipe.id, reason)
            _uiState.update { it.copy(statusMessage = "Thanks—flagged \"${recipe.title}\" for review.") }
        }
    }

    private fun mapEquipmentToEnums(items: List<KitchenEquipmentItem>): Set<Equipment> {
        return items.mapNotNull { eq ->
            val lower = eq.name.lowercase()
            when {
                "oven" in lower && "dutch" !in lower -> Equipment.OVEN
                "stove" in lower || "induction" in lower -> Equipment.STOVE
                "microwave" in lower -> Equipment.MICROWAVE
                "blender" in lower || "mixer" in lower -> Equipment.BLENDER
                "air fryer" in lower -> Equipment.AIR_FRYER
                "pressure cooker" in lower -> Equipment.PRESSURE_COOKER
                "steamer" in lower -> Equipment.STEAMER
                "pan" in lower || "tawa" in lower || "kadhai" in lower || "wok" in lower -> Equipment.SAUTE_PAN
                "pot" in lower || "saucepan" in lower -> Equipment.SAUCE_PAN
                "dutch oven" in lower -> Equipment.DUTCH_OVEN
                "baking sheet" in lower -> Equipment.BAKING_SHEET
                "knife" in lower -> Equipment.KNIFE
                "board" in lower -> Equipment.CUTTING_BOARD
                "spatula" in lower || "ladle" in lower -> Equipment.SPATULA
                "whisk" in lower -> Equipment.WHISK
                "bowl" in lower -> Equipment.MIXING_BOWL
                "measuring" in lower -> Equipment.MEASURING_CUPS
                "grater" in lower -> Equipment.GRATER
                else -> null
            }
        }.toSet()
    }
}

sealed interface DailyUiEvent {
    data class UpdateCraving(val craving: String) : DailyUiEvent
    data class SetServings(val servings: Int) : DailyUiEvent
    data class UpdateIngredientInput(val input: String) : DailyUiEvent
    data class AddIngredient(val name: String) : DailyUiEvent
    data class RemoveIngredient(val name: String) : DailyUiEvent
    data class SetMaxExtras(val count: Int) : DailyUiEvent
    data object ToggleNutritionTargets : DailyUiEvent
    data class UpdateCalories(val value: String) : DailyUiEvent
    data class UpdateProtein(val value: String) : DailyUiEvent
    data class UpdateCarbs(val value: String) : DailyUiEvent
    data class UpdateFat(val value: String) : DailyUiEvent
    data class SetMealType(val mealType: MealType) : DailyUiEvent
    data object GenerateRecipes : DailyUiEvent
    data object Refresh : DailyUiEvent
    data class OpenRecipe(val recipe: Recipe) : DailyUiEvent
    data class ToggleSave(val recipe: Recipe) : DailyUiEvent
    data class FlagRecipe(val recipe: Recipe, val reason: String) : DailyUiEvent
}

data class DailyUiState(
    val craving: String = "",
    val servings: Int = 2,
    val ingredientInput: String = "",
    val selectedIngredients: List<String> = emptyList(),
    val maxExtraIngredients: Int = 1,
    val useNutritionTargets: Boolean = true,
    val caloriesTarget: String = "600",
    val proteinTarget: String = "35",
    val carbsTarget: String = "60",
    val fatTarget: String = "20",
    val selectedMealType: MealType = MealType.DINNER,
    val rankedRecipes: List<RankedRecipe> = emptyList(),
    val savedEquipment: List<KitchenEquipmentItem> = DefaultKitchenCatalog.equipment,
    val savedStaples: List<String> = DefaultKitchenCatalog.staples.map { it.name },
    val userCuisines: Set<String> = setOf("Indian"),
    val userDietType: DietType? = null,
    val userAllergens: Set<String> = emptySet(),
    val isGuest: Boolean = false,
    val guestGenerationsUsed: Int = 0,
    val isLoading: Boolean = false,
    val error: String? = null,
    val statusMessage: String? = null
) {
    val guestGenerationsRemaining: Int
        get() = (MAX_GUEST_GENERATIONS - guestGenerationsUsed).coerceAtLeast(0)

    val isGuestLimitReached: Boolean
        get() = isGuest && guestGenerationsUsed >= MAX_GUEST_GENERATIONS

    companion object {
        const val MAX_GUEST_GENERATIONS = 5
    }
    val ingredientSuggestions: List<String>
        get() {
            val q = ingredientInput.trim().lowercase()
            if (q.isEmpty()) return emptyList()
            return DefaultKitchenCatalog.bundledIngredients
                .filter { it.lowercase().contains(q) && selectedIngredients.none { s -> s.equals(it, ignoreCase = true) } }
                .take(5)
        }
}
