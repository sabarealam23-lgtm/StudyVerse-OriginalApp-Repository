package com.example

import android.Manifest
import android.app.Activity
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import kotlinx.coroutines.delay
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import android.util.Rational
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calling.CallLifecycleState
import com.example.calling.CallMediaType
import com.example.calling.StudyVerseActiveCallController
import com.example.core.model.ThemePreference
import com.example.di.AppContainer
import com.example.notifications.AppVisibilityTracker
import com.example.notifications.IncomingCallRinger
import com.example.notifications.NotificationAvatarHelper
import com.example.notifications.NotificationDeepLink
import com.example.notifications.StoryDeepLinkBus
import com.example.notifications.StudyVerseNotificationContract
import com.example.notifications.StudyVerseNotificationService
import com.example.ui.StudyVerseApp
import com.example.ui.theme.StudyVerseTheme
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

private const val SCREENSHOT_TAG = "ScreenshotObserver"
private const val PRIVACY_PREFS_NAME = "studyverse_privacy_prefs"
private const val KEY_SCREENSHOT_ALERTS_ENABLED = "screenshot_alerts_enabled"

object StudyVerseScreenshotEventBus {
    private const val DEBOUNCE_WINDOW_MS = 1_800L

    private val _events = MutableSharedFlow<Long>(
        replay = 0,
        extraBufferCapacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    val events: SharedFlow<Long> = _events.asSharedFlow()

    private val lastEmittedElapsedMs = AtomicLong(0L)
    private val suppressMediaStoreUntilElapsedMs = AtomicLong(0L)

    fun emitScreenshotDetected() {
        val now = SystemClock.elapsedRealtime()
        val prev = lastEmittedElapsedMs.get()
        if (now - prev < DEBOUNCE_WINDOW_MS) return
        if (lastEmittedElapsedMs.compareAndSet(prev, now)) {
            _events.tryEmit(System.currentTimeMillis())
        }
    }

    fun suppressMediaStoreDetectionFor(durationMs: Long = 4_500L) {
        val until = SystemClock.elapsedRealtime() + durationMs.coerceAtLeast(1_000L)
        suppressMediaStoreUntilElapsedMs.set(until)
    }

    fun isMediaStoreSuppressed(): Boolean {
        return SystemClock.elapsedRealtime() < suppressMediaStoreUntilElapsedMs.get()
    }

    fun isScreenshotAlertsEnabled(context: Context): Boolean {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PRIVACY_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_SCREENSHOT_ALERTS_ENABLED, true)
        }.getOrDefault(true)
    }

    fun setScreenshotAlertsEnabled(context: Context, enabled: Boolean) {
        runCatching {
            context.applicationContext
                .getSharedPreferences(PRIVACY_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_SCREENSHOT_ALERTS_ENABLED, enabled)
                .apply()
        }
    }
}

object StudyVerseSystemPipState {
    private val _isInPipMode = MutableStateFlow(false)
    val isInPipMode: StateFlow<Boolean> = _isInPipMode.asStateFlow()

    fun setInPipMode(active: Boolean) {
        _isInPipMode.value = active
    }
}

private const val FRIEND_NOTIF_TAG = "FriendActivityNotifs"
private const val APP_SETTINGS_PREFS_NAME = "studyverse_app_settings"
private const val KEY_STORY_NOTE_NOTIFICATIONS = "story_note_notifications_enabled"
private const val POSTED_FRIEND_NOTIF_PREFS_PREFIX = "studyverse_posted_friend_notifs_"
private const val KEY_POSTED_NOTIF_IDS = "posted_notif_ids"

data class FriendActivityNotification(
    val id: String,
    val recipientId: String,
    val senderId: String,
    val senderName: String,
    val senderPhoto: String?,
    val type: String,
    val previewText: String,
    val createdAtMs: Long,
    val isRead: Boolean,
    val statusId: String? = null
)

object StudyVerseFriendNotificationBus {
    private val _notifications = MutableStateFlow<List<FriendActivityNotification>>(emptyList())
    val notifications: StateFlow<List<FriendActivityNotification>> = _notifications.asStateFlow()

    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount.asStateFlow()

