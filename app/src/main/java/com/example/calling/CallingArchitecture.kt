package com.example.calling

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.projection.MediaProjection
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.extractReadableFirestoreMessage
import com.example.data.firebase.handleFirestoreError
import com.example.notifications.ensureFirestoreOfflinePersistence
import com.example.ui.viewmodel.ActiveCallUiState
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraEnumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpSender
import org.webrtc.RtpTransceiver
import org.webrtc.ScreenCapturerAndroid
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class CallMediaType(val label: String) {
    AUDIO("Audio Call"),
    VIDEO("Video Call")
}

enum class CallLifecycleState {
    IDLE,
    OUTGOING_CALLING,
    OUTGOING_RINGING,
    INCOMING_RINGING,
    CONNECTED,
    ENDED,
    MISSED
}

enum class CallAudioRoute(val label: String) {
    EARPIECE("Earpiece"),
    SPEAKER("Speaker"),
    BLUETOOTH("Bluetooth")
}

data class CallAudioStateSnapshot(
    val route: CallAudioRoute = CallAudioRoute.EARPIECE,
    val isBluetoothConnected: Boolean = false,
    val bluetoothDeviceName: String? = null
)

data class CallControlState(
    val isMuted: Boolean = false,
    val isCameraEnabled: Boolean = true,
    val isSpeakerEnabled: Boolean = false,
    val isFrontCamera: Boolean = true,
    val isScreenSharing: Boolean = false,
    val audioRoute: CallAudioRoute = CallAudioRoute.EARPIECE,
    val isBluetoothConnected: Boolean = false,
    val bluetoothDeviceName: String? = null
)

data class WebRtcInfrastructureRequirement(
    val component: String,
    val purpose: String,
    val quotaOrCostNote: String
)

object WebRtcIceConfig {
    private val PUBLIC_STUN_URLS = listOf(
        "stun:stun.l.google.com:19302",
        "stun:stun1.l.google.com:19302",
        "stun:stun2.l.google.com:19302",
        "stun:stun.relay.metered.ca:80"
    )

    private val FALLBACK_OPENRELAY_TURN_URLS = listOf(
        "turn:a.relay.metered.ca:80",
        "turn:a.relay.metered.ca:80?transport=tcp",
        "turn:a.relay.metered.ca:443",
        "turn:a.relay.metered.ca:443?transport=tcp",
        "turns:a.relay.metered.ca:443?transport=tcp",
        "turn:openrelay.metered.ca:80",
        "turn:openrelay.metered.ca:80?transport=tcp",
        "turn:openrelay.metered.ca:443",
        "turn:openrelay.metered.ca:443?transport=tcp",
        "turns:openrelay.metered.ca:443?transport=tcp"
    )
    private const val FALLBACK_OPENRELAY_USER = "openrelayproject"
    private const val FALLBACK_OPENRELAY_CRED = "openrelayproject"

    private const val PLACEHOLDER_URL = "WEBRTC_TURN_URL_PLACEHOLDER"
    private const val PLACEHOLDER_USER = "WEBRTC_TURN_USERNAME_PLACEHOLDER"
    private const val PLACEHOLDER_CRED = "WEBRTC_TURN_CREDENTIAL_PLACEHOLDER"

    val turnUrl: String
        get() = BuildConfig.WEBRTC_TURN_URL.trim().takeUnless { it == PLACEHOLDER_URL }.orEmpty()

    val turnUsername: String
        get() = BuildConfig.WEBRTC_TURN_USERNAME.trim().takeUnless { it == PLACEHOLDER_USER }.orEmpty()

    val turnCredential: String
        get() = BuildConfig.WEBRTC_TURN_CREDENTIAL.trim().takeUnless { it == PLACEHOLDER_CRED }.orEmpty()

    fun isTurnConfigured(): Boolean {
        return turnUrl.isNotBlank() &&
            turnUsername.isNotBlank() &&
            turnCredential.isNotBlank() &&
            (turnUrl.startsWith("turn:") || turnUrl.startsWith("turns:"))
    }

    fun buildIceServers(): List<PeerConnection.IceServer> = buildList {
        PUBLIC_STUN_URLS.forEach { stun ->
            add(PeerConnection.IceServer.builder(stun).createIceServer())
        }
        if (isTurnConfigured()) {
            add(
                PeerConnection.IceServer.builder(turnUrl)
                    .setUsername(turnUsername)
                    .setPassword(turnCredential)
                    .createIceServer()
            )
        }
        FALLBACK_OPENRELAY_TURN_URLS.forEach { fallbackTurn ->
            add(
                PeerConnection.IceServer.builder(fallbackTurn)
                    .setUsername(FALLBACK_OPENRELAY_USER)
                    .setPassword(FALLBACK_OPENRELAY_CRED)
                    .createIceServer()
            )
        }
    }
}

object StudyVerseCallingArchitecture {
    val requiredInfrastructure: List<WebRtcInfrastructureRequirement>
        get() = listOf(
            WebRtcInfrastructureRequirement(
                component = "WebRTC Android SDK (io.getstream:stream-webrtc-android)",
                purpose = "Live PeerConnection, local/remote audio & video MediaStreams, AEC/NS.",
                quotaOrCostNote = "Connected — open-source org.webrtc SDK with zero per-minute fees."
            ),
            WebRtcInfrastructureRequirement(
                component = "Signaling Channel (Cloud Firestore /calls)",
                purpose = "Real-time exchange of SDP Offer/Answer and trickle ICE candidates.",
                quotaOrCostNote = "Connected — Spark free tier (~5–15 small reads/writes per call)."
            ),
            WebRtcInfrastructureRequirement(
                component = "Google Public STUN Servers",
                purpose = "Discover public IP/port mapping across Wi-Fi & standard NAT routers.",
                quotaOrCostNote = "Connected — stun:stun.l.google.com:19302 (zero cost)."
            ),
            WebRtcInfrastructureRequirement(
                component = "Optional Free TURN Relay (Metered.ca)",
                purpose = "Relay encrypted media when strict carrier-grade symmetric NAT blocks P2P.",
                quotaOrCostNote = if (WebRtcIceConfig.isTurnConfigured()) {
                    "Configured via Secrets panel (${WebRtcIceConfig.turnUrl})."
                } else {
                    "Optional — add WEBRTC_TURN_URL, WEBRTC_TURN_USERNAME, and WEBRTC_TURN_CREDENTIAL in AI Studio Secrets for strict cellular NATs."
                }
            )
        )
}

@IgnoreExtraProperties
data class CallSessionDoc(
    @DocumentId val id: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val calleeUid: String = "",
    val calleeName: String = "",
    val participantUids: List<String> = emptyList(),
    val conversationId: String = "",
    val callType: String = CallMediaType.AUDIO.name,
    val status: String = STATUS_CALLING,
    val offerSdp: String? = null,
    val offerType: String? = null,
    val answerSdp: String? = null,
    val answerType: String? = null,
    val callerCameraEnabled: Boolean = true,
    val calleeCameraEnabled: Boolean = true,
    val callerMuted: Boolean = false,
    val calleeMuted: Boolean = false,
    val endedByUid: String? = null,
    val videoSwitchRequestedBy: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolveMediaType(): CallMediaType =
        runCatching { CallMediaType.valueOf(callType) }.getOrDefault(CallMediaType.AUDIO)

    companion object {
        const val STATUS_CALLING = "calling"
        const val STATUS_RINGING = "ringing"
        const val STATUS_ACCEPTED = "accepted"
        const val STATUS_DECLINED = "declined"
        const val STATUS_ENDED = "ended"
        const val STATUS_MISSED = "missed"
    }
}

