package com.example.ui.screens.friends

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.automirrored.rounded.StopScreenShare
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.StudyVerseSystemPipState
import com.example.calling.CallAudioRoute
import com.example.calling.CallLifecycleState
import com.example.calling.CallMediaType
import com.example.calling.StudyVerseActiveCallController
import com.example.core.model.deterministicPairId
import com.example.ui.theme.StudyVerseTheme
import com.example.ui.viewmodel.ActiveCallUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.webrtc.EglBase
import org.webrtc.RendererCommon
import org.webrtc.SurfaceViewRenderer
import org.webrtc.VideoTrack
import java.util.Locale
import java.util.UUID
import kotlin.math.roundToInt

private enum class PendingCallCameraAction {
    REQUEST_SWITCH,
    ACCEPT_SWITCH
}

private val CallMidnightSapphire = Color(0xFF0B1120)
private val CallDeepIndigo = Color(0xFF1E1B4B)
private val CallWarmIvory = Color(0xFFFAF9F6)
private val CallEndRed = Color(0xFFEF4444)

@Composable
private fun CallMeshGradientBackground(
    modifier: Modifier = Modifier
) {
    val meshTransition = rememberInfiniteTransition(label = "callMeshGradient")
    val driftX by meshTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "meshDriftX"
    )
    val driftY by meshTransition.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.62f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "meshDriftY"
    )
    val ivoryGlow by meshTransition.animateFloat(
        initialValue = 0.05f,
        targetValue = 0.11f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "meshIvoryGlow"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val maxDim = maxOf(w, h)

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    CallMidnightSapphire,
                    CallDeepIndigo,
                    CallMidnightSapphire
                )
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF312E81).copy(alpha = 0.52f),
                    Color(0xFF1E1B4B).copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = Offset(w * driftX, h * driftY),
                radius = maxDim * 0.72f
            )
        )
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    CallWarmIvory.copy(alpha = ivoryGlow),
                    Color(0xFF38BDF8).copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(w * (1f - driftX * 0.65f), h * (0.28f + driftY * 0.35f)),
                radius = maxDim * 0.58f
            )
        )
    }
}