    private val _notificationsEnabled = MutableStateFlow(true)
    val notificationsEnabled: StateFlow<Boolean> = _notificationsEnabled.asStateFlow()

    fun setNotificationsEnabled(enabled: Boolean) {
        _notificationsEnabled.value = enabled
        if (!enabled) {
            _notifications.value = emptyList()
            _unreadCount.value = 0
        }
    }

    fun updateNotifications(items: List<FriendActivityNotification>) {
        val sorted = items.sortedByDescending { it.createdAtMs }
        _notifications.value = sorted
        _unreadCount.value = sorted.count { !it.isRead }
    }

    fun markNotificationRead(context: Context, notificationId: String) {
        if (notificationId.isBlank()) return
        val updated = _notifications.value.filterNot { it.id == notificationId }
        _notifications.value = updated
        _unreadCount.value = updated.count { !it.isRead }
        runCatching {
            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            db.collection("notifications")
                .document(notificationId)
                .update("isRead", true)
        }
    }

    fun markAllRead(context: Context) {
        val ids = _notifications.value.map { it.id }.filter { it.isNotBlank() }
        _notifications.value = emptyList()
        _unreadCount.value = 0
        if (ids.isEmpty()) return
        runCatching {
            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            val batch = db.batch()
            ids.forEach { id ->
                batch.update(db.collection("notifications").document(id), "isRead", true)
            }
            batch.commit()
        }
    }
}

private const val APP_CHECK_TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val APP_CHECK_META_PREFS = "studyverse_appcheck_meta"
private const val KEY_HAS_VERIFIED_DEBUG_TOKEN = "has_verified_harness_debug_token"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

private fun installRecaptchaAppCheckIfAvailable(context: Context): Boolean {
    val resId = context.resources.getIdentifier(
        RECAPTCHA_SITE_KEY_RES,
        "string",
        context.packageName
    )
    if (resId == 0) {
        Log.w(APP_CHECK_TAG, "recaptcha_site_key string resource not found in package.")
        return false
    }
    val siteKey = context.getString(resId)
    if (siteKey.isBlank()) {
        Log.w(APP_CHECK_TAG, "recaptcha_site_key resource string is blank.")
        return false
    }
    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
    )
    Log.d(APP_CHECK_TAG, "RecaptchaAppCheckProviderFactory installed.")
    return true
}

private fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val persistenceKey = FirebaseApp.getInstance().persistenceKey
            val debugStorePrefs = context.getSharedPreferences(
                "$DEBUG_STORE_PREFIX$persistenceKey",
                Context.MODE_PRIVATE
            )
            val metaPrefs = context.getSharedPreferences(
                APP_CHECK_META_PREFS,
                Context.MODE_PRIVATE
            )
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)

            if (!debugToken.isNullOrEmpty()) {
                // CRITICAL: synchronous commit() so DebugAppCheckProviderFactory reads the registered token immediately
                debugStorePrefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                metaPrefs.edit()
                    .putBoolean(KEY_HAS_VERIFIED_DEBUG_TOKEN, true)
                    .commit()
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(APP_CHECK_TAG, "App Check debug secret configured and DebugAppCheckProviderFactory installed.")
            } else if (
                metaPrefs.getBoolean(KEY_HAS_VERIFIED_DEBUG_TOKEN, false) &&
                !debugStorePrefs.getString(DEBUG_SECRET_KEY, null).isNullOrEmpty()
            ) {
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                Log.d(APP_CHECK_TAG, "Restored verified App Check debug token for DebugAppCheckProviderFactory.")
            } else {
                // Sideloaded / secondary phone running a debug APK without a registered harness debug token:
                // Never install DebugAppCheckProviderFactory here (it would mint an unregistered random UUID
                // causing 'Firebase App Check token is invalid'). Clear any stale auto-generated secret and
                // prefer reCAPTCHA Enterprise attestation when available.
                if (debugStorePrefs.contains(DEBUG_SECRET_KEY)) {
                    debugStorePrefs.edit().remove(DEBUG_SECRET_KEY).commit()
                }
                Log.w(
                    APP_CHECK_TAG,
                    "No verified debug token on sideloaded debug APK; skipping DebugAppCheckProviderFactory."
                )
                installRecaptchaAppCheckIfAvailable(context)
            }
        } else {
            installRecaptchaAppCheckIfAvailable(context)
        }
    } catch (e: Exception) {
        Log.e(APP_CHECK_TAG, "Failed to initialize Firebase App Check", e)
    }
}