@IgnoreExtraProperties
data class IceCandidateDoc(
    @DocumentId val id: String = "",
    val callId: String = "",
    val senderUid: String = "",
    val participantUids: List<String> = emptyList(),
    val sdpMid: String = "",
    val sdpMLineIndex: Long = 0L,
    val candidate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

class FirestoreCallSignaling(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    fun observeIncomingCalls(uid: String?): Flow<List<CallSessionDoc>> {
        if (uid.isNullOrBlank() || auth.currentUser?.uid != uid) {
            return flowOf(emptyList())
        }
        return db.collection(CALLS_COLLECTION)
            .whereArrayContains("participantUids", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        CallSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.filter { call ->
                    call.calleeUid == uid &&
                        (call.status == CallSessionDoc.STATUS_CALLING ||
                            call.status == CallSessionDoc.STATUS_RINGING)
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val toLog = fsErr ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == uid) {
                    handleFirestoreError(toLog, OperationType.LIST, CALLS_COLLECTION)
                    Log.w(TAG, "observeIncomingCalls failed", toLog)
                }
                emit(emptyList())
            }
    }

    fun observeCallSession(callId: String): Flow<CallSessionDoc?> {
        if (callId.isBlank()) return flowOf(null)
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return docRef.snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(
                        CallSessionDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val toLog = fsErr ?: (error as? Exception)
                if (toLog != null) {
                    handleFirestoreError(toLog, OperationType.GET, docRef.path)
                    Log.w(TAG, "observeCallSession failed", toLog)
                }
                emit(null)
            }
    }

    fun observeRemoteCandidates(callId: String, myUid: String): Flow<List<IceCandidateDoc>> {
        if (callId.isBlank() || myUid.isBlank()) return flowOf(emptyList())
        val path = "$CALLS_COLLECTION/$callId/$CANDIDATES_SUBCOLLECTION"
        return db.collection(CALLS_COLLECTION)
            .document(callId)
            .collection(CANDIDATES_SUBCOLLECTION)
            .whereArrayContains("participantUids", myUid)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(
                        IceCandidateDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }.filter { it.senderUid != myUid }
            }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val toLog = fsErr ?: (error as? Exception)
                if (toLog != null) {
                    handleFirestoreError(toLog, OperationType.LIST, path)
                    Log.w(TAG, "observeRemoteCandidates failed", toLog)
                }
                emit(emptyList())
            }
    }

    suspend fun createOutgoingCall(
        callerName: String,
        calleeUid: String,
        calleeName: String,
        conversationId: String,
        callType: CallMediaType,
        offerSdp: String? = null
    ): Result<String> {
        val currentUid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Sign in with Google to place calls."))
        if (calleeUid.isBlank() || calleeUid == currentUid) {
            return Result.failure(IllegalArgumentException("Invalid call recipient."))
        }
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        val participants = listOf(currentUid, calleeUid).sorted()
        val payload = hashMapOf<String, Any>(
            "callerUid" to currentUid,
            "callerName" to callerName.trim().take(80).ifBlank { "StudyVerse Learner" },
            "calleeUid" to calleeUid,
            "calleeName" to calleeName.trim().take(80).ifBlank { "Study Peer" },
            "participantUids" to participants,
            "conversationId" to conversationId.trim().take(128),
            "callType" to callType.name,
            "status" to CallSessionDoc.STATUS_CALLING,
            "callerCameraEnabled" to (callType == CallMediaType.VIDEO),
            "calleeCameraEnabled" to (callType == CallMediaType.VIDEO),
            "callerMuted" to false,
            "calleeMuted" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!offerSdp.isNullOrBlank()) {
            payload["offerSdp"] = offerSdp.take(32_768)
            payload["offerType"] = "offer"
        }
        return try {
            docRef.set(payload).await()
            Result.success(callId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishOffer(callId: String, offerSdp: String): Result<Unit> {
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    "offerSdp" to offerSdp.take(32_768),
                    "offerType" to "offer",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun acknowledgeIncomingCallRinging(callId: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User is not signed in."))
        if (callId.isBlank()) return Result.success(Unit)
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                val currentStatus = snap.getString("status")
                val calleeUid = snap.getString("calleeUid")
                if (snap.exists() &&
                    calleeUid == uid &&
                    currentStatus == CallSessionDoc.STATUS_CALLING
                ) {
                    tx.update(
                        docRef,
                        mapOf(
                            "status" to CallSessionDoc.STATUS_RINGING,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun acceptCallAndPublishAnswer(
        callId: String,
        answerSdp: String? = null
    ): Result<Unit> {
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        val updates = hashMapOf<String, Any>(
            "status" to CallSessionDoc.STATUS_ACCEPTED,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!answerSdp.isNullOrBlank()) {
            updates["answerSdp"] = answerSdp.take(32_768)
            updates["answerType"] = "answer"
        }
        return try {
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun publishAnswer(callId: String, answerSdp: String): Result<Unit> {
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    "answerSdp" to answerSdp.take(32_768),
                    "answerType" to "answer",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMuteState(
        callId: String,
        isCaller: Boolean,
        muted: Boolean
    ): Result<Unit> {
        if (callId.isBlank() || auth.currentUser == null) return Result.success(Unit)
        val fieldName = if (isCaller) "callerMuted" else "calleeMuted"
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    fieldName to muted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCameraEnabled(
        callId: String,
        isCaller: Boolean,
        enabled: Boolean
    ): Result<Unit> {
        if (callId.isBlank() || auth.currentUser == null) return Result.success(Unit)
        val fieldName = if (isCaller) "callerCameraEnabled" else "calleeCameraEnabled"
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    fieldName to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun upgradeRingingCallToVideo(
        callId: String,
        offerSdp: String?
    ): Result<Unit> {
        if (callId.isBlank() || auth.currentUser == null) return Result.success(Unit)
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        val updates = hashMapOf<String, Any>(
            "callType" to CallMediaType.VIDEO.name,
            "callerCameraEnabled" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!offerSdp.isNullOrBlank()) {
            updates["offerSdp"] = offerSdp.take(32_768)
            updates["offerType"] = "offer"
        }
        return try {
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun requestVideoSwitch(
        callId: String,
        isCaller: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User is not signed in."))
        if (callId.isBlank()) return Result.success(Unit)
        val cameraField = if (isCaller) "callerCameraEnabled" else "calleeCameraEnabled"
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    "videoSwitchRequestedBy" to uid,
                    cameraField to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun acceptVideoSwitch(
        callId: String,
        isCaller: Boolean
    ): Result<Unit> {
        if (callId.isBlank() || auth.currentUser == null) return Result.success(Unit)
        val cameraField = if (isCaller) "callerCameraEnabled" else "calleeCameraEnabled"
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    "callType" to CallMediaType.VIDEO.name,
                    cameraField to true,
                    "videoSwitchRequestedBy" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun declineVideoSwitch(
        callId: String,
        isCaller: Boolean
    ): Result<Unit> {
        if (callId.isBlank() || auth.currentUser == null) return Result.success(Unit)
        val cameraField = if (isCaller) "callerCameraEnabled" else "calleeCameraEnabled"
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    cameraField to false,
                    "videoSwitchRequestedBy" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun cancelVideoSwitchRequest(
        callId: String,
        isCaller: Boolean
    ): Result<Unit> {
        if (callId.isBlank() || auth.currentUser == null) return Result.success(Unit)
        val cameraField = if (isCaller) "callerCameraEnabled" else "calleeCameraEnabled"
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    cameraField to false,
                    "videoSwitchRequestedBy" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun declineCall(callId: String): Result<Unit> =
        updateTerminalStatus(callId, CallSessionDoc.STATUS_DECLINED)

    suspend fun markCallMissed(callId: String): Result<Unit> =
        updateTerminalStatus(callId, CallSessionDoc.STATUS_MISSED)

    suspend fun endCall(callId: String): Result<Unit> =
        updateTerminalStatus(callId, CallSessionDoc.STATUS_ENDED)

    private suspend fun updateTerminalStatus(callId: String, status: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User is not signed in."))
        if (callId.isBlank()) return Result.success(Unit)
        val docRef = db.collection(CALLS_COLLECTION).document(callId)
        return try {
            docRef.update(
                mapOf(
                    "status" to status,
                    "endedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendIceCandidate(
        callId: String,
        participantUids: List<String>,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String
    ): Result<String> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User is not signed in."))
        val candId = "ice_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val docRef = db.collection(CALLS_COLLECTION)
            .document(callId)
            .collection(CANDIDATES_SUBCOLLECTION)
            .document(candId)
        val payload = mapOf(
            "callId" to callId,
            "senderUid" to uid,
            "participantUids" to participantUids,
            "sdpMid" to sdpMid.take(64),
            "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
            "candidate" to candidate.take(2048),
            "createdAt" to FieldValue.serverTimestamp()
        )
        return try {
            docRef.set(payload).await()
            Result.success(candId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun isCalleeLikelyOffline(calleeUid: String): Boolean {
        if (calleeUid.isBlank() || auth.currentUser == null) return false
        return withTimeoutOrNull(2_000L) {
            runCatching {
                val snap = db.collection("user_directory").document(calleeUid).get().await()
                if (!snap.exists()) return@runCatching false
                val showOnline = snap.getBoolean("showOnlineStatus") ?: true
                if (!showOnline) return@runCatching false
                val isOnline = snap.getBoolean("isOnline") ?: false
                if (isOnline) return@runCatching false
                val lastActivityMs = (snap.getTimestamp("updatedAt")
                    ?: snap.getTimestamp("lastSeenAt"))?.toDate()?.time ?: 0L
                lastActivityMs == 0L || (System.currentTimeMillis() - lastActivityMs) > 90_000L
            }.getOrDefault(false)
        } ?: false
    }

    companion object {
        private const val TAG = "FirestoreCallSignaling"
        private const val CALLS_COLLECTION = "calls"
        private const val CANDIDATES_SUBCOLLECTION = "candidates"

        fun fromContext(context: Context): FirestoreCallSignaling {
            val appCtx = context.applicationContext
            val db = FirebaseFirestore.getInstance(appCtx.getString(R.string.firestore_database_id))
            ensureFirestoreOfflinePersistence(db)
            return FirestoreCallSignaling(db = db, auth = Firebase.auth)
        }
    }
}

class StudyVerseWebRtcEngine(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var previousSpeakerState: Boolean = false
    private var defaultNonBluetoothRoute: CallAudioRoute = CallAudioRoute.EARPIECE
    private var currentAudioRoute: CallAudioRoute = CallAudioRoute.EARPIECE
    private val knownBluetoothDeviceIds = mutableSetOf<Int>()
    private var audioDeviceCallback: AudioDeviceCallback? = null
    private var communicationDeviceChangedListener: Any? = null
    private var scoStateReceiver: BroadcastReceiver? = null
    private var bluetoothRetryRunnable: Runnable? = null

    private val _audioState = MutableStateFlow(CallAudioStateSnapshot())
    val audioState: StateFlow<CallAudioStateSnapshot> = _audioState.asStateFlow()

    val eglBase: EglBase = EglBase.create()

    private val factory: PeerConnectionFactory
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var cameraVideoTrack: VideoTrack? = null
    private var localVideoSender: RtpSender? = null

    private var screenCapturer: ScreenCapturerAndroid? = null
    private var screenSurfaceTextureHelper: SurfaceTextureHelper? = null
    private var screenVideoSource: VideoSource? = null
    private var screenVideoTrack: VideoTrack? = null
    private var isScreenSharingActive = false

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val remoteVideoTrack: StateFlow<VideoTrack?> = _remoteVideoTrack.asStateFlow()

    private var isFrontCamera = true
    private var isReleased = false
    private var hasRemoteDescription = false
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()

    init {
        ensureFactoryInitialized(appContext)
        val encoderFactory = DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true)
        val decoderFactory = DefaultVideoDecoderFactory(eglBase.eglBaseContext)
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(encoderFactory)
            .setVideoDecoderFactory(decoderFactory)
            .createPeerConnectionFactory()
    }

    fun startPeerConnection(
        callType: CallMediaType,
        onLocalIceCandidate: (IceCandidate) -> Unit,
        onIceConnectionChanged: (PeerConnection.IceConnectionState) -> Unit
    ) {
        if (isReleased) return
        configureCallAudioMode()
        synchronized(pendingRemoteCandidates) {
            hasRemoteDescription = false
            pendingRemoteCandidates.clear()
        }

        val rtcConfig = PeerConnection.RTCConfiguration(WebRtcIceConfig.buildIceServers()).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
            rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
            tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
            iceTransportsType = PeerConnection.IceTransportsType.ALL
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            iceCandidatePoolSize = 10
        }

        val pc = factory.createPeerConnection(
            rtcConfig,
            object : PeerConnection.Observer {
                override fun onSignalingChange(newState: PeerConnection.SignalingState?) = Unit
                override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                    if (newState != null) onIceConnectionChanged(newState)
                }
                override fun onIceConnectionReceivingChange(receiving: Boolean) = Unit
                override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) = Unit
                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (candidate != null) onLocalIceCandidate(candidate)
                }
                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) = Unit
                override fun onAddStream(stream: MediaStream?) {
                    val video = stream?.videoTracks?.firstOrNull()
                    if (video != null) {
                        video.setEnabled(true)
                        _remoteVideoTrack.value = video
                    }
                }
                override fun onRemoveStream(stream: MediaStream?) = Unit
                override fun onDataChannel(dataChannel: DataChannel?) = Unit
                override fun onRenegotiationNeeded() = Unit
                override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                    val track = receiver?.track()
                    if (track is VideoTrack) {
                        track.setEnabled(true)
                        _remoteVideoTrack.value = track
                    }
                }
                override fun onTrack(transceiver: RtpTransceiver?) {
                    val track = transceiver?.receiver?.track()
                    if (track is VideoTrack) {
                        track.setEnabled(true)
                        _remoteVideoTrack.value = track
                    }
                }
            }
        ) ?: throw IllegalStateException("Unable to initialize WebRTC PeerConnection.")

        peerConnection = pc

        val createdAudioSource = factory.createAudioSource(MediaConstraints())
        audioSource = createdAudioSource
        val createdAudioTrack = factory.createAudioTrack(LOCAL_AUDIO_TRACK_ID, createdAudioSource).apply {
            setEnabled(true)
        }
        localAudioTrack = createdAudioTrack
        pc.addTrack(createdAudioTrack, listOf(LOCAL_STREAM_ID))

        if (callType == CallMediaType.VIDEO) {
            setupLocalVideoTrack(pc)
        }
        defaultNonBluetoothRoute = if (callType == CallMediaType.VIDEO) {
            CallAudioRoute.SPEAKER
        } else {
            CallAudioRoute.EARPIECE
        }
        val initialRoute = if (findConnectedBluetoothDevices().isNotEmpty()) {
            CallAudioRoute.BLUETOOTH
        } else {
            defaultNonBluetoothRoute
        }
        setAudioRoute(initialRoute)
    }

    private fun setupLocalVideoTrack(pc: PeerConnection) {
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        val enumerator: CameraEnumerator = if (Camera2Enumerator.isSupported(appContext)) {
            Camera2Enumerator(appContext)
        } else {
            Camera1Enumerator(false)
        }
        val cameraName = enumerator.deviceNames.firstOrNull { enumerator.isFrontFacing(it) }
            ?: enumerator.deviceNames.firstOrNull()
            ?: return

        isFrontCamera = enumerator.isFrontFacing(cameraName)
        val capturer = enumerator.createCapturer(cameraName, null) ?: return
        val helper = SurfaceTextureHelper.create("StudyVerseCaptureThread", eglBase.eglBaseContext)
        val createdVideoSource = factory.createVideoSource(capturer.isScreencast)
        capturer.initialize(helper, appContext, createdVideoSource.capturerObserver)
        runCatching { capturer.startCapture(640, 480, 24) }
            .onFailure { Log.w(TAG, "Camera capture unavailable on device", it) }

        val createdVideoTrack = factory.createVideoTrack(LOCAL_VIDEO_TRACK_ID, createdVideoSource).apply {
            setEnabled(true)
        }
        videoCapturer = capturer
        surfaceTextureHelper = helper
        videoSource = createdVideoSource
        cameraVideoTrack = createdVideoTrack
        _localVideoTrack.value = createdVideoTrack
        val existingSender = localVideoSender
            ?: pc.senders.firstOrNull { it.track()?.kind() == "video" }
        if (existingSender != null) {
            localVideoSender = existingSender
            runCatching { existingSender.setTrack(createdVideoTrack, false) }
        } else {
            localVideoSender = pc.addTrack(createdVideoTrack, listOf(LOCAL_STREAM_ID))
        }
    }

    fun ensureLocalVideoTrackStarted(): Boolean {
        if (isReleased) return false
        val pc = peerConnection ?: return false
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val existingTrack = cameraVideoTrack
        if (existingTrack != null) {
            existingTrack.setEnabled(true)
            runCatching { videoCapturer?.startCapture(640, 480, 24) }
            if (!isScreenSharingActive) {
                val existingSender = localVideoSender
                    ?: pc.senders.firstOrNull { it.track()?.kind() == "video" }
                if (existingSender != null) {
                    localVideoSender = existingSender
                    if (existingSender.track() !== existingTrack) {
                        runCatching { existingSender.setTrack(existingTrack, false) }
                    }
                } else {
                    localVideoSender = pc.addTrack(existingTrack, listOf(LOCAL_STREAM_ID))
                }
                _localVideoTrack.value = existingTrack
            }
            return true
        }
        setupLocalVideoTrack(pc)
        return cameraVideoTrack != null
    }

    fun disableLocalCameraForAudioFallback() {
        cameraVideoTrack?.setEnabled(false)
        runCatching { videoCapturer?.stopCapture() }
        if (!isScreenSharingActive) {
            _localVideoTrack.value = null
        }
        onCallMediaTypeChanged(CallMediaType.AUDIO)
    }

    suspend fun createOfferSdp(
        callType: CallMediaType,
        iceRestart: Boolean = false
    ): SessionDescription {
        val pc = peerConnection ?: throw IllegalStateException("PeerConnection not started.")
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "OfferToReceiveVideo",
                    if (callType == CallMediaType.VIDEO) "true" else "false"
                )
            )
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }
        val offer = createSdpAsync { observer -> pc.createOffer(observer, constraints) }
        setLocalDescriptionAsync(pc, offer)
        return offer
    }

    suspend fun createAnswerSdp(callType: CallMediaType): SessionDescription {
        val pc = peerConnection ?: throw IllegalStateException("PeerConnection not started.")
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(
                MediaConstraints.KeyValuePair(
                    "OfferToReceiveVideo",
                    if (callType == CallMediaType.VIDEO) "true" else "false"
                )
            )
        }
        val answer = createSdpAsync { observer -> pc.createAnswer(observer, constraints) }
        setLocalDescriptionAsync(pc, answer)
        return answer
    }

    suspend fun applyRemoteDescription(type: SessionDescription.Type, sdp: String) {
        val pc = peerConnection ?: return
        setRemoteDescriptionAsync(pc, SessionDescription(type, sdp))
        val queued = synchronized(pendingRemoteCandidates) {
            hasRemoteDescription = true
            val copy = pendingRemoteCandidates.toList()
            pendingRemoteCandidates.clear()
            copy
        }
        queued.forEach { ice ->
            runCatching {
                pc.addIceCandidate(ice)
            }.onFailure {
                Log.w(TAG, "Failed adding buffered ICE candidate", it)
            }
        }
    }

    fun addRemoteIceCandidate(sdpMid: String, sdpMLineIndex: Int, candidate: String) {
        val ice = IceCandidate(sdpMid, sdpMLineIndex, candidate)
        synchronized(pendingRemoteCandidates) {
            val pc = peerConnection
            if (!hasRemoteDescription || pc == null) {
                pendingRemoteCandidates.add(ice)
                return
            }
            runCatching {
                pc.addIceCandidate(ice)
            }.onFailure {
                Log.w(TAG, "Failed adding ICE candidate", it)
            }
        }
    }

    fun setMuted(muted: Boolean) {
        localAudioTrack?.setEnabled(!muted)
    }

    fun setCameraEnabled(enabled: Boolean) {
        cameraVideoTrack?.setEnabled(enabled)
        if (!isScreenSharingActive) {
            _localVideoTrack.value?.setEnabled(enabled)
        }
    }

    fun setSpeakerEnabled(enabled: Boolean) {
        setAudioRoute(if (enabled) CallAudioRoute.SPEAKER else CallAudioRoute.EARPIECE)
    }

    fun onCallMediaTypeChanged(callType: CallMediaType) {
        defaultNonBluetoothRoute = if (callType == CallMediaType.VIDEO) {
            CallAudioRoute.SPEAKER
        } else {
            CallAudioRoute.EARPIECE
        }
        if (currentAudioRoute != CallAudioRoute.BLUETOOTH || findConnectedBluetoothDevices().isEmpty()) {
            setAudioRoute(defaultNonBluetoothRoute)
        }
    }

    fun setAudioRoute(route: CallAudioRoute) {
        if (isReleased) return
        val am = audioManager ?: return
        val btDevices = findConnectedBluetoothDevices()
        val effectiveRoute = if (route == CallAudioRoute.BLUETOOTH && btDevices.isEmpty()) {
            defaultNonBluetoothRoute
        } else {
            route
        }
        if (effectiveRoute != CallAudioRoute.BLUETOOTH) {
            defaultNonBluetoothRoute = effectiveRoute
        }
        currentAudioRoute = effectiveRoute
        applyAudioRouteToManager(am, effectiveRoute)
        refreshAudioStateSnapshot(btDevices)
    }

    private fun applyAudioRouteToManager(am: AudioManager, route: CallAudioRoute) {
        bluetoothRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        bluetoothRetryRunnable = null

        runCatching {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val commDevices = am.availableCommunicationDevices
                val targetDevice = when (route) {
                    CallAudioRoute.BLUETOOTH -> {
                        commDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLE_HEADSET }
                            ?: commDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
                            ?: commDevices.firstOrNull { isBluetoothAudioDevice(it) }
                    }
                    CallAudioRoute.SPEAKER -> {
                        commDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    }
                    CallAudioRoute.EARPIECE -> {
                        commDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET }
                            ?: commDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_USB_HEADSET }
                            ?: commDevices.firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_EARPIECE }
                    }
                }
                if (targetDevice != null) {
                    val applied = am.setCommunicationDevice(targetDevice)
                    if (!applied && route == CallAudioRoute.BLUETOOTH) {
                        val retry = Runnable {
                            if (!isReleased && currentAudioRoute == CallAudioRoute.BLUETOOTH) {
                                runCatching {
                                    val retryDevice = am.availableCommunicationDevices
                                        .firstOrNull { isBluetoothAudioDevice(it) }
                                    if (retryDevice != null) {
                                        am.setCommunicationDevice(retryDevice)
                                    }
                                }
                            }
                        }
                        bluetoothRetryRunnable = retry
                        mainHandler.postDelayed(retry, 250L)
                    }
                } else if (route == CallAudioRoute.EARPIECE) {
                    am.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                when (route) {
                    CallAudioRoute.BLUETOOTH -> {
                        am.isSpeakerphoneOn = false
                        am.startBluetoothSco()
                        am.isBluetoothScoOn = true
                    }
                    CallAudioRoute.SPEAKER -> {
                        am.isBluetoothScoOn = false
                        am.stopBluetoothSco()
                        am.isSpeakerphoneOn = true
                    }
                    CallAudioRoute.EARPIECE -> {
                        am.isBluetoothScoOn = false
                        am.stopBluetoothSco()
                        am.isSpeakerphoneOn = false
                    }
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed applying audio route $route", err)
        }
    }

    private fun isBluetoothAudioDevice(device: AudioDeviceInfo): Boolean {
        val type = device.type
        if (type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO) return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            type == AudioDeviceInfo.TYPE_HEARING_AID
        ) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            type == AudioDeviceInfo.TYPE_BLE_HEADSET
        ) {
            return true
        }
        return false
    }

    private fun findConnectedBluetoothDevices(): List<AudioDeviceInfo> {
        val am = audioManager ?: return emptyList()
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val commBt = am.availableCommunicationDevices.filter { isBluetoothAudioDevice(it) }
                if (commBt.isNotEmpty()) {
                    commBt
                } else {
                    am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                        .filter { isBluetoothAudioDevice(it) }
                }
            } else {
                am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .filter { isBluetoothAudioDevice(it) }
            }
        }.getOrDefault(emptyList())
    }

    private fun resolveBluetoothDeviceName(devices: List<AudioDeviceInfo>): String? {
        return devices.firstNotNullOfOrNull { dev ->
            dev.productName?.toString()?.trim()?.takeIf { name ->
                name.isNotBlank() && !name.equals(Build.MODEL, ignoreCase = true)
            }
        }
    }

    private fun refreshAudioStateSnapshot(
        btDevices: List<AudioDeviceInfo> = findConnectedBluetoothDevices()
    ) {
        val hasBt = btDevices.isNotEmpty()
        val effectiveRoute = if (currentAudioRoute == CallAudioRoute.BLUETOOTH && !hasBt) {
            defaultNonBluetoothRoute
        } else {
            currentAudioRoute
        }
        _audioState.value = CallAudioStateSnapshot(
            route = effectiveRoute,
            isBluetoothConnected = hasBt,
            bluetoothDeviceName = if (hasBt) resolveBluetoothDeviceName(btDevices) else null
        )
    }

    fun switchCamera(onSwitched: (Boolean) -> Unit = {}) {
        if (isScreenSharingActive) return
        val capturer = videoCapturer ?: return
        capturer.switchCamera(
            object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFront: Boolean) {
                    isFrontCamera = isFront
                    onSwitched(isFront)
                }

                override fun onCameraSwitchError(errorDescription: String?) {
                    Log.w(TAG, "Camera switch error: $errorDescription")
                }
            }
        )
    }

    fun startScreenShare(
        permissionResultData: Intent,
        onProjectionStopped: () -> Unit
    ): Boolean {
        if (isReleased) return false
        val pc = peerConnection ?: return false
        cleanupScreenShareResources()
        return try {
            runCatching { videoCapturer?.stopCapture() }
            val helper = SurfaceTextureHelper.create("StudyVerseScreenCapture", eglBase.eglBaseContext)
            val createdSource = factory.createVideoSource(true)
            val capturer = ScreenCapturerAndroid(
                permissionResultData,
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        onProjectionStopped()
                    }
                }
            )
            capturer.initialize(helper, appContext, createdSource.capturerObserver)
            val dm = appContext.resources.displayMetrics
            val rawW = dm.widthPixels.coerceAtLeast(360)
            val rawH = dm.heightPixels.coerceAtLeast(640)
            val scale = minOf(1f, 720f / rawW.toFloat(), 1280f / rawH.toFloat())
            val captureW = ((rawW * scale).toInt() and 1.inv()).coerceAtLeast(360)
            val captureH = ((rawH * scale).toInt() and 1.inv()).coerceAtLeast(640)
            capturer.startCapture(captureW, captureH, 15)

            val createdTrack = factory.createVideoTrack(LOCAL_SCREEN_TRACK_ID, createdSource).apply {
                setEnabled(true)
            }
            val sender = localVideoSender
                ?: pc.senders.firstOrNull { it.track()?.kind() == "video" }
            if (sender != null) {
                localVideoSender = sender
                sender.setTrack(createdTrack, false)
            } else {
                localVideoSender = pc.addTrack(createdTrack, listOf(LOCAL_STREAM_ID))
            }

            screenSurfaceTextureHelper = helper
            screenVideoSource = createdSource
            screenCapturer = capturer
            screenVideoTrack = createdTrack
            isScreenSharingActive = true
            _localVideoTrack.value = createdTrack
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed starting WebRTC screen capture", e)
            cleanupScreenShareResources()
            isScreenSharingActive = false
            cameraVideoTrack?.let { camTrack ->
                runCatching { localVideoSender?.setTrack(camTrack, false) }
                _localVideoTrack.value = camTrack
            }
            runCatching { videoCapturer?.startCapture(640, 480, 24) }
            false
        }
    }

    fun stopScreenShare(resumeCameraEnabled: Boolean) {
        if (!isScreenSharingActive && screenCapturer == null && screenVideoTrack == null) {
            return
        }
        isScreenSharingActive = false
        val camTrack = cameraVideoTrack
        camTrack?.setEnabled(resumeCameraEnabled)
        if (!isReleased) {
            runCatching {
                val sender = localVideoSender
                    ?: peerConnection?.senders?.firstOrNull { it.track()?.kind() == "video" }
                sender?.setTrack(camTrack, false)
            }
            _localVideoTrack.value = camTrack
        }
        cleanupScreenShareResources()
        if (!isReleased) {
            runCatching { videoCapturer?.startCapture(640, 480, 24) }
        }
    }

    private fun cleanupScreenShareResources() {
        runCatching { screenCapturer?.stopCapture() }
        runCatching { screenCapturer?.dispose() }
        screenCapturer = null
        runCatching { screenVideoTrack?.dispose() }
        screenVideoTrack = null
        runCatching { screenVideoSource?.dispose() }
        screenVideoSource = null
        runCatching { screenSurfaceTextureHelper?.dispose() }
        screenSurfaceTextureHelper = null
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        isScreenSharingActive = false
        bluetoothRetryRunnable?.let { mainHandler.removeCallbacks(it) }
        bluetoothRetryRunnable = null
        runCatching {
            audioManager?.let { am ->
                audioDeviceCallback?.let { cb -> am.unregisterAudioDeviceCallback(cb) }
                audioDeviceCallback = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (communicationDeviceChangedListener as? AudioManager.OnCommunicationDeviceChangedListener)
                        ?.let { listener -> am.removeOnCommunicationDeviceChangedListener(listener) }
                    communicationDeviceChangedListener = null
                    am.clearCommunicationDevice()
                } else {
                    @Suppress("DEPRECATION")
                    am.isBluetoothScoOn = false
                    @Suppress("DEPRECATION")
                    am.stopBluetoothSco()
                }
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = previousSpeakerState
                am.mode = previousAudioMode
            }
        }
        scoStateReceiver?.let { receiver ->
            runCatching { appContext.unregisterReceiver(receiver) }
        }
        scoStateReceiver = null
        knownBluetoothDeviceIds.clear()
        cleanupScreenShareResources()
        runCatching { videoCapturer?.stopCapture() }
        runCatching { videoCapturer?.dispose() }
        videoCapturer = null
        runCatching { cameraVideoTrack?.dispose() }
        cameraVideoTrack = null
        localVideoSender = null
        _localVideoTrack.value = null
        _remoteVideoTrack.value = null
        runCatching { videoSource?.dispose() }
        videoSource = null
        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null
        runCatching { localAudioTrack?.dispose() }
        localAudioTrack = null
        runCatching { audioSource?.dispose() }
        audioSource = null
        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        peerConnection = null
        synchronized(pendingRemoteCandidates) {
            hasRemoteDescription = false
            pendingRemoteCandidates.clear()
        }
        runCatching { factory.dispose() }
        runCatching { eglBase.release() }
    }

    private fun configureCallAudioMode() {
        runCatching {
            audioManager?.let { am ->
                previousAudioMode = am.mode
                @Suppress("DEPRECATION")
                previousSpeakerState = am.isSpeakerphoneOn
                am.mode = AudioManager.MODE_IN_COMMUNICATION

                knownBluetoothDeviceIds.clear()
                knownBluetoothDeviceIds.addAll(findConnectedBluetoothDevices().map { it.id })

                if (audioDeviceCallback == null) {
                    val callback = object : AudioDeviceCallback() {
                        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                            if (isReleased) return
                            val addedBt = addedDevices.orEmpty().filter { isBluetoothAudioDevice(it) }
                            val currentBt = findConnectedBluetoothDevices()
                            val hasNewlyConnectedBt = addedBt.any { it.id !in knownBluetoothDeviceIds } ||
                                currentBt.any { it.id !in knownBluetoothDeviceIds }
                            knownBluetoothDeviceIds.addAll(addedBt.map { it.id })
                            knownBluetoothDeviceIds.addAll(currentBt.map { it.id })
                            if (hasNewlyConnectedBt && currentBt.isNotEmpty()) {
                                setAudioRoute(CallAudioRoute.BLUETOOTH)
                            } else {
                                refreshAudioStateSnapshot(currentBt)
                            }
                        }

                        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                            if (isReleased) return
                            removedDevices.orEmpty().forEach { knownBluetoothDeviceIds.remove(it.id) }
                            val remainingBt = findConnectedBluetoothDevices()
                            knownBluetoothDeviceIds.addAll(remainingBt.map { it.id })
                            if (remainingBt.isEmpty() && currentAudioRoute == CallAudioRoute.BLUETOOTH) {
                                setAudioRoute(defaultNonBluetoothRoute)
                            } else {
                                refreshAudioStateSnapshot(remainingBt)
                            }
                        }
                    }
                    audioDeviceCallback = callback
                    am.registerAudioDeviceCallback(callback, mainHandler)
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (communicationDeviceChangedListener == null) {
                        val listener = AudioManager.OnCommunicationDeviceChangedListener { device ->
                            if (isReleased) return@OnCommunicationDeviceChangedListener
                            val btDevices = findConnectedBluetoothDevices()
                            val mappedRoute = when {
                                device != null && isBluetoothAudioDevice(device) -> CallAudioRoute.BLUETOOTH
                                device?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER -> CallAudioRoute.SPEAKER
                                device != null -> CallAudioRoute.EARPIECE
                                else -> currentAudioRoute
                            }
                            currentAudioRoute = mappedRoute
                            if (mappedRoute != CallAudioRoute.BLUETOOTH) {
                                defaultNonBluetoothRoute = mappedRoute
                            }
                            refreshAudioStateSnapshot(btDevices)
                        }
                        communicationDeviceChangedListener = listener
                        am.addOnCommunicationDeviceChangedListener(appContext.mainExecutor, listener)
                    }
                } else if (scoStateReceiver == null) {
                    val receiver = object : BroadcastReceiver() {
                        override fun onReceive(ctx: Context?, intent: Intent?) {
                            if (isReleased || intent?.action != AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED) {
                                return
                            }
                            val scoState = intent.getIntExtra(
                                AudioManager.EXTRA_SCO_AUDIO_STATE,
                                AudioManager.SCO_AUDIO_STATE_DISCONNECTED
                            )
                            val btDevices = findConnectedBluetoothDevices()
                            if (scoState == AudioManager.SCO_AUDIO_STATE_DISCONNECTED &&
                                btDevices.isEmpty() &&
                                currentAudioRoute == CallAudioRoute.BLUETOOTH
                            ) {
                                setAudioRoute(defaultNonBluetoothRoute)
                            } else {
                                refreshAudioStateSnapshot(btDevices)
                            }
                        }
                    }
                    scoStateReceiver = receiver
                    appContext.registerReceiver(
                        receiver,
                        IntentFilter(AudioManager.ACTION_SCO_AUDIO_STATE_UPDATED)
                    )
                }
            }
        }
    }

    private suspend fun createSdpAsync(
        block: (SdpObserver) -> Unit
    ): SessionDescription = suspendCancellableCoroutine { cont ->
        block(
            object : SdpObserver {
                override fun onCreateSuccess(sdp: SessionDescription?) {
                    if (sdp != null && cont.isActive) {
                        cont.resume(sdp)
                    } else if (cont.isActive) {
                        cont.resumeWithException(IllegalStateException("Null SDP generated."))
                    }
                }

                override fun onSetSuccess() = Unit

                override fun onCreateFailure(error: String?) {
                    if (cont.isActive) {
                        cont.resumeWithException(IllegalStateException(error ?: "Failed creating SDP."))
                    }
                }

                override fun onSetFailure(error: String?) = Unit
            }
        )
    }

    private suspend fun setLocalDescriptionAsync(
        pc: PeerConnection,
        sdp: SessionDescription
    ) = suspendCancellableCoroutine<Unit> { cont ->
        pc.setLocalDescription(
            object : SdpObserver {
                override fun onCreateSuccess(desc: SessionDescription?) = Unit
                override fun onSetSuccess() {
                    if (cont.isActive) cont.resume(Unit)
                }
                override fun onCreateFailure(error: String?) = Unit
                override fun onSetFailure(error: String?) {
                    if (cont.isActive) {
                        cont.resumeWithException(IllegalStateException(error ?: "Failed setting local SDP."))
                    }
                }
            },
            sdp
        )
    }

    private suspend fun setRemoteDescriptionAsync(
        pc: PeerConnection,
        sdp: SessionDescription
    ) = suspendCancellableCoroutine<Unit> { cont ->
        pc.setRemoteDescription(
            object : SdpObserver {
                override fun onCreateSuccess(desc: SessionDescription?) = Unit
                override fun onSetSuccess() {
                    if (cont.isActive) cont.resume(Unit)
                }
                override fun onCreateFailure(error: String?) = Unit
                override fun onSetFailure(error: String?) {
                    if (cont.isActive) {
                        cont.resumeWithException(IllegalStateException(error ?: "Failed setting remote SDP."))
                    }
                }
            },
            sdp
        )
    }

    companion object {
        private const val TAG = "StudyVerseWebRtc"
        private const val LOCAL_STREAM_ID = "studyverse_stream"
        private const val LOCAL_AUDIO_TRACK_ID = "studyverse_audio"
        private const val LOCAL_VIDEO_TRACK_ID = "studyverse_video"
        private const val LOCAL_SCREEN_TRACK_ID = "studyverse_screen"
        private val factoryInitialized = AtomicBoolean(false)

        private fun ensureFactoryInitialized(context: Context) {
            if (factoryInitialized.compareAndSet(false, true)) {
                PeerConnectionFactory.initialize(
                    PeerConnectionFactory.InitializationOptions.builder(context)
                        .setEnableInternalTracer(false)
                        .createInitializationOptions()
                )
            }
        }
    }
}

class ScreenShareForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }
        ensureChannel()
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_studyverse)
            .setContentTitle("Sharing screen in StudyVerse call")
            .setContentText("Your live screen is visible to your call partner.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        val started = runCatching {
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                0
            }
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, serviceType)
            true
        }.getOrElse { err ->
            Log.e(TAG, "Failed starting mediaProjection foreground service", err)
            false
        }
        isForegroundActive = started
        readyDeferred?.complete(started)
        if (!started) {
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        isForegroundActive = false
        readyDeferred?.complete(false)
        readyDeferred = null
        stopForegroundCompat()
        super.onDestroy()
    }

    private fun stopForegroundCompat() {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Screen Sharing",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Active StudyVerse video call screen sharing status"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(channel)
            }
        }
    }

    companion object {
        private const val TAG = "ScreenShareFgService"
        private const val CHANNEL_ID = "studyverse_screen_share_v1"
        private const val NOTIFICATION_ID = 9402
        private const val ACTION_STOP = "com.example.calling.ACTION_STOP_SCREEN_SHARE"

        @Volatile
        private var isForegroundActive = false

        @Volatile
        private var readyDeferred: CompletableDeferred<Boolean>? = null

        suspend fun startAndAwaitReady(context: Context): Boolean {
            if (isForegroundActive) return true
            val appCtx = context.applicationContext
            val deferred = CompletableDeferred<Boolean>()
            readyDeferred = deferred
            val started = runCatching {
                ContextCompat.startForegroundService(
                    appCtx,
                    Intent(appCtx, ScreenShareForegroundService::class.java)
                )
                true
            }.getOrElse { err ->
                Log.e(TAG, "Unable to launch ScreenShareForegroundService", err)
                false
            }
            if (!started) {
                readyDeferred = null
                return false
            }
            return withTimeoutOrNull(2_500L) { deferred.await() } ?: isForegroundActive
        }

        fun stop(context: Context) {
            isForegroundActive = false
            readyDeferred?.complete(false)
            readyDeferred = null
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, ScreenShareForegroundService::class.java))
            }
        }
    }
}