@Composable
fun CallArchitectureSheet(
    peerName: String,
    initialCallType: CallMediaType,
    callState: ActiveCallUiState = ActiveCallUiState(callType = initialCallType),
    peerPhotoUrl: String? = null,
    currentUserName: String = "Me",
    currentUserPhotoUrl: String? = null,
    onToggleMute: () -> Unit = {},
    onToggleCamera: () -> Unit = {},
    onToggleSpeaker: () -> Unit = {},
    onSwitchCamera: () -> Unit = {},
    onStartScreenShare: (Intent) -> Unit = {},
    onStopScreenShare: () -> Unit = {},
    onRequestSwitchToVideo: () -> Unit = {},
    onAcceptVideoSwitch: () -> Unit = {},
    onDeclineVideoSwitch: () -> Unit = {},
    onMinimizeToPip: () -> Unit = {},
    onEndCall: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val effectiveType = if (callState.lifecycleState != CallLifecycleState.IDLE) {
        callState.callType
    } else {
        initialCallType
    }
    val isLiveOrRinging = callState.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
        callState.lifecycleState == CallLifecycleState.OUTGOING_RINGING ||
        callState.lifecycleState == CallLifecycleState.INCOMING_RINGING ||
        callState.lifecycleState == CallLifecycleState.CONNECTED

    val statusText = when (callState.lifecycleState) {
        CallLifecycleState.IDLE -> "Connecting..."
        CallLifecycleState.OUTGOING_CALLING -> "Calling..."
        CallLifecycleState.OUTGOING_RINGING -> "Ringing..."
        CallLifecycleState.INCOMING_RINGING -> "Connecting..."
        CallLifecycleState.CONNECTED -> formatCallDuration(callState.durationSeconds)
        CallLifecycleState.ENDED -> callState.errorMessage ?: "Call ended"
        CallLifecycleState.MISSED -> "No answer"
    }

    val screenShareLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            onStartScreenShare(data)
        }
    }

    var pendingCameraAction by remember { mutableStateOf<PendingCallCameraAction?>(null) }
    var cameraPermissionNotice by remember { mutableStateOf<String?>(null) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingCameraAction
        pendingCameraAction = null
        if (granted) {
            when (action) {
                PendingCallCameraAction.REQUEST_SWITCH -> onRequestSwitchToVideo()
                PendingCallCameraAction.ACCEPT_SWITCH -> onAcceptVideoSwitch()
                null -> Unit
            }
        } else {
            cameraPermissionNotice = "Camera permission is required to switch to video"
        }
    }
    LaunchedEffect(cameraPermissionNotice) {
        if (cameraPermissionNotice != null) {
            delay(3_000L)
            cameraPermissionNotice = null
        }
    }
    fun launchWithCameraPermission(action: PendingCallCameraAction) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            when (action) {
                PendingCallCameraAction.REQUEST_SWITCH -> onRequestSwitchToVideo()
                PendingCallCameraAction.ACCEPT_SWITCH -> onAcceptVideoSwitch()
            }
        } else {
            pendingCameraAction = action
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var areControlsVisible by remember { mutableStateOf(true) }
    var isLocalVideoFullScreen by remember { mutableStateOf(false) }
    var showFilterStrip by remember { mutableStateOf(false) }
    var activeFilter by remember { mutableStateOf(VideoCallFilterPreset.NORMAL) }
    var showMoreOptionsMenu by remember { mutableStateOf(false) }
    var showAudioRouteMenu by remember { mutableStateOf(false) }
    var showAddMemberSheet by remember { mutableStateOf(false) }
    var memberInviteNotice by remember { mutableStateOf<String?>(null) }
    var invitedMemberUids by remember { mutableStateOf<Set<String>>(emptySet()) }
    val isSystemPipMode by StudyVerseSystemPipState.isInPipMode.collectAsStateWithLifecycle()

    LaunchedEffect(memberInviteNotice) {
        if (memberInviteNotice != null) {
            delay(3_000L)
            memberInviteNotice = null
        }
    }

    LaunchedEffect(callState.controls.isScreenSharing) {
        if (callState.controls.isScreenSharing) {
            isLocalVideoFullScreen = false
        }
    }

    LaunchedEffect(callState.controls.isBluetoothConnected) {
        if (!callState.controls.isBluetoothConnected) {
            showAudioRouteMenu = false
        }
    }

    LaunchedEffect(isLiveOrRinging) {
        if (!isLiveOrRinging) {
            areControlsVisible = true
            showFilterStrip = false
            showMoreOptionsMenu = false
            showAudioRouteMenu = false
            showAddMemberSheet = false
        }
    }

    // Pressing Back closes call menus first, or minimizes active call into floating in-app PiP
    BackHandler(enabled = true) {
        when {
            showAddMemberSheet -> showAddMemberSheet = false
            showAudioRouteMenu -> showAudioRouteMenu = false
            showMoreOptionsMenu -> showMoreOptionsMenu = false
            isLiveOrRinging -> onMinimizeToPip()
            else -> onDismiss()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(50f)
            .pointerInput(Unit) {}
            .background(CallMidnightSapphire)
            .testTag("call_architecture_fullscreen_overlay")
    ) {
        CallMeshGradientBackground(modifier = Modifier.fillMaxSize())
        val density = LocalDensity.current
        val screenWidthPx = with(density) { maxWidth.toPx() }
        val screenHeightPx = with(density) { maxHeight.toPx() }
        val pipWidth = 104.dp
        val pipHeight = 148.dp
        val pipWidthPx = with(density) { pipWidth.toPx() }
        val pipHeightPx = with(density) { pipHeight.toPx() }
        val sideMarginPx = with(density) { 16.dp.toPx() }
        val topMarginPx = with(density) { 112.dp.toPx() }
        val bottomMarginPx = with(density) { 136.dp.toPx() }

        val eglContext = callState.eglBaseContext
        val isVideoCall = effectiveType == CallMediaType.VIDEO
        val showControlsOverlay = !isSystemPipMode && (!isVideoCall || !isLiveOrRinging || areControlsVisible)

        val isRemoteVideoActive = isVideoCall &&
            eglContext != null &&
            callState.remoteVideoTrack != null &&
            callState.isRemoteCameraEnabled &&
            isLiveOrRinging
        val isLocalVideoActive = isVideoCall &&
            !callState.controls.isScreenSharing &&
            eglContext != null &&
            callState.localVideoTrack != null &&
            callState.controls.isCameraEnabled &&
            isLiveOrRinging
        val isRemoteCameraOffStage = isVideoCall &&
            isLiveOrRinging &&
            (!callState.isRemoteCameraEnabled ||
                (callState.lifecycleState == CallLifecycleState.CONNECTED && callState.remoteVideoTrack == null))

        val isLocalSwappedFullScreen = !isSystemPipMode &&
            isVideoCall &&
            isLiveOrRinging &&
            isLocalVideoFullScreen &&
            !callState.controls.isScreenSharing
        val mainStageVideoTrack = if (isLocalSwappedFullScreen) {
            if (isLocalVideoActive) callState.localVideoTrack else null
        } else {
            if (isRemoteVideoActive) callState.remoteVideoTrack else null
        }
        val mainStageMirror = if (isLocalSwappedFullScreen) callState.controls.isFrontCamera else false
        val mainStageShowsVideo = mainStageVideoTrack != null && eglContext != null

        // Tap anywhere on the main video stage to smoothly hide/show controls
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(isVideoCall, isLiveOrRinging, isSystemPipMode) {
                    detectTapGestures(
                        onTap = {
                            if (!isSystemPipMode && isVideoCall && isLiveOrRinging) {
                                val nextVisible = !areControlsVisible
                                areControlsVisible = nextVisible
                                if (!nextVisible) {
                                    showFilterStrip = false
                                    showMoreOptionsMenu = false
                                    showAudioRouteMenu = false
                                }
                            }
                        }
                    )
                }
                .testTag("call_video_stage_tap_target")
        ) {
            // Render full-screen live video directly without Crossfade graphicsLayer (SurfaceView requires un-layered hole punching)
            val showingLocalInMain = isLocalSwappedFullScreen
            if (mainStageShowsVideo && eglContext != null && mainStageVideoTrack != null) {
                Box(modifier = Modifier.fillMaxSize()) {
                    WebRtcVideoRenderer(
                        videoTrack = mainStageVideoTrack,
                        eglBaseContext = eglContext,
                        mirror = mainStageMirror,
                        zOrderMediaOverlay = false,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (activeFilter != VideoCallFilterPreset.NORMAL) {
                        VideoCallFilterOverlay(
                            preset = activeFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("call_main_video_filter_overlay")
                        )
                    }
                }
            } else {
                    val isRingingOrConnecting = callState.lifecycleState == CallLifecycleState.IDLE ||
                        callState.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
                        callState.lifecycleState == CallLifecycleState.OUTGOING_RINGING ||
                        callState.lifecycleState == CallLifecycleState.INCOMING_RINGING
                    val pulseTransition = rememberInfiniteTransition(label = "remoteAvatarPulse")
                    val animatedPulseScale by pulseTransition.animateFloat(
                        initialValue = 0.98f,
                        targetValue = 1.15f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1700, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "remoteAvatarPulseScale"
                    )
                    val animatedPulseAlpha by pulseTransition.animateFloat(
                        initialValue = 0.42f,
                        targetValue = 0.10f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(1700, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "remoteAvatarPulseAlpha"
                    )
                    val pulseScale = if (isRingingOrConnecting) animatedPulseScale else 1.03f
                    val pulseAlpha = if (isRingingOrConnecting) animatedPulseAlpha else 0.18f

                    val stageDisplayName = if (showingLocalInMain) currentUserName else peerName
                    val stagePhotoUrl = if (showingLocalInMain) currentUserPhotoUrl else peerPhotoUrl
                    val stageStatusPillText = when {
                        showingLocalInMain -> "Your camera is off"
                        callState.isOutgoingVideoSwitchPending -> "Waiting for $peerName to accept video..."
                        isRemoteCameraOffStage -> "Camera is off"
                        callState.lifecycleState == CallLifecycleState.CONNECTED -> "Connected • $statusText"
                        else -> statusText
                    }
                    val isConnectedStage = !isRemoteCameraOffStage &&
                        !showingLocalInMain &&
                        callState.lifecycleState == CallLifecycleState.CONNECTED

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag(
                                if (isRemoteCameraOffStage || showingLocalInMain) "call_remote_camera_off_stage" else "call_audio_stage"
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        CallMeshGradientBackground(modifier = Modifier.fillMaxSize())
                        Column(
                            modifier = Modifier.padding(horizontal = if (isSystemPipMode) 12.dp else 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(if (isSystemPipMode) 8.dp else 14.dp)
                        ) {
                            val avatarRingSize = if (isSystemPipMode) 86.dp else 156.dp
                            val avatarGlassRingSize = if (isSystemPipMode) 74.dp else 128.dp
                            val avatarImageSize = if (isSystemPipMode) 68.dp else 116.dp
                            Box(
                                modifier = Modifier.size(avatarRingSize),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(avatarGlassRingSize)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    CallWarmIvory.copy(alpha = pulseAlpha),
                                                    Color(0xFF6366F1).copy(alpha = pulseAlpha * 0.7f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        .border(
                                            width = 1.5.dp,
                                            color = CallWarmIvory.copy(alpha = pulseAlpha * 0.9f),
                                            shape = CircleShape
                                        )
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.5.dp, CallWarmIvory.copy(alpha = 0.42f)),
                                    shadowElevation = 12.dp,
                                    modifier = Modifier.size(avatarGlassRingSize)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        ConsumerPeerAvatar(
                                            peerName = stageDisplayName,
                                            peerPhotoUrl = stagePhotoUrl,
                                            size = avatarImageSize
                                        )
                                    }
                                }
                            }
                            if (!isSystemPipMode) {
                                Text(
                                    text = stageDisplayName,
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                    color = CallWarmIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    when {
                                                        isConnectedStage -> Color(0xFF34D399)
                                                        isRingingOrConnecting -> CallWarmIvory.copy(alpha = 0.92f)
                                                        else -> Color(0xFF94A3B8)
                                                    }
                                                )
                                        )
                                        Text(
                                            text = stageStatusPillText,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = CallWarmIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.White.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = CallWarmIvory.copy(alpha = 0.78f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "Encrypted",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                            color = CallWarmIvory.copy(alpha = 0.78f)
                                        )
                                    }
                                }
                                if (!showingLocalInMain && callState.isRemoteMuted && isLiveOrRinging) {
                                    PeerMutedStatusPill(
                                        modifier = Modifier.testTag("call_stage_peer_muted_badge")
                                    )
                                }
                            }
                        }
                    }
                }
            }

        val headerPrimaryInk = CallWarmIvory
        val headerMutedInk = CallWarmIvory.copy(alpha = 0.78f)
        val headerConnectedInk = Color(0xFF34D399)
        val pipBtnBg = Color.White.copy(alpha = 0.15f)
        val pipBtnBorder = Color.White.copy(alpha = 0.28f)

        // Top legibility gradient scrim + consumer header (smoothly hides/shows on video tap)
        AnimatedVisibility(
            visible = showControlsOverlay,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { -it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    CallMidnightSapphire.copy(alpha = 0.84f),
                                    CallMidnightSapphire.copy(alpha = 0.38f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ConsumerPeerAvatar(
                            peerName = peerName,
                            peerPhotoUrl = peerPhotoUrl,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = peerName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = headerPrimaryInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (callState.lifecycleState == CallLifecycleState.CONNECTED) {
                                    headerConnectedInk
                                } else {
                                    headerMutedInk
                                }
                            )
                        }
                        if (isLiveOrRinging) {
                            Surface(
                                shape = CircleShape,
                                color = pipBtnBg,
                                border = BorderStroke(1.dp, pipBtnBorder),
                                modifier = Modifier.size(48.dp)
                            ) {
                                IconButton(
                                    onClick = onMinimizeToPip,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .minimumInteractiveComponentSize()
                                        .testTag("call_minimize_pip_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PictureInPictureAlt,
                                        contentDescription = "Minimize call to floating PiP",
                                        tint = headerPrimaryInk,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }

                    val isBluetoothRouteActive = callState.controls.isBluetoothConnected &&
                        callState.controls.audioRoute == CallAudioRoute.BLUETOOTH
                    if (isLiveOrRinging && (callState.isRemoteMuted || callState.controls.isScreenSharing || isBluetoothRouteActive || activeFilter != VideoCallFilterPreset.NORMAL)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isBluetoothRouteActive) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF0284C7).copy(alpha = 0.88f),
                                    border = BorderStroke(1.dp, Color(0xFF7DD3FC).copy(alpha = 0.45f)),
                                    modifier = Modifier.testTag("call_bluetooth_active_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BluetoothAudio,
                                            contentDescription = "Bluetooth audio active",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = callState.controls.bluetoothDeviceName ?: "Bluetooth",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            if (callState.isRemoteMuted) {
                                PeerMutedStatusPill(
                                    modifier = Modifier.testTag("call_peer_muted_badge")
                                )
                            }
                            if (callState.controls.isScreenSharing) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFF0EA5E9).copy(alpha = 0.9f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                    modifier = Modifier.testTag("call_screen_sharing_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ScreenShare,
                                            contentDescription = "Screen sharing active",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "Sharing Screen",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                            if (isVideoCall && activeFilter != VideoCallFilterPreset.NORMAL) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color.Black.copy(alpha = 0.45f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                    modifier = Modifier.testTag("call_active_filter_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = activeFilter.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val activeNotice = cameraPermissionNotice ?: memberInviteNotice ?: callState.videoSwitchNotice
                    val incomingSwitchRequester = callState.incomingVideoSwitchFromName
                    if (isLiveOrRinging && activeNotice != null && incomingSwitchRequester == null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF152038).copy(alpha = 0.88f),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.34f)),
                            modifier = Modifier.testTag("call_video_switch_notice_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = Color(0xFF7DD3FC),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = activeNotice,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = incomingSwitchRequester != null && isLiveOrRinging,
                        enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { -it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 }
                    ) {
                        if (incomingSwitchRequester != null) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color(0xFF141E36).copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f)),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 460.dp)
                                    .testTag("call_video_switch_banner")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF0EA5E9).copy(alpha = 0.22f),
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Videocam,
                                                    contentDescription = null,
                                                    tint = Color(0xFF7DD3FC),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "$incomingSwitchRequester wants to switch to video call",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = onDeclineVideoSwitch,
                                            shape = RoundedCornerShape(999.dp),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = Color.White.copy(alpha = 0.08f),
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("call_video_switch_decline_button")
                                        ) {
                                            Text(
                                                text = "Decline",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                        }
                                        Button(
                                            onClick = { launchWithCameraPermission(PendingCallCameraAction.ACCEPT_SWITCH) },
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFF22C55E),
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("call_video_switch_accept_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Videocam,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Accept",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Single draggable & tap-to-swap floating portrait PiP preview (bottom-right above control bar)
        if (!isSystemPipMode && isVideoCall && isLiveOrRinging) {
            var dragOffsetX by remember(screenWidthPx) { mutableFloatStateOf(0f) }
            var dragOffsetY by remember(screenHeightPx) { mutableFloatStateOf(0f) }
            val canSwapViews = !callState.controls.isScreenSharing
            val pipDisplayLabel = if (isLocalSwappedFullScreen) {
                peerName.trim().substringBefore(" ").ifBlank { peerName }
            } else {
                "You"
            }
            val pipBottomPadding = when {
                !showControlsOverlay -> 24.dp
                showFilterStrip -> 182.dp
                else -> 118.dp
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CallMidnightSapphire,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = if (callState.controls.isScreenSharing) {
                        Color(0xFF38BDF8)
                    } else {
                        Color.White.copy(alpha = 0.42f)
                    }
                ),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 16.dp, bottom = pipBottomPadding)
                    .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                    .width(pipWidth)
                    .height(pipHeight)
                    .pointerInput(screenWidthPx, screenHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val minX = -(screenWidthPx - pipWidthPx - (sideMarginPx * 2f)).coerceAtLeast(0f)
                            val minY = -(screenHeightPx - pipHeightPx - topMarginPx - bottomMarginPx).coerceAtLeast(0f)
                            dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(minX, 0f)
                            dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(minY, 0f)
                        }
                    }
                    .clickable(
                        enabled = canSwapViews,
                        onClickLabel = "Swap full screen and self view"
                    ) {
                        isLocalVideoFullScreen = !isLocalVideoFullScreen
                    }
                    .testTag("call_local_pip")
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (callState.controls.isScreenSharing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color(0xFF0F2942),
                                            Color(0xFF121C34)
                                        )
                                    )
                                )
                                .testTag("call_local_pip_screen_share_card"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    ConsumerPeerAvatar(
                                        peerName = currentUserName,
                                        peerPhotoUrl = currentUserPhotoUrl,
                                        size = 50.dp
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF0EA5E9),
                                        border = BorderStroke(1.5.dp, Color(0xFF0F2942)),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ScreenShare,
                                                contentDescription = "Screen sharing active",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "Sharing Screen",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFF7DD3FC),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (isLocalSwappedFullScreen) {
                        // Remote feed inside corner PiP window
                        val remoteTrack = callState.remoteVideoTrack
                        if (isRemoteVideoActive && eglContext != null && remoteTrack != null) {
                            WebRtcVideoRenderer(
                                videoTrack = remoteTrack,
                                eglBaseContext = eglContext,
                                mirror = false,
                                zOrderMediaOverlay = true,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (activeFilter != VideoCallFilterPreset.NORMAL) {
                                VideoCallFilterOverlay(
                                    preset = activeFilter,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF1E2438),
                                                Color(0xFF151A2B)
                                            )
                                        )
                                    )
                                    .testTag("call_remote_pip_camera_off"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    ConsumerPeerAvatar(
                                        peerName = peerName,
                                        peerPhotoUrl = peerPhotoUrl,
                                        size = 54.dp
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF0F1422),
                                        border = BorderStroke(1.5.dp, Color(0xFF1E2438)),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.VideocamOff,
                                                contentDescription = "Remote camera is off",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Local camera feed inside corner PiP window (default)
                        val localTrack = callState.localVideoTrack
                        if (isLocalVideoActive && eglContext != null && localTrack != null) {
                            WebRtcVideoRenderer(
                                videoTrack = localTrack,
                                eglBaseContext = eglContext,
                                mirror = callState.controls.isFrontCamera,
                                zOrderMediaOverlay = true,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (activeFilter != VideoCallFilterPreset.NORMAL) {
                                VideoCallFilterOverlay(
                                    preset = activeFilter,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                Color(0xFF1E2438),
                                                Color(0xFF151A2B)
                                            )
                                        )
                                    )
                                    .testTag("call_local_pip_camera_off"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(contentAlignment = Alignment.BottomEnd) {
                                    ConsumerPeerAvatar(
                                        peerName = currentUserName,
                                        peerPhotoUrl = currentUserPhotoUrl,
                                        size = 54.dp
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF0F1422),
                                        border = BorderStroke(1.5.dp, Color(0xFF1E2438)),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.VideocamOff,
                                                contentDescription = "Camera is off",
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (canSwapViews) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.56f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 6.dp, start = 6.dp, end = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapHoriz,
                                    contentDescription = "Tap to swap view",
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = pipDisplayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top-Right Vertical Stack for Video Call (Add New Member, Video Filters, Video On/Off)
        AnimatedVisibility(
            visible = !isSystemPipMode && showControlsOverlay && isVideoCall && isLiveOrRinging,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 74.dp, end = 18.dp)
                .zIndex(5f)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.testTag("call_top_right_actions_stack")
            ) {
                TopRightVideoActionButton(
                    icon = Icons.Rounded.PersonAdd,
                    contentDescription = "Add new member",
                    active = showAddMemberSheet,
                    testTag = "call_top_add_member_button",
                    onClick = {
                        showMoreOptionsMenu = false
                        showAddMemberSheet = true
                    }
                )
                TopRightVideoActionButton(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = if (showFilterStrip) "Hide video filters" else "Open video filters",
                    active = showFilterStrip || activeFilter != VideoCallFilterPreset.NORMAL,
                    testTag = "call_top_filters_button",
                    onClick = {
                        showMoreOptionsMenu = false
                        showFilterStrip = !showFilterStrip
                    }
                )
                TopRightVideoActionButton(
                    icon = if (callState.controls.isCameraEnabled) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                    contentDescription = if (callState.controls.isCameraEnabled) "Turn video off" else "Turn video on",
                    active = !callState.controls.isCameraEnabled,
                    testTag = "call_top_camera_button",
                    onClick = {
                        showMoreOptionsMenu = false
                        onToggleCamera()
                    }
                )
            }
        }

        // Bottom legibility gradient + horizontal live filter strip + floating pill bar (smoothly hides/shows on video tap)
        AnimatedVisibility(
            visible = showControlsOverlay,
            enter = fadeIn(tween(200)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (showFilterStrip) 270.dp else 210.dp)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    CallMidnightSapphire.copy(alpha = 0.78f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AnimatedVisibility(
                        visible = !isSystemPipMode && showFilterStrip && isVideoCall && isLiveOrRinging,
                        enter = fadeIn(tween(160)) + slideInVertically(tween(180)) { it / 2 },
                        exit = fadeOut(tween(140)) + slideOutVertically(tween(160)) { it / 2 }
                    ) {
                        VideoCallFilterStrip(
                            activeFilter = activeFilter,
                            onSelectFilter = { activeFilter = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("call_filter_strip")
                        )
                    }

                    if (isLiveOrRinging) {
                        val buttonSize = 48.dp
                        val buttonSpacing = 10.dp
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = Color.White.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
                            shadowElevation = 10.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.spacedBy(buttonSpacing),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (isVideoCall) {
                                    ConsumerCallControlButton(
                                        icon = Icons.Rounded.Cameraswitch,
                                        contentDescription = "Switch camera",
                                        active = false,
                                        testTag = "call_switch_camera_button",
                                        size = buttonSize,
                                        onClick = onSwitchCamera
                                    )
                                }
                                ConsumerCallControlButton(
                                    icon = if (callState.controls.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                    contentDescription = if (callState.controls.isMuted) "Unmute microphone" else "Mute microphone",
                                    active = callState.controls.isMuted,
                                    testTag = "call_mute_button",
                                    size = buttonSize,
                                    onClick = onToggleMute
                                )
                                val isBluetoothConnected = callState.controls.isBluetoothConnected
                                val currentAudioRoute = callState.controls.audioRoute
                                val isBluetoothAudioActive = isBluetoothConnected &&
                                    currentAudioRoute == CallAudioRoute.BLUETOOTH
                                val isSpeakerActive = currentAudioRoute == CallAudioRoute.SPEAKER ||
                                    (!isBluetoothConnected && callState.controls.isSpeakerEnabled)

                                Box(contentAlignment = Alignment.TopEnd) {
                                    ConsumerCallControlButton(
                                        icon = when {
                                            isBluetoothAudioActive -> Icons.Rounded.BluetoothAudio
                                            isSpeakerActive -> Icons.AutoMirrored.Rounded.VolumeUp
                                            isBluetoothConnected -> Icons.Rounded.PhoneInTalk
                                            else -> Icons.AutoMirrored.Rounded.VolumeUp
                                        },
                                        contentDescription = when {
                                            isBluetoothConnected -> "Audio output: ${currentAudioRoute.label}. Tap to switch"
                                            isSpeakerActive -> "Turn speaker off"
                                            else -> "Turn speaker on"
                                        },
                                        active = isBluetoothAudioActive || isSpeakerActive,
                                        testTag = "call_speaker_button",
                                        size = buttonSize,
                                        onClick = {
                                            if (isBluetoothConnected) {
                                                val nextOpen = !showAudioRouteMenu
                                                showAudioRouteMenu = nextOpen
                                                if (nextOpen) {
                                                    showMoreOptionsMenu = false
                                                    showFilterStrip = false
                                                }
                                            } else {
                                                onToggleSpeaker()
                                            }
                                        }
                                    )
                                    if (isBluetoothConnected && !isBluetoothAudioActive) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color(0xFF0EA5E9),
                                            border = BorderStroke(1.5.dp, CallMidnightSapphire),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .testTag("call_bluetooth_connected_dot")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bluetooth,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (isVideoCall) {
                                    ConsumerCallControlButton(
                                        icon = Icons.Rounded.MoreHoriz,
                                        contentDescription = "More video call options",
                                        active = showMoreOptionsMenu,
                                        testTag = "call_more_options_button",
                                        size = buttonSize,
                                        onClick = {
                                            val next = !showMoreOptionsMenu
                                            showMoreOptionsMenu = next
                                            if (next) {
                                                showFilterStrip = false
                                                showAudioRouteMenu = false
                                            }
                                        }
                                    )
                                } else {
                                    Surface(
                                        onClick = { launchWithCameraPermission(PendingCallCameraAction.REQUEST_SWITCH) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = Color.White.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                                        modifier = Modifier
                                            .height(buttonSize)
                                            .minimumInteractiveComponentSize()
                                            .testTag("call_switch_to_video_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Videocam,
                                                contentDescription = "Switch to video call",
                                                tint = CallWarmIvory,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = "Video",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = CallWarmIvory,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    onClick = onEndCall,
                                    shape = RoundedCornerShape(999.dp),
                                    color = CallEndRed,
                                    shadowElevation = 6.dp,
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(buttonSize)
                                        .minimumInteractiveComponentSize()
                                        .testTag("call_end_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.CallEnd,
                                            contentDescription = "End call",
                                            tint = Color.White,
                                            modifier = Modifier.size(23.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = CallWarmIvory
                            ),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.26f)),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("call_architecture_close_button")
                        ) {
                            Text(
                                text = "Close",
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Audio Output picker above the bottom bar when Bluetooth earbuds are connected
        if (!isSystemPipMode && showAudioRouteMenu && callState.controls.isBluetoothConnected && isLiveOrRinging) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(9f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showAudioRouteMenu = false }
            ) {
                CallAudioRouteSelectorCard(
                    activeRoute = callState.controls.audioRoute,
                    bluetoothDeviceName = callState.controls.bluetoothDeviceName,
                    onSelectRoute = { route ->
                        showAudioRouteMenu = false
                        if (callState.callId != null) {
                            StudyVerseActiveCallController.selectAudioRoute(route)
                        } else {
                            onToggleSpeaker()
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }
        }

        // Sleek WhatsApp-style horizontal icon tray above the bottom bar when ••• is tapped
        if (!isSystemPipMode && showMoreOptionsMenu && isVideoCall && isLiveOrRinging) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(8f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showMoreOptionsMenu = false }
            ) {
                VideoCallHorizontalMoreTray(
                    isScreenSharing = callState.controls.isScreenSharing,
                    isFilterActive = showFilterStrip || activeFilter != VideoCallFilterPreset.NORMAL,
                    isCameraEnabled = callState.controls.isCameraEnabled,
                    isAddMemberActive = showAddMemberSheet,
                    onToggleScreenShare = {
                        showMoreOptionsMenu = false
                        if (callState.controls.isScreenSharing) {
                            onStopScreenShare()
                        } else {
                            val projectionManager = context.getSystemService(
                                Context.MEDIA_PROJECTION_SERVICE
                            ) as? MediaProjectionManager
                            if (projectionManager != null) {
                                runCatching {
                                    screenShareLauncher.launch(
                                        projectionManager.createScreenCaptureIntent()
                                    )
                                }
                            }
                        }
                    },
                    onOpenFilters = {
                        showMoreOptionsMenu = false
                        showFilterStrip = !showFilterStrip
                    },
                    onToggleCamera = {
                        showMoreOptionsMenu = false
                        onToggleCamera()
                    },
                    onAddMember = {
                        showMoreOptionsMenu = false
                        showAddMemberSheet = true
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, bottom = 96.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }
        }

        // Add New Member picker sheet overlay
        if (!isSystemPipMode && showAddMemberSheet && isLiveOrRinging) {
            AddMemberToCallSheetOverlay(
                currentPeerUid = callState.peerUid,
                currentUserName = currentUserName,
                invitedUids = invitedMemberUids,
                onMemberInvited = { uid, name ->
                    invitedMemberUids = invitedMemberUids + uid
                    memberInviteNotice = "Call invite sent to $name"
                },
                onDismiss = { showAddMemberSheet = false }
            )
        }
    }
}

private enum class VideoCallFilterPreset(
    val id: String,
    val label: String,
    val swatchColors: List<Color>
) {
    NORMAL("normal", "Normal", listOf(Color(0xFF94A3B8), Color(0xFF475569))),
    WARM_GLOW("warm_glow", "Warm Glow", listOf(Color(0xFFFFB74D), Color(0xFFFF7043))),
    COOL_BREEZE("cool_breeze", "Cool Breeze", listOf(Color(0xFF38BDF8), Color(0xFF2563EB))),
    BW_NOIR("bw_noir", "B&W Noir", listOf(Color(0xFFE2E8F0), Color(0xFF0F172A))),
    SOFT_PORTRAIT("soft_portrait", "Soft Portrait", listOf(Color(0xFFFBCFE8), Color(0xFFFDE68A))),
    VIVID_POP("vivid_pop", "Vivid Pop", listOf(Color(0xFFEC4899), Color(0xFF6366F1))),
    SUNSET_VINTAGE("sunset_vintage", "Sunset Vintage", listOf(Color(0xFFF59E0B), Color(0xFF9333EA)))
}

@Composable
private fun VideoCallFilterOverlay(
    preset: VideoCallFilterPreset,
    modifier: Modifier = Modifier
) {
    if (preset == VideoCallFilterPreset.NORMAL) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val center = Offset(w / 2f, h / 2f)
        val maxRadius = maxOf(w, h) * 0.78f

        when (preset) {
            VideoCallFilterPreset.NORMAL -> Unit
            VideoCallFilterPreset.WARM_GLOW -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFA726).copy(alpha = 0.22f),
                            Color(0xFFFF7043).copy(alpha = 0.16f),
                            Color(0xFF7C2D12).copy(alpha = 0.20f)
                        )
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF3E0).copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.5f, h * 0.35f),
                        radius = maxRadius
                    )
                )
            }
            VideoCallFilterPreset.COOL_BREEZE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF38BDF8).copy(alpha = 0.22f),
                            Color(0xFF0EA5E9).copy(alpha = 0.14f),
                            Color(0xFF1E3A8A).copy(alpha = 0.24f)
                        )
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE0F2FE).copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = maxRadius
                    )
                )
            }
            VideoCallFilterPreset.BW_NOIR -> {
                // Crisp high-contrast monochrome film veil + dark vignette
                drawRect(color = Color(0xFF111827).copy(alpha = 0.42f))
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFE5E7EB).copy(alpha = 0.14f),
                            Color(0xFF090D16).copy(alpha = 0.48f)
                        ),
                        center = center,
                        radius = maxRadius
                    )
                )
            }
            VideoCallFilterPreset.SOFT_PORTRAIT -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFCE7F3).copy(alpha = 0.18f),
                            Color(0xFFFFF7ED).copy(alpha = 0.15f),
                            Color(0xFFFBCFE8).copy(alpha = 0.18f)
                        )
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color(0xFF831843).copy(alpha = 0.10f)
                        ),
                        center = Offset(w * 0.5f, h * 0.4f),
                        radius = maxRadius
                    )
                )
            }
            VideoCallFilterPreset.VIVID_POP -> {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFFEC4899).copy(alpha = 0.16f),
                            Color(0xFF38BDF8).copy(alpha = 0.12f),
                            Color(0xFF8B5CF6).copy(alpha = 0.18f)
                        ),
                        start = Offset.Zero,
                        end = Offset(w, h)
                    )
                )
            }
            VideoCallFilterPreset.SUNSET_VINTAGE -> {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF59E0B).copy(alpha = 0.24f),
                            Color(0xFFEC4899).copy(alpha = 0.18f),
                            Color(0xFF4C1D95).copy(alpha = 0.28f)
                        )
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF2E1065).copy(alpha = 0.26f)
                        ),
                        center = center,
                        radius = maxRadius
                    )
                )
            }
        }
    }
}

