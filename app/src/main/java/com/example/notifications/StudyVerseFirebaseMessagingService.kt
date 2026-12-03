package com.example.notifications

import android.content.Context
import android.os.PowerManager
import android.util.Log
import com.example.R
import com.example.calling.CallMediaType
import com.example.calling.CallSessionDoc
import com.example.calling.FirestoreCallSignaling
import com.example.core.model.deterministicPairId
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Date

/**
 * High-priority FCM wake-up service for StudyVerse.
 * Handles incoming calls and direct chat messages even when the app is killed or screen is off,
 * and persists refreshed FCM registration tokens to Firestore users/{uid}.
 */
class StudyVerseFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        FcmTokenSyncHelper.cacheTokenLocally(applicationContext, token)
        serviceScope.launch {
            FcmTokenSyncHelper.syncTokenToFirestore(
                context = applicationContext,
                explicitToken = token
            )
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        AppVisibilityTracker.bindAppContext(applicationContext)
        StudyVerseNotificationContract.ensureNotificationChannels(applicationContext)

        val data = message.data
        val payloadType = data["type"]?.trim()?.lowercase().orEmpty()
        when (payloadType) {
            TYPE_INCOMING_CALL -> handleIncomingCallPush(data)
            TYPE_CHAT_MESSAGE, TYPE_DIRECT_MESSAGE -> handleDirectChatMessagePush(data, message)
            TYPE_MISSED_CALL -> handleMissedCallPush(data)
            else -> {
                val hasChatPayload = !data["conversationId"].isNullOrBlank() ||
                    !data["conversation_id"].isNullOrBlank()
                if (hasChatPayload) {
                    handleDirectChatMessagePush(data, message)
                }
            }
        }
    }

    private fun handleIncomingCallPush(data: Map<String, String>) {
        val callId = (data["callId"] ?: data["call_id"]).orEmpty().trim()
        if (callId.isBlank()) return
        if (callId in AppVisibilityTracker.handledCallIds || IncomingCallRinger.isRinging(callId)) {
            return
        }

        val currentUid = Firebase.auth.currentUser?.uid.orEmpty()
        val callerUid = (data["callerUid"] ?: data["caller_uid"]).orEmpty().trim()
        if (currentUid.isNotBlank() && callerUid == currentUid) {
            return
        }

        val calleeUid = (data["calleeUid"] ?: data["callee_uid"]).orEmpty().trim().ifBlank { currentUid }
        val callerName = (data["callerName"] ?: data["caller_name"]).orEmpty().trim().ifBlank { "Study Peer" }
        val callerPhotoUrl = (data["callerPhotoUrl"] ?: data["caller_photo_url"])?.trim()?.takeIf { it.isNotBlank() }
        val rawCallType = (data["callType"] ?: data["call_type"]).orEmpty().trim().uppercase()
        val resolvedCallType = if (rawCallType == CallMediaType.VIDEO.name) {
            CallMediaType.VIDEO.name
        } else {
            CallMediaType.AUDIO.name
        }
        val conversationId = (data["conversationId"] ?: data["conversation_id"]).orEmpty().trim().ifBlank {
            if (callerUid.isNotBlank() && calleeUid.isNotBlank()) {
                deterministicPairId(callerUid, calleeUid)
            } else {
                ""
            }
        }
        val createdAtMs = (data["createdAtMs"] ?: data["timestamp"])?.toLongOrNull() ?: System.currentTimeMillis()

        val callSession = CallSessionDoc(
            id = callId,
            callerUid = callerUid,
            callerName = callerName,
            calleeUid = calleeUid,
            participantUids = listOf(callerUid, calleeUid).filter { it.isNotBlank() }.sorted(),
            conversationId = conversationId,
            callType = resolvedCallType,
            status = CallSessionDoc.STATUS_RINGING,
            createdAt = Timestamp(Date(createdAtMs))
        )

        val wakeLock = acquireShortWakeLock("StudyVerse:FcmIncomingCallWakeLock", 15_000L)
        try {
            runBlocking(Dispatchers.IO) {
                if (currentUid.isNotBlank()) {
                    withTimeoutOrNull(3_000L) {
                        runCatching {
                            FirestoreCallSignaling.fromContext(applicationContext)
                                .acknowledgeIncomingCallRinging(callId)
                        }
                    }
                }
                val resolvedPhoto = callerPhotoUrl ?: resolveSenderPhotoUrl(callerUid)
                StudyVerseNotificationContract.dispatchFcmIncomingCallNotificationWithAvatar(
                    context = applicationContext,
                    call = callSession,
                    callerPhotoUrl = resolvedPhoto
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error handling FCM incoming call push for $callId", e)
            StudyVerseNotificationContract.dispatchFcmIncomingCallNotification(
                context = applicationContext,
                call = callSession
            )
        } finally {
            releaseWakeLockSafely(wakeLock)
        }
    }

    private fun handleDirectChatMessagePush(
        data: Map<String, String>,
        remoteMessage: RemoteMessage
    ) {
        val currentUser = Firebase.auth.currentUser
        val currentUid = currentUser?.uid.orEmpty()
        val senderUid = (data["senderUid"] ?: data["sender_uid"]).orEmpty().trim()
        if (currentUid.isNotBlank() && senderUid == currentUid) {
            return
        }

        val conversationId = (data["conversationId"] ?: data["conversation_id"]).orEmpty().trim().ifBlank {
            if (senderUid.isNotBlank() && currentUid.isNotBlank()) {
                deterministicPairId(senderUid, currentUid)
            } else {
                ""
            }
        }
        if (conversationId.isBlank()) return

        // Suppress duplicate heads-up alert if the user is actively viewing this conversation on screen
        if (AppVisibilityTracker.isUserActivelyViewingConversation(applicationContext, conversationId)) {
            return
        }

        val senderName = (data["senderName"] ?: data["sender_name"] ?: remoteMessage.notification?.title)
            .orEmpty()
            .trim()
            .ifBlank { "Study Peer" }
        val messageText = (data["messageText"]
            ?: data["message_preview"]
            ?: data["body"]
            ?: data["text"]
            ?: remoteMessage.notification?.body)
            .orEmpty()
            .trim()
            .ifBlank { "Sent you a new message" }
        val messageId = (data["messageId"] ?: data["message_id"])?.trim()?.takeIf { it.isNotBlank() }
        val senderPhotoUrl = (data["senderPhotoUrl"] ?: data["sender_photo_url"])?.trim()?.takeIf { it.isNotBlank() }
        val timestampMs = (data["timestampMs"] ?: data["timestamp"])?.toLongOrNull()
            ?: remoteMessage.sentTime.takeIf { it > 0L }
            ?: System.currentTimeMillis()

        val dedupUid = currentUid.ifBlank { "signed_out" }
        val dedupKey = OfflineSyncNotificationStore.buildMessageDedupKey(
            conversationId = conversationId,
            senderUid = senderUid,
            messageText = messageText,
            timestampMs = timestampMs,
            messageId = messageId
        )
        if (OfflineSyncNotificationStore.isMessageAlreadyNotified(applicationContext, dedupUid, dedupKey)) {
            return
        }
        OfflineSyncNotificationStore.markMessageNotified(applicationContext, dedupUid, dedupKey)

        val alert = InAppAlertBanner(
            id = "fcm_msg_${conversationId}_${dedupKey.hashCode()}",
            kind = InAppAlertKind.DIRECT_MESSAGE,
            title = senderName,
            message = messageText,
            conversationId = conversationId,
            senderUid = senderUid.takeIf { it.isNotBlank() },
            senderPhotoUrl = senderPhotoUrl,
            timestampMs = timestampMs
        )

        val wakeLock = acquireShortWakeLock("StudyVerse:FcmMessageWakeLock", 8_000L)
        try {
            runBlocking(Dispatchers.IO) {
                val resolvedPhoto = senderPhotoUrl ?: resolveSenderPhotoUrl(senderUid)
                StudyVerseNotificationContract.dispatchLocalNotificationWithAvatar(
                    context = applicationContext,
                    alert = alert.copy(senderPhotoUrl = resolvedPhoto),
                    showChatPreview = AppVisibilityTracker.notifyWithChatPreview,
                    currentUserUid = currentUid.takeIf { it.isNotBlank() },
                    currentUserName = currentUser?.displayName
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error dispatching FCM direct message notification", e)
            StudyVerseNotificationContract.dispatchLocalNotification(
                context = applicationContext,
                alert = alert,
                showChatPreview = AppVisibilityTracker.notifyWithChatPreview,
                currentUserUid = currentUid.takeIf { it.isNotBlank() },
                currentUserName = currentUser?.displayName
            )
        } finally {
            releaseWakeLockSafely(wakeLock)
        }
    }

    private fun handleMissedCallPush(data: Map<String, String>) {
        val callId = (data["callId"] ?: data["call_id"]).orEmpty().trim()
        if (callId.isBlank()) return
        val currentUid = Firebase.auth.currentUser?.uid.orEmpty()
        val dedupUid = currentUid.ifBlank { "signed_out" }
        if (OfflineSyncNotificationStore.isMissedCallAlreadyNotified(applicationContext, dedupUid, callId)) {
            return
        }
        OfflineSyncNotificationStore.markMissedCallNotified(applicationContext, dedupUid, callId)
        IncomingCallRinger.stopRinging(callId)
        StudyVerseNotificationContract.cancelIncomingCallNotification(applicationContext)

        val callerUid = (data["callerUid"] ?: data["caller_uid"]).orEmpty().trim()
        val callerName = (data["callerName"] ?: data["caller_name"]).orEmpty().trim().ifBlank { "Study Peer" }
        val callerPhotoUrl = (data["callerPhotoUrl"] ?: data["caller_photo_url"])?.trim()?.takeIf { it.isNotBlank() }
        val rawCallType = (data["callType"] ?: data["call_type"]).orEmpty().trim().uppercase()
        val resolvedCallType = if (rawCallType == CallMediaType.VIDEO.name) {
            CallMediaType.VIDEO.name
        } else {
            CallMediaType.AUDIO.name
        }
        val conversationId = (data["conversationId"] ?: data["conversation_id"]).orEmpty().trim()
        val createdAtMs = (data["createdAtMs"] ?: data["timestamp"])?.toLongOrNull() ?: System.currentTimeMillis()
        val callSession = CallSessionDoc(
            id = callId,
            callerUid = callerUid,
            callerName = callerName,
            calleeUid = currentUid,
            conversationId = conversationId,
            callType = resolvedCallType,
            status = CallSessionDoc.STATUS_MISSED,
            createdAt = Timestamp(Date(createdAtMs))
        )

        runBlocking(Dispatchers.IO) {
            val resolvedPhoto = callerPhotoUrl ?: resolveSenderPhotoUrl(callerUid)
            StudyVerseNotificationContract.dispatchMissedCallNotificationWithAvatar(
                context = applicationContext,
                call = callSession,
                callerPhotoUrl = resolvedPhoto
            )
        }
    }

    private suspend fun resolveSenderPhotoUrl(senderUid: String): String? {
        if (senderUid.isBlank() || Firebase.auth.currentUser == null) return null
        return withTimeoutOrNull(1_200L) {
            runCatching {
                val db = FirebaseFirestore.getInstance(
                    applicationContext.getString(R.string.firestore_database_id)
                )
                ensureFirestoreOfflinePersistence(db)
                db.collection("user_directory")
                    .document(senderUid)
                    .get()
                    .await()
                    .getString("photoUrl")
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }
    }

    private fun acquireShortWakeLock(tag: String, timeoutMs: Long): PowerManager.WakeLock? {
        return runCatching {
            val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
            pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, tag).apply {
                setReferenceCounted(false)
                acquire(timeoutMs)
            }
        }.getOrNull()
    }

    private fun releaseWakeLockSafely(wakeLock: PowerManager.WakeLock?) {
        runCatching {
            if (wakeLock != null && wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }

    private companion object {
        const val TAG = "StudyVerseFcmSvc"
        const val TYPE_INCOMING_CALL = "incoming_call"
        const val TYPE_CHAT_MESSAGE = "chat_message"
        const val TYPE_DIRECT_MESSAGE = "direct_message"
        const val TYPE_MISSED_CALL = "missed_call"
    }
}