object StudyVerseActiveCallController {
    private const val TAG = "StudyVerseCallCtrl"
    private const val WAKE_LOCK_TAG = "StudyVerse:ActiveCallWakeLock"
    private const val WAKE_LOCK_TIMEOUT_MS = 2L * 60L * 60L * 1_000L
    private const val OUTGOING_OFFLINE_FAST_TIMEOUT_MS = 10_000L
    private const val OUTGOING_OFFLINE_DEFAULT_TIMEOUT_MS = 18_000L
    private const val OUTGOING_NO_ANSWER_TIMEOUT_MS = 45_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _activeCall = MutableStateFlow(ActiveCallUiState())
    val activeCallState: StateFlow<ActiveCallUiState> = _activeCall.asStateFlow()

    private var appContext: Context? = null
    private var currentUserId: String = ""
    private var callSignaling: FirestoreCallSignaling? = null
    private var webRtcEngine: StudyVerseWebRtcEngine? = null
    private var callWakeLock: PowerManager.WakeLock? = null

    private var callSessionJob: Job? = null
    private var callCandidatesJob: Job? = null
    private var callTrackObserverJob: Job? = null
    private var callAudioObserverJob: Job? = null
    private var callTimerJob: Job? = null
    private var noticeClearJob: Job? = null
    private var outgoingOfflineTimeoutJob: Job? = null
    private var outgoingRingTimeoutJob: Job? = null
    private var iceFailureGraceJob: Job? = null

