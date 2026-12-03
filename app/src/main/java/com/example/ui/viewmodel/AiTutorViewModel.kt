package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.AiAttachment
import com.example.core.model.AiChatMessage
import com.example.core.model.AiConversationSummary
import com.example.core.model.AiMessageRole
import com.example.core.model.AiResponseState
import com.example.core.model.AiSubjectShortcut
import com.example.core.model.AiTutorMessageDoc
import com.example.core.model.AiTutorSessionDoc
import com.example.core.model.ServiceStatus
import com.example.core.model.SuggestedQuestion
import com.example.data.repository.AiStreamEvent
import com.example.data.repository.AiTutorRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AiTutorUiState(
    val serviceStatus: ServiceStatus,
    val inputText: String = "",
    val selectedSubject: String? = null,
    val pendingAttachments: List<AiAttachment> = emptyList(),
    val messages: List<AiChatMessage> = emptyList(),
    val responseState: AiResponseState = AiResponseState.Idle,
    val subjectShortcuts: List<AiSubjectShortcut> = emptyList(),
    val suggestedQuestions: List<SuggestedQuestion> = emptyList(),
    val recentConversations: List<AiConversationSummary> = emptyList(),
    val activeSessionId: String? = null,
    val activeSessionTitle: String? = null,
    val isCloudSyncEnabled: Boolean = false,
    val isHistoryLoading: Boolean = false,
    val isLoadingSessionMessages: Boolean = false,
    val historyErrorMessage: String? = null,
    val speakingMessageId: String? = null,
    val voiceStatusMessage: String? = null
)

