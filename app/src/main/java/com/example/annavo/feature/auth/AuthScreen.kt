package com.example.annavo.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults.cardColors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.annavo.core.design.AnnavoTheme
import com.example.annavo.core.design.ColorPalette
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    viewModel: AuthViewModel = hiltViewModel(),
    onAuthSuccess: () -> Unit = {},
    onExistingUserSignedIn: () -> Unit = onAuthSuccess,
    onSkipToMain: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.pendingDestination) {
        when (uiState.pendingDestination) {
            AuthDestination.ONBOARDING -> {
                viewModel.onEvent(AuthUiEvent.ConsumeNavigation)
                onAuthSuccess()
            }
            AuthDestination.MAIN -> {
                viewModel.onEvent(AuthUiEvent.ConsumeNavigation)
                onExistingUserSignedIn()
            }
            null -> Unit
        }
    }

    AuthScreenContent(
        uiState = uiState,
        onEvent = viewModel::onEvent,
        onSkipToMain = onSkipToMain
    )
}

@Composable
fun AuthScreenContent(
    uiState: AuthUiState,
    onEvent: (AuthUiEvent) -> Unit = {},
    onSkipToMain: () -> Unit = {}
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            colors = cardColors(
                containerColor = ColorPalette.surfaceContainer
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Annavo",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = ColorPalette.primary
                )
                Text(
                    text = when {
                        uiState.currentUser?.isAnonymous == true ->
                            "Link your guest data & unlock unlimited AI recipes"
                        uiState.isSignUpMode -> "Create an account"
                        else -> "Sign in to continue"
                    },
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    color = ColorPalette.onSurfaceVariant
                )

                var email by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var displayName by remember { mutableStateOf("") }
                val context = LocalContext.current
                val coroutineScope = rememberCoroutineScope()

                if (uiState.isSignUpMode) {
                    TextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                TextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    )
                )

                TextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )

                if (uiState.error != null) {
                    Text(
                        text = uiState.error,
                        fontSize = 13.sp,
                        color = ColorPalette.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (uiState.infoMessage != null) {
                    Text(
                        text = uiState.infoMessage,
                        fontSize = 13.sp,
                        color = ColorPalette.secondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Button(
                    onClick = {
                        if (uiState.isSignUpMode) {
                            onEvent(AuthUiEvent.SignUp(email, password, displayName))
                        } else {
                            onEvent(AuthUiEvent.SignIn(email, password))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isLoading
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White
                        )
                    } else {
                        Text(
                            if (uiState.isSignUpMode) "Sign Up" else "Sign In",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!uiState.isSignUpMode) {
                    TextButton(
                        onClick = { onEvent(AuthUiEvent.SendPasswordReset(email)) },
                        enabled = !uiState.isLoading
                    ) {
                        Text(
                            "Forgot Password?",
                            fontSize = 13.sp,
                            color = ColorPalette.primary
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text("OR", fontSize = 12.sp, color = ColorPalette.onSurfaceVariant)
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }

                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val webClientIdRes = context.resources.getIdentifier(
                                "default_web_client_id",
                                "string",
                                context.packageName
                            )
                            val webClientId = if (webClientIdRes != 0) {
                                context.getString(webClientIdRes)
                            } else {
                                ""
                            }
                            if (webClientId.isBlank()) {
                                onEvent(
                                    AuthUiEvent.ReportError(
                                        "Google Sign-In requires SHA-1 and OAuth client setup in Firebase Console (google-services.json)."
                                    )
                                )
                                return@launch
                            }

                            try {
                                val credentialManager = CredentialManager.create(context)
                                val googleIdOption = GetGoogleIdOption.Builder()
                                    .setFilterByAuthorizedAccounts(false)
                                    .setServerClientId(webClientId)
                                    .setAutoSelectEnabled(false)
                                    .build()
                                val request = GetCredentialRequest.Builder()
                                    .addCredentialOption(googleIdOption)
                                    .build()
                                val response = credentialManager.getCredential(
                                    request = request,
                                    context = context
                                )
                                val credential = response.credential
                                if (credential is CustomCredential &&
                                    credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                ) {
                                    val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
                                    onEvent(AuthUiEvent.SignInWithGoogle(googleCredential.idToken))
                                } else {
                                    onEvent(AuthUiEvent.ReportError("Unexpected Google credential response."))
                                }
                            } catch (_: GetCredentialCancellationException) {
                                // User dismissed Google account picker
                            } catch (e: GetCredentialException) {
                                onEvent(
                                    AuthUiEvent.ReportError(
                                        e.errorMessage?.toString() ?: e.message ?: "Google Sign-In unavailable"
                                    )
                                )
                            } catch (e: Exception) {
                                onEvent(
                                    AuthUiEvent.ReportError(
                                        e.message ?: "Google Sign-In failed"
                                    )
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !uiState.isLoading
                ) {
                    Text(
                        "Continue with Google",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = if (uiState.isSignUpMode) "Already have an account?" else "Don't have an account?",
                    fontSize = 14.sp,
                    color = ColorPalette.onSurfaceVariant
                )

                TextButton(
                    onClick = {
                        onEvent(
                            if (uiState.isSignUpMode) AuthUiEvent.NavigateToSignIn else AuthUiEvent.NavigateToSignUp
                        )
                    }
                ) {
                    Text(
                        if (uiState.isSignUpMode) "Sign In" else "Sign Up",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = ColorPalette.primary
                    )
                }

                TextButton(
                    onClick = {
                        if (uiState.currentUser?.isAnonymous == true) {
                            onSkipToMain()
                        } else {
                            onEvent(AuthUiEvent.ContinueAsGuest)
                        }
                    },
                    enabled = !uiState.isLoading
                ) {
                    Text(
                        if (uiState.currentUser?.isAnonymous == true) {
                            "Back to App as Guest"
                        } else {
                            "Continue as Guest"
                        },
                        fontSize = 14.sp,
                        color = ColorPalette.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AuthScreenPreview() {
    AnnavoTheme {
        AuthScreenContent(uiState = AuthUiState())
    }
}
