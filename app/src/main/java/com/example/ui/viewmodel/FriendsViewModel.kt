package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.calling.CallControlState
import com.example.calling.CallLifecycleState
import com.example.calling.CallMediaType
import com.example.calling.CallSessionDoc
import com.example.calling.FirestoreCallSignaling
import com.example.calling.StudyVerseWebRtcEngine
import com.example.calling.WebRtcIceConfig
import com.example.core.location.ResolvedDeviceLocation
import com.example.core.location.StudyVerseLocationHelper
import com.example.core.media.ChatMediaKind
import com.example.core.media.ChildSafetyCheckResult
import com.example.core.media.ChildSafetyGuard
import com.example.core.media.CloudinaryConfig
import com.example.core.media.CloudinaryMediaUploader
import com.example.core.media.MediaUploadResult
import com.example.core.media.MediaValidationHelper
import com.example.core.media.MediaValidationResult
import com.example.core.media.SafetyAlertLogger
import com.example.core.media.ValidatedMediaAttachment
import com.example.core.model.BlockedUserDoc
import com.example.core.model.ChatMessageDoc
import com.example.core.model.ConversationDoc
import com.example.core.model.FriendInboxTab
import com.example.core.model.FriendRequestDoc
import com.example.core.model.FriendshipDoc
import com.example.core.model.PublicUserDirectory
import com.example.core.model.UserNoteDoc
import com.example.data.firebase.extractReadableFirestoreMessage
import com.example.data.repository.FriendsAndChatRepository
import com.example.data.repository.UserProfileRepository
import com.example.notifications.AppVisibilityTracker
import com.example.notifications.InAppAlertBanner
import com.example.notifications.LiveNotificationTracker
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.SessionDescription
import org.webrtc.VideoTrack

data class FriendsInboxUiState(
    val currentUserId: String = "",
    val currentUserProfile: PublicUserDirectory? = null,
    val selectedTab: FriendInboxTab = FriendInboxTab.DIRECT_MESSAGES,
    val searchQuery: String = "",
    val isSearchingUsers: Boolean = false,
    val searchResults: List<PublicUserDirectory> = emptyList(),
    val conversations: List<ConversationDoc> = emptyList(),
    val friendRequests: List<FriendRequestDoc> = emptyList(),
    val friendships: List<FriendshipDoc> = emptyList(),
    val blockedUsers: List<BlockedUserDoc> = emptyList(),
    val peerProfiles: Map<String, PublicUserDirectory> = emptyMap(),
    val activeNotes: List<UserNoteDoc> = emptyList(),
    val latestNoteAlert: InAppAlertBanner? = null,
    val isBusy: Boolean = false,
    val statusBanner: String? = null,
    val errorMessage: String? = null
)

data class ActiveCallUiState(
    val callId: String? = null,
    val conversationId: String? = null,
    val peerUid: String? = null,
    val peerName: String = "",
    val peerPhotoUrl: String? = null,
    val currentUserName: String = "Me",
    val currentUserPhotoUrl: String? = null,
    val callType: CallMediaType = CallMediaType.AUDIO,
    val lifecycleState: CallLifecycleState = CallLifecycleState.IDLE,
    val isCaller: Boolean = false,
    val controls: CallControlState = CallControlState(),
    val isRemoteCameraEnabled: Boolean = true,
    val isRemoteMuted: Boolean = false,
    val isMinimizedToPip: Boolean = false,
    val durationSeconds: Long = 0L,
    val localVideoTrack: VideoTrack? = null,
    val remoteVideoTrack: VideoTrack? = null,
    val eglBaseContext: EglBase.Context? = null,
    val usingTurnRelay: Boolean = WebRtcIceConfig.isTurnConfigured(),
    val incomingVideoSwitchFromName: String? = null,
    val isOutgoingVideoSwitchPending: Boolean = false,
    val videoSwitchNotice: String? = null,
    val errorMessage: String? = null
) {
    val isSheetVisible: Boolean
        get() = lifecycleState != CallLifecycleState.IDLE
}

data class ForwardTargetOption(
    val conversationId: String,
    val peerUid: String,
    val peerName: String,
    val peerPhotoUrl: String? = null
)

data class ActiveConversationUiState(
    val currentUserId: String = "",
    val currentUserProfile: PublicUserDirectory? = null,
    val conversation: ConversationDoc? = null,
    val peerProfile: PublicUserDirectory? = null,
    val isPeerBlocked: Boolean = false,
    val isBlockedByPeer: Boolean = false,
    val isPeerFriend: Boolean = false,
    val incomingFriendRequest: FriendRequestDoc? = null,
    val outgoingFriendRequest: FriendRequestDoc? = null,
    val messages: List<ChatMessageDoc> = emptyList(),
    val forwardTargets: List<ForwardTargetOption> = emptyList(),
    val composerText: String = "",
    val replyingToMessage: ChatMessageDoc? = null,
    val editingMessage: ChatMessageDoc? = null,
    val validatedPendingMedia: ValidatedMediaAttachment? = null,
    val mediaStoragePendingMessage: String? = null,
    val isSending: Boolean = false,
    val isLoadingMessages: Boolean = false,
    val errorMessage: String? = null,
    val statusBanner: String? = null,
    val activeCall: ActiveCallUiState = ActiveCallUiState()
)

