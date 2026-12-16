package com.example.annavo.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.core.Result
import com.example.annavo.core.preferences.AppPreferences
import com.example.annavo.domain.model.CookingSkill
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.DietaryPreferences
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.UserProfile
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.KitchenRepository
import com.example.annavo.domain.repository.UserProfileRepository
import com.example.annavo.domain.usecase.userprofile.GetUserProfileUseCase
import com.example.annavo.domain.usecase.userprofile.SaveUserProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class DietaryRestriction(
    val displayName: String,
    val description: String,
    val icon: ImageVector
) {
    VEGETARIAN("Vegetarian", "No meat or seafood", Icons.Default.Spa),
    VEGAN("Vegan", "No animal products", Icons.Default.Spa),
    GLUTEN_FREE("Gluten-Free", "No wheat, barley, or rye", Icons.Default.RestaurantMenu),
    DAIRY_FREE("Dairy-Free", "No milk or dairy products", Icons.Default.RestaurantMenu),
    NUT_FREE("Nut-Free", "No peanuts or tree nuts", Icons.Default.RestaurantMenu),
    LOW_CARB("Low Carb", "Reduced carbohydrate intake", Icons.Default.Restaurant),
    KETO("Keto", "High-fat, very low-carb", Icons.Default.Restaurant),
    PALEO("Paleo", "Whole foods focused", Icons.Default.Restaurant)
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getUserProfileUseCase: GetUserProfileUseCase,
    private val saveUserProfileUseCase: SaveUserProfileUseCase,
    private val userProfileRepository: UserProfileRepository,
    private val kitchenRepository: KitchenRepository,
    private val authRepository: AuthRepository,
    private val appPreferences: AppPreferences
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            notificationsEnabled = appPreferences.notificationsEnabled.value,
            darkModeEnabled = appPreferences.darkModeEnabled.value,
            dailyRecipeEnabled = appPreferences.dailyRecipeEnabled.value,
            timerAlertsEnabled = appPreferences.timerAlertsEnabled.value
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadUserProfile()
        authRepository.observeAuthState()
            .onEach { loadUserProfile() }
            .launchIn(viewModelScope)
    }

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.OnItemClick -> handleItemClick(event.item)
            is SettingsUiEvent.ToggleSetting -> toggleSetting(event.settingKey, event.enabled)
            is SettingsUiEvent.ChangeDietaryPreference -> changeDietaryPreference(event.preference, event.enabled)
            is SettingsUiEvent.ChangeCookingSkill -> changeCookingSkill(event.skill)
            is SettingsUiEvent.SaveProfileEdits -> saveProfileEdits(event)
            is SettingsUiEvent.SyncData -> syncData()
            is SettingsUiEvent.Logout -> logout()
            is SettingsUiEvent.DeleteAccount -> deleteAccount()
            is SettingsUiEvent.DismissDialogs -> _uiState.update {
                it.copy(showDeleteDialog = false, showEditProfileDialog = false, infoDialogTitle = null, infoDialogBody = null)
            }
            is SettingsUiEvent.ClearMessage -> _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
            is SettingsUiEvent.ConsumeUpgradeRequest -> _uiState.update { it.copy(requestUpgradeAccount = false) }
        }
    }

    fun dismissDeleteDialog() = onEvent(SettingsUiEvent.DismissDialogs)

    private fun logout() {
        viewModelScope.launch {
            val result = authRepository.signOut()
            result.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.toException().message ?: "Failed to sign out") }
            }
        }
    }

    private fun deleteAccount() {
        _uiState.update { it.copy(showDeleteDialog = false, isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val uid = authRepository.currentUser?.uid
            if (uid != null) {
                userProfileRepository.deleteProfile(uid)
            }
            val result = authRepository.deleteAccount()
            result.onSuccess {
                _uiState.update { it.copy(isLoading = false) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.toException().message
                            ?: "Please sign out and sign in again before deleting your account."
                    )
                }
            }
        }
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            val authUser = authRepository.currentUser
            val uid = authUser?.uid ?: "guest"
            val isGuest = authUser?.isAnonymous != false
            val fallbackProfile = UserProfile(
                uid = uid,
                email = authUser?.email.orEmpty(),
                displayName = when {
                    !authUser?.displayName.isNullOrBlank() -> authUser.displayName.orEmpty()
                    isGuest -> "Guest Chef"
                    else -> "Chef"
                },
                dietaryPreferences = DietaryPreferences(),
                nutritionGoals = NutritionGoals.default(),
                cookingSkill = CookingSkill.INTERMEDIATE,
                allergies = emptySet(),
                preferredCuisines = setOf("Indian")
            )
            val profile = if (authUser != null) {
                getUserProfileUseCase(GetUserProfileUseCase.Request(uid)).getOrElse { fallbackProfile }
            } else {
                fallbackProfile
            }
            rebuildState(profile = profile, isGuest = isGuest)
        }
    }

    private fun rebuildState(profile: UserProfile, isGuest: Boolean) {
        _uiState.update { state ->
            state.copy(
                userProfile = profile,
                isGuest = isGuest,
                sections = buildSettingsSections(
                    profile = profile,
                    isGuest = isGuest,
                    notificationsEnabled = state.notificationsEnabled,
                    darkModeEnabled = state.darkModeEnabled,
                    dailyRecipeEnabled = state.dailyRecipeEnabled,
                    timerAlertsEnabled = state.timerAlertsEnabled
                )
            )
        }
    }

    private fun buildSettingsSections(
        profile: UserProfile,
        isGuest: Boolean,
        notificationsEnabled: Boolean,
        darkModeEnabled: Boolean,
        dailyRecipeEnabled: Boolean,
        timerAlertsEnabled: Boolean
    ): List<SettingsUiState.Section> {
        val accountItems = buildList {
            if (isGuest) {
                add(
                    SettingsUiState.SettingItem(
                        id = "upgrade_account",
                        title = "Sign In / Link Account",
                        subtitle = "Keep your recipes & unlock unlimited AI generations",
                        icon = Icons.Default.Upgrade,
                        type = SettingsUiState.SettingType.Navigation
                    )
                )
            }
            add(
                SettingsUiState.SettingItem(
                    id = "profile",
                    title = "Edit Profile & Targets",
                    subtitle = "${profile.displayName.ifBlank { "Chef" }} • ${profile.dietType.displayName} • ${profile.nutritionGoals.dailyCalories} kcal/day",
                    icon = Icons.Default.Person,
                    type = SettingsUiState.SettingType.Navigation
                )
            )
            add(
                SettingsUiState.SettingItem(
                    id = "sync",
                    title = "Sync Data",
                    subtitle = "Refresh recipes, profile & kitchen from cloud",
                    icon = Icons.Default.Sync,
                    type = SettingsUiState.SettingType.Action
                )
            )
            add(
                SettingsUiState.SettingItem(
                    id = "logout",
                    title = "Log Out",
                    subtitle = if (isGuest) "End current guest session" else "Sign out of your account",
                    icon = Icons.AutoMirrored.Filled.Logout,
                    type = SettingsUiState.SettingType.Action
                )
            )
            add(
                SettingsUiState.SettingItem(
                    id = "delete_account",
                    title = "Delete Account",
                    subtitle = "Permanently delete your account and data",
                    icon = Icons.Default.DeleteForever,
                    type = SettingsUiState.SettingType.Action
                )
            )
        }

        return listOf(
            SettingsUiState.Section(
                title = "Appearance",
                items = listOf(
                    SettingsUiState.SettingItem(
                        id = AppPreferences.KEY_DARK_MODE,
                        title = "Dark Mode",
                        subtitle = "Use dark color theme",
                        icon = Icons.Default.DarkMode,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = darkModeEnabled
                    )
                )
            ),
            SettingsUiState.Section(
                title = "Notifications",
                items = listOf(
                    SettingsUiState.SettingItem(
                        id = AppPreferences.KEY_NOTIFICATIONS,
                        title = "Push Notifications",
                        subtitle = "Receive cooking reminders and tips",
                        icon = Icons.Default.Notifications,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = notificationsEnabled
                    ),
                    SettingsUiState.SettingItem(
                        id = AppPreferences.KEY_DAILY_RECIPE,
                        title = "Daily Recipe",
                        subtitle = "Get a new recipe suggestion each day",
                        icon = Icons.Default.Restaurant,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = dailyRecipeEnabled
                    ),
                    SettingsUiState.SettingItem(
                        id = AppPreferences.KEY_TIMER_ALERTS,
                        title = "Timer Alerts",
                        subtitle = "Sound when cooking timers finish",
                        icon = Icons.Default.Timer,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = timerAlertsEnabled
                    )
                )
            ),
            SettingsUiState.Section(
                title = "Dietary Preferences",
                items = DietaryRestriction.entries.map { restriction ->
                    SettingsUiState.SettingItem(
                        id = "diet_${restriction.name}",
                        title = restriction.displayName,
                        subtitle = restriction.description,
                        icon = restriction.icon,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = isRestrictionEnabled(profile.dietaryPreferences, restriction)
                    )
                }
            ),
            SettingsUiState.Section(
                title = "Cooking Skill",
                items = CookingSkill.entries.map { skill ->
                    SettingsUiState.SettingItem(
                        id = "skill_${skill.name}",
                        title = skill.displayName,
                        subtitle = skill.description,
                        icon = Icons.Default.RestaurantMenu,
                        type = SettingsUiState.SettingType.Selection,
                        checked = profile.cookingSkill == skill
                    )
                }
            ),
            SettingsUiState.Section(
                title = "Account",
                items = accountItems
            ),
            SettingsUiState.Section(
                title = "About",
                items = listOf(
                    SettingsUiState.SettingItem(
                        id = "version",
                        title = "App Version",
                        subtitle = "1.0.0",
                        icon = Icons.Default.Info,
                        type = SettingsUiState.SettingType.Action
                    ),
                    SettingsUiState.SettingItem(
                        id = "privacy",
                        title = "Privacy Policy",
                        subtitle = "How Annavo handles your data",
                        icon = Icons.Default.PrivacyTip,
                        type = SettingsUiState.SettingType.Navigation
                    ),
                    SettingsUiState.SettingItem(
                        id = "terms",
                        title = "Terms of Service",
                        subtitle = "Usage guidelines and AI disclaimer",
                        icon = Icons.Default.Description,
                        type = SettingsUiState.SettingType.Navigation
                    ),
                    SettingsUiState.SettingItem(
                        id = "licenses",
                        title = "Open Source Licenses",
                        subtitle = "Libraries powering Annavo",
                        icon = Icons.AutoMirrored.Filled.LibraryBooks,
                        type = SettingsUiState.SettingType.Navigation
                    )
                )
            )
        )
    }

    private fun isRestrictionEnabled(prefs: DietaryPreferences, restriction: DietaryRestriction): Boolean =
        when (restriction) {
            DietaryRestriction.VEGETARIAN -> prefs.isVegetarian
            DietaryRestriction.VEGAN -> prefs.isVegan
            DietaryRestriction.GLUTEN_FREE -> prefs.isGlutenFree
            DietaryRestriction.DAIRY_FREE -> prefs.isDairyFree
            DietaryRestriction.NUT_FREE -> prefs.isNutFree
            DietaryRestriction.LOW_CARB -> prefs.isLowCarb
            DietaryRestriction.KETO -> prefs.isKeto
            DietaryRestriction.PALEO -> prefs.isPaleo
        }

    private fun handleItemClick(item: SettingsUiState.SettingItem) {
        when {
            item.id == AppPreferences.KEY_DARK_MODE ||
                item.id == AppPreferences.KEY_NOTIFICATIONS ||
                item.id == AppPreferences.KEY_DAILY_RECIPE ||
                item.id == AppPreferences.KEY_TIMER_ALERTS ->
                onEvent(SettingsUiEvent.ToggleSetting(item.id, !(item.checked ?: false)))

            item.id.startsWith("diet_") -> {
                val restriction = DietaryRestriction.entries.firstOrNull { "diet_${it.name}" == item.id }
                if (restriction != null) {
                    onEvent(SettingsUiEvent.ChangeDietaryPreference(restriction, !(item.checked ?: false)))
                }
            }

            item.id.startsWith("skill_") -> {
                val skill = CookingSkill.entries.firstOrNull { "skill_${it.name}" == item.id }
                if (skill != null) {
                    onEvent(SettingsUiEvent.ChangeCookingSkill(skill))
                }
            }

            item.id == "upgrade_account" -> _uiState.update { it.copy(requestUpgradeAccount = true) }
            item.id == "profile" -> _uiState.update { it.copy(showEditProfileDialog = true) }
            item.id == "sync" -> onEvent(SettingsUiEvent.SyncData)
            item.id == "logout" -> onEvent(SettingsUiEvent.Logout)
            item.id == "delete_account" -> _uiState.update { it.copy(showDeleteDialog = true) }
            item.id == "version" -> _uiState.update {
                it.copy(statusMessage = "Annavo v1.0.0 — AI Kitchen Companion")
            }
            item.id == "privacy" -> _uiState.update {
                it.copy(
                    infoDialogTitle = "Privacy Policy",
                    infoDialogBody = "Annavo stores your profile, dietary preferences, saved recipes, and kitchen setup privately under your Firebase user ID. Only your recipe generation prompt context (ingredients, equipment, and dietary rules) is sent to Gemini AI—never your email or personal identity. You can permanently delete all your data anytime from Account → Delete Account."
                )
            }
            item.id == "terms" -> _uiState.update {
                it.copy(
                    infoDialogTitle = "Terms of Service",
                    infoDialogBody = "Recipes generated by Gemini AI are suggestions for home cooking. Always verify packaged food labels for allergens and check internal cooking temperatures before serving. Nutrition numbers are estimated using USDA food composition data and are not medical advice."
                )
            }
            item.id == "licenses" -> _uiState.update {
                it.copy(
                    infoDialogTitle = "Open Source Licenses",
                    infoDialogBody = "Annavo uses Android Jetpack Compose, Material 3, Dagger Hilt, Room, Kotlin Coroutines & Serialization, Coil, Timber, Credential Manager, and Firebase Android SDKs (Auth, Firestore, App Check, Remote Config, and Firebase AI Logic) under Apache 2.0."
                )
            }
        }
    }

    private fun toggleSetting(settingKey: String, enabled: Boolean) {
        appPreferences.setBoolean(settingKey, enabled)
        _uiState.update { current ->
            val updatedSections = current.sections.map { section ->
                section.copy(items = section.items.map { item ->
                    if (item.id == settingKey) item.copy(checked = enabled) else item
                })
            }
            current.copy(
                sections = updatedSections,
                notificationsEnabled = if (settingKey == AppPreferences.KEY_NOTIFICATIONS) enabled else current.notificationsEnabled,
                darkModeEnabled = if (settingKey == AppPreferences.KEY_DARK_MODE) enabled else current.darkModeEnabled,
                dailyRecipeEnabled = if (settingKey == AppPreferences.KEY_DAILY_RECIPE) enabled else current.dailyRecipeEnabled,
                timerAlertsEnabled = if (settingKey == AppPreferences.KEY_TIMER_ALERTS) enabled else current.timerAlertsEnabled
            )
        }
    }

    private fun changeDietaryPreference(preference: DietaryRestriction, enabled: Boolean) {
        val currentProfile = _uiState.value.userProfile ?: return
        val prefs = currentProfile.dietaryPreferences
        val newDietaryPreferences = when (preference) {
            DietaryRestriction.VEGETARIAN -> prefs.copy(isVegetarian = enabled)
            DietaryRestriction.VEGAN -> prefs.copy(isVegan = enabled)
            DietaryRestriction.GLUTEN_FREE -> prefs.copy(isGlutenFree = enabled)
            DietaryRestriction.DAIRY_FREE -> prefs.copy(isDairyFree = enabled)
            DietaryRestriction.NUT_FREE -> prefs.copy(isNutFree = enabled)
            DietaryRestriction.LOW_CARB -> prefs.copy(isLowCarb = enabled)
            DietaryRestriction.KETO -> prefs.copy(isKeto = enabled)
            DietaryRestriction.PALEO -> prefs.copy(isPaleo = enabled)
        }
        val updatedDietType = when {
            newDietaryPreferences.isVegan -> DietType.VEGAN
            newDietaryPreferences.isVegetarian -> DietType.VEGETARIAN
            currentProfile.dietType == DietType.VEGAN && !newDietaryPreferences.isVegan -> DietType.NON_VEG
            currentProfile.dietType == DietType.VEGETARIAN && !newDietaryPreferences.isVegetarian -> DietType.NON_VEG
            else -> currentProfile.dietType
        }
        val newProfile = currentProfile.copy(
            dietaryPreferences = newDietaryPreferences,
            dietType = updatedDietType,
            updatedAt = System.currentTimeMillis()
        )
        persistProfile(newProfile, statusOnSuccess = "${preference.displayName} updated")
    }

    private fun changeCookingSkill(skill: CookingSkill) {
        val currentProfile = _uiState.value.userProfile ?: return
        val newProfile = currentProfile.copy(
            cookingSkill = skill,
            updatedAt = System.currentTimeMillis()
        )
        persistProfile(newProfile, statusOnSuccess = "Cooking skill set to ${skill.displayName}")
    }

    private fun saveProfileEdits(edits: SettingsUiEvent.SaveProfileEdits) {
        val currentProfile = _uiState.value.userProfile ?: return
        val newPrefs = currentProfile.dietaryPreferences.copy(
            isVegetarian = edits.dietType == DietType.VEGETARIAN || edits.dietType == DietType.VEGAN,
            isVegan = edits.dietType == DietType.VEGAN
        )
        val newProfile = currentProfile.copy(
            displayName = edits.displayName.trim().ifBlank { currentProfile.displayName },
            region = edits.region,
            dietType = edits.dietType,
            dietaryPreferences = newPrefs,
            preferredCuisines = edits.cuisines.ifEmpty { setOf("Indian") },
            allergies = edits.allergiesInput.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet(),
            nutritionGoals = currentProfile.nutritionGoals.copy(
                dailyCalories = edits.dailyCalories.coerceIn(800, 6000),
                proteinGrams = edits.proteinGrams.coerceIn(10.0, 400.0),
                carbsGrams = edits.carbsGrams.coerceIn(10.0, 600.0),
                fatGrams = edits.fatGrams.coerceIn(10.0, 300.0)
            ),
            updatedAt = System.currentTimeMillis()
        )
        _uiState.update { it.copy(showEditProfileDialog = false) }
        persistProfile(newProfile, statusOnSuccess = "Profile and nutrition targets saved")
    }

    private fun persistProfile(newProfile: UserProfile, statusOnSuccess: String) {
        rebuildState(profile = newProfile, isGuest = _uiState.value.isGuest)
        if (authRepository.currentUser != null) {
            viewModelScope.launch {
                val result = saveUserProfileUseCase(SaveUserProfileUseCase.Request(newProfile))
                result.onSuccess {
                    _uiState.update { it.copy(statusMessage = statusOnSuccess, errorMessage = null) }
                }.onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.toException().message ?: "Failed to save changes")
                    }
                }
            }
        }
    }

    private fun syncData() {
        viewModelScope.launch {
            val uid = authRepository.currentUser?.uid
            if (uid == null) {
                _uiState.update { it.copy(errorMessage = "Sign in to sync with cloud") }
                return@launch
            }
            _uiState.update { it.copy(isLoading = true, statusMessage = null, errorMessage = null) }
            val profileResult = userProfileRepository.getProfile(uid)
            val kitchenResult = kitchenRepository.getInventory(uid)
            loadUserProfile()
            val error = (profileResult as? Result.Failure)?.error?.toException()?.message
                ?: (kitchenResult as? Result.Failure)?.error?.toException()?.message
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (error == null) "Synced profile & kitchen data" else null,
                    errorMessage = error
                )
            }
        }
    }
}