    private var lastAppliedRemoteOfferSdp: String? = null
    private var lastAppliedRemoteAnswerSdp: String? = null
    private var initialCallType: CallMediaType = CallMediaType.AUDIO
    private var hasInitiatedVideoRenegotiation = false
    private var hasAttemptedIceRestart = false
    private var lastObservedRemoteVideoRequestBy: String? = null
    private val appliedRemoteCandidateIds = mutableSetOf<String>()
    private val bufferedLocalIceCandidates = mutableListOf<IceCandidate>()
    private var activeCallParticipants: List<String> = emptyList()
    private var cameraEnabledBeforeScreenShare: Boolean = true

    fun startOutgoingCall(
        context: Context,
        currentUserId: String,
        currentUserName: String,
        currentUserPhotoUrl: String?,
        conversationId: String,
        calleeUid: String,
        calleeName: String,
        calleePhotoUrl: String?,
        callType: CallMediaType
    ) {
        if (currentUserId.isBlank() || calleeUid.isBlank()) return
        cleanupCallResources()
        val appCtx = context.applicationContext
        appContext = appCtx
        this.currentUserId = currentUserId
        val signaling = FirestoreCallSignaling.fromContext(appCtx)
        callSignaling = signaling
        activeCallParticipants = listOf(currentUserId, calleeUid).sorted()
        initialCallType = callType
        acquireCallWakeLock(appCtx)

        val engine = try {
            StudyVerseWebRtcEngine(appCtx)
        } catch (e: Exception) {
            Log.e(TAG, "Failed initializing WebRTC engine", e)
            releaseCallWakeLock()
            _activeCall.value = ActiveCallUiState(
                conversationId = conversationId,
                peerUid = calleeUid,
                peerName = calleeName,
                peerPhotoUrl = calleePhotoUrl,
                currentUserName = currentUserName,
                currentUserPhotoUrl = currentUserPhotoUrl,
                callType = callType,
                lifecycleState = CallLifecycleState.ENDED,
                errorMessage = e.localizedMessage ?: "Unable to initialize WebRTC media engine."
            )
            return
        }
        webRtcEngine = engine

        _activeCall.value = ActiveCallUiState(
            conversationId = conversationId,
            peerUid = calleeUid,
            peerName = calleeName,
            peerPhotoUrl = calleePhotoUrl,
            currentUserName = currentUserName,
            currentUserPhotoUrl = currentUserPhotoUrl,
            callType = callType,
            lifecycleState = CallLifecycleState.OUTGOING_CALLING,
            isCaller = true,
            controls = CallControlState(
                isMuted = false,
                isCameraEnabled = callType == CallMediaType.VIDEO,
                isSpeakerEnabled = callType == CallMediaType.VIDEO,
                isFrontCamera = true,
                isScreenSharing = false
            ),
            isRemoteCameraEnabled = callType == CallMediaType.VIDEO,
            isRemoteMuted = false,
            isMinimizedToPip = false,
            eglBaseContext = engine.eglBase.eglBaseContext
        )

        observeEngineVideoTracks(engine)

        scope.launch {
            try {
                engine.startPeerConnection(
                    callType = callType,
                    onLocalIceCandidate = { candidate -> handleLocalIceCandidate(candidate) },
                    onIceConnectionChanged = { iceState -> handleIceConnectionState(iceState) }
                )
                val offer = engine.createOfferSdp(callType)
                val createdCallId = signaling.createOutgoingCall(
                    callerName = currentUserName,
                    calleeUid = calleeUid,
                    calleeName = calleeName,
                    conversationId = conversationId,
                    callType = callType,
                    offerSdp = offer.description
                ).getOrThrow()

                _activeCall.update { it.copy(callId = createdCallId) }
                flushBufferedIceCandidates(signaling, createdCallId)
                startCallSignalingObservers(signaling, engine, createdCallId, isCaller = true)
                startOutgoingReachabilityTimeout(signaling, createdCallId, calleeUid)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed starting outgoing WebRTC call", e)
                releaseCallWakeLock()
                _activeCall.update {
                    it.copy(
                        lifecycleState = CallLifecycleState.ENDED,
                        isMinimizedToPip = false,
                        errorMessage = e.extractReadableFirestoreMessage("Failed starting WebRTC call.")
                    )
                }
                engine.release()
                webRtcEngine = null
            }
        }
    }

