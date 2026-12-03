package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.RemoteInput
import com.example.R
import com.example.data.repository.FirestoreFriendsChatRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Handles direct inline "Reply" (RemoteInput) and "Mark as Read" actions from
 * StudyVerse MessagingStyle notifications without requiring the user to open the app.
 */
class NotificationReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val conversationId = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_CONVERSATION_ID)
            .orEmpty()
        if (conversationId.isBlank()) return

        val peerUid = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_PEER_UID).orEmpty()
        val appContext = context.applicationContext

        when (action) {
            StudyVerseNotificationContract.ACTION_REPLY_MESSAGE -> {
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(StudyVerseNotificationContract.KEY_TEXT_REPLY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                if (replyText.isBlank()) return

                val auth = Firebase.auth
                val currentUser = auth.currentUser
                StudyVerseNotificationContract.appendSelfReplyToNotification(
                    context = appContext,
                    conversationId = conversationId,
                    replyText = replyText,
                    currentUserUid = currentUser?.uid,
                    currentUserName = currentUser?.displayName ?: "Me"
                )

                val uid = currentUser?.uid ?: return
                val pendingResult = goAsync()
                receiverScope.launch {
                    try {
                        val db = FirebaseFirestore.getInstance(
                            appContext.getString(R.string.firestore_database_id)
                        )
                        val repo = FirestoreFriendsChatRepository(db, auth)
                        val participants = resolveParticipants(db, conversationId, uid, peerUid)
                        if (participants.size == 2) {
                            repo.sendMessage(
                                conversationId = conversationId,
                                participantUids = participants,
                                text = replyText
                            )
                        }
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed sending inline notification reply for $conversationId", e)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            StudyVerseNotificationContract.ACTION_MARK_READ_MESSAGE -> {
                StudyVerseNotificationContract.clearConversationNotificationHistory(
                    context = appContext,
                    conversationId = conversationId
                )
            }
        }
    }

    private suspend fun resolveParticipants(
        db: FirebaseFirestore,
        conversationId: String,
        myUid: String,
        peerUid: String
    ): List<String> {
        if (peerUid.isNotBlank() && peerUid != myUid) {
            return listOf(myUid, peerUid).sorted()
        }
        val convoSnap = runCatching {
            db.collection("conversations").document(conversationId).get().await()
        }.getOrNull()
        val stored = (convoSnap?.get("participantUids") as? List<*>)
            ?.filterIsInstance<String>()
            .orEmpty()
        return if (stored.size == 2) stored else emptyList()
    }

    private companion object {
        const val TAG = "NotificationReplyRx"
        val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