@Composable
private fun VideoCallFilterStrip(
    activeFilter: VideoCallFilterPreset,
    onSelectFilter: (VideoCallFilterPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF121829).copy(alpha = 0.84f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(
                items = VideoCallFilterPreset.entries,
                key = { it.id }
            ) { preset ->
                val isSelected = preset == activeFilter
                Surface(
                    onClick = { onSelectFilter(preset) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) Color(0xFFFDE68A) else Color.White.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier.testTag("call_filter_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(preset.swatchColors))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.65f),
                                    shape = CircleShape
                                )
                        )
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) Color(0xFFFEF3C7) else Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingCallPipMiniCard(
    callState: ActiveCallUiState,
    onExpand: () -> Unit,
    onToggleMute: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isVideoCall = callState.callType == CallMediaType.VIDEO
    val isLiveOrRinging = callState.lifecycleState == CallLifecycleState.OUTGOING_CALLING ||
        callState.lifecycleState == CallLifecycleState.OUTGOING_RINGING ||
        callState.lifecycleState == CallLifecycleState.INCOMING_RINGING ||
        callState.lifecycleState == CallLifecycleState.CONNECTED
    val eglContext = callState.eglBaseContext
    val showRemoteVideo = isVideoCall &&
        eglContext != null &&
        callState.remoteVideoTrack != null &&
        callState.isRemoteCameraEnabled &&
        isLiveOrRinging

    val timerText = when (callState.lifecycleState) {
        CallLifecycleState.CONNECTED -> formatCallDuration(callState.durationSeconds)
        CallLifecycleState.OUTGOING_CALLING -> "Calling"
        CallLifecycleState.OUTGOING_RINGING -> "Ringing"
        CallLifecycleState.INCOMING_RINGING -> "Connecting"
        else -> "Ended"
    }

    val peerName = callState.peerName.ifBlank { "Study Peer" }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .zIndex(45f)
    ) {
        val keyboardController = LocalSoftwareKeyboardController.current
        val focusManager = LocalFocusManager.current
        val density = LocalDensity.current
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val cardWidth = if (isVideoCall) 144.dp else 184.dp
        val cardHeight = if (isVideoCall) 198.dp else 132.dp
        val cardWidthPx = with(density) { cardWidth.toPx() }
        val cardHeightPx = with(density) { cardHeight.toPx() }
        val horizontalMarginPx = with(density) { 14.dp.toPx() }
        val topMarginPx = with(density) { 56.dp.toPx() }
        val bottomMarginPx = with(density) { 92.dp.toPx() }

        var offsetX by remember(containerWidthPx, cardWidthPx) {
            mutableFloatStateOf(
                (containerWidthPx - cardWidthPx - horizontalMarginPx).coerceAtLeast(horizontalMarginPx)
            )
        }
        var offsetY by remember { mutableFloatStateOf(topMarginPx) }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CallMidnightSapphire,
            border = BorderStroke(
                width = 1.5.dp,
                color = if (callState.controls.isScreenSharing) {
                    Color(0xFF38BDF8)
                } else {
                    Color.White.copy(alpha = 0.28f)
                }
            ),
            shadowElevation = 14.dp,
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .width(cardWidth)
                .height(cardHeight)
                .pointerInput(containerWidthPx, containerHeightPx, cardWidthPx, cardHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val maxX = (containerWidthPx - cardWidthPx - horizontalMarginPx)
                            .coerceAtLeast(horizontalMarginPx)
                        val maxY = (containerHeightPx - cardHeightPx - bottomMarginPx)
                            .coerceAtLeast(topMarginPx)
                        offsetX = (offsetX + dragAmount.x).coerceIn(horizontalMarginPx, maxX)
                        offsetY = (offsetY + dragAmount.y).coerceIn(topMarginPx, maxY)
                    }
                }
                .clickable {
                    focusManager.clearFocus(force = true)
                    keyboardController?.hide()
                    onExpand()
                }
                .testTag("floating_call_pip_card")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val remoteTrack = callState.remoteVideoTrack
                if (showRemoteVideo && eglContext != null && remoteTrack != null) {
                    WebRtcVideoRenderer(
                        videoTrack = remoteTrack,
                        eglBaseContext = eglContext,
                        mirror = false,
                        zOrderMediaOverlay = true,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(CallMidnightSapphire, CallDeepIndigo)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        ConsumerPeerAvatar(
                            peerName = peerName,
                            peerPhotoUrl = callState.peerPhotoUrl,
                            size = if (isVideoCall) 64.dp else 44.dp
                        )
                    }
                }

                // In video-call mini PiP mode, hide all buttons, top bars, and status overlays cleanly
                if (!isVideoCall) {
                    // Top status strip: live timer pill + peer muted / screen share indicator
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.62f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (callState.lifecycleState == CallLifecycleState.CONNECTED) {
                                                Color(0xFF22C55E)
                                            } else {
                                                Color(0xFFF59E0B)
                                            }
                                        )
                                )
                                Text(
                                    text = timerText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (callState.isRemoteMuted) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFDC2626).copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .size(22.dp)
                                        .testTag("pip_peer_muted_badge")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.MicOff,
                                            contentDescription = "Peer muted",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Bottom bar: peer name + quick mute / expand / hangup controls
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        CallMidnightSapphire.copy(alpha = 0.88f)
                                    )
                                )
                            )
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = peerName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CallWarmIvory,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInFull,
                                        contentDescription = null,
                                        tint = CallWarmIvory.copy(alpha = 0.72f),
                                        modifier = Modifier.size(10.dp)
                                    )
                                    Text(
                                        text = "Tap to expand",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CallWarmIvory.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (callState.controls.isMuted) {
                                    CallWarmIvory
                                } else {
                                    Color.White.copy(alpha = 0.2f)
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                IconButton(
                                    onClick = onToggleMute,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("floating_call_pip_mute_button")
                                ) {
                                    Icon(
                                        imageVector = if (callState.controls.isMuted) Icons.Rounded.MicOff else Icons.Rounded.Mic,
                                        contentDescription = if (callState.controls.isMuted) "Unmute" else "Mute",
                                        tint = if (callState.controls.isMuted) CallMidnightSapphire else CallWarmIvory,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFE53935),
                                modifier = Modifier.size(30.dp)
                            ) {
                                IconButton(
                                    onClick = onEndCall,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag("floating_call_pip_end_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CallEnd,
                                        contentDescription = "End call",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeerMutedStatusPill(
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFFDC2626).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.MicOff,
                contentDescription = "Peer Muted",
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Peer Muted",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
        }
    }
}

@Composable
private fun ConsumerPeerAvatar(
    peerName: String,
    peerPhotoUrl: String?,
    size: androidx.compose.ui.unit.Dp
) {
    if (!peerPhotoUrl.isNullOrBlank()) {
        AsyncImage(
            model = peerPhotoUrl,
            contentDescription = "$peerName photo",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(StudyVerseTheme.extended.brandGradient),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = peerName.take(1).uppercase(Locale.getDefault()).ifBlank { "S" },
                style = if (size >= 80.dp) {
                    MaterialTheme.typography.displaySmall
                } else {
                    MaterialTheme.typography.titleMedium
                },
                color = Color.White
            )
        }
    }
}

@Composable
private fun ConsumerCallControlButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) {
            CallWarmIvory
        } else {
            Color.White.copy(alpha = 0.14f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (active) CallWarmIvory else Color.White.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .size(size)
            .alpha(if (enabled) 1f else 0.42f)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxSize()
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) CallMidnightSapphire else CallWarmIvory,
                modifier = Modifier.size(if (size < 44.dp) 19.dp else 21.dp)
            )
        }
    }
}

