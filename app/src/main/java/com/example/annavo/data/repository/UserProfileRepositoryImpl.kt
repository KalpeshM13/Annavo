package com.example.annavo.data.repository

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.data.local.room.AppDatabase
import com.example.annavo.data.local.room.UserProfileEntity
import com.example.annavo.data.remote.firestore.FirestoreUserProfileDataSource
import com.example.annavo.domain.model.CookingSkill
import com.example.annavo.domain.model.DietType
import com.example.annavo.domain.model.DietaryPreferences
import com.example.annavo.domain.model.NutritionGoals
import com.example.annavo.domain.model.UserProfile
import com.example.annavo.domain.repository.UserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val profileJson = Json { ignoreUnknownKeys = true }

@Singleton
class UserProfileRepositoryImpl @Inject constructor(
    private val firestoreDataSource: FirestoreUserProfileDataSource,
    private val appDatabase: AppDatabase
) : UserProfileRepository {

    override suspend fun getProfile(userId: String): Result<UserProfile> = withContext(Dispatchers.IO) {
        val localEntity = appDatabase.userProfileDao().getUserProfileSync(userId)
        if (localEntity != null) {
            return@withContext success(localEntity.toDomain())
        }
        val remoteResult = firestoreDataSource.getUserProfile(userId)
        remoteResult.onSuccess { profile ->
            appDatabase.userProfileDao().insertUserProfile(profile.toEntity())
        }
        remoteResult
    }

    override suspend fun createProfile(profile: UserProfile): Result<UserProfile> = withContext(Dispatchers.IO) {
        val createResult = firestoreDataSource.createUserProfile(profile, profile.uid)
        createResult.onSuccess {
            appDatabase.userProfileDao().insertUserProfile(profile.toEntity())
        }
        createResult.map { profile }
    }

    override suspend fun updateProfile(profile: UserProfile): Result<UserProfile> = withContext(Dispatchers.IO) {
        val saveResult = firestoreDataSource.saveUserProfile(profile, profile.uid)
        saveResult.onSuccess {
            appDatabase.userProfileDao().insertUserProfile(profile.toEntity())
        }
        saveResult.map { profile }
    }

    override suspend fun deleteProfile(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        appDatabase.userProfileDao().deleteUserProfile(userId)
        appDatabase.kitchenDao().deleteKitchen(userId)
        appDatabase.recipeDao().clearUnsavedRecipes()
        if (userId != "guest") {
            firestoreDataSource.deleteUserProfile(userId)
        } else {
            success(Unit)
        }
    }

    override fun observeProfile(userId: String): Flow<Result<UserProfile>> {
        return appDatabase.userProfileDao().getUserProfile(userId)
            .map { entity ->
                success(
                    entity?.toDomain() ?: UserProfile(
                        uid = userId,
                        email = "",
                        displayName = ""
                    )
                )
            }
            .catch { emit(failure(DomainError.Unknown("Local observation error", it))) }
    }
}

private fun UserProfileEntity.toDomain(): UserProfile {
    val prefs: DietaryPreferences = if (dietaryPreferencesJson.isBlank()) {
        DietaryPreferences()
    } else {
        profileJson.decodeFromString(dietaryPreferencesJson)
    }
    val goals: NutritionGoals = if (nutritionGoalsJson.isBlank()) {
        NutritionGoals.default()
    } else {
        profileJson.decodeFromString(nutritionGoalsJson)
    }
    val cuisines: List<String> = if (preferredCuisinesJson.isBlank()) {
        emptyList()
    } else {
        profileJson.decodeFromString(preferredCuisinesJson)
    }
    val allergies: List<String> = if (allergiesJson.isBlank()) {
        emptyList()
    } else {
        profileJson.decodeFromString(allergiesJson)
    }
    val disliked: List<String> = if (dislikedIngredientsJson.isBlank()) {
        emptyList()
    } else {
        profileJson.decodeFromString(dislikedIngredientsJson)
    }

    return UserProfile(
        uid = userId,
        email = email,
        displayName = displayName,
        region = region.ifBlank { "India" },
        dietType = DietType.entries.firstOrNull { it.name == dietType } ?: DietType.VEGETARIAN,
        dietaryPreferences = prefs,
        nutritionGoals = goals,
        allergies = allergies.toSet(),
        dislikedIngredients = disliked.toSet(),
        cookingSkill = CookingSkill.entries.firstOrNull { it.name == cookingSkill } ?: CookingSkill.BEGINNER,
        householdSize = householdSize,
        preferredCuisines = cuisines.toSet(),
        updatedAt = updatedAt
    )
}

private fun UserProfile.toEntity(): UserProfileEntity {
    return UserProfileEntity(
        userId = uid,
        email = email,
        displayName = displayName,
        region = region,
        dietType = dietType.name,
        dietaryPreferencesJson = profileJson.encodeToString(dietaryPreferences),
        nutritionGoalsJson = profileJson.encodeToString(nutritionGoals),
        allergiesJson = profileJson.encodeToString(allergies.toList()),
        dislikedIngredientsJson = profileJson.encodeToString(dislikedIngredients.toList()),
        cookingSkill = cookingSkill.name,
        householdSize = householdSize,
        preferredCuisinesJson = profileJson.encodeToString(preferredCuisines.toList()),
        updatedAt = System.currentTimeMillis()
    )
}
