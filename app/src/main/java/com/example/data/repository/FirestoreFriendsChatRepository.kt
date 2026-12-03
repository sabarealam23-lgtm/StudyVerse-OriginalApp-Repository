package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.calling.CallSessionDoc
import com.example.core.media.ChildSafetyCheckResult
import com.example.core.media.ChildSafetyGuard
import com.example.core.media.SafetyAlertLogger
import com.example.core.model.BlockedUserDoc
import com.example.core.model.ChatMessageDoc
import com.example.core.model.ConversationDoc
import com.example.core.model.FriendRequestDoc
import com.example.core.model.FriendshipDoc
import com.example.core.model.PRIMARY_ADMIN_EMAIL
import com.example.core.model.PublicUserDirectory
import com.example.core.model.USER_NOTE_EXPIRY_MS
import com.example.core.model.USER_NOTE_MAX_CHARS
import com.example.core.model.UserNoteDoc
import com.example.core.model.deterministicPairId
import com.example.core.model.isAdminAccount
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.notifications.StudyVerseNotificationContract
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

interface FriendsAndChatRepository {
    fun observeFriendRequests(uid: String): Flow<List<FriendRequestDoc>>
    fun observeFriendships(uid: String): Flow<List<FriendshipDoc>>
    fun observeConversations(uid: String): Flow<List<ConversationDoc>>
    fun observeBlockedUsers(uid: String): Flow<List<BlockedUserDoc>>
    fun observeAddedFriendUids(uid: String): Flow<Set<String>> = flowOf(emptySet())
    fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessageDoc>>
    fun observeIncomingRingingCalls(uid: String): Flow<List<CallSessionDoc>>
    suspend fun getIncomingCallById(callId: String): CallSessionDoc?

    suspend fun sendFriendRequest(
        sender: PublicUserDirectory,
        receiver: PublicUserDirectory
    ): Result<String>

    suspend fun acceptFriendRequest(
        request: FriendRequestDoc
    ): Result<String>

    suspend fun rejectFriendRequest(requestId: String): Result<Unit>
    suspend fun cancelFriendRequest(requestId: String): Result<Unit>

    suspend fun openOrCreateConversation(
        currentUser: PublicUserDirectory,
        peerUser: PublicUserDirectory
    ): Result<String>

    suspend fun sendMessage(
        conversationId: String,
        participantUids: List<String>,
        text: String,
        messageType: String = "text",
        mediaUrl: String? = null,
        mediaName: String? = null,
        mediaMimeType: String? = null,
        mediaSizeBytes: Long? = null,
        replyToMessageId: String? = null,
        replyPreviewText: String? = null,
        maxViews: Int = 0,
        fontStyle: String? = null
    ): Result<String>

    suspend fun markMessagesAsRead(
        conversationId: String,
        messages: List<ChatMessageDoc>
    ): Result<Unit>

    suspend fun deleteOwnMessage(conversationId: String, messageId: String): Result<Unit>
    suspend fun deleteMessageForMe(conversationId: String, messageId: String): Result<Unit>
    suspend fun deleteMessageForEveryone(conversationId: String, messageId: String): Result<Unit>
    suspend fun editMessage(conversationId: String, messageId: String, newText: String): Result<Unit>
    suspend fun toggleMessageReaction(conversationId: String, message: ChatMessageDoc, emoji: String): Result<Unit>
    suspend fun toggleMessageSaved(conversationId: String, message: ChatMessageDoc): Result<Unit>
    suspend fun clearChatForUser(conversationId: String): Result<Unit>
    suspend fun temporaryDeleteChat(conversationId: String): Result<Unit>
    suspend fun toggleMuteConversation(conversation: ConversationDoc, mute: Boolean): Result<Unit>
    suspend fun toggleArchiveConversation(conversation: ConversationDoc, archive: Boolean): Result<Unit>
    suspend fun toggleLockConversation(conversation: ConversationDoc, lock: Boolean): Result<Unit>
    suspend fun setTypingStatus(conversationId: String, isTyping: Boolean): Result<Unit>
    suspend fun setRecordingStatus(conversationId: String, isRecording: Boolean): Result<Unit>
    suspend fun blockUser(blockedUid: String, reason: String? = null): Result<Unit>
    suspend fun unblockUser(blockedUid: String): Result<Unit>
    suspend fun unfriendPeer(peerUid: String): Result<Unit>
    fun observeIsBlockedByPeer(peerUid: String, myUid: String): Flow<Boolean> = flowOf(false)
    suspend fun deleteCallHistoryEntry(callId: String): Result<Unit> = Result.success(Unit)
    suspend fun clearCallHistoryEntries(callIds: List<String>): Result<Unit> = Result.success(Unit)
    suspend fun sendLocationMessage(
        conversationId: String,
        participantUids: List<String>,
        latitude: Double,
        longitude: Double,
        label: String,
        isLiveLocation: Boolean,
        liveLocationDurationMinutes: Int? = null,
        replyToMessageId: String? = null,
        replyPreviewText: String? = null
    ): Result<String>
    suspend fun updateLiveLocation(
        conversationId: String,
        messageId: String,
        latitude: Double,
        longitude: Double,
        label: String
    ): Result<Unit>
    suspend fun stopLiveLocation(conversationId: String, messageId: String): Result<Unit>
    suspend fun updateCallCameraEnabled(callId: String, isCaller: Boolean, enabled: Boolean): Result<Unit>
    fun observeRemoteCallCameraEnabled(callId: String, isCaller: Boolean): Flow<Boolean>
    suspend fun reportUser(reportedUid: String, reason: String, details: String): Result<Unit>
    suspend fun setActiveChatWith(peerUid: String?): Result<Unit> = Result.success(Unit)
    fun observePeerActiveChatWith(peerUid: String): Flow<Pair<String?, Timestamp?>> = flowOf(null to null)

    fun observeActiveNotes(uid: String, friendUids: Set<String>): Flow<List<UserNoteDoc>> = flowOf(emptyList())
    suspend fun saveUserNote(
        authorName: String,
        authorPhotoUrl: String?,
        noteText: String,
        songTitle: String?,
        songArtist: String?,
        audioUrl: String?,
        clipStartMs: Long,
        durationSeconds: Int,
        recipientFriendUids: List<String> = emptyList()
    ): Result<Unit> = Result.success(Unit)
    suspend fun deleteUserNote(): Result<Unit> = Result.success(Unit)
}

class FirestoreFriendsChatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) : FriendsAndChatRepository {

