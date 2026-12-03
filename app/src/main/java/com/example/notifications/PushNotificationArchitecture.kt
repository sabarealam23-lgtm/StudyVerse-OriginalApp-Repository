package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.Log
import android.util.LruCache
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import com.example.MainActivity
import com.example.R
import com.example.calling.CallMediaType
import com.example.calling.CallSessionDoc
import com.example.core.model.ConversationDoc
import com.example.core.model.FriendRequestDoc
import com.example.core.model.UserNoteDoc
import com.example.core.model.deterministicPairId
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

data class NotificationChannelSpec(
    val id: String,
    val name: String,
    val description: String,
    val importance: Int
)

enum class InAppAlertKind {
    DIRECT_MESSAGE,
    FRIEND_REQUEST,
    FRIEND_NOTE,
    STORY_LIKE
}

data class InAppAlertBanner(
    val id: String,
    val kind: InAppAlertKind,
    val title: String,
    val message: String,
    val conversationId: String? = null,
    val senderUid: String? = null,
    val senderPhotoUrl: String? = null,
    val timestampMs: Long = System.currentTimeMillis(),
    val storyStatusId: String? = null,
    val storyAuthorUid: String? = null
)

data class NotificationDeepLink(
    val eventId: Long = System.nanoTime(),
    val conversationId: String? = null,
    val incomingCallId: String? = null,
    val autoAcceptCall: Boolean = false,
    val callBackPeerUid: String? = null,
    val callBackMediaType: String? = null,
    val openFriendsInbox: Boolean = false,
    val noteAuthorUid: String? = null,
    val openStoryStatusId: String? = null,
    val openStoryAuthorUid: String? = null,
    val openStoryViewersSheet: Boolean = false
)

data class StoryViewerDeepLinkTarget(
    val eventId: Long = System.nanoTime(),
    val statusId: String,
    val authorUid: String,
    val openViewersSheet: Boolean = true
)

object StoryDeepLinkBus {
    private val _pendingTarget = MutableStateFlow<StoryViewerDeepLinkTarget?>(null)
    val pendingTarget: StateFlow<StoryViewerDeepLinkTarget?> = _pendingTarget.asStateFlow()

    fun requestOpenStory(
        statusId: String,
        authorUid: String,
        openViewersSheet: Boolean = true
    ) {
        val cleanStatusId = statusId.trim()
        val cleanAuthorUid = authorUid.trim()
        if (cleanStatusId.isBlank() && cleanAuthorUid.isBlank()) return
        _pendingTarget.value = StoryViewerDeepLinkTarget(
            statusId = cleanStatusId,
            authorUid = cleanAuthorUid,
            openViewersSheet = openViewersSheet
        )
    }

    fun consumeTarget(eventId: Long) {
        val current = _pendingTarget.value ?: return
        if (current.eventId == eventId) {
            _pendingTarget.value = null
        }
    }
}

object AppVisibilityTracker {
    private const val SETTINGS_PREFS_NAME = "studyverse_app_settings"
    private const val KEY_READ_RECEIPTS = "read_receipts_enabled"

    @Volatile
    private var appContext: Context? = null

    private val _activeConversationIdFlow = MutableStateFlow<String?>(null)
    val activeConversationIdFlow: StateFlow<String?> = _activeConversationIdFlow.asStateFlow()

    private val _isActivityResumedFlow = MutableStateFlow(false)
    val isActivityResumedFlow: StateFlow<Boolean> = _isActivityResumedFlow.asStateFlow()

    private val _isAppLockActiveFlow = MutableStateFlow(false)
    val isAppLockActiveFlow: StateFlow<Boolean> = _isAppLockActiveFlow.asStateFlow()

    private val _visibilityRefreshTickFlow = MutableStateFlow(0L)
    val visibilityRefreshTickFlow: StateFlow<Long> = _visibilityRefreshTickFlow.asStateFlow()

    @Volatile
    var activeConversationId: String? = null
        set(value) {
            field = value
            _activeConversationIdFlow.value = value
        }

    @Volatile
    var isAppLockActive: Boolean = false
        set(value) {
            field = value
            _isAppLockActiveFlow.value = value
        }

    @Volatile
    var notifyWithChatPreview: Boolean = true

    val handledCallIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    fun bindAppContext(context: Context) {
        appContext = context.applicationContext
    }

    fun setActivityResumed(resumed: Boolean) {
        _isActivityResumedFlow.value = resumed
        notifyVisibilityChanged()
    }

    fun notifyVisibilityChanged() {
        _visibilityRefreshTickFlow.value = System.nanoTime()
    }

    fun markCallHandledLocally(callId: String?) {
        if (!callId.isNullOrBlank()) {
            handledCallIds.add(callId)
        }
    }

    fun isAppInForeground(): Boolean {
        return runCatching {
            ProcessLifecycleOwner.get().lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        }.getOrDefault(false)
    }

    fun isDeviceInteractive(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return pm.isInteractive
    }

    fun isScreenLocked(context: Context): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager ?: return false
        return km.isKeyguardLocked
    }

    @SuppressLint("MissingPermission")
    fun isNetworkConnected(context: Context): Boolean {
        val hasAccessNetworkState = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_NETWORK_STATE
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasAccessNetworkState) return true
        return runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    fun isReadReceiptsEnabled(context: Context): Boolean {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_READ_RECEIPTS, true)
        }.getOrDefault(true)
    }

    fun isUserActivelyViewingConversation(context: Context, conversationId: String?): Boolean {
        return isAppInForeground() &&
            !isAppLockActive &&
            isDeviceInteractive(context) &&
            !isScreenLocked(context) &&
            !conversationId.isNullOrBlank() &&
            activeConversationId == conversationId
    }

    fun canMarkConversationMessagesAsOpened(conversationId: String?): Boolean {
        if (!_isActivityResumedFlow.value || isAppLockActive) return false
        if (conversationId.isNullOrBlank() || activeConversationId != conversationId) return false
        val ctx = appContext ?: return false
        return isDeviceInteractive(ctx) &&
            !isScreenLocked(ctx) &&
            isReadReceiptsEnabled(ctx)
    }
}

/**
 * Resolves and caches circular sender avatars from profile URLs with a fast timeout
 * fallback to deterministic colorful circular initial avatars.
 */
object NotificationAvatarHelper {
    private const val AVATAR_SIZE_PX = 128
    private const val DOWNLOAD_TIMEOUT_MS = 1_500L

    private val avatarPalette = intArrayOf(
        0xFF4F46E5.toInt(),
        0xFF0FADFF.toInt(),
        0xFF10B981.toInt(),
        0xFFF23C57.toInt(),
        0xFFF97316.toInt(),
        0xFF7C3AED.toInt(),
        0xFF0D9488.toInt(),
        0xFFDB2777.toInt()
    )

    private val bitmapCache = LruCache<String, Bitmap>(24)