@Composable
private fun WebRtcVideoRenderer(
    videoTrack: VideoTrack?,
    eglBaseContext: EglBase.Context,
    mirror: Boolean,
    zOrderMediaOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    key(eglBaseContext, zOrderMediaOverlay) {
        val renderer = remember(context, eglBaseContext, zOrderMediaOverlay) {
            SurfaceViewRenderer(context).apply {
                setZOrderMediaOverlay(zOrderMediaOverlay)
                runCatching {
                    init(eglBaseContext, null)
                    setScalingType(RendererCommon.ScalingType.SCALE_ASPECT_FILL)
                    setEnableHardwareScaler(true)
                    setMirror(mirror)
                }
            }
        }

        DisposableEffect(renderer) {
            onDispose {
                runCatching {
                    renderer.clearImage()
                    renderer.release()
                }
            }
        }

        DisposableEffect(renderer, videoTrack) {
            if (videoTrack != null) {
                runCatching {
                    videoTrack.setEnabled(true)
                    videoTrack.addSink(renderer)
                }
            }
            onDispose {
                if (videoTrack != null) {
                    runCatching { videoTrack.removeSink(renderer) }
                }
                runCatching { renderer.clearImage() }
            }
        }

        AndroidView(
            factory = { renderer },
            update = { view ->
                view.setMirror(mirror)
            },
            modifier = modifier
        )
    }
}