class MainActivity : FragmentActivity() {

    private val appContainer by lazy { AppContainer(applicationContext) }
    private val deepLinkFlow = MutableStateFlow<NotificationDeepLink?>(null)
    private val canUseFullScreenIntentFlow = MutableStateFlow(true)
    private val screenshotObserverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var screenCaptureCallbackObj: Any? = null
    private var legacyScreenshotContentObserver: ContentObserver? = null
    private val lastObservedScreenshotMediaId = AtomicLong(-1L)
    private val lastLegacyObserverCheckElapsedMs = AtomicLong(0L)
    private val friendNotificationsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var friendNotificationsListener: ListenerRegistration? = null
    private var listeningForFriendNotificationsUid: String? = null
    private var hasReceivedInitialFriendNotifSnapshot: Boolean = false
    private val postedFriendNotifIds = mutableSetOf<String>()
    private var settingsPrefsListener: SharedPreferences.OnSharedPreferenceChangeListener? = null
    private var friendNotifAuthListener: FirebaseAuth.AuthStateListener? = null

    private val postNotificationsPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        Log.d(APP_CHECK_TAG, "POST_NOTIFICATIONS granted=$granted")
        canUseFullScreenIntentFlow.value = StudyVerseNotificationContract.canUseFullScreenIntent(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
        configureAppCheck(this, intent)
        AppVisibilityTracker.bindAppContext(applicationContext)
        AppVisibilityTracker.setActivityResumed(false)
        StudyVerseSystemPipState.setInPipMode(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode
        )
        addOnPictureInPictureModeChangedListener { info ->
            StudyVerseSystemPipState.setInPipMode(info.isInPictureInPictureMode)
        }
        enableEdgeToEdge()
        StudyVerseNotificationContract.ensureNotificationChannels(this)
        canUseFullScreenIntentFlow.value = StudyVerseNotificationContract.canUseFullScreenIntent(this)
        requestNotificationPermissionIfNeeded()
        startNotificationListenerService()
        startFriendNotificationsObserver()
        handleIncomingDeepLinkIntent(intent)

        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.factory(
                    preferences = appContainer.preferences,
                    studyCatalogRepository = appContainer.studyCatalogRepository,
                    authRepository = appContainer.authRepository,
                    userProfileRepository = appContainer.userProfileRepository
                )
            )
            val themePreference by mainViewModel.themePreference.collectAsStateWithLifecycle()
            val pendingDeepLink by deepLinkFlow.collectAsStateWithLifecycle()
            val canUseFullScreenIntent by canUseFullScreenIntentFlow.collectAsStateWithLifecycle()
            var dismissedFullScreenPrompt by rememberSaveable { mutableStateOf(false) }
            val systemDark = isSystemInDarkTheme()
            val useDarkBars = when (themePreference) {
                ThemePreference.DARK -> true
                ThemePreference.LIGHT -> false
                ThemePreference.SYSTEM -> systemDark
            }

            LaunchedEffect(Unit) {
                mainViewModel.attemptStartupAutoSignIn(this@MainActivity)
            }

