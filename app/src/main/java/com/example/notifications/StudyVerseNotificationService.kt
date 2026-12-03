package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.Service
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.example.MainActivity
import com.example.R
import com.example.calling.CallSessionDoc
import com.example.calling.FirestoreCallSignaling
import com.example.core.model.ConversationDoc
import com.example.core.model.PRESENCE_ACTIVE_WINDOW_MS
import com.example.core.model.PublicUserDirectory
import com.example.core.model.deterministicPairId
import com.example.data.preferences.StudyVersePreferences
import com.example.data.repository.DeviceSessionIdProvider
import com.example.data.repository.DeviceSessionItem
import com.example.data.repository.FirestoreFriendsChatRepository
import com.example.data.repository.FirestoreUserProfileRepository
import com.example.data.repository.isIncomingCallFresh
import com.example.data.repository.isMissedOrCancelledCallStatus
import com.example.data.repository.observeAllCalleeCallsFromFirestore
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Persistent foreground listener service while a user is signed in.
 * Keeps Firestore call and message listeners alive on Android / Xiaomi HyperOS
 * when backgrounded or locked, driving ringtone, vibration, and CallStyle alerts.
 */
class StudyVerseNotificationService : Service(), LifecycleOwner {

    private lateinit var lifecycleRegistry: LifecycleRegistry
    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    private val auth: FirebaseAuth by lazy { Firebase.auth }
    private val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            applicationContext.getString(R.string.firestore_database_id)
        ).also { db ->
            ensureFirestoreOfflinePersistence(db)
        }
    }
    private val chatRepository by lazy { FirestoreFriendsChatRepository(firestore, auth) }
    private val userProfileRepository by lazy { FirestoreUserProfileRepository(firestore, auth) }
    private val callSignaling by lazy { FirestoreCallSignaling(firestore, auth) }
    private val preferences by lazy { StudyVersePreferences(applicationContext) }
    private val tracker = LiveNotificationTracker()

    private var observerJob: Job? = null
    private var reconnectSyncJob: Job? = null
    private var lastPostedCallNotificationId: String? = null
    private var activeObservedCallId: String? = null
    private val peerPhotoUrlCache = ConcurrentHashMap<String, String>()
    private val inFlightRingingAckIds = ConcurrentHashMap.newKeySet<String>()
    private val lastDeliveryAckElapsedMs = AtomicLong(0L)
    private val mutedConversationIds = ConcurrentHashMap.newKeySet<String>()
    private val blockedFriendUids = ConcurrentHashMap.newKeySet<String>()
    private var initializedTypingBaseline = false
    private val previousPeerTypingByConvo = ConcurrentHashMap<String, Boolean>()
    private val lastTypingNotifiedAtMs = ConcurrentHashMap<String, Long>()
    private val typingAutoDismissJobs = ConcurrentHashMap<String, Job>()
    private var initializedFriendPresence = false
    private val seededFriendUids = ConcurrentHashMap.newKeySet<String>()
    private val previousFriendOnlineByUid = ConcurrentHashMap<String, Boolean>()
    private val lastFriendSeenMsByUid = ConcurrentHashMap<String, Long>()
    private val lastOnlineNotifiedAtMs = ConcurrentHashMap<String, Long>()
    private val alertedNewDeviceIds = ConcurrentHashMap.newKeySet<String>()
    private var screenPresenceReceiver: BroadcastReceiver? = null
    private var registeredNetworkCallback: ConnectivityManager.NetworkCallback? = null

    @Volatile
    private var lastRingingCallSession: CallSessionDoc? = null

    private val processLifecycleObserver = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_START -> {
                val uid = auth.currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    lifecycleScope.launch {
                        runCatching { userProfileRepository.updatePresence(uid, true) }
                    }
                }
            }

            Lifecycle.Event.ON_STOP -> {
                val uid = auth.currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    lifecycleScope.launch {
                        runCatching { userProfileRepository.updatePresence(uid, false) }
                    }
                }
                val ringing = lastRingingCallSession
                if (ringing != null && lastPostedCallNotificationId != ringing.id) {
                    lastPostedCallNotificationId = ringing.id
                    StudyVerseNotificationContract.dispatchIncomingCallNotification(this, ringing)
                }
            }

            else -> Unit
        }
    }

    override fun onCreate() {
        super.onCreate()
        AppVisibilityTracker.bindAppContext(applicationContext)
        lifecycleRegistry = LifecycleRegistry(this)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        promoteToForeground()
        lifecycleRegistry.currentState = Lifecycle.State.STARTED
        runCatching {
            ProcessLifecycleOwner.get().lifecycle.addObserver(processLifecycleObserver)
        }
        registerDeliverySyncSignals()
        startObservers()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()
        when (intent?.action) {
            StudyVerseNotificationContract.ACTION_STOP_LISTENER_SERVICE -> {
                stopAllAlertsAndSelf()
                return START_NOT_STICKY
            }

            StudyVerseNotificationContract.ACTION_DECLINE_CALL -> {
                val callId = intent.getStringExtra(StudyVerseNotificationContract.EXTRA_INCOMING_CALL_ID)
                    .orEmpty()
                AppVisibilityTracker.markCallHandledLocally(callId)
                IncomingCallRinger.stopRinging(callId.ifBlank { null })
                StudyVerseNotificationContract.cancelIncomingCallNotification(this)
                lastPostedCallNotificationId = null
                activeObservedCallId = null
                lastRingingCallSession = null
                if (callId.isNotBlank()) {
                    lifecycleScope.launch {
                        runCatching { callSignaling.declineCall(callId) }
                    }
                }
            }

            else -> {
                if (auth.currentUser == null) {
                    stopAllAlertsAndSelf()
                    return START_NOT_STICKY
                }
                startObservers()
            }
        }
        return START_STICKY
    }

    private fun promoteToForeground() {
        StudyVerseNotificationContract.ensureNotificationChannels(this)
        val notification = StudyVerseNotificationContract.buildForegroundServiceNotification(this)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceCompat.startForeground(
                    this,
                    StudyVerseNotificationContract.FOREGROUND_SERVICE_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(
                    StudyVerseNotificationContract.FOREGROUND_SERVICE_NOTIFICATION_ID,
                    notification
                )
            }
        }.onFailure { err ->
            Log.w(TAG, "Unable to promote listener service to foreground", err)
        }
    }

    private fun stopAllAlertsAndSelf() {
        observerJob?.cancel()
        observerJob = null
        tracker.reset(null)
        IncomingCallRinger.stopRinging()
        StudyVerseNotificationContract.cancelIncomingCallNotification(this)
        lastPostedCallNotificationId = null
        activeObservedCallId = null
        lastRingingCallSession = null
        runCatching {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
        stopSelf()
    }

    private fun startObservers() {
        if (observerJob?.isActive == true) return
        observerJob = lifecycleScope.launch {
            launch {
                preferences.notifyWithChatPreview.collect { showPreview ->
                    AppVisibilityTracker.notifyWithChatPreview = showPreview
                }
            }

            authUidFlow().collectLatest { uid ->
                if (uid.isNullOrBlank()) {
                    tracker.reset(null)
                    resetPresenceAndTypingState()
                    IncomingCallRinger.stopRinging()
                    StudyVerseNotificationContract.cancelIncomingCallNotification(this@StudyVerseNotificationService)
                    lastPostedCallNotificationId = null
                    activeObservedCallId = null
                    lastRingingCallSession = null
                    return@collectLatest
                }

                tracker.reset(uid)
                resetPresenceAndTypingState()
                launch {
                    FcmTokenSyncHelper.syncTokenToFirestore(applicationContext)
                }
                if (!AppVisibilityTracker.isNetworkConnected(this@StudyVerseNotificationService)) {
                    OfflineSyncNotificationStore.markWentOffline(this@StudyVerseNotificationService, uid)
                } else {
                    triggerOfflineToOnlineSync(uid, includeRestartGap = true)
                }
                coroutineScope {
                    launch {
                        val localDeviceId = DeviceSessionIdProvider.getOrCreateDeviceId(applicationContext)
                        runCatching {
                            userProfileRepository.recordCurrentDeviceSession(applicationContext, uid)
                        }
                        var seenSelfSession = false
                        userProfileRepository.observeDeviceSessions(applicationContext, uid)
                            .catch { err ->
                                val fsErr = generateSequence(err) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (fsErr == null && err is CancellationException) throw err
                                Log.w(TAG, "Background device sessions listener error", fsErr ?: err)
                            }
                            .collect { sessions ->
                                if (auth.currentUser?.uid != uid) return@collect

                                val selfPresent = sessions.any { it.deviceId == localDeviceId }
                                if (selfPresent) {
                                    seenSelfSession = true
                                } else if (seenSelfSession) {
                                    Log.w(TAG, "Current device session $localDeviceId revoked remotely; signing out.")
                                    dispatchSessionRevokedNotification()
                                    runCatching { auth.signOut() }
                                    return@collect
                                }

                                processNewDeviceLoginAlerts(
                                    uid = uid,
                                    localDeviceId = localDeviceId,
                                    sessions = sessions
                                )
                            }
                    }

                    launch {
                        chatRepository.observeConversations(uid)
                            .catch { err ->
                                val fsErr = generateSequence(err) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (fsErr == null && err is CancellationException) throw err
                                Log.w(TAG, "Background conversations listener error", fsErr ?: err)
                            }
                            .collect { conversations ->
                                if (AppVisibilityTracker.isNetworkConnected(this@StudyVerseNotificationService)) {
                                    OfflineSyncNotificationStore.recordOnlineHeartbeat(
                                        this@StudyVerseNotificationService,
                                        uid
                                    )
                                }
                                val hasIncomingPeerMessage = conversations.any { convo ->
                                    convo.lastMessageSenderUid.isNotBlank() &&
                                        convo.lastMessageSenderUid != uid &&
                                        convo.lastMessageText.isNotBlank()
                                }
                                if (hasIncomingPeerMessage) {
                                    acknowledgeDeliverySyncIfInteractiveAndOnline(uid, forceMinIntervalMs = 1_500L)
                                }
                                val alerts = tracker.onConversationsSnapshot(
                                    uid = uid,
                                    conversations = conversations,
                                    activeConversationId = if (
                                        AppVisibilityTracker.isAppInForeground() &&
                                        AppVisibilityTracker.isDeviceInteractive(this@StudyVerseNotificationService) &&
                                        !AppVisibilityTracker.isScreenLocked(this@StudyVerseNotificationService)
                                    ) {
                                        AppVisibilityTracker.activeConversationId
                                    } else {
                                        null
                                    }
                                )
                                alerts.forEach { alert ->
                                    val viewingChat = AppVisibilityTracker.isUserActivelyViewingConversation(
                                        this@StudyVerseNotificationService,
                                        alert.conversationId
                                    )
                                    val dedupKey = OfflineSyncNotificationStore.buildMessageDedupKey(
                                        conversationId = alert.conversationId.orEmpty(),
                                        senderUid = alert.senderUid.orEmpty(),
                                        messageText = alert.message,
                                        timestampMs = alert.timestampMs
                                    )
                                    val alreadyNotified = OfflineSyncNotificationStore.isMessageAlreadyNotified(
                                        this@StudyVerseNotificationService,
                                        uid,
                                        dedupKey
                                    )
                                    if (!viewingChat && !alreadyNotified) {
                                        OfflineSyncNotificationStore.markMessageNotified(
                                            this@StudyVerseNotificationService,
                                            uid,
                                            dedupKey
                                        )
                                        launch {
                                            val photoUrl = alert.senderPhotoUrl ?: resolvePeerPhotoUrl(alert.senderUid)
                                            StudyVerseNotificationContract.dispatchLocalNotificationWithAvatar(
                                                context = this@StudyVerseNotificationService,
                                                alert = alert.copy(senderPhotoUrl = photoUrl),
                                                showChatPreview = AppVisibilityTracker.notifyWithChatPreview,
                                                currentUserUid = uid,
                                                currentUserName = auth.currentUser?.displayName
                                            )
                                        }
                                    }
                                }
                                mutedConversationIds.clear()
                                conversations.filter { it.isMutedBy(uid) }.forEach { mutedConversationIds.add(it.id) }
                                processConversationTypingNotifications(uid, conversations)
                            }
                    }

                    launch {
                        chatRepository.observeBlockedUsers(uid)
                            .catch { err ->
                                val fsErr = generateSequence(err) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (fsErr == null && err is CancellationException) throw err
                                Log.w(TAG, "Background blocked users listener error", fsErr ?: err)
                            }
                            .collect { blocked ->
                                blockedFriendUids.clear()
                                blocked.mapNotNull { it.blockedUid.takeIf(String::isNotBlank) }
                                    .forEach { blockedFriendUids.add(it) }
                            }
                    }

                    launch {
                        chatRepository.observeAddedFriendUids(uid)
                            .catch { err ->
                                val fsErr = generateSequence(err) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (fsErr == null && err is CancellationException) throw err
                                Log.w(TAG, "Background added friends listener error", fsErr ?: err)
                            }
                            .collectLatest { friendUids ->
                                if (friendUids.isEmpty()) {
                                    initializedFriendPresence = true
                                    seededFriendUids.clear()
                                    previousFriendOnlineByUid.clear()
                                    lastFriendSeenMsByUid.clear()
                                    return@collectLatest
                                }
                                seededFriendUids.retainAll(friendUids)
                                previousFriendOnlineByUid.keys.retainAll(friendUids)
                                lastFriendSeenMsByUid.keys.retainAll(friendUids)
                                userProfileRepository.observePublicProfilesByIds(friendUids.toList())
                                    .catch { err ->
                                        val fsErr = generateSequence(err) { it.cause }
                                            .filterIsInstance<FirebaseFirestoreException>()
                                            .firstOrNull()
                                        if (fsErr == null && err is CancellationException) throw err
                                        Log.w(TAG, "Background friend presence listener error", fsErr ?: err)
                                    }
                                    .collect { profilesMap ->
                                        processFriendOnlineNotifications(uid, friendUids, profilesMap)
                                    }
                            }
                    }

                    launch {
                        chatRepository.observeFriendRequests(uid)
                            .catch { err ->
                                val fsErr = generateSequence(err) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (fsErr == null && err is CancellationException) throw err
                                Log.w(TAG, "Background requests listener error", fsErr ?: err)
                            }
                            .collect { requests ->
                                val alerts = tracker.onFriendRequestsSnapshot(uid, requests)
                                alerts.forEach { alert ->
                                    if (!AppVisibilityTracker.isAppInForeground() ||
                                        !AppVisibilityTracker.isDeviceInteractive(this@StudyVerseNotificationService) ||
                                        AppVisibilityTracker.isScreenLocked(this@StudyVerseNotificationService)
                                    ) {
                                        launch {
                                            val photoUrl = alert.senderPhotoUrl ?: resolvePeerPhotoUrl(alert.senderUid)
                                            StudyVerseNotificationContract.dispatchLocalNotificationWithAvatar(
                                                context = this@StudyVerseNotificationService,
                                                alert = alert.copy(senderPhotoUrl = photoUrl),
                                                showChatPreview = true,
                                                currentUserUid = uid,
                                                currentUserName = auth.currentUser?.displayName
                                            )
                                        }
                                    }
                                }
                            }
                    }

                    launch {
                        val trackedRingingCalls = mutableMapOf<String, CallSessionDoc>()
                        val postedMissedCallIds = mutableSetOf<String>()
                        val tickerFlow = flow {
                            while (true) {
                                emit(System.currentTimeMillis())
                                delay(5_000L)
                            }
                        }
                        combine(
                            observeAllCalleeCallsFromFirestore(firestore, auth, uid),
                            tickerFlow
                        ) { allCalleeCalls, nowMs ->
                            allCalleeCalls to nowMs
                        }.collect { (allCalleeCalls, nowMs) ->
                            val callsById = allCalleeCalls
                                .filter { it.id.isNotBlank() && it.calleeUid == uid }
                                .associateBy { it.id }

                            // Detect ringing calls that transitioned to missed/cancelled without being answered
                            callsById.values.forEach { call ->
                                when {
                                    isMissedOrCancelledCallStatus(call.status) -> {
                                        val wasRinging = trackedRingingCalls.remove(call.id) != null
                                        if (wasRinging &&
                                            call.id !in AppVisibilityTracker.handledCallIds &&
                                            !OfflineSyncNotificationStore.isMissedCallAlreadyNotified(
                                                this@StudyVerseNotificationService,
                                                uid,
                                                call.id
                                            ) &&
                                            postedMissedCallIds.add(call.id)
                                        ) {
                                            OfflineSyncNotificationStore.markMissedCallNotified(
                                                this@StudyVerseNotificationService,
                                                uid,
                                                call.id
                                            )
                                            IncomingCallRinger.stopRinging(call.id)
                                            if (lastPostedCallNotificationId == call.id ||
                                                OfflineSyncNotificationStore.isFcmIncomingCallNotified(call.id)
                                            ) {
                                                StudyVerseNotificationContract.cancelIncomingCallNotification(
                                                    this@StudyVerseNotificationService
                                                )
                                                lastPostedCallNotificationId = null
                                            }
                                            val isAwayOrOutsideChat = !AppVisibilityTracker.isAppInForeground() ||
                                                !AppVisibilityTracker.isDeviceInteractive(this@StudyVerseNotificationService) ||
                                                AppVisibilityTracker.isScreenLocked(this@StudyVerseNotificationService) ||
                                                !AppVisibilityTracker.isUserActivelyViewingConversation(
                                                    this@StudyVerseNotificationService,
                                                    call.conversationId
                                                )
                                            if (isAwayOrOutsideChat) {
                                                launch {
                                                    val callerPhotoUrl = resolvePeerPhotoUrl(call.callerUid)
                                                    StudyVerseNotificationContract.dispatchMissedCallNotificationWithAvatar(
                                                        context = this@StudyVerseNotificationService,
                                                        call = call,
                                                        callerPhotoUrl = callerPhotoUrl
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    call.status == CallSessionDoc.STATUS_ACCEPTED ||
                                        call.status == CallSessionDoc.STATUS_DECLINED ||
                                        call.status == CallSessionDoc.STATUS_ENDED -> {
                                        trackedRingingCalls.remove(call.id)
                                        OfflineSyncNotificationStore.clearFcmIncomingCallNotified(call.id)
                                    }

                                    call.status == CallSessionDoc.STATUS_CALLING ||
                                        call.status == CallSessionDoc.STATUS_RINGING -> {
                                        if (isIncomingCallFresh(call, nowMs)) {
                                            trackedRingingCalls[call.id] = call
                                            if (call.status == CallSessionDoc.STATUS_CALLING &&
                                                inFlightRingingAckIds.add(call.id)
                                            ) {
                                                launch {
                                                    try {
                                                        callSignaling.acknowledgeIncomingCallRinging(call.id)
                                                    } finally {
                                                        inFlightRingingAckIds.remove(call.id)
                                                    }
                                                }
                                            }
                                        } else {
                                            trackedRingingCalls.remove(call.id)
                                        }
                                    }
                                }
                            }

                            val ringingCalls = trackedRingingCalls.values.filter {
                                it.id in callsById && isIncomingCallFresh(it, nowMs)
                            }
                            val latestRinging = ringingCalls.maxByOrNull {
                                it.createdAt?.seconds ?: it.updatedAt?.seconds ?: Long.MAX_VALUE
                            }
                            if (latestRinging == null) {
                                val clearedCallId = activeObservedCallId
                                activeObservedCallId = null
                                lastRingingCallSession = null
                                if (clearedCallId != null) {
                                    IncomingCallRinger.stopRinging(clearedCallId)
                                }
                                if (lastPostedCallNotificationId != null ||
                                    (clearedCallId != null && OfflineSyncNotificationStore.isFcmIncomingCallNotified(clearedCallId))
                                ) {
                                    StudyVerseNotificationContract.cancelIncomingCallNotification(
                                        this@StudyVerseNotificationService
                                    )
                                    lastPostedCallNotificationId = null
                                }
                            } else {
                                activeObservedCallId = latestRinging.id
                                lastRingingCallSession = latestRinging
                                val alreadyNotifiedByFcm =
                                    OfflineSyncNotificationStore.isFcmIncomingCallNotified(latestRinging.id)
                                if (!alreadyNotifiedByFcm) {
                                    IncomingCallRinger.startRinging(
                                        this@StudyVerseNotificationService,
                                        latestRinging.id
                                    )
                                    val shouldPostFullScreen = !AppVisibilityTracker.isAppInForeground() ||
                                        !AppVisibilityTracker.isDeviceInteractive(this@StudyVerseNotificationService) ||
                                        AppVisibilityTracker.isScreenLocked(this@StudyVerseNotificationService)
                                    if (shouldPostFullScreen && lastPostedCallNotificationId != latestRinging.id) {
                                        lastPostedCallNotificationId = latestRinging.id
                                        StudyVerseNotificationContract.dispatchIncomingCallNotification(
                                            this@StudyVerseNotificationService,
                                            latestRinging
                                        )
                                    }
                                } else {
                                    lastPostedCallNotificationId = latestRinging.id
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun resolvePeerPhotoUrl(peerUid: String?): String? {
        if (peerUid.isNullOrBlank()) return null
        peerPhotoUrlCache[peerUid]?.let { cached ->
            return cached.ifBlank { null }
        }
        val fetched = withTimeoutOrNull(1_000L) {
            runCatching {
                val doc = firestore.collection("user_directory").document(peerUid).get().await()
                doc.getString("photoUrl")?.trim().orEmpty()
            }.getOrDefault("")
        }
        if (fetched != null) {
            peerPhotoUrlCache[peerUid] = fetched
            return fetched.ifBlank { null }
        }
        return null
    }

    private fun authUidFlow() = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser?.uid)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser?.uid)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    @SuppressLint("MissingPermission")
    private fun registerDeliverySyncSignals() {
        if (screenPresenceReceiver == null) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    when (intent?.action) {
                        Intent.ACTION_SCREEN_ON,
                        Intent.ACTION_USER_PRESENT -> {
                            AppVisibilityTracker.notifyVisibilityChanged()
                            val uid = auth.currentUser?.uid
                            if (!uid.isNullOrBlank()) {
                                acknowledgeDeliverySyncIfInteractiveAndOnline(uid, forceMinIntervalMs = 1_500L)
                            }
                        }
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            runCatching {
                ContextCompat.registerReceiver(
                    this,
                    receiver,
                    filter,
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
                screenPresenceReceiver = receiver
            }.onFailure { err ->
                Log.w(TAG, "Unable to register screen delivery receiver", err)
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            registeredNetworkCallback == null &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_NETWORK_STATE
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return@runCatching
                val callback = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        val uid = auth.currentUser?.uid ?: return
                        acknowledgeDeliverySyncIfInteractiveAndOnline(uid, forceMinIntervalMs = 1_500L)
                        triggerOfflineToOnlineSync(uid, includeRestartGap = false)
                    }

                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        val uid = auth.currentUser?.uid ?: return
                        if (hasInternet) {
                            acknowledgeDeliverySyncIfInteractiveAndOnline(uid, forceMinIntervalMs = 1_500L)
                            triggerOfflineToOnlineSync(uid, includeRestartGap = false)
                        }
                    }

                    override fun onLost(network: Network) {
                        val uid = auth.currentUser?.uid ?: return
                        if (!AppVisibilityTracker.isNetworkConnected(this@StudyVerseNotificationService)) {
                            OfflineSyncNotificationStore.markWentOffline(
                                this@StudyVerseNotificationService,
                                uid
                            )
                        }
                    }

                    override fun onUnavailable() {
                        val uid = auth.currentUser?.uid ?: return
                        OfflineSyncNotificationStore.markWentOffline(
                            this@StudyVerseNotificationService,
                            uid
                        )
                    }
                }
                cm.registerDefaultNetworkCallback(callback)
                registeredNetworkCallback = callback
            }.onFailure { err ->
                Log.w(TAG, "Unable to register delivery sync network callback", err)
            }
        }
    }

    private fun triggerOfflineToOnlineSync(uid: String, includeRestartGap: Boolean) {
        if (uid.isBlank()) return
        val offlineWindowStartMs = OfflineSyncNotificationStore.consumeOfflineWindowStartMs(
            context = this,
            uid = uid,
            includeRestartGap = includeRestartGap
        )
        if (offlineWindowStartMs == null) {
            OfflineSyncNotificationStore.recordOnlineHeartbeat(this, uid)
            return
        }
        reconnectSyncJob?.cancel()
        reconnectSyncJob = lifecycleScope.launch {
            delay(1_200L)
            if (auth.currentUser?.uid != uid) return@launch
            if (!AppVisibilityTracker.isNetworkConnected(this@StudyVerseNotificationService)) {
                OfflineSyncNotificationStore.markWentOffline(
                    this@StudyVerseNotificationService,
                    uid,
                    offlineWindowStartMs
                )
                return@launch
            }
            val nowMs = System.currentTimeMillis()
            val cutoffMs = maxOf(
                offlineWindowStartMs - 60_000L,
                nowMs - 24L * 60L * 60L * 1_000L
            )
            syncOfflineMissedCalls(uid, cutoffMs, nowMs)
            syncOfflineUnreadMessages(uid, cutoffMs)
            FcmTokenSyncHelper.syncTokenToFirestore(applicationContext)
            OfflineSyncNotificationStore.recordOnlineHeartbeat(
                this@StudyVerseNotificationService,
                uid
            )
        }
    }

    private suspend fun syncOfflineMissedCalls(uid: String, cutoffMs: Long, nowMs: Long) {
        val snapshot = runCatching {
            withTimeoutOrNull(8_000L) {
                firestore.collection("calls")
                    .whereEqualTo("calleeUid", uid)
                    .get(Source.SERVER)
                    .await()
            } ?: firestore.collection("calls")
                .whereEqualTo("calleeUid", uid)
                .get()
                .await()
        }.onFailure { err ->
            Log.w(TAG, "Offline-to-online missed calls sync failed", err)
        }.getOrNull() ?: return

        val missedCalls = snapshot.documents
            .mapNotNull { doc ->
                doc.toObject(
                    CallSessionDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .filter { call ->
                val callTimeMs = call.updatedAt?.toDate()?.time
                    ?: call.createdAt?.toDate()?.time
                    ?: 0L
                val isMissedWhileOffline = isMissedOrCancelledCallStatus(call.status) ||
                    ((call.status == CallSessionDoc.STATUS_CALLING ||
                        call.status == CallSessionDoc.STATUS_RINGING) && !isIncomingCallFresh(call, nowMs))
                call.id.isNotBlank() &&
                    call.calleeUid == uid &&
                    isMissedWhileOffline &&
                    callTimeMs >= cutoffMs &&
                    call.id !in AppVisibilityTracker.handledCallIds &&
                    !OfflineSyncNotificationStore.isMissedCallAlreadyNotified(
                        this,
                        uid,
                        call.id
                    )
            }
            .sortedBy { it.createdAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }

        for (call in missedCalls) {
            OfflineSyncNotificationStore.markMissedCallNotified(this, uid, call.id)
            val callerPhotoUrl = resolvePeerPhotoUrl(call.callerUid)
            StudyVerseNotificationContract.dispatchMissedCallNotificationWithAvatar(
                context = this,
                call = call,
                callerPhotoUrl = callerPhotoUrl
            )
        }
    }

    private suspend fun syncOfflineUnreadMessages(uid: String, cutoffMs: Long) {
        val snapshot = runCatching {
            withTimeoutOrNull(8_000L) {
                firestore.collection("conversations")
                    .whereArrayContains("participantUids", uid)
                    .get(Source.SERVER)
                    .await()
            } ?: firestore.collection("conversations")
                .whereArrayContains("participantUids", uid)
                .get()
                .await()
        }.onFailure { err ->
            Log.w(TAG, "Offline-to-online unread messages sync failed", err)
        }.getOrNull() ?: return

        val unreadConvos = snapshot.documents
            .mapNotNull { doc ->
                doc.toObject(
                    ConversationDoc::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .filter { convo ->
                val msgTimeMs = convo.lastMessageAt?.toDate()?.time
                    ?: convo.updatedAt?.toDate()?.time
                    ?: 0L
                convo.id.isNotBlank() &&
                    convo.lastMessageSenderUid.isNotBlank() &&
                    convo.lastMessageSenderUid != uid &&
                    convo.lastMessageText.isNotBlank() &&
                    !convo.isMutedBy(uid) &&
                    uid !in convo.lastMessageReadByUids &&
                    msgTimeMs >= cutoffMs &&
                    !AppVisibilityTracker.isUserActivelyViewingConversation(this, convo.id)
            }
            .sortedBy { it.lastMessageAt?.toDate()?.time ?: it.updatedAt?.toDate()?.time ?: 0L }

        for (convo in unreadConvos) {
            val msgTimeMs = convo.lastMessageAt?.toDate()?.time
                ?: convo.updatedAt?.toDate()?.time
                ?: System.currentTimeMillis()
            val peerUid = convo.peerUid(uid)
            val dedupKey = OfflineSyncNotificationStore.buildMessageDedupKey(
                conversationId = convo.id,
                senderUid = peerUid,
                messageText = convo.lastMessageText,
                timestampMs = msgTimeMs
            )
            if (OfflineSyncNotificationStore.isMessageAlreadyNotified(this, uid, dedupKey)) {
                continue
            }
            OfflineSyncNotificationStore.markMessageNotified(this, uid, dedupKey)
            val peerName = convo.peerName(uid).ifBlank { "Study Peer" }
            val photoUrl = resolvePeerPhotoUrl(peerUid)
            val alert = InAppAlertBanner(
                id = "sync_msg_${convo.id}_${dedupKey.hashCode()}",
                kind = InAppAlertKind.DIRECT_MESSAGE,
                title = peerName,
                message = convo.lastMessageText,
                conversationId = convo.id,
                senderUid = peerUid.takeIf { it.isNotBlank() },
                senderPhotoUrl = photoUrl,
                timestampMs = msgTimeMs
            )
            StudyVerseNotificationContract.dispatchLocalNotificationWithAvatar(
                context = this,
                alert = alert,
                showChatPreview = AppVisibilityTracker.notifyWithChatPreview,
                currentUserUid = uid,
                currentUserName = auth.currentUser?.displayName
            )
        }
    }

    private fun unregisterDeliverySyncSignals() {
        reconnectSyncJob?.cancel()
        reconnectSyncJob = null
        screenPresenceReceiver?.let { receiver ->
            runCatching { unregisterReceiver(receiver) }
            screenPresenceReceiver = null
        }
        registeredNetworkCallback?.let { callback ->
            runCatching {
                val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                cm?.unregisterNetworkCallback(callback)
            }
            registeredNetworkCallback = null
        }
    }

    private fun acknowledgeDeliverySyncIfInteractiveAndOnline(
        uid: String,
        forceMinIntervalMs: Long = 2_000L
    ) {
        if (uid.isBlank()) return
        if (!AppVisibilityTracker.isDeviceInteractive(this)) return
        if (!AppVisibilityTracker.isNetworkConnected(this)) return
        val nowElapsed = SystemClock.elapsedRealtime()
        val prevElapsed = lastDeliveryAckElapsedMs.get()
        if (nowElapsed - prevElapsed < forceMinIntervalMs) return
        if (!lastDeliveryAckElapsedMs.compareAndSet(prevElapsed, nowElapsed)) return
        lifecycleScope.launch {
            runCatching { userProfileRepository.acknowledgeDeliverySync(uid) }
        }
    }

    private fun resetPresenceAndTypingState() {
        mutedConversationIds.clear()
        blockedFriendUids.clear()
        initializedTypingBaseline = false
        previousPeerTypingByConvo.clear()
        lastTypingNotifiedAtMs.clear()
        typingAutoDismissJobs.values.forEach { it.cancel() }
        typingAutoDismissJobs.clear()
        initializedFriendPresence = false
        seededFriendUids.clear()
        previousFriendOnlineByUid.clear()
        lastFriendSeenMsByUid.clear()
        lastOnlineNotifiedAtMs.clear()
        alertedNewDeviceIds.clear()
    }

    private fun areNotificationsAllowedByUserAndSystem(
        conversationId: String? = null,
        friendUid: String? = null
    ): Boolean {
        if (!StudyVerseNotificationContract.isPostNotificationsGranted(this)) return false
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false
        if (!conversationId.isNullOrBlank() && conversationId in mutedConversationIds) return false
        if (!friendUid.isNullOrBlank() && friendUid in blockedFriendUids) return false
        val appPrefsEnabled = runCatching {
            applicationContext.getSharedPreferences(APP_SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_FRIEND_ACTIVITY_NOTIFICATIONS, true)
        }.getOrDefault(true)
        return appPrefsEnabled
    }

    private fun processConversationTypingNotifications(
        uid: String,
        conversations: List<ConversationDoc>
    ) {
        val nowMs = System.currentTimeMillis()
        if (!initializedTypingBaseline) {
            conversations.forEach { convo ->
                previousPeerTypingByConvo[convo.id] = convo.isPeerTyping(uid, nowMs)
            }
            initializedTypingBaseline = true
            return
        }

        conversations.forEach { convo ->
            val isTypingNow = convo.isPeerTyping(uid, nowMs)
            val wasTyping = previousPeerTypingByConvo.put(convo.id, isTypingNow) ?: false
            val peerUid = convo.peerUid(uid)
            val isViewingThisChat = AppVisibilityTracker.isUserActivelyViewingConversation(this, convo.id)

            if (isViewingThisChat || !isTypingNow) {
                if (wasTyping || isViewingThisChat) {
                    typingAutoDismissJobs.remove(convo.id)?.cancel()
                    runCatching {
                        NotificationManagerCompat.from(this)
                            .cancel(("friend_typing_${convo.id}").hashCode())
                    }
                }
                return@forEach
            }

            if (!wasTyping &&
                !convo.isMutedBy(uid) &&
                peerUid.isNotBlank() &&
                areNotificationsAllowedByUserAndSystem(conversationId = convo.id, friendUid = peerUid)
            ) {
                val lastNotifMs = lastTypingNotifiedAtMs[convo.id] ?: 0L
                if ((nowMs - lastNotifMs) >= FRIEND_TYPING_COOLDOWN_MS) {
                    lastTypingNotifiedAtMs[convo.id] = nowMs
                    val peerName = convo.peerName(uid).trim().ifBlank { "Friend" }
                    lifecycleScope.launch {
                        dispatchFriendTypingNotification(
                            conversationId = convo.id,
                            peerUid = peerUid,
                            peerName = peerName
                        )
                    }
                    typingAutoDismissJobs.remove(convo.id)?.cancel()
                    typingAutoDismissJobs[convo.id] = lifecycleScope.launch {
                        delay(FRIEND_TYPING_AUTO_CANCEL_MS)
                        runCatching {
                            NotificationManagerCompat.from(this@StudyVerseNotificationService)
                                .cancel(("friend_typing_${convo.id}").hashCode())
                        }
                    }
                }
            }
        }
    }

    private fun processFriendOnlineNotifications(
        uid: String,
        friendUids: Set<String>,
        profilesMap: Map<String, PublicUserDirectory>
    ) {
        val nowMs = System.currentTimeMillis()
        if (!initializedFriendPresence) {
            friendUids.forEach { fUid ->
                val profile = profilesMap[fUid]
                seededFriendUids.add(fUid)
                previousFriendOnlineByUid[fUid] = profile?.isActivelyOnline(nowMs) == true
                lastFriendSeenMsByUid[fUid] = profile?.lastSeenAt?.toDate()?.time ?: 0L
            }
            initializedFriendPresence = true
            return
        }

        profilesMap.forEach { (fUid, profile) ->
            if (fUid !in friendUids || fUid in blockedFriendUids) return@forEach
            val isOnlineNow = profile.showOnlineStatus && profile.isActivelyOnline(nowMs)
            val seenMsNow = profile.lastSeenAt?.toDate()?.time ?: 0L
            val newlySeeded = seededFriendUids.add(fUid)
            val prevOnlineFlag = previousFriendOnlineByUid.put(fUid, isOnlineNow) ?: isOnlineNow
            val prevSeenMs = lastFriendSeenMsByUid.put(fUid, seenMsNow) ?: seenMsNow
            if (newlySeeded) return@forEach

            val wasActivelyOnline = prevOnlineFlag &&
                prevSeenMs > 0L &&
                (nowMs - prevSeenMs) <= PRESENCE_ACTIVE_WINDOW_MS

            if (!wasActivelyOnline && isOnlineNow) {
                val convoId = deterministicPairId(uid, fUid)
                val isViewingThisChat = AppVisibilityTracker.isUserActivelyViewingConversation(this, convoId)
                if (!isViewingThisChat &&
                    areNotificationsAllowedByUserAndSystem(conversationId = convoId, friendUid = fUid) &&
                    !isOnlineNotificationThrottled(uid, fUid, nowMs)
                ) {
                    markOnlineNotificationSent(uid, fUid, nowMs)
                    val friendName = profile.displayName.trim()
                        .ifBlank { profile.username.trim().ifBlank { "Friend" } }
                    lifecycleScope.launch {
                        dispatchFriendOnlineNotification(
                            conversationId = convoId,
                            friendUid = fUid,
                            friendName = friendName,
                            photoUrl = profile.photoUrl
                        )
                    }
                }
            }
        }
    }

    private fun isOnlineNotificationThrottled(uid: String, friendUid: String, nowMs: Long): Boolean {
        val memLast = lastOnlineNotifiedAtMs[friendUid] ?: 0L
        if (memLast > 0L && (nowMs - memLast) < FRIEND_ONLINE_COOLDOWN_MS) return true
        val prefLast = runCatching {
            applicationContext.getSharedPreferences(PRESENCE_THROTTLE_PREFS_NAME, Context.MODE_PRIVATE)
                .getLong("${uid}_$friendUid", 0L)
        }.getOrDefault(0L)
        return prefLast > 0L && (nowMs - prefLast) < FRIEND_ONLINE_COOLDOWN_MS
    }

    private fun markOnlineNotificationSent(uid: String, friendUid: String, nowMs: Long) {
        lastOnlineNotifiedAtMs[friendUid] = nowMs
        runCatching {
            applicationContext.getSharedPreferences(PRESENCE_THROTTLE_PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putLong("${uid}_$friendUid", nowMs)
                .apply()
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun dispatchFriendOnlineNotification(
        conversationId: String,
        friendUid: String,
        friendName: String,
        photoUrl: String?
    ) {
        if (!StudyVerseNotificationContract.isPostNotificationsGranted(this)) return
        StudyVerseNotificationContract.ensureNotificationChannels(this)
        val resolvedPhoto = photoUrl?.takeIf { it.isNotBlank() } ?: resolvePeerPhotoUrl(friendUid)
        val avatarBitmap = NotificationAvatarHelper.resolveSenderAvatar(
            senderUid = friendUid,
            senderName = friendName,
            photoUrl = resolvedPhoto
        )
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(StudyVerseNotificationContract.EXTRA_CONVERSATION_ID, conversationId)
        }
        val notifKey = "friend_online_$friendUid"
        val pendingIntent = PendingIntent.getActivity(
            this,
            notifKey.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, StudyVerseNotificationContract.CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(StudyVerseNotificationContract.NOTIFICATION_ACCENT_COLOR)
            .setLargeIcon(avatarBitmap)
            .setContentTitle("$friendName is now online")
            .setContentText("Tap to message on StudyVerse")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(notifKey.hashCode(), notification)
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun dispatchFriendTypingNotification(
        conversationId: String,
        peerUid: String,
        peerName: String
    ) {
        if (!StudyVerseNotificationContract.isPostNotificationsGranted(this)) return
        if (AppVisibilityTracker.isUserActivelyViewingConversation(this, conversationId)) return
        StudyVerseNotificationContract.ensureNotificationChannels(this)
        val resolvedPhoto = resolvePeerPhotoUrl(peerUid)
        val avatarBitmap = NotificationAvatarHelper.resolveSenderAvatar(
            senderUid = peerUid,
            senderName = peerName,
            photoUrl = resolvedPhoto
        )
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(StudyVerseNotificationContract.EXTRA_CONVERSATION_ID, conversationId)
        }
        val notifKey = "friend_typing_$conversationId"
        val pendingIntent = PendingIntent.getActivity(
            this,
            notifKey.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, StudyVerseNotificationContract.CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(StudyVerseNotificationContract.NOTIFICATION_ACCENT_COLOR)
            .setLargeIcon(avatarBitmap)
            .setContentTitle("$peerName is typing...")
            .setContentText("Tap to open chat on StudyVerse")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(notifKey.hashCode(), notification)
        }
    }

    private fun areNewDeviceAlertsAllowed(): Boolean {
        if (!StudyVerseNotificationContract.isPostNotificationsGranted(this)) return false
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false
        return runCatching {
            applicationContext.getSharedPreferences(APP_SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_NEW_DEVICE_ALERTS, true)
        }.getOrDefault(true)
    }

    private fun processNewDeviceLoginAlerts(
        uid: String,
        localDeviceId: String,
        sessions: List<DeviceSessionItem>
    ) {
        if (sessions.isEmpty()) return
        val prefs = applicationContext.getSharedPreferences(KNOWN_DEVICES_PREFS_NAME, Context.MODE_PRIVATE)
        val initKey = "initialized_$uid"
        val setKey = "known_devices_$uid"
        val activeIds = sessions.mapNotNull { it.deviceId.takeIf(String::isNotBlank) }.toSet()

        if (!prefs.getBoolean(initKey, false)) {
            prefs.edit()
                .putBoolean(initKey, true)
                .putStringSet(setKey, activeIds)
                .apply()
            return
        }

        val knownIds = prefs.getStringSet(setKey, emptySet())?.toMutableSet() ?: mutableSetOf()
        val newlyDetected = sessions.filter { session ->
            session.deviceId.isNotBlank() &&
                session.deviceId != localDeviceId &&
                session.deviceId !in knownIds &&
                alertedNewDeviceIds.add(session.deviceId)
        }

        if (newlyDetected.isNotEmpty() && areNewDeviceAlertsAllowed()) {
            newlyDetected.forEach { session ->
                dispatchNewDeviceLoginNotification(session)
            }
        }

        // Keep known set synced to currently active devices so a re-login after remote logout triggers a fresh alert
        val updatedKnown = activeIds.toMutableSet().apply { add(localDeviceId) }
        prefs.edit()
            .putStringSet(setKey, updatedKnown)
            .apply()
    }

    @SuppressLint("MissingPermission")
    private fun dispatchNewDeviceLoginNotification(session: DeviceSessionItem) {
        if (!areNewDeviceAlertsAllowed()) return
        StudyVerseNotificationContract.ensureNotificationChannels(this)
        val modelName = session.deviceModel.trim().ifBlank { "another device" }
        val osLabel = session.osVersion.trim().ifBlank { "Android" }
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val notifKey = "new_device_login_${session.deviceId}"
        val pendingIntent = PendingIntent.getActivity(
            this,
            notifKey.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, StudyVerseNotificationContract.CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(StudyVerseNotificationContract.NOTIFICATION_ACCENT_COLOR)
            .setContentTitle("New login detected on $modelName")
            .setContentText("$osLabel • Review Active Devices in Settings if this wasn't you.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(notifKey.hashCode(), notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun dispatchSessionRevokedNotification() {
        if (!StudyVerseNotificationContract.isPostNotificationsGranted(this)) return
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        StudyVerseNotificationContract.ensureNotificationChannels(this)
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val notifKey = "device_session_revoked"
        val pendingIntent = PendingIntent.getActivity(
            this,
            notifKey.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, StudyVerseNotificationContract.CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setColor(StudyVerseNotificationContract.NOTIFICATION_ACCENT_COLOR)
            .setContentTitle("Signed out from this device")
            .setContentText("Your StudyVerse session was logged out from another device.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(notifKey.hashCode(), notification)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        unregisterDeliverySyncSignals()
        runCatching {
            ProcessLifecycleOwner.get().lifecycle.removeObserver(processLifecycleObserver)
        }
        resetPresenceAndTypingState()
        observerJob?.cancel()
        activeObservedCallId?.let { IncomingCallRinger.stopRinging(it) }
        activeObservedCallId = null
        lastRingingCallSession = null
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    companion object {
        private const val TAG = "StudyVerseNotifSvc"
        private const val APP_SETTINGS_PREFS_NAME = "studyverse_app_settings"
        private const val KEY_FRIEND_ACTIVITY_NOTIFICATIONS = "story_note_notifications_enabled"
        private const val KEY_NEW_DEVICE_ALERTS = "notif_new_device_alerts_enabled"
        private const val KNOWN_DEVICES_PREFS_NAME = "studyverse_known_devices_prefs"
        private const val PRESENCE_THROTTLE_PREFS_NAME = "studyverse_presence_notif_throttle"
        private const val FRIEND_ONLINE_COOLDOWN_MS = 10L * 60L * 1_000L
        private const val FRIEND_TYPING_COOLDOWN_MS = 45L * 1_000L
        private const val FRIEND_TYPING_AUTO_CANCEL_MS = 8_000L

        fun startIfSignedIn(context: Context) {
            if (Firebase.auth.currentUser == null) return
            val appContext = context.applicationContext
            val intent = Intent(appContext, StudyVerseNotificationService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appContext, intent)
            }.onFailure { err ->
                Log.w(TAG, "Unable to start foreground listener service", err)
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            runCatching {
                appContext.stopService(Intent(appContext, StudyVerseNotificationService::class.java))
            }
        }
    }
}
