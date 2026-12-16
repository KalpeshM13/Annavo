package com.example.annavo.data.repository

import com.example.annavo.core.DomainError
import com.example.annavo.core.Result
import com.example.annavo.core.Result.Companion.failure
import com.example.annavo.core.Result.Companion.success
import com.example.annavo.domain.model.AuthUser
import com.example.annavo.domain.repository.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthRepositoryImpl @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    override val currentUser: AuthUser?
        get() = firebaseAuth.currentUser?.toDomain()

    override fun observeAuthState(): Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser?.toDomain())
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> = try {
        val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user?.toDomain()
            ?: return failure(DomainError.Unknown("Authentication succeeded but user is null", null))
        success(user)
    } catch (e: Exception) {
        failure(mapAuthError(e))
    }

    override suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String
    ): Result<AuthUser> = try {
        val current = firebaseAuth.currentUser
        val result = if (current != null && current.isAnonymous) {
            val credential = EmailAuthProvider.getCredential(email.trim(), password)
            current.linkWithCredential(credential).await()
        } else {
            firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
        }
        val firebaseUser = result.user
            ?: return failure(DomainError.Unknown("Sign up succeeded but user is null", null))

        if (displayName.isNotBlank()) {
            val profileUpdates = userProfileChangeRequest {
                this.displayName = displayName.trim()
            }
            firebaseUser.updateProfile(profileUpdates).await()
        }

        success(firebaseUser.toDomain())
    } catch (e: Exception) {
        failure(mapAuthError(e))
    }

    override suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthUser> = try {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val current = firebaseAuth.currentUser
        val result = if (current != null && current.isAnonymous) {
            try {
                current.linkWithCredential(credential).await()
            } catch (_: FirebaseAuthUserCollisionException) {
                firebaseAuth.signInWithCredential(credential).await()
            }
        } else {
            firebaseAuth.signInWithCredential(credential).await()
        }
        val user = result.user?.toDomain()
            ?: return failure(DomainError.Unknown("Google Sign-In succeeded but user is null", null))
        success(user)
    } catch (e: Exception) {
        failure(mapAuthError(e))
    }

    override suspend fun signInAnonymously(): Result<AuthUser> = try {
        val current = firebaseAuth.currentUser
        if (current != null && current.isAnonymous) {
            success(current.toDomain())
        } else {
            val result = firebaseAuth.signInAnonymously().await()
            val user = result.user?.toDomain()
                ?: return failure(DomainError.Unknown("Guest sign-in succeeded but user is null", null))
            success(user)
        }
    } catch (e: Exception) {
        failure(mapAuthError(e))
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> = try {
        firebaseAuth.sendPasswordResetEmail(email.trim()).await()
        success(Unit)
    } catch (e: Exception) {
        failure(mapAuthError(e))
    }

    override suspend fun signOut(): Result<Unit> = try {
        firebaseAuth.signOut()
        success(Unit)
    } catch (e: Exception) {
        failure(DomainError.Unknown("Failed to sign out", e))
    }

    override suspend fun deleteAccount(): Result<Unit> = try {
        val user = firebaseAuth.currentUser
            ?: return failure(DomainError.NotAuthenticated)
        user.delete().await()
        success(Unit)
    } catch (e: Exception) {
        failure(mapAuthError(e))
    }

    private fun mapAuthError(e: Exception): DomainError = when (e) {
        is FirebaseNetworkException -> DomainError.NetworkUnavailable
        is FirebaseAuthWeakPasswordException -> DomainError.ValidationFailed(
            e.reason ?: "Password must be at least 6 characters"
        )
        is FirebaseAuthInvalidCredentialsException -> DomainError.ValidationFailed(
            "Invalid email or password"
        )
        is FirebaseAuthInvalidUserException -> DomainError.ValidationFailed(
            "No account found for this email"
        )
        is FirebaseAuthUserCollisionException -> DomainError.AlreadyExists(
            "Account",
            e.localizedMessage ?: "email"
        )
        is FirebaseAuthException -> DomainError.ValidationFailed(
            e.localizedMessage ?: "Authentication failed"
        )
        else -> DomainError.Unknown(e.localizedMessage ?: "Authentication failed", e)
    }
}

private fun FirebaseUser.toDomain(): AuthUser = AuthUser(
    uid = uid,
    email = email,
    displayName = displayName,
    isAnonymous = isAnonymous
)
