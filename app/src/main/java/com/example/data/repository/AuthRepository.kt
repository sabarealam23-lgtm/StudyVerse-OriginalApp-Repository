package com.example.data.repository

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.core.model.AuthResult
import com.example.core.model.AuthSessionState
import com.example.core.model.ServiceStatus
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

interface AuthRepository {
    val serviceStatus: ServiceStatus
    val emailPasswordStatus: ServiceStatus
    val sessionState: StateFlow<AuthSessionState>

    suspend fun attemptSilentGoogleSignIn(context: Context): AuthResult
    suspend fun signInWithGoogle(activityContext: Context): AuthResult
    suspend fun signInWithEmail(email: String, password: String): AuthResult
    suspend fun registerWithEmail(fullName: String, email: String, password: String): AuthResult
    suspend fun sendPasswordReset(email: String): AuthResult
    suspend fun sendEmailVerification(): AuthResult
    suspend fun refreshAuthState(): AuthResult
    suspend fun refreshUserProfileSync(): Result<Unit>
    suspend fun signOut(context: Context)
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private fun FirebaseUser.toSessionState(): AuthSessionState.Authenticated {
    return AuthSessionState.Authenticated(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")
            ?: "StudyVerse Learner",
        email = email.orEmpty(),
        photoUrl = photoUrl?.toString(),
        isEmailVerified = isEmailVerified,
        createdAtMillis = metadata?.creationTimestamp
    )
}

class FirebaseAuthRepository(
    private val appContext: Context,
    private val auth: FirebaseAuth,
    private val userProfileRepository: UserProfileRepository
) : AuthRepository {

    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val reloadTicker = MutableStateFlow(0)

    override val serviceStatus: ServiceStatus = ServiceStatus.Connected

    override val emailPasswordStatus: ServiceStatus = ServiceStatus.PendingConfiguration(
        serviceName = "Google Sign-In Active • Email/Password Policy Restricted",
        summary = "Google Sign-In via Credential Manager is live on Firebase project gen-lang-client-0858074461. Direct client Email/Password SDK calls are withheld per AI Studio's Credential-Manager-only security policy."
    )

    override val sessionState: StateFlow<AuthSessionState> = combine(
        auth.authStateFlow(),
        reloadTicker
    ) { user, _ ->
        user?.toSessionState() ?: AuthSessionState.Unauthenticated
    }.stateIn(
        scope = repoScope,
        started = SharingStarted.Eagerly,
        initialValue = auth.currentUser?.toSessionState() ?: AuthSessionState.Unauthenticated
    )

    override suspend fun attemptSilentGoogleSignIn(context: Context): AuthResult {
        val current = auth.currentUser
        if (current != null) {
            ensureProfileSafely(current)
            return AuthResult.Success(current.toSessionState())
        }

        val clientId = resolveWebClientId(context)
            ?: return AuthResult.ProviderNotConfigured(
                "Google Sign-In configuration missing: default_web_client_id not found."
            )

        return try {
            val credentialManager = CredentialManager.create(context)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setServerClientId(clientId)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val result = credentialManager.getCredential(context, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseUser = signInFirebaseWithGoogleToken(googleIdToken)
                AuthResult.Success(firebaseUser.toSessionState())
            } else {
                AuthResult.Cancelled
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: NoCredentialException) {
            AuthResult.Cancelled
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent Google Sign-In cancelled: ${e.message}", e)
            AuthResult.Cancelled
        } catch (e: Exception) {
            Log.w(TAG, "Silent Google Sign-In unavailable: ${e.message}")
            AuthResult.Cancelled
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): AuthResult {
        val clientId = resolveWebClientId(activityContext)
            ?: return AuthResult.ProviderNotConfigured(
                "Google Sign-In configuration missing: default_web_client_id not found."
            )

        val credentialContext = (activityContext as? Activity) ?: appContext
        val credentialManager = CredentialManager.create(credentialContext)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val result = credentialManager.getCredential(credentialContext, request)
            val credential = result.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val firebaseUser = signInFirebaseWithGoogleToken(googleIdToken)
                AuthResult.Success(firebaseUser.toSessionState())
            } else {
                AuthResult.Error("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.message}", e)
            AuthResult.Cancelled
        } catch (e: NoCredentialException) {
            Log.w(TAG, "No Google credential available on device: ${e.message}", e)
            AuthResult.Error("No Google account found on this device. Add a Google account in device settings or try again.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error during Google Sign-In", e)
            AuthResult.Error(e.localizedMessage ?: e.message ?: "Google Sign-In failed.")
        } catch (e: Exception) {
            Log.e(TAG, "Firebase signInWithCredential failed", e)
            AuthResult.Error(e.localizedMessage ?: e.message ?: "Authentication failed.")
        }
    }

    private suspend fun signInFirebaseWithGoogleToken(idToken: String): FirebaseUser {
        val authCredential = GoogleAuthProvider.getCredential(idToken, null)
        val authResult = auth.signInWithCredential(authCredential).await()
        val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
        ensureProfileSafely(user)
        reloadTicker.value += 1
        return user
    }

    private suspend fun ensureProfileSafely(user: FirebaseUser) {
        runCatching {
            userProfileRepository.ensureUserProfile(user)
        }.onFailure { e ->
            Log.w(TAG, "User profile sync skipped/failed after sign-in: ${e.message}", e)
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): AuthResult {
        if (!isValidEmail(email)) {
            return AuthResult.ValidationError("Enter a valid email address.")
        }
        if (password.length < 8) {
            return AuthResult.ValidationError("Password must be at least 8 characters.")
        }
        return AuthResult.ProviderNotConfigured(
            "Direct Email/Password client login is withheld in this build to satisfy AI Studio's Credential-Manager-only security invariant. Use 'Continue with Google' above for live Firebase login."
        )
    }

    override suspend fun registerWithEmail(
        fullName: String,
        email: String,
        password: String
    ): AuthResult {
        if (fullName.trim().length < 2) {
            return AuthResult.ValidationError("Enter your full name (at least 2 characters).")
        }
        if (!isValidEmail(email)) {
            return AuthResult.ValidationError("Enter a valid email address.")
        }
        if (password.length < 8) {
            return AuthResult.ValidationError("Use a strong password of at least 8 characters.")
        }
        return AuthResult.ProviderNotConfigured(
            "Direct Email/Password registration SDK calls are withheld per AI Studio's Credential-Manager-only policy. Use 'Continue with Google' above to register and create your StudyVerse profile."
        )
    }

    override suspend fun sendPasswordReset(email: String): AuthResult {
        if (!isValidEmail(email)) {
            return AuthResult.ValidationError("Enter the email address associated with your account.")
        }
        return AuthResult.ProviderNotConfigured(
            "Password reset UI is disabled alongside direct Email/Password calls in this Google-Sign-In-only build."
        )
    }

    override suspend fun sendEmailVerification(): AuthResult {
        val user = auth.currentUser
            ?: return AuthResult.ValidationError("Sign in first to verify your email address.")
        if (user.isEmailVerified) {
            return AuthResult.Success(user.toSessionState())
        }
        return try {
            user.sendEmailVerification().await()
            AuthResult.Success(user.toSessionState())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Unable to send verification email right now.")
        }
    }

    override suspend fun refreshAuthState(): AuthResult {
        val user = auth.currentUser
            ?: return AuthResult.ValidationError("No active session to refresh.")
        return try {
            user.reload().await()
            val refreshed = auth.currentUser ?: user
            ensureProfileSafely(refreshed)
            reloadTicker.value += 1
            AuthResult.Success(refreshed.toSessionState())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AuthResult.Error(e.localizedMessage ?: "Unable to refresh account state right now.")
        }
    }

    override suspend fun refreshUserProfileSync(): Result<Unit> {
        val user = auth.currentUser ?: return Result.success(Unit)
        return runCatching { userProfileRepository.ensureUserProfile(user) }.fold(
            onSuccess = { it },
            onFailure = { Result.failure(it) }
        )
    }

    override suspend fun signOut(context: Context) {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            runCatching { userProfileRepository.updatePresence(uid, isOnline = false) }
        }
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
            }
        }
    }

    private fun resolveWebClientId(context: Context): String? {
        return runCatching {
            context.getString(R.string.default_web_client_id).takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.contains("@") && trimmed.contains(".") && !trimmed.contains(" ")
    }

    private companion object {
        const val TAG = "StudyVerseAuth"
    }
}