    fun answerIncomingCall(
        context: Context,
        callSession: CallSessionDoc,
        currentUserId: String,
        currentUserName: String,
        currentUserPhotoUrl: String?,
        peerPhotoUrl: String?
    ) {
        if (callSession.id.isBlank() || currentUserId.isBlank()) return
        if (_activeCall.value.callId == callSession.id && _activeCall.value.isSheetVisible) return

        cleanupCallResources()
        val appCtx = context.applicationContext
        appContext = appCtx
        this.currentUserId = currentUserId
        val signaling = FirestoreCallSignaling.fromContext(appCtx)
        callSignaling = signaling
        activeCallParticipants = callSession.participantUids
        val callType = callSession.resolveMediaType()
        initialCallType = callType
        acquireCallWakeLock(appCtx)

        val engine = try {
            StudyVerseWebRtcEngine(appCtx)
        } catch (e: Exception) {
            Log.e(TAG, "Failed initializing WebRTC engine for incoming call", e)
            releaseCallWakeLock()
            _activeCall.value = ActiveCallUiState(
                callId = callSession.id,
                conversationId = callSession.conversationId,
                peerUid = callSession.callerUid,
                peerName = callSession.callerName.ifBlank { "Study Peer" },
                peerPhotoUrl = peerPhotoUrl,
                currentUserName = currentUserName,
                currentUserPhotoUrl = currentUserPhotoUrl,
                callType = callType,
                lifecycleState = CallLifecycleState.ENDED,
                errorMessage = e.localizedMessage ?: "Unable to initialize WebRTC media engine."
            )
            return
        }
        webRtcEngine = engine

        _activeCall.value = ActiveCallUiState(
            callId = callSession.id,
            conversationId = callSession.conversationId,
            peerUid = callSession.callerUid,
            peerName = callSession.callerName.ifBlank { "Study Peer" },
            peerPhotoUrl = peerPhotoUrl,
            currentUserName = currentUserName,
            currentUserPhotoUrl = currentUserPhotoUrl,
            callType = callType,
            lifecycleState = CallLifecycleState.INCOMING_RINGING,
            isCaller = false,
            controls = CallControlState(
                isMuted = false,
                isCameraEnabled = callType == CallMediaType.VIDEO,
                isSpeakerEnabled = callType == CallMediaType.VIDEO,
                isFrontCamera = true,
                isScreenSharing = false
            ),
            isRemoteCameraEnabled = callSession.callerCameraEnabled,
            isRemoteMuted = callSession.callerMuted,
            isMinimizedToPip = false,
            eglBaseContext = engine.eglBase.eglBaseContext
        )

        observeEngineVideoTracks(engine)

        scope.launch {
            try {
                engine.startPeerConnection(
                    callType = callType,
                    onLocalIceCandidate = { candidate -> handleLocalIceCandidate(candidate) },
                    onIceConnectionChanged = { iceState -> handleIceConnectionState(iceState) }
                )
                val offerSdp = callSession.offerSdp
                if (!offerSdp.isNullOrBlank()) {
                    lastAppliedRemoteOfferSdp = offerSdp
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
                releaseCallWakeLock()
                _activeCall.update {
                    it.copy(
                        lifecycleState = CallLifecycleState.ENDED,
                        isMinimizedToPip = false,
                        errorMessage = e.extractReadableFirestoreMessage("Failed answering call.")
                    )
                }
                engine.release()
                webRtcEngine = null
            }
        }
    }

    fun toggleMute() {
        val current = _activeCall.value
        val next = !current.controls.isMuted
        webRtcEngine?.setMuted(next)
        _activeCall.update { it.copy(controls = it.controls.copy(isMuted = next)) }
        val callId = current.callId
        val signaling = callSignaling
        if (!callId.isNullOrBlank() && signaling != null) {
            scope.launch {
                signaling.updateMuteState(
                    callId = callId,
                    isCaller = current.isCaller,
                    muted = next
                )
            }
        }
    }

    fun toggleCamera() {
        val current = _activeCall.value
        val next = !current.controls.isCameraEnabled
        if (current.controls.isScreenSharing && !next) {
            cameraEnabledBeforeScreenShare = false
            webRtcEngine?.stopScreenShare(resumeCameraEnabled = false)
            appContext?.let { ScreenShareForegroundService.stop(it) }
            _activeCall.update {
                it.copy(
                    controls = it.controls.copy(
                        isCameraEnabled = false,
                        isScreenSharing = false
                    )
                )
            }
        } else {
            if (next) {
                webRtcEngine?.ensureLocalVideoTrackStarted()
            } else {
                webRtcEngine?.setCameraEnabled(false)
            }
            _activeCall.update { it.copy(controls = it.controls.copy(isCameraEnabled = next)) }
        }
        val callId = current.callId
        val signaling = callSignaling
        if (!callId.isNullOrBlank() && signaling != null) {
            scope.launch {
                signaling.updateCameraEnabled(
                    callId = callId,
                    isCaller = current.isCaller,
                    enabled = next
                )
            }
        }
    }

    fun requestSwitchToVideoCall(context: Context) {
        val current = _activeCall.value
        val engine = webRtcEngine ?: return
        if (current.lifecycleState == CallLifecycleState.ENDED ||
            current.lifecycleState == CallLifecycleState.MISSED ||
            current.lifecycleState == CallLifecycleState.IDLE
        ) {
            return
        }
        if (current.callType == CallMediaType.VIDEO && !current.isOutgoingVideoSwitchPending) return

        val appCtx = context.applicationContext
        appContext = appCtx
        if (ContextCompat.checkSelfPermission(appCtx, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        if (!engine.ensureLocalVideoTrackStarted()) {
            return
        }
        engine.onCallMediaTypeChanged(CallMediaType.VIDEO)

        val callId = current.callId
        val signaling = callSignaling
        if (current.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
            current.lifecycleState == CallLifecycleState.OUTGOING_RINGING
        ) {
            initialCallType = CallMediaType.VIDEO
            hasInitiatedVideoRenegotiation = true
            _activeCall.update {
                it.copy(
                    callType = CallMediaType.VIDEO,
                    controls = it.controls.copy(
                        isCameraEnabled = true,
                        isSpeakerEnabled = engine.audioState.value.route == CallAudioRoute.SPEAKER
                    ),
                    isOutgoingVideoSwitchPending = false,
                    videoSwitchNotice = null
                )
            }
            if (!callId.isNullOrBlank() && signaling != null) {
                scope.launch {
                    val upgradedOffer = runCatching { engine.createOfferSdp(CallMediaType.VIDEO) }.getOrNull()
                    signaling.upgradeRingingCallToVideo(callId, upgradedOffer?.description)
                }
            }
        } else {
            val peerLabel = current.peerName.ifBlank { "friend" }
            _activeCall.update {
                it.copy(
                    callType = CallMediaType.VIDEO,
                    controls = it.controls.copy(
                        isCameraEnabled = true,
                        isSpeakerEnabled = engine.audioState.value.route == CallAudioRoute.SPEAKER
                    ),
                    isOutgoingVideoSwitchPending = true,
                    incomingVideoSwitchFromName = null,
                    videoSwitchNotice = "Waiting for $peerLabel to accept video..."
                )
            }
            if (!callId.isNullOrBlank() && signaling != null) {
                scope.launch {
                    signaling.requestVideoSwitch(callId, isCaller = current.isCaller)
                }
            }
        }
    }

    fun acceptVideoSwitchRequest(context: Context) {
        val current = _activeCall.value
        val engine = webRtcEngine ?: return
        val appCtx = context.applicationContext
        appContext = appCtx
        if (ContextCompat.checkSelfPermission(appCtx, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            return
        }
        if (!engine.ensureLocalVideoTrackStarted()) {
            return
        }
        engine.onCallMediaTypeChanged(CallMediaType.VIDEO)

        lastObservedRemoteVideoRequestBy = null
        val isCaller = current.isCaller
        if (isCaller) {
            hasInitiatedVideoRenegotiation = true
        }
        _activeCall.update {
            it.copy(
                callType = CallMediaType.VIDEO,
                controls = it.controls.copy(
                    isCameraEnabled = true,
                    isSpeakerEnabled = engine.audioState.value.route == CallAudioRoute.SPEAKER
                ),
                incomingVideoSwitchFromName = null,
                isOutgoingVideoSwitchPending = false,
                videoSwitchNotice = null
            )
        }

        val callId = current.callId
        val signaling = callSignaling
        if (!callId.isNullOrBlank() && signaling != null) {
            scope.launch {
                val res = signaling.acceptVideoSwitch(callId, isCaller = isCaller)
                if (isCaller && res.isSuccess) {
                    runCatching {
                        val offer = engine.createOfferSdp(CallMediaType.VIDEO)
                        signaling.publishOffer(callId, offer.description)
                    }.onFailure { err ->
                        Log.w(TAG, "Failed publishing renegotiated video offer", err)
                    }
                }
            }
        }
    }

    fun declineVideoSwitchRequest() {
        val current = _activeCall.value
        lastObservedRemoteVideoRequestBy = null
        _activeCall.update {
            it.copy(
                callType = CallMediaType.AUDIO,
                incomingVideoSwitchFromName = null,
                isOutgoingVideoSwitchPending = false,
                videoSwitchNotice = "Kept call in audio-only mode"
            )
        }
        scheduleVideoSwitchNoticeClear(2_500L)
        val callId = current.callId
        val signaling = callSignaling
        if (!callId.isNullOrBlank() && signaling != null) {
            scope.launch {
                signaling.declineVideoSwitch(callId, isCaller = current.isCaller)
            }
        }
    }

    private fun scheduleVideoSwitchNoticeClear(delayMs: Long = 3_000L) {
        noticeClearJob?.cancel()
        noticeClearJob = scope.launch {
            delay(delayMs)
            _activeCall.update { it.copy(videoSwitchNotice = null) }
        }
    }

    fun toggleSpeaker() {
        cycleAudioRoute()
    }

    fun cycleAudioRoute() {
        val engine = webRtcEngine ?: return
        val audio = engine.audioState.value
        val nextRoute = if (audio.isBluetoothConnected) {
            when (audio.route) {
                CallAudioRoute.BLUETOOTH -> CallAudioRoute.SPEAKER
                CallAudioRoute.SPEAKER -> CallAudioRoute.EARPIECE
                CallAudioRoute.EARPIECE -> CallAudioRoute.BLUETOOTH
            }
        } else {
            if (audio.route == CallAudioRoute.SPEAKER) {
                CallAudioRoute.EARPIECE
            } else {
                CallAudioRoute.SPEAKER
            }
        }
        engine.setAudioRoute(nextRoute)
    }

    fun selectAudioRoute(route: CallAudioRoute) {
        webRtcEngine?.setAudioRoute(route)
    }

    fun switchCamera() {
        if (_activeCall.value.controls.isScreenSharing) return
        webRtcEngine?.switchCamera { isFront ->
            _activeCall.update { it.copy(controls = it.controls.copy(isFrontCamera = isFront)) }
        }
    }

    fun startScreenShare(context: Context, permissionResultData: Intent) {
        val current = _activeCall.value
        if (current.callType != CallMediaType.VIDEO) return
        val engine = webRtcEngine ?: return
        val appCtx = context.applicationContext
        appContext = appCtx
        cameraEnabledBeforeScreenShare = current.controls.isCameraEnabled

        scope.launch {
            val fgReady = ScreenShareForegroundService.startAndAwaitReady(appCtx)
            if (!fgReady) {
                Log.w(TAG, "Screen share foreground service failed to start")
                return@launch
            }
            val started = engine.startScreenShare(permissionResultData) {
                scope.launch { stopScreenShare() }
            }
            if (started) {
                _activeCall.update {
                    it.copy(
                        controls = it.controls.copy(
                            isScreenSharing = true,
                            isCameraEnabled = true
                        )
                    )
                }
                val callId = _activeCall.value.callId
                val signaling = callSignaling
                if (!callId.isNullOrBlank() && signaling != null && !cameraEnabledBeforeScreenShare) {
                    signaling.updateCameraEnabled(
                        callId = callId,
                        isCaller = _activeCall.value.isCaller,
                        enabled = true
                    )
                }
            } else {
                ScreenShareForegroundService.stop(appCtx)
            }
        }
    }

    fun stopScreenShare() {
        val current = _activeCall.value
        val restoreCamera = cameraEnabledBeforeScreenShare
        webRtcEngine?.stopScreenShare(resumeCameraEnabled = restoreCamera)
        appContext?.let { ScreenShareForegroundService.stop(it) }
        if (current.controls.isScreenSharing) {
            _activeCall.update {
                it.copy(
                    controls = it.controls.copy(
                        isScreenSharing = false,
                        isCameraEnabled = restoreCamera
                    )
                )
            }
            val callId = current.callId
            val signaling = callSignaling
            if (!callId.isNullOrBlank() && signaling != null && !restoreCamera) {
                scope.launch {
                    signaling.updateCameraEnabled(
                        callId = callId,
                        isCaller = current.isCaller,
                        enabled = false
                    )
                }
            }
        }
    }

    fun minimizeToPip() {
        val state = _activeCall.value.lifecycleState
        val isLiveOrRinging = state == CallLifecycleState.OUTGOING_CALLING ||
            state == CallLifecycleState.OUTGOING_RINGING ||
            state == CallLifecycleState.INCOMING_RINGING ||
            state == CallLifecycleState.CONNECTED
        if (isLiveOrRinging) {
            _activeCall.update { it.copy(isMinimizedToPip = true) }
        }
    }

    fun expandFromPip() {
        _activeCall.update { it.copy(isMinimizedToPip = false) }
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
            scope.launch {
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
            minimizeToPip()
        }
    }

    private fun observeEngineVideoTracks(engine: StudyVerseWebRtcEngine) {
        callTrackObserverJob?.cancel()
        callTrackObserverJob = scope.launch {
            combine(engine.localVideoTrack, engine.remoteVideoTrack) { local, remote ->
                local to remote
            }.collect { (local, remote) ->
                _activeCall.update {
                    it.copy(localVideoTrack = local, remoteVideoTrack = remote)
                }
            }
        }
        callAudioObserverJob?.cancel()
        callAudioObserverJob = scope.launch {
            engine.audioState.collect { audio ->
                _activeCall.update { current ->
                    current.copy(
                        controls = current.controls.copy(
                            isSpeakerEnabled = audio.route == CallAudioRoute.SPEAKER,
                            audioRoute = audio.route,
                            isBluetoothConnected = audio.isBluetoothConnected,
                            bluetoothDeviceName = audio.bluetoothDeviceName
                        )
                    )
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
        scope.launch {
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
        callSessionJob = scope.launch {
            signaling.observeCallSession(callId).collect { session ->
                if (session == null) return@collect
                val remoteCamEnabled = if (isCaller) session.calleeCameraEnabled else session.callerCameraEnabled
                val remoteMuted = if (isCaller) session.calleeMuted else session.callerMuted
                _activeCall.update {
                    it.copy(
                        isRemoteCameraEnabled = remoteCamEnabled,
                        isRemoteMuted = remoteMuted
                    )
                }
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
                            outgoingOfflineTimeoutJob?.cancel()
                            outgoingOfflineTimeoutJob = null
                            _activeCall.update { current ->
                                if (current.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
                                    current.lifecycleState == CallLifecycleState.IDLE
                                ) {
                                    current.copy(lifecycleState = CallLifecycleState.OUTGOING_RINGING)
                                } else {
                                    current
                                }
                            }
                            startOutgoingNoAnswerTimeout(signaling, callId)
                        }
                    }

                    CallSessionDoc.STATUS_ACCEPTED -> {
                        val sessionMediaType = session.resolveMediaType()
                        val requestedBy = session.videoSwitchRequestedBy?.takeIf { it.isNotBlank() }

                        if (sessionMediaType == CallMediaType.AUDIO) {
                            if (requestedBy != null && requestedBy != currentUserId) {
                                val requesterName = _activeCall.value.peerName
                                    .ifBlank { if (isCaller) session.calleeName else session.callerName }
                                    .ifBlank { "Friend" }
                                val shouldAutoExpand = lastObservedRemoteVideoRequestBy != requestedBy &&
                                    _activeCall.value.isMinimizedToPip
                                lastObservedRemoteVideoRequestBy = requestedBy
                                _activeCall.update {
                                    it.copy(
                                        incomingVideoSwitchFromName = requesterName,
                                        isMinimizedToPip = if (shouldAutoExpand) false else it.isMinimizedToPip
                                    )
                                }
                            } else if (requestedBy == null) {
                                lastObservedRemoteVideoRequestBy = null
                                if (_activeCall.value.isOutgoingVideoSwitchPending) {
                                    engine.disableLocalCameraForAudioFallback()
                                    val peerLabel = _activeCall.value.peerName.ifBlank { "Friend" }
                                    _activeCall.update {
                                        it.copy(
                                            callType = CallMediaType.AUDIO,
                                            controls = it.controls.copy(
                                                isCameraEnabled = false,
                                                isSpeakerEnabled = false
                                            ),
                                            isOutgoingVideoSwitchPending = false,
                                            incomingVideoSwitchFromName = null,
                                            videoSwitchNotice = "$peerLabel kept the call audio-only"
                                        )
                                    }
                                    scheduleVideoSwitchNoticeClear(3_000L)
                                } else {
                                    _activeCall.update {
                                        it.copy(incomingVideoSwitchFromName = null)
                                    }
                                }
                            }
                        } else {
                            lastObservedRemoteVideoRequestBy = null
                            _activeCall.update {
                                it.copy(
                                    callType = CallMediaType.VIDEO,
                                    incomingVideoSwitchFromName = null,
                                    isOutgoingVideoSwitchPending = false,
                                    videoSwitchNotice = if (it.isOutgoingVideoSwitchPending) null else it.videoSwitchNotice
                                )
                            }
                            if (isCaller && initialCallType == CallMediaType.AUDIO && !hasInitiatedVideoRenegotiation) {
                                hasInitiatedVideoRenegotiation = true
                                runCatching {
                                    engine.ensureLocalVideoTrackStarted()
                                    val newOffer = engine.createOfferSdp(CallMediaType.VIDEO)
                                    signaling.publishOffer(callId, newOffer.description)
                                }.onFailure { err ->
                                    Log.w(TAG, "Failed initiating caller video SDP renegotiation", err)
                                }
                            }
                        }

                        if (isCaller &&
                            !session.answerSdp.isNullOrBlank() &&
                            session.answerSdp != lastAppliedRemoteAnswerSdp
                        ) {
                            lastAppliedRemoteAnswerSdp = session.answerSdp
                            runCatching {
                                engine.applyRemoteDescription(SessionDescription.Type.ANSWER, session.answerSdp)
                            }.onSuccess {
                                transitionToConnected()
                            }.onFailure { err ->
                                releaseCallWakeLock()
                                _activeCall.update {
                                    it.copy(
                                        lifecycleState = CallLifecycleState.ENDED,
                                        isMinimizedToPip = false,
                                        errorMessage = err.localizedMessage ?: "Failed applying answer SDP."
                                    )
                                }
                            }
                        } else if (!isCaller &&
                            !session.offerSdp.isNullOrBlank() &&
                            session.offerSdp != lastAppliedRemoteOfferSdp
                        ) {
                            lastAppliedRemoteOfferSdp = session.offerSdp
                            runCatching {
                                if (sessionMediaType == CallMediaType.VIDEO) {
                                    engine.ensureLocalVideoTrackStarted()
                                }
                                engine.applyRemoteDescription(SessionDescription.Type.OFFER, session.offerSdp)
                                val answer = engine.createAnswerSdp(sessionMediaType)
                                signaling.publishAnswer(callId, answer.description)
                            }.onSuccess {
                                transitionToConnected()
                            }.onFailure { err ->
                                Log.w(TAG, "Failed applying offer SDP / publishing answer", err)
                            }
                        }
                    }

                    CallSessionDoc.STATUS_DECLINED,
                    CallSessionDoc.STATUS_ENDED -> {
                        cancelOutgoingCallTimeouts()
                        stopCallTimer()
                        appContext?.let { ScreenShareForegroundService.stop(it) }
                        releaseCallWakeLock()
                        _activeCall.update {
                            it.copy(
                                lifecycleState = CallLifecycleState.ENDED,
                                isMinimizedToPip = false,
                                controls = it.controls.copy(isScreenSharing = false),
                                errorMessage = if (session.status == CallSessionDoc.STATUS_DECLINED) {
                                    "Call declined by peer."
                                } else {
                                    null
                                }
                            )
                        }
                    }

                    CallSessionDoc.STATUS_MISSED -> {
                        cancelOutgoingCallTimeouts()
                        stopCallTimer()
                        appContext?.let { ScreenShareForegroundService.stop(it) }
                        releaseCallWakeLock()
                        _activeCall.update { current ->
                            if (current.lifecycleState == CallLifecycleState.ENDED &&
                                current.errorMessage == "User offline"
                            ) {
                                current
                            } else {
                                current.copy(
                                    lifecycleState = CallLifecycleState.MISSED,
                                    isMinimizedToPip = false,
                                    controls = current.controls.copy(isScreenSharing = false)
                                )
                            }
                        }
                    }
                }
            }
        }

        callCandidatesJob?.cancel()
        callCandidatesJob = scope.launch {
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
    }

    private fun handleIceConnectionState(iceState: PeerConnection.IceConnectionState) {
        when (iceState) {
            PeerConnection.IceConnectionState.CONNECTED,
            PeerConnection.IceConnectionState.COMPLETED -> {
                iceFailureGraceJob?.cancel()
                iceFailureGraceJob = null
                hasAttemptedIceRestart = false
                transitionToConnected()
            }

            PeerConnection.IceConnectionState.CHECKING -> {
                iceFailureGraceJob?.cancel()
                iceFailureGraceJob = null
            }

            PeerConnection.IceConnectionState.FAILED -> {
                val current = _activeCall.value
                val callId = current.callId
                val signaling = callSignaling
                val engine = webRtcEngine
                val isCallActive = current.lifecycleState != CallLifecycleState.ENDED &&
                    current.lifecycleState != CallLifecycleState.MISSED &&
                    current.lifecycleState != CallLifecycleState.IDLE
                if (!hasAttemptedIceRestart && isCallActive && !callId.isNullOrBlank() && signaling != null && engine != null) {
                    hasAttemptedIceRestart = true
                    if (current.isCaller) {
                        scope.launch {
                            runCatching {
                                val restartedOffer = engine.createOfferSdp(current.callType, iceRestart = true)
                                signaling.publishOffer(callId, restartedOffer.description)
                            }.onFailure { err ->
                                Log.w(TAG, "ICE restart offer failed", err)
                            }
                        }
                    }
                    iceFailureGraceJob?.cancel()
                    iceFailureGraceJob = scope.launch {
                        delay(6_500L)
                        val latest = _activeCall.value
                        if (latest.callId == callId &&
                            latest.lifecycleState != CallLifecycleState.ENDED &&
                            latest.lifecycleState != CallLifecycleState.MISSED
                        ) {
                            appContext?.let { ScreenShareForegroundService.stop(it) }
                            releaseCallWakeLock()
                            _activeCall.update {
                                it.copy(
                                    lifecycleState = CallLifecycleState.ENDED,
                                    isMinimizedToPip = false,
                                    errorMessage = "Call connection dropped due to network NAT restrictions. Please try calling again."
                                )
                            }
                        }
                    }
                } else {
                    iceFailureGraceJob?.cancel()
                    iceFailureGraceJob = null
                    appContext?.let { ScreenShareForegroundService.stop(it) }
                    releaseCallWakeLock()
                    _activeCall.update {
                        it.copy(
                            lifecycleState = CallLifecycleState.ENDED,
                            isMinimizedToPip = false,
                            errorMessage = "Call connection dropped due to network NAT restrictions. Please try calling again."
                        )
                    }
                }
            }

            else -> Unit
        }
    }

    private fun startOutgoingReachabilityTimeout(
        signaling: FirestoreCallSignaling,
        callId: String,
        calleeUid: String
    ) {
        outgoingOfflineTimeoutJob?.cancel()
        outgoingOfflineTimeoutJob = scope.launch {
            val calleeLikelyOffline = signaling.isCalleeLikelyOffline(calleeUid)
            val waitMs = if (calleeLikelyOffline) {
                OUTGOING_OFFLINE_FAST_TIMEOUT_MS
            } else {
                OUTGOING_OFFLINE_DEFAULT_TIMEOUT_MS
            }
            delay(waitMs)
            val current = _activeCall.value
            if (current.callId == callId &&
                current.isCaller &&
                current.lifecycleState == CallLifecycleState.OUTGOING_CALLING
            ) {
                runCatching { signaling.markCallMissed(callId) }
                stopCallTimer()
                callSessionJob?.cancel()
                callSessionJob = null
                callCandidatesJob?.cancel()
                callCandidatesJob = null
                appContext?.let { ScreenShareForegroundService.stop(it) }
                releaseCallWakeLock()
                webRtcEngine?.release()
                webRtcEngine = null
                _activeCall.update {
                    it.copy(
                        lifecycleState = CallLifecycleState.ENDED,
                        isMinimizedToPip = false,
                        controls = it.controls.copy(isScreenSharing = false),
                        errorMessage = "User offline"
                    )
                }
            }
        }
    }

    private fun startOutgoingNoAnswerTimeout(
        signaling: FirestoreCallSignaling,
        callId: String
    ) {
        if (outgoingRingTimeoutJob?.isActive == true) return
        outgoingRingTimeoutJob = scope.launch {
            delay(OUTGOING_NO_ANSWER_TIMEOUT_MS)
            val current = _activeCall.value
            if (current.callId == callId &&
                current.isCaller &&
                current.lifecycleState == CallLifecycleState.OUTGOING_RINGING
            ) {
                runCatching { signaling.markCallMissed(callId) }
                stopCallTimer()
                appContext?.let { ScreenShareForegroundService.stop(it) }
                releaseCallWakeLock()
                _activeCall.update {
                    it.copy(
                        lifecycleState = CallLifecycleState.MISSED,
                        isMinimizedToPip = false,
                        controls = it.controls.copy(isScreenSharing = false)
                    )
                }
            }
        }
    }

    private fun cancelOutgoingCallTimeouts() {
        outgoingOfflineTimeoutJob?.cancel()
        outgoingOfflineTimeoutJob = null
        outgoingRingTimeoutJob?.cancel()
        outgoingRingTimeoutJob = null
    }

    private fun transitionToConnected() {
        val current = _activeCall.value
        if (current.lifecycleState == CallLifecycleState.ENDED || current.lifecycleState == CallLifecycleState.MISSED) {
            return
        }
        cancelOutgoingCallTimeouts()
        _activeCall.update { it.copy(lifecycleState = CallLifecycleState.CONNECTED) }
        if (callTimerJob?.isActive != true) {
            callTimerJob = scope.launch {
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

    private fun acquireCallWakeLock(context: Context) {
        runCatching {
            releaseCallWakeLock()
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
                setReferenceCounted(false)
                acquire(WAKE_LOCK_TIMEOUT_MS)
            }
            callWakeLock = wl
        }.onFailure { err ->
            Log.w(TAG, "Failed acquiring call PARTIAL_WAKE_LOCK", err)
        }
    }

    private fun releaseCallWakeLock() {
        runCatching {
            callWakeLock?.let { wl ->
                if (wl.isHeld) {
                    wl.release()
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed releasing call PARTIAL_WAKE_LOCK", err)
        }
        callWakeLock = null
    }

    private fun cleanupCallResources() {
        cancelOutgoingCallTimeouts()
        iceFailureGraceJob?.cancel()
        iceFailureGraceJob = null
        stopCallTimer()
        noticeClearJob?.cancel()
        noticeClearJob = null
        callSessionJob?.cancel()
        callSessionJob = null
        callCandidatesJob?.cancel()
        callCandidatesJob = null
        callTrackObserverJob?.cancel()
        callTrackObserverJob = null
        callAudioObserverJob?.cancel()
        callAudioObserverJob = null
        lastAppliedRemoteOfferSdp = null
        lastAppliedRemoteAnswerSdp = null
        initialCallType = CallMediaType.AUDIO
        hasInitiatedVideoRenegotiation = false
        hasAttemptedIceRestart = false
        lastObservedRemoteVideoRequestBy = null
        appliedRemoteCandidateIds.clear()
        synchronized(bufferedLocalIceCandidates) {
            bufferedLocalIceCandidates.clear()
        }
        activeCallParticipants = emptyList()
        appContext?.let { ScreenShareForegroundService.stop(it) }
        releaseCallWakeLock()
        webRtcEngine?.release()
        webRtcEngine = null
    }
}
