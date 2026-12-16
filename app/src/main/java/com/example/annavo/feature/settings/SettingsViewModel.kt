package com.example.annavo.feature.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Timer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.domain.model.CookingSkill
import com.example.annavo.domain.model.DietaryPreferences
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.UserProfile
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.UserProfileRepository
import com.example.annavo.domain.usecase.userprofile.GetUserProfileUseCase
import com.example.annavo.domain.usecase.userprofile.SaveUserProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadUserProfile()
    }

    fun onEvent(event: SettingsUiEvent) {
        when (event) {
            is SettingsUiEvent.OnItemClick -> handleItemClick(event.item)
            is SettingsUiEvent.ToggleNotification -> toggleNotification(event.settingKey, event.enabled)
            is SettingsUiEvent.ChangeDietaryPreference -> changeDietaryPreference(event.preference, event.enabled)
            is SettingsUiEvent.ChangeCookingSkill -> changeCookingSkill(event.skill)
            is SettingsUiEvent.Logout -> logout()
            is SettingsUiEvent.DeleteAccount -> deleteAccount()
        }
    }

    private fun logout() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }

    private fun deleteAccount() {
        _uiState.update { it.copy(showDeleteDialog = false) }
        viewModelScope.launch {
            val uid = authRepository.currentUser?.uid
            if (uid != null) {
                userProfileRepository.deleteProfile(uid)
            }
            authRepository.deleteAccount()
        }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false) }
    }

    private fun loadUserProfile() {
        viewModelScope.launch {
            val authUser = authRepository.currentUser
            val uid = authUser?.uid ?: "guest"
            val fallbackProfile = UserProfile(
                uid = uid,
                email = authUser?.email.orEmpty(),
                displayName = authUser?.displayName?.ifBlank { "Chef" } ?: "Chef",
                dietaryPreferences = DietaryPreferences(),
                nutritionGoals = NutritionGoals.default(),
                cookingSkill = CookingSkill.INTERMEDIATE,
                allergies = emptySet(),
                preferredCuisines = emptySet()
            )
            val profile = if (authUser != null) {
                getUserProfileUseCase(GetUserProfileUseCase.Request(uid)).getOrElse { fallbackProfile }
            } else {
                fallbackProfile
            }
            _uiState.update { state ->
                state.copy(
                    userProfile = profile,
                    sections = buildSettingsSections(profile, state.notificationsEnabled, state.darkModeEnabled)
                )
            }
        }
    }

    private fun buildSettingsSections(
        profile: UserProfile,
        notificationsEnabled: Boolean,
        darkModeEnabled: Boolean
    ): List<SettingsUiState.Section> {
        return listOf(
            SettingsUiState.Section(
                title = "Appearance",
                items = listOf(
                    SettingsUiState.SettingItem(
                        id = "dark_mode",
                        title = "Dark Mode",
                        subtitle = "Use dark theme",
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
                        id = "notifications",
                        title = "Push Notifications",
                        subtitle = "Receive cooking reminders and tips",
                        icon = Icons.Default.Notifications,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = notificationsEnabled
                    ),
                    SettingsUiState.SettingItem(
                        id = "daily_recipe",
                        title = "Daily Recipe",
                        subtitle = "Get a new recipe suggestion each day",
                        icon = Icons.Default.Restaurant,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = true
                    ),
                    SettingsUiState.SettingItem(
                        id = "timer_alerts",
                        title = "Timer Alerts",
                        subtitle = "Sound when cooking timers finish",
                        icon = Icons.Default.Timer,
                        type = SettingsUiState.SettingType.Toggle,
                        checked = true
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
                        type = SettingsUiState.SettingType.Navigation,
                        checked = profile.cookingSkill == skill
                    )
                }
            ),
            SettingsUiState.Section(
                title = "Account",
                items = listOf(
                    SettingsUiState.SettingItem(
                        id = "profile",
                        title = "Edit Profile",
                        subtitle = "Update your personal information",
                        icon = Icons.Default.Person,
                        type = SettingsUiState.SettingType.Navigation
                    ),
                    SettingsUiState.SettingItem(
                        id = "sync",
                        title = "Sync Data",
                        subtitle = "Sync recipes and kitchen across devices",
                        icon = Icons.Default.Sync,
                        type = SettingsUiState.SettingType.Action
                    ),
                    SettingsUiState.SettingItem(
                        id = "logout",
                        title = "Log Out",
                        subtitle = "Sign out of your account",
                        icon = Icons.Default.Logout,
                        type = SettingsUiState.SettingType.Action
                    ),
                    SettingsUiState.SettingItem(
                        id = "delete_account",
                        title = "Delete Account",
                        subtitle = "Permanently delete your account and data",
                        icon = Icons.Default.DeleteForever,
                        type = SettingsUiState.SettingType.Action
                    )
                )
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
                        subtitle = "Read our privacy policy",
                        icon = Icons.Default.PrivacyTip,
                        type = SettingsUiState.SettingType.Navigation
                    ),
                    SettingsUiState.SettingItem(
                        id = "terms",
                        title = "Terms of Service",
                        subtitle = "Read our terms of service",
                        icon = Icons.Default.Description,
                        type = SettingsUiState.SettingType.Navigation
                    ),
                    SettingsUiState.SettingItem(
                        id = "licenses",
                        title = "Open Source Licenses",
                        subtitle = "View licenses for libraries used",
                        icon = Icons.Default.LibraryBooks,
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
            item.id == "dark_mode" -> onEvent(SettingsUiEvent.ToggleNotification("dark_mode", !(item.checked ?: false)))
            item.id == "notifications" -> onEvent(SettingsUiEvent.ToggleNotification("notifications", !(item.checked ?: false)))
            item.id == "daily_recipe" -> onEvent(SettingsUiEvent.ToggleNotification("daily_recipe", !(item.checked ?: false)))
            item.id == "timer_alerts" -> onEvent(SettingsUiEvent.ToggleNotification("timer_alerts", !(item.checked ?: false)))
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
            item.id == "logout" -> onEvent(SettingsUiEvent.Logout)
            item.id == "delete_account" -> _uiState.update { it.copy(showDeleteDialog = true) }
        }
    }

    private fun toggleNotification(settingKey: String, enabled: Boolean) {
        _uiState.update { current ->
            val updatedSections = current.sections.map { section ->
                section.copy(items = section.items.map { item ->
                    if (item.id == settingKey) item.copy(checked = enabled) else item
                })
            }
            current.copy(
                sections = updatedSections,
                notificationsEnabled = if (settingKey == "notifications") enabled else current.notificationsEnabled,
                darkModeEnabled = if (settingKey == "dark_mode") enabled else current.darkModeEnabled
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
        val newProfile = currentProfile.copy(dietaryPreferences = newDietaryPreferences)

        _uiState.update { current ->
            val updatedSections = current.sections.map { section ->
                if (section.title == "Dietary Preferences") {
                    section.copy(items = section.items.map { item ->
                        if (item.id == "diet_${preference.name}") item.copy(checked = enabled) else item
                    })
                } else {
                    section
                }
            }
            current.copy(sections = updatedSections, userProfile = newProfile)
        }

        if (authRepository.currentUser != null) {
            viewModelScope.launch {
                saveUserProfileUseCase(SaveUserProfileUseCase.Request(newProfile))
            }
        }
    }

    private fun changeCookingSkill(skill: CookingSkill) {
        val currentProfile = _uiState.value.userProfile ?: return
        val newProfile = currentProfile.copy(cookingSkill = skill)

        _uiState.update { current ->
            val updatedSections = current.sections.map { section ->
                if (section.title == "Cooking Skill") {
                    section.copy(items = section.items.map { item ->
                        when {
                            item.id == "skill_${skill.name}" -> item.copy(checked = true)
                            item.id.startsWith("skill_") -> item.copy(checked = false)
                            else -> item
                        }
                    })
                } else {
                    section
                }
            }
            current.copy(sections = updatedSections, userProfile = newProfile)
        }

        if (authRepository.currentUser != null) {
            viewModelScope.launch {
                saveUserProfileUseCase(SaveUserProfileUseCase.Request(newProfile))
            }
        }
    }
}

data class SettingsUiState(
    val userProfile: UserProfile? = null,
    val sections: List<Section> = emptyList(),
    val notificationsEnabled: Boolean = true,
    val darkModeEnabled: Boolean = false,
    val showDeleteDialog: Boolean = false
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
        Navigation,
        Action
    }
}

sealed interface SettingsUiEvent {
    data class OnItemClick(val item: SettingsUiState.SettingItem) : SettingsUiEvent
    data class ToggleNotification(val settingKey: String, val enabled: Boolean) : SettingsUiEvent
    data class ChangeDietaryPreference(val preference: DietaryRestriction, val enabled: Boolean) : SettingsUiEvent
    data class ChangeCookingSkill(val skill: CookingSkill) : SettingsUiEvent
    data object Logout : SettingsUiEvent
    data object DeleteAccount : SettingsUiEvent
}