private fun formatCallDuration(seconds: Long): String {
    val mins = seconds / 60L
    val secs = seconds % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
private fun TopRightVideoActionButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (active) {
            Color.White
        } else {
            Color(0xFF141A2E).copy(alpha = 0.80f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (active) Color.White else Color.White.copy(alpha = 0.18f)
        ),
        shadowElevation = 6.dp,
        modifier = Modifier.size(42.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .fillMaxSize()
                .minimumInteractiveComponentSize()
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color(0xFF101526) else Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun VideoCallHorizontalMoreTray(
    isScreenSharing: Boolean,
    isFilterActive: Boolean,
    isCameraEnabled: Boolean,
    isAddMemberActive: Boolean,
    onToggleScreenShare: () -> Unit,
    onOpenFilters: () -> Unit,
    onToggleCamera: () -> Unit,
    onAddMember: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color(0xFF141A2E).copy(alpha = 0.95f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 420.dp)
            .testTag("call_overflow_menu")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VideoCallMoreTrayItem(
                icon = if (isScreenSharing) {
                    Icons.AutoMirrored.Rounded.StopScreenShare
                } else {
                    Icons.AutoMirrored.Rounded.ScreenShare
                },
                label = if (isScreenSharing) "Stop Share" else "Screen Share",
                active = isScreenSharing,
                activeContainerColor = Color(0xFF0EA5E9),
                activeContentColor = Color.White,
                testTag = "call_overflow_screen_share",
                onClick = onToggleScreenShare,
                modifier = Modifier.weight(1f)
            )
            VideoCallMoreTrayItem(
                icon = Icons.Rounded.AutoAwesome,
                label = "Effects",
                active = isFilterActive,
                testTag = "call_overflow_filters",
                onClick = onOpenFilters,
                modifier = Modifier.weight(1f)
            )
            VideoCallMoreTrayItem(
                icon = if (isCameraEnabled) {
                    Icons.Rounded.Videocam
                } else {
                    Icons.Rounded.VideocamOff
                },
                label = if (isCameraEnabled) "Turn Camera Off" else "Turn Camera On",
                active = !isCameraEnabled,
                testTag = "call_overflow_camera",
                onClick = onToggleCamera,
                modifier = Modifier.weight(1f)
            )
            VideoCallMoreTrayItem(
                icon = Icons.Rounded.PersonAdd,
                label = "Add Member",
                active = isAddMemberActive,
                testTag = "call_overflow_add_member",
                onClick = onAddMember,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun VideoCallMoreTrayItem(
    icon: ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    enabled: Boolean = true,
    activeContainerColor: Color = Color.White,
    activeContentColor: Color = Color(0xFF101526),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .minimumInteractiveComponentSize()
            .alpha(if (enabled) 1f else 0.42f)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = if (active) activeContainerColor else Color.White.copy(alpha = 0.14f),
            border = BorderStroke(
                width = 1.dp,
                color = if (active) Color.Transparent else Color.White.copy(alpha = 0.14f)
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (active) activeContentColor else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = Color.White.copy(alpha = if (active) 1f else 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CallAudioRouteSelectorCard(
    activeRoute: CallAudioRoute,
    bluetoothDeviceName: String?,
    onSelectRoute: (CallAudioRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        Triple(
            CallAudioRoute.BLUETOOTH,
            bluetoothDeviceName?.takeIf { it.isNotBlank() } ?: "Bluetooth Earbuds",
            Icons.Rounded.BluetoothAudio
        ),
        Triple(
            CallAudioRoute.SPEAKER,
            "Speakerphone",
            Icons.AutoMirrored.Rounded.VolumeUp
        ),
        Triple(
            CallAudioRoute.EARPIECE,
            "Phone Earpiece",
            Icons.Rounded.PhoneInTalk
        )
    )
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF141A2E).copy(alpha = 0.96f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        shadowElevation = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 320.dp)
            .testTag("call_audio_route_menu")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Audio Output",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
            options.forEach { (route, label, icon) ->
                val isSelected = route == activeRoute
                Surface(
                    onClick = { onSelectRoute(route) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) {
                        Color(0xFF0EA5E9).copy(alpha = 0.24f)
                    } else {
                        Color.White.copy(alpha = 0.06f)
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isSelected) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.08f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("call_audio_route_option_${route.name.lowercase(Locale.ROOT)}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = if (isSelected) Color(0xFF7DD3FC) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected",
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class CallInviteFriendOption(
    val uid: String,
    val displayName: String,
    val username: String,
    val photoUrl: String?
)

@Composable
private fun AddMemberToCallSheetOverlay(
    currentPeerUid: String?,
    currentUserName: String,
    invitedUids: Set<String>,
    onMemberInvited: (uid: String, name: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var friends by remember { mutableStateOf<List<CallInviteFriendOption>>(emptyList()) }
    var sendingToUid by remember { mutableStateOf<String?>(null) }
    var statusError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentPeerUid) {
        isLoading = true
        statusError = null
        val myUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
        if (myUid.isNullOrBlank()) {
            friends = emptyList()
            isLoading = false
            return@LaunchedEffect
        }
        runCatching {
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            val byUid = linkedMapOf<String, CallInviteFriendOption>()

            val acceptedRequests = db.collection("friend_requests")
                .whereArrayContains("participantUids", myUid)
                .whereEqualTo("status", "accepted")
                .get()
                .await()

            acceptedRequests.documents.forEach { doc ->
                val senderUid = doc.getString("senderUid").orEmpty()
                val receiverUid = doc.getString("receiverUid").orEmpty()
                val isSender = senderUid == myUid
                val friendUid = if (isSender) receiverUid else senderUid
                if (friendUid.isNotBlank() && friendUid != myUid && friendUid != currentPeerUid) {
                    val name = if (isSender) {
                        doc.getString("receiverName").orEmpty()
                    } else {
                        doc.getString("senderName").orEmpty()
                    }.ifBlank { "Friend" }
                    val username = if (isSender) {
                        doc.getString("receiverUsername").orEmpty()
                    } else {
                        doc.getString("senderUsername").orEmpty()
                    }
                    val photo = if (!isSender) doc.getString("senderPhotoUrl") else null
                    byUid[friendUid] = CallInviteFriendOption(
                        uid = friendUid,
                        displayName = name,
                        username = username,
                        photoUrl = photo
                    )
                }
            }

            val convos = db.collection("conversations")
                .whereArrayContains("participantUids", myUid)
                .get()
                .await()

            convos.documents.forEach { doc ->
                val userAUid = doc.getString("userAUid").orEmpty()
                val userBUid = doc.getString("userBUid").orEmpty()
                val friendUid = if (userAUid == myUid) userBUid else userAUid
                if (friendUid.isNotBlank() && friendUid != myUid && friendUid != currentPeerUid && !byUid.containsKey(friendUid)) {
                    val friendName = if (userAUid == myUid) {
                        doc.getString("userBName").orEmpty()
                    } else {
                        doc.getString("userAName").orEmpty()
                    }.ifBlank { "Friend" }
                    byUid[friendUid] = CallInviteFriendOption(
                        uid = friendUid,
                        displayName = friendName,
                        username = "",
                        photoUrl = null
                    )
                }
            }

            byUid.values.sortedBy { it.displayName.lowercase(Locale.ROOT) }
        }.onSuccess { loaded ->
            friends = loaded
        }.onFailure {
            statusError = "Unable to load friends right now"
        }
        isLoading = false
    }

    val filteredFriends = remember(friends, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        if (q.isEmpty()) {
            friends
        } else {
            friends.filter {
                it.displayName.lowercase(Locale.ROOT).contains(q) ||
                    it.username.lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(12f)
            .background(Color.Black.copy(alpha = 0.54f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color(0xFF141A2E),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .navigationBarsPadding()
                .imePadding()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .testTag("call_add_member_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add Member to Call",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                        Text(
                            text = "Invite a connected friend to join your video call",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.68f)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("call_add_member_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close add member sheet",
                            tint = Color.White
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Search friends...",
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.7f)
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color(0xFF38BDF8),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                        focusedContainerColor = Color.White.copy(alpha = 0.06f),
                        unfocusedContainerColor = Color.White.copy(alpha = 0.06f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("call_add_member_search_input")
                )

                if (statusError != null) {
                    Text(
                        text = statusError.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFCA5A5)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 140.dp, max = 300.dp)
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(
                                color = Color(0xFF38BDF8),
                                modifier = Modifier
                                    .size(32.dp)
                                    .align(Alignment.Center)
                            )
                        }
                        filteredFriends.isEmpty() -> {
                            Text(
                                text = if (friends.isEmpty()) {
                                    "No other connected friends available to invite."
                                } else {
                                    "No friends match \"$searchQuery\""
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.65f),
                                modifier = Modifier.align(Alignment.Center)
                            )
                        }
                        else -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(
                                    items = filteredFriends,
                                    key = { it.uid }
                                ) { friend ->
                                    val isInvited = friend.uid in invitedUids
                                    val isSending = sendingToUid == friend.uid
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.06f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            ConsumerPeerAvatar(
                                                peerName = friend.displayName,
                                                peerPhotoUrl = friend.photoUrl,
                                                size = 40.dp
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = friend.displayName,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (friend.username.isNotBlank()) {
                                                    Text(
                                                        text = "@${friend.username}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.62f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Button(
                                                onClick = {
                                                    if (isInvited || isSending) return@Button
                                                    sendingToUid = friend.uid
                                                    statusError = null
                                                    scope.launch {
                                                        val myUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
                                                        if (!myUid.isNullOrBlank()) {
                                                            runCatching {
                                                                val db = FirebaseFirestore.getInstance(
                                                                    context.getString(R.string.firestore_database_id)
                                                                )
                                                                val convoId = deterministicPairId(myUid, friend.uid)
                                                                val convoRef = db.collection("conversations").document(convoId)
                                                                val convoSnap = convoRef.get().await()
                                                                val participants = listOf(myUid, friend.uid).sorted()
                                                                val inviteText = "Join my live video call on StudyVerse!"
                                                                if (!convoSnap.exists()) {
                                                                    val myName = currentUserName.trim().take(80).ifBlank { "Friend" }
                                                                    val peerLabel = friend.displayName.trim().take(80).ifBlank { "Friend" }
                                                                    val isMyUserA = participants.firstOrNull() == myUid
                                                                    convoRef.set(
                                                                        mapOf(
                                                                            "participantUids" to participants,
                                                                            "userAUid" to participants[0],
                                                                            "userAName" to if (isMyUserA) myName else peerLabel,
                                                                            "userBUid" to participants[1],
                                                                            "userBName" to if (isMyUserA) peerLabel else myName,
                                                                            "lastMessageText" to inviteText,
                                                                            "lastMessageSenderUid" to myUid,
                                                                            "lastMessageAt" to FieldValue.serverTimestamp(),
                                                                            "mutedByUids" to emptyList<String>(),
                                                                            "createdAt" to FieldValue.serverTimestamp(),
                                                                            "updatedAt" to FieldValue.serverTimestamp()
                                                                        )
                                                                    ).await()
                                                                }
                                                                val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                                                                convoRef.collection("messages").document(msgId).set(
                                                                    mapOf(
                                                                        "conversationId" to convoId,
                                                                        "senderUid" to myUid,
                                                                        "participantUids" to participants,
                                                                        "text" to inviteText,
                                                                        "messageType" to "text",
                                                                        "isDeleted" to false,
                                                                        "readByUids" to listOf(myUid),
                                                                        "createdAt" to FieldValue.serverTimestamp(),
                                                                        "updatedAt" to FieldValue.serverTimestamp()
                                                                    )
                                                                ).await()
                                                            }.onSuccess {
                                                                onMemberInvited(friend.uid, friend.displayName)
                                                            }.onFailure {
                                                                statusError = "Could not send invite to ${friend.displayName}"
                                                            }
                                                        }
                                                        sendingToUid = null
                                                    }
                                                },
                                                enabled = !isInvited && !isSending,
                                                shape = RoundedCornerShape(999.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (isInvited) Color(0xFF22C55E).copy(alpha = 0.24f) else Color(0xFF38BDF8),
                                                    contentColor = if (isInvited) Color(0xFF86EFAC) else Color(0xFF08101E),
                                                    disabledContainerColor = Color(0xFF22C55E).copy(alpha = 0.24f),
                                                    disabledContentColor = Color(0xFF86EFAC)
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("call_invite_friend_${friend.uid}")
                                            ) {
                                                if (isInvited) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Check,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("Invited", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                                                } else {
                                                    Text(
                                                        text = if (isSending) "..." else "Invite",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
