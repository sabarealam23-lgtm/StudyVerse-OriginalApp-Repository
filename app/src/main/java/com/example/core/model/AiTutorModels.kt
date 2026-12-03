package com.example.core.model

import android.net.Uri
import androidx.annotation.Keep
import androidx.compose.ui.graphics.vector.ImageVector
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface AiAttachment {
    val id: String
    val displayName: String

    data class ImageAttachment(
        override val id: String,
        override val displayName: String,
        val uri: Uri,
        val fromCamera: Boolean
    ) : AiAttachment

    data class PdfAttachment(
        override val id: String,
        override val displayName: String,
        val uri: Uri
    ) : AiAttachment
}

enum class AiMessageRole {
    USER,
    ASSISTANT,
    SYSTEM_PENDING,
    ERROR
}

data class AiChatMessage(
    val id: String,
    val role: AiMessageRole,
    val text: String,
    val subjectTag: String? = null,
    val attachments: List<AiAttachment> = emptyList(),
    val attachmentNames: List<String> = emptyList(),
    val timestampLabel: String,
    val canRegenerate: Boolean = false
)

data class AiConversationSummary(
    val id: String,
    val title: String,
    val subject: String,
    val updatedLabel: String,
    val lastMessagePreview: String = "",
    val messageCount: Int = 0,
    val updatedAtMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class AiTutorSessionDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val title: String = "",
    val subject: String = "",
    val lastMessagePreview: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiTutorMessageDoc(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val sessionId: String = "",
    val role: String = "user",
    val text: String = "",
    val subjectTag: String? = null,
    val attachmentNames: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SuggestedQuestion(
    val id: String,
    val subject: String,
    val prompt: String,
    val icon: ImageVector
)

data class AiSubjectShortcut(
    val id: String,
    val label: String,
    val icon: ImageVector
)

sealed interface AiResponseState {
    data object Idle : AiResponseState
    data object Loading : AiResponseState
    data class IntegrationPending(val message: String) : AiResponseState
    data class Error(val message: String) : AiResponseState
}
