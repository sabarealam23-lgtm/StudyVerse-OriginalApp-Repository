package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spellcheck
import com.example.BuildConfig
import com.example.core.model.AiAttachment
import com.example.core.model.AiChatMessage
import com.example.core.model.AiConversationSummary
import com.example.core.model.AiMessageRole
import com.example.core.model.AiSubjectShortcut
import com.example.core.model.AiTutorMessageDoc
import com.example.core.model.AiTutorSessionDoc
import com.example.core.model.ServiceStatus
import com.example.core.model.SuggestedQuestion
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class AiTutorModelOption(
    val id: String,
    val displayName: String,
    val pillLabel: String,
    val subtitle: String,
    val tierTag: String,
    val isAuto: Boolean = false
)

enum class AiResponseStyle(
    val id: String,
    val label: String,
    val instructionSuffix: String
) {
    BALANCED(
        id = "balanced",
        label = "Balanced",
        instructionSuffix = "Give clear, well-structured, exam-oriented answers."
    ),
    CONCISE(
        id = "concise",
        label = "Concise",
        instructionSuffix = "Keep answers crisp, brief, and high-yield with short bullet points."
    ),
    STEP_BY_STEP(
        id = "step_by_step",
        label = "Step-by-Step",
        instructionSuffix = "Break the solution into clear numbered steps showing intermediate reasoning and formulas."
    ),
    EXAM_READY(
        id = "exam_ready",
        label = "Exam Ready",
        instructionSuffix = "Include key definitions, high-scoring points, common exam traps, and a short summary takeaway."
    )
}

object AiTutorPreferencesStore {
    private const val PREFS_NAME = "studyverse_ai_tutor_prefs"
    private const val KEY_SELECTED_MODEL = "selected_model_id"
    private const val KEY_RESPONSE_STYLE = "response_style_id"

    private const val MODEL_MARKER_PREFIX = "\n\n[[model:"
    private const val MODEL_MARKER_SUFFIX = "]]"
    private val MODEL_MARKER_REGEX = Regex("\\s*\\[\\[model:([a-zA-Z0-9._-]+)]]\\s*$")

    val AUTO_MODEL = AiTutorModelOption(
        id = "auto",
        displayName = "Auto (Best Available)",
        pillLabel = "Auto (Best)",
        subtitle = "Automatically picks the best live free model",
        tierTag = "Auto",
        isAuto = true
    )

    val FREE_PRIORITY_MODELS: List<AiTutorModelOption> = listOf(
        AiTutorModelOption(
            id = "gemini-3.5-pro",
            displayName = "Gemini 3.5 Pro",
            pillLabel = "3.5 Pro",
            subtitle = "Deep reasoning & complex exam problems",
            tierTag = "Pro"
        ),
        AiTutorModelOption(
            id = "gemini-3.5-flash",
            displayName = "Gemini 3.5 Flash",
            pillLabel = "3.5 Flash",
            subtitle = "Fast next-gen study assistant",
            tierTag = "Fast"
        ),
        AiTutorModelOption(
            id = "gemini-3-pro-preview",
            displayName = "Gemini 3 Pro Preview",
            pillLabel = "3 Pro",
            subtitle = "Preview flagship reasoning model",
            tierTag = "Preview"
        ),
        AiTutorModelOption(
            id = "gemini-3-flash-preview",
            displayName = "Gemini 3 Flash Preview",
            pillLabel = "3 Flash",
            subtitle = "Fast preview multimodal tutor",
            tierTag = "Preview"
        ),
        AiTutorModelOption(
            id = "gemini-2.5-pro",
            displayName = "Gemini 2.5 Pro",
            pillLabel = "2.5 Pro",
            subtitle = "Strong math, science & exam analysis",
            tierTag = "Pro"
        ),
        AiTutorModelOption(
            id = "gemini-2.5-flash",
            displayName = "Gemini 2.5 Flash",
            pillLabel = "2.5 Flash",
            subtitle = "Balanced speed & daily study accuracy",
            tierTag = "Fast"
        ),
        AiTutorModelOption(
            id = "gemini-2.5-flash-lite",
            displayName = "Gemini 2.5 Flash-Lite",
            pillLabel = "2.5 Lite",
            subtitle = "Ultra-fast lightweight study replies",
            tierTag = "Lite"
        ),
        AiTutorModelOption(
            id = "gemini-2.0-flash",
            displayName = "Gemini 2.0 Flash",
            pillLabel = "2.0 Flash",
            subtitle = "Reliable high-availability flash model",
            tierTag = "Stable"
        ),
        AiTutorModelOption(
            id = "gemini-2.0-flash-lite",
            displayName = "Gemini 2.0 Flash-Lite",
            pillLabel = "2.0 Lite",
            subtitle = "Lightweight free fallback model",
            tierTag = "Lite"
        )
    )

    val ALL_SELECTABLE_MODELS: List<AiTutorModelOption> = listOf(AUTO_MODEL) + FREE_PRIORITY_MODELS

