package com.example.annavo.data.remote.firestore

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeTag
import com.example.annavo.domain.usecase.GenerationRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreRecipeDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val recipesCollection = firestore.collection("recipes")
    private val usersCollection = firestore.collection("users")

    suspend fun getRecipe(recipeId: String): Result<Recipe> = try {
        val doc = recipesCollection.document(recipeId).get().await()
        if (!doc.exists()) {
            return failure(DomainError.NotFound("Recipe", recipeId))
        }
        val dto = doc.toObject(RecipeDto::class.java)
            ?: return failure(DomainError.NotFound("Recipe", recipeId))
        success(dto.toDomain())
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get recipe", e))
    }

    suspend fun getRecipes(limit: Int, offset: Int): Result<List<Recipe>> = try {
        val query = recipesCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
        val snapshot = query.get().await()
        val recipes = snapshot.documents
            .drop(offset)
            .mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain() }
        success(recipes)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get recipes", e))
    }

    suspend fun getRecipesByTags(tags: Set<RecipeTag>, limit: Int): Result<List<Recipe>> = try {
        if (tags.isEmpty()) return success(emptyList())
        val tagNames = tags.map { it.name }.take(10)
        val query = recipesCollection
            .whereArrayContainsAny("tags", tagNames)
            .limit(limit.toLong())
        val snapshot = query.get().await()
        val recipes = snapshot.documents.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain() }
        success(recipes)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get recipes by tags", e))
    }

    suspend fun getSavedRecipes(userId: String): Result<List<Recipe>> = try {
        val userDoc = usersCollection.document(userId).collection("recipes")
            .whereEqualTo("saved", true)
            .get().await()
        val recipes = userDoc.documents.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain()?.copy(isSaved = true) }
        success(recipes)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get saved recipes", e))
    }

    suspend fun getGeneratedRecipes(userId: String, limit: Int): Result<List<Recipe>> = try {
        val userDoc = usersCollection.document(userId).collection("recipes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get().await()
        val recipes = userDoc.documents.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain() }
        success(recipes)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get generated recipes", e))
    }

    suspend fun saveRecipe(recipe: Recipe, userId: String): Result<Recipe> = try {
        val dto = RecipeDto.fromDomain(recipe.copy(isSaved = true))
        usersCollection.document(userId).collection("recipes").document(recipe.id).set(dto).await()
        success(recipe.copy(isSaved = true))
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to save recipe", e))
    }

    suspend fun saveRecipeToUser(recipe: Recipe, userId: String, collection: String): Result<Unit> = try {
        val dto = RecipeDto.fromDomain(recipe)
        usersCollection.document(userId).collection(collection).document(recipe.id).set(dto).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to save recipe to user", e))
    }

    suspend fun deleteRecipe(recipeId: String, userId: String): Result<Unit> = try {
        usersCollection.document(userId).collection("recipes").document(recipeId).delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to delete recipe", e))
    }

    suspend fun isRecipeSaved(recipeId: String, userId: String): Result<Boolean> = try {
        val doc = usersCollection.document(userId).collection("recipes").document(recipeId).get().await()
        success(doc.exists() && (doc.getBoolean("saved") == true || doc.getBoolean("isSaved") == true))
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to check if recipe saved", e))
    }

    suspend fun getDailyRecipes(): Result<List<Recipe>> = try {
        val query = recipesCollection
            .whereEqualTo("isDailyPick", true)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
        val snapshot = query.get().await()
        val recipes = snapshot.documents.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain() }
        success(recipes)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get daily recipes", e))
    }

    suspend fun saveGenerationSession(userId: String, request: GenerationRequest): Result<Unit> = try {
        val sessionId = UUID.randomUUID().toString()
        val payload = mapOf(
            "craving" to request.craving,
            "servings" to request.servings,
            "ingredients" to request.availableIngredients.map { it.name },
            "goals" to mapOf(
                "calories" to request.nutritionGoals.dailyCalories,
                "proteinG" to request.nutritionGoals.proteinGrams,
                "carbsG" to request.nutritionGoals.carbsGrams,
                "fatG" to request.nutritionGoals.fatGrams
            ),
            "createdAt" to FieldValue.serverTimestamp()
        )
        usersCollection.document(userId).collection("sessions").document(sessionId).set(payload).await()
        val dateKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        usersCollection.document(userId).collection("usage").document(dateKey)
            .set(mapOf("generationsCount" to FieldValue.increment(1)), SetOptions.merge()).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to record session", e))
    }

    suspend fun getGuestGenerationsCount(userId: String): Result<Int> = try {
        val doc = usersCollection.document(userId)
            .collection("usage")
            .document("guest_quota")
            .get()
            .await()
        val count = doc.getLong("totalGenerations")?.toInt() ?: 0
        success(count)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get guest generation count", e))
    }

    suspend fun incrementGuestGenerationCount(userId: String): Result<Int> = try {
        val ref = usersCollection.document(userId)
            .collection("usage")
            .document("guest_quota")
        ref.set(
            mapOf(
                "totalGenerations" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        ).await()
        val updated = ref.get().await().getLong("totalGenerations")?.toInt() ?: 1
        success(updated)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to update guest generation count", e))
    }

    suspend fun flagRecipe(userId: String, recipeId: String, reason: String): Result<Unit> = try {
        val payload = mapOf(
            "userId" to userId,
            "recipeId" to recipeId,
            "reason" to reason,
            "createdAt" to FieldValue.serverTimestamp()
        )
        firestore.collection("flaggedRecipes").add(payload).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to flag recipe", e))
    }

    fun observeSavedRecipes(userId: String): Flow<Result<List<Recipe>>> = callbackFlow {
        val listener = usersCollection.document(userId).collection("recipes")
            .whereEqualTo("saved", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(failure(DomainError.Unknown("Snapshot error", error)))
                    return@addSnapshotListener
                }
                val recipes = snapshot?.documents
                    ?.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain()?.copy(isSaved = true) }
                    ?: emptyList()
                trySend(success(recipes))
            }
        awaitClose { listener.remove() }
    }

    fun observeGeneratedRecipes(userId: String): Flow<Result<List<Recipe>>> = callbackFlow {
        val listener = usersCollection.document(userId).collection("recipes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(failure(DomainError.Unknown("Snapshot error", error)))
                    return@addSnapshotListener
                }
                val recipes = snapshot?.documents
                    ?.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain() }
                    ?: emptyList()
                trySend(success(recipes))
            }
        awaitClose { listener.remove() }
    }
}
