package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

/**
 * Restarts StudyVerse's background call & message listener service after device boot or app update
 * when a signed-in session exists, enabling immediate offline-to-online sync.
 */
class StudyVerseBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            if (Firebase.auth.currentUser != null) {
                StudyVerseNotificationService.startIfSignedIn(context.applicationContext)
            }
        }
    }
}