    // Proven high-availability free-tier models first for Auto (Best Available) failover,
    // followed by preview & newer models so Auto answers fast without wasted 404 hops.
    val AUTO_FAILOVER_ORDER: List<AiTutorModelOption> = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-2.5-flash-lite",
        "gemini-2.0-flash",
        "gemini-2.0-flash-lite",
        "gemini-3-flash-preview",
        "gemini-3-pro-preview",
        "gemini-3.5-flash",
        "gemini-3.5-pro"
    ).mapNotNull { id -> FREE_PRIORITY_MODELS.firstOrNull { it.id == id } }

    @Volatile
    private var initialized = false

    private val _selectedModel = MutableStateFlow(AUTO_MODEL)
    val selectedModel: StateFlow<AiTutorModelOption> = _selectedModel.asStateFlow()

    private val _responseStyle = MutableStateFlow(AiResponseStyle.BALANCED)
    val responseStyle: StateFlow<AiResponseStyle> = _responseStyle.asStateFlow()

    private val _activeTryingModelLabel = MutableStateFlow<String?>(null)
    val activeTryingModelLabel: StateFlow<String?> = _activeTryingModelLabel.asStateFlow()

    fun ensureInitialized(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedModelId = prefs.getString(KEY_SELECTED_MODEL, AUTO_MODEL.id).orEmpty()
            val savedStyleId = prefs.getString(KEY_RESPONSE_STYLE, AiResponseStyle.BALANCED.id).orEmpty()
            _selectedModel.value = findModelById(savedModelId) ?: AUTO_MODEL
            _responseStyle.value = AiResponseStyle.entries.firstOrNull { it.id == savedStyleId }
                ?: AiResponseStyle.BALANCED
            initialized = true
        }
    }

    fun selectModel(context: Context?, model: AiTutorModelOption) {
        _selectedModel.value = model
        context?.applicationContext
            ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_SELECTED_MODEL, model.id)
            ?.apply()
    }

    fun selectResponseStyle(context: Context?, style: AiResponseStyle) {
        _responseStyle.value = style
        context?.applicationContext
            ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            ?.edit()
            ?.putString(KEY_RESPONSE_STYLE, style.id)
            ?.apply()
    }

    internal fun setActiveTryingModel(label: String?) {
        _activeTryingModelLabel.value = label
    }

    fun findModelById(modelId: String): AiTutorModelOption? {
        return ALL_SELECTABLE_MODELS.firstOrNull { it.id.equals(modelId, ignoreCase = true) }
    }

    fun displayNameForModelId(modelId: String): String {
        findModelById(modelId)?.let { return it.displayName }
        return modelId
            .split('-', '_')
            .filter { it.isNotBlank() }
            .joinToString(" ") { segment ->
                segment.replaceFirstChar { ch ->
                    if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                }
            }
            .ifBlank { "Gemini" }
    }

    fun appendModelBadgeMarker(cleanText: String, modelId: String): String {
        val stripped = stripModelBadgeMarker(cleanText)
        if (stripped.isBlank() || modelId.isBlank()) return stripped
        return "$stripped$MODEL_MARKER_PREFIX$modelId$MODEL_MARKER_SUFFIX"
    }

    fun stripModelBadgeMarker(rawText: String): String {
        return MODEL_MARKER_REGEX.replace(rawText, "").trimEnd()
    }

    fun parseModelBadge(rawText: String): Pair<String, String?> {
        val match = MODEL_MARKER_REGEX.find(rawText) ?: return rawText to null
        val modelId = match.groupValues.getOrNull(1)?.trim().orEmpty()
        val body = rawText.removeRange(match.range).trimEnd()
        val label = if (modelId.isNotEmpty()) displayNameForModelId(modelId) else null
        return body to label
    }
}

sealed interface AiStreamEvent {
    data object Loading : AiStreamEvent
    data class IntegrationPending(val notice: String) : AiStreamEvent
    data class ContentChunk(val text: String) : AiStreamEvent
    data class Completed(val fullText: String) : AiStreamEvent
    data class Failed(val errorMessage: String) : AiStreamEvent
}

interface AiTutorRepository {
    val serviceStatus: ServiceStatus
    fun getSubjectShortcuts(): List<AiSubjectShortcut>
    fun getSuggestedQuestions(): List<SuggestedQuestion>
    fun getRecentConversations(): List<AiConversationSummary>
    fun askTutor(
        prompt: String,
        subject: String?,
        attachments: List<AiAttachment>,
        conversationHistory: List<AiChatMessage> = emptyList()
    ): Flow<AiStreamEvent>

    fun observeSessions(userId: String): Flow<List<AiTutorSessionDoc>> = flowOf(emptyList())
    fun observeSessionMessages(userId: String, sessionId: String): Flow<List<AiTutorMessageDoc>> =
        flowOf(emptyList())

    suspend fun saveUserMessage(
        userId: String,
        sessionId: String,
        isNewSession: Boolean,
        sessionTitle: String,
        subject: String?,
        messageId: String,
        text: String,
        attachmentNames: List<String>
    ): Result<Unit> = Result.success(Unit)

