package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.AuthMode
import com.example.core.model.AuthResult
import com.example.core.model.AuthSessionState
import com.example.core.model.ServiceStatus
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val mode: AuthMode = AuthMode.SIGN_IN,
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    val validationError: String? = null,
    val providerNotice: String? = null,
    val statusMessage: String? = null,
    val sessionState: AuthSessionState = AuthSessionState.Unauthenticated,
    val serviceStatus: ServiceStatus,
    val emailPasswordStatus: ServiceStatus
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(
            sessionState = authRepository.sessionState.value,
            serviceStatus = authRepository.serviceStatus,
            emailPasswordStatus = authRepository.emailPasswordStatus
        )
    )
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.sessionState.collect { session ->
                _uiState.update { it.copy(sessionState = session) }
            }
        }
    }

    fun switchMode(mode: AuthMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                validationError = null,
                providerNotice = null,
                statusMessage = null
            )
        }
    }

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, validationError = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, validationError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, validationError = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update { it.copy(confirmPassword = value, validationError = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun submitEmailAuth() {
        val state = _uiState.value
        if (state.mode == AuthMode.REGISTER && state.password != state.confirmPassword) {
            _uiState.update { it.copy(validationError = "Passwords do not match.") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    validationError = null,
                    providerNotice = null,
                    statusMessage = null
                )
            }
            val result = when (state.mode) {
                AuthMode.SIGN_IN -> authRepository.signInWithEmail(state.email, state.password)
                AuthMode.REGISTER -> authRepository.registerWithEmail(
                    state.fullName,
                    state.email,
                    state.password
                )
                AuthMode.FORGOT_PASSWORD -> authRepository.sendPasswordReset(state.email)
            }
            handleAuthResult(result)
        }
    }

    fun submitGoogleSignIn(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSubmitting = true,
                    validationError = null,
                    providerNotice = null,
                    statusMessage = null
                )
            }
            val result = authRepository.signInWithGoogle(activityContext)
            handleAuthResult(result)
        }
    }

    fun sendEmailVerification() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationError = null, statusMessage = null) }
            when (val result = authRepository.sendEmailVerification()) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        statusMessage = if (result.session.isEmailVerified) {
                            "Email is already verified."
                        } else {
                            "Verification email sent."
                        }
                    )
                }
                is AuthResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, validationError = result.message)
                }
                is AuthResult.ValidationError -> _uiState.update {
                    it.copy(isSubmitting = false, validationError = result.message)
                }
                is AuthResult.ProviderNotConfigured -> _uiState.update {
                    it.copy(isSubmitting = false, providerNotice = result.message)
                }
                AuthResult.Cancelled -> _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun refreshVerificationStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, validationError = null, statusMessage = null) }
            when (val result = authRepository.refreshAuthState()) {
                is AuthResult.Success -> _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        statusMessage = if (result.session.isEmailVerified) {
                            "Account verified and synced with Cloud Firestore."
                        } else {
                            "Email is still unverified. Check your inbox and tap Refresh again."
                        }
                    )
                }
                is AuthResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, validationError = result.message)
                }
                is AuthResult.ValidationError -> _uiState.update {
                    it.copy(isSubmitting = false, validationError = result.message)
                }
                is AuthResult.ProviderNotConfigured -> _uiState.update {
                    it.copy(isSubmitting = false, providerNotice = result.message)
                }
                AuthResult.Cancelled -> _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            authRepository.signOut(context)
            _uiState.update {
                it.copy(
                    isSubmitting = false,
                    statusMessage = "Signed out of StudyVerse."
                )
            }
        }
    }

    private fun handleAuthResult(result: AuthResult) {
        when (result) {
            is AuthResult.Success -> {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        statusMessage = "Signed in as ${result.session.displayName}"
                    )
                }
            }

            AuthResult.Cancelled -> {
                _uiState.update { it.copy(isSubmitting = false) }
            }

            is AuthResult.ValidationError -> {
                _uiState.update {
                    it.copy(isSubmitting = false, validationError = result.message)
                }
            }

            is AuthResult.ProviderNotConfigured -> {
                _uiState.update {
                    it.copy(isSubmitting = false, providerNotice = result.message)
                }
            }

            is AuthResult.Error -> {
                _uiState.update {
                    it.copy(isSubmitting = false, validationError = result.message)
                }
            }
        }
    }

    companion object {
        fun factory(repository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AuthViewModel(repository) as T
                }
            }
    }
}