class AiTutorViewModel(
    private val aiTutorRepository: AiTutorRepository,
    private val currentUserId: String? = null
) : ViewModel() {

    private val isSignedIn: Boolean = !currentUserId.isNullOrBlank()

    private val _uiState = MutableStateFlow(
        AiTutorUiState(
            serviceStatus = aiTutorRepository.serviceStatus,
            subjectShortcuts = aiTutorRepository.getSubjectShortcuts(),
            suggestedQuestions = aiTutorRepository.getSuggestedQuestions(),
            recentConversations = aiTutorRepository.getRecentConversations(),
            isCloudSyncEnabled = isSignedIn,
            isHistoryLoading = isSignedIn
        )
    )
    val uiState: StateFlow<AiTutorUiState> = _uiState.asStateFlow()

    private var activeRequestJob: Job? = null
    private var sessionsObserverJob: Job? = null
    private var messagesObserverJob: Job? = null

    private var persistedMessages: List<AiChatMessage> = emptyList()
    private val localOverlayMessages = LinkedHashMap<String, AiChatMessage>()

    private val timeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())
    private val dateFormatter = SimpleDateFormat("MMM d", Locale.getDefault())

    init {
        if (isSignedIn && currentUserId != null) {
            observeCloudSessions(currentUserId)
        }
    }

    private fun observeCloudSessions(userId: String) {
        sessionsObserverJob?.cancel()
        sessionsObserverJob = viewModelScope.launch {
            aiTutorRepository.observeSessions(userId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Failed to observe AI Tutor sessions", error)
                    _uiState.update {
                        it.copy(
                            isHistoryLoading = false,
                            historyErrorMessage = "Unable to sync chat history right now."
                        )
                    }
                }
                .collect { docs ->
                    val summaries = docs.map { it.toConversationSummary() }
                    _uiState.update { state ->
                        val refreshedTitle = state.activeSessionId?.let { activeId ->
                            summaries.firstOrNull { it.id == activeId }?.title
                        } ?: state.activeSessionTitle
                        state.copy(
                            recentConversations = summaries,
                            activeSessionTitle = refreshedTitle,
                            isHistoryLoading = false,
                            historyErrorMessage = null
                        )
                    }
                }
        }
    }

    private fun observeCloudSessionMessages(userId: String, sessionId: String) {
        messagesObserverJob?.cancel()
        messagesObserverJob = viewModelScope.launch {
            aiTutorRepository.observeSessionMessages(userId, sessionId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.e(TAG, "Failed to observe AI Tutor messages for $sessionId", error)
                    _uiState.update {
                        it.copy(
                            isLoadingSessionMessages = false,
                            historyErrorMessage = "Unable to load messages for this chat."
                        )
                    }
                }
                .collect { docs ->
                    persistedMessages = docs.map { it.toChatMessage() }
                    val persistedIds = persistedMessages.mapTo(HashSet()) { it.id }
                    // Preserve local attachment thumbnails if still in memory, otherwise drop synced overlay
                    val iter = localOverlayMessages.entries.iterator()
                    while (iter.hasNext()) {
                        val entry = iter.next()
                        if (entry.key in persistedIds && entry.value.attachments.isEmpty()) {
                            iter.remove()
                        }
                    }
                    publishMergedMessages(isLoadingMessages = false)
                }
        }
    }

    private fun publishMergedMessages(
        isLoadingMessages: Boolean? = null,
        responseState: AiResponseState? = null
    ) {
        val merged = mutableListOf<AiChatMessage>()
        val seenIds = HashSet<String>()

        persistedMessages.forEach { persisted ->
            val overlay = localOverlayMessages[persisted.id]
            val combined = if (overlay != null && overlay.attachments.isNotEmpty()) {
                persisted.copy(attachments = overlay.attachments)
            } else {
                persisted
            }
            merged += combined
            seenIds += persisted.id
        }

        localOverlayMessages.values.forEach { localMsg ->
            if (localMsg.id !in seenIds) {
                merged += localMsg
                seenIds += localMsg.id
            }
        }

        _uiState.update { state ->
            state.copy(
                messages = merged,
                isLoadingSessionMessages = isLoadingMessages ?: state.isLoadingSessionMessages,
                responseState = responseState ?: state.responseState
            )
        }
    }

    fun onInputTextChange(text: String) {
        _uiState.update { it.copy(inputText = text, voiceStatusMessage = null) }
    }

    fun selectSubject(subjectLabel: String?) {
        _uiState.update { state ->
            val next = if (state.selectedSubject == subjectLabel) null else subjectLabel
            state.copy(selectedSubject = next)
        }
    }

    fun applyInitialContext(subject: String?, imageUri: Uri?) {
        _uiState.update { state ->
            val updatedAttachments = if (imageUri != null && state.pendingAttachments.none {
                    it is AiAttachment.ImageAttachment && it.uri == imageUri
                }
            ) {
                state.pendingAttachments + AiAttachment.ImageAttachment(
                    id = UUID.randomUUID().toString(),
                    displayName = "Captured study photo",
                    uri = imageUri,
                    fromCamera = true
                )
            } else {
                state.pendingAttachments
            }
            state.copy(
                selectedSubject = subject ?: state.selectedSubject,
                pendingAttachments = updatedAttachments
            )
        }
    }

    fun addImageAttachment(uri: Uri, displayName: String, fromCamera: Boolean) {
        val attachment = AiAttachment.ImageAttachment(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            uri = uri,
            fromCamera = fromCamera
        )
        _uiState.update { state ->
            state.copy(pendingAttachments = state.pendingAttachments + attachment)
        }
    }

    fun addPdfAttachment(uri: Uri, displayName: String) {
        val attachment = AiAttachment.PdfAttachment(
            id = UUID.randomUUID().toString(),
            displayName = displayName,
            uri = uri
        )
        _uiState.update { state ->
            state.copy(pendingAttachments = state.pendingAttachments + attachment)
        }
    }

    fun removeAttachment(attachmentId: String) {
        _uiState.update { state ->
            state.copy(pendingAttachments = state.pendingAttachments.filterNot { it.id == attachmentId })
        }
    }

    fun useSuggestedQuestion(question: SuggestedQuestion) {
        _uiState.update { state ->
            state.copy(
                selectedSubject = question.subject,
                inputText = question.prompt
            )
        }
    }

    fun appendVoiceTranscript(transcript: String) {
        val clean = transcript.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val combined = if (state.inputText.isBlank()) clean else "${state.inputText.trim()} $clean"
            state.copy(inputText = combined, voiceStatusMessage = null)
        }
    }

    fun setVoiceStatusMessage(message: String?) {
        _uiState.update { it.copy(voiceStatusMessage = message) }
    }

    fun setSpeakingMessageId(messageId: String?) {
        _uiState.update { it.copy(speakingMessageId = messageId) }
    }

    fun selectSession(sessionId: String) {
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return
        if (_uiState.value.activeSessionId == sessionId && _uiState.value.messages.isNotEmpty()) {
            return
        }
        activeRequestJob?.cancel()
        persistedMessages = emptyList()
        localOverlayMessages.clear()
        val summary = _uiState.value.recentConversations.firstOrNull { it.id == sessionId }
        _uiState.update {
            it.copy(
                activeSessionId = sessionId,
                activeSessionTitle = summary?.title ?: "Study Chat",
                selectedSubject = summary?.subject?.takeIf { sub -> sub.isNotBlank() },
                messages = emptyList(),
                pendingAttachments = emptyList(),
                responseState = AiResponseState.Idle,
                isLoadingSessionMessages = true,
                speakingMessageId = null,
                voiceStatusMessage = null
            )
        }
        observeCloudSessionMessages(uid, sessionId)
    }

    fun deleteSession(sessionId: String) {
        val uid = currentUserId?.takeIf { it.isNotBlank() } ?: return
        val wasActive = _uiState.value.activeSessionId == sessionId
        if (wasActive) {
            startNewConversation()
        }
        viewModelScope.launch {
            val result = aiTutorRepository.deleteSession(uid, sessionId)
            if (result.isFailure) {
                _uiState.update {
                    it.copy(voiceStatusMessage = "Could not delete chat right now. Please try again.")
                }
            }
        }
    }

    fun startNewConversation() {
        activeRequestJob?.cancel()
        messagesObserverJob?.cancel()
        persistedMessages = emptyList()
        localOverlayMessages.clear()
        _uiState.update {
            it.copy(
                activeSessionId = null,
                activeSessionTitle = null,
                messages = emptyList(),
                pendingAttachments = emptyList(),
                responseState = AiResponseState.Idle,
                isLoadingSessionMessages = false,
                speakingMessageId = null,
                voiceStatusMessage = null
            )
        }
    }

    fun dismissResponseBanner() {
        _uiState.update { it.copy(responseState = AiResponseState.Idle) }
    }

    fun sendQuestion() {
        val currentState = _uiState.value
        val prompt = currentState.inputText.trim()
        val attachments = currentState.pendingAttachments
        if (prompt.isEmpty() && attachments.isEmpty()) return

        val effectivePrompt = prompt.ifEmpty { "Please analyze the attached study material." }
        val priorHistory = currentState.messages
        val userMessageId = "m_${UUID.randomUUID()}"
        val attachmentNames = attachments.map { it.displayName }

        val userMessage = AiChatMessage(
            id = userMessageId,
            role = AiMessageRole.USER,
            text = effectivePrompt,
            subjectTag = currentState.selectedSubject,
            attachments = attachments,
            attachmentNames = attachmentNames,
            timestampLabel = timeFormatter.format(Date())
        )

        val uid = currentUserId?.takeIf { it.isNotBlank() }
        val existingSessionId = currentState.activeSessionId
        val isNewSession = existingSessionId == null
        val targetSessionId = existingSessionId ?: "s_${UUID.randomUUID()}"
        val targetSessionTitle = if (isNewSession) {
            generateSessionTitle(effectivePrompt, currentState.selectedSubject)
        } else {
            currentState.activeSessionTitle ?: "Study Chat"
        }

        localOverlayMessages[userMessageId] = userMessage

        _uiState.update {
            it.copy(
                inputText = "",
                pendingAttachments = emptyList(),
                activeSessionId = if (uid != null) targetSessionId else it.activeSessionId,
                activeSessionTitle = if (uid != null) targetSessionTitle else it.activeSessionTitle,
                responseState = AiResponseState.Loading
            )
        }
        publishMergedMessages(responseState = AiResponseState.Loading)

        if (uid != null) {
            viewModelScope.launch {
                val saveResult = aiTutorRepository.saveUserMessage(
                    userId = uid,
                    sessionId = targetSessionId,
                    isNewSession = isNewSession,
                    sessionTitle = targetSessionTitle,
                    subject = currentState.selectedSubject,
                    messageId = userMessageId,
                    text = effectivePrompt,
                    attachmentNames = attachmentNames
                )
                if (saveResult.isSuccess && isNewSession && _uiState.value.activeSessionId == targetSessionId) {
                    observeCloudSessionMessages(uid, targetSessionId)
                }
            }
        }

        executeTutorRequest(
            sessionId = targetSessionId,
            prompt = effectivePrompt,
            subject = currentState.selectedSubject,
            attachments = attachments,
            conversationHistory = priorHistory
        )
    }

    fun regenerateLastRequest() {
        val state = _uiState.value
        val lastUserIndex = state.messages.indexOfLast { it.role == AiMessageRole.USER }
        if (lastUserIndex < 0) return
        val lastUserMessage = state.messages[lastUserIndex]
        val historyBeforeLastUser = state.messages.take(lastUserIndex)
        val sessionId = state.activeSessionId ?: "s_${UUID.randomUUID()}"

        _uiState.update { it.copy(responseState = AiResponseState.Loading) }
        executeTutorRequest(
            sessionId = sessionId,
            prompt = lastUserMessage.text,
            subject = lastUserMessage.subjectTag,
            attachments = lastUserMessage.attachments,
            conversationHistory = historyBeforeLastUser
        )
    }

    private fun executeTutorRequest(
        sessionId: String,
        prompt: String,
        subject: String?,
        attachments: List<AiAttachment>,
        conversationHistory: List<AiChatMessage>
    ) {
        activeRequestJob?.cancel()
        val uid = currentUserId?.takeIf { it.isNotBlank() }

        activeRequestJob = viewModelScope.launch {
            var streamingMessageId: String? = null
            aiTutorRepository.askTutor(
                prompt = prompt,
                subject = subject,
                attachments = attachments,
                conversationHistory = conversationHistory
            ).collect { event ->
                when (event) {
                    AiStreamEvent.Loading -> {
                        _uiState.update { it.copy(responseState = AiResponseState.Loading) }
                    }

                    is AiStreamEvent.IntegrationPending -> {
                        val pendingId = "m_${UUID.randomUUID()}"
                        localOverlayMessages[pendingId] = AiChatMessage(
                            id = pendingId,
                            role = AiMessageRole.SYSTEM_PENDING,
                            text = event.notice,
                            subjectTag = subject,
                            timestampLabel = timeFormatter.format(Date()),
                            canRegenerate = true
                        )
                        publishMergedMessages(
                            responseState = AiResponseState.IntegrationPending(event.notice)
                        )
                    }

                    is AiStreamEvent.ContentChunk -> {
                        val targetId = streamingMessageId ?: "m_${UUID.randomUUID()}".also {
                            streamingMessageId = it
                        }
                        val existing = localOverlayMessages[targetId]
                        localOverlayMessages[targetId] = existing?.copy(text = event.text)
                            ?: AiChatMessage(
                                id = targetId,
                                role = AiMessageRole.ASSISTANT,
                                text = event.text,
                                subjectTag = subject,
                                timestampLabel = timeFormatter.format(Date()),
                                canRegenerate = false
                            )
                        publishMergedMessages(responseState = AiResponseState.Idle)
                    }

                    is AiStreamEvent.Completed -> {
                        val targetId = streamingMessageId ?: "m_${UUID.randomUUID()}".also {
                            streamingMessageId = it
                        }
                        val existing = localOverlayMessages[targetId]
                        localOverlayMessages[targetId] = existing?.copy(
                            text = event.fullText,
                            canRegenerate = true
                        ) ?: AiChatMessage(
                            id = targetId,
                            role = AiMessageRole.ASSISTANT,
                            text = event.fullText,
                            subjectTag = subject,
                            timestampLabel = timeFormatter.format(Date()),
                            canRegenerate = true
                        )
                        publishMergedMessages(responseState = AiResponseState.Idle)

                        if (uid != null && _uiState.value.activeSessionId == sessionId) {
                            launch {
                                aiTutorRepository.saveAssistantMessage(
                                    userId = uid,
                                    sessionId = sessionId,
                                    messageId = targetId,
                                    role = "assistant",
                                    text = event.fullText,
                                    subject = subject
                                )
                            }
                        }
                    }

                    is AiStreamEvent.Failed -> {
                        val errorId = "m_${UUID.randomUUID()}"
                        localOverlayMessages[errorId] = AiChatMessage(
                            id = errorId,
                            role = AiMessageRole.ERROR,
                            text = event.errorMessage,
                            subjectTag = subject,
                            timestampLabel = timeFormatter.format(Date()),
                            canRegenerate = true
                        )
                        publishMergedMessages(
                            responseState = AiResponseState.Error(event.errorMessage)
                        )
                    }
                }
            }
        }
    }

    private fun AiTutorSessionDoc.toConversationSummary(): AiConversationSummary {
        val updatedDate = (updatedAt ?: createdAt)?.toDate()
        val updatedMs = updatedDate?.time ?: 0L
        return AiConversationSummary(
            id = id,
            title = title.ifBlank { "Study Chat" },
            subject = subject,
            updatedLabel = formatRelativeTimestamp(updatedMs),
            lastMessagePreview = lastMessagePreview,
            messageCount = messageCount.toInt().coerceAtLeast(0),
            updatedAtMillis = updatedMs
        )
    }

    private fun AiTutorMessageDoc.toChatMessage(): AiChatMessage {
        val mappedRole = when (role.lowercase(Locale.ROOT)) {
            "user" -> AiMessageRole.USER
            "error" -> AiMessageRole.ERROR
            else -> AiMessageRole.ASSISTANT
        }
        val tsDate = createdAt?.toDate()
        val label = if (tsDate != null) timeFormatter.format(tsDate) else ""
        return AiChatMessage(
            id = id,
            role = mappedRole,
            text = text,
            subjectTag = subjectTag?.takeIf { it.isNotBlank() },
            attachmentNames = attachmentNames,
            timestampLabel = label,
            canRegenerate = mappedRole == AiMessageRole.ASSISTANT || mappedRole == AiMessageRole.ERROR
        )
    }

    private fun formatRelativeTimestamp(timestampMs: Long): String {
        if (timestampMs <= 0L) return "Just now"
        val now = System.currentTimeMillis()
        val diffMs = (now - timestampMs).coerceAtLeast(0L)
        val minutes = diffMs / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days < 7L -> "${days}d ago"
            else -> dateFormatter.format(Date(timestampMs))
        }
    }

    private fun generateSessionTitle(prompt: String, subject: String?): String {
        val normalized = prompt
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty()) {
            return subject?.takeIf { it.isNotBlank() }?.let { "$it Study Chat" } ?: "Study Chat"
        }
        if (normalized.length <= 54) return normalized
        val cut = normalized.substring(0, 54)
        val lastSpace = cut.lastIndexOf(' ')
        return if (lastSpace >= 24) {
            "${cut.substring(0, lastSpace).trimEnd(',', '.', ':', ';')}..."
        } else {
            "${cut.trimEnd()}..."
        }
    }

    companion object {
        private const val TAG = "AiTutorViewModel"

        fun factory(
            repository: AiTutorRepository,
            currentUserId: String? = null
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AiTutorViewModel(
                        aiTutorRepository = repository,
                        currentUserId = currentUserId
                    ) as T
                }
            }
    }
}
