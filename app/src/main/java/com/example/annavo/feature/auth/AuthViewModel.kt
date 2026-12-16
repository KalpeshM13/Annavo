package com.example.annavo.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.annavo.core.Result
import com.example.annavo.domain.model.AuthUser
import com.example.annavo.domain.repository.AuthRepository
import com.example.annavo.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(currentUser = authRepository.currentUser)
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        authRepository.observeAuthState()
            .onEach { user ->
                _uiState.update { state ->
                    state.copy(
                        currentUser = user,
                        pendingDestination = if (user == null) null else state.pendingDestination,
                        requiresOnboardingOnStart = if (user == null) false else state.requiresOnboardingOnStart
                    )
                }
            }
            .launchIn(viewModelScope)

        authRepository.currentUser?.let { existing ->
            viewModelScope.launch {
                val needsOnboarding = resolveDestination(existing) == AuthDestination.ONBOARDING
                _uiState.update { it.copy(requiresOnboardingOnStart = needsOnboarding) }
            }
        }
    }

    fun onEvent(event: AuthUiEvent) {
        when (event) {
            is AuthUiEvent.SignIn -> signIn(event.email, event.password)
            is AuthUiEvent.SignUp -> signUp(event.email, event.password, event.displayName)
            is AuthUiEvent.SignInWithGoogle -> signInWithGoogle(event.idToken)
            is AuthUiEvent.ContinueAsGuest -> continueAsGuest()
            is AuthUiEvent.ConsumeNavigation -> _uiState.update { it.copy(pendingDestination = null) }
            is AuthUiEvent.SendPasswordReset -> sendPasswordReset(event.email)
            is AuthUiEvent.ReportError -> _uiState.update {
                it.copy(isLoading = false, error = event.message, infoMessage = null)
            }
            is AuthUiEvent.SignOut -> signOut()
            is AuthUiEvent.NavigateToSignUp -> _uiState.update {
                it.copy(isSignUpMode = true, error = null, infoMessage = null)
            }
            is AuthUiEvent.NavigateToSignIn -> _uiState.update {
                it.copy(isSignUpMode = false, error = null, infoMessage = null)
            }
            is AuthUiEvent.ClearError -> _uiState.update {
                it.copy(error = null, infoMessage = null)
            }
        }
    }

    private fun signIn(email: String, password: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty() || password.isEmpty()) {
            _uiState.update { it.copy(error = "Please enter your email and password") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null, pendingDestination = null) }
            val result = authRepository.signInWithEmail(trimmedEmail, password)
            result.onSuccess { user ->
                val destination = resolveDestination(user)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = user,
                        pendingDestination = destination
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(isLoading = false, error = error.toException().message ?: "Sign in failed")
                }
            }
        }
    }

    private fun signUp(email: String, password: String, displayName: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            _uiState.update { it.copy(error = "Please enter your email") }
            return
        }
        if (password.length < 6) {
            _uiState.update { it.copy(error = "Password must be at least 6 characters") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null, pendingDestination = null) }
            val result = authRepository.signUpWithEmail(trimmedEmail, password, displayName)
            result.onSuccess { user ->
                val destination = resolveDestination(user)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = user,
                        pendingDestination = destination
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = error.toException().message ?: "Sign up failed"
                    )
                }
            }
        }
    }

    private fun sendPasswordReset(email: String) {
        val trimmedEmail = email.trim()
        if (trimmedEmail.isEmpty()) {
            _uiState.update { it.copy(error = "Enter your email to reset your password") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            val result = authRepository.sendPasswordResetEmail(trimmedEmail)
            result.onSuccess {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        infoMessage = "Password reset email sent to $trimmedEmail"
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = error.toException().message ?: "Could not send reset email"
                    )
                }
            }
        }
    }

    private fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null, pendingDestination = null) }
            val result = authRepository.signInWithGoogleIdToken(idToken)
            result.onSuccess { user ->
                val destination = resolveDestination(user)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = user,
                        pendingDestination = destination
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = error.toException().message ?: "Google Sign-In failed"
                    )
                }
            }
        }
    }

    private fun continueAsGuest() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null, infoMessage = null, pendingDestination = null) }
            val result = authRepository.signInAnonymously()
            result.onSuccess { user ->
                val destination = resolveDestination(user)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        currentUser = user,
                        pendingDestination = destination
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = error.toException().message ?: "Guest sign-in failed"
                    )
                }
            }
        }
    }

    private suspend fun resolveDestination(user: AuthUser): AuthDestination {
        val hasProfile = userProfileRepository.getProfile(user.uid) is Result.Success
        return if (hasProfile) AuthDestination.MAIN else AuthDestination.ONBOARDING
    }

    private fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
        }
    }
}

enum class AuthDestination {
    ONBOARDING,
    MAIN
}

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val currentUser: AuthUser? = null,
    val isSignUpMode: Boolean = false,
    val pendingDestination: AuthDestination? = null,
    val requiresOnboardingOnStart: Boolean = false
)

sealed interface AuthUiEvent {
    data class SignIn(val email: String, val password: String) : AuthUiEvent
    data class SignUp(val email: String, val password: String, val displayName: String) : AuthUiEvent
    data class SignInWithGoogle(val idToken: String) : AuthUiEvent
    data object ContinueAsGuest : AuthUiEvent
    data object ConsumeNavigation : AuthUiEvent
    data class SendPasswordReset(val email: String) : AuthUiEvent
    data class ReportError(val message: String) : AuthUiEvent
    data object SignOut : AuthUiEvent
    data object NavigateToSignUp : AuthUiEvent
    data object NavigateToSignIn : AuthUiEvent
    data object ClearError : AuthUiEvent
}
