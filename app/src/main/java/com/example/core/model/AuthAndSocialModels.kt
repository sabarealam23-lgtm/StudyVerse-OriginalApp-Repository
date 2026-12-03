package com.example.core.model

import java.util.Locale

const val PRIMARY_ADMIN_EMAIL: String = "sabarealam23@gmail.com"
const val BACKUP_ADMIN_EMAIL: String = "sabrealam6390@gmail.com"
const val BACKUP_ADMIN_UID: String = "iX7B54JV5IQsOdMF0KcNK9EOlh93"

val ADMIN_VERIFIED_EMAILS: Set<String> = setOf(
    PRIMARY_ADMIN_EMAIL,
    BACKUP_ADMIN_EMAIL
)

fun isAdminAccount(
    uid: String?,
    email: String?,
    isEmailVerified: Boolean
): Boolean {
    if (uid?.trim() == BACKUP_ADMIN_UID) return true
    if (!isEmailVerified) return false
    val normalizedEmail = email?.trim()?.lowercase(Locale.ROOT).orEmpty()
    return normalizedEmail.isNotEmpty() && ADMIN_VERIFIED_EMAILS.contains(normalizedEmail)
}

enum class AuthMode {
    SIGN_IN,
    REGISTER,
    FORGOT_PASSWORD
}

sealed interface AuthSessionState {
    data object Unauthenticated : AuthSessionState
    data class Authenticated(
        val uid: String,
        val displayName: String,
        val email: String,
        val photoUrl: String? = null,
        val isEmailVerified: Boolean = false,
        val createdAtMillis: Long? = null
    ) : AuthSessionState {
        val isAdmin: Boolean
            get() = isAdminAccount(
                uid = uid,
                email = email,
                isEmailVerified = isEmailVerified
            )
    }
}

sealed interface AuthResult {
    data class Success(val session: AuthSessionState.Authenticated) : AuthResult
    data object Cancelled : AuthResult
    data class ProviderNotConfigured(val message: String) : AuthResult
    data class ValidationError(val message: String) : AuthResult
    data class Error(val message: String) : AuthResult
}

enum class FriendInboxTab(val label: String) {
    DIRECT_MESSAGES("Chats"),
    REQUESTS("Requests"),
    FIND_PEERS("Find Peers")
}

enum class ReelFeedTab(val label: String) {
    FOR_YOU("For You"),
    EXAM_SHORTS("Exam Shorts"),
    QUICK_CONCEPTS("Quick Concepts")
}

enum class CameraCaptureMode(val label: String, val hint: String) {
    SOLVE_DOUBT("Solve Doubt", "Frame a math, science, or exam question to send to AI Tutor"),
    SCAN_NOTES("Scan Notes", "Capture handwritten or printed notes cleanly"),
    TEXT_EXTRACT("Text Capture", "Align printed paragraphs inside the frame")
}
