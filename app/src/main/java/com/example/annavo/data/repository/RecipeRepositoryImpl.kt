package com.example.annavo.data.repository

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.data.local.room.AppDatabase
import com.example.annavo.data.local.room.RecipeEntity
import com.example.annavo.data.remote.firestore.FirestoreRecipeDataSource
import com.example.annavo.domain.model.Equipment
import com.example.annavo.domain.model.Ingredient
import com.example.annavo.domain.model.NutritionInfo
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeSource
import com.example.annavo.domain.model.RecipeStep
import com.example.annavo.domain.model.RecipeTag
import com.example.annavo.domain.repository.RecipeRepository
import com.example.annavo.domain.usecase.GenerationRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val recipeJson = Json { ignoreUnknownKeys = true }

@Singleton
class RecipeRepositoryImpl @Inject constructor(
    private val firestoreDataSource: FirestoreRecipeDataSource,
    private val appDatabase: AppDatabase
) : RecipeRepository {

    override suspend fun getRecipe(id: String): Result<Recipe> = withContext(Dispatchers.IO) {
        val localEntity = appDatabase.recipeDao().getRecipeSync(id)
        if (localEntity != null) {
            return@withContext success(localEntity.toDomain())
        }
        val remoteResult = firestoreDataSource.getRecipe(id)
        remoteResult.onSuccess { recipe ->
            appDatabase.recipeDao().insertRecipe(recipe.toEntity())
        }
        remoteResult
    }

    override suspend fun getRecipes(limit: Int, offset: Int): Result<List<Recipe>> = withContext(Dispatchers.IO) {
        val remoteResult = firestoreDataSource.getRecipes(limit, offset)
        remoteResult.onSuccess { recipes ->
            appDatabase.recipeDao().insertAllRecipes(recipes.map { it.toEntity() })
        }
        remoteResult
    }

    override suspend fun getRecipesByTags(tags: Set<RecipeTag>, limit: Int): Result<List<Recipe>> =
        withContext(Dispatchers.IO) {
            firestoreDataSource.getRecipesByTags(tags, limit)
        }

    override suspend fun getSavedRecipes(userId: String): Result<List<Recipe>> = withContext(Dispatchers.IO) {
        val remoteResult = firestoreDataSource.getSavedRecipes(userId)
        remoteResult.onSuccess { recipes ->
            appDatabase.recipeDao().insertAllRecipes(recipes.map { it.copy(isSaved = true).toEntity() })
        }
        remoteResult
    }

    override suspend fun getGeneratedRecipes(userId: String, limit: Int): Result<List<Recipe>> =
        withContext(Dispatchers.IO) {
            val remoteResult = firestoreDataSource.getGeneratedRecipes(userId, limit)
            remoteResult.onSuccess { recipes ->
                appDatabase.recipeDao().insertAllRecipes(recipes.map { it.copy(isGenerated = true).toEntity() })
            }
            remoteResult
        }

    override suspend fun getDailyRecipes(): Result<List<Recipe>> = withContext(Dispatchers.IO) {
        val localRecipes = appDatabase.recipeDao().getDailyRecipesSync()
        if (localRecipes.isNotEmpty()) {
            return@withContext success(localRecipes.map { it.toDomain() })
        }
        val remoteResult = firestoreDataSource.getDailyRecipes()
        remoteResult.onSuccess { recipes ->
            appDatabase.recipeDao().insertAllRecipes(recipes.map { it.toEntity() })
        }
        remoteResult
    }

    override suspend fun saveRecipe(recipe: Recipe, userId: String): Result<Recipe> = withContext(Dispatchers.IO) {
        val savedRecipe = recipe.copy(isSaved = true)
        appDatabase.recipeDao().insertRecipe(savedRecipe.toEntity())
        appDatabase.recipeDao().setRecipeSaved(recipe.id, true)
        if (userId != "guest") {
            firestoreDataSource.saveRecipe(savedRecipe, userId)
        }
        success(savedRecipe)
    }

    override suspend fun deleteRecipe(recipeId: String, userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        appDatabase.recipeDao().deleteRecipe(recipeId)
        if (userId != "guest") {
            firestoreDataSource.deleteRecipe(recipeId, userId)
        } else {
            success(Unit)
        }
    }

    override suspend fun isRecipeSaved(recipeId: String, userId: String): Result<Boolean> = withContext(Dispatchers.IO) {
        val localEntity = appDatabase.recipeDao().getRecipeSync(recipeId)
        if (localEntity != null) {
            return@withContext success(localEntity.isSaved)
        }
        firestoreDataSource.isRecipeSaved(recipeId, userId)
    }

    override suspend fun saveGenerationSession(userId: String, request: GenerationRequest): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (userId != "guest") {
                firestoreDataSource.saveGenerationSession(userId, request)
            } else {
                success(Unit)
            }
        }

    override suspend fun getGuestGenerationsCount(userId: String): Result<Int> =
        withContext(Dispatchers.IO) {
            if (userId != "guest") {
                firestoreDataSource.getGuestGenerationsCount(userId)
            } else {
                success(0)
            }
        }

    override suspend fun incrementGuestGenerationCount(userId: String): Result<Int> =
        withContext(Dispatchers.IO) {
            if (userId != "guest") {
                firestoreDataSource.incrementGuestGenerationCount(userId)
            } else {
                success(0)
            }
        }

    override suspend fun flagRecipe(userId: String, recipeId: String, reason: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            firestoreDataSource.flagRecipe(userId, recipeId, reason)
        }

    override suspend fun cacheRecipes(recipes: List<Recipe>) = withContext(Dispatchers.IO) {
        appDatabase.recipeDao().insertAllRecipes(recipes.map { it.toEntity() })
    }

    override fun observeSavedRecipes(userId: String): Flow<Result<List<Recipe>>> {
        return appDatabase.recipeDao().getSavedRecipes()
            .map { entities ->
                success(entities.map { it.toDomain() })
            }
            .catch { emit(failure(DomainError.Unknown("Local observation error", it))) }
    }

    override fun observeGeneratedRecipes(userId: String): Flow<Result<List<Recipe>>> {
        return appDatabase.recipeDao().getGeneratedRecipes(50)
            .map { entities ->
                success(entities.map { it.toDomain() })
            }
            .catch { emit(failure(DomainError.Unknown("Local observation error", it))) }
    }
}

