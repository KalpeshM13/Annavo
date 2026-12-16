package com.example.annavo.data.remote.firestore

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.Recipe
import com.example.annavo.domain.model.RecipeTag
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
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
        val userDoc = usersCollection.document(userId).collection("savedRecipes")
            .orderBy("savedAt", Query.Direction.DESCENDING)
            .get().await()
        val recipes = userDoc.documents.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain() }
        success(recipes)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get saved recipes", e))
    }

    suspend fun getGeneratedRecipes(userId: String, limit: Int): Result<List<Recipe>> = try {
        val userDoc = usersCollection.document(userId).collection("generatedRecipes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.toLong())
            .get().await()
        val recipes = userDoc.documents.mapNotNull { it.toObject(RecipeDto::class.java)?.toDomain() }
        success(recipes)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get generated recipes", e))
    }

    suspend fun saveRecipe(recipe: Recipe, userId: String): Result<Recipe> = try {
        val dto = RecipeDto.fromDomain(recipe)
        recipesCollection.document(recipe.id).set(dto).await()
        success(recipe)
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
        recipesCollection.document(recipeId).delete().await()
        usersCollection.document(userId).collection("savedRecipes").document(recipeId).delete().await()
        usersCollection.document(userId).collection("generatedRecipes").document(recipeId).delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to delete recipe", e))
    }

    suspend fun isRecipeSaved(recipeId: String, userId: String): Result<Boolean> = try {
        val doc = usersCollection.document(userId).collection("savedRecipes").document(recipeId).get().await()
        success(doc.exists())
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

    fun observeSavedRecipes(userId: String): Flow<Result<List<Recipe>>> = callbackFlow {
        val listener = usersCollection.document(userId).collection("savedRecipes")
            .orderBy("savedAt", Query.Direction.DESCENDING)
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

    fun observeGeneratedRecipes(userId: String): Flow<Result<List<Recipe>>> = callbackFlow {
        val listener = usersCollection.document(userId).collection("generatedRecipes")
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