@OptIn(ExperimentalCoroutinesApi::class)
class FriendsViewModel(
    private val currentUserId: String,
    private val userProfileRepository: UserProfileRepository,
    private val friendsChatRepository: FriendsAndChatRepository
) : ViewModel() {

    private val selectedTab = MutableStateFlow(FriendInboxTab.DIRECT_MESSAGES)
    private val searchQuery = MutableStateFlow("")
    private val searchResults = MutableStateFlow<List<PublicUserDirectory>>(emptyList())
    private val isSearching = MutableStateFlow(false)
    private val peerProfiles = MutableStateFlow<Map<String, PublicUserDirectory>>(emptyMap())
    private val statusAndError = MutableStateFlow<Triple<Boolean, String?, String?>>(Triple(false, null, null))

    private val activeConversationId = MutableStateFlow<String?>(null)
    private val composerText = MutableStateFlow("")
    private val replyingTo = MutableStateFlow<ChatMessageDoc?>(null)
    private val editingMessage = MutableStateFlow<ChatMessageDoc?>(null)
    private val pendingMedia = MutableStateFlow<ValidatedMediaAttachment?>(null)
    private val mediaNotice = MutableStateFlow<String?>(null)
    private val isSendingMessage = MutableStateFlow(false)
    private val _activeCall = MutableStateFlow(ActiveCallUiState())
    private val noteNotificationTracker = LiveNotificationTracker()
    private val latestNoteAlert = MutableStateFlow<InAppAlertBanner?>(null)

    private var typingSyncJob: Job? = null
    private var isTypingBroadcasted = false
    private var lastTypingHeartbeatAtMs = 0L
    private var typingConversationId: String? = null

    private var recordingSyncJob: Job? = null
    private var isRecordingBroadcasted = false
    private var recordingConversationId: String? = null

    private var cachedAppContext: Context? = null
    private var callSignaling: FirestoreCallSignaling? = null
    private var webRtcEngine: StudyVerseWebRtcEngine? = null
    private var callSessionJob: Job? = null
    private var callCandidatesJob: Job? = null
    private var callTrackObserverJob: Job? = null
    private var callCameraObserverJob: Job? = null
    private var callTimerJob: Job? = null
    private val liveLocationJobs = mutableMapOf<String, Job>()
    private var appliedRemoteSdp = false
    private val appliedRemoteCandidateIds = mutableSetOf<String>()
    private val bufferedLocalIceCandidates = mutableListOf<IceCandidate>()
    private var activeCallParticipants: List<String> = emptyList()

    private val myProfileFlow = userProfileRepository.observePublicProfile(currentUserId)
        .catch { error ->
            unwrapAndLogError("observePublicProfile", error)
            emit(null)
        }

    private val requestsFlow = friendsChatRepository.observeFriendRequests(currentUserId)
        .catch { error ->
            unwrapAndLogError("observeFriendRequests", error)
            statusAndError.update { Triple(false, it.second, error.extractReadableFirestoreMessage("Unable to load friend requests.")) }
            emit(emptyList())
        }

    private val friendshipsFlow = friendsChatRepository.observeFriendships(currentUserId)
        .catch { error ->
            unwrapAndLogError("observeFriendships", error)
            emit(emptyList())
        }

    private val conversationsFlow = friendsChatRepository.observeConversations(currentUserId)
        .catch { error ->
            unwrapAndLogError("observeConversations", error)
            statusAndError.update { Triple(false, it.second, error.extractReadableFirestoreMessage("Unable to load conversations.")) }
            emit(emptyList())
        }

    private val blocksFlow = friendsChatRepository.observeBlockedUsers(currentUserId)
        .catch { error ->
            unwrapAndLogError("observeBlockedUsers", error)
            emit(emptyList())
        }

    private val activeNotesStateFlow: StateFlow<List<UserNoteDoc>> = combine(
        friendshipsFlow,
        blocksFlow
    ) { friendships, blocks ->
        val blocked = blocks.map { it.blockedUid }.toSet()
        friendships.mapNotNull { fs ->
            when (currentUserId) {
                fs.userAUid -> fs.userBUid
                fs.userBUid -> fs.userAUid
                else -> null
            }
        }.filter { it.isNotBlank() && it != currentUserId && it !in blocked }.toSet()
    }
        .distinctUntilChanged()
        .flatMapLatest { friendUids ->
            friendsChatRepository.observeActiveNotes(currentUserId, friendUids)
                .catch { error ->
                    unwrapAndLogError("observeActiveNotes", error)
                    emit(emptyList())
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val inboxUiState: StateFlow<FriendsInboxUiState> = combine(
        myProfileFlow,
        selectedTab,
        searchQuery,
        searchResults,
        isSearching,
        conversationsFlow,
        requestsFlow,
        friendshipsFlow,
        blocksFlow,
        peerProfiles,
        activeNotesStateFlow,
        latestNoteAlert,
        statusAndError
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val myProfile = values[0] as PublicUserDirectory?
        val tab = values[1] as FriendInboxTab
        val query = values[2] as String
        @Suppress("UNCHECKED_CAST")
        val foundUsers = values[3] as List<PublicUserDirectory>
        val searching = values[4] as Boolean
        @Suppress("UNCHECKED_CAST")
        val convos = values[5] as List<ConversationDoc>
        @Suppress("UNCHECKED_CAST")
        val requests = values[6] as List<FriendRequestDoc>
        @Suppress("UNCHECKED_CAST")
        val friendships = values[7] as List<FriendshipDoc>
        @Suppress("UNCHECKED_CAST")
        val blocks = values[8] as List<BlockedUserDoc>
        @Suppress("UNCHECKED_CAST")
        val peers = values[9] as Map<String, PublicUserDirectory>
        @Suppress("UNCHECKED_CAST")
        val notes = values[10] as List<UserNoteDoc>
        val noteAlert = values[11] as InAppAlertBanner?
        @Suppress("UNCHECKED_CAST")
        val statusTriple = values[12] as Triple<Boolean, String?, String?>
        val (busy, banner, err) = statusTriple

        FriendsInboxUiState(
            currentUserId = currentUserId,
            currentUserProfile = myProfile,
            selectedTab = tab,
            searchQuery = query,
            isSearchingUsers = searching,
            searchResults = foundUsers,
            conversations = convos,
            friendRequests = requests,
            friendships = friendships,
            blockedUsers = blocks,
            peerProfiles = peers,
            activeNotes = notes,
            latestNoteAlert = noteAlert,
            isBusy = busy,
            statusBanner = banner,
            errorMessage = err
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FriendsInboxUiState(currentUserId = currentUserId)
    )

    private val activeMessagesFlow = activeConversationId.flatMapLatest { convoId ->
        if (convoId.isNullOrBlank()) {
            flowOf<List<ChatMessageDoc>>(emptyList())
        } else {
            friendsChatRepository.observeMessages(convoId, currentUserId)
                .catch { error ->
                    unwrapAndLogError("observeMessages", error)
                    statusAndError.update { Triple(false, it.second, error.extractReadableFirestoreMessage("Unable to load messages.")) }
                    emit(emptyList())
                }
        }
    }

    private val activePeerBlockedByFlow = combine(
        activeConversationId,
        conversationsFlow
    ) { convoId, convos ->
        convos.firstOrNull { it.id == convoId }?.peerUid(currentUserId).orEmpty()
    }.distinctUntilChanged().flatMapLatest { peerUid ->
        if (peerUid.isBlank()) {
            flowOf(false)
        } else {
            friendsChatRepository.observeIsBlockedByPeer(peerUid, currentUserId)
                .catch { emit(false) }
        }
    }

    val activeConversationState: StateFlow<ActiveConversationUiState> = combine(
        activeConversationId,
        conversationsFlow,
        activeMessagesFlow,
        blocksFlow,
        peerProfiles,
        replyingTo,
        editingMessage,
        pendingMedia,
        mediaNotice,
        isSendingMessage,
        statusAndError,
        _activeCall,
        friendshipsFlow,
        requestsFlow,
        myProfileFlow,
        activePeerBlockedByFlow
    ) { values ->
        val convoId = values[0] as String?
        @Suppress("UNCHECKED_CAST")
        val convos = values[1] as List<ConversationDoc>
        @Suppress("UNCHECKED_CAST")
        val msgs = values[2] as List<ChatMessageDoc>
        @Suppress("UNCHECKED_CAST")
        val blocks = values[3] as List<BlockedUserDoc>
        @Suppress("UNCHECKED_CAST")
        val peers = values[4] as Map<String, PublicUserDirectory>
        val reply = values[5] as ChatMessageDoc?
        val editing = values[6] as ChatMessageDoc?
        val attachment = values[7] as ValidatedMediaAttachment?
        val storageNotice = values[8] as String?
        val sending = values[9] as Boolean
        @Suppress("UNCHECKED_CAST")
        val statusTriple = values[10] as Triple<Boolean, String?, String?>
        val callState = values[11] as ActiveCallUiState
        @Suppress("UNCHECKED_CAST")
        val friendships = values[12] as List<FriendshipDoc>
        @Suppress("UNCHECKED_CAST")
        val requests = values[13] as List<FriendRequestDoc>
        val myProfile = values[14] as PublicUserDirectory?
        val blockedByPeer = values[15] as Boolean
        val (_, banner, err) = statusTriple

        val convo = convos.firstOrNull { it.id == convoId }
        val peerUid = convo?.peerUid(currentUserId)
        val peer = peerUid?.let { peers[it] }
        val blocked = peerUid != null && blocks.any { it.blockedUid == peerUid }
        val isFriend = peerUid != null && friendships.any {
            it.userAUid == peerUid || it.userBUid == peerUid
        }
        val incomingReq = peerUid?.let { uid ->
            requests.firstOrNull { it.status == "pending" && it.senderUid == uid && it.receiverUid == currentUserId }
        }
        val outgoingReq = peerUid?.let { uid ->
            requests.firstOrNull { it.status == "pending" && it.senderUid == currentUserId && it.receiverUid == uid }
        }

        val blockedPeerUids = blocks.map { it.blockedUid }.toSet()
        val forwardOptions = convos.mapNotNull { candidate ->
            val targetPeerUid = candidate.peerUid(currentUserId)
            if (targetPeerUid.isBlank() || targetPeerUid in blockedPeerUids) {
                null
            } else {
                val targetPeer = peers[targetPeerUid]
                ForwardTargetOption(
                    conversationId = candidate.id,
                    peerUid = targetPeerUid,
                    peerName = targetPeer?.displayName?.takeIf { it.isNotBlank() }
                        ?: candidate.peerName(currentUserId).takeIf { it.isNotBlank() }
                        ?: "Study Peer",
                    peerPhotoUrl = targetPeer?.photoUrl
                )
            }
        }

        ActiveConversationUiState(
            currentUserId = currentUserId,
            currentUserProfile = myProfile,
            conversation = convo,
            peerProfile = peer,
            isPeerBlocked = blocked,
            isBlockedByPeer = blockedByPeer,
            isPeerFriend = isFriend,
            incomingFriendRequest = incomingReq,
            outgoingFriendRequest = outgoingReq,
            messages = msgs,
            forwardTargets = forwardOptions,
            composerText = "",
            replyingToMessage = reply,
            editingMessage = editing,
            validatedPendingMedia = attachment,
            mediaStoragePendingMessage = storageNotice,
            isSending = sending,
            errorMessage = err,
            statusBanner = banner,
            activeCall = callState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActiveConversationUiState(currentUserId = currentUserId)
    )

    init {
        viewModelScope.launch {
            combine(conversationsFlow, requestsFlow, friendshipsFlow, blocksFlow) { convos, reqs, friends, blocks ->
                buildList {
                    convos.forEach { add(it.peerUid(currentUserId)) }
                    reqs.forEach {
                        add(it.senderUid)
                        add(it.receiverUid)
                    }
                    friends.forEach {
                        add(it.userAUid)
                        add(it.userBUid)
                    }
                    blocks.forEach { add(it.blockedUid) }
                }.filter { it.isNotBlank() && it != currentUserId }.distinct().sorted()
            }
                .distinctUntilChanged()
                .flatMapLatest { peerUids ->
                    if (peerUids.isEmpty()) {
                        flowOf(emptyMap())
                    } else {
                        userProfileRepository.observePublicProfilesByIds(peerUids)
                    }
                }
                .collect { livePeers ->
                    if (livePeers.isNotEmpty()) {
                        peerProfiles.update { current -> current + livePeers }
                    }
                }
        }

        // Automatically confirm read receipts ONLY when StudyVerse is RESUMED in foreground,
        // unlocked/interactive, and the user is actively inside this specific 1-on-1 chat.
        viewModelScope.launch {
            combine(
                activeConversationId,
                activeMessagesFlow,
                AppVisibilityTracker.isActivityResumedFlow,
                AppVisibilityTracker.activeConversationIdFlow,
                AppVisibilityTracker.isAppLockActiveFlow,
                AppVisibilityTracker.visibilityRefreshTickFlow
            ) { values ->
                val convoId = values[0] as String?
                @Suppress("UNCHECKED_CAST")
                val messages = values[1] as List<ChatMessageDoc>
                convoId to messages
            }.collect { (convoId, messages) ->
                if (!convoId.isNullOrBlank() &&
                    messages.isNotEmpty() &&
                    AppVisibilityTracker.canMarkConversationMessagesAsOpened(convoId)
                ) {
                    friendsChatRepository.markMessagesAsRead(convoId, messages)
                }
            }
        }

        viewModelScope.launch {
            activeNotesStateFlow.collect { notes ->
                val noteAlerts = noteNotificationTracker.onActiveNotesSnapshot(currentUserId, notes)
                noteAlerts.lastOrNull()?.let { alert ->
                    latestNoteAlert.value = alert
                }
            }
        }

        refreshDirectoryUsers("")
    }

    fun startOutgoingCall(context: Context, callType: CallMediaType) {
        val state = activeConversationState.value
        val convo = state.conversation ?: run {
            statusAndError.update { Triple(false, null, "Conversation is still loading. Please try again.") }
            return
        }
        if (state.isPeerBlocked) {
            statusAndError.update { Triple(false, null, "Unblock this user to place calls.") }
            return
        }
        if (state.isBlockedByPeer) {
            statusAndError.update { Triple(false, null, "You are unavailable to this user.") }
            return
        }
        val calleeUid = convo.peerUid(currentUserId)
        if (calleeUid.isBlank()) {
            statusAndError.update { Triple(false, null, "Call recipient could not be resolved.") }
            return
        }
        val calleeName = state.peerProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: convo.peerName(currentUserId).takeIf { it.isNotBlank() }
            ?: "Study Peer"
        val myName = inboxUiState.value.currentUserProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: convo.let { if (it.userAUid == currentUserId) it.userAName else it.userBName }
                .takeIf { it.isNotBlank() }
            ?: "StudyVerse Learner"

        cleanupCallResources()
        val appCtx = context.applicationContext
        cachedAppContext = appCtx
        val signaling = FirestoreCallSignaling.fromContext(appCtx)
        callSignaling = signaling
        activeCallParticipants = listOf(currentUserId, calleeUid).sorted()

        val engine = try {
            StudyVerseWebRtcEngine(appCtx)
        } catch (e: Exception) {
            Log.e(TAG, "Failed initializing WebRTC engine", e)
            _activeCall.value = ActiveCallUiState(
                callType = callType,
                lifecycleState = CallLifecycleState.ENDED,
                errorMessage = e.localizedMessage ?: "Unable to initialize WebRTC media engine."
            )
            return
        }
        webRtcEngine = engine

        _activeCall.value = ActiveCallUiState(
            callType = callType,
            lifecycleState = CallLifecycleState.OUTGOING_CALLING,
            isCaller = true,
            controls = CallControlState(
                isMuted = false,
                isCameraEnabled = callType == CallMediaType.VIDEO,
                isSpeakerEnabled = callType == CallMediaType.VIDEO,
                isFrontCamera = true
            ),
            eglBaseContext = engine.eglBase.eglBaseContext
        )

        observeEngineVideoTracks(engine)

        viewModelScope.launch {
            try {
                engine.startPeerConnection(
                    callType = callType,
                    onLocalIceCandidate = { candidate -> handleLocalIceCandidate(candidate) },
                    onIceConnectionChanged = { iceState -> handleIceConnectionState(iceState) }
                )
                val offer = engine.createOfferSdp(callType)
                val createdCallId = signaling.createOutgoingCall(
                    callerName = myName,
                    calleeUid = calleeUid,
                    calleeName = calleeName,
                    conversationId = convo.id,
                    callType = callType,
                    offerSdp = offer.description
                ).getOrThrow()

                _activeCall.update { it.copy(callId = createdCallId) }
                flushBufferedIceCandidates(signaling, createdCallId)
                startCallSignalingObservers(signaling, engine, createdCallId, isCaller = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed starting outgoing WebRTC call", e)
                _activeCall.update {
                    it.copy(
                        lifecycleState = CallLifecycleState.ENDED,
                        errorMessage = e.extractReadableFirestoreMessage("Failed starting WebRTC call.")
                    )
                }
                engine.release()
                webRtcEngine = null
            }
        }
    }

    fun answerIncomingCall(context: Context, callSession: CallSessionDoc) {
        if (callSession.id.isBlank()) return
        if (_activeCall.value.callId == callSession.id && _activeCall.value.isSheetVisible) return

        cleanupCallResources()
        val appCtx = context.applicationContext
        cachedAppContext = appCtx
        val signaling = FirestoreCallSignaling.fromContext(appCtx)
        callSignaling = signaling
        activeCallParticipants = callSession.participantUids
        val callType = callSession.resolveMediaType()

        val engine = try {
            StudyVerseWebRtcEngine(appCtx)
        } catch (e: Exception) {
            Log.e(TAG, "Failed initializing WebRTC engine for incoming call", e)
            _activeCall.value = ActiveCallUiState(
                callId = callSession.id,
                callType = callType,
                lifecycleState = CallLifecycleState.ENDED,
                errorMessage = e.localizedMessage ?: "Unable to initialize WebRTC media engine."
            )
            return
        }
        webRtcEngine = engine

        _activeCall.value = ActiveCallUiState(
            callId = callSession.id,
            callType = callType,
            lifecycleState = CallLifecycleState.INCOMING_RINGING,
            isCaller = false,
            controls = CallControlState(
                isMuted = false,
                isCameraEnabled = callType == CallMediaType.VIDEO,
                isSpeakerEnabled = callType == CallMediaType.VIDEO,
                isFrontCamera = true
            ),
            eglBaseContext = engine.eglBase.eglBaseContext
        )

        observeEngineVideoTracks(engine)

        viewModelScope.launch {
            try {
                engine.startPeerConnection(
                    callType = callType,
                    onLocalIceCandidate = { candidate -> handleLocalIceCandidate(candidate) },
                    onIceConnectionChanged = { iceState -> handleIceConnectionState(iceState) }
                )
                val offerSdp = callSession.offerSdp
                if (!offerSdp.isNullOrBlank()) {
                    appliedRemoteSdp = true
                    engine.applyRemoteDescription(SessionDescription.Type.OFFER, offerSdp)
                    val answer = engine.createAnswerSdp(callType)
                    signaling.acceptCallAndPublishAnswer(callSession.id, answer.description).getOrThrow()
                    transitionToConnected()
                } else {
                    signaling.acceptCallAndPublishAnswer(callSession.id, null).getOrThrow()
                }
                flushBufferedIceCandidates(signaling, callSession.id)
                startCallSignalingObservers(signaling, engine, callSession.id, isCaller = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed answering WebRTC call", e)
                _activeCall.update {
                    it.copy(
                        lifecycleState = CallLifecycleState.ENDED,
                        errorMessage = e.extractReadableFirestoreMessage("Failed answering call.")
                    )
                }
                engine.release()
                webRtcEngine = null
            }
        }
    }

    fun toggleCallMute() {
        val next = !_activeCall.value.controls.isMuted
        webRtcEngine?.setMuted(next)
        _activeCall.update { it.copy(controls = it.controls.copy(isMuted = next)) }
    }

    fun toggleCallCamera() {
        val current = _activeCall.value
        val next = !current.controls.isCameraEnabled
        webRtcEngine?.setCameraEnabled(next)
        _activeCall.update { it.copy(controls = it.controls.copy(isCameraEnabled = next)) }
        val callId = current.callId
        if (!callId.isNullOrBlank()) {
            viewModelScope.launch {
                friendsChatRepository.updateCallCameraEnabled(
                    callId = callId,
                    isCaller = current.isCaller,
                    enabled = next
                )
            }
        }
    }

    fun toggleCallSpeaker() {
        val next = !_activeCall.value.controls.isSpeakerEnabled
        webRtcEngine?.setSpeakerEnabled(next)
        _activeCall.update { it.copy(controls = it.controls.copy(isSpeakerEnabled = next)) }
    }

    fun switchCallCamera() {
        webRtcEngine?.switchCamera { isFront ->
            _activeCall.update { it.copy(controls = it.controls.copy(isFrontCamera = isFront)) }
        }
    }

    fun endActiveCall() {
        val current = _activeCall.value
        val callId = current.callId
        val signaling = callSignaling
        val wasRingingOutgoing = current.isCaller &&
            (current.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
                current.lifecycleState == CallLifecycleState.OUTGOING_RINGING)
        cleanupCallResources()
        _activeCall.value = ActiveCallUiState()
        if (!callId.isNullOrBlank() && signaling != null) {
            viewModelScope.launch {
                if (wasRingingOutgoing) {
                    signaling.markCallMissed(callId)
                } else {
                    signaling.endCall(callId)
                }
            }
        }
    }

    fun dismissCallSheet() {
        val state = _activeCall.value.lifecycleState
        if (state == CallLifecycleState.ENDED || state == CallLifecycleState.MISSED || state == CallLifecycleState.IDLE) {
            cleanupCallResources()
            _activeCall.value = ActiveCallUiState()
        } else {
            endActiveCall()
        }
    }

    private fun observeEngineVideoTracks(engine: StudyVerseWebRtcEngine) {
        callTrackObserverJob?.cancel()
        callTrackObserverJob = viewModelScope.launch {
            combine(engine.localVideoTrack, engine.remoteVideoTrack) { local, remote ->
                local to remote
            }.collect { (local, remote) ->
                _activeCall.update {
                    it.copy(localVideoTrack = local, remoteVideoTrack = remote)
                }
            }
        }
    }

    private fun handleLocalIceCandidate(candidate: IceCandidate) {
        val callId = _activeCall.value.callId
        val signaling = callSignaling
        val participants = activeCallParticipants
        if (callId.isNullOrBlank() || signaling == null || participants.size != 2) {
            synchronized(bufferedLocalIceCandidates) {
                bufferedLocalIceCandidates.add(candidate)
            }
            return
        }
        viewModelScope.launch {
            signaling.sendIceCandidate(
                callId = callId,
                participantUids = participants,
                sdpMid = candidate.sdpMid ?: "0",
                sdpMLineIndex = candidate.sdpMLineIndex,
                candidate = candidate.sdp
            )
        }
    }

    private suspend fun flushBufferedIceCandidates(
        signaling: FirestoreCallSignaling,
        callId: String
    ) {
        val queued = synchronized(bufferedLocalIceCandidates) {
            val copy = bufferedLocalIceCandidates.toList()
            bufferedLocalIceCandidates.clear()
            copy
        }
        val participants = activeCallParticipants
        if (participants.size != 2) return
        queued.forEach { cand ->
            signaling.sendIceCandidate(
                callId = callId,
                participantUids = participants,
                sdpMid = cand.sdpMid ?: "0",
                sdpMLineIndex = cand.sdpMLineIndex,
                candidate = cand.sdp
            )
        }
    }

    private fun startCallSignalingObservers(
        signaling: FirestoreCallSignaling,
        engine: StudyVerseWebRtcEngine,
        callId: String,
        isCaller: Boolean
    ) {
        callSessionJob?.cancel()
        callSessionJob = viewModelScope.launch {
            signaling.observeCallSession(callId).collect { session ->
                if (session == null) return@collect
                when (session.status) {
                    CallSessionDoc.STATUS_CALLING -> {
                        if (isCaller) {
                            _activeCall.update { current ->
                                if (current.lifecycleState == CallLifecycleState.IDLE) {
                                    current.copy(lifecycleState = CallLifecycleState.OUTGOING_CALLING)
                                } else {
                                    current
                                }
                            }
                        }
                    }

                    CallSessionDoc.STATUS_RINGING -> {
                        if (isCaller) {
                            _activeCall.update { current ->
                                if (current.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
                                    current.lifecycleState == CallLifecycleState.IDLE
                                ) {
                                    current.copy(lifecycleState = CallLifecycleState.OUTGOING_RINGING)
                                } else {
                                    current
                                }
                            }
                        }
                    }

                    CallSessionDoc.STATUS_ACCEPTED -> {
                        if (isCaller && !appliedRemoteSdp && !session.answerSdp.isNullOrBlank()) {
                            appliedRemoteSdp = true
                            runCatching {
                                engine.applyRemoteDescription(SessionDescription.Type.ANSWER, session.answerSdp)
                            }.onSuccess {
                                transitionToConnected()
                            }.onFailure { err ->
                                _activeCall.update {
                                    it.copy(
                                        lifecycleState = CallLifecycleState.ENDED,
                                        errorMessage = err.localizedMessage ?: "Failed applying answer SDP."
                                    )
                                }
                            }
                        } else if (!isCaller && !appliedRemoteSdp && !session.offerSdp.isNullOrBlank()) {
                            appliedRemoteSdp = true
                            runCatching {
                                engine.applyRemoteDescription(SessionDescription.Type.OFFER, session.offerSdp)
                                val answer = engine.createAnswerSdp(session.resolveMediaType())
                                signaling.publishAnswer(callId, answer.description)
                            }.onSuccess {
                                transitionToConnected()
                            }
                        }
                    }

                    CallSessionDoc.STATUS_DECLINED,
                    CallSessionDoc.STATUS_ENDED -> {
                        stopCallTimer()
                        _activeCall.update {
                            it.copy(
                                lifecycleState = CallLifecycleState.ENDED,
                                errorMessage = if (session.status == CallSessionDoc.STATUS_DECLINED) {
                                    "Call declined by peer."
                                } else {
                                    null
                                }
                            )
                        }
                    }

                    CallSessionDoc.STATUS_MISSED -> {
                        stopCallTimer()
                        _activeCall.update {
                            it.copy(lifecycleState = CallLifecycleState.MISSED)
                        }
                    }
                }
            }
        }

        callCandidatesJob?.cancel()
        callCandidatesJob = viewModelScope.launch {
            signaling.observeRemoteCandidates(callId, currentUserId).collect { candidates ->
                candidates.forEach { doc ->
                    if (doc.id.isNotBlank() && appliedRemoteCandidateIds.add(doc.id)) {
                        engine.addRemoteIceCandidate(
                            sdpMid = doc.sdpMid,
                            sdpMLineIndex = doc.sdpMLineIndex.toInt(),
                            candidate = doc.candidate
                        )
                    }
                }
            }
        }

        callCameraObserverJob?.cancel()
        callCameraObserverJob = viewModelScope.launch {
            friendsChatRepository.observeRemoteCallCameraEnabled(callId, isCaller).collect { enabled ->
                _activeCall.update { it.copy(isRemoteCameraEnabled = enabled) }
            }
        }
    }

    private fun handleIceConnectionState(iceState: PeerConnection.IceConnectionState) {
        when (iceState) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED -> transitionToConnected()

            PeerConnection.IceConnectionState.FAILED -> {
                _activeCall.update {
                    it.copy(
                        lifecycleState = CallLifecycleState.ENDED,
                        errorMessage = "ICE connection failed. Add Metered.ca TURN keys in Secrets if peer is behind symmetric NAT."
                    )
                }
            }

            else -> Unit
        }
    }

    private fun transitionToConnected() {
        val current = _activeCall.value
        if (current.lifecycleState == CallLifecycleState.ENDED || current.lifecycleState == CallLifecycleState.MISSED) {
            return
        }
        _activeCall.update { it.copy(lifecycleState = CallLifecycleState.CONNECTED) }
        if (callTimerJob?.isActive != true) {
            callTimerJob = viewModelScope.launch {
                while (true) {
                    delay(1_000L)
                    _activeCall.update { it.copy(durationSeconds = it.durationSeconds + 1L) }
                }
            }
        }
    }

    private fun stopCallTimer() {
        callTimerJob?.cancel()
        callTimerJob = null
    }

    private fun cleanupCallResources() {
        stopCallTimer()
        callSessionJob?.cancel()
        callSessionJob = null
        callCandidatesJob?.cancel()
        callCandidatesJob = null
        callTrackObserverJob?.cancel()
        callTrackObserverJob = null
        callCameraObserverJob?.cancel()
        callCameraObserverJob = null
        appliedRemoteSdp = false
        appliedRemoteCandidateIds.clear()
        synchronized(bufferedLocalIceCandidates) {
            bufferedLocalIceCandidates.clear()
        }
        activeCallParticipants = emptyList()
        webRtcEngine?.release()
        webRtcEngine = null
    }

    fun selectTab(tab: FriendInboxTab) {
        selectedTab.value = tab
        if (tab == FriendInboxTab.FIND_PEERS && searchResults.value.isEmpty()) {
            refreshDirectoryUsers(searchQuery.value)
        }
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
        refreshDirectoryUsers(query)
    }

    fun refreshDirectoryUsers(query: String = searchQuery.value) {
        viewModelScope.launch {
            isSearching.value = true
            val result = userProfileRepository.searchUsers(query = query, excludeUid = currentUserId)
            isSearching.value = false
            result.onSuccess { list ->
                searchResults.value = list
            }.onFailure { err ->
                statusAndError.update { Triple(false, null, err.extractReadableFirestoreMessage("Search failed.")) }
            }
        }
    }

    fun sendFriendRequest(receiver: PublicUserDirectory) {
        val me = inboxUiState.value.currentUserProfile ?: PublicUserDirectory(
            uid = currentUserId,
            displayName = "StudyVerse Learner"
        )
        viewModelScope.launch {
            statusAndError.value = Triple(true, null, null)
            val res = friendsChatRepository.sendFriendRequest(sender = me, receiver = receiver)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "Friend request sent to ${receiver.displayName}.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to send request."))
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequestDoc, onConversationReady: (String) -> Unit = {}) {
        viewModelScope.launch {
            statusAndError.value = Triple(true, null, null)
            val res = friendsChatRepository.acceptFriendRequest(request)
            if (res.isSuccess) {
                val convoId = res.getOrThrow()
                statusAndError.value = Triple(false, "You are now friends with ${request.senderName}.", null)
                onConversationReady(convoId)
            } else {
                statusAndError.value = Triple(false, null, readableError(res.exceptionOrNull(), "Failed to accept request."))
            }
        }
    }

    fun rejectFriendRequest(requestId: String) {
        viewModelScope.launch {
            statusAndError.value = Triple(true, null, null)
            val res = friendsChatRepository.rejectFriendRequest(requestId)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "Friend request declined.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to reject request."))
            }
        }
    }

    fun cancelFriendRequest(requestId: String) {
        viewModelScope.launch {
            statusAndError.value = Triple(true, null, null)
            val res = friendsChatRepository.cancelFriendRequest(requestId)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "Outgoing request cancelled.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to cancel request."))
            }
        }
    }

    fun openConversationWithPeer(peer: PublicUserDirectory, onOpened: (String) -> Unit) {
        val me = inboxUiState.value.currentUserProfile ?: return
        viewModelScope.launch {
            statusAndError.value = Triple(true, null, null)
            val res = friendsChatRepository.openOrCreateConversation(me, peer)
            if (res.isSuccess) {
                val convoId = res.getOrThrow()
                activeConversationId.value = convoId
                statusAndError.value = Triple(false, null, null)
                onOpened(convoId)
            } else {
                statusAndError.value = Triple(false, null, readableError(res.exceptionOrNull(), "Unable to open conversation."))
            }
        }
    }

    fun sendQuickReply(
        conversation: ConversationDoc,
        text: String,
        onSent: () -> Unit = {}
    ) {
        val clean = text.trim()
        if (clean.isBlank() || conversation.id.isBlank()) return
        val peerUid = conversation.peerUid(currentUserId)
        val participants = conversation.participantUids.ifEmpty {
            if (peerUid.isNotBlank()) listOf(currentUserId, peerUid).sorted() else emptyList()
        }
        if (participants.size != 2) return
        if (peerUid.isNotBlank() && inboxUiState.value.blockedUsers.any { it.blockedUid == peerUid }) {
            statusAndError.update { Triple(false, null, "You blocked this user. Unblock to send a reply.") }
            return
        }
        viewModelScope.launch {
            if (peerUid.isNotBlank()) {
                val blockedByPeer = runCatching {
                    friendsChatRepository.observeIsBlockedByPeer(peerUid, currentUserId).first()
                }.getOrDefault(false)
                if (blockedByPeer) {
                    statusAndError.update { Triple(false, null, "You are unavailable to this user.") }
                    return@launch
                }
            }
            val res = friendsChatRepository.sendMessage(
                conversationId = conversation.id,
                participantUids = participants,
                text = clean
            )
            if (res.isSuccess) {
                statusAndError.update { Triple(false, "Reply sent.", null) }
                onSent()
            } else {
                statusAndError.update {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Failed to send reply."))
                }
            }
        }
    }

    fun setActiveConversation(conversationId: String?) {
        val previousConvoId = typingConversationId
        if (previousConvoId != null && previousConvoId != conversationId) {
            clearTypingStatus(previousConvoId)
        }
        val previousRecordingConvoId = recordingConversationId
        if (previousRecordingConvoId != null && previousRecordingConvoId != conversationId) {
            clearRecordingStatus(previousRecordingConvoId)
        }
        if (activeConversationId.value != null && activeConversationId.value != conversationId) {
            cancelAllLiveLocationJobs()
        }
        activeConversationId.value = conversationId
        replyingTo.value = null
        editingMessage.value = null
        composerText.value = ""
        pendingMedia.value = null
        mediaNotice.value = null
    }

    fun onComposerTextChange(value: String) {
        composerText.value = value
        scheduleTypingSync(value)
    }

    fun appendEmoji(emoji: String) {
        val updated = "${composerText.value}$emoji"
        composerText.value = updated
        scheduleTypingSync(updated)
    }

    fun clearTypingStatus(targetConversationId: String? = typingConversationId ?: activeConversationId.value) {
        typingSyncJob?.cancel()
        typingSyncJob = null
        val convoId = targetConversationId
        if (isTypingBroadcasted && !convoId.isNullOrBlank()) {
            isTypingBroadcasted = false
            typingConversationId = null
            lastTypingHeartbeatAtMs = 0L
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { friendsChatRepository.setTypingStatus(convoId, false) }
            }
        } else {
            isTypingBroadcasted = false
            typingConversationId = null
            lastTypingHeartbeatAtMs = 0L
        }
    }

    fun onVoiceRecordingStateChanged(isRecording: Boolean) {
        val convoId = activeConversationId.value
        val isBlocked = activeConversationState.value.isPeerBlocked || activeConversationState.value.isBlockedByPeer
        if (!isRecording || convoId.isNullOrBlank() || isBlocked) {
            clearRecordingStatus(recordingConversationId ?: convoId)
            return
        }
        recordingSyncJob?.cancel()
        isRecordingBroadcasted = true
        recordingConversationId = convoId
        recordingSyncJob = viewModelScope.launch {
            friendsChatRepository.setRecordingStatus(convoId, true)
            while (isRecordingBroadcasted && recordingConversationId == convoId) {
                delay(5_500L)
                if (!isRecordingBroadcasted || recordingConversationId != convoId) break
                friendsChatRepository.setRecordingStatus(convoId, true)
            }
        }
    }

    fun clearRecordingStatus(targetConversationId: String? = recordingConversationId ?: activeConversationId.value) {
        recordingSyncJob?.cancel()
        recordingSyncJob = null
        val convoId = targetConversationId
        if (isRecordingBroadcasted && !convoId.isNullOrBlank()) {
            isRecordingBroadcasted = false
            recordingConversationId = null
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching { friendsChatRepository.setRecordingStatus(convoId, false) }
            }
        } else {
            isRecordingBroadcasted = false
            recordingConversationId = null
        }
    }

    private fun scheduleTypingSync(currentText: String) {
        val convoId = activeConversationId.value
        val isBlocked = activeConversationState.value.isPeerBlocked || activeConversationState.value.isBlockedByPeer
        val isEditing = editingMessage.value != null
        if (convoId.isNullOrBlank() || isBlocked || isEditing || currentText.isBlank()) {
            clearTypingStatus(convoId)
            return
        }

        typingSyncJob?.cancel()
        typingSyncJob = viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val needsInitialBroadcast = !isTypingBroadcasted || typingConversationId != convoId
            if (needsInitialBroadcast) {
                delay(220L)
                isTypingBroadcasted = true
                typingConversationId = convoId
                lastTypingHeartbeatAtMs = System.currentTimeMillis()
                friendsChatRepository.setTypingStatus(convoId, true)
            } else if ((nowMs - lastTypingHeartbeatAtMs) >= 1_800L) {
                lastTypingHeartbeatAtMs = nowMs
                friendsChatRepository.setTypingStatus(convoId, true)
            }
            delay(3_000L)
            if (isTypingBroadcasted && typingConversationId == convoId) {
                isTypingBroadcasted = false
                typingConversationId = null
                lastTypingHeartbeatAtMs = 0L
                friendsChatRepository.setTypingStatus(convoId, false)
            }
        }
    }

    fun setReplyTarget(message: ChatMessageDoc?) {
        if (message != null) {
            editingMessage.value = null
        }
        replyingTo.value = message
    }

    fun startEditingMessage(message: ChatMessageDoc) {
        if (message.senderUid != currentUserId || message.isDeleted || message.text.isBlank()) return
        clearTypingStatus()
        replyingTo.value = null
        pendingMedia.value = null
        mediaNotice.value = null
        editingMessage.value = message
        composerText.value = message.text
    }

    fun cancelEditingMessage() {
        editingMessage.value = null
        composerText.value = ""
    }

    fun sendCurrentMessage(fontStyle: String = "default") {
        val convo = activeConversationState.value.conversation ?: return
        if (activeConversationState.value.isPeerBlocked) {
            statusAndError.update { Triple(false, null, "Unblock this user to send messages.") }
            return
        }
        if (activeConversationState.value.isBlockedByPeer) {
            statusAndError.update { Triple(false, null, "You are unavailable to this user.") }
            return
        }
        val text = composerText.value.trim()
        val editTarget = editingMessage.value
        if (editTarget != null) {
            if (text.isEmpty()) return
            viewModelScope.launch {
                isSendingMessage.value = true
                val res = friendsChatRepository.editMessage(
                    conversationId = convo.id,
                    messageId = editTarget.id,
                    newText = text
                )
                isSendingMessage.value = false
                if (res.isSuccess) {
                    editingMessage.value = null
                    composerText.value = ""
                } else {
                    statusAndError.update {
                        Triple(false, null, readableError(res.exceptionOrNull(), "Failed to edit message."))
                    }
                }
            }
            return
        }

        val media = pendingMedia.value
        if (text.isEmpty() && media == null) return

        typingSyncJob?.cancel()
        typingSyncJob = null
        isTypingBroadcasted = false
        typingConversationId = null
        lastTypingHeartbeatAtMs = 0L

        val reply = replyingTo.value
        viewModelScope.launch {
            isSendingMessage.value = true
            val res = if (media != null) {
                val appCtx = cachedAppContext
                if (appCtx == null) {
                    Result.failure(IllegalStateException("Select media attachment again before sending."))
                } else {
                    val safetyCheck = ChildSafetyGuard.inspectUriAndMetadata(
                        context = appCtx,
                        uri = media.uri,
                        displayName = media.displayName,
                        caption = text,
                        surfaceLabel = "chat ${media.kind.label.lowercase()}"
                    )
                    if (safetyCheck is ChildSafetyCheckResult.Flagged) {
                        SafetyAlertLogger.logSafetyAlert(
                            context = appCtx,
                            evidenceSummary = safetyCheck.evidenceSummary,
                            chatOrContextId = "chat:${convo.id}"
                        )
                        Result.failure(IllegalStateException(safetyCheck.reason))
                    } else {
                        when (val uploadResult = CloudinaryMediaUploader.uploadAttachment(appCtx, media)) {
                        is MediaUploadResult.Success -> {
                            friendsChatRepository.sendMessage(
                                conversationId = convo.id,
                                participantUids = convo.participantUids,
                                text = text,
                                messageType = media.kind.firestoreType,
                                mediaUrl = uploadResult.secureUrl,
                                mediaName = uploadResult.displayName,
                                mediaMimeType = media.mimeType,
                                mediaSizeBytes = uploadResult.bytes,
                                replyToMessageId = reply?.id,
                                replyPreviewText = reply?.text,
                                fontStyle = fontStyle
                            )
                        }
                        is MediaUploadResult.NotConfigured ->
                            Result.failure(IllegalStateException(uploadResult.message))
                        is MediaUploadResult.Failure ->
                            Result.failure(IllegalStateException(uploadResult.message))
                        }
                    }
                }
            } else {
                friendsChatRepository.sendMessage(
                    conversationId = convo.id,
                    participantUids = convo.participantUids,
                    text = text,
                    replyToMessageId = reply?.id,
                    replyPreviewText = reply?.text,
                    fontStyle = fontStyle
                )
            }
            isSendingMessage.value = false
            if (res.isSuccess) {
                composerText.value = ""
                replyingTo.value = null
                pendingMedia.value = null
                mediaNotice.value = null
            } else {
                statusAndError.update { Triple(false, null, readableError(res.exceptionOrNull(), "Failed to send message.")) }
            }
        }
    }

    fun deleteOwnMessage(conversationId: String, messageId: String) {
        deleteMessageForEveryone(conversationId, messageId)
    }

    fun deleteMessageForMe(conversationId: String, messageId: String) {
        viewModelScope.launch {
            val res = friendsChatRepository.deleteMessageForMe(conversationId, messageId)
            if (replyingTo.value?.id == messageId) {
                replyingTo.value = null
            }
            if (editingMessage.value?.id == messageId) {
                cancelEditingMessage()
            }
            statusAndError.update {
                if (res.isSuccess) {
                    Triple(false, "Message deleted for you.", null)
                } else {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Unable to delete message for you."))
                }
            }
        }
    }

    fun deleteMessageForEveryone(conversationId: String, messageId: String) {
        viewModelScope.launch {
            val res = friendsChatRepository.deleteMessageForEveryone(conversationId, messageId)
            if (replyingTo.value?.id == messageId) {
                replyingTo.value = null
            }
            if (editingMessage.value?.id == messageId) {
                cancelEditingMessage()
            }
            statusAndError.update {
                if (res.isSuccess) {
                    Triple(false, "Message deleted for everyone.", null)
                } else {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Unable to delete message for everyone."))
                }
            }
        }
    }

    fun toggleMessageReaction(conversationId: String, message: ChatMessageDoc, emoji: String) {
        viewModelScope.launch {
            val res = friendsChatRepository.toggleMessageReaction(conversationId, message, emoji)
            if (res.isFailure) {
                statusAndError.update {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Unable to update reaction."))
                }
            }
        }
    }

    fun toggleMessageSaved(conversationId: String, message: ChatMessageDoc) {
        val willSave = currentUserId !in message.savedBy
        viewModelScope.launch {
            val res = friendsChatRepository.toggleMessageSaved(conversationId, message)
            statusAndError.update {
                if (res.isSuccess) {
                    Triple(false, if (willSave) "Saved in Chat" else "Removed from Saved", null)
                } else {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Unable to update saved state."))
                }
            }
        }
    }

    fun forwardMessage(message: ChatMessageDoc, target: ForwardTargetOption) {
        if (target.conversationId.isBlank() || target.peerUid.isBlank()) return
        val participants = listOf(currentUserId, target.peerUid).sorted()
        val forwardedText = if (message.messageType == "voice_note") "Voice note" else message.text
        viewModelScope.launch {
            isSendingMessage.value = true
            val res = friendsChatRepository.sendMessage(
                conversationId = target.conversationId,
                participantUids = participants,
                text = forwardedText,
                messageType = message.messageType,
                mediaUrl = message.mediaUrl,
                mediaName = message.mediaName,
                mediaMimeType = message.mediaMimeType,
                mediaSizeBytes = message.mediaSizeBytes,
                fontStyle = message.fontStyle
            )
            isSendingMessage.value = false
            statusAndError.update {
                if (res.isSuccess) {
                    Triple(false, "Forwarded to ${target.peerName}", null)
                } else {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Unable to forward message."))
                }
            }
        }
    }

    fun sendVoiceNote(context: Context, uri: Uri) {
        val convo = activeConversationState.value.conversation ?: return
        if (activeConversationState.value.isPeerBlocked) {
            statusAndError.update { Triple(false, null, "Unblock this user to send voice notes.") }
            return
        }
        if (activeConversationState.value.isBlockedByPeer) {
            statusAndError.update { Triple(false, null, "You are unavailable to this user.") }
            return
        }
        val validation = MediaValidationHelper.validateUri(context, uri, ChatMediaKind.VOICE_NOTE)
        if (validation is MediaValidationResult.Invalid) {
            statusAndError.update { Triple(false, null, validation.reason) }
            return
        }
        val attachment = (validation as MediaValidationResult.Valid).attachment
        val reply = replyingTo.value
        clearTypingStatus(convo.id)
        recordingSyncJob?.cancel()
        recordingSyncJob = null
        isRecordingBroadcasted = false
        recordingConversationId = null
        viewModelScope.launch {
            isSendingMessage.value = true
            val safetyCheck = ChildSafetyGuard.inspectUriAndMetadata(
                context = context.applicationContext,
                uri = attachment.uri,
                displayName = attachment.displayName,
                caption = null,
                surfaceLabel = "voice note"
            )
            if (safetyCheck is ChildSafetyCheckResult.Flagged) {
                SafetyAlertLogger.logSafetyAlert(
                    context = context.applicationContext,
                    evidenceSummary = safetyCheck.evidenceSummary,
                    chatOrContextId = "chat:${convo.id}"
                )
                isSendingMessage.value = false
                statusAndError.update { Triple(false, null, safetyCheck.reason) }
                return@launch
            }
            val res = when (val uploadResult = CloudinaryMediaUploader.uploadAttachment(context.applicationContext, attachment)) {
                is MediaUploadResult.Success -> {
                    friendsChatRepository.sendMessage(
                        conversationId = convo.id,
                        participantUids = convo.participantUids,
                        text = "Voice note",
                        messageType = ChatMediaKind.VOICE_NOTE.firestoreType,
                        mediaUrl = uploadResult.secureUrl,
                        mediaName = "voice_note",
                        mediaMimeType = attachment.mimeType,
                        mediaSizeBytes = uploadResult.bytes,
                        replyToMessageId = reply?.id,
                        replyPreviewText = reply?.text
                    )
                }
                is MediaUploadResult.NotConfigured -> Result.failure(IllegalStateException(uploadResult.message))
                is MediaUploadResult.Failure -> Result.failure(IllegalStateException(uploadResult.message))
            }
            isSendingMessage.value = false
            if (res.isSuccess) {
                replyingTo.value = null
            } else {
                statusAndError.update {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Failed to send voice note."))
                }
            }
        }
    }

    fun clearChatForUser(conversationId: String) {
        viewModelScope.launch {
            statusAndError.update { Triple(true, null, null) }
            val res = friendsChatRepository.clearChatForUser(conversationId)
            if (res.isSuccess) {
                replyingTo.value = null
                editingMessage.value = null
                composerText.value = ""
                statusAndError.value = Triple(false, "Chat cleared for you.", null)
            } else {
                statusAndError.value = Triple(false, null, readableError(res.exceptionOrNull(), "Unable to clear chat."))
            }
        }
    }

    fun temporaryDeleteChat(conversationId: String) {
        viewModelScope.launch {
            statusAndError.update { Triple(true, null, null) }
            val res = friendsChatRepository.temporaryDeleteChat(conversationId)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "Chat deleted from Inbox. It will reappear if a new message arrives.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Unable to delete chat."))
            }
        }
    }

    fun toggleMuteConversation(conversation: ConversationDoc) {
        val currentlyMuted = conversation.isMutedBy(currentUserId)
        viewModelScope.launch {
            val res = friendsChatRepository.toggleMuteConversation(conversation, !currentlyMuted)
            statusAndError.value = if (res.isSuccess) {
                Triple(
                    false,
                    if (!currentlyMuted) "Conversation muted." else "Conversation unmuted.",
                    null
                )
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to update mute preference."))
            }
        }
    }

    fun toggleArchiveConversation(conversation: ConversationDoc, archive: Boolean? = null) {
        val targetArchive = archive ?: !conversation.isArchivedBy(currentUserId)
        viewModelScope.launch {
            val res = friendsChatRepository.toggleArchiveConversation(conversation, targetArchive)
            statusAndError.value = if (res.isSuccess) {
                Triple(
                    false,
                    if (targetArchive) "Chat moved to Archived." else "Chat restored to Inbox.",
                    null
                )
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to update archive status."))
            }
        }
    }

    fun toggleLockConversation(conversation: ConversationDoc, lock: Boolean? = null) {
        val targetLock = lock ?: !conversation.isLockedBy(currentUserId)
        viewModelScope.launch {
            val res = friendsChatRepository.toggleLockConversation(conversation, targetLock)
            statusAndError.value = if (res.isSuccess) {
                Triple(
                    false,
                    if (targetLock) "Chat moved to Locked Chats." else "Chat unlocked.",
                    null
                )
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to update chat lock."))
            }
        }
    }

    fun blockUser(blockedUid: String, reason: String?) {
        viewModelScope.launch {
            val res = friendsChatRepository.blockUser(blockedUid, reason)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "User blocked and removed from friends.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to block user."))
            }
        }
    }

    fun unblockUser(blockedUid: String) {
        viewModelScope.launch {
            val res = friendsChatRepository.unblockUser(blockedUid)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "User unblocked. You can send a friend request anytime.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to unblock user."))
            }
        }
    }

    fun deleteCallHistoryEntry(callId: String) {
        viewModelScope.launch {
            friendsChatRepository.deleteCallHistoryEntry(callId)
        }
    }

    fun clearCallHistoryEntries(callIds: List<String>) {
        if (callIds.isEmpty()) return
        viewModelScope.launch {
            friendsChatRepository.clearCallHistoryEntries(callIds)
        }
    }

    fun unfriendPeer(peerUid: String, peerName: String) {
        viewModelScope.launch {
            statusAndError.update { Triple(true, null, null) }
            val res = friendsChatRepository.unfriendPeer(peerUid)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "Removed $peerName from friends.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to remove friend."))
            }
        }
    }

    fun sendLocationMessage(
        context: Context,
        location: ResolvedDeviceLocation,
        isLiveLocation: Boolean,
        liveLocationDurationMinutes: Int?
    ) {
        val convo = activeConversationState.value.conversation ?: return
        if (activeConversationState.value.isPeerBlocked) {
            statusAndError.update { Triple(false, null, "Unblock this user to share location.") }
            return
        }
        if (activeConversationState.value.isBlockedByPeer) {
            statusAndError.update { Triple(false, null, "You are unavailable to this user.") }
            return
        }
        val appCtx = context.applicationContext
        cachedAppContext = appCtx
        val reply = replyingTo.value
        val durationMins = (liveLocationDurationMinutes ?: 15).coerceIn(1, 480)
        clearTypingStatus(convo.id)

        viewModelScope.launch {
            isSendingMessage.value = true
            val res = friendsChatRepository.sendLocationMessage(
                conversationId = convo.id,
                participantUids = convo.participantUids,
                latitude = location.latitude,
                longitude = location.longitude,
                label = location.label,
                isLiveLocation = isLiveLocation,
                liveLocationDurationMinutes = if (isLiveLocation) durationMins else null,
                replyToMessageId = reply?.id,
                replyPreviewText = reply?.text
            )
            isSendingMessage.value = false
            if (res.isSuccess) {
                replyingTo.value = null
                val createdMsgId = res.getOrThrow()
                if (isLiveLocation) {
                    val expiresAtMs = System.currentTimeMillis() + durationMins * 60_000L
                    startLiveLocationUpdatesLoop(
                        context = appCtx,
                        conversationId = convo.id,
                        messageId = createdMsgId,
                        expiresAtMs = expiresAtMs
                    )
                }
                statusAndError.update {
                    Triple(
                        false,
                        if (isLiveLocation) "Live location sharing started ($durationMins min)" else "Current location shared",
                        null
                    )
                }
            } else {
                statusAndError.update {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Unable to share location."))
                }
            }
        }
    }

    fun stopLiveLocation(conversationId: String, messageId: String) {
        liveLocationJobs.remove(messageId)?.cancel()
        viewModelScope.launch {
            val res = friendsChatRepository.stopLiveLocation(conversationId, messageId)
            statusAndError.update {
                if (res.isSuccess) {
                    Triple(false, "Live location sharing stopped.", null)
                } else {
                    Triple(false, null, readableError(res.exceptionOrNull(), "Unable to stop live location."))
                }
            }
        }
    }

    private fun startLiveLocationUpdatesLoop(
        context: Context,
        conversationId: String,
        messageId: String,
        expiresAtMs: Long
    ) {
        liveLocationJobs.remove(messageId)?.cancel()
        liveLocationJobs[messageId] = viewModelScope.launch {
            try {
                while (isActive && System.currentTimeMillis() < expiresAtMs) {
                    delay(15_000L)
                    if (!isActive || System.currentTimeMillis() >= expiresAtMs) break
                    val updated = StudyVerseLocationHelper.fetchCurrentLocation(context).getOrNull()
                    if (updated != null) {
                        friendsChatRepository.updateLiveLocation(
                            conversationId = conversationId,
                            messageId = messageId,
                            latitude = updated.latitude,
                            longitude = updated.longitude,
                            label = updated.label
                        )
                    }
                }
                if (System.currentTimeMillis() >= expiresAtMs) {
                    friendsChatRepository.stopLiveLocation(conversationId, messageId)
                }
            } finally {
                liveLocationJobs.remove(messageId)
            }
        }
    }

    private fun cancelAllLiveLocationJobs() {
        liveLocationJobs.values.forEach { it.cancel() }
        liveLocationJobs.clear()
    }

    fun reportUser(reportedUid: String, reason: String, details: String) {
        viewModelScope.launch {
            val res = friendsChatRepository.reportUser(reportedUid, reason, details)
            statusAndError.value = if (res.isSuccess) {
                Triple(false, "Safety report submitted securely.", null)
            } else {
                Triple(false, null, readableError(res.exceptionOrNull(), "Failed to submit report."))
            }
        }
    }

    fun validateMediaSelection(context: Context, uri: Uri, kind: ChatMediaKind) {
        cachedAppContext = context.applicationContext
        when (val result = MediaValidationHelper.validateUri(context, uri, kind)) {
            is MediaValidationResult.Valid -> {
                pendingMedia.value = result.attachment
                mediaNotice.value = if (CloudinaryConfig.isConfigured()) {
                    "${result.attachment.kind.label} ready — tap Send."
                } else {
                    "Configure media upload keys in Secrets panel to send attachments."
                }
            }
            is MediaValidationResult.Invalid -> {
                pendingMedia.value = null
                mediaNotice.value = result.reason
            }
        }
    }

    fun clearPendingMedia() {
        pendingMedia.value = null
        mediaNotice.value = null
    }

    fun dismissMessages() {
        statusAndError.update { Triple(it.first, null, null) }
    }

    suspend fun saveUserNote(
        authorName: String,
        authorPhotoUrl: String?,
        noteText: String,
        songTitle: String?,
        songArtist: String?,
        audioUrl: String?,
        clipStartMs: Long,
        durationSeconds: Int
    ): Result<Unit> {
        val currentState = inboxUiState.value
        val blocked = currentState.blockedUsers.map { it.blockedUid }.toSet()
        val recipientFriendUids = currentState.friendships.mapNotNull { fs ->
            when (currentUserId) {
                fs.userAUid -> fs.userBUid
                fs.userBUid -> fs.userAUid
                else -> null
            }
        }.filter { it.isNotBlank() && it != currentUserId && it !in blocked }.distinct()

        val resolvedName = authorName.trim().ifBlank {
            currentState.currentUserProfile?.displayName.orEmpty()
        }
        val resolvedAvatar = authorPhotoUrl?.takeIf { it.isNotBlank() }
            ?: currentState.currentUserProfile?.photoUrl

        return friendsChatRepository.saveUserNote(
            authorName = resolvedName,
            authorPhotoUrl = resolvedAvatar,
            noteText = noteText,
            songTitle = songTitle,
            songArtist = songArtist,
            audioUrl = audioUrl,
            clipStartMs = clipStartMs,
            durationSeconds = durationSeconds,
            recipientFriendUids = recipientFriendUids
        )
    }

    suspend fun deleteUserNote(): Result<Unit> {
        return friendsChatRepository.deleteUserNote()
    }

    fun dismissNoteAlert() {
        latestNoteAlert.value = null
    }

    override fun onCleared() {
        cancelAllLiveLocationJobs()
        clearTypingStatus()
        clearRecordingStatus()
        cleanupCallResources()
        super.onCleared()
    }

    private fun readableError(error: Throwable?, fallback: String): String {
        return error?.extractReadableFirestoreMessage(fallback) ?: fallback
    }

    private fun unwrapAndLogError(op: String, error: Throwable) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        Log.w(TAG, "Error in $op", fsErr ?: error)
    }

    companion object {
        private const val TAG = "FriendsViewModel"

        fun factory(
            currentUserId: String,
            userProfileRepository: UserProfileRepository,
            friendsChatRepository: FriendsAndChatRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return FriendsViewModel(
                    currentUserId = currentUserId,
                    userProfileRepository = userProfileRepository,
                    friendsChatRepository = friendsChatRepository
                ) as T
            }
        }
    }
}