private fun RecipeEntity.toDomain(): Recipe {
    val ingredients: List<Ingredient> = if (ingredientsJson.isBlank()) emptyList() else recipeJson.decodeFromString(ingredientsJson)
    val steps: List<RecipeStep> = if (stepsJson.isBlank()) emptyList() else recipeJson.decodeFromString(stepsJson)
    val tags: List<RecipeTag> = if (tagsJson.isBlank()) emptyList() else recipeJson.decodeFromString(tagsJson)
    val nutrition: NutritionInfo = if (nutritionJson.isBlank()) {
        NutritionInfo(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0)
    } else {
        recipeJson.decodeFromString(nutritionJson)
    }
    val equipment: List<Equipment> = if (equipmentJson.isBlank()) emptyList() else recipeJson.decodeFromString(equipmentJson)

    return Recipe(
        id = id,
        title = title,
        description = description,
        imageUrl = imageUrl,
        prepTimeMinutes = prepTimeMinutes,
        cookTimeMinutes = cookTimeMinutes,
        servings = servings,
        ingredients = ingredients,
        steps = steps,
        tags = tags,
        nutrition = nutrition,
        equipment = equipment,
        source = RecipeSource.valueOf(source),
        createdAt = createdAt,
        updatedAt = updatedAt,
        isSaved = isSaved,
        isGenerated = isGenerated,
        isDailyPick = isDailyPick
    )
}

private fun Recipe.toEntity(): RecipeEntity {
    return RecipeEntity(
        id = id,
        title = title,
        description = description,
        ingredientsJson = recipeJson.encodeToString(ingredients),
        stepsJson = recipeJson.encodeToString(steps),
        equipmentJson = recipeJson.encodeToString(equipment),
        nutritionJson = recipeJson.encodeToString(nutrition),
        tagsJson = recipeJson.encodeToString(tags),
        prepTimeMinutes = prepTimeMinutes,
        cookTimeMinutes = cookTimeMinutes,
        servings = servings,
        difficulty = difficulty.name,
        source = source.name,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isSaved = isSaved,
        isGenerated = isGenerated,
        isDailyPick = isDailyPick,
        imageUrl = imageUrl
    )
}