    suspend fun resolveSenderAvatar(
        senderUid: String?,
        senderName: String,
        photoUrl: String?
    ): Bitmap {
        val cleanUrl = photoUrl?.trim()?.takeIf { it.startsWith("https://") }
        if (cleanUrl != null) {
            bitmapCache.get(cleanUrl)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
            val downloaded = withContext(Dispatchers.IO) {
                withTimeoutOrNull(DOWNLOAD_TIMEOUT_MS) {
                    downloadAndCircleCrop(cleanUrl)
                }
            }
            if (downloaded != null && !downloaded.isRecycled) {
                bitmapCache.put(cleanUrl, downloaded)
                return downloaded
            }
        }
        return createCircularInitialAvatar(
            name = senderName,
            seedKey = senderUid?.takeIf { it.isNotBlank() } ?: senderName
        )
    }

    fun createCircularInitialAvatar(
        name: String,
        seedKey: String = name,
        sizePx: Int = AVATAR_SIZE_PX
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radius = sizePx / 2f

        val bgColor = avatarPalette[abs(seedKey.hashCode()) % avatarPalette.size]
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(radius, radius, radius, bgPaint)

        val initials = extractInitials(name)
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = if (initials.length == 1) sizePx * 0.44f else sizePx * 0.37f
        }
        val textY = radius - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(initials, radius, textY, textPaint)
        return bitmap
    }

    fun toCircularBitmap(source: Bitmap, sizePx: Int = AVATAR_SIZE_PX): Bitmap {
        val cropSize = min(source.width, source.height).coerceAtLeast(1)
        val xOffset = ((source.width - cropSize) / 2).coerceAtLeast(0)
        val yOffset = ((source.height - cropSize) / 2).coerceAtLeast(0)
        val square = Bitmap.createBitmap(source, xOffset, yOffset, cropSize, cropSize)
        val scaled = if (square.width != sizePx || square.height != sizePx) {
            Bitmap.createScaledBitmap(square, sizePx, sizePx, true).also {
                if (square !== source && square !== it) square.recycle()
            }
        } else {
            square
        }

        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        val radius = sizePx / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        if (scaled !== source && !scaled.isRecycled) {
            scaled.recycle()
        }
        return output
    }

    private fun downloadAndCircleCrop(imageUrl: String): Bitmap? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(imageUrl).openConnection() as? HttpURLConnection)?.apply {
                connectTimeout = 1_200
                readTimeout = 1_200
                instanceFollowRedirects = true
                doInput = true
            }
            connection?.connect()
            if (connection?.responseCode != HttpURLConnection.HTTP_OK) return null
            val decoded = connection.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return null
            toCircularBitmap(decoded).also {
                if (!decoded.isRecycled) decoded.recycle()
            }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    internal fun extractInitials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "S"
            parts.size == 1 -> parts.first().take(1).uppercase()
            else -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
        }
    }
}

/**
 * Single shared thread-safe ringer & vibrator controller for incoming calls (in-app and background).
 * Uses MediaPlayer with USAGE_NOTIFICATION_RINGTONE and isLooping = true so two ringtones never overlap.
 */
object IncomingCallRinger {
    private const val TAG = "IncomingCallRinger"
    private const val MAX_RING_TIMEOUT_MS = 60_000L

    private val lock = Any()
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var activeCallId: String? = null
    private var ringingGeneration: Long = 0L
    private var activeMediaPlayer: MediaPlayer? = null
    private var fallbackRingtone: Ringtone? = null
    private var activeVibrator: Vibrator? = null
    private var audioManager: AudioManager? = null
    private var audioFocusRequest: Any? = null
    private var timeoutJob: Job? = null

    fun isRinging(callId: String? = null): Boolean = synchronized(lock) {
        if (callId == null) activeCallId != null else activeCallId == callId
    }

    fun startRinging(context: Context, callId: String) {
        if (callId.isBlank()) return
        val appContext = context.applicationContext
        val myGeneration: Long
        synchronized(lock) {
            if (activeCallId == callId) return
            stopLocked()
            activeCallId = callId
            myGeneration = ++ringingGeneration

            requestRingtoneAudioFocusLocked(appContext)
            startVibrationLocked(appContext)

            timeoutJob = mainScope.launch {
                delay(MAX_RING_TIMEOUT_MS)
                stopRinging(callId)
            }
        }

        ioScope.launch {
            startMediaPlayerOrFallback(appContext, callId, myGeneration)
        }
    }

    fun stopRinging(callId: String? = null) {
        synchronized(lock) {
            if (callId != null && activeCallId != null && activeCallId != callId) return
            stopLocked()
        }
    }