data class SettingsUiState(
    val userProfile: UserProfile? = null,
    val isGuest: Boolean = false,
    val sections: List<Section> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val dailyRecipeEnabled: Boolean = true,
    val timerAlertsEnabled: Boolean = true,
    val isLoading: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val showDeleteDialog: Boolean = false,
    val showEditProfileDialog: Boolean = false,
    val infoDialogTitle: String? = null,
    val infoDialogBody: String? = null,
    val requestUpgradeAccount: Boolean = false
) {
    data class Section(
        val title: String,
        val items: List<SettingItem>
    )

    data class SettingItem(
        val id: String,
        val title: String,
        val subtitle: String? = null,
        val icon: ImageVector? = null,
        val type: SettingType = SettingType.Navigation,
        val checked: Boolean? = null
    )

    enum class SettingType {
        Toggle,
        Selection,
        Navigation,
        Action
    }
}

sealed interface SettingsUiEvent {
    data class OnItemClick(val item: SettingsUiState.SettingItem) : SettingsUiEvent
    data class ToggleSetting(val settingKey: String, val enabled: Boolean) : SettingsUiEvent
    data class ChangeDietaryPreference(val preference: DietaryRestriction, val enabled: Boolean) : SettingsUiEvent
    data class ChangeCookingSkill(val skill: CookingSkill) : SettingsUiEvent
    data class SaveProfileEdits(
        val displayName: String,
        val region: String,
        val dietType: DietType,
        val cuisines: Set<String>,
        val allergiesInput: String,
        val dailyCalories: Int,
        val proteinGrams: Double,
        val carbsGrams: Double,
        val fatGrams: Double
    ) : SettingsUiEvent
    data object SyncData : SettingsUiEvent
    data object Logout : SettingsUiEvent
    data object DeleteAccount : SettingsUiEvent
    data object DismissDialogs : SettingsUiEvent
    data object ClearMessage : SettingsUiEvent
    data object ConsumeUpgradeRequest : SettingsUiEvent
}
