package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.calling.CallMediaType
import com.example.calling.CallSessionDoc
import com.example.calling.FirestoreCallSignaling
import com.example.core.model.AuthSessionState
import com.example.core.model.BackendIntegrationItem
import com.example.core.model.PrivateUserProfile
import com.example.core.model.PublicUserDirectory
import com.example.core.model.StudyCategory
import com.example.core.model.StudyGoalConfig
import com.example.core.model.ThemePreference
import com.example.data.firebase.extractReadableFirestoreMessage
import com.example.data.preferences.StudyVersePreferences
import com.example.data.repository.AuthRepository
import com.example.data.repository.BackendStatusRegistry
import com.example.data.repository.FriendsAndChatRepository
import com.example.data.repository.StudyCatalogRepository
import com.example.data.repository.UserProfileRepository
import com.example.notifications.AppVisibilityTracker
import com.example.notifications.InAppAlertBanner
import com.example.notifications.IncomingCallRinger
import com.example.notifications.LiveNotificationTracker
import com.example.notifications.StudyVerseNotificationContract
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class PendingOutgoingCallRequest(
    val eventId: Long = System.nanoTime(),
    val conversationId: String,
    val callType: CallMediaType
)

data class HomeUiState(
    val sessionState: AuthSessionState = AuthSessionState.Unauthenticated,
    val publicProfile: PublicUserDirectory? = null,
    val privateProfile: PrivateUserProfile? = null,
    val studyGoalConfig: StudyGoalConfig = StudyGoalConfig(),
    val activeFocusCategory: StudyCategory? = null,
    val competitiveShortcuts: List<StudyCategory> = emptyList(),
    val quickStudyCategories: List<StudyCategory> = emptyList(),
    val backendIntegrations: List<BackendIntegrationItem> = emptyList(),
    val profileActionMessage: String? = null,
    val isSavingProfile: Boolean = false,
    val liveAlertBanner: InAppAlertBanner? = null,
    val incomingCall: CallSessionDoc? = null,
    val pendingAcceptedCall: CallSessionDoc? = null,
    val pendingOutgoingCall: PendingOutgoingCallRequest? = null,
    val notifyWithChatPreview: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val preferences: StudyVersePreferences,
    private val studyCatalogRepository: StudyCatalogRepository,
    private val authRepository: AuthRepository,
    private val userProfileRepository: UserProfileRepository
) : ViewModel() {

    private val _profileUiStatus = MutableStateFlow<Pair<Boolean, String?>>(false to null)
    private val _liveAlertBanner = MutableStateFlow<InAppAlertBanner?>(null)
    private val _incomingCall = MutableStateFlow<CallSessionDoc?>(null)
    private val _pendingAcceptedCall = MutableStateFlow<CallSessionDoc?>(null)
    private val _pendingOutgoingCall = MutableStateFlow<PendingOutgoingCallRequest?>(null)
    private val liveNotificationTracker = LiveNotificationTracker()
    private val dismissedCallIds = mutableSetOf<String>()
    private val inFlightRingingAckIds = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var pendingAutoAcceptCallId: String? = null

    @Volatile
    private var activeObservedCallId: String? = null

    @Volatile
    private var activeConversationId: String? = null
    @Volatile
    private var cachedAppContext: Context? = null
    private var liveAlertsJob: Job? = null
    private var activeFriendsChatRepo: FriendsAndChatRepository? = null

    val themePreference: StateFlow<ThemePreference> = preferences.themePreference
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ThemePreference.DARK
        )

    private val notifyWithChatPreviewFlow = preferences.notifyWithChatPreview

    private val publicProfileFlow = authRepository.sessionState.flatMapLatest { session ->
        when (session) {
            is AuthSessionState.Authenticated -> userProfileRepository.observePublicProfile(session.uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Public profile stream error", fsErr ?: error)
                    emit(null)
                }
            AuthSessionState.Unauthenticated -> flowOf(null)
        }
    }

    private val privateProfileFlow = authRepository.sessionState.flatMapLatest { session ->
        when (session) {
            is AuthSessionState.Authenticated -> userProfileRepository.observePrivateProfile(session.uid)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(TAG, "Private profile stream error", fsErr ?: error)
                    emit(null)
                }
            AuthSessionState.Unauthenticated -> flowOf(null)
        }
    }

    private val callOverlayFlow = combine(
        _incomingCall,
        _pendingAcceptedCall,
        _pendingOutgoingCall
    ) { incoming, accepted, outgoing ->
        Triple(incoming, accepted, outgoing)
    }

    private val alertsAndCallsFlow = combine(
        _profileUiStatus,
        _liveAlertBanner,
        callOverlayFlow,
        notifyWithChatPreviewFlow
    ) { profileStatus, alert, callsTriple, showPreview ->
        AppVisibilityTracker.notifyWithChatPreview = showPreview
        OverlayBundle(
            profileStatus = profileStatus,
            alert = alert,
            incoming = callsTriple.first,
            accepted = callsTriple.second,
            outgoing = callsTriple.third,
            notifyWithChatPreview = showPreview
        )
    }

    val homeUiState: StateFlow<HomeUiState> = combine(
        authRepository.sessionState,
        preferences.studyGoalConfig,
        publicProfileFlow,
        privateProfileFlow,
        alertsAndCallsFlow
    ) { session, localGoal, pubProfile, privProfile, overlay ->
        val (saving, msg) = overlay.profileStatus

        val effectiveGoal = if (privProfile != null) {
            localGoal.copy(
                targetMinutesPerDay = privProfile.dailyGoalMinutes.toInt().coerceIn(15, 360),
                activeFocusCategoryId = privProfile.activeFocusCategoryId ?: localGoal.activeFocusCategoryId
            )
        } else {
            localGoal
        }
        val focusCategory = effectiveGoal.activeFocusCategoryId?.let {
            studyCatalogRepository.getCategoryById(it)
        }
        HomeUiState(
            sessionState = session,
            publicProfile = pubProfile,
            privateProfile = privProfile,
            studyGoalConfig = effectiveGoal,
            activeFocusCategory = focusCategory,
            competitiveShortcuts = studyCatalogRepository.getCompetitiveShortcuts(),
            quickStudyCategories = studyCatalogRepository.getCategories().take(4),
            backendIntegrations = BackendStatusRegistry.getAllIntegrations(),
            profileActionMessage = msg,
            isSavingProfile = saving,
            liveAlertBanner = overlay.alert,
            incomingCall = overlay.incoming,
            pendingAcceptedCall = overlay.accepted,
            pendingOutgoingCall = overlay.outgoing,
            notifyWithChatPreview = overlay.notifyWithChatPreview
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(
            competitiveShortcuts = studyCatalogRepository.getCompetitiveShortcuts(),
            quickStudyCategories = studyCatalogRepository.getCategories().take(4),
            backendIntegrations = BackendStatusRegistry.getAllIntegrations()
        )
    )

    fun startLiveAlertsObserver(
        context: Context,
        friendsChatRepository: FriendsAndChatRepository
    ) {
        activeFriendsChatRepo = friendsChatRepository
        val appContext = context.applicationContext
        cachedAppContext = appContext
        if (liveAlertsJob?.isActive == true) return
        liveAlertsJob = viewModelScope.launch {
            authRepository.sessionState.collectLatest { session ->
                when (session) {
                    AuthSessionState.Unauthenticated -> {
                        liveNotificationTracker.reset(null)
                        dismissedCallIds.clear()
                        pendingAutoAcceptCallId = null
                        activeObservedCallId = null
                        IncomingCallRinger.stopRinging()
                        StudyVerseNotificationContract.cancelIncomingCallNotification(appContext)
                        _liveAlertBanner.value = null
                        _incomingCall.value = null
                        _pendingAcceptedCall.value = null
                    }

                    is AuthSessionState.Authenticated -> {
                        val uid = session.uid
                        liveNotificationTracker.reset(uid)
                        coroutineScope {
                            launch {
                                friendsChatRepository.observeConversations(uid)
                                    .catch { error ->
                                        val fsErr = generateSequence(error) { it.cause }
                                            .filterIsInstance<FirebaseFirestoreException>()
                                            .firstOrNull()
                                        if (fsErr == null && error is CancellationException) throw error
                                        Log.w(TAG, "Live conversation alerts error", fsErr ?: error)
                                    }
                                    .collect { conversations ->
                                        val alerts = liveNotificationTracker.onConversationsSnapshot(
                                            uid = uid,
                                            conversations = conversations,
                                            activeConversationId = activeConversationId
                                        )
                                        alerts.forEach { alert ->
                                            _liveAlertBanner.value = alert
                                        }
                                    }
                            }
                            launch {
                                friendsChatRepository.observeFriendRequests(uid)
                                    .catch { error ->
                                        val fsErr = generateSequence(error) { it.cause }
                                            .filterIsInstance<FirebaseFirestoreException>()
                                            .firstOrNull()
                                        if (fsErr == null && error is CancellationException) throw error
                                        Log.w(TAG, "Live friend request alerts error", fsErr ?: error)
                                    }
                                    .collect { requests ->
                                        val alerts = liveNotificationTracker.onFriendRequestsSnapshot(
                                            uid = uid,
                                            requests = requests
                                        )
                                        alerts.forEach { alert ->
                                            _liveAlertBanner.value = alert
                                        }
                                    }
                            }
                            launch {
                                friendsChatRepository.observeIncomingRingingCalls(uid).collect { ringingCalls ->
                                    ringingCalls.forEach { incoming ->
                                        if (incoming.status == CallSessionDoc.STATUS_CALLING &&
                                            incoming.id !in dismissedCallIds &&
                                            inFlightRingingAckIds.add(incoming.id)
                                        ) {
                                            launch {
                                                try {
                                                    FirestoreCallSignaling.fromContext(appContext)
                                                        .acknowledgeIncomingCallRinging(incoming.id)
                                                } finally {
                                                    inFlightRingingAckIds.remove(incoming.id)
                                                }
                                            }
                                        }
                                    }

                                    val autoAcceptId = pendingAutoAcceptCallId
                                    val autoMatchedCall = if (!autoAcceptId.isNullOrBlank()) {
                                        ringingCalls.firstOrNull { it.id == autoAcceptId }
                                    } else {
                                        null
                                    }
                                    if (autoMatchedCall != null) {
                                        pendingAutoAcceptCallId = null
                                        activeObservedCallId = null
                                        acceptIncomingCall(appContext, autoMatchedCall)
                                        return@collect
                                    }

                                    val nextCall = ringingCalls
                                        .filterNot { it.id in dismissedCallIds }
                                        .maxByOrNull { it.createdAt?.seconds ?: it.updatedAt?.seconds ?: Long.MAX_VALUE }
                                    _incomingCall.value = nextCall
                                    if (nextCall != null) {
                                        activeObservedCallId = nextCall.id
                                        IncomingCallRinger.startRinging(appContext, nextCall.id)
                                    } else {
                                        val prevObservedId = activeObservedCallId
                                        activeObservedCallId = null
                                        if (prevObservedId != null) {
                                            IncomingCallRinger.stopRinging(prevObservedId)
                                        }
                                        StudyVerseNotificationContract.cancelIncomingCallNotification(appContext)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    fun requestAutoAcceptCall(context: Context, callId: String) {
        if (callId.isBlank()) return
        val appContext = context.applicationContext
        IncomingCallRinger.stopRinging(callId)
        StudyVerseNotificationContract.cancelIncomingCallNotification(appContext)
        val existing = _incomingCall.value
        if (existing != null && existing.id == callId) {
            pendingAutoAcceptCallId = null
            acceptIncomingCall(appContext, existing)
            return
        }
        pendingAutoAcceptCallId = callId
        val repo = activeFriendsChatRepo ?: return
        viewModelScope.launch {
            val fetched = repo.getIncomingCallById(callId)
            if (fetched != null &&
                (fetched.status == CallSessionDoc.STATUS_CALLING ||
                    fetched.status == CallSessionDoc.STATUS_RINGING) &&
                pendingAutoAcceptCallId == callId
            ) {
                pendingAutoAcceptCallId = null
                acceptIncomingCall(appContext, fetched)
            }
        }
    }

    fun acceptIncomingCall(context: Context, call: CallSessionDoc) {
        pendingAutoAcceptCallId = null
        dismissedCallIds.add(call.id)
        AppVisibilityTracker.markCallHandledLocally(call.id)
        IncomingCallRinger.stopRinging(call.id)
        StudyVerseNotificationContract.cancelIncomingCallNotification(context.applicationContext)
        _incomingCall.value = null
        _pendingAcceptedCall.value = call
    }

    fun declineIncomingCall(context: Context, call: CallSessionDoc) {
        if (pendingAutoAcceptCallId == call.id) {
            pendingAutoAcceptCallId = null
        }
        dismissedCallIds.add(call.id)
        AppVisibilityTracker.markCallHandledLocally(call.id)
        IncomingCallRinger.stopRinging(call.id)
        val appContext = context.applicationContext
        StudyVerseNotificationContract.cancelIncomingCallNotification(appContext)
        _incomingCall.value = null
        viewModelScope.launch {
            FirestoreCallSignaling.fromContext(appContext).declineCall(call.id)
        }
    }

    fun consumePendingAcceptedCall() {
        _pendingAcceptedCall.value = null
    }

    fun requestOutgoingCallBack(conversationId: String, callType: CallMediaType) {
        if (conversationId.isBlank()) return
        _pendingOutgoingCall.value = PendingOutgoingCallRequest(
            conversationId = conversationId,
            callType = callType
        )
    }

    fun consumePendingOutgoingCall() {
        _pendingOutgoingCall.value = null
    }

    fun updateActiveConversationId(conversationId: String?) {
        activeConversationId = conversationId
        AppVisibilityTracker.activeConversationId = conversationId
        if (!conversationId.isNullOrBlank()) {
            if (_liveAlertBanner.value?.conversationId == conversationId) {
                _liveAlertBanner.value = null
            }
            cachedAppContext?.let { appCtx ->
                StudyVerseNotificationContract.clearConversationNotificationHistory(appCtx, conversationId)
            }
        }
    }

    fun dismissLiveAlert() {
        _liveAlertBanner.value = null
    }

    fun toggleNotifyWithChatPreview(): Boolean {
        val next = !homeUiState.value.notifyWithChatPreview
        AppVisibilityTracker.notifyWithChatPreview = next
        viewModelScope.launch {
            preferences.setNotifyWithChatPreview(next)
        }
        return next
    }

    fun attemptStartupAutoSignIn(context: Context) {
        viewModelScope.launch {
            authRepository.attemptSilentGoogleSignIn(context)
        }
    }

    fun setPresence(isOnline: Boolean) {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        viewModelScope.launch {
            userProfileRepository.updatePresence(session.uid, isOnline)
        }
    }

    fun setThemePreference(preference: ThemePreference) {
        viewModelScope.launch {
            preferences.setThemePreference(preference)
        }
    }

    fun updateDailyGoalMinutes(minutes: Int) {
        viewModelScope.launch {
            preferences.setDailyGoalMinutes(minutes)
            val session = authRepository.sessionState.value as? AuthSessionState.Authenticated
            if (session != null) {
                userProfileRepository.syncStudyPreferences(
                    uid = session.uid,
                    dailyGoalMinutes = minutes,
                    activeFocusCategoryId = homeUiState.value.studyGoalConfig.activeFocusCategoryId
                )
            }
        }
    }

    fun setActiveFocusCategory(categoryId: String?) {
        viewModelScope.launch {
            preferences.setActiveFocusCategory(categoryId)
            val session = authRepository.sessionState.value as? AuthSessionState.Authenticated
            if (session != null) {
                userProfileRepository.syncStudyPreferences(
                    uid = session.uid,
                    dailyGoalMinutes = homeUiState.value.studyGoalConfig.targetMinutesPerDay,
                    activeFocusCategoryId = categoryId
                )
            }
        }
    }

    fun updateProfileAndPrivacy(
        displayName: String,
        username: String,
        showOnlineStatus: Boolean,
        showLastSeen: Boolean,
        allowFriendRequests: Boolean,
        bio: String? = null,
        photoUrl: String? = null,
        coverPhotoUrl: String? = null
    ) {
        val session = authRepository.sessionState.value as? AuthSessionState.Authenticated ?: return
        val currentState = homeUiState.value
        val hasTrack = currentState.activeFocusCategory != null
        val hasGoal = currentState.studyGoalConfig.targetMinutesPerDay >= 30
        val hasCompletedToday = currentState.studyGoalConfig.completedMinutesToday > 0
        val hasHandle = username.trim().isNotEmpty()
        val earnedXp = (50L +
            (if (hasTrack) 75L else 0L) +
            (if (hasGoal) 50L else 0L) +
            (if (hasHandle) 100L else 0L) +
            (if (hasCompletedToday) 100L else 0L))
        val streakDays = if (hasCompletedToday) 1L else 0L

        viewModelScope.launch {
            _profileUiStatus.value = true to null
            val result = userProfileRepository.updateProfileAndPrivacy(
                uid = session.uid,
                displayName = displayName,
                username = username,
                showOnlineStatus = showOnlineStatus,
                showLastSeen = showLastSeen,
                allowFriendRequests = allowFriendRequests,
                bio = bio,
                photoUrl = photoUrl,
                coverPhotoUrl = coverPhotoUrl,
                streakDays = streakDays,
                xpPoints = earnedXp
            )
            _profileUiStatus.value = if (result.isSuccess) {
                false to "Profile & privacy settings updated in Cloud Firestore."
            } else {
                false to (result.exceptionOrNull()?.extractReadableFirestoreMessage("Failed to update profile.")
                    ?: "Failed to update profile.")
            }
        }
    }

    fun clearProfileMessage() {
        _profileUiStatus.update { it.first to null }
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            IncomingCallRinger.stopRinging()
            StudyVerseNotificationContract.cancelIncomingCallNotification(context.applicationContext)
            val session = authRepository.sessionState.value as? AuthSessionState.Authenticated
            if (session != null) {
                runCatching { userProfileRepository.updatePresence(session.uid, false) }
            }
            authRepository.signOut(context)
            _profileUiStatus.value = false to "Signed out safely."
        }
    }

    override fun onCleared() {
        IncomingCallRinger.stopRinging()
        super.onCleared()
    }

    private data class OverlayBundle(
        val profileStatus: Pair<Boolean, String?>,
        val alert: InAppAlertBanner?,
        val incoming: CallSessionDoc?,
        val accepted: CallSessionDoc?,
        val outgoing: PendingOutgoingCallRequest?,
        val notifyWithChatPreview: Boolean
    )

    companion object {
        private const val TAG = "MainViewModel"

        fun factory(
            preferences: StudyVersePreferences,
            studyCatalogRepository: StudyCatalogRepository,
            authRepository: AuthRepository,
            userProfileRepository: UserProfileRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MainViewModel(
                    preferences = preferences,
                    studyCatalogRepository = studyCatalogRepository,
                    authRepository = authRepository,
                    userProfileRepository = userProfileRepository
                ) as T
            }
        }
    }
}
