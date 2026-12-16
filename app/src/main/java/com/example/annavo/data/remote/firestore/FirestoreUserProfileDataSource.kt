package com.example.annavo.data.remote.firestore

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirestoreUserProfileDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    private val usersCollection = firestore.collection("users")

    suspend fun getUserProfile(userId: String): Result<UserProfile> = try {
        val doc = usersCollection.document(userId).get().await()
        if (!doc.exists()) {
            return failure(DomainError.NotFound("UserProfile", userId))
        }
        val dto = doc.toObject(UserProfileDto::class.java)
            ?: return failure(DomainError.NotFound("UserProfile", userId))
        success(dto.toDomain())
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to get user profile", e))
    }

    suspend fun saveUserProfile(profile: UserProfile, userId: String): Result<Unit> = try {
        val dto = UserProfileDto.fromDomain(profile)
        usersCollection.document(userId).set(dto).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to save user profile", e))
    }

    suspend fun createUserProfile(profile: UserProfile, userId: String): Result<Unit> = try {
        val dto = UserProfileDto.fromDomain(profile)
        usersCollection.document(userId).set(dto).await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to create user profile", e))
    }

    suspend fun deleteUserProfile(userId: String): Result<Unit> = try {
        val userRef = usersCollection.document(userId)
        listOf("kitchen", "staples", "sessions", "recipes", "usage", "pantry").forEach { sub ->
            val docs = userRef.collection(sub).get().await()
            docs.documents.forEach { it.reference.delete().await() }
        }
        userRef.delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to delete user profile", e))
    }

    fun observeUserProfile(userId: String): Flow<Result<UserProfile>> = callbackFlow {
        val listener = usersCollection.document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(failure(DomainError.Unknown("Snapshot error", error)))
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val dto = snapshot.toObject(UserProfileDto::class.java)
                    if (dto != null) {
                        trySend(success(dto.toDomain()))
                    } else {
                        trySend(failure(DomainError.NotFound("UserProfile", userId)))
                    }
                } else {
                    trySend(failure(DomainError.NotFound("UserProfile", userId)))
                }
            }
        awaitClose { listener.remove() }
    }
}