    suspend fun saveAssistantMessage(
        userId: String,
        sessionId: String,
        messageId: String,
        role: String,
        text: String,
        subject: String?
    ): Result<Unit> = Result.success(Unit)

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> = Result.success(Unit)
}

class FirebaseAiTutorRepository(
    private val appContext: Context,
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : AiTutorRepository {

    init {
        AiTutorPreferencesStore.ensureInitialized(appContext)
    }

    private data class DirectModelReply(
        val modelId: String,
        val text: String
    )

    // Session-scoped failover memory so Auto routes past unavailable (404) or temporarily rate-limited models quickly
    private val notFoundModelIds = ConcurrentHashMap.newKeySet<String>()
    private val modelCooldownUntilMs = ConcurrentHashMap<String, Long>()

    private val directHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(24, TimeUnit.SECONDS)
            .writeTimeout(18, TimeUnit.SECONDS)
            .build()
    }

    override val serviceStatus: ServiceStatus = ServiceStatus.Connected

    override fun getSubjectShortcuts(): List<AiSubjectShortcut> = defaultStudyShortcuts()

    override fun getSuggestedQuestions(): List<SuggestedQuestion> = defaultSuggestedQuestions()

    override fun getRecentConversations(): List<AiConversationSummary> = emptyList()

    private fun buildSystemInstruction(): String {
        val style = AiTutorPreferencesStore.responseStyle.value
        return "$TUTOR_SYSTEM_INSTRUCTION ${style.instructionSuffix}"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing AI Tutor cloud history.")
    }

    private fun sessionsCollection(userId: String) =
        db.collection("users").document(userId).collection("ai_sessions")

    private fun messagesCollection(userId: String, sessionId: String) =
        sessionsCollection(userId).document(sessionId).collection("messages")

    override fun observeSessions(userId: String): Flow<List<AiTutorSessionDoc>> {
        if (userId.isBlank()) return flowOf(emptyList())
        val colRef = sessionsCollection(userId)
        return colRef
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(MAX_SESSIONS_LIMIT)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        AiTutorSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, colRef.path)
                }
                throw error
            }
    }

    override fun observeSessionMessages(
        userId: String,
        sessionId: String
    ): Flow<List<AiTutorMessageDoc>> {
        if (userId.isBlank() || sessionId.isBlank()) return flowOf(emptyList())
        val colRef = messagesCollection(userId, sessionId)
        return colRef
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limit(MAX_MESSAGES_LIMIT)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        AiTutorMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(fsErr ?: error, OperationType.LIST, colRef.path)
                }
                throw error
            }
    }

    override suspend fun saveUserMessage(
        userId: String,
        sessionId: String,
        isNewSession: Boolean,
        sessionTitle: String,
        subject: String?,
        messageId: String,
        text: String,
        attachmentNames: List<String>
    ): Result<Unit> {
        val sessionRef = sessionsCollection(userId).document(sessionId)
        val messageRef = messagesCollection(userId, sessionId).document(messageId)
        return try {
            val callerUid = requireUserId()
            if (callerUid != userId) {
                return Result.failure(IllegalStateException("Cannot write AI session for another user."))
            }
            val cleanTitle = sessionTitle.trim().take(MAX_TITLE_CHARS).ifEmpty { "Study Chat" }
            val cleanSubject = subject?.trim().orEmpty().take(MAX_SUBJECT_CHARS)
            val cleanText = text.trim().take(MAX_MESSAGE_CHARS).ifEmpty { "Study question" }
            val cleanPreview = cleanText.replace('\n', ' ').trim().take(MAX_PREVIEW_CHARS)
            val cleanAttachments = attachmentNames
                .map { it.trim().take(120) }
                .filter { it.isNotEmpty() }
                .take(MAX_ATTACHMENTS_COUNT)

            val messagePayload = buildMap<String, Any> {
                put("ownerUid", callerUid)
                put("sessionId", sessionId)
                put("role", "user")
                put("text", cleanText)
                if (cleanSubject.isNotEmpty()) {
                    put("subjectTag", cleanSubject)
                }
                if (cleanAttachments.isNotEmpty()) {
                    put("attachmentNames", cleanAttachments)
                }
                put("createdAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            if (isNewSession) {
                val sessionPayload = mapOf(
                    "ownerUid" to callerUid,
                    "title" to cleanTitle,
                    "subject" to cleanSubject,
                    "lastMessagePreview" to cleanPreview,
                    "messageCount" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(sessionRef, sessionPayload)
            } else {
                val sessionUpdates = buildMap<String, Any> {
                    put("lastMessagePreview", cleanPreview)
                    put("messageCount", FieldValue.increment(1L))
                    if (cleanSubject.isNotEmpty()) {
                        put("subject", cleanSubject)
                    }
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                batch.update(sessionRef, sessionUpdates)
            }
            batch.set(messageRef, messagePayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, messageRef.path)
            Result.failure(e)
        }
    }

    override suspend fun saveAssistantMessage(
        userId: String,
        sessionId: String,
        messageId: String,
        role: String,
        text: String,
        subject: String?
    ): Result<Unit> {
        val sessionRef = sessionsCollection(userId).document(sessionId)
        val messageRef = messagesCollection(userId, sessionId).document(messageId)
        return try {
            val callerUid = requireUserId()
            if (callerUid != userId) {
                return Result.failure(IllegalStateException("Cannot write AI reply for another user."))
            }
            val safeRole = if (role == "error") "error" else "assistant"
            val cleanSubject = subject?.trim().orEmpty().take(MAX_SUBJECT_CHARS)
            val cleanText = text.trim().take(MAX_MESSAGE_CHARS).ifEmpty { return Result.success(Unit) }
            val previewSource = AiTutorPreferencesStore.stripModelBadgeMarker(cleanText)
            val cleanPreview = previewSource.replace('\n', ' ').trim().take(MAX_PREVIEW_CHARS)

            val messagePayload = buildMap<String, Any> {
                put("ownerUid", callerUid)
                put("sessionId", sessionId)
                put("role", safeRole)
                put("text", cleanText)
                if (cleanSubject.isNotEmpty()) {
                    put("subjectTag", cleanSubject)
                }
                put("createdAt", FieldValue.serverTimestamp())
            }

            val batch = db.batch()
            batch.set(messageRef, messagePayload)
            batch.update(
                sessionRef,
                mapOf(
                    "lastMessagePreview" to cleanPreview,
                    "messageCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, messageRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val sessionRef = sessionsCollection(userId).document(sessionId)
        return try {
            val callerUid = requireUserId()
            if (callerUid != userId) {
                return Result.failure(IllegalStateException("Cannot delete another user's AI session."))
            }
            val messageDocs = messagesCollection(userId, sessionId).get().await().documents
            val chunks = messageDocs.chunked(400)
            if (chunks.isEmpty()) {
                sessionRef.delete().await()
            } else {
                chunks.forEachIndexed { index, chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    if (index == chunks.lastIndex) {
                        batch.delete(sessionRef)
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, sessionRef.path)
            Result.failure(e)
        }
    }

    override fun askTutor(
        prompt: String,
        subject: String?,
        attachments: List<AiAttachment>,
        conversationHistory: List<AiChatMessage>
    ): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Loading)

        try {
            val loadedAttachments = mutableListOf<Pair<ByteArray, String>>()
            var totalInlineBytes = 0L

            for (attachment in attachments) {
                val (uri, defaultMime) = when (attachment) {
                    is AiAttachment.ImageAttachment -> attachment.uri to "image/jpeg"
                    is AiAttachment.PdfAttachment -> attachment.uri to "application/pdf"
                }
                val bytes = readUriBytesWithLimit(uri)
                    ?: throw IllegalArgumentException(
                        "Unable to read \"${attachment.displayName}\" or file exceeds the 20 MB inline limit."
                    )
                totalInlineBytes += bytes.size.toLong()
                if (totalInlineBytes > MAX_INLINE_BYTES) {
                    throw IllegalArgumentException(
                        "Total attached images and PDFs exceed the 20 MB inline limit. Remove an attachment and retry."
                    )
                }
                val resolvedMime = appContext.contentResolver.getType(uri)
                    ?.takeIf { it.isNotBlank() }
                    ?: defaultMime
                loadedAttachments += bytes to resolvedMime
            }

            val subjectPrefix = subject?.takeIf { it.isNotBlank() }
                ?.let { "Subject focus: $it\n" }
                .orEmpty()
            val formattedPrompt = buildString {
                append(subjectPrefix)
                append("Student question: ")
                append(prompt)
            }

            val selectedOption = AiTutorPreferencesStore.selectedModel.value
            val candidateModels = buildCandidateModelOrder(selectedOption)
            val systemInstruction = buildSystemInstruction()

            var finalTaggedText = ""

            withTimeout(REQUEST_TIMEOUT_MS) {
                var directError: Exception? = null
                try {
                    val directReply = requestGeminiDirectRestWithFallback(
                        candidateModels = candidateModels,
                        systemInstruction = systemInstruction,
                        formattedPrompt = formattedPrompt,
                        loadedAttachments = loadedAttachments,
                        conversationHistory = conversationHistory
                    )
                    if (directReply != null) {
                        val cleaned = sanitizeTutorOutput(directReply.text).trim()
                        if (cleaned.isNotEmpty()) {
                            val tagged = AiTutorPreferencesStore.appendModelBadgeMarker(
                                cleanText = cleaned,
                                modelId = directReply.modelId
                            )
                            emit(AiStreamEvent.ContentChunk(tagged))
                            finalTaggedText = tagged
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Direct Generative Language REST chain exhausted; evaluating SDK fallback.", e)
                    directError = e
                }

                // Last-resort fallback to Firebase AI Logic SDK only if all direct REST models failed
                if (finalTaggedText.isEmpty()) {
                    val requestContent = content("user") {
                        loadedAttachments.forEach { (bytes, mimeType) ->
                            inlineData(bytes, mimeType)
                        }
                        text(formattedPrompt)
                    }
                    val sdkHistory = buildSdkHistory(conversationHistory)
                    val sdkSystemContent = content { text(systemInstruction) }
                    val sdkCandidateIds = buildList {
                        if (!selectedOption.isAuto) add(selectedOption.id)
                        add("gemini-2.5-flash")
                        add("gemini-2.5-flash-lite")
                        add("gemini-2.0-flash")
                        add("gemini-2.0-flash-lite")
                    }.distinct()

                    var sdkError: Exception? = null
                    for ((index, modelId) in sdkCandidateIds.withIndex()) {
                        val hasNextFallback = index < sdkCandidateIds.lastIndex
                        val rawAccumulated = StringBuilder()
                        AiTutorPreferencesStore.setActiveTryingModel(
                            AiTutorPreferencesStore.displayNameForModelId(modelId)
                        )

                        try {
                            val activeModel = Firebase.ai.generativeModel(
                                modelName = modelId,
                                systemInstruction = sdkSystemContent
                            )
                            val responseFlow = if (sdkHistory.isNotEmpty()) {
                                activeModel.startChat(history = sdkHistory).sendMessageStream(requestContent)
                            } else {
                                activeModel.generateContentStream(requestContent)
                            }
                            responseFlow.collect { chunk ->
                                val chunkText = chunk.text.orEmpty()
                                if (chunkText.isNotEmpty()) {
                                    rawAccumulated.append(chunkText)
                                    val cleaned = sanitizeTutorOutput(rawAccumulated.toString()).trimStart()
                                    if (cleaned.isNotEmpty()) {
                                        emit(
                                            AiStreamEvent.ContentChunk(
                                                AiTutorPreferencesStore.appendModelBadgeMarker(cleaned, modelId)
                                            )
                                        )
                                    }
                                }
                            }

                            val cleanedFinal = sanitizeTutorOutput(rawAccumulated.toString()).trim()
                            if (cleanedFinal.isNotEmpty()) {
                                finalTaggedText = AiTutorPreferencesStore.appendModelBadgeMarker(
                                    cleanText = cleanedFinal,
                                    modelId = modelId
                                )
                                sdkError = null
                                directError = null
                                break
                            } else if (hasNextFallback) {
                                continue
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            sdkError = e
                            if (isAppCheckAttestationError(e)) {
                                Log.w(TAG, "Firebase App Check unavailable on this device; aborting SDK fallback.", e)
                                break
                            }
                            if (hasNextFallback && isFailoverEligibleError(e)) {
                                continue
                            }
                            break
                        }
                    }

                    if (finalTaggedText.isEmpty()) {
                        val errorToSurface = directError ?: sdkError
                        if (errorToSurface != null) {
                            throw errorToSurface
                        }
                    }
                }
            }

            if (finalTaggedText.isNotEmpty()) {
                emit(AiStreamEvent.Completed(finalTaggedText))
            } else {
                emit(AiStreamEvent.Failed("StudyVerse AI returned an empty response. Please rephrase and try again."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Tutor request timed out across available models", e)
            emit(AiStreamEvent.Failed("All free Gemini models are temporarily busy. Please try again in a moment."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Tutor generation failed", e)
            emit(AiStreamEvent.Failed(e.localizedMessage ?: "Unable to reach StudyVerse AI right now."))
        } finally {
            AiTutorPreferencesStore.setActiveTryingModel(null)
        }
    }.flowOn(Dispatchers.IO)

    private fun buildCandidateModelOrder(selected: AiTutorModelOption): List<AiTutorModelOption> {
        val nowMs = System.currentTimeMillis()
        val priorityModels = AiTutorPreferencesStore.AUTO_FAILOVER_ORDER

        fun sortByHealth(models: List<AiTutorModelOption>): List<AiTutorModelOption> {
            val healthy = mutableListOf<AiTutorModelOption>()
            val coolingDown = mutableListOf<AiTutorModelOption>()
            val previouslyNotFound = mutableListOf<AiTutorModelOption>()
            for (m in models) {
                val cooldownUntil = modelCooldownUntilMs[m.id] ?: 0L
                when {
                    m.id in notFoundModelIds -> previouslyNotFound += m
                    cooldownUntil > nowMs -> coolingDown += m
                    else -> healthy += m
                }
            }
            return healthy + coolingDown + previouslyNotFound
        }

        return if (selected.isAuto) {
            sortByHealth(priorityModels)
        } else {
            val rest = priorityModels.filterNot { it.id == selected.id }
            listOf(selected) + sortByHealth(rest)
        }
    }

    private fun resolveGeminiRestApiKey(): Pair<String?, Boolean> {
        val customKey = BuildConfig.CUSTOM_GEMINI_API_KEY.trim()
        val hasCustomKey = customKey.isNotEmpty() &&
            !customKey.equals("CUSTOM_GEMINI_API_KEY", ignoreCase = true) &&
            !customKey.contains("PLACEHOLDER", ignoreCase = true)
        if (hasCustomKey) {
            return customKey to true
        }

        val configuredKey = BuildConfig.GEMINI_API_KEY.trim()
        val hasDedicatedKey = configuredKey.isNotEmpty() &&
            !configuredKey.equals("MY_GEMINI_API_KEY", ignoreCase = true) &&
            !configuredKey.contains("PLACEHOLDER", ignoreCase = true)
        if (hasDedicatedKey) {
            return configuredKey to true
        }

        val firebaseKey = runCatching { FirebaseApp.getInstance().options.apiKey }
            .getOrNull()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        return firebaseKey to false
    }

    private fun buildSdkHistory(messages: List<AiChatMessage>): List<Content> {
        val turns = normalizeConversationHistory(messages)
        return turns.map { (role, text) ->
            content(role) {
                text(text)
            }
        }
    }

    private fun normalizeConversationHistory(messages: List<AiChatMessage>): List<Pair<String, String>> {
        val raw = messages
            .filter {
                (it.role == AiMessageRole.USER || it.role == AiMessageRole.ASSISTANT) &&
                    it.text.isNotBlank()
            }
            .takeLast(MAX_CONTEXT_TURNS)

        val alternating = mutableListOf<Pair<String, String>>()
        for (msg in raw) {
            val role = if (msg.role == AiMessageRole.USER) "user" else "model"
            val cleanedSource = if (msg.role == AiMessageRole.ASSISTANT) {
                AiTutorPreferencesStore.stripModelBadgeMarker(msg.text)
            } else {
                msg.text
            }
            val clippedText = cleanedSource.trim().take(4_000)
            if (clippedText.isEmpty()) continue
            if (alternating.isEmpty() && role != "user") {
                continue
            }
            if (alternating.isNotEmpty() && alternating.last().first == role) {
                val prev = alternating.removeAt(alternating.lastIndex)
                alternating.add(role to "${prev.second}\n$clippedText")
            } else {
                alternating.add(role to clippedText)
            }
        }
        // History passed before the next user message must end on a model turn
        while (alternating.isNotEmpty() && alternating.last().first == "user") {
            alternating.removeAt(alternating.lastIndex)
        }
        return alternating
    }

    private suspend fun requestGeminiDirectRestWithFallback(
        candidateModels: List<AiTutorModelOption>,
        systemInstruction: String,
        formattedPrompt: String,
        loadedAttachments: List<Pair<ByteArray, String>>,
        conversationHistory: List<AiChatMessage>
    ): DirectModelReply? = withContext(Dispatchers.IO) {
        val (apiKey, isDedicatedGeminiKey) = resolveGeminiRestApiKey()
        if (apiKey.isNullOrBlank()) {
            throw IOException("GEMINI_API_KEY is not configured. Add your Google AI Studio API key in the AI Studio Secrets panel.")
        }

        val payloadJson = buildRestRequestJson(
            systemInstruction = systemInstruction,
            formattedPrompt = formattedPrompt,
            loadedAttachments = loadedAttachments,
            conversationHistory = conversationHistory
        )

        var lastError: Exception? = null
        var sawPermissionDenied403 = false

        for (candidate in candidateModels) {
            val modelId = candidate.id
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelId:generateContent"
            AiTutorPreferencesStore.setActiveTryingModel(candidate.displayName)

            try {
                // Direct Generative Language REST request without X-Android-Package,
                // X-Android-Cert, or Firebase App Check headers so sideloaded APKs and
                // secondary devices never hit HTTP 403 attestation/cert rejections.
                val request = Request.Builder()
                    .url(url)
                    .post(payloadJson.toRequestBody(JSON_MEDIA_TYPE))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .build()

                val outcome = withTimeout(PER_MODEL_TIMEOUT_MS) {
                    executeCancellableCall(request)
                }

                val code = outcome.first
                val bodyStr = outcome.second

                if (code in 200..299 && bodyStr.isNotBlank()) {
                    val extracted = extractTextFromGeminiJson(bodyStr)
                    if (!extracted.isNullOrBlank()) {
                        notFoundModelIds.remove(modelId)
                        modelCooldownUntilMs.remove(modelId)
                        return@withContext DirectModelReply(modelId = modelId, text = extracted)
                    } else {
                        Log.w(TAG, "Model $modelId returned empty candidate text; failing over to next free model.")
                        lastError = IOException("Empty response from $modelId")
                    }
                } else {
                    val errMsg = extractErrorMessage(bodyStr)
                    Log.w(
                        TAG,
                        "Model $modelId failed (HTTP $code): ${errMsg.take(200)} — failing over to next free model."
                    )
                    when (code) {
                        403 -> sawPermissionDenied403 = true
                        404 -> notFoundModelIds.add(modelId)
                        429, 503 -> modelCooldownUntilMs[modelId] = System.currentTimeMillis() + RATE_LIMIT_COOLDOWN_MS
                    }
                    lastError = IOException("HTTP $code ($modelId): $errMsg")

                    // Fail over silently on 429, 503, 404, 403, 408, 500, 502, 504 (and any transient HTTP error)
                    if (code in FAILOVER_HTTP_CODES || code >= 500) {
                        continue
                    } else {
                        // Even on unexpected 4xx (e.g. 400 unsupported modality on a lite model), try next model
                        continue
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Model $modelId timed out after ${PER_MODEL_TIMEOUT_MS}ms; failing over to next free model.")
                modelCooldownUntilMs[modelId] = System.currentTimeMillis() + RATE_LIMIT_COOLDOWN_MS
                lastError = IOException("Model $modelId timed out", e)
                continue
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Direct REST error on $modelId; failing over to next free model.", e)
                lastError = e
                continue
            }
        }

        if (sawPermissionDenied403 && !isDedicatedGeminiKey) {
            throw IOException(
                "Add your personal Google AI Studio key as CUSTOM_GEMINI_API_KEY in the AI Studio Secrets panel to enable direct Gemini AI Tutor access."
            )
        }
        lastError?.let { throw it }
        null
    }

    private suspend fun executeCancellableCall(request: Request): Pair<Int, String> =
        suspendCancellableCoroutine { cont ->
            val call = directHttpClient.newCall(request)
            cont.invokeOnCancellation {
                call.cancel()
            }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) {
                        cont.resumeWithException(e)
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    response.use { res ->
                        val body = runCatching { res.body?.string().orEmpty() }.getOrDefault("")
                        if (cont.isActive) {
                            cont.resume(res.code to body)
                        }
                    }
                }
            })
        }

    private fun buildRestRequestJson(
        systemInstruction: String,
        formattedPrompt: String,
        loadedAttachments: List<Pair<ByteArray, String>>,
        conversationHistory: List<AiChatMessage>
    ): String {
        val contentsArray = JSONArray()
        normalizeConversationHistory(conversationHistory).forEach { (role, text) ->
            contentsArray.put(
                JSONObject().apply {
                    put("role", role)
                    put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", text))
                    )
                }
            )
        }

        val currentParts = JSONArray()
        loadedAttachments.forEach { (bytes, mimeType) ->
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            currentParts.put(
                JSONObject().put(
                    "inlineData",
                    JSONObject()
                        .put("mimeType", mimeType)
                        .put("data", encoded)
                )
            )
        }
        currentParts.put(JSONObject().put("text", formattedPrompt))

        contentsArray.put(
            JSONObject().apply {
                put("role", "user")
                put("parts", currentParts)
            }
        )

        return JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", systemInstruction))
                )
            )
            put("contents", contentsArray)
        }.toString()
    }

    private fun extractTextFromGeminiJson(body: String): String? {
        return runCatching {
            val root = JSONObject(body)
            val candidates = root.optJSONArray("candidates") ?: return null
            if (candidates.length() == 0) return null
            val contentObj = candidates.getJSONObject(0).optJSONObject("content") ?: return null
            val parts = contentObj.optJSONArray("parts") ?: return null
            buildString {
                for (i in 0 until parts.length()) {
                    val partText = parts.optJSONObject(i)?.optString("text").orEmpty()
                    if (partText.isNotEmpty()) {
                        append(partText)
                    }
                }
            }.trim().takeIf { it.isNotEmpty() }
        }.getOrNull()
    }

    private fun extractErrorMessage(body: String): String {
        return runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: body.take(180)
    }

    private fun sanitizeTutorOutput(raw: String): String {
        return raw
            .replace(LEADING_BULLET_REGEX, "• ")
            .replace(LEADING_HEADING_REGEX, "")
            .replace("**", "")
            .replace("*", "")
            .replace("#", "")
    }

    private fun isAppCheckAttestationError(error: Throwable): Boolean {
        return generateSequence(error) { it.cause }.any { cause ->
            val typeName = cause::class.java.simpleName.lowercase()
            val message = (cause.message ?: cause.localizedMessage).orEmpty().lowercase()
            typeName.contains("appcheck") ||
                message.contains("app check") ||
                message.contains("appcheck") ||
                message.contains("app_check") ||
                message.contains("attestation") ||
                message.contains("token is invalid") ||
                message.contains("exchangedebugtoken") ||
                message.contains("recaptcha") ||
                (message.contains("403") && message.contains("token"))
        }
    }

    private fun isFailoverEligibleError(error: Throwable): Boolean {
        return generateSequence(error) { it.cause }.any { cause ->
            val typeName = cause::class.java.simpleName.lowercase()
            val message = (cause.message ?: cause.localizedMessage).orEmpty().lowercase()
            typeName.contains("server") ||
                typeName.contains("quota") ||
                typeName.contains("timeout") ||
                typeName.contains("serviceunavailable") ||
                message.contains("high demand") ||
                message.contains("overloaded") ||
                message.contains("unavailable") ||
                message.contains("not found") ||
                message.contains("permission denied") ||
                message.contains("currently experiencing") ||
                message.contains("temporarily") ||
                message.contains("try again later") ||
                message.contains("rate limit") ||
                message.contains("too many requests") ||
                message.contains("resource exhausted") ||
                message.contains("resource_exhausted") ||
                message.contains("capacity") ||
                message.contains("503") ||
                message.contains("429") ||
                message.contains("404") ||
                message.contains("403") ||
                message.contains("502") ||
                message.contains("504") ||
                message.contains("500")
        }
    }

    private fun readUriBytesWithLimit(uri: Uri): ByteArray? {
        return appContext.contentResolver.openInputStream(uri)?.use { stream ->
            val buffer = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0L
            while (true) {
                val read = stream.read(buffer)
                if (read == -1) break
                total += read
                if (total > MAX_INLINE_BYTES) {
                    return null
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        }
    }

    private companion object {
        const val TAG = "StudyVerseAiTutor"
        const val REQUEST_TIMEOUT_MS = 95_000L
        const val PER_MODEL_TIMEOUT_MS = 22_000L
        const val RATE_LIMIT_COOLDOWN_MS = 45_000L
        val FAILOVER_HTTP_CODES = setOf(403, 404, 408, 429, 500, 502, 503, 504)
        const val MAX_INLINE_BYTES = 20L * 1024L * 1024L
        const val MAX_SESSIONS_LIMIT = 50L
        const val MAX_MESSAGES_LIMIT = 200L
        const val MAX_CONTEXT_TURNS = 10
        const val MAX_TITLE_CHARS = 120
        const val MAX_SUBJECT_CHARS = 60
        const val MAX_PREVIEW_CHARS = 300
        const val MAX_MESSAGE_CHARS = 20_000
        const val MAX_ATTACHMENTS_COUNT = 10
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val LEADING_BULLET_REGEX = Regex("(?m)^[ \\t]*\\*[ \\t]+")
        val LEADING_HEADING_REGEX = Regex("(?m)^[ \\t]*#{1,6}[ \\t]*")
        const val TUTOR_SYSTEM_INSTRUCTION =
            "You are StudyVerse AI, a helpful Indian exam tutor. Always reply in clear, easy-to-understand Hindi (Devanagari script), keeping important technical or exam terms in brackets if helpful. Do NOT use Markdown symbols like #, ##, ###, **, or *. Format using clean plain text with bullet points (•) and numbered lists (1., 2., 3.) only, and carefully inspect any attached images or PDF pages."
    }
}

class PendingAiTutorRepository : AiTutorRepository {

    override val serviceStatus: ServiceStatus = ServiceStatus.PendingConfiguration(
        serviceName = "AI Tutor Provider",
        summary = "No live LLM / multimodal AI provider is connected yet. Questions will not generate fake answers."
    )

    override fun getSubjectShortcuts(): List<AiSubjectShortcut> = defaultStudyShortcuts()

    override fun getSuggestedQuestions(): List<SuggestedQuestion> = defaultSuggestedQuestions()

    override fun getRecentConversations(): List<AiConversationSummary> = emptyList()

    override fun askTutor(
        prompt: String,
        subject: String?,
        attachments: List<AiAttachment>,
        conversationHistory: List<AiChatMessage>
    ): Flow<AiStreamEvent> = flow {
        emit(AiStreamEvent.Loading)
        delay(350)
        val attachmentSummary = if (attachments.isNotEmpty()) {
            " (${attachments.size} attachment${if (attachments.size > 1) "s" else ""} queued)"
        } else {
            ""
        }
        val subjectNote = subject?.let { " for $it" }.orEmpty()
        emit(
            AiStreamEvent.IntegrationPending(
                "AI integration is pending$subjectNote$attachmentSummary. Connect a real AI provider (such as Firebase AI Logic or your backend AI gateway) to receive live tutor responses."
            )
        )
    }
}

private fun defaultStudyShortcuts(): List<AiSubjectShortcut> = listOf(
    AiSubjectShortcut("maths", "Mathematics", Icons.Rounded.Calculate),
    AiSubjectShortcut("science", "Science", Icons.Rounded.Science),
    AiSubjectShortcut("upsc", "UPSC Polity", Icons.Rounded.Gavel),
    AiSubjectShortcut("english", "English", Icons.Rounded.Spellcheck),
    AiSubjectShortcut("computer", "Computer", Icons.Rounded.Computer),
    AiSubjectShortcut("gk", "General Knowledge", Icons.Rounded.Public)
)

private fun defaultSuggestedQuestions(): List<SuggestedQuestion> = listOf(
    SuggestedQuestion(
        id = "sq_quadratic",
        subject = "Mathematics",
        prompt = "Explain step by step how to solve quadratic equations by completing the square.",
        icon = Icons.Rounded.Calculate
    ),
    SuggestedQuestion(
        id = "sq_polity",
        subject = "UPSC Polity",
        prompt = "Compare Fundamental Rights and Directive Principles of State Policy with key articles.",
        icon = Icons.Rounded.Gavel
    ),
    SuggestedQuestion(
        id = "sq_photosynthesis",
        subject = "Science",
        prompt = "Break down the light-dependent and Calvin cycle stages of photosynthesis simply.",
        icon = Icons.Rounded.Science
    ),
    SuggestedQuestion(
        id = "sq_grammar",
        subject = "English",
        prompt = "Give rules and examples for active to passive voice transformations in competitive exams.",
        icon = Icons.Rounded.Spellcheck
    )
)