    constructor(context: Context, auth: FirebaseAuth) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        auth = auth
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Friends & Inbox.")
    }

    override fun observeFriendRequests(uid: String): Flow<List<FriendRequestDoc>> {
        val path = "friend_requests"
        return db.collection(path)
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FriendRequestDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    override fun observeFriendships(uid: String): Flow<List<FriendshipDoc>> {
        val path = "friendships"
        return db.collection(path)
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        FriendshipDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    override fun observeConversations(uid: String): Flow<List<ConversationDoc>> {
        val path = "conversations"
        return db.collection(path)
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ConversationDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.sortedByDescending { it.lastMessageAt ?: it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    override fun observeBlockedUsers(uid: String): Flow<List<BlockedUserDoc>> {
        val path = "users/$uid/blocks"
        return db.collection("users").document(uid).collection("blocks")
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        BlockedUserDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    override fun observeAddedFriendUids(uid: String): Flow<Set<String>> {
        if (uid.isBlank()) return flowOf(emptySet())
        return combine(
            observeFriendships(uid),
            observeBlockedUsers(uid)
        ) { friendships: List<FriendshipDoc>, blocked: List<BlockedUserDoc> ->
            val blockedSet = blocked.mapNotNull { it.blockedUid.takeIf(String::isNotBlank) }.toSet()
            friendships.mapNotNull { friendship ->
                val peer = friendship.participantUids.firstOrNull { it.isNotBlank() && it != uid }
                    ?: if (friendship.userAUid == uid) friendship.userBUid else friendship.userAUid
                peer.takeIf { it.isNotBlank() && it != uid && it !in blockedSet }
            }.toSet()
        }.distinctUntilChanged()
    }

    override fun observeIsBlockedByPeer(peerUid: String, myUid: String): Flow<Boolean> {
        if (peerUid.isBlank() || myUid.isBlank() || peerUid == myUid) {
            return flowOf(false)
        }
        return db.collection("users")
            .document(peerUid)
            .collection("blocks")
            .document(myUid)
            .snapshots()
            .map { snapshot -> snapshot.exists() }
            .catch { error ->
                if (error is CancellationException) throw error
                emit(false)
            }
    }

    override suspend fun deleteCallHistoryEntry(callId: String): Result<Unit> {
        val uid = requireUserId()
        if (callId.isBlank()) return Result.success(Unit)
        val callRef = db.collection("calls").document(callId)
        return try {
            callRef.update(
                mapOf(
                    "deletedBy" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, callRef.path)
            Result.failure(e)
        }
    }

    override suspend fun clearCallHistoryEntries(callIds: List<String>): Result<Unit> {
        val uid = requireUserId()
        val distinctIds = callIds.filter { it.isNotBlank() }.distinct()
        if (distinctIds.isEmpty()) return Result.success(Unit)
        return try {
            var lastError: Exception? = null
            distinctIds.chunked(40).forEach { chunk ->
                try {
                    val batch = db.batch()
                    chunk.forEach { callId ->
                        val callRef = db.collection("calls").document(callId)
                        batch.update(
                            callRef,
                            mapOf(
                                "deletedBy" to FieldValue.arrayUnion(uid),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    batch.commit().await()
                } catch (batchErr: CancellationException) {
                    throw batchErr
                } catch (_: Exception) {
                    // Fallback per document so one stale/missing call never blocks clearing the rest
                    chunk.forEach { callId ->
                        try {
                            db.collection("calls").document(callId)
                                .update(
                                    mapOf(
                                        "deletedBy" to FieldValue.arrayUnion(uid),
                                        "updatedAt" to FieldValue.serverTimestamp()
                                    )
                                )
                                .await()
                        } catch (itemErr: CancellationException) {
                            throw itemErr
                        } catch (itemErr: Exception) {
                            lastError = itemErr
                        }
                    }
                }
            }
            if (lastError != null && distinctIds.size == 1) {
                Result.failure(lastError!!)
            } else {
                Result.success(Unit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "calls/clearHistory")
            Result.failure(e)
        }
    }

    override fun observeMessages(conversationId: String, uid: String): Flow<List<ChatMessageDoc>> {
        val path = "conversations/$conversationId/messages"
        return db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        ChatMessageDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                    .filter { msg -> !msg.isDeleted && uid !in msg.deletedFor }
                    .sortedBy { it.createdAt ?: Timestamp(Long.MAX_VALUE / 2, 0) }
            }
            .catch { error ->
                handleStreamError(error, OperationType.LIST, path, uid)
                throw error
            }
    }

    override suspend fun sendFriendRequest(
        sender: PublicUserDirectory,
        receiver: PublicUserDirectory
    ): Result<String> {
        val uid = requireUserId()
        if (uid != sender.uid || sender.uid == receiver.uid) {
            return Result.failure(IllegalArgumentException("Invalid friend request participants."))
        }
        val requestId = "req_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docRef = db.collection("friend_requests").document(requestId)
        val payload = buildMap<String, Any> {
            put("senderUid", uid)
            put("senderName", sender.displayName.ifBlank { "Study Peer" }.take(60))
            put("senderUsername", sender.username.trim().takeIf { it.length >= 3 }?.take(30) ?: "learner")
            sender.photoUrl?.takeIf { it.isNotBlank() }?.let { put("senderPhotoUrl", it.take(500)) }
            put("receiverUid", receiver.uid)
            put("receiverName", receiver.displayName.ifBlank { "Study Peer" }.take(60))
            put("receiverUsername", receiver.username.trim().takeIf { it.length >= 3 }?.take(30) ?: "learner")
            put("participantUids", listOf(uid, receiver.uid))
            put("status", "pending")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        return try {
            docRef.set(payload).await()
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    override suspend fun acceptFriendRequest(request: FriendRequestDoc): Result<String> {
        val uid = requireUserId()
        if (uid != request.receiverUid || request.id.isBlank()) {
            return Result.failure(IllegalStateException("Only the recipient can accept this request."))
        }
        val pairId = deterministicPairId(request.senderUid, request.receiverUid)
        val sortedUids = listOf(request.senderUid, request.receiverUid).sorted()
        val firstUid = sortedUids[0]
        val secondUid = sortedUids[1]
        val firstName = if (firstUid == request.senderUid) request.senderName else request.receiverName
        val secondName = if (secondUid == request.senderUid) request.senderName else request.receiverName

        val reqRef = db.collection("friend_requests").document(request.id)
        val friendshipRef = db.collection("friendships").document(pairId)
        val convoRef = db.collection("conversations").document(pairId)

        return try {
            val existingFriendships = db.collection("friendships")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val friendshipExists = existingFriendships.documents.any { it.id == pairId }

            val existingConvos = db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val convoExists = existingConvos.documents.any { it.id == pairId }

            val batch = db.batch()
            batch.update(
                reqRef,
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (!friendshipExists) {
                batch.set(
                    friendshipRef,
                    mapOf(
                        "participantUids" to sortedUids,
                        "userAUid" to firstUid,
                        "userBUid" to secondUid,
                        "createdByUid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            if (!convoExists) {
                batch.set(
                    convoRef,
                    mapOf(
                        "participantUids" to sortedUids,
                        "userAUid" to firstUid,
                        "userAName" to firstName.take(60),
                        "userBUid" to secondUid,
                        "userBName" to secondName.take(60),
                        "lastMessageText" to "",
                        "lastMessageSenderUid" to uid,
                        "mutedByUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(pairId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reqRef.path)
            Result.failure(e)
        }
    }

    override suspend fun rejectFriendRequest(requestId: String): Result<Unit> {
        requireUserId()
        val reqRef = db.collection("friend_requests").document(requestId)
        return try {
            reqRef.update(
                mapOf(
                    "status" to "rejected",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
            Result.failure(e)
        }
    }

    override suspend fun cancelFriendRequest(requestId: String): Result<Unit> {
        requireUserId()
        val reqRef = db.collection("friend_requests").document(requestId)
        return try {
            reqRef.update(
                mapOf(
                    "status" to "cancelled",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqRef.path)
            Result.failure(e)
        }
    }

    override suspend fun openOrCreateConversation(
        currentUser: PublicUserDirectory,
        peerUser: PublicUserDirectory
    ): Result<String> {
        val uid = requireUserId()
        val sortedUids = listOf(currentUser.uid, peerUser.uid).sorted()
        val pairId = deterministicPairId(currentUser.uid, peerUser.uid)
        val firstUid = sortedUids[0]
        val secondUid = sortedUids[1]
        val firstName = if (firstUid == currentUser.uid) currentUser.displayName else peerUser.displayName
        val secondName = if (secondUid == currentUser.uid) currentUser.displayName else peerUser.displayName

        val convoRef = db.collection("conversations").document(pairId)
        return try {
            val existingConvos = db.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val exists = existingConvos.documents.any { it.id == pairId }
            if (!exists) {
                convoRef.set(
                    mapOf(
                        "participantUids" to sortedUids,
                        "userAUid" to firstUid,
                        "userAName" to firstName.take(60),
                        "userBUid" to secondUid,
                        "userBName" to secondName.take(60),
                        "lastMessageText" to "",
                        "lastMessageSenderUid" to uid,
                        "mutedByUids" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(pairId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun sendMessage(
        conversationId: String,
        participantUids: List<String>,
        text: String,
        messageType: String,
        mediaUrl: String?,
        mediaName: String?,
        mediaMimeType: String?,
        mediaSizeBytes: Long?,
        replyToMessageId: String?,
        replyPreviewText: String?,
        maxViews: Int,
        fontStyle: String?
    ): Result<String> {
        var targetMsgPath = "conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val normalizedType = messageType.trim().lowercase().ifBlank { "text" }
            val cleanMediaUrl = mediaUrl?.trim()?.take(1000)?.takeIf { it.startsWith("https://") }
            val cleanMediaName = mediaName?.trim()?.take(200)?.takeIf { it.isNotBlank() }
            val cleanMime = mediaMimeType?.trim()?.take(120)?.takeIf { it.isNotBlank() }
            val effectiveMaxViews = if ((normalizedType == "image" || normalizedType == "video") && maxViews in 1..2) {
                maxViews
            } else {
                0
            }

            if (normalizedType != "text" && cleanMediaUrl == null) {
                return Result.failure(IllegalArgumentException("Media attachments require a valid HTTPS URL."))
            }

            val defaultMediaLabel = when (normalizedType) {
                "image" -> if (effectiveMaxViews > 0) "Photo • ${effectiveMaxViews}x View" else "Shared photo: ${cleanMediaName ?: "image"}"
                "video" -> if (effectiveMaxViews > 0) "Video • ${effectiveMaxViews}x View" else "Shared video: ${cleanMediaName ?: "video"}"
                "document" -> "Shared document: ${cleanMediaName ?: "file"}"
                "voice_note" -> "Voice note"
                else -> ""
            }

            val trimmed = text.trim().take(2000).ifEmpty { defaultMediaLabel }
            if (trimmed.isEmpty()) {
                return Result.failure(IllegalArgumentException("Message cannot be empty."))
            }

            val safetyCheck = ChildSafetyGuard.inspectText(
                rawText = listOfNotNull(cleanMediaName, trimmed).joinToString(" "),
                surfaceLabel = if (normalizedType == "text") "chat message" else "chat $normalizedType"
            )
            if (safetyCheck is ChildSafetyCheckResult.Flagged) {
                SafetyAlertLogger.logSafetyAlertWithDb(
                    db = db,
                    evidenceSummary = safetyCheck.evidenceSummary,
                    chatOrContextId = "chat:$conversationId"
                )
                return Result.failure(IllegalStateException(safetyCheck.reason))
            }

            val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(18)}"
            val convoRef = db.collection("conversations").document(conversationId)
            val msgRef = convoRef.collection("messages").document(messageId)
            targetMsgPath = msgRef.path

            val cleanFontStyle = fontStyle
                ?.trim()
                ?.lowercase(Locale.ROOT)
                ?.take(24)
                ?.takeIf { it.isNotBlank() }
                ?: "default"

            val msgPayload = buildMap<String, Any> {
                put("conversationId", conversationId)
                put("senderUid", uid)
                put("participantUids", participantUids)
                put("text", trimmed)
                put("fontStyle", cleanFontStyle)
                put("messageType", normalizedType)
                if (cleanMediaUrl != null) {
                    put("mediaUrl", cleanMediaUrl)
                    put("mediaName", cleanMediaName ?: "attachment")
                    put("mediaMimeType", cleanMime ?: "application/octet-stream")
                    put("mediaSizeBytes", (mediaSizeBytes ?: 0L).coerceIn(0L, 104_857_600L))
                }
                if (effectiveMaxViews > 0) {
                    put("maxViews", effectiveMaxViews)
                    put("viewCount", 0)
                }
                if (!replyToMessageId.isNullOrBlank()) {
                    put("replyToMessageId", replyToMessageId.take(128))
                }
                if (!replyPreviewText.isNullOrBlank()) {
                    put("replyPreviewText", replyPreviewText.take(200))
                }
                put("isDeleted", false)
                put("isEdited", false)
                put("readByUids", listOf(uid))
                put("deletedFor", emptyList<String>())
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            val conversationPreview = when {
                effectiveMaxViews > 0 && normalizedType == "image" -> "🔒 Photo • ${effectiveMaxViews}x View"
                effectiveMaxViews > 0 && normalizedType == "video" -> "🔒 Video • ${effectiveMaxViews}x View"
                text.trim().isNotEmpty() -> trimmed.take(500)
                normalizedType == "image" -> "Photo: ${cleanMediaName ?: "image"}"
                normalizedType == "video" -> "Video: ${cleanMediaName ?: "video"}"
                normalizedType == "document" -> "Document: ${cleanMediaName ?: "file"}"
                normalizedType == "voice_note" -> "Voice note"
                else -> trimmed.take(500)
            }

            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            val convoUpdates = buildMap<String, Any> {
                put("lastMessageText", conversationPreview.take(500))
                put("lastMessageSenderUid", uid)
                put("lastMessageAt", FieldValue.serverTimestamp())
                put("typingBy.$uid", FieldValue.delete())
                if (normalizedType == "voice_note") {
                    put("recordingBy.$uid", FieldValue.delete())
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            batch.update(convoRef, convoUpdates)
            batch.commit().await()
            Result.success(messageId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, targetMsgPath)
            Result.failure(e)
        }
    }

    override suspend fun markMessagesAsRead(
        conversationId: String,
        messages: List<ChatMessageDoc>
    ): Result<Unit> {
        val uid = requireUserId()
        val unreadFromPeer = messages.filter { msg ->
            msg.id.isNotBlank() && msg.senderUid != uid && uid !in msg.readByUids
        }
        if (unreadFromPeer.isEmpty()) return Result.success(Unit)
        val convoRef = db.collection("conversations").document(conversationId)
        return try {
            val batch = db.batch()
            unreadFromPeer.forEach { msg ->
                val updatedReaders = (msg.readByUids + uid).distinct().take(2)
                batch.update(
                    convoRef.collection("messages").document(msg.id),
                    mapOf(
                        "readByUids" to updatedReaders,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteOwnMessage(conversationId: String, messageId: String): Result<Unit> {
        return deleteMessageForEveryone(conversationId, messageId)
    }

    override suspend fun deleteMessageForMe(conversationId: String, messageId: String): Result<Unit> {
        val uid = requireUserId()
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
        return try {
            msgRef.update(
                mapOf(
                    "deletedFor" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteMessageForEveryone(conversationId: String, messageId: String): Result<Unit> {
        requireUserId()
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
        return try {
            msgRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun editMessage(
        conversationId: String,
        messageId: String,
        newText: String
    ): Result<Unit> {
        requireUserId()
        val trimmed = newText.trim().take(2000)
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty."))
        }
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
        return try {
            msgRef.update(
                mapOf(
                    "text" to trimmed,
                    "isEdited" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleMessageReaction(
        conversationId: String,
        message: ChatMessageDoc,
        emoji: String
    ): Result<Unit> {
        val uid = requireUserId()
        val cleanEmoji = emoji.trim().take(16)
        if (cleanEmoji.isEmpty() || message.id.isBlank()) {
            return Result.success(Unit)
        }
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(message.id)
        val currentlySame = message.reactions[uid] == cleanEmoji
        val reactionUpdate: Any = if (currentlySame) {
            FieldValue.delete()
        } else {
            cleanEmoji
        }
        return try {
            msgRef.update(
                mapOf(
                    "reactions.$uid" to reactionUpdate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleMessageSaved(
        conversationId: String,
        message: ChatMessageDoc
    ): Result<Unit> {
        val uid = requireUserId()
        if (message.id.isBlank()) return Result.success(Unit)
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(message.id)
        val updatedSaved = if (uid in message.savedBy) {
            message.savedBy.filterNot { it == uid }
        } else {
            (message.savedBy + uid).distinct().take(2)
        }
        return try {
            msgRef.update(
                mapOf(
                    "savedBy" to updatedSaved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun clearChatForUser(conversationId: String): Result<Unit> {
        val uid = requireUserId()
        val messagesCol = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
        return try {
            val snapshot = messagesCol
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val toClear = snapshot.documents.filter { doc ->
                val deletedFor = (doc.get("deletedFor") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                uid !in deletedFor
            }
            if (toClear.isEmpty()) return Result.success(Unit)
            toClear.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "deletedFor" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, messagesCol.path)
            Result.failure(e)
        }
    }

    private companion object {
        const val BATCH_CHUNK_SIZE = 450
    }

    override suspend fun temporaryDeleteChat(conversationId: String): Result<Unit> {
        val uid = requireUserId()
        val clearRes = clearChatForUser(conversationId)
        if (clearRes.isFailure) return clearRes
        val convoRef = db.collection("conversations").document(conversationId)
        return try {
            convoRef.update(
                mapOf(
                    "hiddenAt.$uid" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleMuteConversation(
        conversation: ConversationDoc,
        mute: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val convoRef = db.collection("conversations").document(conversation.id)
        val updatedMuted = if (mute) {
            (conversation.mutedByUids + uid).distinct().take(2)
        } else {
            conversation.mutedByUids.filterNot { it == uid }
        }
        return try {
            convoRef.update(
                mapOf(
                    "mutedByUids" to updatedMuted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleArchiveConversation(
        conversation: ConversationDoc,
        archive: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val convoRef = db.collection("conversations").document(conversation.id)
        val updatedArchived = if (archive) {
            (conversation.archivedBy + uid).distinct().take(2)
        } else {
            conversation.archivedBy.filterNot { it == uid }
        }
        return try {
            convoRef.update(
                mapOf(
                    "archivedBy" to updatedArchived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun toggleLockConversation(
        conversation: ConversationDoc,
        lock: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        val convoRef = db.collection("conversations").document(conversation.id)
        val updatedLocked = if (lock) {
            (conversation.lockedBy + uid).distinct().take(2)
        } else {
            conversation.lockedBy.filterNot { it == uid }
        }
        return try {
            convoRef.update(
                mapOf(
                    "lockedBy" to updatedLocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun setTypingStatus(
        conversationId: String,
        isTyping: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        if (conversationId.isBlank()) return Result.success(Unit)
        val convoRef = db.collection("conversations").document(conversationId)
        val typingValue: Any = if (isTyping) {
            FieldValue.serverTimestamp()
        } else {
            FieldValue.delete()
        }
        return try {
            convoRef.update(
                mapOf(
                    "typingBy.$uid" to typingValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun setRecordingStatus(
        conversationId: String,
        isRecording: Boolean
    ): Result<Unit> {
        val uid = requireUserId()
        if (conversationId.isBlank()) return Result.success(Unit)
        val convoRef = db.collection("conversations").document(conversationId)
        val recordingValue: Any = if (isRecording) {
            FieldValue.serverTimestamp()
        } else {
            FieldValue.delete()
        }
        return try {
            convoRef.update(
                mapOf(
                    "recordingBy.$uid" to recordingValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, convoRef.path)
            Result.failure(e)
        }
    }

    override suspend fun blockUser(blockedUid: String, reason: String?): Result<Unit> {
        val uid = requireUserId()
        val blockRef = db.collection("users").document(uid).collection("blocks").document(blockedUid)
        val payload = buildMap<String, Any> {
            put("blockerUid", uid)
            put("blockedUid", blockedUid)
            if (!reason.isNullOrBlank()) put("reason", reason.take(200))
            put("createdAt", FieldValue.serverTimestamp())
        }
        return try {
            blockRef.set(payload).await()
            // Automatically remove mutual friendship link when blocking a user
            runCatching { unfriendPeer(blockedUid) }
            // Also clear any pending friend requests between the two users
            runCatching {
                val pendingSnapshot = db.collection("friend_requests")
                    .whereArrayContains("participantUids", uid)
                    .get()
                    .await()
                val batch = db.batch()
                var hasUpdates = false
                pendingSnapshot.documents.forEach { doc ->
                    val status = doc.getString("status").orEmpty()
                    val senderUid = doc.getString("senderUid").orEmpty()
                    val receiverUid = doc.getString("receiverUid").orEmpty()
                    if (status == "pending") {
                        when {
                            senderUid == uid && receiverUid == blockedUid -> {
                                batch.update(
                                    doc.reference,
                                    mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp())
                                )
                                hasUpdates = true
                            }
                            senderUid == blockedUid && receiverUid == uid -> {
                                batch.update(
                                    doc.reference,
                                    mapOf("status" to "rejected", "updatedAt" to FieldValue.serverTimestamp())
                                )
                                hasUpdates = true
                            }
                        }
                    }
                }
                if (hasUpdates) {
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, blockRef.path)
            Result.failure(e)
        }
    }

    override suspend fun unblockUser(blockedUid: String): Result<Unit> {
        val uid = requireUserId()
        val blockRef = db.collection("users").document(uid).collection("blocks").document(blockedUid)
        return try {
            blockRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, blockRef.path)
            Result.failure(e)
        }
    }

    override suspend fun unfriendPeer(peerUid: String): Result<Unit> {
        val uid = requireUserId()
        if (peerUid.isBlank() || peerUid == uid) {
            return Result.failure(IllegalArgumentException("Invalid peer UID."))
        }
        val expectedPairId = deterministicPairId(uid, peerUid)
        val friendshipsCol = db.collection("friendships")
        return try {
            val snapshot = friendshipsCol
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
            val matchingRefs = snapshot.documents.filter { doc ->
                val participants = (doc.get("participantUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                doc.id == expectedPairId || peerUid in participants
            }.map { it.reference }

            if (matchingRefs.isEmpty()) {
                return Result.success(Unit)
            }
            val batch = db.batch()
            matchingRefs.forEach { batch.delete(it) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "$friendshipsCol/$expectedPairId")
            Result.failure(e)
        }
    }

    override suspend fun sendLocationMessage(
        conversationId: String,
        participantUids: List<String>,
        latitude: Double,
        longitude: Double,
        label: String,
        isLiveLocation: Boolean,
        liveLocationDurationMinutes: Int?,
        replyToMessageId: String?,
        replyPreviewText: String?
    ): Result<String> {
        val uid = requireUserId()
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) {
            return Result.failure(IllegalArgumentException("Invalid GPS coordinates."))
        }
        val cleanLabel = label.trim().take(200).ifBlank {
            String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
        }
        val text = (if (isLiveLocation) "Live Location: $cleanLabel" else "Location: $cleanLabel").take(2000)
        val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val convoRef = db.collection("conversations").document(conversationId)
        val msgRef = convoRef.collection("messages").document(messageId)
        val durationMins = (liveLocationDurationMinutes ?: 15).coerceIn(1, 480)
        val expiresAt = if (isLiveLocation) {
            Timestamp(Date(System.currentTimeMillis() + durationMins * 60_000L))
        } else {
            null
        }

        val msgPayload = buildMap<String, Any> {
            put("conversationId", conversationId)
            put("senderUid", uid)
            put("participantUids", participantUids)
            put("text", text)
            put("messageType", "location")
            put("locationLat", latitude)
            put("locationLng", longitude)
            put("locationLabel", cleanLabel)
            put("isLiveLocation", isLiveLocation)
            if (expiresAt != null) {
                put("liveLocationExpiresAt", expiresAt)
            }
            if (!replyToMessageId.isNullOrBlank()) {
                put("replyToMessageId", replyToMessageId.take(128))
            }
            if (!replyPreviewText.isNullOrBlank()) {
                put("replyPreviewText", replyPreviewText.take(200))
            }
            put("isDeleted", false)
            put("isEdited", false)
            put("readByUids", listOf(uid))
            put("deletedFor", emptyList<String>())
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val conversationPreview = if (isLiveLocation) {
            "Live location • $cleanLabel".take(500)
        } else {
            "Location • $cleanLabel".take(500)
        }

        return try {
            val batch = db.batch()
            batch.set(msgRef, msgPayload)
            batch.update(
                convoRef,
                mapOf(
                    "lastMessageText" to conversationPreview,
                    "lastMessageSenderUid" to uid,
                    "lastMessageAt" to FieldValue.serverTimestamp(),
                    "typingBy.$uid" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(messageId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun updateLiveLocation(
        conversationId: String,
        messageId: String,
        latitude: Double,
        longitude: Double,
        label: String
    ): Result<Unit> {
        requireUserId()
        if (conversationId.isBlank() || messageId.isBlank()) return Result.success(Unit)
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return Result.success(Unit)
        val cleanLabel = label.trim().take(200).ifBlank {
            String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
        }
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
        return try {
            msgRef.update(
                mapOf(
                    "locationLat" to latitude,
                    "locationLng" to longitude,
                    "locationLabel" to cleanLabel,
                    "text" to "Live Location: $cleanLabel".take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun stopLiveLocation(conversationId: String, messageId: String): Result<Unit> {
        requireUserId()
        if (conversationId.isBlank() || messageId.isBlank()) return Result.success(Unit)
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
        return try {
            msgRef.update(
                mapOf(
                    "isLiveLocation" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, msgRef.path)
            Result.failure(e)
        }
    }

    override suspend fun updateCallCameraEnabled(
        callId: String,
        isCaller: Boolean,
        enabled: Boolean
    ): Result<Unit> {
        requireUserId()
        if (callId.isBlank()) return Result.success(Unit)
        val fieldName = if (isCaller) "callerCameraEnabled" else "calleeCameraEnabled"
        val callRef = db.collection("calls").document(callId)
        return try {
            callRef.update(
                mapOf(
                    fieldName to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, callRef.path)
            Result.failure(e)
        }
    }

    override fun observeRemoteCallCameraEnabled(callId: String, isCaller: Boolean): Flow<Boolean> {
        if (callId.isBlank() || auth.currentUser == null) return flowOf(true)
        val remoteField = if (isCaller) "calleeCameraEnabled" else "callerCameraEnabled"
        return db.collection("calls")
            .document(callId)
            .snapshots()
            .map { snapshot ->
                snapshot.getBoolean(remoteField) ?: true
            }
            .catch { emit(true) }
    }

    override suspend fun reportUser(
        reportedUid: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val currentUser = auth.currentUser
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
        val uid = currentUser.uid
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val reportRef = db.collection("reports").document(reportId)

        val reporterDir = runCatching {
            db.collection("user_directory").document(uid).get().await()
        }.getOrNull()
        val reportedDir = runCatching {
            db.collection("user_directory").document(reportedUid).get().await()
        }.getOrNull()

        val reporterName = reporterDir?.getString("displayName")?.trim()?.take(80)
            ?.takeIf { it.isNotBlank() }
            ?: currentUser.displayName?.trim()?.take(80)?.takeIf { it.isNotBlank() }
            ?: "StudyVerse User"
        val reportedName = reportedDir?.getString("displayName")?.trim()?.take(80)
            ?.takeIf { it.isNotBlank() }
            ?: "StudyVerse User"

        val payload = mapOf(
            "reporterUid" to uid,
            "reporterName" to reporterName,
            "reportedUid" to reportedUid,
            "reportedName" to reportedName,
            "reason" to reason.trim().take(80).ifEmpty { "Other concern" },
            "details" to details.trim().take(500),
            "timestamp" to FieldValue.serverTimestamp(),
            "status" to "pending"
        )
        return try {
            reportRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, reportRef.path)
            Result.failure(e)
        }
    }

    override fun observeIncomingRingingCalls(uid: String): Flow<List<CallSessionDoc>> {
        return observeIncomingRingingCallsFromFirestore(db = db, auth = auth, uid = uid)
    }

    override suspend fun getIncomingCallById(callId: String): CallSessionDoc? {
        if (callId.isBlank() || auth.currentUser == null) return null
        return runCatching {
            val snap = db.collection("calls").document(callId).get().await()
            if (!snap.exists()) null
            else snap.toObject(CallSessionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }.getOrNull()
    }

    override fun observeActiveNotes(uid: String, friendUids: Set<String>): Flow<List<UserNoteDoc>> {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            return flowOf(emptyList())
        }
        val targetUids = (listOf(uid) + friendUids.filter { it.isNotBlank() && it != uid }).distinct()
        if (targetUids.isEmpty()) {
            return flowOf(emptyList())
        }
        val docFlows: List<Flow<UserNoteDoc?>> = targetUids.map { targetUid ->
            combine(
                db.collection("user_notes").document(targetUid).snapshots(),
                db.collection("userNotes").document(targetUid).snapshots(),
                db.collection("users").document(targetUid).snapshots()
            ) { snap1, snap2, snap3 ->
                val nowMs = System.currentTimeMillis()
                val n1 = parseUserNoteDoc(snap1)
                val n2 = parseUserNoteDoc(snap2)
                val n3 = parseUserNoteFromUserDoc(snap3)
                listOfNotNull(n1, n2, n3)
                    .filter { it.isActive(nowMs) }
                    .maxByOrNull { it.createdAt?.toDate()?.time ?: it.noteExpiresAt?.toDate()?.time ?: 0L }
            }.catch { emit(null) }
        }
        return combine(docFlows) { docs ->
            val nowMs = System.currentTimeMillis()
            docs.filterNotNull()
                .filter { it.isActive(nowMs) }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .distinctBy { it.authorUid }
        }
    }

    override suspend fun saveUserNote(
        authorName: String,
        authorPhotoUrl: String?,
        noteText: String,
        songTitle: String?,
        songArtist: String?,
        audioUrl: String?,
        clipStartMs: Long,
        durationSeconds: Int,
        recipientFriendUids: List<String>
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanText = noteText.trim().take(USER_NOTE_MAX_CHARS)
        val safeSongTitle = songTitle?.trim()?.take(120)?.takeIf { it.isNotBlank() }
        val safeSongArtist = songArtist?.trim()?.take(120)?.takeIf { it.isNotBlank() }
        val safeAudioUrl = audioUrl?.trim()?.take(1000)?.takeIf {
            it.startsWith("https://") || it.startsWith("builtin:")
        }
        if (cleanText.isBlank() && safeSongTitle == null && safeAudioUrl == null) {
            return Result.failure(IllegalArgumentException("Type a note or add a song first."))
        }
        val noteSafetyCheck = ChildSafetyGuard.inspectText(
            rawText = listOfNotNull(cleanText, safeSongTitle, safeSongArtist).joinToString(" "),
            surfaceLabel = "user note"
        )
        if (noteSafetyCheck is ChildSafetyCheckResult.Flagged) {
            SafetyAlertLogger.logSafetyAlertWithDb(
                db = db,
                evidenceSummary = noteSafetyCheck.evidenceSummary,
                chatOrContextId = "note:$uid"
            )
            return Result.failure(IllegalStateException(noteSafetyCheck.reason))
        }
        val safeName = authorName.trim().take(80)
            .ifBlank { auth.currentUser?.displayName?.trim()?.take(80).orEmpty() }
            .ifBlank { "StudyVerse Learner" }
        val safeAvatar = authorPhotoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }
        val safeClipStartMs = clipStartMs.coerceIn(0L, 600_000L)
        val safeDurationSeconds = durationSeconds.coerceIn(15, 60)
        val expiresAt = Timestamp(Date(System.currentTimeMillis() + USER_NOTE_EXPIRY_MS))

        val docRef1 = db.collection("user_notes").document(uid)
        val docRef2 = db.collection("userNotes").document(uid)
        val userRef = db.collection("users").document(uid)

        val payload = buildMap<String, Any> {
            put("uid", uid)
            put("authorUid", uid)
            put("authorName", safeName)
            put("userName", safeName)
            if (safeAvatar != null) {
                put("authorAvatar", safeAvatar)
                put("authorPhotoUrl", safeAvatar)
                put("avatarUrl", safeAvatar)
            }
            put("noteText", cleanText)
            put("text", cleanText)
            if (safeSongTitle != null) put("songTitle", safeSongTitle)
            if (safeSongArtist != null) put("songArtist", safeSongArtist)
            if (safeAudioUrl != null) put("audioUrl", safeAudioUrl)
            put("clipStartMs", safeClipStartMs)
            put("durationSeconds", safeDurationSeconds)
            put("expiresAt", expiresAt)
            put("noteExpiresAt", expiresAt)
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }

        val userMirrorPayload = buildMap<String, Any> {
            put("activeNote", cleanText)
            put("userName", safeName)
            if (safeAvatar != null) put("avatarUrl", safeAvatar)
            put("noteUpdatedAt", FieldValue.serverTimestamp())
            put("noteExpiresAt", expiresAt)
        }

        return try {
            val batch = db.batch()
            batch.set(docRef1, payload)
            batch.set(docRef2, payload)
            batch.set(userRef, userMirrorPayload, com.google.firebase.firestore.SetOptions.merge())
            batch.commit().await()

            dispatchFriendNoteNotificationsInFirestore(
                recipientFriendUids = recipientFriendUids,
                senderId = uid,
                senderName = safeName,
                senderPhoto = safeAvatar,
                noteText = cleanText,
                songTitle = safeSongTitle,
                songArtist = safeSongArtist
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef1.path)
            Result.failure(e)
        }
    }

    override suspend fun deleteUserNote(): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef1 = db.collection("user_notes").document(uid)
        val docRef2 = db.collection("userNotes").document(uid)
        val userRef = db.collection("users").document(uid)

        val userClearPayload = mapOf(
            "activeNote" to FieldValue.delete(),
            "noteUpdatedAt" to FieldValue.delete(),
            "noteExpiresAt" to FieldValue.delete()
        )

        return try {
            val batch = db.batch()
            batch.delete(docRef1)
            batch.delete(docRef2)
            batch.set(userRef, userClearPayload, com.google.firebase.firestore.SetOptions.merge())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef1.path)
            Result.failure(e)
        }
    }

    private fun parseUserNoteFromUserDoc(doc: DocumentSnapshot): UserNoteDoc? {
        if (!doc.exists()) return null
        val activeNote = doc.getString("activeNote")?.trim() ?: doc.getString("noteText")?.trim()
        if (activeNote.isNullOrBlank()) return null
        val uid = doc.getString("uid")?.trim().orEmpty().ifBlank { doc.id }
        val name = doc.getString("displayName")?.trim() ?: doc.getString("userName")?.trim() ?: doc.getString("authorName")?.trim().orEmpty()
        val avatar = doc.getString("photoUrl")?.trim() ?: doc.getString("avatarUrl")?.trim() ?: doc.getString("authorAvatar")?.trim()
        val expiresAt = doc.getTimestamp("noteExpiresAt") ?: doc.getTimestamp("expiresAt")
        val updatedAt = doc.getTimestamp("noteUpdatedAt") ?: doc.getTimestamp("createdAt")
        return UserNoteDoc(
            id = uid,
            authorUid = uid,
            authorName = name.ifBlank { "StudyVerse Learner" },
            authorPhotoUrl = avatar,
            noteText = activeNote,
            noteExpiresAt = expiresAt,
            createdAt = updatedAt
        )
    }

    private suspend fun dispatchFriendNoteNotificationsInFirestore(
        recipientFriendUids: List<String>,
        senderId: String,
        senderName: String,
        senderPhoto: String?,
        noteText: String,
        songTitle: String?,
        songArtist: String?
    ) {
        val targets = recipientFriendUids.distinct().filter { it.isNotBlank() && it != senderId }
        if (targets.isEmpty()) return
        val safePreview = StudyVerseNotificationContract.buildNoteNotificationPreview(
            noteText = noteText,
            songTitle = songTitle,
            songArtist = songArtist
        )
        runCatching {
            targets.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { recipientId ->
                    val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
                    val docRef = db.collection("notifications").document(notifId)
                    val payload = buildMap<String, Any> {
                        put("recipientId", recipientId)
                        put("senderId", senderId)
                        put("senderName", senderName)
                        if (senderPhoto != null) put("senderPhoto", senderPhoto)
                        put("type", "note")
                        put("previewText", safePreview)
                        put("isRead", false)
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }
        }.onFailure { err ->
            if (err is CancellationException) throw err
            Log.w("FirestoreFriendsChatRepo", "Failed dispatching note notifications", err)
        }
    }

    private fun parseUserNoteDoc(doc: DocumentSnapshot): UserNoteDoc? {
        if (!doc.exists()) return null
        val authorUid = doc.getString("authorUid")?.trim()?.takeIf { it.isNotBlank() } ?: doc.id
        val authorName = doc.getString("authorName")?.trim().orEmpty()
        val authorAvatar = doc.getString("authorAvatar")?.trim()?.takeIf { it.isNotBlank() }
            ?: doc.getString("authorPhotoUrl")?.trim()?.takeIf { it.isNotBlank() }
        val noteText = doc.getString("noteText")?.trim().orEmpty()
        val songTitle = doc.getString("songTitle")?.trim()?.takeIf { it.isNotBlank() }
        val songArtist = doc.getString("songArtist")?.trim()?.takeIf { it.isNotBlank() }
        val combinedSongTitle = when {
            songTitle != null && songArtist != null -> "$songTitle - $songArtist"
            songTitle != null -> songTitle
            else -> doc.getString("noteSongTitle")?.trim()?.takeIf { it.isNotBlank() }
        }
        val audioUrl = doc.getString("audioUrl")?.trim()?.takeIf { it.isNotBlank() }
            ?: doc.getString("noteAudioUrl")?.trim()?.takeIf { it.isNotBlank() }
        val clipStartMs = (doc.get("clipStartMs") as? Number)?.toLong()?.coerceAtLeast(0L)
            ?: (doc.get("noteClipStartMs") as? Number)?.toLong()?.coerceAtLeast(0L)
            ?: 0L
        val durationSeconds = (doc.get("durationSeconds") as? Number)?.toInt()?.coerceIn(15, 60)
            ?: (doc.get("noteDurationSeconds") as? Number)?.toInt()?.coerceIn(15, 60)
            ?: 30
        val expiresAt = doc.getTimestamp("expiresAt") ?: doc.getTimestamp("noteExpiresAt")
        val createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return UserNoteDoc(
            id = doc.id,
            authorUid = authorUid,
            authorName = authorName,
            authorPhotoUrl = authorAvatar,
            noteText = noteText,
            noteSongTitle = combinedSongTitle,
            noteAudioUrl = audioUrl,
            noteClipStartMs = clipStartMs,
            noteDurationSeconds = durationSeconds,
            noteExpiresAt = expiresAt,
            createdAt = createdAt
        )
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}

const val INCOMING_CALL_FRESH_WINDOW_MS: Long = 60_000L

fun isIncomingCallFresh(
    call: CallSessionDoc,
    nowMs: Long = System.currentTimeMillis()
): Boolean {
    val ts = call.createdAt ?: call.updatedAt ?: return true
    val ageMs = nowMs - ts.toDate().time
    return ageMs <= INCOMING_CALL_FRESH_WINDOW_MS
}

fun filterFreshIncomingRingingCalls(
    calls: List<CallSessionDoc>,
    calleeUid: String,
    nowMs: Long = System.currentTimeMillis()
): List<CallSessionDoc> {
    if (calleeUid.isBlank()) return emptyList()
    return calls
        .filter { call ->
            call.id.isNotBlank() &&
                call.calleeUid == calleeUid &&
                (call.status == CallSessionDoc.STATUS_CALLING ||
                    call.status == CallSessionDoc.STATUS_RINGING) &&
                isIncomingCallFresh(call, nowMs)
        }
        .sortedByDescending { it.createdAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
}

/**
 * Single-field Firestore query (.collection("calls").whereEqualTo("calleeUid", uid))
 * with Kotlin filtering for status == "calling"|"ringing" and 60s recency so no composite index
 * is ever needed, plus automatic retry if a transient network/auth blip closes the stream.
 */
fun observeIncomingRingingCallsFromFirestore(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    uid: String
): Flow<List<CallSessionDoc>> {
    if (uid.isBlank()) return flowOf(emptyList())
    return callbackFlow {
        var latestRawCalls: List<CallSessionDoc> = emptyList()
        val registration = db.collection("calls")
            .whereEqualTo("calleeUid", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "calls")
                    Log.w("IncomingCallObserver", "calls listener error for $uid", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                latestRawCalls = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CallSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                trySend(filterFreshIncomingRingingCalls(latestRawCalls, uid))
            }

        val freshnessTicker = launch {
            while (isActive) {
                delay(5_000L)
                if (latestRawCalls.isNotEmpty()) {
                    trySend(filterFreshIncomingRingingCalls(latestRawCalls, uid))
                }
            }
        }

        awaitClose {
            freshnessTicker.cancel()
            registration.remove()
        }
    }.retryWhen { cause, _ ->
        if (cause is CancellationException) return@retryWhen false
        if (auth.currentUser?.uid != uid) return@retryWhen false
        delay(2_000L)
        auth.currentUser?.uid == uid
    }.catch { error ->
        if (error is CancellationException) throw error
        Log.w("IncomingCallObserver", "Incoming calls stream stopped for $uid", error)
        emit(emptyList())
    }
}

fun isMissedOrCancelledCallStatus(status: String): Boolean {
    return status.equals(CallSessionDoc.STATUS_MISSED, ignoreCase = true) ||
        status.equals("cancelled", ignoreCase = true) ||
        status.equals("canceled", ignoreCase = true)
}

fun observeAllCalleeCallsFromFirestore(
    db: FirebaseFirestore,
    auth: FirebaseAuth,
    uid: String
): Flow<List<CallSessionDoc>> {
    if (uid.isBlank()) return flowOf(emptyList())
    return callbackFlow {
        val registration = db.collection("calls")
            .whereEqualTo("calleeUid", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "calls")
                    Log.w("IncomingCallObserver", "callee calls listener error for $uid", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val allCalls = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CallSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                trySend(allCalls)
            }

        awaitClose {
            registration.remove()
        }
    }.retryWhen { cause, _ ->
        if (cause is CancellationException) return@retryWhen false
        if (auth.currentUser?.uid != uid) return@retryWhen false
        delay(2_000L)
        auth.currentUser?.uid == uid
    }.catch { error ->
        if (error is CancellationException) throw error
        Log.w("IncomingCallObserver", "Callee calls stream stopped for $uid", error)
        emit(emptyList())
    }
}

suspend fun setActiveChatPresenceInFirestore(
    context: Context,
    peerUid: String?
): Result<Unit> {
    val auth = Firebase.auth
    val currentUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
        ?: return Result.success(Unit)
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val docRef = db.collection("users").document(currentUid)
    val cleanPeerUid = peerUid?.trim()?.take(128)?.takeIf { it.isNotBlank() && it != currentUid }
    val payload = hashMapOf<String, Any?>(
        "activeChatWithUid" to cleanPeerUid,
        "activeChatUpdatedAt" to FieldValue.serverTimestamp()
    )
    return try {
        docRef.set(payload, SetOptions.merge()).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, docRef.path)
        Result.failure(e)
    }
}

fun observePeerActiveChatPresenceInFirestore(
    context: Context,
    peerUid: String
): Flow<Pair<String?, Timestamp?>> {
    val cleanPeerUid = peerUid.trim()
    if (cleanPeerUid.isBlank()) return flowOf(null to null)
    val auth = Firebase.auth
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val docRef = db.collection("users").document(cleanPeerUid)
    return callbackFlow {
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, docRef.path)
                trySend(null to null)
                return@addSnapshotListener
            }
            if (snapshot == null || !snapshot.exists()) {
                trySend(null to null)
                return@addSnapshotListener
            }
            val activeWith = snapshot.getString("activeChatWithUid")?.takeIf { it.isNotBlank() }
            val updatedAt = snapshot.getTimestamp("activeChatUpdatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            trySend(activeWith to updatedAt)
        }
        awaitClose { registration.remove() }
    }.retryWhen { cause, _ ->
        if (cause is CancellationException) return@retryWhen false
        if (auth.currentUser == null) return@retryWhen false
        delay(2_000L)
        auth.currentUser != null
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(null to null)
    }
}

suspend fun sendOptimisticMediaMessageToFirestore(
    context: Context,
    conversationId: String,
    participantUids: List<String>,
    text: String,
    messageType: String,
    mediaUrl: String,
    mediaName: String,
    mediaMimeType: String,
    mediaSizeBytes: Long,
    replyToMessageId: String? = null,
    replyPreviewText: String? = null,
    maxViews: Int = 0,
    fontStyle: String? = null
): Result<String> {
    return try {
        val repo = FirestoreFriendsChatRepository(
            context = context.applicationContext,
            auth = Firebase.auth
        )
        repo.sendMessage(
            conversationId = conversationId,
            participantUids = participantUids,
            text = text,
            messageType = messageType,
            mediaUrl = mediaUrl,
            mediaName = mediaName,
            mediaMimeType = mediaMimeType,
            mediaSizeBytes = mediaSizeBytes,
            replyToMessageId = replyToMessageId,
            replyPreviewText = replyPreviewText,
            maxViews = maxViews,
            fontStyle = fontStyle
        )
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: Exception) {
        Result.failure(e)
    }
}

suspend fun incrementLimitedMediaViewCountInFirestore(
    context: Context,
    conversationId: String,
    messageId: String,
    currentViewCount: Int,
    maxViews: Int
): Result<Int> {
    if (conversationId.isBlank() || messageId.isBlank() || maxViews !in 1..2) {
        return Result.failure(IllegalArgumentException("Invalid limited-view media message."))
    }
    val nextCount = (currentViewCount + 1).coerceAtMost(maxViews)
    if (nextCount <= currentViewCount) {
        return Result.success(currentViewCount)
    }
    return try {
        val db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
        msgRef.update(
            mapOf(
                "viewCount" to nextCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(nextCount)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "conversations/$conversationId/messages/$messageId")
        Result.failure(e)
    }
}

suspend fun fetchFriendshipSinceTimestamp(
    context: Context,
    currentUid: String,
    peerUid: String
): Timestamp? {
    if (currentUid.isBlank() || peerUid.isBlank() || currentUid == peerUid) return null
    return try {
        val db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
        val pairId = deterministicPairId(currentUid, peerUid)
        val snap = db.collection("friendships").document(pairId).get().await()
        if (snap.exists()) {
            snap.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } else {
            null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }
}

suspend fun sendChatSystemAlertToFirestore(
    context: Context,
    conversationId: String,
    participantUids: List<String>,
    alertText: String
): Result<String> {
    if (conversationId.isBlank() || alertText.isBlank()) {
        return Result.failure(IllegalArgumentException("Invalid alert payload."))
    }
    val repo = FirestoreFriendsChatRepository(
        context = context.applicationContext,
        auth = Firebase.auth
    )
    return repo.sendMessage(
        conversationId = conversationId,
        participantUids = participantUids,
        text = alertText.trim().take(240),
        messageType = "text"
    )
}

const val ADMIN_SUPPORT_EMAIL = PRIMARY_ADMIN_EMAIL

fun isCurrentUserAdmin(auth: FirebaseAuth = Firebase.auth): Boolean {
    val user = auth.currentUser ?: return false
    return isAdminAccount(
        uid = user.uid,
        email = user.email,
        isEmailVerified = user.isEmailVerified
    )
}

data class SafetyReportDoc(
    val id: String = "",
    val reporterUid: String = "",
    val reporterName: String = "",
    val reportedUid: String = "",
    val reportedName: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "pending",
    val timestamp: Timestamp? = null,
    val resolvedAt: Timestamp? = null
)

suspend fun submitSafetyReportToFirestore(
    context: Context,
    reportedUid: String,
    reportedName: String,
    reporterName: String,
    reason: String,
    details: String
): Result<String> {
    val auth = Firebase.auth
    val currentUser = auth.currentUser
        ?: return Result.failure(IllegalStateException("Sign in to submit a safety report."))
    val uid = currentUser.uid
    if (reportedUid.isBlank() || reportedUid == uid) {
        return Result.failure(IllegalArgumentException("Invalid account to report."))
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val reportRef = db.collection("reports").document(reportId)

    val safeReporterName = reporterName.trim().take(80)
        .ifBlank { currentUser.displayName?.trim()?.take(80).orEmpty() }
        .ifBlank { "StudyVerse User" }
    val safeReportedName = reportedName.trim().take(80)
        .ifBlank { "StudyVerse User" }
    val safeReason = reason.trim().take(80).ifBlank { "Other concern" }
    val safeDetails = details.trim().take(500)

    val payload = mapOf(
        "reporterUid" to uid,
        "reporterName" to safeReporterName,
        "reportedUid" to reportedUid,
        "reportedName" to safeReportedName,
        "reason" to safeReason,
        "details" to safeDetails,
        "timestamp" to FieldValue.serverTimestamp(),
        "status" to "pending"
    )
    return try {
        reportRef.set(payload).await()
        Result.success(reportId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, reportRef.path)
        Result.failure(e)
    }
}

fun observeAdminSafetyReports(context: Context): Flow<List<SafetyReportDoc>> {
    val auth = Firebase.auth
    if (!isCurrentUserAdmin(auth)) {
        return flowOf(emptyList())
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    return callbackFlow {
        val registration = db.collection("reports")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "reports")
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val items = snapshot.documents.map { doc ->
                    SafetyReportDoc(
                        id = doc.id,
                        reporterUid = doc.getString("reporterUid").orEmpty(),
                        reporterName = doc.getString("reporterName").orEmpty().ifBlank { "StudyVerse User" },
                        reportedUid = doc.getString("reportedUid").orEmpty(),
                        reportedName = doc.getString("reportedName").orEmpty().ifBlank { "StudyVerse User" },
                        reason = doc.getString("reason").orEmpty().ifBlank { "Other concern" },
                        details = doc.getString("details").orEmpty(),
                        status = doc.getString("status").orEmpty().ifBlank { "pending" },
                        timestamp = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        resolvedAt = doc.getTimestamp("resolvedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(emptyList())
    }
}

suspend fun updateSafetyReportStatus(
    context: Context,
    reportId: String,
    newStatus: String
): Result<Unit> {
    val auth = Firebase.auth
    if (!isCurrentUserAdmin(auth)) {
        return Result.failure(IllegalStateException("Admin access required."))
    }
    if (reportId.isBlank() || newStatus !in listOf("pending", "resolved")) {
        return Result.failure(IllegalArgumentException("Invalid report status update."))
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val reportRef = db.collection("reports").document(reportId)
    return try {
        val updates = buildMap<String, Any> {
            put("status", newStatus)
            if (newStatus == "resolved") {
                put("resolvedAt", FieldValue.serverTimestamp())
            } else {
                put("resolvedAt", FieldValue.delete())
            }
        }
        reportRef.update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, reportRef.path)
        Result.failure(e)
    }
}

data class SafetyAlertDoc(
    val id: String = "",
    val offenderUid: String = "",
    val offenderName: String = "",
    val offenderEmail: String = "",
    val incidentType: String = "CSAM_SAFETY_FLAG",
    val evidenceSummary: String = "",
    val chatOrContextId: String = "",
    val status: String = "PENDING_ADMIN_REVIEW",
    val timestamp: Timestamp? = null,
    val reviewedAt: Timestamp? = null
)

fun observeAdminSafetyAlerts(context: Context): Flow<List<SafetyAlertDoc>> {
    val auth = Firebase.auth
    if (!isCurrentUserAdmin(auth)) {
        return flowOf(emptyList())
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    return callbackFlow {
        val registration = db.collection("safety_alerts")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(100)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "safety_alerts")
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val items = snapshot.documents.map { doc ->
                    SafetyAlertDoc(
                        id = doc.id,
                        offenderUid = doc.getString("offenderUid").orEmpty(),
                        offenderName = doc.getString("offenderName").orEmpty().ifBlank { "StudyVerse User" },
                        offenderEmail = doc.getString("offenderEmail").orEmpty(),
                        incidentType = doc.getString("incidentType").orEmpty().ifBlank { "CSAM_SAFETY_FLAG" },
                        evidenceSummary = doc.getString("evidenceSummary").orEmpty(),
                        chatOrContextId = doc.getString("chatOrContextId").orEmpty(),
                        status = doc.getString("status").orEmpty().ifBlank { "PENDING_ADMIN_REVIEW" },
                        timestamp = doc.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        reviewedAt = doc.getTimestamp("reviewedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(emptyList())
    }
}

suspend fun updateSafetyAlertStatus(
    context: Context,
    alertId: String,
    newStatus: String
): Result<Unit> {
    val auth = Firebase.auth
    if (!isCurrentUserAdmin(auth)) {
        return Result.failure(IllegalStateException("Admin access required."))
    }
    if (alertId.isBlank() || newStatus.isBlank()) {
        return Result.failure(IllegalArgumentException("Invalid safety alert update."))
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val alertRef = db.collection("safety_alerts").document(alertId)
    return try {
        alertRef.update(
            mapOf(
                "status" to newStatus,
                "reviewedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, alertRef.path)
        Result.failure(e)
    }
}

@Keep
@IgnoreExtraProperties
data class ModerationAppealDoc(
    val id: String = "",
    val uid: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val actionId: String = "",
    val actionType: String = "",
    val warningId: String = "",
    val originalReason: String = "",
    val appealMessage: String = "",
    val status: String = "pending",
    val reviewedByAdminEmail: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val reviewedAt: Timestamp? = null
)

fun sanitizeModerationActionId(raw: String): String {
    val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return cleaned.ifBlank { "penalty_active" }.take(80)
}

fun observeUserModerationAppeals(
    context: Context,
    uid: String?
): Flow<List<ModerationAppealDoc>> {
    if (uid.isNullOrBlank()) {
        return flowOf(emptyList())
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    return callbackFlow {
        val registration = db.collection("moderation_appeals")
            .whereEqualTo("uid", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "moderation_appeals")
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val items = snapshot.documents.map { doc ->
                    ModerationAppealDoc(
                        id = doc.id,
                        uid = doc.getString("uid").orEmpty(),
                        userName = doc.getString("userName").orEmpty(),
                        userEmail = doc.getString("userEmail").orEmpty(),
                        actionId = doc.getString("actionId").orEmpty(),
                        actionType = doc.getString("actionType").orEmpty(),
                        warningId = doc.getString("warningId").orEmpty(),
                        originalReason = doc.getString("originalReason").orEmpty(),
                        appealMessage = doc.getString("appealMessage").orEmpty(),
                        status = doc.getString("status").orEmpty().ifBlank { "pending" },
                        reviewedByAdminEmail = doc.getString("reviewedByAdminEmail").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        reviewedAt = doc.getTimestamp("reviewedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(emptyList())
    }
}

fun observeAdminModerationAppeals(context: Context): Flow<List<ModerationAppealDoc>> {
    val auth = Firebase.auth
    if (!isCurrentUserAdmin(auth)) {
        return flowOf(emptyList())
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    return callbackFlow {
        val registration = db.collection("moderation_appeals")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "moderation_appeals")
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val items = snapshot.documents.map { doc ->
                    ModerationAppealDoc(
                        id = doc.id,
                        uid = doc.getString("uid").orEmpty(),
                        userName = doc.getString("userName").orEmpty().ifBlank { "StudyVerse User" },
                        userEmail = doc.getString("userEmail").orEmpty(),
                        actionId = doc.getString("actionId").orEmpty(),
                        actionType = doc.getString("actionType").orEmpty(),
                        warningId = doc.getString("warningId").orEmpty(),
                        originalReason = doc.getString("originalReason").orEmpty(),
                        appealMessage = doc.getString("appealMessage").orEmpty(),
                        status = doc.getString("status").orEmpty().ifBlank { "pending" },
                        reviewedByAdminEmail = doc.getString("reviewedByAdminEmail").orEmpty(),
                        createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        reviewedAt = doc.getTimestamp("reviewedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    )
                }
                trySend(items)
            }
        awaitClose { registration.remove() }
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(emptyList())
    }
}

suspend fun submitModerationAppeal(
    context: Context,
    actionId: String,
    actionType: String,
    originalReason: String,
    appealMessage: String,
    warningId: String = ""
): Result<Unit> {
    val auth = Firebase.auth
    val currentUser = auth.currentUser
        ?: return Result.failure(IllegalStateException("Sign in required to submit an appeal."))
    val uid = currentUser.uid
    val normalizedType = actionType.trim().lowercase(Locale.ROOT)
    if (normalizedType !in setOf("suspension", "block", "warning")) {
        return Result.failure(IllegalArgumentException("Unsupported penalty type."))
    }
    val trimmedMessage = appealMessage.trim().take(300)
    if (trimmedMessage.isEmpty()) {
        return Result.failure(IllegalArgumentException("Please enter your appeal message."))
    }
    val safeActionId = sanitizeModerationActionId(actionId)
    val appealDocId = "${uid}_${safeActionId}".take(128)
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val appealRef = db.collection("moderation_appeals").document(appealDocId)

    return try {
        val existingSnap = appealRef.get().await()
        if (existingSnap.exists()) {
            return Result.failure(
                IllegalStateException("An appeal has already been submitted for this penalty.")
            )
        }
        val dirSnap = runCatching {
            db.collection("user_directory").document(uid).get().await()
        }.getOrNull()
        val resolvedName = dirSnap?.getString("displayName")
            ?.takeIf { it.isNotBlank() }
            ?: currentUser.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "StudyVerse User"

        val payload = buildMap<String, Any> {
            put("uid", uid)
            put("userName", resolvedName.trim().take(80))
            val safeEmail = currentUser.email?.trim()?.take(254).orEmpty()
            if (safeEmail.isNotEmpty()) {
                put("userEmail", safeEmail)
            }
            put("actionId", safeActionId)
            put("actionType", normalizedType)
            val safeWarningId = warningId.trim().take(128)
            if (safeWarningId.isNotEmpty()) {
                put("warningId", safeWarningId)
            }
            put("originalReason", originalReason.trim().take(500))
            put("appealMessage", trimmedMessage)
            put("status", "pending")
            put("createdAt", FieldValue.serverTimestamp())
            put("updatedAt", FieldValue.serverTimestamp())
        }
        appealRef.set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, appealRef.path)
        Result.failure(e)
    }
}

suspend fun approveModerationAppeal(
    context: Context,
    appeal: ModerationAppealDoc,
    adminEmail: String,
    onToggleBlockFallback: (uid: String, shouldBlock: Boolean) -> Unit = { _, _ -> }
): Result<Unit> {
    val auth = Firebase.auth
    if (!isCurrentUserAdmin(auth)) {
        return Result.failure(IllegalStateException("Admin access required."))
    }
    if (appeal.id.isBlank() || appeal.uid.isBlank()) {
        return Result.failure(IllegalArgumentException("Invalid appeal record."))
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val appealRef = db.collection("moderation_appeals").document(appeal.id)
    return try {
        when (appeal.actionType.lowercase(Locale.ROOT)) {
            "suspension" -> {
                val clearSuspension = mapOf(
                    "isSuspended" to false,
                    "suspendedUntil" to FieldValue.delete(),
                    "suspensionReason" to FieldValue.delete(),
                    "suspensionDuration" to FieldValue.delete(),
                    "suspensionActionId" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("user_directory").document(appeal.uid)
                    .set(clearSuspension, SetOptions.merge()).await()
                db.collection("users").document(appeal.uid)
                    .set(clearSuspension, SetOptions.merge()).await()
            }
            "block" -> {
                onToggleBlockFallback(appeal.uid, false)
                val clearDirBlock = mapOf(
                    "isAdminBlocked" to false,
                    "isBlocked" to false,
                    "blockActionId" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                val clearUserBlock = mapOf(
                    "isBlocked" to false,
                    "status" to "active",
                    "blockReason" to FieldValue.delete(),
                    "blockActionId" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("user_directory").document(appeal.uid)
                    .set(clearDirBlock, SetOptions.merge()).await()
                db.collection("users").document(appeal.uid)
                    .set(clearUserBlock, SetOptions.merge()).await()
            }
            "warning" -> {
                val clearWarning = mapOf(
                    "hasActiveWarning" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("user_directory").document(appeal.uid)
                    .set(clearWarning, SetOptions.merge()).await()
                db.collection("users").document(appeal.uid)
                    .set(clearWarning, SetOptions.merge()).await()
                val targetWarningId = appeal.warningId.ifBlank {
                    appeal.actionId.removePrefix("warning_")
                }
                if (targetWarningId.isNotBlank()) {
                    runCatching {
                        db.collection("users").document(appeal.uid)
                            .collection("warnings").document(targetWarningId)
                            .update(
                                mapOf(
                                    "acknowledged" to true,
                                    "acknowledgedAt" to FieldValue.serverTimestamp(),
                                    "appealApproved" to true
                                )
                            ).await()
                    }
                }
            }
        }
        appealRef.update(
            mapOf(
                "status" to "approved",
                "reviewedByAdminEmail" to adminEmail.trim().take(120),
                "reviewedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, appealRef.path)
        Result.failure(e)
    }
}

suspend fun rejectModerationAppeal(
    context: Context,
    appealId: String,
    adminEmail: String
): Result<Unit> {
    val auth = Firebase.auth
    if (!isCurrentUserAdmin(auth)) {
        return Result.failure(IllegalStateException("Admin access required."))
    }
    if (appealId.isBlank()) {
        return Result.failure(IllegalArgumentException("Invalid appeal ID."))
    }
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val appealRef = db.collection("moderation_appeals").document(appealId)
    return try {
        appealRef.update(
            mapOf(
                "status" to "rejected",
                "reviewedByAdminEmail" to adminEmail.trim().take(120),
                "reviewedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, appealRef.path)
        Result.failure(e)
    }
}

const val MAX_CHAT_VIDEO_UPLOAD_BYTES: Long = 100L * 1024L * 1024L
const val MAX_CHAT_IMAGE_DIMENSION_PX: Int = 1280
const val CHAT_IMAGE_JPEG_QUALITY: Int = 78

data class PreparedChatMediaFile(
    val tempFile: File,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long
)

fun resolveUriSizeBytesSafely(context: Context, uri: Uri): Long {
    val resolver = context.applicationContext.contentResolver
    // 1. Check AssetFileDescriptor length first (fast and works for most content:// URIs)
    val afdLength = runCatching {
        resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
            val len = afd.length
            if (len > 0L) len else afd.parcelFileDescriptor.statSize
        } ?: -1L
    }.getOrDefault(-1L)
    if (afdLength > 0L) return afdLength

    // 2. Fallback to OpenableColumns.SIZE query
    val queriedSize = runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !cursor.isNull(idx)) cursor.getLong(idx) else -1L
            } else {
                -1L
            }
        } ?: -1L
    }.getOrDefault(-1L)
    if (queriedSize > 0L) return queriedSize

    // 3. Fallback for direct file:// URIs
    if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
        val len = runCatching { File(uri.path!!).length() }.getOrDefault(-1L)
        if (len > 0L) return len
    }
    return -1L
}

fun isUriReadableSafely(context: Context, uri: Uri): Boolean {
    return runCatching {
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            val file = File(uri.path!!)
            file.exists() && file.canRead() && file.length() > 0L
        } else {
            context.applicationContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true }
                ?: context.applicationContext.contentResolver.openInputStream(uri)?.use { true }
                ?: false
        }
    }.getOrDefault(false)
}

fun copyPickedUriToAppCacheFile(
    context: Context,
    uri: Uri,
    extension: String,
    maxBytes: Long? = null
): Result<File> {
    val appCtx = context.applicationContext
    val resolver = appCtx.contentResolver
    try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
    } catch (_: Throwable) {
        // Photo Picker URIs often reject persistable permission; immediate copy below handles them safely.
    }

    if (maxBytes != null) {
        val knownSize = resolveUriSizeBytesSafely(appCtx, uri)
        if (knownSize > maxBytes) {
            val maxMb = (maxBytes / (1024L * 1024L)).coerceAtLeast(1L)
            return Result.failure(
                IllegalArgumentException("Could not send media, try a smaller file (max $maxMb MB)")
            )
        }
    }

    val cleanExt = extension.trim().trimStart('.').lowercase(Locale.ROOT).ifBlank { "bin" }
    val cacheFile = File(appCtx.cacheDir, "outbound_media_${System.currentTimeMillis()}.$cleanExt")
    return try {
        val inputStream = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            File(uri.path!!).takeIf { it.exists() && it.canRead() }?.inputStream()
        } else {
            runCatching { resolver.openInputStream(uri) }.getOrNull()
                ?: runCatching { resolver.openAssetFileDescriptor(uri, "r")?.createInputStream() }.getOrNull()
        } ?: return Result.failure(IllegalStateException("Selected media could not be opened."))

        var totalBytes = 0L
        inputStream.use { input ->
            cacheFile.outputStream().use { output ->
                if (maxBytes == null) {
                    totalBytes = input.copyTo(output)
                } else {
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > maxBytes) {
                            val maxMb = (maxBytes / (1024L * 1024L)).coerceAtLeast(1L)
                            runCatching { cacheFile.delete() }
                            return Result.failure(
                                IllegalArgumentException("Could not send media, try a smaller file (max $maxMb MB)")
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
                output.flush()
            }
        }

        if (!cacheFile.exists() || cacheFile.length() <= 0L || totalBytes <= 0L) {
            runCatching { cacheFile.delete() }
            return Result.failure(IllegalStateException("Selected media is empty or unreadable."))
        }

        Result.success(cacheFile)
    } catch (oom: OutOfMemoryError) {
        runCatching { cacheFile.delete() }
        Result.failure(IllegalStateException("Could not send media, try a smaller file", oom))
    } catch (t: Throwable) {
        runCatching { cacheFile.delete() }
        Result.failure(IllegalStateException("Could not send media, try a smaller file", t))
    }
}

suspend fun prepareCompressedImageTempFile(
    context: Context,
    uri: Uri,
    displayName: String,
    maxDimensionPx: Int = MAX_CHAT_IMAGE_DIMENSION_PX,
    jpegQuality: Int = CHAT_IMAGE_JPEG_QUALITY,
    localCachePath: String? = null
): Result<PreparedChatMediaFile> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val baseName = displayName
        .substringBeforeLast('.')
        .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        .ifBlank { "photo_${System.currentTimeMillis()}" }
    val finalDisplayName = "$baseName.jpg"
    val tempFile = File(appCtx.cacheDir, "chat_img_${System.currentTimeMillis()}_$finalDisplayName")

    var ephemeralSourceFile: File? = null
    var decodedBitmap: Bitmap? = null
    var scaledBitmap: Bitmap? = null
    var orientedBitmap: Bitmap? = null
    try {
        val explicitCacheFile = localCachePath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() && it.canRead() && it.length() > 0L }
        val fileUriSource = uri
            .takeIf { it.scheme == "file" && !it.path.isNullOrBlank() }
            ?.path
            ?.let(::File)
            ?.takeIf { it.exists() && it.canRead() && it.length() > 0L }

        val sourceFile = explicitCacheFile ?: fileUriSource ?: run {
            val copied = copyPickedUriToAppCacheFile(appCtx, uri, "img").getOrElse { err ->
                return@withContext Result.failure(
                    IllegalStateException(err.localizedMessage ?: "Selected photo could not be opened.", err)
                )
            }
            ephemeralSourceFile = copied
            copied
        }

        // Step 1: Read bounds from local file without allocating pixels in RAM
        val boundsOptions = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        runCatching {
            BitmapFactory.decodeFile(sourceFile.absolutePath, boundsOptions)
        }

        val rawWidth = boundsOptions.outWidth
        val rawHeight = boundsOptions.outHeight

        // Step 2 & 3: Decode downsampled bitmap via BitmapFactory.decodeFile when dimensions are valid
        if (rawWidth > 0 && rawHeight > 0) {
            var inSampleSize = 1
            while ((rawWidth / inSampleSize) > maxDimensionPx * 2 || (rawHeight / inSampleSize) > maxDimensionPx * 2) {
                inSampleSize *= 2
            }
            if (max(rawWidth / inSampleSize, rawHeight / inSampleSize) > maxDimensionPx &&
                max(rawWidth / (inSampleSize * 2), rawHeight / (inSampleSize * 2)) >= maxDimensionPx / 2
            ) {
                inSampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply {
                this.inSampleSize = inSampleSize.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decodedBitmap = runCatching {
                BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOptions)
            }.getOrNull()
        }

        // Step 3b: Fallback to ImageDecoder on Android 9+ (handles HEIC/WebP/OEM formats cleanly)
        var decodedWithImageDecoder = false
        if (decodedBitmap == null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            decodedBitmap = runCatching {
                val source = ImageDecoder.createSource(sourceFile)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxDimensionPx && longest > 0) {
                        val ratio = maxDimensionPx.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * ratio).roundToInt().coerceAtLeast(1),
                            (h * ratio).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            }.getOrNull()
            if (decodedBitmap != null) {
                decodedWithImageDecoder = true
            }
        }

        val nonNullDecoded = decodedBitmap
            ?: return@withContext Result.failure(IllegalStateException("Selected photo could not be opened."))

        // Step 4: Scale smoothly if still above maxDimensionPx
        val longestEdge = max(nonNullDecoded.width, nonNullDecoded.height)
        val workingAfterScale = if (longestEdge > maxDimensionPx) {
            val ratio = maxDimensionPx.toFloat() / longestEdge.toFloat()
            val targetW = (nonNullDecoded.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (nonNullDecoded.height * ratio).roundToInt().coerceAtLeast(1)
            scaledBitmap = Bitmap.createScaledBitmap(nonNullDecoded, targetW, targetH, true)
            if (scaledBitmap !== nonNullDecoded) {
                nonNullDecoded.recycle()
                decodedBitmap = null
            }
            scaledBitmap!!
        } else {
            nonNullDecoded
        }

        // Step 5: Apply EXIF orientation if decoded via BitmapFactory (ImageDecoder already applies EXIF)
        val rotationDegrees = if (!decodedWithImageDecoder && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching {
                when (ExifInterface(sourceFile.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            }.getOrDefault(0f)
        } else {
            0f
        }

        val finalBitmap = if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            orientedBitmap = Bitmap.createBitmap(
                workingAfterScale,
                0,
                0,
                workingAfterScale.width,
                workingAfterScale.height,
                matrix,
                true
            )
            if (orientedBitmap !== workingAfterScale) {
                workingAfterScale.recycle()
                if (workingAfterScale === decodedBitmap) decodedBitmap = null
                if (workingAfterScale === scaledBitmap) scaledBitmap = null
            }
            orientedBitmap!!
        } else {
            workingAfterScale
        }

        // Step 6: Compress to JPEG directly into temp cache file
        FileOutputStream(tempFile).use { fos ->
            val ok = finalBitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality.coerceIn(50, 95), fos)
            fos.flush()
            if (!ok) {
                return@withContext Result.failure(IllegalStateException("Could not compress photo."))
            }
        }

        val finalBytes = tempFile.length()
        if (finalBytes <= 0L) {
            runCatching { tempFile.delete() }
            return@withContext Result.failure(IllegalStateException("Compressed photo is empty."))
        }

        Result.success(
            PreparedChatMediaFile(
                tempFile = tempFile,
                displayName = finalDisplayName,
                mimeType = "image/jpeg",
                sizeBytes = finalBytes
            )
        )
    } catch (ce: CancellationException) {
        runCatching { tempFile.delete() }
        throw ce
    } catch (oom: OutOfMemoryError) {
        runCatching { tempFile.delete() }
        Result.failure(IllegalStateException("Photo is too large for device memory. Try a smaller file.", oom))
    } catch (t: Throwable) {
        runCatching { tempFile.delete() }
        Result.failure(IllegalStateException(t.localizedMessage ?: "Selected photo could not be opened.", t))
    } finally {
        runCatching { ephemeralSourceFile?.delete() }
        runCatching {
            if (orientedBitmap != null && !orientedBitmap!!.isRecycled) orientedBitmap!!.recycle()
        }
        runCatching {
            if (scaledBitmap != null && !scaledBitmap!!.isRecycled) scaledBitmap!!.recycle()
        }
        runCatching {
            if (decodedBitmap != null && !decodedBitmap!!.isRecycled) decodedBitmap!!.recycle()
        }
    }
}

suspend fun prepareStreamedMediaTempFile(
    context: Context,
    uri: Uri,
    displayName: String,
    mimeType: String,
    maxBytes: Long,
    mediaLabel: String = "media",
    localCachePath: String? = null
): Result<PreparedChatMediaFile> = withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val sanitizedName = displayName
        .replace(Regex("[^a-zA-Z0-9._-]"), "_")
        .ifBlank { "media_${System.currentTimeMillis()}" }
    val tempFile = File(appCtx.cacheDir, "chat_stream_${System.currentTimeMillis()}_$sanitizedName")

    try {
        val localSourceFile = localCachePath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() && it.canRead() && it.length() > 0L }
            ?: uri.takeIf { it.scheme == "file" && !it.path.isNullOrBlank() }
                ?.path
                ?.let(::File)
                ?.takeIf { it.exists() && it.canRead() && it.length() > 0L }

        if (localSourceFile != null) {
            if (localSourceFile.length() > maxBytes) {
                val maxMb = (maxBytes / (1024L * 1024L)).coerceAtLeast(1L)
                return@withContext Result.failure(
                    IllegalArgumentException("${mediaLabel.replaceFirstChar { it.uppercase() }} exceeds $maxMb MB limit. Try a smaller file.")
                )
            }
        } else {
            val knownSize = resolveUriSizeBytesSafely(appCtx, uri)
            if (knownSize > maxBytes) {
                val maxMb = (maxBytes / (1024L * 1024L)).coerceAtLeast(1L)
                return@withContext Result.failure(
                    IllegalArgumentException("${mediaLabel.replaceFirstChar { it.uppercase() }} exceeds $maxMb MB limit. Try a smaller file.")
                )
            }
        }

        val inputStream = if (localSourceFile != null) {
            localSourceFile.inputStream()
        } else {
            runCatching { appCtx.contentResolver.openInputStream(uri) }.getOrNull()
                ?: runCatching { appCtx.contentResolver.openAssetFileDescriptor(uri, "r")?.createInputStream() }.getOrNull()
        } ?: return@withContext Result.failure(IllegalStateException("Selected $mediaLabel could not be opened."))

        var totalCopied = 0L
        inputStream.use { input ->
            FileOutputStream(tempFile).use { output ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    if (!isActive) throw CancellationException("Upload cancelled")
                    val read = input.read(buffer)
                    if (read <= 0) break
                    totalCopied += read
                    if (totalCopied > maxBytes) {
                        val maxMb = (maxBytes / (1024L * 1024L)).coerceAtLeast(1L)
                        runCatching { tempFile.delete() }
                        return@withContext Result.failure(
                            IllegalArgumentException("${mediaLabel.replaceFirstChar { it.uppercase() }} exceeds $maxMb MB limit. Try a smaller file.")
                        )
                    }
                    output.write(buffer, 0, read)
                }
                output.flush()
            }
        }

        if (totalCopied <= 0L) {
            runCatching { tempFile.delete() }
            return@withContext Result.failure(IllegalStateException("Selected $mediaLabel is empty."))
        }

        Result.success(
            PreparedChatMediaFile(
                tempFile = tempFile,
                displayName = sanitizedName,
                mimeType = mimeType.ifBlank { "application/octet-stream" },
                sizeBytes = totalCopied
            )
        )
    } catch (ce: CancellationException) {
        runCatching { tempFile.delete() }
        throw ce
    } catch (oom: OutOfMemoryError) {
        runCatching { tempFile.delete() }
        Result.failure(IllegalStateException("Could not send media, try a smaller file", oom))
    } catch (t: Throwable) {
        runCatching { tempFile.delete() }
        Result.failure(IllegalStateException(t.localizedMessage ?: "Could not send media, try a smaller file", t))
    }
}

@Keep
@IgnoreExtraProperties
data class StoryLikeRecord(
    val uid: String = "",
    val name: String = "",
    val avatar: String? = null,
    val likedAt: Timestamp? = null
)

data class StoryLikesState(
    val likedByUids: Set<String> = emptySet(),
    val likesByUid: Map<String, StoryLikeRecord> = emptyMap(),
    val notifiedLikeUids: Set<String> = emptySet()
)

data class ToggleStoryLikeOutcome(
    val isLikedNow: Boolean,
    val shouldNotifyOwner: Boolean,
    val likesState: StoryLikesState
)

private fun parseStoryLikesState(snapshot: DocumentSnapshot?): StoryLikesState {
    if (snapshot == null || !snapshot.exists()) return StoryLikesState()
    val rawLikedUids = (snapshot.get("likedByUids") as? List<*>)
        ?.mapNotNull { it as? String }
        ?.filter { it.isNotBlank() }
        ?.toSet()
        .orEmpty()
    val rawNotifiedUids = (snapshot.get("notifiedLikeUids") as? List<*>)
        ?.mapNotNull { it as? String }
        ?.filter { it.isNotBlank() }
        ?.toSet()
        .orEmpty()

    val rawLikesMap = snapshot.get("likes") as? Map<*, *>
    val parsedMap = LinkedHashMap<String, StoryLikeRecord>()
    rawLikesMap?.forEach { (k, v) ->
        val entryUid = (k as? String)?.trim().orEmpty()
        val entry = v as? Map<*, *> ?: return@forEach
        val uid = (entry["uid"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: entryUid
        if (uid.isBlank()) return@forEach
        val name = (entry["name"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: "StudyVerse Friend"
        val avatar = (entry["avatar"] as? String)?.trim()?.takeIf { it.isNotBlank() }
        val likedAt = entry["likedAt"] as? Timestamp
        parsedMap[uid] = StoryLikeRecord(
            uid = uid,
            name = name,
            avatar = avatar,
            likedAt = likedAt
        )
    }
    return StoryLikesState(
        likedByUids = rawLikedUids,
        likesByUid = parsedMap,
        notifiedLikeUids = rawNotifiedUids
    )
}

fun observeStoryLikesInFirestore(
    context: Context,
    statusId: String
): Flow<StoryLikesState> {
    val cleanId = statusId.trim()
    if (cleanId.isBlank()) return flowOf(StoryLikesState())
    val auth = Firebase.auth
    val db = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )
    val docRef = db.collection("user_statuses").document(cleanId)
    return callbackFlow {
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, docRef.path)
                return@addSnapshotListener
            }
            val likedUids = (snapshot?.get("likedByUids") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
            val notifiedUids = (snapshot?.get("notifiedLikeUids") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty()
            @Suppress("UNCHECKED_CAST")
            val rawLikes = snapshot?.data?.let {
                snapshot.get("likes", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? Map<*, *>
            }
            val parsedMap = LinkedHashMap<String, StoryLikeRecord>()
            rawLikes?.forEach { (k, v) ->
                val entryUid = (k as? String)?.trim().orEmpty()
                val entry = v as? Map<*, *> ?: return@forEach
                val uid = (entry["uid"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: entryUid
                if (uid.isBlank()) return@forEach
                val name = (entry["name"] as? String)?.trim()?.takeIf { it.isNotBlank() } ?: "StudyVerse Friend"
                val avatar = (entry["avatar"] as? String)?.trim()?.takeIf { it.isNotBlank() }
                val likedAt = entry["likedAt"] as? Timestamp
                parsedMap[uid] = StoryLikeRecord(
                    uid = uid,
                    name = name,
                    avatar = avatar,
                    likedAt = likedAt
                )
            }
            trySend(
                StoryLikesState(
                    likedByUids = likedUids,
                    likesByUid = parsedMap,
                    notifiedLikeUids = notifiedUids
                )
            )
        }
        awaitClose { registration.remove() }
    }.retryWhen { cause, _ ->
        if (cause is CancellationException) return@retryWhen false
        if (auth.currentUser == null) return@retryWhen false
        delay(2_000L)
        auth.currentUser != null
    }.catch { error ->
        if (error is CancellationException) throw error
        emit(StoryLikesState())
    }
}

suspend fun toggleStoryLikeInFirestore(
    context: Context,
    statusId: String,
    storyPreviewText: String = "",
    forceLikeOnly: Boolean = false
): Result<ToggleStoryLikeOutcome> {
    val cleanStatusId = statusId.trim()
    val currentUser = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("Sign in to like stories."))
    val uid = currentUser.uid
    if (cleanStatusId.isBlank()) {
        return Result.failure(IllegalArgumentException("Invalid story ID."))
    }

    val appCtx = context.applicationContext
    val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
    val statusRef = db.collection("user_statuses").document(cleanStatusId)

    return try {
        val dirSnap = runCatching { db.collection("user_directory").document(uid).get().await() }.getOrNull()
        val likerName = dirSnap?.getString("displayName")?.trim()?.take(80)
            ?.takeIf { it.isNotBlank() }
            ?: currentUser.displayName?.trim()?.take(80)?.takeIf { it.isNotBlank() }
            ?: "StudyVerse Friend"
        val likerAvatar = dirSnap?.getString("photoUrl")?.trim()?.take(500)
            ?.takeIf { it.isNotBlank() }
            ?: currentUser.photoUrl?.toString()?.trim()?.take(500)?.takeIf { it.isNotBlank() }

        var resolvedAuthorUid = ""
        val outcome = db.runTransaction { transaction ->
            val snap = transaction.get(statusRef)
            if (!snap.exists()) {
                throw IllegalStateException("Story is no longer available.")
            }
            val authorUid = snap.getString("authorUid").orEmpty()
            resolvedAuthorUid = authorUid
            if (authorUid == uid) {
                throw IllegalStateException("You cannot like your own story.")
            }

            val currentState = parseStoryLikesState(snap)
            val alreadyLiked = uid in currentState.likedByUids
            if (alreadyLiked && forceLikeOnly) {
                return@runTransaction ToggleStoryLikeOutcome(
                    isLikedNow = true,
                    shouldNotifyOwner = false,
                    likesState = currentState
                )
            }

            if (!alreadyLiked) {
                val nextLikedUids = (currentState.likedByUids + uid).take(500)
                val firstTimeNotifying = uid !in currentState.notifiedLikeUids
                val nextNotifiedUids = if (firstTimeNotifying) {
                    (currentState.notifiedLikeUids + uid).take(500)
                } else {
                    currentState.notifiedLikeUids.toList()
                }
                val likeEntry = buildMap<String, Any> {
                    put("uid", uid)
                    put("name", likerName)
                    if (!likerAvatar.isNullOrBlank()) put("avatar", likerAvatar)
                    put("likedAt", FieldValue.serverTimestamp())
                }
                val updates = mutableMapOf<String, Any>(
                    "likedByUids" to nextLikedUids,
                    "likes.$uid" to likeEntry,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (firstTimeNotifying) {
                    updates["notifiedLikeUids"] = nextNotifiedUids
                }
                transaction.update(statusRef, updates)

                val nextLikesMap = currentState.likesByUid.toMutableMap().apply {
                    this[uid] = StoryLikeRecord(
                        uid = uid,
                        name = likerName,
                        avatar = likerAvatar,
                        likedAt = Timestamp.now()
                    )
                }
                ToggleStoryLikeOutcome(
                    isLikedNow = true,
                    shouldNotifyOwner = firstTimeNotifying,
                    likesState = StoryLikesState(
                        likedByUids = nextLikedUids.toSet(),
                        likesByUid = nextLikesMap,
                        notifiedLikeUids = nextNotifiedUids.toSet()
                    )
                )
            } else {
                val nextLikedUids = currentState.likedByUids.filterNot { it == uid }
                val updates = mapOf<String, Any>(
                    "likedByUids" to nextLikedUids,
                    "likes.$uid" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                transaction.update(statusRef, updates)

                val nextLikesMap = currentState.likesByUid.toMutableMap().apply {
                    remove(uid)
                }
                ToggleStoryLikeOutcome(
                    isLikedNow = false,
                    shouldNotifyOwner = false,
                    likesState = StoryLikesState(
                        likedByUids = nextLikedUids.toSet(),
                        likesByUid = nextLikesMap,
                        notifiedLikeUids = currentState.notifiedLikeUids
                    )
                )
            }
        }.await()

        if (outcome.isLikedNow && outcome.shouldNotifyOwner && resolvedAuthorUid.isNotBlank() && resolvedAuthorUid != uid) {
            val safePreview = storyPreviewText.trim().take(300).ifBlank { "Liked your story" }
            val safeStatusSeg = cleanStatusId.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(28)
            val safeUidSeg = uid.replace(Regex("[^a-zA-Z0-9_\\-]"), "").take(28)
            val notifId = "notif_slike_${safeStatusSeg}_${safeUidSeg}"
            val notifPayload = buildMap<String, Any> {
                put("recipientId", resolvedAuthorUid)
                put("senderId", uid)
                put("senderName", likerName)
                if (!likerAvatar.isNullOrBlank()) put("senderPhoto", likerAvatar)
                put("type", "story_like")
                put("statusId", cleanStatusId)
                put("previewText", safePreview)
                put("isRead", false)
                put("createdAt", FieldValue.serverTimestamp())
            }
            runCatching {
                db.collection("notifications").document(notifId).set(notifPayload).await()
            }.onFailure { err ->
                Log.w("StoryLikes", "Unable to write story_like notification for $cleanStatusId", err)
            }
        }

        Result.success(outcome)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, statusRef.path)
        Result.failure(e)
    }
}