    private fun startMediaPlayerOrFallback(
        appContext: Context,
        callId: String,
        myGeneration: Long
    ) {
        val candidateUris = listOfNotNull(
            runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) }.getOrNull(),
            runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }.getOrNull(),
            Settings.System.DEFAULT_RINGTONE_URI
        ).distinct()

        for (uri in candidateUris) {
            synchronized(lock) {
                if (ringingGeneration != myGeneration || activeCallId != callId) return
            }
            val preparedPlayer = runCatching {
                MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(appContext, uri)
                    isLooping = true
                    setVolume(1.0f, 1.0f)
                    setOnErrorListener { mp, what, extra ->
                        Log.w(TAG, "Ringtone MediaPlayer error what=$what extra=$extra")
                        runCatching { mp.release() }
                        true
                    }
                    prepare()
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed preparing MediaPlayer for $uri", err)
            }.getOrNull()

            if (preparedPlayer != null) {
                var started = false
                synchronized(lock) {
                    if (ringingGeneration == myGeneration && activeCallId == callId) {
                        runCatching {
                            preparedPlayer.start()
                            activeMediaPlayer = preparedPlayer
                            started = true
                        }.onFailure { err ->
                            Log.w(TAG, "Failed starting MediaPlayer for $uri", err)
                        }
                    }
                }
                if (started) return
                runCatching { preparedPlayer.release() }
            }
        }

        // Last-resort fallback to Ringtone API if MediaPlayer could not prepare any URI
        val fallbackUri = candidateUris.firstOrNull() ?: return
        synchronized(lock) {
            if (ringingGeneration != myGeneration || activeCallId != callId) return
            runCatching {
                val ringtone = RingtoneManager.getRingtone(appContext, fallbackUri) ?: return
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ringtone.isLooping = true
                }
                ringtone.audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                ringtone.play()
                fallbackRingtone = ringtone
            }.onFailure { err ->
                Log.w(TAG, "Fallback Ringtone playback failed", err)
            }
        }
    }

    private fun startVibrationLocked(appContext: Context) {
        runCatching {
            val vibrator = resolveVibrator(appContext)
            if (vibrator != null && vibrator.hasVibrator()) {
                val pattern = longArrayOf(0L, 650L, 450L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createWaveform(pattern, 0)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val attrs = android.os.VibrationAttributes.Builder()
                            .setUsage(android.os.VibrationAttributes.USAGE_RINGTONE)
                            .build()
                        vibrator.vibrate(effect, attrs)
                    } else {
                        @Suppress("DEPRECATION")
                        vibrator.vibrate(
                            effect,
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(pattern, 0)
                }
                activeVibrator = vibrator
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun requestRingtoneAudioFocusLocked(appContext: Context) {
        runCatching {
            val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            audioManager = am
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAcceptsDelayedFocusGain(false)
                    .build()
                am.requestAudioFocus(req)
                audioFocusRequest = req
            } else {
                am.requestAudioFocus(
                    null,
                    AudioManager.STREAM_RING,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun stopLocked() {
        ringingGeneration++
        timeoutJob?.cancel()
        timeoutJob = null
        activeCallId = null
        runCatching {
            activeMediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        activeMediaPlayer = null
        runCatching { fallbackRingtone?.stop() }
        fallbackRingtone = null
        runCatching { activeVibrator?.cancel() }
        activeVibrator = null
        runCatching {
            val am = audioManager
            if (am != null) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    (audioFocusRequest as? AudioFocusRequest)?.let { req ->
                        am.abandonAudioFocusRequest(req)
                    }
                } else {
                    am.abandonAudioFocus(null)
                }
            }
        }
        audioFocusRequest = null
    }

    @Suppress("DEPRECATION")
    private fun resolveVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}

/**
 * Pure-Kotlin snapshot diff tracker that prevents alert floods on initial load
 * and suppresses notifications for muted chats or the currently open conversation.
 */
class LiveNotificationTracker {
    private var currentUid: String? = null
    private var initializedConversations = false
    private var initializedRequests = false
    private var initializedNotes = false
    private val seenConversationFingerprints = mutableMapOf<String, String>()
    private val seenPendingRequestIds = mutableSetOf<String>()
    private val seenNoteFingerprints = mutableMapOf<String, String>()

    @Synchronized
    fun reset(uid: String?) {
        currentUid = uid
        initializedConversations = false
        initializedRequests = false
        initializedNotes = false
        seenConversationFingerprints.clear()
        seenPendingRequestIds.clear()
        seenNoteFingerprints.clear()
    }

    @Synchronized
    fun onConversationsSnapshot(
        uid: String,
        conversations: List<ConversationDoc>,
        activeConversationId: String?
    ): List<InAppAlertBanner> {
        if (currentUid != uid) {
            reset(uid)
        }

        if (!initializedConversations) {
            conversations.forEach { convo ->
                seenConversationFingerprints[convo.id] = conversationFingerprint(convo)
            }
            initializedConversations = true
            return emptyList()
        }

        val alerts = mutableListOf<InAppAlertBanner>()
        conversations.forEach { convo ->
            val fingerprint = conversationFingerprint(convo)
            val previousFingerprint = seenConversationFingerprints.put(convo.id, fingerprint)
            val isNewOrUpdated = previousFingerprint != fingerprint
            val senderIsPeer = convo.lastMessageSenderUid.isNotBlank() &&
                convo.lastMessageSenderUid != uid
            val hasMessage = convo.lastMessageText.isNotBlank()
            val isMuted = convo.isMutedBy(uid)
            val isViewingThisChat = !activeConversationId.isNullOrBlank() &&
                activeConversationId == convo.id

            if (isNewOrUpdated && senderIsPeer && hasMessage && !isMuted && !isViewingThisChat) {
                val peerName = convo.peerName(uid).ifBlank { "Study Peer" }
                val messageTimestampMs = convo.lastMessageAt?.toDate()?.time ?: System.currentTimeMillis()
                alerts += InAppAlertBanner(
                    id = "msg_${convo.id}_${fingerprint.hashCode()}",
                    kind = InAppAlertKind.DIRECT_MESSAGE,
                    title = peerName,
                    message = convo.lastMessageText,
                    conversationId = convo.id,
                    senderUid = convo.peerUid(uid).takeIf { it.isNotBlank() },
                    timestampMs = messageTimestampMs
                )
            }
        }
        return alerts
    }

    @Synchronized
    fun onFriendRequestsSnapshot(
        uid: String,
        requests: List<FriendRequestDoc>
    ): List<InAppAlertBanner> {
        if (currentUid != uid) {
            reset(uid)
        }

        val incomingPending = requests.filter {
            it.id.isNotBlank() && it.status == "pending" && it.receiverUid == uid
        }

        if (!initializedRequests) {
            incomingPending.forEach { seenPendingRequestIds += it.id }
            initializedRequests = true
            return emptyList()
        }

        val alerts = mutableListOf<InAppAlertBanner>()
        incomingPending.forEach { req ->
            if (seenPendingRequestIds.add(req.id)) {
                val senderLabel = if (req.senderUsername.isNotBlank()) {
                    "${req.senderName.ifBlank { "A learner" }} (@${req.senderUsername})"
                } else {
                    req.senderName.ifBlank { "A study peer" }
                }
                alerts += InAppAlertBanner(
                    id = "req_${req.id}",
                    kind = InAppAlertKind.FRIEND_REQUEST,
                    title = "New Friend Request",
                    message = "$senderLabel wants to connect in StudyVerse",
                    senderUid = req.senderUid.takeIf { it.isNotBlank() },
                    senderPhotoUrl = req.senderPhotoUrl,
                    timestampMs = req.createdAt?.toDate()?.time ?: System.currentTimeMillis()
                )
            }
        }
        return alerts
    }

    @Synchronized
    fun onActiveNotesSnapshot(
        uid: String,
        notes: List<UserNoteDoc>
    ): List<InAppAlertBanner> {
        if (currentUid != uid) {
            reset(uid)
        }
        val friendNotes = notes.filter { it.authorUid.isNotBlank() && it.authorUid != uid }
        if (!initializedNotes) {
            friendNotes.forEach { note ->
                seenNoteFingerprints[note.authorUid] = noteFingerprint(note)
            }
            initializedNotes = true
            return emptyList()
        }

        val nowMs = System.currentTimeMillis()
        val alerts = mutableListOf<InAppAlertBanner>()
        friendNotes.forEach { note ->
            val fingerprint = noteFingerprint(note)
            val prevFingerprint = seenNoteFingerprints.put(note.authorUid, fingerprint)
            if (prevFingerprint != fingerprint) {
                val createdMs = note.createdAt?.toDate()?.time
                val isRecent = createdMs == null || (nowMs - createdMs) in -60_000L..120_000L
                if (isRecent) {
                    val senderName = note.authorName.ifBlank { "Friend" }
                    val preview = StudyVerseNotificationContract.buildNoteNotificationPreview(
                        noteText = note.noteText,
                        songTitle = note.noteSongTitle
                    )
                    alerts += InAppAlertBanner(
                        id = "note_${note.authorUid}_${fingerprint.hashCode()}",
                        kind = InAppAlertKind.FRIEND_NOTE,
                        title = "$senderName shared a new Note",
                        message = preview,
                        senderUid = note.authorUid,
                        senderPhotoUrl = note.authorPhotoUrl,
                        timestampMs = createdMs ?: nowMs
                    )
                }
            }
        }
        return alerts
    }

    private fun noteFingerprint(note: UserNoteDoc): String {
        val tsSeconds = note.createdAt?.seconds ?: 0L
        val expSeconds = note.noteExpiresAt?.seconds ?: 0L
        return "${note.noteText}|${note.noteSongTitle.orEmpty()}|${note.noteAudioUrl.orEmpty()}|$tsSeconds|$expSeconds"
    }

    private fun conversationFingerprint(convo: ConversationDoc): String {
        val tsSeconds = convo.lastMessageAt?.seconds ?: convo.updatedAt?.seconds ?: 0L
        val tsNanos = convo.lastMessageAt?.nanoseconds ?: convo.updatedAt?.nanoseconds ?: 0
        return "${convo.lastMessageSenderUid}|${convo.lastMessageText}|$tsSeconds|$tsNanos"
    }
}

object StudyVerseNotificationContract {
    private const val LEGACY_CHANNEL_INCOMING_CALLS_V1 = "studyverse_incoming_calls"
    private const val LEGACY_CHANNEL_INCOMING_CALLS_V3 = "studyverse_calls_v3"
    private const val LEGACY_CHANNEL_MESSAGES_V1 = "studyverse_messages"
    private const val LEGACY_CHANNEL_MESSAGES_V3 = "studyverse_messages_v3"

    const val CHANNEL_INCOMING_CALLS = "studyverse_calls_v4"
    const val CHANNEL_FCM_INCOMING_CALLS = "studyverse_fcm_calls_v5"
    const val CHANNEL_MESSAGES = "studyverse_messages_v4"
    const val CHANNEL_SERVICE_STATUS = "studyverse_listener_service_v1"

    const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    const val EXTRA_INCOMING_CALL_ID = "extra_incoming_call_id"
    const val EXTRA_AUTO_ACCEPT_CALL = "extra_auto_accept_call"
    const val EXTRA_PEER_UID = "extra_peer_uid"
    const val EXTRA_SENDER_NAME = "extra_sender_name"
    const val EXTRA_CALL_BACK_PEER_UID = "extra_call_back_peer_uid"
    const val EXTRA_CALL_BACK_MEDIA_TYPE = "extra_call_back_media_type"
    const val EXTRA_MISSED_CALL_NOTIFICATION_ID = "extra_missed_call_notification_id"
    const val EXTRA_OPEN_FRIENDS_INBOX = "extra_open_friends_inbox"
    const val EXTRA_NOTE_AUTHOR_UID = "extra_note_author_uid"
    const val EXTRA_OPEN_STORY_VIEWERS_STATUS_ID = "extra_open_story_viewers_status_id"
    const val EXTRA_OPEN_STORY_AUTHOR_UID = "extra_open_story_author_uid"

    fun buildNoteNotificationPreview(
        noteText: String,
        songTitle: String?,
        songArtist: String? = null
    ): String {
        val cleanText = noteText.trim()
        val safeTitle = songTitle?.trim()?.takeIf { it.isNotBlank() }
        val safeArtist = songArtist?.trim()?.takeIf { it.isNotBlank() }
        val songLabel = when {
            safeTitle != null && safeArtist != null -> "$safeTitle - $safeArtist"
            safeTitle != null -> safeTitle
            else -> null
        }
        return when {
            cleanText.isNotBlank() && songLabel != null -> "$cleanText • ♪ $songLabel"
            cleanText.isNotBlank() -> cleanText
            songLabel != null -> "♪ $songLabel"
            else -> "Shared a new Note"
        }.take(300)
    }

    const val ACTION_DECLINE_CALL = "com.example.notifications.ACTION_DECLINE_CALL"
    const val ACTION_STOP_LISTENER_SERVICE = "com.example.notifications.ACTION_STOP_LISTENER_SERVICE"
    const val ACTION_REPLY_MESSAGE = "com.example.notifications.ACTION_REPLY_MESSAGE"
    const val ACTION_MARK_READ_MESSAGE = "com.example.notifications.ACTION_MARK_READ_MESSAGE"
    const val KEY_TEXT_REPLY = "key_text_reply"

    const val NOTIFICATION_ACCENT_COLOR = 0xFF0FADFF.toInt()
    const val INCOMING_CALL_NOTIFICATION_ID = 9001
    const val FOREGROUND_SERVICE_NOTIFICATION_ID = 9002
    private const val MAX_STACKED_MESSAGES_PER_CONVO = 8

    internal data class StackedChatLine(
        val text: String,
        val timestampMs: Long,
        val isFromMe: Boolean,
        val senderName: String
    )

    private data class CachedConversationNotificationMeta(
        val senderUid: String?,
        val senderName: String,
        val avatarBitmap: Bitmap
    )

    private val historyLock = Any()
    private val conversationMessageLines = mutableMapOf<String, MutableList<StackedChatLine>>()
    private val conversationPeerMeta = mutableMapOf<String, CachedConversationNotificationMeta>()

    val requiredChannels: List<NotificationChannelSpec> = listOf(
        NotificationChannelSpec(
            id = CHANNEL_INCOMING_CALLS,
            name = "Incoming Calls",
            description = "Full-screen alerts for incoming voice and video calls.",
            importance = NotificationManager.IMPORTANCE_HIGH
        ),
        NotificationChannelSpec(
            id = CHANNEL_MESSAGES,
            name = "Direct Messages",
            description = "Heads-up alerts for incoming chat messages and friend activity.",
            importance = NotificationManager.IMPORTANCE_HIGH
        )
    )

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        runCatching {
            manager.deleteNotificationChannel(LEGACY_CHANNEL_INCOMING_CALLS_V1)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_INCOMING_CALLS_V3)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_MESSAGES_V1)
            manager.deleteNotificationChannel(LEGACY_CHANNEL_MESSAGES_V3)
        }

        val messageSoundUri = runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }.getOrNull()

        requiredChannels.forEach { spec ->
            val channel = NotificationChannel(spec.id, spec.name, spec.importance).apply {
                description = spec.description
                if (spec.id == CHANNEL_INCOMING_CALLS) {
                    // IncomingCallRinger plays the looping MediaPlayer ringtone + Vibrator pulse
                    // so two ringtones never overlap on the notification channel.
                    setSound(null, null)
                    enableVibration(false)
                    enableLights(true)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                } else {
                    enableVibration(true)
                    enableLights(true)
                    vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
                    if (messageSoundUri != null) {
                        setSound(
                            messageSoundUri,
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                    }
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
            }
            manager.createNotificationChannel(channel)
        }

        val fcmCallRingtoneUri = runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: Settings.System.DEFAULT_RINGTONE_URI
        }.getOrNull()
        val fcmCallImportance = runCatching {
            NotificationManager.IMPORTANCE_MAX
        }.getOrDefault(NotificationManager.IMPORTANCE_HIGH)
        runCatching {
            val fcmCallChannel = NotificationChannel(
                CHANNEL_FCM_INCOMING_CALLS,
                "Incoming Calls (Background & Lock Screen)",
                fcmCallImportance
            ).apply {
                description = "Full-screen priority alerts with ringtone and vibration for incoming calls when the app is closed or screen is off."
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 650L, 450L, 650L, 450L)
                enableLights(true)
                if (fcmCallRingtoneUri != null) {
                    setSound(
                        fcmCallRingtoneUri,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setBypassDnd(true)
            }
            manager.createNotificationChannel(fcmCallChannel)
        }.onFailure {
            runCatching {
                val fallbackChannel = NotificationChannel(
                    CHANNEL_FCM_INCOMING_CALLS,
                    "Incoming Calls (Background & Lock Screen)",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Full-screen priority alerts with ringtone and vibration for incoming calls when the app is closed or screen is off."
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0L, 650L, 450L, 650L, 450L)
                    enableLights(true)
                    if (fcmCallRingtoneUri != null) {
                        setSound(
                            fcmCallRingtoneUri,
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                    }
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    setBypassDnd(true)
                }
                manager.createNotificationChannel(fallbackChannel)
            }
        }

        val serviceChannel = NotificationChannel(
            CHANNEL_SERVICE_STATUS,
            "StudyVerse Call & Chat Sync",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps incoming call and message alerts active in the background."
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(serviceChannel)
    }

    fun buildForegroundServiceNotification(context: Context): Notification {
        ensureNotificationChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            FOREGROUND_SERVICE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_SERVICE_STATUS)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle("StudyVerse Active")
            .setContentText("Ready for incoming calls and messages")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(contentPendingIntent)
            .build()
    }

    fun isPostNotificationsGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return true
        return manager.canUseFullScreenIntent()
    }

    fun createFullScreenIntentSettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            Intent(
                Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    suspend fun dispatchLocalNotificationWithAvatar(
        context: Context,
        alert: InAppAlertBanner,
        showChatPreview: Boolean = AppVisibilityTracker.notifyWithChatPreview,
        currentUserUid: String? = null,
        currentUserName: String? = null
    ) {
        val avatarBitmap = NotificationAvatarHelper.resolveSenderAvatar(
            senderUid = alert.senderUid,
            senderName = alert.title,
            photoUrl = alert.senderPhotoUrl
        )
        dispatchLocalNotification(
            context = context,
            alert = alert,
            showChatPreview = showChatPreview,
            senderAvatarBitmap = avatarBitmap,
            currentUserUid = currentUserUid,
            currentUserName = currentUserName
        )
    }

    @SuppressLint("MissingPermission")
    fun dispatchLocalNotification(
        context: Context,
        alert: InAppAlertBanner,
        showChatPreview: Boolean = AppVisibilityTracker.notifyWithChatPreview,
        senderAvatarBitmap: Bitmap? = null,
        currentUserUid: String? = null,
        currentUserName: String? = null
    ) {
        ensureNotificationChannels(context)
        if (!isPostNotificationsGranted(context)) return

        val resolvedAvatar = senderAvatarBitmap ?: NotificationAvatarHelper.createCircularInitialAvatar(
            name = alert.title,
            seedKey = alert.senderUid ?: alert.title
        )

        val notification = if (alert.kind == InAppAlertKind.DIRECT_MESSAGE && !alert.conversationId.isNullOrBlank()) {
            val conversationId = alert.conversationId
            val bodyText = if (!showChatPreview) "Sent you a new message" else alert.message
            val linesSnapshot: List<StackedChatLine>
            synchronized(historyLock) {
                val list = conversationMessageLines.getOrPut(conversationId) { mutableListOf() }
                val newLine = StackedChatLine(
                    text = bodyText,
                    timestampMs = alert.timestampMs,
                    isFromMe = false,
                    senderName = alert.title.ifBlank { "Study Peer" }
                )
                val last = list.lastOrNull()
                if (last == null || last.text != newLine.text || last.timestampMs != newLine.timestampMs || last.isFromMe) {
                    list.add(newLine)
                    if (list.size > MAX_STACKED_MESSAGES_PER_CONVO) {
                        list.removeAt(0)
                    }
                }
                conversationPeerMeta[conversationId] = CachedConversationNotificationMeta(
                    senderUid = alert.senderUid,
                    senderName = alert.title.ifBlank { "Study Peer" },
                    avatarBitmap = resolvedAvatar
                )
                linesSnapshot = list.toList()
            }

            buildDirectMessageNotification(
                context = context,
                conversationId = conversationId,
                peerUid = alert.senderUid,
                peerName = alert.title.ifBlank { "Study Peer" },
                peerAvatar = resolvedAvatar,
                lines = linesSnapshot,
                currentUserUid = currentUserUid,
                currentUserName = currentUserName,
                onlyAlertOnce = false
            )
        } else {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                if (!alert.conversationId.isNullOrBlank()) {
                    putExtra(EXTRA_CONVERSATION_ID, alert.conversationId)
                }
                if (alert.kind == InAppAlertKind.FRIEND_NOTE) {
                    putExtra(EXTRA_OPEN_FRIENDS_INBOX, true)
                    if (!alert.senderUid.isNullOrBlank()) {
                        putExtra(EXTRA_NOTE_AUTHOR_UID, alert.senderUid)
                    }
                }
                if (alert.kind == InAppAlertKind.STORY_LIKE) {
                    if (!alert.storyStatusId.isNullOrBlank()) {
                        putExtra(EXTRA_OPEN_STORY_VIEWERS_STATUS_ID, alert.storyStatusId)
                    }
                    if (!alert.storyAuthorUid.isNullOrBlank()) {
                        putExtra(EXTRA_OPEN_STORY_AUTHOR_UID, alert.storyAuthorUid)
                    }
                }
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                alert.id.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Builder(context, CHANNEL_MESSAGES)
                .setSmallIcon(R.drawable.ic_stat_studyverse)
                .setColor(NOTIFICATION_ACCENT_COLOR)
                .setLargeIcon(resolvedAvatar)
                .setContentTitle(alert.title)
                .setContentText(alert.message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setCategory(NotificationCompat.CATEGORY_SOCIAL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()
        }

        val notificationId = (alert.conversationId ?: alert.id).hashCode()
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    suspend fun dispatchFriendNoteNotificationWithAvatar(
        context: Context,
        senderUid: String,
        senderName: String,
        senderPhotoUrl: String?,
        noteText: String,
        songTitle: String?,
        songArtist: String? = null
    ) {
        val cleanName = senderName.trim().ifBlank { "Friend" }
        val preview = buildNoteNotificationPreview(
            noteText = noteText,
            songTitle = songTitle,
            songArtist = songArtist
        )
        val alert = InAppAlertBanner(
            id = "note_${senderUid}_${System.currentTimeMillis()}",
            kind = InAppAlertKind.FRIEND_NOTE,
            title = "$cleanName shared a new Note",
            message = preview,
            senderUid = senderUid,
            senderPhotoUrl = senderPhotoUrl
        )
        dispatchLocalNotificationWithAvatar(
            context = context,
            alert = alert,
            showChatPreview = true
        )
    }

    suspend fun dispatchStoryLikeNotificationWithAvatar(
        context: Context,
        statusId: String,
        authorUid: String,
        likerUid: String,
        likerName: String,
        likerPhotoUrl: String?,
        storyPreview: String
    ) {
        val cleanName = likerName.trim().ifBlank { "Friend" }
        val cleanBody = storyPreview.trim().takeIf { it.isNotBlank() }?.let {
            "Tap to open viewers & likes • $it"
        } ?: "Tap to see who viewed and liked your story"
        val alert = InAppAlertBanner(
            id = "story_like_${statusId}_${likerUid}",
            kind = InAppAlertKind.STORY_LIKE,
            title = "$cleanName liked your story",
            message = cleanBody,
            senderUid = likerUid,
            senderPhotoUrl = likerPhotoUrl,
            storyStatusId = statusId,
            storyAuthorUid = authorUid
        )
        dispatchLocalNotificationWithAvatar(
            context = context,
            alert = alert,
            showChatPreview = true
        )
    }

    internal fun buildDirectMessageNotification(
        context: Context,
        conversationId: String,
        peerUid: String?,
        peerName: String,
        peerAvatar: Bitmap,
        lines: List<StackedChatLine>,
        currentUserUid: String? = null,
        currentUserName: String? = null,
        onlyAlertOnce: Boolean = false
    ): Notification {
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val mePerson = Person.Builder()
            .setKey("me_${currentUserUid ?: "self"}")
            .setName(currentUserName?.takeIf { it.isNotBlank() } ?: "Me")
            .build()
        val peerPerson = Person.Builder()
            .setKey(peerUid?.takeIf { it.isNotBlank() } ?: peerName)
            .setName(peerName.ifBlank { "Study Peer" })
            .setIcon(IconCompat.createWithBitmap(peerAvatar))
            .build()

        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            .setGroupConversation(false)
        lines.forEach { item ->
            val author = if (item.isFromMe) mePerson else peerPerson
            messagingStyle.addMessage(item.text, item.timestampMs, author)
        }

        val replyRemoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Reply to ${peerName.ifBlank { "friend" }}")
            .build()
        val replyIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
            action = ACTION_REPLY_MESSAGE
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            if (!peerUid.isNullOrBlank()) putExtra(EXTRA_PEER_UID, peerUid)
            putExtra(EXTRA_SENDER_NAME, peerName)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            ("reply_$conversationId").hashCode(),
            replyIntent,
            replyFlags
        )
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_stat_studyverse,
            "Reply",
            replyPendingIntent
        )
            .addRemoteInput(replyRemoteInput)
            .setAllowGeneratedReplies(true)
            .build()

        val markReadIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
            action = ACTION_MARK_READ_MESSAGE
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            if (!peerUid.isNullOrBlank()) putExtra(EXTRA_PEER_UID, peerUid)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            context,
            ("mark_read_$conversationId").hashCode(),
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markReadAction = NotificationCompat.Action.Builder(
            R.drawable.ic_stat_studyverse,
            "Mark as Read",
            markReadPendingIntent
        ).build()

        val latestText = lines.lastOrNull()?.text ?: "New message"
        return NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setLargeIcon(peerAvatar)
            .setContentTitle(peerName.ifBlank { "Study Peer" })
            .setContentText(latestText)
            .setStyle(messagingStyle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(replyAction)
            .addAction(markReadAction)
            .build()
    }

    @SuppressLint("MissingPermission")
    fun appendSelfReplyToNotification(
        context: Context,
        conversationId: String,
        replyText: String,
        currentUserUid: String?,
        currentUserName: String?
    ) {
        if (conversationId.isBlank() || replyText.isBlank()) return
        ensureNotificationChannels(context)
        if (!isPostNotificationsGranted(context)) return

        val meta: CachedConversationNotificationMeta
        val linesSnapshot: List<StackedChatLine>
        synchronized(historyLock) {
            val existingMeta = conversationPeerMeta[conversationId]
                ?: CachedConversationNotificationMeta(
                    senderUid = null,
                    senderName = "Study Peer",
                    avatarBitmap = NotificationAvatarHelper.createCircularInitialAvatar("Study Peer")
                )
            meta = existingMeta
            val list = conversationMessageLines.getOrPut(conversationId) { mutableListOf() }
            list.add(
                StackedChatLine(
                    text = replyText,
                    timestampMs = System.currentTimeMillis(),
                    isFromMe = true,
                    senderName = currentUserName?.takeIf { it.isNotBlank() } ?: "Me"
                )
            )
            if (list.size > MAX_STACKED_MESSAGES_PER_CONVO) {
                list.removeAt(0)
            }
            linesSnapshot = list.toList()
        }

        val notification = buildDirectMessageNotification(
            context = context,
            conversationId = conversationId,
            peerUid = meta.senderUid,
            peerName = meta.senderName,
            peerAvatar = meta.avatarBitmap,
            lines = linesSnapshot,
            currentUserUid = currentUserUid,
            currentUserName = currentUserName,
            onlyAlertOnce = true
        )
        runCatching {
            NotificationManagerCompat.from(context).notify(conversationId.hashCode(), notification)
        }
    }

    fun clearConversationNotificationHistory(context: Context, conversationId: String?) {
        if (conversationId.isNullOrBlank()) return
        synchronized(historyLock) {
            conversationMessageLines.remove(conversationId)
            conversationPeerMeta.remove(conversationId)
        }
        runCatching {
            NotificationManagerCompat.from(context).cancel(conversationId.hashCode())
        }
    }

    @SuppressLint("MissingPermission")
    fun dispatchIncomingCallNotification(context: Context, call: CallSessionDoc) {
        ensureNotificationChannels(context)
        if (!isPostNotificationsGranted(context)) return

        val isVideo = call.resolveMediaType() == CallMediaType.VIDEO
        val openCallIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_CONVERSATION_ID, call.conversationId)
            putExtra(EXTRA_INCOMING_CALL_ID, call.id)
            putExtra(EXTRA_AUTO_ACCEPT_CALL, false)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            ("call_fs_${call.id}").hashCode(),
            openCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptCallIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_CONVERSATION_ID, call.conversationId)
            putExtra(EXTRA_INCOMING_CALL_ID, call.id)
            putExtra(EXTRA_AUTO_ACCEPT_CALL, true)
        }
        val acceptPendingIntent = PendingIntent.getActivity(
            context,
            ("call_accept_${call.id}").hashCode(),
            acceptCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, CallActionReceiver::class.java).apply {
            action = ACTION_DECLINE_CALL
            putExtra(EXTRA_INCOMING_CALL_ID, call.id)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            ("call_decline_${call.id}").hashCode(),
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callerLabel = call.callerName.ifBlank { "Study Peer" }
        val subtitle = if (isVideo) "Incoming video call on StudyVerse" else "Incoming audio call on StudyVerse"
        val callerAvatar = NotificationAvatarHelper.createCircularInitialAvatar(
            name = callerLabel,
            seedKey = call.callerUid.ifBlank { callerLabel }
        )
        val callerPerson = Person.Builder()
            .setName(callerLabel)
            .setIcon(IconCompat.createWithBitmap(callerAvatar))
            .setImportant(true)
            .build()
        val callStyle = NotificationCompat.CallStyle
            .forIncomingCall(callerPerson, declinePendingIntent, acceptPendingIntent)
            .setIsVideo(isVideo)

        val notification = NotificationCompat.Builder(context, CHANNEL_INCOMING_CALLS)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setStyle(callStyle)
            .setContentTitle(callerLabel)
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(INCOMING_CALL_NOTIFICATION_ID, notification)
        }
    }

    suspend fun dispatchFcmIncomingCallNotificationWithAvatar(
        context: Context,
        call: CallSessionDoc,
        callerPhotoUrl: String? = null
    ) {
        val callerLabel = call.callerName.ifBlank { "Study Peer" }
        val avatar = NotificationAvatarHelper.resolveSenderAvatar(
            senderUid = call.callerUid,
            senderName = callerLabel,
            photoUrl = callerPhotoUrl
        )
        dispatchFcmIncomingCallNotification(
            context = context,
            call = call,
            callerAvatarBitmap = avatar
        )
    }

    @SuppressLint("MissingPermission")
    fun dispatchFcmIncomingCallNotification(
        context: Context,
        call: CallSessionDoc,
        callerAvatarBitmap: Bitmap? = null
    ) {
        ensureNotificationChannels(context)
        if (!isPostNotificationsGranted(context)) return

        val isVideo = call.resolveMediaType() == CallMediaType.VIDEO
        val openCallIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_CONVERSATION_ID, call.conversationId)
            putExtra(EXTRA_INCOMING_CALL_ID, call.id)
            putExtra(EXTRA_AUTO_ACCEPT_CALL, false)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            ("call_fs_${call.id}").hashCode(),
            openCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptCallIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_CONVERSATION_ID, call.conversationId)
            putExtra(EXTRA_INCOMING_CALL_ID, call.id)
            putExtra(EXTRA_AUTO_ACCEPT_CALL, true)
        }
        val acceptPendingIntent = PendingIntent.getActivity(
            context,
            ("call_accept_${call.id}").hashCode(),
            acceptCallIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, CallActionReceiver::class.java).apply {
            action = ACTION_DECLINE_CALL
            putExtra(EXTRA_INCOMING_CALL_ID, call.id)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            ("call_decline_${call.id}").hashCode(),
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callerLabel = call.callerName.ifBlank { "Study Peer" }
        val subtitle = if (isVideo) "Incoming video call on StudyVerse" else "Incoming voice call on StudyVerse"
        val callerAvatar = callerAvatarBitmap ?: NotificationAvatarHelper.createCircularInitialAvatar(
            name = callerLabel,
            seedKey = call.callerUid.ifBlank { callerLabel }
        )
        val callerPerson = Person.Builder()
            .setName(callerLabel)
            .setIcon(IconCompat.createWithBitmap(callerAvatar))
            .setImportant(true)
            .build()
        val callStyle = NotificationCompat.CallStyle
            .forIncomingCall(callerPerson, declinePendingIntent, acceptPendingIntent)
            .setIsVideo(isVideo)

        val ringtoneUri = runCatching {
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                ?: Settings.System.DEFAULT_RINGTONE_URI
        }.getOrNull()

        val builder = NotificationCompat.Builder(context, CHANNEL_FCM_INCOMING_CALLS)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setStyle(callStyle)
            .setContentTitle(callerLabel)
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setVibrate(longArrayOf(0L, 650L, 450L, 650L, 450L))
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)

        if (ringtoneUri != null) {
            builder.setSound(ringtoneUri)
        }

        val notification = builder.build().apply {
            flags = flags or Notification.FLAG_INSISTENT
        }

        OfflineSyncNotificationStore.markFcmIncomingCallNotified(call.id)
        runCatching {
            NotificationManagerCompat.from(context).notify(INCOMING_CALL_NOTIFICATION_ID, notification)
        }
    }

    fun cancelIncomingCallNotification(context: Context) {
        OfflineSyncNotificationStore.clearAllFcmIncomingCalls()
        runCatching {
            NotificationManagerCompat.from(context).cancel(INCOMING_CALL_NOTIFICATION_ID)
        }
    }

    suspend fun dispatchMissedCallNotificationWithAvatar(
        context: Context,
        call: CallSessionDoc,
        callerPhotoUrl: String? = null
    ) {
        val callerLabel = call.callerName.ifBlank { "Study Peer" }
        val avatar = NotificationAvatarHelper.resolveSenderAvatar(
            senderUid = call.callerUid,
            senderName = callerLabel,
            photoUrl = callerPhotoUrl
        )
        dispatchMissedCallNotification(
            context = context,
            call = call,
            callerAvatarBitmap = avatar
        )
    }

    @SuppressLint("MissingPermission")
    fun dispatchMissedCallNotification(
        context: Context,
        call: CallSessionDoc,
        callerAvatarBitmap: Bitmap? = null
    ) {
        ensureNotificationChannels(context)
        if (!isPostNotificationsGranted(context)) return

        val notification = buildMissedCallNotification(
            context = context,
            call = call,
            callerAvatarBitmap = callerAvatarBitmap
        )
        val notificationId = missedCallNotificationId(call.id)
        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    internal fun missedCallNotificationId(callId: String): Int =
        ("missed_call_$callId").hashCode()

    internal fun buildMissedCallNotification(
        context: Context,
        call: CallSessionDoc,
        callerAvatarBitmap: Bitmap? = null
    ): Notification {
        val isVideo = call.resolveMediaType() == CallMediaType.VIDEO
        val callerLabel = call.callerName.ifBlank { "Study Peer" }
        val resolvedConvoId = call.conversationId.ifBlank {
            if (call.callerUid.isNotBlank() && call.calleeUid.isNotBlank()) {
                deterministicPairId(call.callerUid, call.calleeUid)
            } else {
                ""
            }
        }
        val avatar = callerAvatarBitmap ?: NotificationAvatarHelper.createCircularInitialAvatar(
            name = callerLabel,
            seedKey = call.callerUid.ifBlank { callerLabel }
        )
        val missedNotifId = missedCallNotificationId(call.id)

        val openChatIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            if (resolvedConvoId.isNotBlank()) {
                putExtra(EXTRA_CONVERSATION_ID, resolvedConvoId)
            }
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            ("missed_open_${call.id}").hashCode(),
            openChatIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val callBackIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            if (resolvedConvoId.isNotBlank()) {
                putExtra(EXTRA_CONVERSATION_ID, resolvedConvoId)
            }
            if (call.callerUid.isNotBlank()) {
                putExtra(EXTRA_CALL_BACK_PEER_UID, call.callerUid)
            }
            putExtra(EXTRA_CALL_BACK_MEDIA_TYPE, call.resolveMediaType().name)
            putExtra(EXTRA_MISSED_CALL_NOTIFICATION_ID, missedNotifId)
        }
        val callBackPendingIntent = PendingIntent.getActivity(
            context,
            ("missed_callback_${call.id}").hashCode(),
            callBackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val callBackAction = NotificationCompat.Action.Builder(
            R.drawable.ic_stat_studyverse,
            "Call Back",
            callBackPendingIntent
        ).build()

        val callKindLabel = if (isVideo) "video" else "voice"
        val callTimestampMs = call.createdAt?.toDate()?.time
            ?: call.updatedAt?.toDate()?.time
            ?: System.currentTimeMillis()
        val formattedTime = runCatching {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(callTimestampMs))
        }.getOrDefault("just now")
        val title = if (isVideo) "Missed Video Call" else "Missed Voice Call"
        val body = "Missed $callKindLabel call from $callerLabel at $formattedTime"

        return NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setLargeIcon(avatar)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(callBackAction)
            .build()
    }
}

