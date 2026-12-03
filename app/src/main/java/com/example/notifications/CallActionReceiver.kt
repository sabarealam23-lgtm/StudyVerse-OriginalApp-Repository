package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.calling.FirestoreCallSignaling
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles incoming call notification action buttons (e.g., Decline from heads-up / lock-screen banner)
 * even when MainActivity is closed or in the background.
 */
class CallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val callId = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_INCOMING_CALL_ID)
            .orEmpty()

        when (action) {
            StudyVerseNotificationContract.ACTION_DECLINE_CALL -> {
                IncomingCallRinger.stopRinging(callId.ifBlank { null })
                StudyVerseNotificationContract.cancelIncomingCallNotification(context)

                if (callId.isNotBlank()) {
                    val pendingResult = goAsync()
                    val appContext = context.applicationContext
                    receiverScope.launch {
                        try {
                            FirestoreCallSignaling.fromContext(appContext).declineCall(callId)
                        } catch (e: Exception) {
                            Log.w(TAG, "Failed declining call $callId from notification action", e)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "CallActionReceiver"
        val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