            LaunchedEffect(useDarkBars) {
                enableEdgeToEdge(
                    statusBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (useDarkBars) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    }
                )
            }

            StudyVerseTheme(themePreference = themePreference) {
                StudyVerseApp(
                    appContainer = appContainer,
                    mainViewModel = mainViewModel,
                    themePreference = themePreference,
                    pendingDeepLink = pendingDeepLink,
                    onConsumeDeepLink = { deepLinkFlow.value = null }
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                    !canUseFullScreenIntent &&
                    !dismissedFullScreenPrompt
                ) {
                    AlertDialog(
                        onDismissRequest = { dismissedFullScreenPrompt = true },
                        title = { Text("Enable Incoming Call Pop-ups") },
                        text = {
                            Text(
                                "Allow StudyVerse to display full-screen call alerts so incoming calls pop up reliably even when your phone is locked or on another screen."
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    runCatching {
                                        startActivity(
                                            StudyVerseNotificationContract.createFullScreenIntentSettingsIntent(
                                                this@MainActivity
                                            )
                                        )
                                    }
                                    dismissedFullScreenPrompt = true
                                },
                                modifier = Modifier.testTag("full_screen_intent_settings_button")
                            ) {
                                Text("Open Settings")
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { dismissedFullScreenPrompt = true },
                                modifier = Modifier.testTag("full_screen_intent_later_button")
                            ) {
                                Text("Later")
                            }
                        }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        startNotificationListenerService()
        refreshFriendNotificationsListener()
        registerScreenshotObserver()
    }

    private var presenceHeartbeatJob: kotlinx.coroutines.Job? = null

    private fun startPresenceHeartbeat() {
        presenceHeartbeatJob?.cancel()
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
        presenceHeartbeatJob = friendNotificationsScope.launch {
            while (true) {
                runCatching {
                    appContainer.userProfileRepository.updatePresence(uid, true)
                }
                delay(25_000L)
            }
        }
    }

    private fun stopPresenceHeartbeat(goingOffline: Boolean = true) {
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
        if (goingOffline) {
            val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
            friendNotificationsScope.launch {
                runCatching {
                    appContainer.userProfileRepository.updatePresence(uid, false)
                }
            }
        }
    }

    override fun onStop() {
        AppVisibilityTracker.setActivityResumed(false)
        stopPresenceHeartbeat(goingOffline = true)
        unregisterScreenshotObserver()
        super.onStop()
    }

    override fun onDestroy() {
        AppVisibilityTracker.setActivityResumed(false)
        StudyVerseSystemPipState.setInPipMode(false)
        stopPresenceHeartbeat(goingOffline = true)
        stopFriendNotificationsObserver()
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        AppVisibilityTracker.setActivityResumed(true)
        startPresenceHeartbeat()
        StudyVerseSystemPipState.setInPipMode(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode
        )
        canUseFullScreenIntentFlow.value = StudyVerseNotificationContract.canUseFullScreenIntent(this)
        refreshFriendNotificationsListener()
        acknowledgeForegroundDeliverySync()
    }

    override fun onPause() {
        AppVisibilityTracker.setActivityResumed(false)
        stopPresenceHeartbeat(goingOffline = true)
        super.onPause()
    }

    private fun acknowledgeForegroundDeliverySync() {
        val uid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() ?: return
        if (!AppVisibilityTracker.isDeviceInteractive(this) || !AppVisibilityTracker.isNetworkConnected(this)) {
            return
        }
        friendNotificationsScope.launch {
            runCatching { appContainer.userProfileRepository.acknowledgeDeliverySync(uid) }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        enterVideoCallPictureInPictureIfActive()
    }

    private fun enterVideoCallPictureInPictureIfActive() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        if (isFinishing || isDestroyed || isChangingConfigurations || isInPictureInPictureMode) return
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return

        val activeCall = StudyVerseActiveCallController.activeCallState.value
        val isVideoCallActive = activeCall.callType == CallMediaType.VIDEO &&
            (activeCall.lifecycleState == CallLifecycleState.CONNECTED ||
                activeCall.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
                activeCall.lifecycleState == CallLifecycleState.OUTGOING_RINGING ||
                activeCall.lifecycleState == CallLifecycleState.INCOMING_RINGING)
        if (!isVideoCallActive) return

        if (activeCall.isMinimizedToPip) {
            StudyVerseActiveCallController.expandFromPip()
        }

        runCatching {
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(9, 16))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setSeamlessResizeEnabled(true)
            }
            enterPictureInPictureMode(builder.build())
        }.onFailure { err ->
            Log.w(APP_CHECK_TAG, "Unable to enter Picture-in-Picture mode for video call", err)
        }
    }

    private fun registerScreenshotObserver() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (screenCaptureCallbackObj != null) return
            val callback = Activity.ScreenCaptureCallback {
                StudyVerseScreenshotEventBus.emitScreenshotDetected()
            }
            runCatching {
                registerScreenCaptureCallback(mainExecutor, callback)
                screenCaptureCallbackObj = callback
            }.onFailure { err ->
                Log.w(SCREENSHOT_TAG, "Failed to register ScreenCaptureCallback", err)
            }
        } else {
            if (legacyScreenshotContentObserver != null) return
            val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean, uri: Uri?) {
                    super.onChange(selfChange, uri)
                    if (StudyVerseScreenshotEventBus.isMediaStoreSuppressed()) return
                    val nowElapsed = SystemClock.elapsedRealtime()
                    val prevElapsed = lastLegacyObserverCheckElapsedMs.get()
                    if (nowElapsed - prevElapsed < 900L) return
                    if (!lastLegacyObserverCheckElapsedMs.compareAndSet(prevElapsed, nowElapsed)) return
                    screenshotObserverScope.launch {
                        inspectLatestMediaStoreForScreenshot(uri)
                    }
                }
            }
            runCatching {
                contentResolver.registerContentObserver(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    true,
                    observer
                )
                legacyScreenshotContentObserver = observer
            }.onFailure { err ->
                Log.w(SCREENSHOT_TAG, "Failed to register MediaStore screenshot observer", err)
            }
        }
    }

    private fun unregisterScreenshotObserver() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val cb = screenCaptureCallbackObj as? Activity.ScreenCaptureCallback
            if (cb != null) {
                runCatching { unregisterScreenCaptureCallback(cb) }
                screenCaptureCallbackObj = null
            }
        } else {
            val observer = legacyScreenshotContentObserver
            if (observer != null) {
                runCatching { contentResolver.unregisterContentObserver(observer) }
                legacyScreenshotContentObserver = null
            }
        }
    }

    private fun inspectLatestMediaStoreForScreenshot(changedUri: Uri?) {
        if (StudyVerseScreenshotEventBus.isMediaStoreSuppressed()) return
        val targetUri = if (changedUri != null &&
            changedUri.toString().startsWith(MediaStore.Images.Media.EXTERNAL_CONTENT_URI.toString())
        ) {
            changedUri
        } else {
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Images.Media._ID)
            add(MediaStore.Images.Media.DISPLAY_NAME)
            add(MediaStore.Images.Media.DATE_ADDED)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Images.Media.RELATIVE_PATH)
            } else {
                @Suppress("DEPRECATION")
                add(MediaStore.Images.Media.DATA)
            }
        }.toTypedArray()

        runCatching {
            contentResolver.query(
                targetUri,
                projection,
                null,
                null,
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return
                val idIdx = cursor.getColumnIndex(MediaStore.Images.Media._ID)
                val nameIdx = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val dateIdx = cursor.getColumnIndex(MediaStore.Images.Media.DATE_ADDED)
                val pathIdx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else {
                    @Suppress("DEPRECATION")
                    cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                }

                val mediaId = if (idIdx >= 0) cursor.getLong(idIdx) else -1L
                val displayName = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                val pathValue = if (pathIdx >= 0) cursor.getString(pathIdx).orEmpty() else ""
                val dateAddedSec = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                val nowSec = System.currentTimeMillis() / 1000L

                val isRecent = dateAddedSec > 0L && kotlin.math.abs(nowSec - dateAddedSec) <= 12L
                val combined = "$displayName $pathValue".lowercase(Locale.ROOT)
                val isScreenshotPath = combined.contains("screenshot") ||
                    combined.contains("screen_shot") ||
                    combined.contains("screencap")

                if (isRecent && isScreenshotPath) {
                    val prevId = lastObservedScreenshotMediaId.get()
                    if (mediaId <= 0L || mediaId != prevId) {
                        if (mediaId > 0L) lastObservedScreenshotMediaId.set(mediaId)
                        StudyVerseScreenshotEventBus.emitScreenshotDetected()
                    }
                }
            }
        }.onFailure { err ->
            Log.d(SCREENSHOT_TAG, "Skipping legacy screenshot query (no media access): ${err.message}")
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingDeepLinkIntent(intent)
    }

    private fun startNotificationListenerService() {
        StudyVerseNotificationService.startIfSignedIn(this)
    }

    private fun isStoryAndNoteNotificationsEnabled(): Boolean {
        return runCatching {
            applicationContext
                .getSharedPreferences(APP_SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_STORY_NOTE_NOTIFICATIONS, true)
        }.getOrDefault(true)
    }

    private fun loadPersistedPostedFriendNotifIds(uid: String): Set<String> {
        if (uid.isBlank()) return emptySet()
        return runCatching {
            applicationContext
                .getSharedPreferences("$POSTED_FRIEND_NOTIF_PREFS_PREFIX$uid", Context.MODE_PRIVATE)
                .getStringSet(KEY_POSTED_NOTIF_IDS, emptySet())
                ?.toSet()
                .orEmpty()
        }.getOrDefault(emptySet())
    }

    private fun persistPostedFriendNotifId(uid: String, notifId: String) {
        if (uid.isBlank() || notifId.isBlank()) return
        runCatching {
            val prefs = applicationContext.getSharedPreferences(
                "$POSTED_FRIEND_NOTIF_PREFS_PREFIX$uid",
                Context.MODE_PRIVATE
            )
            val updated = (prefs.getStringSet(KEY_POSTED_NOTIF_IDS, emptySet()).orEmpty() + notifId)
                .toList()
                .takeLast(200)
                .toSet()
            prefs.edit().putStringSet(KEY_POSTED_NOTIF_IDS, updated).apply()
        }
    }

    private fun startFriendNotificationsObserver() {
        val prefs = applicationContext.getSharedPreferences(APP_SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
        if (settingsPrefsListener == null) {
            val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == null || key == KEY_STORY_NOTE_NOTIFICATIONS) {
                    refreshFriendNotificationsListener()
                }
            }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            settingsPrefsListener = listener
        }
        val auth = runCatching { FirebaseAuth.getInstance() }.getOrNull()
        if (auth != null && friendNotifAuthListener == null) {
            val authListener = FirebaseAuth.AuthStateListener {
                refreshFriendNotificationsListener()
            }
            auth.addAuthStateListener(authListener)
            friendNotifAuthListener = authListener
        }
        refreshFriendNotificationsListener()
    }

    private fun stopFriendNotificationsObserver() {
        friendNotificationsListener?.remove()
        friendNotificationsListener = null
        listeningForFriendNotificationsUid = null
        hasReceivedInitialFriendNotifSnapshot = false
        settingsPrefsListener?.let { listener ->
            runCatching {
                applicationContext
                    .getSharedPreferences(APP_SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
                    .unregisterOnSharedPreferenceChangeListener(listener)
            }
            settingsPrefsListener = null
        }
        friendNotifAuthListener?.let { authListener ->
            runCatching { FirebaseAuth.getInstance().removeAuthStateListener(authListener) }
            friendNotifAuthListener = null
        }
    }

    private fun refreshFriendNotificationsListener() {
        val enabled = isStoryAndNoteNotificationsEnabled()
        StudyVerseFriendNotificationBus.setNotificationsEnabled(enabled)

        val currentUid = runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull()
        if (!enabled || currentUid.isNullOrBlank()) {
            friendNotificationsListener?.remove()
            friendNotificationsListener = null
            listeningForFriendNotificationsUid = null
            hasReceivedInitialFriendNotifSnapshot = false
            if (currentUid.isNullOrBlank()) {
                StudyVerseFriendNotificationBus.updateNotifications(emptyList())
            }
            return
        }

        if (friendNotificationsListener != null && listeningForFriendNotificationsUid == currentUid) {
            return
        }

        friendNotificationsListener?.remove()
        friendNotificationsListener = null
        listeningForFriendNotificationsUid = currentUid
        hasReceivedInitialFriendNotifSnapshot = false
        postedFriendNotifIds.clear()
        postedFriendNotifIds.addAll(loadPersistedPostedFriendNotifIds(currentUid))

        runCatching {
            val db = FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
            friendNotificationsListener = db.collection("notifications")
                .whereEqualTo("recipientId", currentUid)
                .whereEqualTo("isRead", false)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        Log.w(FRIEND_NOTIF_TAG, "Friend notifications listener error", error)
                        return@addSnapshotListener
                    }
                    if (snapshot == null) return@addSnapshotListener

                    if (!isStoryAndNoteNotificationsEnabled()) {
                        StudyVerseFriendNotificationBus.setNotificationsEnabled(false)
                        return@addSnapshotListener
                    }

                    val activeItems = snapshot.documents.mapNotNull { doc ->
                        val type = doc.getString("type").orEmpty()
                        if (type != "story" && type != "note" && type != "story_like") return@mapNotNull null
                        val senderId = doc.getString("senderId").orEmpty()
                        if (senderId.isBlank() || senderId == currentUid) return@mapNotNull null
                        FriendActivityNotification(
                            id = doc.id,
                            recipientId = doc.getString("recipientId").orEmpty(),
                            senderId = senderId,
                            senderName = doc.getString("senderName").orEmpty().ifBlank { "Friend" },
                            senderPhoto = doc.getString("senderPhoto")?.takeIf { it.isNotBlank() },
                            type = type,
                            previewText = doc.getString("previewText").orEmpty(),
                            createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time
                                ?: System.currentTimeMillis(),
                            isRead = doc.getBoolean("isRead") ?: false,
                            statusId = doc.getString("statusId")?.takeIf { it.isNotBlank() }
                        )
                    }
                    StudyVerseFriendNotificationBus.updateNotifications(activeItems)

                    val nowMs = System.currentTimeMillis()
                    val isInitial = !hasReceivedInitialFriendNotifSnapshot
                    snapshot.documentChanges.forEach { change ->
                        if (change.type != DocumentChange.Type.ADDED) return@forEach
                        val doc = change.document
                        val type = doc.getString("type").orEmpty()
                        if (type != "story" && type != "note" && type != "story_like") return@forEach
                        val senderId = doc.getString("senderId").orEmpty()
                        if (senderId.isBlank() || senderId == currentUid) return@forEach
                        val docId = doc.id
                        if (docId in postedFriendNotifIds) return@forEach

                        val createdAtMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: nowMs
                        val shouldPostSystemNotif = if (isInitial) {
                            (nowMs - createdAtMs) in 0L..90_000L
                        } else {
                            true
                        }

                        if (shouldPostSystemNotif) {
                            val senderName = doc.getString("senderName").orEmpty().ifBlank { "Friend" }
                            val senderPhoto = doc.getString("senderPhoto")?.takeIf { it.isNotBlank() }
                            val previewText = doc.getString("previewText").orEmpty()
                            val storyStatusId = doc.getString("statusId")?.takeIf { it.isNotBlank() }
                            postedFriendNotifIds.add(docId)
                            persistPostedFriendNotifId(currentUid, docId)
                            postFriendStoryOrNoteSystemNotification(
                                notificationId = docId,
                                senderId = senderId,
                                senderName = senderName,
                                senderPhoto = senderPhoto,
                                type = type,
                                previewText = previewText,
                                statusId = storyStatusId
                            )
                        } else {
                            postedFriendNotifIds.add(docId)
                            persistPostedFriendNotifId(currentUid, docId)
                        }
                    }
                    hasReceivedInitialFriendNotifSnapshot = true
                }
        }.onFailure { err ->
            Log.w(FRIEND_NOTIF_TAG, "Failed attaching friend notifications listener", err)
        }
    }

    private fun postFriendStoryOrNoteSystemNotification(
        notificationId: String,
        senderId: String,
        senderName: String,
        senderPhoto: String?,
        type: String,
        previewText: String,
        statusId: String? = null
    ) {
        if (!isStoryAndNoteNotificationsEnabled()) return
        StudyVerseNotificationContract.ensureNotificationChannels(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermissionIfNeeded()
            return
        }

        val title = when (type) {
            "story" -> "New Story from $senderName"
            "story_like" -> "$senderName liked your story"
            else -> "$senderName shared a new Note"
        }
        val body = previewText.trim().ifBlank {
            when (type) {
                "story" -> "Tap to watch their latest story"
                "story_like" -> "Tap to see who viewed and liked your story"
                else -> "Tap to view their new note"
            }
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            if (type == "story_like") {
                putExtra(StudyVerseNotificationContract.EXTRA_OPEN_STORY_VIEWERS_STATUS_ID, statusId.orEmpty())
                putExtra(
                    StudyVerseNotificationContract.EXTRA_OPEN_STORY_AUTHOR_UID,
                    FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                )
            }
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            notificationId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        friendNotificationsScope.launch {
            if (!isStoryAndNoteNotificationsEnabled()) return@launch
            val avatarBitmap = NotificationAvatarHelper.resolveSenderAvatar(
                senderUid = senderId,
                senderName = senderName,
                photoUrl = senderPhoto
            )
            val notification = NotificationCompat.Builder(
                this@MainActivity,
                StudyVerseNotificationContract.CHANNEL_MESSAGES
            )
                .setSmallIcon(R.drawable.ic_stat_studyverse)
                .setLargeIcon(avatarBitmap)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            runCatching {
                NotificationManagerCompat.from(this@MainActivity)
                    .notify(notificationId.hashCode(), notification)
            }.onFailure { err ->
                Log.w(FRIEND_NOTIF_TAG, "Unable to post system notification", err)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                postNotificationsPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun handleIncomingDeepLinkIntent(intent: Intent?) {
        if (intent == null) return
        val convoId = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_CONVERSATION_ID)
            ?.takeIf { it.isNotBlank() }
        val callId = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_INCOMING_CALL_ID)
            ?.takeIf { it.isNotBlank() }
        val autoAccept = intent.getBooleanExtra(StudyVerseNotificationContract.EXTRA_AUTO_ACCEPT_CALL, false)
        val callBackPeerUid = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_CALL_BACK_PEER_UID)
            ?.takeIf { it.isNotBlank() }
        val callBackMediaType = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_CALL_BACK_MEDIA_TYPE)
            ?.takeIf { it.isNotBlank() }
        val storyStatusId = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_OPEN_STORY_VIEWERS_STATUS_ID)
            ?.takeIf { it.isNotBlank() }
        val storyAuthorUid = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_OPEN_STORY_AUTHOR_UID)
            ?.takeIf { it.isNotBlank() }
        val missedCallNotifId = intent.getIntExtra(
            StudyVerseNotificationContract.EXTRA_MISSED_CALL_NOTIFICATION_ID,
            0
        )
        if (missedCallNotifId != 0) {
            runCatching { NotificationManagerCompat.from(this).cancel(missedCallNotifId) }
        }
        if (autoAccept && !callId.isNullOrBlank()) {
            IncomingCallRinger.stopRinging(callId)
            StudyVerseNotificationContract.cancelIncomingCallNotification(this)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                if (km?.isKeyguardLocked == true) {
                    runCatching { km.requestDismissKeyguard(this, null) }
                }
            }
        }
        if (storyStatusId != null || storyAuthorUid != null) {
            StoryDeepLinkBus.requestOpenStory(
                statusId = storyStatusId.orEmpty(),
                authorUid = storyAuthorUid.orEmpty(),
                openViewersSheet = true
            )
        }
        if (convoId != null || callId != null || callBackMediaType != null ||
            storyStatusId != null || storyAuthorUid != null
        ) {
            deepLinkFlow.value = NotificationDeepLink(
                conversationId = convoId,
                incomingCallId = callId,
                autoAcceptCall = autoAccept,
                callBackPeerUid = callBackPeerUid,
                callBackMediaType = callBackMediaType,
                openStoryStatusId = storyStatusId,
                openStoryAuthorUid = storyAuthorUid,
                openStoryViewersSheet = storyStatusId != null || storyAuthorUid != null
            )
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_CONVERSATION_ID)
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_INCOMING_CALL_ID)
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_AUTO_ACCEPT_CALL)
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_CALL_BACK_PEER_UID)
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_CALL_BACK_MEDIA_TYPE)
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_MISSED_CALL_NOTIFICATION_ID)
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_OPEN_STORY_VIEWERS_STATUS_ID)
            intent.removeExtra(StudyVerseNotificationContract.EXTRA_OPEN_STORY_AUTHOR_UID)
        }
    }
}