fun ensureFirestoreOfflinePersistence(db: FirebaseFirestore) {
    runCatching {
        db.firestoreSettings = firestoreSettings {
            setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
        }
    }
}

object FcmTokenSyncHelper {
    private const val TAG = "FcmTokenSync"
    private const val PREFS_NAME = "studyverse_fcm_prefs"
    private const val KEY_CACHED_FCM_TOKEN = "cached_fcm_token"

    fun cacheTokenLocally(context: Context, token: String?) {
        val clean = token?.trim()?.take(512)?.takeIf { it.isNotBlank() } ?: return
        runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_CACHED_FCM_TOKEN, clean)
                .apply()
        }
    }

    fun getCachedToken(context: Context): String? {
        return runCatching {
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_CACHED_FCM_TOKEN, null)
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    suspend fun syncTokenToFirestore(
        context: Context,
        explicitToken: String? = null
    ): Result<Unit> {
        val appCtx = context.applicationContext
        val explicitClean = explicitToken?.trim()?.take(512)?.takeIf { it.isNotBlank() }
        if (explicitClean != null) {
            cacheTokenLocally(appCtx, explicitClean)
        }
        val uid = Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.success(Unit)
        val token = explicitClean
            ?: runCatching { FirebaseMessaging.getInstance().token.await() }
                .getOrNull()
                ?.trim()
                ?.take(512)
                ?.takeIf { it.isNotBlank() }
                ?.also { cacheTokenLocally(appCtx, it) }
            ?: getCachedToken(appCtx)
            ?: return Result.success(Unit)

        return try {
            val db = FirebaseFirestore.getInstance(
                appCtx.getString(R.string.firestore_database_id)
            )
            ensureFirestoreOfflinePersistence(db)
            db.collection("users")
                .document(uid)
                .set(
                    mapOf(
                        "fcmToken" to token,
                        "fcmTokenUpdatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Unable to sync FCM token to users/$uid", e)
            Result.failure(e)
        }
    }
}

object OfflineSyncNotificationStore {
    private const val PREFS_PREFIX = "studyverse_offline_sync_"
    private const val KEY_WAS_OFFLINE = "was_offline"
    private const val KEY_OFFLINE_SINCE_MS = "offline_since_ms"
    private const val KEY_LAST_ONLINE_MS = "last_online_ms"
    private const val KEY_NOTIFIED_MISSED_CALLS = "notified_missed_calls"
    private const val KEY_NOTIFIED_MESSAGES = "notified_messages"
    private const val MAX_STORED_IDS = 200

    private val lock = Any()
    private val fcmNotifiedCallIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private fun prefs(context: Context, uid: String) =
        context.applicationContext.getSharedPreferences("${PREFS_PREFIX}$uid", Context.MODE_PRIVATE)

    fun markFcmIncomingCallNotified(callId: String?) {
        if (!callId.isNullOrBlank()) {
            fcmNotifiedCallIds.add(callId)
        }
    }

    fun isFcmIncomingCallNotified(callId: String?): Boolean {
        return !callId.isNullOrBlank() && callId in fcmNotifiedCallIds
    }

    fun clearFcmIncomingCallNotified(callId: String?) {
        if (!callId.isNullOrBlank()) {
            fcmNotifiedCallIds.remove(callId)
        }
    }

    fun clearAllFcmIncomingCalls() {
        fcmNotifiedCallIds.clear()
    }

    fun markWentOffline(context: Context, uid: String, nowMs: Long = System.currentTimeMillis()) {
        if (uid.isBlank()) return
        synchronized(lock) {
            val sp = prefs(context, uid)
            val alreadyOffline = sp.getBoolean(KEY_WAS_OFFLINE, false)
            val existingSince = sp.getLong(KEY_OFFLINE_SINCE_MS, 0L)
            val lastOnline = sp.getLong(KEY_LAST_ONLINE_MS, 0L)
            val offlineSince = when {
                alreadyOffline && existingSince > 0L -> existingSince
                lastOnline > 0L && lastOnline <= nowMs -> lastOnline
                else -> nowMs
            }
            sp.edit()
                .putBoolean(KEY_WAS_OFFLINE, true)
                .putLong(KEY_OFFLINE_SINCE_MS, offlineSince)
                .apply()
        }
    }

    fun recordOnlineHeartbeat(context: Context, uid: String, nowMs: Long = System.currentTimeMillis()) {
        if (uid.isBlank()) return
        synchronized(lock) {
            prefs(context, uid).edit()
                .putBoolean(KEY_WAS_OFFLINE, false)
                .putLong(KEY_LAST_ONLINE_MS, nowMs)
                .remove(KEY_OFFLINE_SINCE_MS)
                .apply()
        }
    }

    fun consumeOfflineWindowStartMs(
        context: Context,
        uid: String,
        includeRestartGap: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): Long? {
        if (uid.isBlank()) return null
        synchronized(lock) {
            val sp = prefs(context, uid)
            val wasOffline = sp.getBoolean(KEY_WAS_OFFLINE, false)
            val offlineSince = sp.getLong(KEY_OFFLINE_SINCE_MS, 0L)
            val lastOnline = sp.getLong(KEY_LAST_ONLINE_MS, 0L)
            val windowStart = when {
                wasOffline && offlineSince > 0L -> offlineSince
                wasOffline && lastOnline > 0L -> lastOnline
                wasOffline -> nowMs - 60L * 60L * 1_000L
                includeRestartGap && lastOnline > 0L && (nowMs - lastOnline) >= 10_000L -> lastOnline
                else -> null
            }
            if (wasOffline) {
                sp.edit()
                    .putBoolean(KEY_WAS_OFFLINE, false)
                    .remove(KEY_OFFLINE_SINCE_MS)
                    .apply()
            }
            return windowStart
        }
    }

    fun isMissedCallAlreadyNotified(context: Context, uid: String, callId: String): Boolean {
        if (uid.isBlank() || callId.isBlank()) return false
        synchronized(lock) {
            val set = prefs(context, uid).getStringSet(KEY_NOTIFIED_MISSED_CALLS, emptySet()).orEmpty()
            return callId in set
        }
    }

    fun markMissedCallNotified(context: Context, uid: String, callId: String) {
        if (uid.isBlank() || callId.isBlank()) return
        synchronized(lock) {
            val sp = prefs(context, uid)
            val updated = sp.getStringSet(KEY_NOTIFIED_MISSED_CALLS, emptySet()).orEmpty().toMutableList()
            if (callId !in updated) {
                updated.add(callId)
                val trimmed = if (updated.size > MAX_STORED_IDS) {
                    updated.takeLast(MAX_STORED_IDS)
                } else {
                    updated
                }
                sp.edit().putStringSet(KEY_NOTIFIED_MISSED_CALLS, trimmed.toSet()).apply()
            }
        }
    }

    fun buildMessageDedupKey(
        conversationId: String,
        senderUid: String,
        messageText: String,
        timestampMs: Long,
        messageId: String? = null
    ): String {
        val cleanId = messageId?.trim()?.takeIf { it.isNotBlank() }
        if (cleanId != null) return "id:$conversationId:$cleanId"
        val bucketSec = (timestampMs / 2_000L)
        return "msg:$conversationId:$senderUid:$bucketSec:${messageText.trim().hashCode()}"
    }

    fun isMessageAlreadyNotified(context: Context, uid: String, key: String): Boolean {
        if (uid.isBlank() || key.isBlank()) return false
        synchronized(lock) {
            val set = prefs(context, uid).getStringSet(KEY_NOTIFIED_MESSAGES, emptySet()).orEmpty()
            return key in set
        }
    }

    fun markMessageNotified(context: Context, uid: String, key: String) {
        if (uid.isBlank() || key.isBlank()) return
        synchronized(lock) {
            val sp = prefs(context, uid)
            val updated = sp.getStringSet(KEY_NOTIFIED_MESSAGES, emptySet()).orEmpty().toMutableList()
            if (key !in updated) {
                updated.add(key)
                val trimmed = if (updated.size > MAX_STORED_IDS) {
                    updated.takeLast(MAX_STORED_IDS)
                } else {
                    updated
                }
                sp.edit().putStringSet(KEY_NOTIFIED_MESSAGES, trimmed.toSet()).apply()
            }
        }
    }
}
