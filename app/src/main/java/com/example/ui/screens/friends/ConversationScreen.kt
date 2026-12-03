package com.example.ui.screens.friends

import android.Manifest
import android.app.PendingIntent
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LooksOne
import androidx.compose.material.icons.rounded.LooksTwo
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.MainActivity
import com.example.R
import com.example.StudyVerseScreenshotEventBus
import com.example.calling.CallLifecycleState
import com.example.calling.CallMediaType
import com.example.calling.CallSessionDoc
import com.example.core.location.ResolvedDeviceLocation
import com.example.core.location.StudyVerseLocationHelper
import com.example.core.media.ChatMediaKind
import com.example.core.media.ChildSafetyCheckResult
import com.example.core.media.ChildSafetyGuard
import com.example.core.media.CloudinaryConfig
import com.example.core.media.MediaUploadResult
import com.example.core.media.MediaValidationHelper
import com.example.core.media.MediaValidationResult
import com.example.core.media.SafetyAlertLogger
import com.example.core.media.ValidatedMediaAttachment
import com.example.core.media.VoiceNoteRecorder
import com.example.core.model.ChatMessageDoc
import com.example.core.model.ChatThemePreset
import com.example.core.model.ConversationDoc
import com.example.core.model.FriendRequestDoc
import com.example.core.model.PRESENCE_ACTIVE_WINDOW_MS
import com.example.core.model.PublicUserDirectory
import com.example.core.model.RECORDING_ACTIVE_WINDOW_MS
import com.example.core.model.TYPING_ACTIVE_WINDOW_MS
import com.example.core.model.isSingleEmojiMessage
import com.example.core.model.updateConversationChatThemeInFirestore
import com.example.data.repository.MAX_CHAT_VIDEO_UPLOAD_BYTES
import com.example.data.repository.copyPickedUriToAppCacheFile
import com.example.data.repository.fetchFriendshipSinceTimestamp
import com.example.data.repository.incrementLimitedMediaViewCountInFirestore
import com.example.data.repository.isUriReadableSafely
import com.example.data.repository.observePeerActiveChatPresenceInFirestore
import com.example.data.repository.FirestoreFriendsChatRepository
import com.example.data.repository.prepareCompressedImageTempFile
import com.example.data.repository.prepareStreamedMediaTempFile
import com.example.data.repository.resolveUriSizeBytesSafely
import com.example.data.repository.sendChatSystemAlertToFirestore
import com.example.data.repository.sendOptimisticMediaMessageToFirestore
import com.example.data.repository.setActiveChatPresenceInFirestore
import com.example.data.repository.submitSafetyReportToFirestore
import com.example.notifications.StudyVerseNotificationContract
import com.example.ui.viewmodel.ActiveConversationUiState
import com.example.ui.viewmodel.ForwardTargetOption
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okio.Buffer
import okio.BufferedSink
import okio.ForwardingSink
import okio.buffer
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

private val SnapWhite = Color(0xFFFFFFFF)
private val SnapOffWhite = Color(0xFFF9FAFB)
private val SnapSavedCardGray = Color(0xFFF3F4F6)
private val SnapLightGray = Color(0xFFF2F3F5)
private val SnapHairline = Color(0xFFE5E7EB)
private val SnapDragHandleGray = Color(0xFFD1D5DB)
private val SnapCharcoal = Color(0xFF16181C)
private val SnapMutedText = Color(0xFF6B7280)
private val SnapMyRed = Color(0xFFF23C57)
private val SnapPeerBlue = Color(0xFF0FADFF)
private val SnapOnlineGreen = Color(0xFF10B981)
private val SnapDangerRed = Color(0xFFE11D48)

private val AttachGalleryViolet = Color(0xFF7C3AED)
private val AttachCameraCoral = Color(0xFFF23C57)
private val AttachVideoOrange = Color(0xFFF97316)
private val AttachDocBlue = Color(0xFF2563EB)
private val AttachVoiceTeal = Color(0xFF0D9488)
private val AttachLocationGreen = Color(0xFF16A34A)

private val QUICK_REACTION_EMOJIS = listOf("❤️", "😂", "🔥", "👍", "👎", "😢")
private val EXTRA_REACTION_EMOJIS = listOf("😮", "🎉", "💯", "🫶", "👏", "🙏")

private val CHAT_TIME_FORMATTER: ThreadLocal<SimpleDateFormat> = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
}

/**
 * Isolated text-draft holder read ONLY inside [ChatInputBar] and event handlers
 * so typing characters never recomposes [ConversationScreen] or message bubbles.
 */
private class ChatComposerController(initialText: String = "") {
    var text by mutableStateOf(initialText)

    fun append(chunk: String) {
        text += chunk
    }
}

@Suppress("UNUSED_PARAMETER")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ConversationScreen(
    uiState: ActiveConversationUiState,
    notifyWithChatPreview: Boolean = true,
    onToggleNotifyWithChatPreview: () -> Boolean = { true },
    onNavigateBack: () -> Unit,
    onComposerTextChange: (String) -> Unit,
    onAppendEmoji: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onSendVoiceNote: (Context, Uri) -> Unit = { _, _ -> },
    onSendLocationMessage: (Context, ResolvedDeviceLocation, Boolean, Int?) -> Unit = { _, _, _, _ -> },
    onStopLiveLocation: (String, String) -> Unit = { _, _ -> },
    onSelectReplyTarget: (ChatMessageDoc?) -> Unit,
    onStartEditMessage: (ChatMessageDoc) -> Unit = {},
    onCancelEditMessage: () -> Unit = {},
    onToggleReaction: (String, ChatMessageDoc, String) -> Unit = { _, _, _ -> },
    onToggleSaveMessage: (String, ChatMessageDoc) -> Unit = { _, _ -> },
    onForwardMessage: (ChatMessageDoc, ForwardTargetOption) -> Unit = { _, _ -> },
    onDeleteMessageForMe: (String, String) -> Unit,
    onDeleteMessageForEveryone: (String, String) -> Unit,
    onClearChat: (String) -> Unit,
    onMarkAsDeleted: (String) -> Unit = {},
    onToggleMute: (ConversationDoc) -> Unit,
    onBlockUser: (String, String?) -> Unit,
    onUnblockUser: (String) -> Unit,
    onReportUser: (String, String, String) -> Unit,
    onValidateMedia: (Context, Uri, ChatMediaKind) -> Unit,
    onClearPendingMedia: () -> Unit,
    onDismissBanner: () -> Unit,
    onClearTyping: () -> Unit = {},
    onRecordingAudioChange: (Boolean) -> Unit = {},
    onStartCall: (Context, CallMediaType) -> Unit = { _, _ -> },
    onAnswerIncomingCall: (Context, CallSessionDoc) -> Unit = { _, _ -> },
    pendingAcceptedCall: CallSessionDoc? = null,
    onConsumePendingAcceptedCall: () -> Unit = {},
    onToggleCallMute: () -> Unit = {},
    onToggleCallCamera: () -> Unit = {},
    onToggleCallSpeaker: () -> Unit = {},
    onSwitchCallCamera: () -> Unit = {},
    onEndCall: () -> Unit = {},
    onDismissCallSheet: () -> Unit = {},
    onSendFriendRequest: (PublicUserDirectory) -> Unit = {},
    onAcceptFriendRequest: (FriendRequestDoc) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val composerFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    fun dismissKeyboardNow() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    fun focusComposerForReply() {
        coroutineScope.launch {
            delay(60L)
            runCatching { composerFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    var showMoreMenu by remember { mutableStateOf(false) }
    var showEmojiTray by remember { mutableStateOf(false) }
    var showFontStyleTray by remember { mutableStateOf(false) }
    var selectedFontStyle by remember(context) { mutableStateOf(readSavedChatFontStyle(context)) }
    var pendingOutgoingCallType by remember { mutableStateOf<CallMediaType?>(null) }
    var pendingAnswerCallSession by remember { mutableStateOf<CallSessionDoc?>(null) }
    var showMediaSheet by remember { mutableStateOf(false) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var isLoadingLocation by remember { mutableStateOf(false) }
    var resolvedDeviceLocation by remember { mutableStateOf<ResolvedDeviceLocation?>(null) }
    var locationResolveError by remember { mutableStateOf<String?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showClearChatDialog by remember { mutableStateOf(false) }
    var showMarkAsDeleteDialog by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedMessageIds by remember { mutableStateOf(setOf<String>()) }
    var showDeleteSelectedDialog by remember { mutableStateOf(false) }
    var showPeerProfileSheet by remember { mutableStateOf(false) }

    val performMarkAsDelete: (String) -> Unit = { convoId ->
        coroutineScope.launch {
            runCatching {
                val uid = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: return@runCatching
                com.google.firebase.firestore.FirebaseFirestore.getInstance()
                    .collection("conversations")
                    .document(convoId)
                    .update(
                        mapOf(
                            "hiddenAt.$uid" to com.google.firebase.firestore.FieldValue.serverTimestamp(),
                            "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            onMarkAsDeleted(convoId)
        }
    }

    var actionCandidateMessage by remember { mutableStateOf<ChatMessageDoc?>(null) }
    var deleteConfirmCandidate by remember { mutableStateOf<ChatMessageDoc?>(null) }
    var forwardCandidateMessage by remember { mutableStateOf<ChatMessageDoc?>(null) }
    var activeMediaViewerMessage by remember { mutableStateOf<ChatMessageDoc?>(null) }
    var selectedThemeOverride by remember { mutableStateOf<ChatThemePreset?>(null) }
    var floatingToastEvent by remember { mutableStateOf<Pair<Long, String>?>(null) }

    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }
    var stagedMediaForPreview by remember { mutableStateOf<Pair<Uri, ChatMediaKind>?>(null) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceElapsedSeconds by remember { mutableLongStateOf(0L) }
    var mediaPermissionError by remember { mutableStateOf<String?>(null) }
    var isSystemPickerInFlight by remember { mutableStateOf(false) }
    val composerController = remember { ChatComposerController() }
    var didInitialScrollForConvoId by remember { mutableStateOf<String?>(null) }
    val optimisticMediaUploads = remember { mutableStateListOf<OptimisticMediaUploadItem>() }
    val optimisticUploadJobs = remember { mutableStateMapOf<String, Pair<Job, AtomicReference<Call?>>>() }

    fun showMediaSendError(message: String = "Could not send media, try a smaller file") {
        floatingToastEvent = System.nanoTime() to message
        runCatching {
            Toast.makeText(context.applicationContext, message, Toast.LENGTH_SHORT).show()
        }
    }

    val activeChatTheme = selectedThemeOverride
        ?: uiState.conversation?.resolvedChatTheme()
        ?: ChatThemePreset.DEFAULT
    val isSystemDark = isSystemInDarkTheme()
    val chatThemePalette = remember(activeChatTheme, isSystemDark) {
        chatThemeVisualPalette(activeChatTheme, isSystemDark)
    }

    LaunchedEffect(uiState.conversation?.chatTheme) {
        selectedThemeOverride = null
    }

    LaunchedEffect(uiState.conversation?.id, uiState.editingMessage?.id) {
        composerController.text = uiState.editingMessage?.text.orEmpty()
    }

    fun launchOptimisticMediaUpload(item: OptimisticMediaUploadItem) {
        val convo = uiState.conversation ?: return
        val localId = item.localId
        val attachment = item.attachment
        val callRef = AtomicReference<Call?>(null)
        val appCtx = context.applicationContext

        val uploadJob = coroutineScope.launch {
            try {
                if (!CloudinaryConfig.isConfigured()) {
                    val idx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                    if (idx >= 0) {
                        optimisticMediaUploads[idx] = optimisticMediaUploads[idx].copy(
                            status = OptimisticMediaUploadStatus.FAILED,
                            progress = 0f,
                            errorMessage = "Media upload service is not configured"
                        )
                    }
                    showMediaSendError("Media upload service is not configured")
                    return@launch
                }

                val uploadRes = uploadChatMediaWithProgress(
                    context = appCtx,
                    attachment = attachment,
                    localCachePath = item.localCachePath,
                    callRef = callRef,
                    onProgress = { pct ->
                        runCatching {
                            val idx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                            if (idx >= 0 && idx < optimisticMediaUploads.size) {
                                val current = optimisticMediaUploads[idx]
                                if (current.status == OptimisticMediaUploadStatus.UPLOADING) {
                                    val clamped = pct.coerceIn(0.06f, 0.96f)
                                    if (clamped > current.progress) {
                                        optimisticMediaUploads[idx] = current.copy(progress = clamped)
                                    }
                                }
                            }
                        }
                    }
                )
                if (!isActive) return@launch
                when (uploadRes) {
                    is MediaUploadResult.Success -> {
                        val idx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                        if (idx >= 0) {
                            optimisticMediaUploads[idx] = optimisticMediaUploads[idx].copy(progress = 0.99f)
                        }
                        val effectiveMime = if (attachment.kind == ChatMediaKind.IMAGE) {
                            "image/jpeg"
                        } else {
                            attachment.mimeType
                        }
                        val sendRes = sendOptimisticMediaMessageToFirestore(
                            context = appCtx,
                            conversationId = convo.id,
                            participantUids = convo.participantUids,
                            text = item.caption,
                            messageType = attachment.kind.firestoreType,
                            mediaUrl = uploadRes.secureUrl,
                            mediaName = uploadRes.displayName,
                            mediaMimeType = effectiveMime,
                            mediaSizeBytes = uploadRes.bytes,
                            replyToMessageId = item.replyToMessageId,
                            replyPreviewText = item.replyPreviewText,
                            maxViews = item.maxViews,
                            fontStyle = item.fontStyle
                        )
                        if (sendRes.isSuccess) {
                            optimisticMediaUploads.removeAll { it.localId == localId }
                            item.localCachePath?.let { path ->
                                runCatching { File(path).delete() }
                            }
                        } else {
                            val failIdx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                            val msg = sendRes.exceptionOrNull()?.localizedMessage?.take(72)
                                ?: "Could not send media, try a smaller file"
                            if (failIdx >= 0) {
                                optimisticMediaUploads[failIdx] = optimisticMediaUploads[failIdx].copy(
                                    status = OptimisticMediaUploadStatus.FAILED,
                                    progress = 0f,
                                    errorMessage = msg
                                )
                            }
                            showMediaSendError(msg)
                        }
                    }
                    is MediaUploadResult.NotConfigured -> {
                        val failIdx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                        val msg = uploadRes.message.take(80)
                        if (failIdx >= 0) {
                            optimisticMediaUploads[failIdx] = optimisticMediaUploads[failIdx].copy(
                                status = OptimisticMediaUploadStatus.FAILED,
                                progress = 0f,
                                errorMessage = msg
                            )
                        }
                        showMediaSendError(msg)
                    }
                    is MediaUploadResult.Failure -> {
                        val failIdx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                        val msg = uploadRes.message.take(80)
                            .ifBlank { "Could not send media, try a smaller file" }
                        if (failIdx >= 0) {
                            optimisticMediaUploads[failIdx] = optimisticMediaUploads[failIdx].copy(
                                status = OptimisticMediaUploadStatus.FAILED,
                                progress = 0f,
                                errorMessage = msg
                            )
                        }
                        showMediaSendError(msg)
                    }
                }
            } catch (_: CancellationException) {
                val cancelIdx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                if (cancelIdx >= 0 && optimisticMediaUploads[cancelIdx].status == OptimisticMediaUploadStatus.UPLOADING) {
                    optimisticMediaUploads[cancelIdx] = optimisticMediaUploads[cancelIdx].copy(
                        status = OptimisticMediaUploadStatus.CANCELLED,
                        progress = 0f,
                        errorMessage = "Upload cancelled"
                    )
                }
            } catch (_: Throwable) {
                val failIdx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
                val fallbackMsg = "Could not send media, try a smaller file"
                if (failIdx >= 0) {
                    optimisticMediaUploads[failIdx] = optimisticMediaUploads[failIdx].copy(
                        status = OptimisticMediaUploadStatus.FAILED,
                        progress = 0f,
                        errorMessage = fallbackMsg
                    )
                }
                showMediaSendError(fallbackMsg)
            } finally {
                optimisticUploadJobs.remove(localId)
            }
        }
        optimisticUploadJobs[localId] = uploadJob to callRef
    }

    fun startInstantMediaUpload(
        uri: Uri,
        kind: ChatMediaKind,
        captionOverride: String? = null,
        maxViews: Int = 0
    ) {
        try {
            showMediaSheet = false
            showEmojiTray = false
            if (uiState.isPeerBlocked || uiState.isBlockedByPeer) {
                floatingToastEvent = System.nanoTime() to "Messaging is unavailable for this chat"
                return
            }
            val convo = uiState.conversation
            if (convo == null) {
                floatingToastEvent = System.nanoTime() to "Conversation is still loading"
                return
            }
            val preCheckCaption = (captionOverride ?: composerController.text).trim()
            val safetyCheck = ChildSafetyGuard.inspectUriAndMetadata(
                context = context.applicationContext,
                uri = uri,
                displayName = null,
                caption = preCheckCaption,
                surfaceLabel = "chat ${kind.label.lowercase()}"
            )
            if (safetyCheck is ChildSafetyCheckResult.Flagged) {
                if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    runCatching { File(uri.path!!).delete() }
                }
                showMediaSendError(safetyCheck.reason)
                coroutineScope.launch {
                    SafetyAlertLogger.logSafetyAlert(
                        context = context.applicationContext,
                        evidenceSummary = safetyCheck.evidenceSummary,
                        chatOrContextId = "chat:${convo.id}"
                    )
                }
                return
            }
            val resolvedFile = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val existingFile = File(uri.path!!)
                if (existingFile.exists() && existingFile.canRead() && existingFile.length() > 0L) {
                    existingFile
                } else {
                    null
                }
            } else {
                null
            } ?: run {
                val ext = when (kind) {
                    ChatMediaKind.IMAGE -> "jpg"
                    ChatMediaKind.VIDEO -> "mp4"
                    ChatMediaKind.VOICE_NOTE -> "m4a"
                    ChatMediaKind.DOCUMENT -> "bin"
                }
                val maxCopyBytes = if (kind == ChatMediaKind.VIDEO) MAX_CHAT_VIDEO_UPLOAD_BYTES else null
                copyPickedUriToAppCacheFile(context, uri, extension = ext, maxBytes = maxCopyBytes).getOrElse { err ->
                    showMediaSendError(err.localizedMessage?.take(80) ?: "Could not send media, try a smaller file")
                    return
                }
            }

            val resolvedUri = Uri.fromFile(resolvedFile)
            val resolvedCachePath = resolvedFile.absolutePath

            if (!isUriReadableSafely(context, resolvedUri)) {
                showMediaSendError("Could not send media, try a smaller file")
                return
            }
            if (kind == ChatMediaKind.VIDEO) {
                val knownVideoBytes = resolvedFile.length().takeIf { it > 0L }
                    ?: resolveUriSizeBytesSafely(context, resolvedUri)
                if (knownVideoBytes > MAX_CHAT_VIDEO_UPLOAD_BYTES) {
                    showMediaSendError("File exceeds 100 MB limit (max 100 MB video)")
                    return
                }
            }
            val validation = try {
                MediaValidationHelper.validateUri(context, resolvedUri, kind)
            } catch (_: Throwable) {
                showMediaSendError("Could not send media, try a smaller file")
                return
            }
            when (validation) {
                is MediaValidationResult.Invalid -> {
                    showMediaSendError(validation.reason.take(80))
                    return
                }
                is MediaValidationResult.Valid -> {
                    val attachment = validation.attachment.copy(uri = resolvedUri)
                    val caption = (captionOverride ?: composerController.text).trim()
                    val reply = uiState.replyingToMessage
                    val localId = "opt_${UUID.randomUUID().toString().take(12)}"
                    val safeMaxViews = maxViews.coerceIn(0, 2)
                    val item = OptimisticMediaUploadItem(
                        localId = localId,
                        uri = resolvedUri,
                        kind = attachment.kind,
                        displayName = attachment.displayName,
                        mimeType = attachment.mimeType,
                        sizeBytes = attachment.sizeBytes,
                        caption = caption,
                        replyToMessageId = reply?.id,
                        replyPreviewText = reply?.text,
                        attachment = attachment,
                        progress = 0.06f,
                        status = OptimisticMediaUploadStatus.UPLOADING,
                        maxViews = safeMaxViews,
                        localCachePath = resolvedCachePath,
                        fontStyle = selectedFontStyle.id
                    )
                    onClearPendingMedia()
                    if (captionOverride == null && caption.isNotEmpty()) {
                        composerController.text = ""
                        onComposerTextChange("")
                    }
                    if (reply != null) onSelectReplyTarget(null)
                    onClearTyping()

                    optimisticMediaUploads.add(item)
                    launchOptimisticMediaUpload(item)
                }
            }
        } catch (_: Throwable) {
            showMediaSendError("Could not send media, try a smaller file")
        }
    }

    fun cancelOptimisticMediaUpload(localId: String) {
        val activeEntry = optimisticUploadJobs.remove(localId)
        activeEntry?.second?.get()?.cancel()
        activeEntry?.first?.cancel()
        val idx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
        if (idx >= 0) {
            optimisticMediaUploads[idx] = optimisticMediaUploads[idx].copy(
                status = OptimisticMediaUploadStatus.CANCELLED,
                progress = 0f,
                errorMessage = "Upload cancelled"
            )
        }
        floatingToastEvent = System.nanoTime() to "Upload cancelled"
    }

    fun retryOptimisticMediaUpload(localId: String) {
        val idx = optimisticMediaUploads.indexOfFirst { it.localId == localId }
        if (idx < 0) return
        val existing = optimisticMediaUploads[idx]
        if (existing.status == OptimisticMediaUploadStatus.UPLOADING) return
        val retried = existing.copy(
            status = OptimisticMediaUploadStatus.UPLOADING,
            progress = 0.06f,
            errorMessage = null
        )
        optimisticMediaUploads[idx] = retried
        launchOptimisticMediaUpload(retried)
    }

    fun dismissOptimisticMediaUpload(localId: String) {
        val activeEntry = optimisticUploadJobs.remove(localId)
        activeEntry?.second?.get()?.cancel()
        activeEntry?.first?.cancel()
        val removedPaths = optimisticMediaUploads
            .filter { it.localId == localId }
            .mapNotNull { it.localCachePath }
        optimisticMediaUploads.removeAll { it.localId == localId }
        removedPaths.forEach { path ->
            runCatching { File(path).delete() }
        }
    }

    fun handleSendAction(draftText: String) {
        showEmojiTray = false
        val pendingMedia = uiState.validatedPendingMedia
        val convo = uiState.conversation
        if (pendingMedia != null &&
            uiState.editingMessage == null &&
            convo != null &&
            (pendingMedia.kind == ChatMediaKind.IMAGE || pendingMedia.kind == ChatMediaKind.VIDEO)
        ) {
            startInstantMediaUpload(pendingMedia.uri, pendingMedia.kind, captionOverride = draftText)
            return
        }
        onComposerTextChange(draftText)
        onSendMessage(selectedFontStyle.id)
    }

    var screenshotAlertsEnabled by remember(context) {
        mutableStateOf(StudyVerseScreenshotEventBus.isScreenshotAlertsEnabled(context))
    }

    fun resolveMyAlertDisplayName(): String {
        return uiState.currentUserProfile?.displayName?.takeIf { it.isNotBlank() }
            ?: "Someone"
    }

    fun triggerSaveMediaToDevice(message: ChatMessageDoc) {
        floatingToastEvent = System.nanoTime() to "Saving to device..."
        coroutineScope.launch {
            // Suppress legacy MediaStore screenshot observer while our own app writes the saved media
            StudyVerseScreenshotEventBus.suppressMediaStoreDetectionFor(4_500L)
            val result = saveChatMediaToDevice(context, message)
            val savedOk = result.isSuccess
            floatingToastEvent = System.nanoTime() to result.fold(
                onSuccess = { savedLabel -> savedLabel },
                onFailure = { err -> err.message?.take(64) ?: "Could not save media" }
            )
            val convo = uiState.conversation
            if (savedOk &&
                screenshotAlertsEnabled &&
                convo != null &&
                !uiState.isPeerBlocked &&
                !uiState.isBlockedByPeer &&
                uiState.currentUserId.isNotBlank() &&
                message.senderUid != uiState.currentUserId
            ) {
                val mediaWord = when (message.messageType) {
                    "video" -> "video"
                    "image" -> "photo"
                    else -> "media"
                }
                val alertText = "💾 ${resolveMyAlertDisplayName()} saved your $mediaWord"
                sendChatSystemAlertToFirestore(
                    context = context.applicationContext,
                    conversationId = convo.id,
                    participantUids = convo.participantUids,
                    alertText = alertText
                )
            }
        }
    }

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context.applicationContext) }
    var wasRecordingNotified by remember { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                onClearTyping()
                if (wasRecordingNotified || isRecordingVoice) {
                    onRecordingAudioChange(false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.conversation?.id) {
        val convoId = uiState.conversation?.id?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
        runCatching {
            NotificationManagerCompat.from(context.applicationContext)
                .cancel(("friend_typing_$convoId").hashCode())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onClearTyping()
            if (wasRecordingNotified || isRecordingVoice) {
                onRecordingAudioChange(false)
            }
            voiceRecorder.stopRecordingQuietly()
        }
    }

    val isMessagingRestricted = uiState.isPeerBlocked || uiState.isBlockedByPeer

    LaunchedEffect(isMessagingRestricted) {
        if (isMessagingRestricted) {
            showEmojiTray = false
            if (isRecordingVoice) {
                isRecordingVoice = false
                voiceRecorder.stopRecordingQuietly()
            }
        }
    }

    LaunchedEffect(isRecordingVoice, uiState.conversation?.id) {
        if (uiState.conversation == null) return@LaunchedEffect
        if (isRecordingVoice) {
            wasRecordingNotified = true
            onRecordingAudioChange(true)
        } else if (wasRecordingNotified) {
            wasRecordingNotified = false
            onRecordingAudioChange(false)
        }
    }

    LaunchedEffect(uiState.statusBanner) {
        val banner = uiState.statusBanner
        if (!banner.isNullOrBlank()) {
            floatingToastEvent = System.nanoTime() to banner
        }
    }

    LaunchedEffect(floatingToastEvent) {
        val current = floatingToastEvent ?: return@LaunchedEffect
        delay(1_500L)
        if (floatingToastEvent?.first == current.first) {
            floatingToastEvent = null
            if (uiState.statusBanner == current.second) {
                onDismissBanner()
            }
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            voiceElapsedSeconds = 0L
            while (isRecordingVoice) {
                delay(1_000L)
                voiceElapsedSeconds += 1L
            }
        }
    }

    LaunchedEffect(uiState.conversation?.id, uiState.messages.size, optimisticMediaUploads.size) {
        val totalCount = uiState.messages.size + optimisticMediaUploads.size
        val convoId = uiState.conversation?.id
        if (totalCount <= 0) return@LaunchedEffect
        if (didInitialScrollForConvoId != convoId) {
            listState.scrollToItem(totalCount - 1)
            didInitialScrollForConvoId = convoId
        } else {
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val isNearBottom = lastVisible >= totalCount - 4
            if (isNearBottom || optimisticMediaUploads.isNotEmpty()) {
                listState.scrollToItem(totalCount - 1)
            }
        }
    }

    val showJumpToBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible < total - 2
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        isSystemPickerInFlight = false
        try {
            if (uri != null) {
                showMediaSheet = false
                dismissKeyboardNow()
                val copyRes = copyPickedUriToAppCacheFile(context, uri, extension = "jpg")
                copyRes.onSuccess { cacheFile ->
                    stagedMediaForPreview = Uri.fromFile(cacheFile) to ChatMediaKind.IMAGE
                }.onFailure { err ->
                    showMediaSendError(err.localizedMessage?.take(80) ?: "Could not send media, try a smaller file")
                }
            }
        } catch (_: Throwable) {
            showMediaSendError("Could not send media, try a smaller file")
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        isSystemPickerInFlight = false
        try {
            if (uri != null) {
                showMediaSheet = false
                dismissKeyboardNow()
                val copyRes = copyPickedUriToAppCacheFile(
                    context = context,
                    uri = uri,
                    extension = "mp4",
                    maxBytes = MAX_CHAT_VIDEO_UPLOAD_BYTES
                )
                copyRes.onSuccess { cacheFile ->
                    stagedMediaForPreview = Uri.fromFile(cacheFile) to ChatMediaKind.VIDEO
                }.onFailure { err ->
                    showMediaSendError(err.localizedMessage?.take(80) ?: "Could not send media, try a smaller file")
                }
            }
        } catch (_: Throwable) {
            showMediaSendError("Could not send media, try a smaller file")
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        isSystemPickerInFlight = false
        try {
            if (uri != null) {
                if (!isUriReadableSafely(context, uri)) {
                    showMediaSendError("Could not send media, try a smaller file")
                } else {
                    onValidateMedia(context, uri, ChatMediaKind.DOCUMENT)
                }
                showMediaSheet = false
            }
        } catch (_: Throwable) {
            showMediaSendError("Could not send media, try a smaller file")
        }
    }

    val cameraCaptureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        isSystemPickerInFlight = false
        try {
            val capturedFile = pendingCameraFile?.takeIf { it.exists() && it.canRead() && it.length() > 0L }
            val uri = capturedFile?.let { Uri.fromFile(it) } ?: pendingCameraUri
            if (success && uri != null) {
                showMediaSheet = false
                dismissKeyboardNow()
                if (!isUriReadableSafely(context, uri)) {
                    showMediaSendError("Could not send media, try a smaller file")
                } else {
                    stagedMediaForPreview = uri to ChatMediaKind.IMAGE
                }
            }
        } catch (_: Throwable) {
            showMediaSendError("Could not send media, try a smaller file")
        } finally {
            pendingCameraUri = null
            pendingCameraFile = null
        }
    }

    fun launchCameraCapture() {
        try {
            val dir = File(context.cacheDir, "captures").apply { mkdirs() }
            val photoFile = File(dir, "chat_capture_${System.currentTimeMillis()}.jpg")
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                photoFile
            )
            pendingCameraFile = photoFile
            pendingCameraUri = uri
            isSystemPickerInFlight = true
            cameraCaptureLauncher.launch(uri)
        } catch (_: Throwable) {
            isSystemPickerInFlight = false
            pendingCameraUri = null
            pendingCameraFile = null
            showMediaSendError("Could not open camera, try again")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mediaPermissionError = null
            launchCameraCapture()
        } else {
            mediaPermissionError = "Camera permission is required to capture photos for friends."
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            mediaPermissionError = null
            showEmojiTray = false
            voiceRecorder.startRecording()
                .onSuccess { isRecordingVoice = true }
                .onFailure { mediaPermissionError = it.localizedMessage ?: "Microphone unavailable." }
        } else {
            mediaPermissionError = "Microphone permission is required to record voice notes."
        }
    }

    fun startInlineVoiceRecording() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            mediaPermissionError = null
            showEmojiTray = false
            voiceRecorder.startRecording()
                .onSuccess { isRecordingVoice = true }
                .onFailure { mediaPermissionError = it.localizedMessage ?: "Microphone unavailable." }
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun cancelInlineVoiceRecording() {
        isRecordingVoice = false
        voiceRecorder.stopRecordingQuietly()
    }

    fun sendInlineVoiceRecording() {
        if (!isRecordingVoice) return
        isRecordingVoice = false
        voiceRecorder.stopAndBuildFile()
            .onSuccess { (file, _) ->
                onSendVoiceNote(context, Uri.fromFile(file))
            }
            .onFailure {
                mediaPermissionError = it.localizedMessage ?: "Could not save voice note."
            }
    }

    fun handleCameraCaptureClick() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            mediaPermissionError = null
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun fetchLocationAndOpenSheet() {
        showLocationSheet = true
        isLoadingLocation = true
        locationResolveError = null
        coroutineScope.launch {
            val result = StudyVerseLocationHelper.fetchCurrentLocation(context)
            isLoadingLocation = false
            result.onSuccess { resolved ->
                resolvedDeviceLocation = resolved
                locationResolveError = null
            }.onFailure { err ->
                resolvedDeviceLocation = null
                locationResolveError = err.localizedMessage ?: "Unable to get your current location."
            }
        }
    }

    val locationPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            StudyVerseLocationHelper.hasLocationPermission(context)
        if (granted) {
            mediaPermissionError = null
            fetchLocationAndOpenSheet()
        } else {
            mediaPermissionError = "Location permission is required to share your location in chat."
        }
    }

    fun handleLocationShareClick() {
        if (StudyVerseLocationHelper.hasLocationPermission(context)) {
            mediaPermissionError = null
            fetchLocationAndOpenSheet()
        } else {
            locationPermissionsLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val callPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        val outgoingType = pendingOutgoingCallType
        val incomingSession = pendingAnswerCallSession
        pendingOutgoingCallType = null
        pendingAnswerCallSession = null

        val requiredMedia = outgoingType ?: incomingSession?.resolveMediaType()
        val camGranted = requiredMedia != CallMediaType.VIDEO ||
            grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED

        if (micGranted && camGranted) {
            mediaPermissionError = null
            when {
                outgoingType != null -> onStartCall(context, outgoingType)
                incomingSession != null -> onAnswerIncomingCall(context, incomingSession)
            }
        } else {
            mediaPermissionError = if (requiredMedia == CallMediaType.VIDEO) {
                "Microphone and Camera permissions are required for WebRTC video calls."
            } else {
                "Microphone permission is required for WebRTC audio calls."
            }
        }
    }

    fun requestOrStartOutgoingCall(type: CallMediaType) {
        if (uiState.isPeerBlocked) {
            floatingToastEvent = System.nanoTime() to "You blocked this user. Unblock to call."
            return
        }
        if (uiState.isBlockedByPeer) {
            floatingToastEvent = System.nanoTime() to "You are unavailable to this user."
            return
        }
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (type == CallMediaType.VIDEO &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.CAMERA)
            }
        }
        if (needed.isEmpty()) {
            mediaPermissionError = null
            onStartCall(context, type)
        } else {
            pendingOutgoingCallType = type
            pendingAnswerCallSession = null
            callPermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    LaunchedEffect(pendingAcceptedCall?.id, uiState.conversation?.id) {
        val accepted = pendingAcceptedCall ?: return@LaunchedEffect
        val convoId = uiState.conversation?.id ?: return@LaunchedEffect
        if (accepted.conversationId == convoId) {
            onConsumePendingAcceptedCall()
            val mediaType = accepted.resolveMediaType()
            val needed = buildList {
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.RECORD_AUDIO)
                }
                if (mediaType == CallMediaType.VIDEO &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                    PackageManager.PERMISSION_GRANTED
                ) {
                    add(Manifest.permission.CAMERA)
                }
            }
            if (needed.isEmpty()) {
                onAnswerIncomingCall(context, accepted)
            } else {
                pendingAnswerCallSession = accepted
                pendingOutgoingCallType = null
                callPermissionsLauncher.launch(needed.toTypedArray())
            }
        }
    }

    val conversation = uiState.conversation
    val peerProfile = uiState.peerProfile
    val peerUid = conversation?.peerUid(uiState.currentUserId)
    val peerName = peerProfile?.displayName?.takeIf { it.isNotBlank() }
        ?: conversation?.peerName(uiState.currentUserId)?.takeIf { it.isNotBlank() }
        ?: "Study Peer"
    val isMuted = conversation?.isMutedBy(uiState.currentUserId) == true

    // Real-time screenshot detection while inside this 1-on-1 chat (writes centered Firestore alert pill)
    LaunchedEffect(conversation?.id, uiState.currentUserId, isMessagingRestricted, screenshotAlertsEnabled) {
        val convo = conversation ?: return@LaunchedEffect
        if (uiState.currentUserId.isBlank() || isMessagingRestricted || !screenshotAlertsEnabled) {
            return@LaunchedEffect
        }
        StudyVerseScreenshotEventBus.events.collect {
            val alertText = "📸 ${resolveMyAlertDisplayName()} took a screenshot!"
            sendChatSystemAlertToFirestore(
                context = context.applicationContext,
                conversationId = convo.id,
                participantUids = convo.participantUids,
                alertText = alertText
            )
            floatingToastEvent = System.nanoTime() to "Screenshot alert sent to $peerName"
        }
    }

    // Immediate local Android notification when peer triggers a brand-new screenshot or media save alert
    val seenSystemAlertIds = remember(conversation?.id) { mutableSetOf<String>() }
    var seededSystemAlertBaseline by remember(conversation?.id) { mutableStateOf(false) }
    LaunchedEffect(conversation?.id, uiState.messages, screenshotAlertsEnabled) {
        val convo = conversation ?: return@LaunchedEffect
        val systemAlerts = uiState.messages.filter { isChatSystemAlertMessage(it) }
        if (!seededSystemAlertBaseline) {
            systemAlerts.forEach { seenSystemAlertIds.add(it.id) }
            seededSystemAlertBaseline = true
            return@LaunchedEffect
        }
        val newlyArrivedPeerAlerts = systemAlerts.filter { msg ->
            msg.id !in seenSystemAlertIds && msg.senderUid != uiState.currentUserId
        }
        systemAlerts.forEach { seenSystemAlertIds.add(it.id) }
        if (screenshotAlertsEnabled) {
            newlyArrivedPeerAlerts.forEach { alertMsg ->
                showLocalSecurityAlertNotification(
                    context = context.applicationContext,
                    conversationId = convo.id,
                    peerName = peerName,
                    alertText = alertMsg.text
                )
            }
        }
    }

    // Track our own active chat presence (/users/{uid}.activeChatWithUid) while inside this conversation
    LaunchedEffect(uiState.currentUserId, peerUid, isMessagingRestricted) {
        if (uiState.currentUserId.isBlank() || peerUid.isNullOrBlank()) return@LaunchedEffect
        val appCtx = context.applicationContext
        if (isMessagingRestricted) {
            setActiveChatPresenceInFirestore(appCtx, null)
            return@LaunchedEffect
        }
        while (isActive) {
            setActiveChatPresenceInFirestore(appCtx, peerUid)
            delay(25_000L)
        }
    }

    DisposableEffect(uiState.currentUserId, peerUid) {
        val appCtx = context.applicationContext
        onDispose {
            // Keep active call and presence undisturbed during temporary gallery/system picker transitions
            if (!isSystemPickerInFlight) {
                CoroutineScope(Dispatchers.IO).launch {
                    setActiveChatPresenceInFirestore(appCtx, null)
                }
            }
        }
    }

    // Observe peer's /users/{peerUid}.activeChatWithUid for Snapchat-style live "In chat" peeking avatar
    val peerActiveChatPresence by produceState<Pair<String?, Timestamp?>>(
        initialValue = null to null,
        key1 = peerUid,
        key2 = isMessagingRestricted
    ) {
        if (peerUid.isNullOrBlank() || isMessagingRestricted) {
            value = null to null
        } else {
            observePeerActiveChatPresenceInFirestore(context.applicationContext, peerUid)
                .collect { presence -> value = presence }
        }
    }
    val inChatNowMs by produceState(
        initialValue = System.currentTimeMillis(),
        key1 = peerActiveChatPresence
    ) {
        value = System.currentTimeMillis()
        if (peerActiveChatPresence.first != null) {
            while (true) {
                delay(5_000L)
                value = System.currentTimeMillis()
            }
        }
    }
    val isPeerInChat = !isMessagingRestricted &&
        !peerUid.isNullOrBlank() &&
        peerActiveChatPresence.first == uiState.currentUserId &&
        (peerActiveChatPresence.second == null ||
            abs(inChatNowMs - peerActiveChatPresence.second!!.toDate().time) <= 65_000L)

    val peerTypingTs = if (!isMessagingRestricted && peerUid != null) {
        conversation?.typingBy?.get(peerUid)
    } else {
        null
    }
    val typingNowMs by produceState(
        initialValue = System.currentTimeMillis(),
        key1 = peerTypingTs,
        key2 = isMessagingRestricted
    ) {
        value = System.currentTimeMillis()
        if (peerTypingTs != null && !isMessagingRestricted) {
            while (true) {
                val now = System.currentTimeMillis()
                value = now
                if ((now - peerTypingTs.toDate().time) > TYPING_ACTIVE_WINDOW_MS) {
                    break
                }
                delay(450L)
            }
        }
    }
    val isPeerTyping = !isMessagingRestricted &&
        conversation?.isPeerTyping(uiState.currentUserId, typingNowMs) == true

    val peerRecordingTs = if (!isMessagingRestricted && peerUid != null) {
        conversation?.recordingBy?.get(peerUid)
    } else {
        null
    }
    val recordingNowMs by produceState(
        initialValue = System.currentTimeMillis(),
        key1 = peerRecordingTs,
        key2 = isMessagingRestricted
    ) {
        value = System.currentTimeMillis()
        if (peerRecordingTs != null && !isMessagingRestricted) {
            while (true) {
                val now = System.currentTimeMillis()
                value = now
                if ((now - peerRecordingTs.toDate().time) > RECORDING_ACTIVE_WINDOW_MS) {
                    break
                }
                delay(550L)
            }
        }
    }
    val isPeerRecording = !isMessagingRestricted &&
        conversation?.isPeerRecording(uiState.currentUserId, recordingNowMs) == true

    val isPeerUserDocVerified by produceState(
        initialValue = false,
        key1 = peerUid
    ) {
        if (peerUid.isNullOrBlank()) {
            value = false
        } else {
            val db = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            db.collection("users").document(peerUid)
                .snapshots()
                .map { snap -> snap.getBoolean("isVerified") ?: false }
                .catch { emit(false) }
                .collect { value = it }
        }
    }
    val isPeerVerified = (peerProfile?.isVerified == true) || isPeerUserDocVerified

    BackHandler(enabled = isSelectionMode) {
        isSelectionMode = false
        selectedMessageIds = emptySet()
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .background(SnapWhite),
            containerColor = SnapWhite,
            contentColor = SnapCharcoal,
            topBar = {
                if (isSelectionMode) {
                    Surface(color = SnapWhite, shadowElevation = 2.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(
                                    onClick = {
                                        isSelectionMode = false
                                        selectedMessageIds = emptySet()
                                    },
                                    modifier = Modifier.testTag("selection_mode_close_button")
                                ) {
                                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Exit selection mode", tint = SnapCharcoal)
                                }
                                Text(
                                    text = "${selectedMessageIds.size} selected",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SnapCharcoal
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        val allIds = uiState.messages.map { it.id }.toSet()
                                        if (selectedMessageIds.size == allIds.size) {
                                            selectedMessageIds = emptySet()
                                        } else {
                                            selectedMessageIds = allIds
                                        }
                                    },
                                    modifier = Modifier.testTag("selection_mode_select_all")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = "Select All",
                                        tint = SnapCharcoal
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (selectedMessageIds.isNotEmpty() && conversation != null) {
                                            showDeleteSelectedDialog = true
                                        }
                                    },
                                    enabled = selectedMessageIds.isNotEmpty(),
                                    modifier = Modifier.testTag("selection_mode_delete_selected")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete Selected",
                                        tint = if (selectedMessageIds.isNotEmpty()) SnapDangerRed else SnapMutedText
                                    )
                                }
                            }
                        }
                    }
                } else {
                    ConversationTopBar(
                    peerName = peerName,
                    peerProfile = peerProfile,
                    isPeerVerified = isPeerVerified,
                    isPeerInChat = isPeerInChat,
                    isPeerBlocked = uiState.isPeerBlocked,
                    isBlockedByPeer = uiState.isBlockedByPeer,
                    isPeerTyping = isPeerTyping,
                    isPeerRecording = isPeerRecording,
                    isMuted = isMuted,
                    screenshotAlertsEnabled = screenshotAlertsEnabled,
                    showMoreMenu = showMoreMenu,
                    onNavigateBack = {
                        onClearTyping()
                        if (wasRecordingNotified || isRecordingVoice) {
                            onRecordingAudioChange(false)
                        }
                        onNavigateBack()
                    },
                    onPeerProfileClick = { showPeerProfileSheet = true },
                    onAudioCallClick = { requestOrStartOutgoingCall(CallMediaType.AUDIO) },
                    onVideoCallClick = { requestOrStartOutgoingCall(CallMediaType.VIDEO) },
                    onToggleMoreMenu = { showMoreMenu = !showMoreMenu },
                    onDismissMoreMenu = { showMoreMenu = false },
                    onToggleMute = {
                        showMoreMenu = false
                        conversation?.let(onToggleMute)
                    },
                    onToggleScreenshotAlerts = {
                        showMoreMenu = false
                        val next = !screenshotAlertsEnabled
                        screenshotAlertsEnabled = next
                        StudyVerseScreenshotEventBus.setScreenshotAlertsEnabled(context, next)
                        floatingToastEvent = System.nanoTime() to if (next) {
                            "Screenshot & Save Alerts turned ON"
                        } else {
                            "Screenshot & Save Alerts turned OFF"
                        }
                    },
                    onClearChatClick = {
                        showMoreMenu = false
                        if (conversation != null) {
                            showClearChatDialog = true
                        }
                    },
                    onMarkAsDeleteClick = {
                        showMoreMenu = false
                        isSelectionMode = true
                        selectedMessageIds = emptySet()
                    },
                    onBlockToggle = {
                        showMoreMenu = false
                        if (peerUid != null) {
                            if (uiState.isPeerBlocked) {
                                onUnblockUser(peerUid)
                            } else {
                                onBlockUser(peerUid, "Blocked from conversation")
                            }
                        }
                    },
                    onReportClick = {
                        showMoreMenu = false
                        showReportDialog = true
                    }
                )
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(SnapWhite)
                    .padding(innerPadding)
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                if (uiState.isPeerBlocked && peerUid != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("chat_you_blocked_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = SnapDangerRed.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, SnapDangerRed.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "You blocked this user",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SnapDangerRed
                                )
                                Text(
                                    text = "You are no longer friends with $peerName and messaging is disabled.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SnapCharcoal.copy(alpha = 0.78f)
                                )
                            }
                            TextButton(
                                onClick = { onUnblockUser(peerUid) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_unblock_banner_button")
                            ) {
                                Text("Unblock", color = SnapPeerBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (uiState.isBlockedByPeer && peerUid != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("chat_blocked_by_peer_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = SnapDangerRed.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, SnapDangerRed.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Block,
                                contentDescription = null,
                                tint = SnapDangerRed,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "You are unavailable to this user",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SnapDangerRed
                                )
                                Text(
                                    text = "$peerName has restricted messaging and calls with you.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SnapCharcoal.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }
                } else if (!uiState.isPeerFriend && peerUid != null) {
                    val resolvedPeerForAdd = peerProfile ?: PublicUserDirectory(
                        uid = peerUid,
                        displayName = peerName
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("chat_not_friends_banner"),
                        shape = RoundedCornerShape(14.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Not friends with $peerName",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = SnapCharcoal
                                )
                                Text(
                                    text = when {
                                        uiState.incomingFriendRequest != null -> "$peerName sent you a friend request."
                                        uiState.outgoingFriendRequest != null -> "Friend request sent."
                                        else -> "Add them back to reconnect as friends."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SnapMutedText
                                )
                            }
                            when {
                                uiState.incomingFriendRequest != null -> {
                                    Button(
                                        onClick = { onAcceptFriendRequest(uiState.incomingFriendRequest) },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SnapPeerBlue,
                                            contentColor = SnapWhite
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("chat_accept_friend_banner_button")
                                    ) {
                                        Text("Accept", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                                uiState.outgoingFriendRequest != null -> {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = SnapLightGray
                                    ) {
                                        Text(
                                            text = "Requested",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SnapMutedText,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Button(
                                        onClick = { onSendFriendRequest(resolvedPeerForAdd) },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SnapPeerBlue,
                                            contentColor = SnapWhite
                                        ),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("chat_add_friend_banner_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add Friend", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                } else if (isMuted) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = SnapLightGray
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = SnapMutedText
                            )
                            Text(
                                text = "Notifications muted for this chat",
                                style = MaterialTheme.typography.labelMedium,
                                color = SnapMutedText
                            )
                        }
                    }
                }

                val activePermissionErr = if (!showMediaSheet) mediaPermissionError else null
                val activeErrorMsg = activePermissionErr ?: uiState.errorMessage
                if (activeErrorMsg != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = SnapDangerRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, SnapDangerRed.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = SnapDangerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = activeErrorMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SnapCharcoal
                                )
                            }
                            IconButton(
                                onClick = {
                                    mediaPermissionError = null
                                    onDismissBanner()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Dismiss error",
                                    tint = SnapMutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Messages feed + Theme Wallpaper + Peeking Avatar + Floating Toast
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(chatThemePalette.wallpaperBrush)
                        .testTag("chat_wallpaper_${activeChatTheme.id}"),
                    contentAlignment = Alignment.TopCenter
                ) {
                    ChatThemeWallpaperDecor(
                        preset = activeChatTheme,
                        palette = chatThemePalette,
                        modifier = Modifier.fillMaxSize()
                    )

                    if (uiState.messages.isEmpty() && optimisticMediaUploads.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 520.dp)
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (chatThemePalette.isDark) {
                                                Color.White.copy(alpha = 0.12f)
                                            } else {
                                                Color.White.copy(alpha = 0.85f)
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        tint = chatThemePalette.accentColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Text(
                                    text = "Chat with $peerName",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = chatThemePalette.emptyStateTitleColor,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Send a chat, photo, document, or voice note. Long-press any message to react, save, reply, forward, or edit.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = chatThemePalette.emptyStateSubtitleColor,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .widthIn(max = 820.dp)
                                .fillMaxSize()
                                .testTag("chat_messages_list"),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            itemsIndexed(
                                items = uiState.messages,
                                key = { _, msg -> msg.id },
                                contentType = { _, msg ->
                                    when {
                                        isChatSystemAlertMessage(msg) -> "system_alert"
                                        msg.isViewLimitedMedia -> "limited_media"
                                        else -> msg.messageType
                                    }
                                }
                            ) { index, message ->
                                if (isChatSystemAlertMessage(message)) {
                                    ChatSystemAlertPill(
                                        message = message,
                                        themePalette = chatThemePalette
                                    )
                                    return@itemsIndexed
                                }
                                val previous = uiState.messages.getOrNull(index - 1)
                                val isFirstInGroup = previous == null ||
                                    isChatSystemAlertMessage(previous) ||
                                    previous.senderUid != message.senderUid
                                val isMine = message.senderUid == uiState.currentUserId

                                SnapChatMessageRow(
                                    message = message,
                                    currentUid = uiState.currentUserId,
                                    isMine = isMine,
                                    isFirstInGroup = isFirstInGroup,
                                    isFirstMessageInList = index == 0,
                                    peerUid = peerUid,
                                    peerProfile = uiState.peerProfile,
                                    themePalette = chatThemePalette,
                                    fontStylePreset = selectedFontStyle,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = message.id in selectedMessageIds,
                                    onToggleSelection = {
                                        selectedMessageIds = if (message.id in selectedMessageIds) {
                                            selectedMessageIds - message.id
                                        } else {
                                            selectedMessageIds + message.id
                                        }
                                    },
                                    canSwipeReply = !isSelectionMode && !message.isDeleted && !isMessagingRestricted,
                                    onSwipeReply = {
                                        if (!message.isDeleted && !isMessagingRestricted) {
                                            showEmojiTray = false
                                            showFontStyleTray = false
                                            onSelectReplyTarget(message)
                                            focusComposerForReply()
                                        }
                                    },
                                    canSwipeEdit = isMine &&
                                        !message.isDeleted &&
                                        !isMessagingRestricted &&
                                        message.messageType == "text" &&
                                        message.text.isNotBlank(),
                                    onSwipeEdit = {
                                        if (isMine &&
                                            !message.isDeleted &&
                                            !isMessagingRestricted &&
                                            message.messageType == "text" &&
                                            message.text.isNotBlank()
                                        ) {
                                            showEmojiTray = false
                                            showFontStyleTray = false
                                            onStartEditMessage(message)
                                            focusComposerForReply()
                                        }
                                    },
                                    onRequestActions = {
                                        dismissKeyboardNow()
                                        showEmojiTray = false
                                        showFontStyleTray = false
                                        actionCandidateMessage = message
                                    },
                                    onOpenMediaViewer = { mediaMsg ->
                                        dismissKeyboardNow()
                                        showEmojiTray = false
                                        if (mediaMsg.isViewLimitedMedia) {
                                            if (mediaMsg.isViewLimitExhausted) {
                                                floatingToastEvent = System.nanoTime() to "Already opened — view limit reached"
                                            } else if (mediaMsg.senderUid == uiState.currentUserId) {
                                                floatingToastEvent = System.nanoTime() to "Sent as ${mediaMsg.maxViews}x view media (${mediaMsg.viewCount}/${mediaMsg.maxViews} opened)"
                                            } else {
                                                val nextViewCount = (mediaMsg.viewCount + 1).coerceAtMost(mediaMsg.maxViews)
                                                activeMediaViewerMessage = mediaMsg.copy(viewCount = nextViewCount)
                                                val convoId = conversation?.id
                                                if (!convoId.isNullOrBlank()) {
                                                    coroutineScope.launch {
                                                        incrementLimitedMediaViewCountInFirestore(
                                                            context = context.applicationContext,
                                                            conversationId = convoId,
                                                            messageId = mediaMsg.id,
                                                            currentViewCount = mediaMsg.viewCount,
                                                            maxViews = mediaMsg.maxViews
                                                        )
                                                    }
                                                }
                                            }
                                        } else {
                                            activeMediaViewerMessage = mediaMsg
                                        }
                                    },
                                    onToggleReaction = { emoji ->
                                        if (conversation != null) {
                                            onToggleReaction(conversation.id, message, emoji)
                                        }
                                    },
                                    onStopLiveLocation = {
                                        if (conversation != null) {
                                            onStopLiveLocation(conversation.id, message.id)
                                        }
                                    }
                                )
                            }

                            items(
                                items = optimisticMediaUploads,
                                key = { it.localId },
                                contentType = { "optimistic_media" }
                            ) { uploadItem ->
                                OptimisticMediaUploadBubble(
                                    item = uploadItem,
                                    themePalette = chatThemePalette,
                                    fontStylePreset = selectedFontStyle,
                                    onCancelUpload = { cancelOptimisticMediaUpload(uploadItem.localId) },
                                    onRetryUpload = { retryOptimisticMediaUpload(uploadItem.localId) },
                                    onDismissUpload = { dismissOptimisticMediaUpload(uploadItem.localId) }
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showJumpToBottom,
                        enter = fadeIn(tween(140)) + slideInVertically(tween(160)) { it / 2 },
                        exit = fadeOut(tween(120)) + slideOutVertically(tween(140)) { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 10.dp)
                    ) {
                        Surface(
                            onClick = {
                                val targetIndex = (uiState.messages.size + optimisticMediaUploads.size - 1).coerceAtLeast(0)
                                coroutineScope.launch {
                                    listState.scrollToItem(targetIndex)
                                }
                            },
                            shape = CircleShape,
                            color = if (chatThemePalette.isDark) Color(0xFF202C33) else SnapWhite,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (chatThemePalette.isDark) Color(0xFF2F3E46) else Color(0xFFDCD6CC)
                            ),
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .testTag("chat_jump_to_bottom_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardDoubleArrowDown,
                                    contentDescription = "Jump to latest message",
                                    tint = if (chatThemePalette.isDark) Color(0xFFAEBAC1) else Color(0xFF54656F),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = floatingToastEvent != null,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },
                        exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { it / 2 },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp, start = 20.dp, end = 20.dp)
                    ) {
                        val toastText = floatingToastEvent?.second.orEmpty()
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SnapCharcoal.copy(alpha = 0.92f),
                            shadowElevation = 4.dp,
                            modifier = Modifier.testTag("chat_floating_toast")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = SnapPeerBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = toastText,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                    color = SnapWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isPeerTyping || isPeerRecording,
                        enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it },
                        exit = fadeOut(tween(160)) + slideOutVertically(tween(160)) { it },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 54.dp)
                    ) {
                        PeerTypingPeekAvatar(
                            peerName = peerName,
                            photoUrl = peerProfile?.photoUrl,
                            isRecording = isPeerRecording
                        )
                    }
                }

                // Bottom Composer Dock
                Surface(
                    color = SnapWhite,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 1.dp, color = SnapHairline)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.editingMessage != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SnapOffWhite,
                                    border = BorderStroke(1.dp, SnapHairline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.5.dp)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(SnapMyRed)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "EDITING MESSAGE",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.5.sp
                                                ),
                                                color = SnapMyRed
                                            )
                                            Text(
                                                text = uiState.editingMessage.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SnapCharcoal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = onCancelEditMessage,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("chat_cancel_edit_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Cancel editing",
                                                tint = SnapMutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            } else if (uiState.replyingToMessage != null) {
                                val replyTargetIsMine = uiState.replyingToMessage.senderUid == uiState.currentUserId
                                val replyBarColor = if (replyTargetIsMine) SnapMyRed else SnapPeerBlue
                                val replyHeader = if (replyTargetIsMine) "ME" else peerName.uppercase(Locale.getDefault())
                                val replySummary = messagePreviewSummary(uiState.replyingToMessage)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SnapOffWhite,
                                    border = BorderStroke(1.dp, SnapHairline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(IntrinsicSize.Min)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(2.5.dp)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(replyBarColor)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = replyHeader,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.5.sp
                                                ),
                                                color = replyBarColor
                                            )
                                            Text(
                                                text = replySummary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SnapCharcoal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(
                                            onClick = { onSelectReplyTarget(null) },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Cancel reply",
                                                tint = SnapMutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val stagedNonInstantMedia = uiState.validatedPendingMedia?.takeIf {
                                it.kind != ChatMediaKind.IMAGE && it.kind != ChatMediaKind.VIDEO
                            }
                            if (stagedNonInstantMedia != null ||
                                (uiState.validatedPendingMedia == null && uiState.mediaStoragePendingMessage != null)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SnapOffWhite,
                                    border = BorderStroke(1.dp, SnapHairline)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stagedNonInstantMedia?.let {
                                                    "Ready ${it.kind.label}: ${it.displayName} (${it.formattedSize})"
                                                } ?: "Attachment",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = SnapCharcoal
                                            )
                                            Text(
                                                text = uiState.mediaStoragePendingMessage ?: "Ready to send",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SnapMutedText
                                            )
                                        }
                                        IconButton(
                                            onClick = onClearPendingMedia,
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Clear attachment notice",
                                                tint = SnapMutedText,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (isRecordingVoice) {
                                InlineVoiceRecordingBar(
                                    elapsedSeconds = voiceElapsedSeconds,
                                    onCancel = { cancelInlineVoiceRecording() },
                                    onSend = { sendInlineVoiceRecording() }
                                )
                            } else {
                                ChatInputBar(
                                    controller = composerController,
                                    isMessagingRestricted = isMessagingRestricted,
                                    isPeerBlocked = uiState.isPeerBlocked,
                                    isBlockedByPeer = uiState.isBlockedByPeer,
                                    isEditing = uiState.editingMessage != null,
                                    isSending = uiState.isSending,
                                    hasReadyCloudMedia = uiState.validatedPendingMedia != null && CloudinaryConfig.isConfigured(),
                                    showEmojiTray = showEmojiTray,
                                    showFontStyleTray = showFontStyleTray,
                                    selectedFontStyle = selectedFontStyle,
                                    focusRequester = composerFocusRequester,
                                    onTextChange = onComposerTextChange,
                                    onCameraClick = { handleCameraCaptureClick() },
                                    onMicClick = { startInlineVoiceRecording() },
                                    onToggleEmojiTray = {
                                        val next = !showEmojiTray
                                        showEmojiTray = next
                                        if (next) showFontStyleTray = false
                                    },
                                    onToggleFontStyleTray = {
                                        val next = !showFontStyleTray
                                        showFontStyleTray = next
                                        if (next) showEmojiTray = false
                                    },
                                    onAttachClick = { showMediaSheet = true },
                                    onSend = { draft ->
                                        composerController.text = ""
                                        handleSendAction(draft)
                                    }
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showEmojiTray && !isMessagingRestricted && !isRecordingVoice,
                            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            ChatEmojiPickerTray(
                                onSelectEmoji = { emoji ->
                                    composerController.append(emoji)
                                    onComposerTextChange(composerController.text)
                                },
                                onClose = { showEmojiTray = false }
                            )
                        }

                        AnimatedVisibility(
                            visible = showFontStyleTray && !isMessagingRestricted && !isRecordingVoice,
                            enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            ChatFontStylePickerTray(
                                selectedStyle = selectedFontStyle,
                                onSelectStyle = { style ->
                                    selectedFontStyle = style
                                    saveChatFontStyle(context, style)
                                },
                                onClose = { showFontStyleTray = false }
                            )
                        }
                    }
                }
            }
        }

        // Snapchat-Style Dimmed Long-Press Overlay (Floating Preview Card + Live Reaction Pill + Action Sheet)
        if (actionCandidateMessage != null && conversation != null) {
            val target = actionCandidateMessage!!
            val isMine = target.senderUid == uiState.currentUserId
            val isSaved = uiState.currentUserId in target.savedBy
            val selectedEmoji = target.reactions[uiState.currentUserId]

            BackHandler {
                actionCandidateMessage = null
            }

            SnapchatMessageActionOverlay(
                message = target,
                isMine = isMine,
                peerName = peerName,
                isSaved = isSaved,
                notifyWithChatPreview = notifyWithChatPreview,
                selectedReactionEmoji = selectedEmoji,
                fontStylePreset = selectedFontStyle,
                onReact = { emoji ->
                    onToggleReaction(conversation.id, target, emoji)
                    coroutineScope.launch {
                        delay(720L)
                        if (actionCandidateMessage?.id == target.id) {
                            actionCandidateMessage = null
                        }
                    }
                },
                onToggleSave = {
                    onToggleSaveMessage(conversation.id, target)
                    actionCandidateMessage = null
                },
                onSaveToDevice = if (!target.isDeleted &&
                    !target.isViewLimitedMedia &&
                    !target.mediaUrl.isNullOrBlank() &&
                    target.messageType in setOf("image", "video", "voice_note")
                ) {
                    {
                        actionCandidateMessage = null
                        triggerSaveMediaToDevice(target)
                    }
                } else {
                    null
                },
                onToggleNotifyPreview = {
                    val enabled = onToggleNotifyWithChatPreview()
                    actionCandidateMessage = null
                    floatingToastEvent = System.nanoTime() to if (enabled) {
                        "Chat preview notifications enabled"
                    } else {
                        "Chat preview hidden in notifications"
                    }
                },
                onCopy = {
                    clipboardManager.setText(AnnotatedString(target.text))
                    actionCandidateMessage = null
                    floatingToastEvent = System.nanoTime() to "Message copied"
                },
                onEdit = {
                    onStartEditMessage(target)
                    actionCandidateMessage = null
                },
                onRequestDelete = {
                    actionCandidateMessage = null
                    deleteConfirmCandidate = target
                },
                onReply = {
                    onSelectReplyTarget(target)
                    actionCandidateMessage = null
                },
                onForward = {
                    actionCandidateMessage = null
                    forwardCandidateMessage = target
                },
                onSnapReply = {
                    onSelectReplyTarget(target)
                    actionCandidateMessage = null
                    handleCameraCaptureClick()
                },
                onDismiss = { actionCandidateMessage = null }
            )
        }

        // In-App Full-Screen Image & Video Media Viewer (Pinch-to-Zoom + Native ExoPlayer + Save & Reply)
        activeMediaViewerMessage?.let { mediaMsg ->
            BackHandler {
                activeMediaViewerMessage = null
            }
            InAppChatMediaViewerOverlay(
                message = mediaMsg,
                senderLabel = if (mediaMsg.senderUid == uiState.currentUserId) "You" else peerName,
                allowSave = !mediaMsg.isViewLimitedMedia,
                onSaveToDevice = {
                    if (!mediaMsg.isViewLimitedMedia) {
                        triggerSaveMediaToDevice(mediaMsg)
                    }
                },
                onReply = {
                    onSelectReplyTarget(mediaMsg)
                    activeMediaViewerMessage = null
                },
                onDismiss = {
                    activeMediaViewerMessage = null
                }
            )
        }

        // Pre-Send Media Preview & View-Once / View-Twice (∞ / 1x / 2x) Selector Overlay
        stagedMediaForPreview?.let { (mediaUri, mediaKind) ->
            fun dismissStagedPreview() {
                stagedMediaForPreview = null
                if (mediaUri.scheme == "file" && !mediaUri.path.isNullOrBlank()) {
                    val file = File(mediaUri.path!!)
                    if (file.name.startsWith("outbound_media_") || file.name.startsWith("chat_capture_")) {
                        runCatching { file.delete() }
                    }
                }
            }
            BackHandler {
                dismissStagedPreview()
            }
            MediaSendPreviewOverlay(
                uri = mediaUri,
                kind = mediaKind,
                peerName = peerName,
                initialCaption = composerController.text,
                onDismiss = { dismissStagedPreview() },
                onSend = { caption, selectedMaxViews ->
                    stagedMediaForPreview = null
                    composerController.text = ""
                    onComposerTextChange("")
                    startInstantMediaUpload(
                        uri = mediaUri,
                        kind = mediaKind,
                        captionOverride = caption,
                        maxViews = selectedMaxViews
                    )
                }
            )
        }
    }

    if (uiState.activeCall.lifecycleState != CallLifecycleState.IDLE) {
        CallArchitectureSheet(
            peerName = peerName,
            initialCallType = uiState.activeCall.callType,
            callState = uiState.activeCall,
            peerPhotoUrl = peerProfile?.photoUrl,
            currentUserName = uiState.currentUserProfile?.displayName?.takeIf { it.isNotBlank() } ?: "Me",
            currentUserPhotoUrl = uiState.currentUserProfile?.photoUrl,
            onToggleMute = onToggleCallMute,
            onToggleCamera = onToggleCallCamera,
            onToggleSpeaker = onToggleCallSpeaker,
            onSwitchCamera = onSwitchCallCamera,
            onEndCall = onEndCall,
            onDismiss = onDismissCallSheet
        )
    }

    if (showMediaSheet) {
        MediaAndVoiceAttachmentSheet(
            permissionError = mediaPermissionError,
            onPickPhoto = {
                mediaPermissionError = null
                try {
                    // Launch system gallery without disturbing any active call session
                    isSystemPickerInFlight = true
                    imagePickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } catch (_: Throwable) {
                    isSystemPickerInFlight = false
                    showMediaSendError("Could not send media, try a smaller file")
                }
            },
            onCaptureCamera = {
                showMediaSheet = false
                handleCameraCaptureClick()
            },
            onPickVideo = {
                mediaPermissionError = null
                try {
                    // Launch system gallery without disturbing any active call session
                    isSystemPickerInFlight = true
                    videoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                } catch (_: Throwable) {
                    isSystemPickerInFlight = false
                    showMediaSendError("Could not send media, try a smaller file")
                }
            },
            onPickDocument = {
                mediaPermissionError = null
                try {
                    isSystemPickerInFlight = true
                    documentPickerLauncher.launch(
                        arrayOf(
                            "application/pdf",
                            "text/plain",
                            "application/msword",
                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        )
                    )
                } catch (_: Throwable) {
                    isSystemPickerInFlight = false
                    showMediaSendError("Could not send media, try a smaller file")
                }
            },
            onStartVoice = {
                showMediaSheet = false
                startInlineVoiceRecording()
            },
            onShareLocation = {
                showMediaSheet = false
                handleLocationShareClick()
            },
            onDismiss = { showMediaSheet = false }
        )
    }

    if (showLocationSheet) {
        LocationShareBottomSheet(
            isLoading = isLoadingLocation,
            resolvedLocation = resolvedDeviceLocation,
            errorMessage = locationResolveError,
            onRetry = { fetchLocationAndOpenSheet() },
            onSendCurrentLocation = { loc ->
                showLocationSheet = false
                onSendLocationMessage(context, loc, false, null)
            },
            onSendLiveLocation = { loc, durationMins ->
                showLocationSheet = false
                onSendLocationMessage(context, loc, true, durationMins)
            },
            onDismiss = { showLocationSheet = false }
        )
    }

    if (deleteConfirmCandidate != null && conversation != null) {
        val deleteTarget = deleteConfirmCandidate!!
        val deleteIsMine = deleteTarget.senderUid == uiState.currentUserId
        BackHandler { deleteConfirmCandidate = null }
        ModalBottomSheet(
            onDismissRequest = { deleteConfirmCandidate = null },
            containerColor = SnapWhite,
            contentColor = SnapCharcoal
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Delete Message",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = SnapCharcoal
                )
                MediaSheetActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Delete for Me",
                    subtitle = "Remove this message from your view only",
                    tint = SnapDangerRed,
                    onClick = {
                        onDeleteMessageForMe(conversation.id, deleteTarget.id)
                        deleteConfirmCandidate = null
                    },
                    modifier = Modifier.testTag("message_action_delete_for_me")
                )
                if (deleteIsMine && !deleteTarget.isDeleted) {
                    MediaSheetActionRow(
                        icon = Icons.Rounded.DeleteSweep,
                        title = "Delete for Everyone",
                        subtitle = "Permanently remove this message for both users",
                        tint = SnapDangerRed,
                        onClick = {
                            onDeleteMessageForEveryone(conversation.id, deleteTarget.id)
                            deleteConfirmCandidate = null
                        },
                        modifier = Modifier.testTag("message_action_delete_for_everyone")
                    )
                }
                OutlinedButton(
                    onClick = { deleteConfirmCandidate = null },
                    border = BorderStroke(1.dp, SnapHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel", color = SnapCharcoal)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (forwardCandidateMessage != null) {
        val forwardTargetMsg = forwardCandidateMessage!!
        BackHandler { forwardCandidateMessage = null }
        ForwardMessageSheet(
            targets = uiState.forwardTargets,
            messageSummary = messagePreviewSummary(forwardTargetMsg),
            onSelectTarget = { target ->
                onForwardMessage(forwardTargetMsg, target)
                forwardCandidateMessage = null
            },
            onDismiss = { forwardCandidateMessage = null }
        )
    }

    
    if (showDeleteSelectedDialog && conversation != null) {
        val selectedMessages = uiState.messages.filter { it.id in selectedMessageIds }
        val hasOwnSelected = selectedMessages.any { it.senderUid == uiState.currentUserId }
        val hasPeerSelected = selectedMessages.any { it.senderUid != uiState.currentUserId }
        AlertDialog(
            onDismissRequest = { showDeleteSelectedDialog = false },
            title = { Text("Delete ${selectedMessageIds.size} selected messages?") },
            text = {
                Text(
                    if (hasOwnSelected && hasPeerSelected) {
                        "Delete for Everyone removes your own sent messages for everyone and deletes received messages for you."
                    } else if (hasOwnSelected) {
                        "Choose whether to delete these messages only for you or for everyone."
                    } else {
                        "These messages were sent by $peerName and can be deleted for you."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val convoId = conversation.id
                        selectedMessageIds.forEach { msgId ->
                            onDeleteMessageForMe(convoId, msgId)
                        }
                        showDeleteSelectedDialog = false
                        isSelectionMode = false
                        selectedMessageIds = emptySet()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SnapDangerRed)
                ) {
                    Text("Delete for Me")
                }
            },
            dismissButton = {
                if (hasOwnSelected) {
                    TextButton(
                        onClick = {
                            val convoId = conversation.id
                            selectedMessages.forEach { msg ->
                                if (msg.senderUid == uiState.currentUserId) {
                                    onDeleteMessageForEveryone(convoId, msg.id)
                                } else {
                                    onDeleteMessageForMe(convoId, msg.id)
                                }
                            }
                            showDeleteSelectedDialog = false
                            isSelectionMode = false
                            selectedMessageIds = emptySet()
                        }
                    ) {
                        Text("Delete for Everyone", color = SnapDangerRed)
                    }
                } else {
                    TextButton(onClick = { showDeleteSelectedDialog = false }) {
                        Text("Cancel", color = SnapCharcoal)
                    }
                }
            }
        )
    }

    if (showClearChatDialog && conversation != null) {
        AlertDialog(
            onDismissRequest = { showClearChatDialog = false },
            containerColor = SnapWhite,
            titleContentColor = SnapCharcoal,
            textContentColor = SnapMutedText,
            title = { Text("Clear Chat?") },
            text = {
                Text("All current messages in this conversation will be cleared for you. Other participants will still see them.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearChat(conversation.id)
                        showClearChatDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SnapDangerRed),
                    modifier = Modifier.testTag("confirm_clear_chat_button")
                ) {
                    Text("Clear Chat", color = SnapWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatDialog = false }) {
                    Text("Cancel", color = SnapCharcoal)
                }
            }
        )
    }

    if (showMarkAsDeleteDialog && conversation != null) {
        AlertDialog(
            onDismissRequest = { showMarkAsDeleteDialog = false },
            containerColor = SnapWhite,
            titleContentColor = SnapCharcoal,
            textContentColor = SnapMutedText,
            title = { Text("Mark chat as deleted?") },
            text = {
                Text("This will hide this chat thread from your inbox. You can search or start a new chat anytime.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMarkAsDeleted(conversation.id)
                        showMarkAsDeleteDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SnapDangerRed),
                    modifier = Modifier.testTag("confirm_mark_delete_chat_button")
                ) {
                    Text("Mark as Delete", color = SnapWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMarkAsDeleteDialog = false }) {
                    Text("Cancel", color = SnapCharcoal)
                }
            }
        )
    }

    if (showReportDialog && peerUid != null) {
        var isSubmittingReport by remember { mutableStateOf(false) }
        ReportUserBottomSheet(
            peerName = peerName,
            isAlreadyBlocked = uiState.isPeerBlocked,
            isSubmitting = isSubmittingReport,
            onDismiss = { if (!isSubmittingReport) showReportDialog = false },
            onSubmitReport = { reason, details, alsoBlock ->
                if (isSubmittingReport) return@ReportUserBottomSheet
                isSubmittingReport = true
                coroutineScope.launch {
                    val result = submitSafetyReportToFirestore(
                        context = context.applicationContext,
                        reportedUid = peerUid,
                        reportedName = peerName,
                        reporterName = resolveMyAlertDisplayName(),
                        reason = reason,
                        details = details
                    )
                    isSubmittingReport = false
                    if (result.isSuccess) {
                        if (alsoBlock && !uiState.isPeerBlocked) {
                            onBlockUser(peerUid, "Blocked with report: $reason")
                        }
                        showReportDialog = false
                        floatingToastEvent = System.nanoTime() to if (alsoBlock && !uiState.isPeerBlocked) {
                            "Report sent & $peerName blocked"
                        } else {
                            "Report submitted. Thank you for helping keep StudyVerse safe."
                        }
                    } else {
                        // Fallback to ViewModel handler if needed
                        onReportUser(peerUid, reason, details)
                        if (alsoBlock && !uiState.isPeerBlocked) {
                            onBlockUser(peerUid, "Blocked with report: $reason")
                        }
                        showReportDialog = false
                    }
                }
            }
        )
    }

    if (showPeerProfileSheet && peerUid != null) {
        val resolvedPeer = peerProfile ?: PublicUserDirectory(
            uid = peerUid,
            displayName = peerName
        )
        val friendsSinceTs by produceState<Timestamp?>(
            initialValue = conversation?.createdAt,
            key1 = uiState.currentUserId,
            key2 = peerUid
        ) {
            val fetched = fetchFriendshipSinceTimestamp(
                context = context.applicationContext,
                currentUid = uiState.currentUserId,
                peerUid = peerUid
            )
            if (fetched != null) {
                value = fetched
            }
        }
        PeerProfileBottomSheet(
            peer = resolvedPeer,
            isSelf = resolvedPeer.uid == uiState.currentUserId,
            isFriend = uiState.isPeerFriend,
            friendsSince = friendsSinceTs,
            hasIncomingRequest = uiState.incomingFriendRequest != null,
            hasOutgoingRequest = uiState.outgoingFriendRequest != null,
            isBlocked = uiState.isPeerBlocked,
            isBlockedByPeer = uiState.isBlockedByPeer,
            currentChatThemeId = activeChatTheme.id,
            onSelectChatTheme = conversation?.let { convo ->
                { selectedTheme ->
                    selectedThemeOverride = selectedTheme
                    coroutineScope.launch {
                        val res = updateConversationChatThemeInFirestore(
                            context = context,
                            conversationId = convo.id,
                            theme = selectedTheme
                        )
                        if (res.isSuccess) {
                            floatingToastEvent = System.nanoTime() to "Chat theme: ${selectedTheme.chipLabel}"
                        } else {
                            selectedThemeOverride = null
                            floatingToastEvent = System.nanoTime() to "Could not update chat theme"
                        }
                    }
                }
            },
            onAudioCallClick = if (!isMessagingRestricted) {
                {
                    showPeerProfileSheet = false
                    requestOrStartOutgoingCall(CallMediaType.AUDIO)
                }
            } else {
                null
            },
            onVideoCallClick = if (!isMessagingRestricted) {
                {
                    showPeerProfileSheet = false
                    requestOrStartOutgoingCall(CallMediaType.VIDEO)
                }
            } else {
                null
            },
            onMessageClick = if (!isMessagingRestricted) {
                { showPeerProfileSheet = false }
            } else {
                null
            },
            onAddFriendClick = if (!uiState.isPeerFriend &&
                uiState.incomingFriendRequest == null &&
                uiState.outgoingFriendRequest == null &&
                !isMessagingRestricted
            ) {
                {
                    onSendFriendRequest(resolvedPeer)
                    showPeerProfileSheet = false
                }
            } else {
                null
            },
            onAcceptRequestClick = uiState.incomingFriendRequest?.let { req ->
                {
                    onAcceptFriendRequest(req)
                    showPeerProfileSheet = false
                }
            },
            onUnblockClick = if (uiState.isPeerBlocked) {
                {
                    onUnblockUser(peerUid)
                    showPeerProfileSheet = false
                }
            } else {
                null
            },
            onDismiss = { showPeerProfileSheet = false }
        )
    }
}

@Composable
private fun InlineVoiceRecordingBar(
    elapsedSeconds: Long,
    onCancel: () -> Unit,
    onSend: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "inlineVoiceRecording")
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(550, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recDotAlpha"
    )
    val wavePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "recWavePhase"
    )

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = SnapLightGray,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_inline_recording_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onCancel,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_recording_cancel_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Cancel voice note",
                    tint = SnapDangerRed,
                    modifier = Modifier.size(22.dp)
                )
            }

            Box(
                modifier = Modifier
                    .size(9.dp)
                    .alpha(dotAlpha)
                    .clip(CircleShape)
                    .background(SnapMyRed)
            )

            Text(
                text = formatDurationSeconds(elapsedSeconds),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = SnapCharcoal
            )

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.5.dp, Alignment.CenterHorizontally)
            ) {
                repeat(18) { index ->
                    val wave = (sin(wavePhase + index * 0.55f) + 1f) * 0.5f
                    val barHeightDp = 6f + wave * 16f
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(barHeightDp.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SnapMyRed.copy(alpha = 0.55f + wave * 0.45f))
                    )
                }
            }

            IconButton(
                onClick = onSend,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_recording_send_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SnapMyRed),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send voice note",
                        tint = SnapWhite,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ConversationTopBar(
    peerName: String,
    peerProfile: PublicUserDirectory?,
    isPeerVerified: Boolean,
    isPeerInChat: Boolean,
    isPeerBlocked: Boolean,
    isBlockedByPeer: Boolean,
    isPeerTyping: Boolean,
    isPeerRecording: Boolean,
    isMuted: Boolean,
    screenshotAlertsEnabled: Boolean,
    showMoreMenu: Boolean,
    onNavigateBack: () -> Unit,
    onPeerProfileClick: () -> Unit,
    onAudioCallClick: () -> Unit,
    onVideoCallClick: () -> Unit,
    onToggleMoreMenu: () -> Unit,
    onDismissMoreMenu: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleScreenshotAlerts: () -> Unit,
    onClearChatClick: () -> Unit,
    onMarkAsDeleteClick: () -> Unit,
    onBlockToggle: () -> Unit,
    onReportClick: () -> Unit
) {
    val presenceNowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(15_000L)
            value = System.currentTimeMillis()
        }
    }
    val peerActivelyOnline = !isPeerBlocked && !isBlockedByPeer && peerProfile?.isActivelyOnline() == true
    Surface(color = SnapWhite) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowBackIosNew,
                            contentDescription = "Back to Inbox",
                            tint = SnapCharcoal,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onPeerProfileClick)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("chat_peer_profile_button")
                    ) {
                        Box(modifier = Modifier.size(38.dp)) {
                            if (!peerProfile?.photoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = peerProfile?.photoUrl,
                                    contentDescription = "$peerName photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .border(1.dp, SnapHairline, CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(SnapLightGray)
                                        .border(1.dp, SnapHairline, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = peerName.take(1).uppercase(Locale.getDefault()),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = SnapPeerBlue
                                    )
                                }
                            }
                            if (peerActivelyOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .align(Alignment.BottomEnd)
                                        .clip(CircleShape)
                                        .background(SnapOnlineGreen)
                                        .border(1.5.dp, SnapWhite, CircleShape)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = peerName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = SnapCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (isPeerVerified) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified user",
                                        tint = Color(0xFF1D9BF0),
                                        modifier = Modifier
                                            .size(16.dp)
                                            .testTag("chat_peer_verified_badge")
                                    )
                                }
                            }
                            val subtitle = buildPresenceSubtitle(
                                peerProfile = peerProfile,
                                isPeerBlocked = isPeerBlocked,
                                isBlockedByPeer = isBlockedByPeer,
                                nowMs = presenceNowMs
                            )
                            val recordingPulseTransition = rememberInfiniteTransition(label = "peerRecordingHeaderPulse")
                            val recordingAlpha by recordingPulseTransition.animateFloat(
                                initialValue = 0.55f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "peerRecordingAlpha"
                            )
                            Text(
                                text = when {
                                    isPeerRecording -> "Recording audio..."
                                    isPeerTyping -> "Typing..."
                                    isPeerInChat -> "In chat"
                                    else -> subtitle
                                },
                                style = if (isPeerRecording || isPeerTyping || isPeerInChat) {
                                    MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp
                                    )
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                color = when {
                                    isPeerRecording -> SnapMyRed.copy(alpha = recordingAlpha)
                                    isPeerTyping -> SnapPeerBlue
                                    isPeerInChat -> SnapOnlineGreen
                                    peerActivelyOnline -> SnapOnlineGreen
                                    else -> SnapMutedText
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = when {
                                    isPeerRecording -> Modifier.testTag("chat_recording_header_indicator")
                                    isPeerTyping -> Modifier.testTag("chat_typing_header_indicator")
                                    isPeerInChat -> Modifier.testTag("chat_peer_in_chat_header_indicator")
                                    peerActivelyOnline -> Modifier.testTag("chat_online_header_indicator")
                                    else -> Modifier
                                }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onAudioCallClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_audio_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Start WebRTC audio call",
                            tint = SnapCharcoal
                        )
                    }
                    IconButton(
                        onClick = onVideoCallClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Start WebRTC video call",
                            tint = SnapCharcoal
                        )
                    }
                    Box {
                        IconButton(
                            onClick = onToggleMoreMenu,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("chat_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "Conversation actions",
                                tint = SnapCharcoal
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = onDismissMoreMenu,
                            containerColor = SnapWhite
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isMuted) "Unmute Notifications" else "Mute Notifications",
                                        color = SnapCharcoal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isMuted) {
                                            Icons.Rounded.NotificationsActive
                                        } else {
                                            Icons.Rounded.NotificationsOff
                                        },
                                        contentDescription = null,
                                        tint = SnapCharcoal
                                    )
                                },
                                onClick = onToggleMute
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (screenshotAlertsEnabled) {
                                            "Screenshot & Save Alerts: ON"
                                        } else {
                                            "Screenshot & Save Alerts: OFF"
                                        },
                                        color = SnapCharcoal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Security,
                                        contentDescription = null,
                                        tint = if (screenshotAlertsEnabled) SnapPeerBlue else SnapMutedText
                                    )
                                },
                                onClick = onToggleScreenshotAlerts,
                                modifier = Modifier.testTag("chat_screenshot_alerts_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text("Clear Chat", color = SnapCharcoal) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteSweep,
                                        contentDescription = null,
                                        tint = SnapCharcoal
                                    )
                                },
                                onClick = onClearChatClick,
                                modifier = Modifier.testTag("chat_clear_menu_item")
                            )
                            DropdownMenuItem(
                                text = { Text("Mark as Delete", color = SnapCharcoal) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = SnapCharcoal
                                    )
                                },
                                onClick = {
                                    onDismissMoreMenu()
                                    onMarkAsDeleteClick()
                                },
                                modifier = Modifier.testTag("chat_mark_delete_menu_item")
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (isPeerBlocked) "Unblock User" else "Block User",
                                        color = SnapCharcoal
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = null,
                                        tint = SnapCharcoal
                                    )
                                },
                                onClick = onBlockToggle
                            )
                            DropdownMenuItem(
                                text = { Text("Report User", color = SnapDangerRed) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Flag,
                                        contentDescription = null,
                                        tint = SnapDangerRed
                                    )
                                },
                                onClick = onReportClick
                            )
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 1.dp, color = SnapHairline)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun SnapChatMessageRow(
    message: ChatMessageDoc,
    currentUid: String,
    isMine: Boolean,
    isFirstInGroup: Boolean,
    isFirstMessageInList: Boolean,
    peerUid: String?,
    peerProfile: PublicUserDirectory? = null,
    themePalette: ChatThemeVisualPalette,
    fontStylePreset: ChatMessageFontStyle = ChatMessageFontStyle.DEFAULT,
    isSelectionMode: Boolean = false,
    isSelected: Boolean = false,
    onToggleSelection: () -> Unit = {},
    canSwipeReply: Boolean = true,
    onSwipeReply: () -> Unit = {},
    canSwipeEdit: Boolean = false,
    onSwipeEdit: () -> Unit = {},
    onRequestActions: () -> Unit,
    onOpenMediaViewer: (ChatMessageDoc) -> Unit,
    onToggleReaction: (String) -> Unit,
    onStopLiveLocation: () -> Unit = {}
) {
    val accentColor = if (isMine) themePalette.sentHeaderColor else themePalette.receivedHeaderColor
    val bubbleBgColor = if (isMine) themePalette.sentBubbleColor else themePalette.receivedBubbleColor
    val bubbleBorderColor = if (isMine) themePalette.sentBubbleBorder else themePalette.receivedBubbleBorder
    val primaryTextColor = if (isMine) themePalette.sentTextColor else themePalette.receivedTextColor
    val metaTextColor = if (isMine) themePalette.sentMetaColor else themePalette.receivedMetaColor
    val replyBgColor = if (isMine) themePalette.sentReplySurface else themePalette.receivedReplySurface

    val haptic = LocalHapticFeedback.current
    val swipeScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val maxSwipePx = remember(density) { with(density) { 80.dp.toPx() } }
    val replyTriggerPx = remember(density) { with(density) { 50.dp.toPx() } }
    val swipeOffsetX = remember(message.id) { Animatable(0f) }
    var thresholdHapticFired by remember(message.id) { mutableStateOf(false) }

    val isSavedAny = !message.isDeleted && message.savedBy.isNotEmpty()
    val timeLabel = remember(message.createdAt) {
        val ms = message.createdAt?.toDate()?.time
        if (ms == null) {
            "Sending..."
        } else {
            CHAT_TIME_FORMATTER.get()?.format(Date(ms))?.lowercase(Locale.getDefault()) ?: ""
        }
    }
    val receiptStage = remember(
        isMine,
        message.isDeleted,
        message.createdAt,
        message.readByUids,
        peerUid,
        peerProfile?.isActivelyOnline(),
        peerProfile?.updatedAt,
        peerProfile?.lastSeenAt
    ) {
        if (!isMine || message.isDeleted || message.createdAt == null) {
            OutgoingReceiptStage.SENT
        } else {
            val isOpened = if (peerUid != null) {
                peerUid in message.readByUids
            } else {
                message.readByUids.size >= 2
            }
            if (isOpened) {
                OutgoingReceiptStage.OPENED
            } else {
                val msgCreatedMs = message.createdAt.toDate().time
                val peerUpdatedMs = peerProfile?.updatedAt?.toDate()?.time
                val peerLastSeenMs = peerProfile?.lastSeenAt?.toDate()?.time
                val latestPeerActivityMs = listOfNotNull(peerUpdatedMs, peerLastSeenMs).maxOrNull()
                val nowMs = System.currentTimeMillis()
                val isPeerActiveNow = peerProfile?.isActivelyOnline() == true &&
                    latestPeerActivityMs != null &&
                    (nowMs - latestPeerActivityMs) <= PRESENCE_ACTIVE_WINDOW_MS
                val wasSyncedAfterSend = latestPeerActivityMs != null &&
                    latestPeerActivityMs >= msgCreatedMs
                if (isPeerActiveNow || wasSyncedAfterSend) {
                    OutgoingReceiptStage.DELIVERED
                } else {
                    OutgoingReceiptStage.SENT
                }
            }
        }
    }

    val groupedReactions = remember(message.reactions, currentUid) {
        message.reactions.entries
            .groupBy { it.value }
            .map { (emoji, entries) ->
                Triple(emoji, entries.size, entries.any { it.key == currentUid })
            }
    }

    val isLocationCard = !message.isDeleted &&
        message.messageType == "location" &&
        message.locationLat != null &&
        message.locationLng != null
    val showTextLine = message.isDeleted || (
        message.text.isNotBlank() &&
            message.messageType != "voice_note" &&
            !isLocationCard &&
            !isAutoGeneratedMediaPlaceholderText(message)
        )
    val isSingleEmoji = remember(message.text, message.isDeleted, message.mediaUrl) {
        !message.isDeleted &&
            message.mediaUrl.isNullOrBlank() &&
            isSingleEmojiMessage(message.text)
    }

    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = 12.dp,
            topEnd = if (isFirstInGroup) 4.dp else 12.dp,
            bottomStart = 12.dp,
            bottomEnd = 12.dp
        )
    } else {
        RoundedCornerShape(
            topStart = if (isFirstInGroup) 4.dp else 12.dp,
            topEnd = 12.dp,
            bottomStart = 12.dp,
            bottomEnd = 12.dp
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (isFirstInGroup && !isFirstMessageInList) {
                    Modifier.padding(top = 4.dp)
                } else {
                    Modifier
                }
            ),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        val swipeProgress = (swipeOffsetX.value / replyTriggerPx).coerceIn(0f, 1f)
        val isReplyArmed = canSwipeReply && swipeOffsetX.value >= replyTriggerPx
        val replyBadgeScale by animateFloatAsState(
            targetValue = when {
                isReplyArmed -> 1.12f
                swipeProgress > 0.05f -> 0.55f + (swipeProgress * 0.45f)
                else -> 0.5f
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "swipeReplyIndicatorScale"
        )

        val editProgress = (-swipeOffsetX.value / replyTriggerPx).coerceIn(0f, 1f)
        val isEditArmed = canSwipeEdit && swipeOffsetX.value <= -replyTriggerPx
        val editBadgeScale by animateFloatAsState(
            targetValue = when {
                isEditArmed -> 1.12f
                editProgress > 0.05f -> 0.55f + (editProgress * 0.45f)
                else -> 0.5f
            },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "swipeEditIndicatorScale"
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(message.id, isSelectionMode, canSwipeReply, canSwipeEdit) {
                    if (isSelectionMode) return@pointerInput
                    if (!canSwipeReply && !canSwipeEdit) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { thresholdHapticFired = false },
                        onHorizontalDrag = { change, dragAmount ->
                            val current = swipeOffsetX.value
                            val isSwipingRight = current > 0f || (current == 0f && dragAmount > 0f)
                            val isSwipingLeft = current < 0f || (current == 0f && dragAmount < 0f)
                            if (isSwipingRight && canSwipeReply) {
                                change.consume()
                                val resistance = if (current >= replyTriggerPx) 0.32f else 0.78f
                                val target = (current + dragAmount * resistance).coerceIn(0f, maxSwipePx)
                                if (target >= replyTriggerPx && !thresholdHapticFired) {
                                    thresholdHapticFired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (target < replyTriggerPx * 0.78f && thresholdHapticFired) {
                                    thresholdHapticFired = false
                                }
                                swipeScope.launch {
                                    swipeOffsetX.snapTo(target)
                                }
                            } else if (isSwipingLeft && canSwipeEdit) {
                                change.consume()
                                val resistance = if (current <= -replyTriggerPx) 0.32f else 0.78f
                                val target = (current + dragAmount * resistance).coerceIn(-maxSwipePx, 0f)
                                if (target <= -replyTriggerPx && !thresholdHapticFired) {
                                    thresholdHapticFired = true
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else if (target > -replyTriggerPx * 0.78f && thresholdHapticFired) {
                                    thresholdHapticFired = false
                                }
                                swipeScope.launch {
                                    swipeOffsetX.snapTo(target)
                                }
                            }
                        },
                        onDragEnd = {
                            val shouldTriggerReply = canSwipeReply && swipeOffsetX.value >= replyTriggerPx
                            val shouldTriggerEdit = canSwipeEdit && swipeOffsetX.value <= -replyTriggerPx
                            thresholdHapticFired = false
                            if (shouldTriggerReply) {
                                onSwipeReply()
                            } else if (shouldTriggerEdit) {
                                onSwipeEdit()
                            }
                            swipeScope.launch {
                                swipeOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        },
                        onDragCancel = {
                            thresholdHapticFired = false
                            swipeScope.launch {
                                swipeOffsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    )
                }
        ) {
            if (swipeOffsetX.value > 2f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                        .offset {
                            IntOffset(((swipeOffsetX.value * 0.28f).roundToInt()).coerceAtMost(24), 0)
                        }
                        .size(34.dp)
                        .scale(replyBadgeScale)
                        .alpha(swipeProgress.coerceIn(0.2f, 1f))
                        .clip(CircleShape)
                        .background(
                            if (isReplyArmed) accentColor else SnapWhite.copy(alpha = 0.94f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isReplyArmed) accentColor else accentColor.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .testTag("chat_swipe_reply_indicator_${message.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = "Swipe to reply",
                        tint = if (isReplyArmed) SnapWhite else accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else if (swipeOffsetX.value < -2f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .offset {
                            IntOffset(((swipeOffsetX.value * 0.28f).roundToInt()).coerceAtLeast(-24), 0)
                        }
                        .size(34.dp)
                        .scale(editBadgeScale)
                        .alpha(editProgress.coerceIn(0.2f, 1f))
                        .clip(CircleShape)
                        .background(
                            if (isEditArmed) accentColor else SnapWhite.copy(alpha = 0.94f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isEditArmed) accentColor else accentColor.copy(alpha = 0.35f),
                            shape = CircleShape
                        )
                        .testTag("chat_swipe_edit_indicator_${message.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Swipe left to edit message",
                        tint = if (isEditArmed) SnapWhite else accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(if (isSelectionMode) 0 else swipeOffsetX.value.roundToInt(), 0) }
                    .then(
                        if (isSelectionMode) {
                            Modifier.clickable(onClick = onToggleSelection)
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isSelectionMode) {
                    Arrangement.spacedBy(8.dp)
                } else {
                    if (isMine) Arrangement.End else Arrangement.Start
                }
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        checked = isSelected,
                        onCheckedChange = { onToggleSelection() },
                        colors = CheckboxDefaults.colors(checkedColor = SnapPeerBlue),
                        modifier = Modifier.testTag("chat_message_checkbox_${message.id}")
                    )
                }
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                ) {
                val isStandaloneEmojiBubble = isSingleEmoji && message.replyPreviewText.isNullOrBlank()
                Surface(
                    shape = bubbleShape,
                    color = if (isStandaloneEmojiBubble) Color.Transparent else bubbleBgColor,
                    border = if (isStandaloneEmojiBubble) {
                        null
                    } else {
                        BorderStroke(
                            width = if (isSavedAny) 1.dp else 0.75.dp,
                            color = if (isSavedAny) accentColor.copy(alpha = 0.55f) else bubbleBorderColor
                        )
                    },
                    shadowElevation = if (isStandaloneEmojiBubble) 0.dp else 0.5.dp,
                    modifier = Modifier
                        .widthIn(min = 52.dp, max = 304.dp)
                        .clip(bubbleShape)
                        .combinedClickable(
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleSelection()
                                }
                            },
                            onLongClick = {
                                if (!isSelectionMode) {
                                    onRequestActions()
                                } else {
                                    onToggleSelection()
                                }
                            },
                            onLongClickLabel = "Message actions"
                        )
                        .testTag("chat_message_bubble_${message.id}")
                ) {
                    val hasReplyQuote = !message.isDeleted && !message.replyPreviewText.isNullOrBlank()
                    val hasMediaAbove = !message.isDeleted && !message.mediaUrl.isNullOrBlank()
                    val inlineTextWithMeta = showTextLine && !isSingleEmoji

                    Column(
                        modifier = Modifier.padding(
                            horizontal = if (isStandaloneEmojiBubble) 4.dp else 10.dp,
                            vertical = if (isStandaloneEmojiBubble) 2.dp else 5.dp
                        ),
                        horizontalAlignment = if (isMine && isStandaloneEmojiBubble) {
                            Alignment.End
                        } else {
                            Alignment.Start
                        },
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (hasReplyQuote) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = replyBgColor,
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(2.dp))
                                            .background(accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "REPLY",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.5.sp
                                            ),
                                            color = accentColor
                                        )
                                        Text(
                                            text = message.replyPreviewText.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = primaryTextColor.copy(alpha = 0.85f),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (hasMediaAbove) {
                            ChatMediaAttachmentPreview(
                                message = message,
                                isMine = isMine,
                                onOpenMediaViewer = { onOpenMediaViewer(message) },
                                onLongPressMedia = onRequestActions
                            )
                        }

                        if (isLocationCard) {
                            SnapLocationMessageCard(
                                message = message,
                                isMine = isMine,
                                onStopLiveLocation = onStopLiveLocation
                            )
                        }

                        if (inlineTextWithMeta) {
                            var textLayoutResult by remember(
                                message.id,
                                message.text,
                                message.isDeleted,
                                fontStylePreset
                            ) {
                                mutableStateOf<TextLayoutResult?>(null)
                            }
                            WhatsAppInlineTextWithMeta(
                                textLayoutResult = textLayoutResult,
                                modifier = if (hasReplyQuote) Modifier.fillMaxWidth() else Modifier,
                                textContent = {
                                    Text(
                                        text = if (message.isDeleted) "This message was deleted" else message.text,
                                        style = when {
                                            message.isDeleted -> MaterialTheme.typography.bodyMedium.copy(
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 14.sp,
                                                lineHeight = 19.sp
                                            )
                                            else -> MaterialTheme.typography.bodyLarge.copy(
                                                fontSize = 15.sp,
                                                lineHeight = 20.sp,
                                                fontFamily = fontStylePreset.fontFamily,
                                                fontWeight = fontStylePreset.fontWeight,
                                                fontStyle = fontStylePreset.fontStyle
                                            )
                                        },
                                        color = if (message.isDeleted) metaTextColor else primaryTextColor,
                                        onTextLayout = { textLayoutResult = it }
                                    )
                                },
                                metaContent = {
                                    ChatMessageInlineMetaRow(
                                        messageId = message.id,
                                        timeLabel = timeLabel,
                                        isSavedAny = isSavedAny,
                                        isEdited = message.isEdited && !message.isDeleted,
                                        showOutgoingReceipt = isMine && !message.isDeleted && message.createdAt != null,
                                        receiptStage = receiptStage,
                                        metaTextColor = metaTextColor,
                                        deliveryTickColor = themePalette.deliveryTickColor,
                                        readReceiptColor = themePalette.readReceiptColor
                                    )
                                }
                            )
                        } else {
                            if (showTextLine && isSingleEmoji) {
                                LiveStandaloneEmojiText(emoji = message.text.trim())
                            }
                            Box(modifier = Modifier.align(Alignment.End)) {
                                ChatMessageInlineMetaRow(
                                    messageId = message.id,
                                    timeLabel = timeLabel,
                                    isSavedAny = isSavedAny,
                                    isEdited = message.isEdited && !message.isDeleted,
                                    showOutgoingReceipt = isMine && !message.isDeleted && message.createdAt != null,
                                    receiptStage = receiptStage,
                                    metaTextColor = metaTextColor,
                                    deliveryTickColor = themePalette.deliveryTickColor,
                                    readReceiptColor = themePalette.readReceiptColor
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        androidx.compose.animation.AnimatedVisibility(
            visible = groupedReactions.isNotEmpty() && !message.isDeleted
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(
                    top = 3.dp,
                    start = if (isMine) 0.dp else 4.dp,
                    end = if (isMine) 4.dp else 0.dp
                )
            ) {
                groupedReactions.forEach { (emoji, count, selectedByMe) ->
                    AnimatedMessageReactionPill(
                        emoji = emoji,
                        count = count,
                        isSelectedByMe = selectedByMe,
                        onClick = { onToggleReaction(emoji) }
                    )
                }
            }
        }
    }
}

private enum class OutgoingReceiptStage {
    SENT,
    DELIVERED,
    OPENED
}

@Composable
private fun ChatMessageInlineMetaRow(
    messageId: String,
    timeLabel: String,
    isSavedAny: Boolean,
    isEdited: Boolean,
    showOutgoingReceipt: Boolean,
    receiptStage: OutgoingReceiptStage,
    metaTextColor: Color,
    deliveryTickColor: Color,
    readReceiptColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (isSavedAny) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = "Saved in chat",
                tint = metaTextColor,
                modifier = Modifier.size(11.dp)
            )
        }
        if (isEdited) {
            Text(
                text = "Edited",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontStyle = FontStyle.Italic,
                    fontSize = 10.sp
                ),
                color = metaTextColor
            )
        }
        Text(
            text = timeLabel,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
            color = metaTextColor,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.testTag("chat_message_timestamp_$messageId")
        )
        if (showOutgoingReceipt) {
            val receiptColor = when (receiptStage) {
                OutgoingReceiptStage.SENT, OutgoingReceiptStage.DELIVERED -> deliveryTickColor
                OutgoingReceiptStage.OPENED -> readReceiptColor
            }
            val receiptIcon = when (receiptStage) {
                OutgoingReceiptStage.SENT -> Icons.Rounded.Done
                OutgoingReceiptStage.DELIVERED, OutgoingReceiptStage.OPENED -> Icons.Rounded.DoneAll
            }
            val receiptLabel = when (receiptStage) {
                OutgoingReceiptStage.SENT, OutgoingReceiptStage.DELIVERED -> "Delivered"
                OutgoingReceiptStage.OPENED -> "Opened"
            }
            Icon(
                imageVector = receiptIcon,
                contentDescription = receiptLabel,
                tint = receiptColor,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = receiptLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = receiptColor,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun WhatsAppInlineTextWithMeta(
    textLayoutResult: TextLayoutResult?,
    textContent: @Composable () -> Unit,
    metaContent: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(
        content = {
            textContent()
            metaContent()
        },
        modifier = modifier
    ) { measurables, constraints ->
        val looseConstraints = constraints.copy(minWidth = 0, minHeight = 0)
        val textPlaceable = measurables[0].measure(looseConstraints)
        val metaPlaceable = measurables[1].measure(looseConstraints)
        val maxW = constraints.maxWidth
        val inlineGapPx = 8.dp.roundToPx()
        val wrappedGapPx = 2.dp.roundToPx()

        val lineCount = textLayoutResult?.lineCount ?: 1
        val lastLineRightPx = if (textLayoutResult != null && lineCount > 0) {
            kotlin.math.ceil(textLayoutResult.getLineRight(lineCount - 1)).toInt()
        } else {
            textPlaceable.width
        }

        val fitsOnSingleLine = lineCount <= 1 &&
            textPlaceable.width + inlineGapPx + metaPlaceable.width <= maxW
        val fitsOnLastLine = lineCount > 1 &&
            lastLineRightPx + inlineGapPx + metaPlaceable.width <= maxW

        val contentWidth: Int
        val contentHeight: Int
        val metaY: Int

        when {
            fitsOnSingleLine -> {
                contentWidth = textPlaceable.width + inlineGapPx + metaPlaceable.width
                contentHeight = maxOf(textPlaceable.height, metaPlaceable.height)
                metaY = contentHeight - metaPlaceable.height
            }
            fitsOnLastLine -> {
                contentWidth = maxOf(textPlaceable.width, lastLineRightPx + inlineGapPx + metaPlaceable.width)
                    .coerceAtMost(maxW)
                contentHeight = maxOf(textPlaceable.height, metaPlaceable.height)
                metaY = contentHeight - metaPlaceable.height
            }
            else -> {
                contentWidth = maxOf(textPlaceable.width, metaPlaceable.width).coerceAtMost(maxW)
                contentHeight = textPlaceable.height + wrappedGapPx + metaPlaceable.height
                metaY = textPlaceable.height + wrappedGapPx
            }
        }

        val finalWidth = maxOf(contentWidth, constraints.minWidth).coerceAtMost(maxW)
        val metaX = (finalWidth - metaPlaceable.width).coerceAtLeast(0)

        layout(finalWidth, contentHeight) {
            textPlaceable.placeRelative(0, 0)
            metaPlaceable.placeRelative(metaX, metaY)
        }
    }
}

@Composable
private fun LiveStandaloneEmojiText(emoji: String) {
    val transition = rememberInfiniteTransition(label = "standaloneEmoji_$emoji")
    val bounceScale by transition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "standaloneBounce"
    )
    val wiggleDeg by transition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "standaloneWiggle"
    )
    Text(
        text = emoji,
        fontSize = 38.sp,
        lineHeight = 46.sp,
        modifier = Modifier
            .padding(vertical = 2.dp)
            .graphicsLayer {
                scaleX = bounceScale
                scaleY = bounceScale
                rotationZ = wiggleDeg
            }
    )
}

@Composable
private fun AnimatedMessageReactionPill(
    emoji: String,
    count: Int,
    isSelectedByMe: Boolean,
    onClick: () -> Unit
) {
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(count, isSelectedByMe) {
        popScale.snapTo(0.84f)
        popScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (isSelectedByMe) SnapPeerBlue.copy(alpha = 0.14f) else SnapWhite,
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelectedByMe) SnapPeerBlue.copy(alpha = 0.45f) else SnapHairline
        ),
        shadowElevation = 0.dp,
        modifier = Modifier.graphicsLayer {
            scaleX = popScale.value
            scaleY = popScale.value
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = emoji,
                fontSize = 13.5.sp
            )
            if (count > 1) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    ),
                    color = if (isSelectedByMe) SnapPeerBlue else SnapCharcoal
                )
            }
        }
    }
}

@Composable
private fun AnimatedQuickReactionButton(
    emoji: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "quickEmoji_$emoji")
    val scaleIdle by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = when (emoji) {
            "❤️" -> 1.16f
            "🔥" -> 1.12f
            else -> 1.06f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (emoji == "❤️") 680 else 950,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quickScale"
    )
    val rotateIdle by infinite.animateFloat(
        initialValue = when (emoji) {
            "❤️" -> 0f
            "🔥" -> -4f
            else -> -6f
        },
        targetValue = when (emoji) {
            "❤️" -> 0f
            "🔥" -> 4f
            else -> 6f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (emoji == "🔥") 480 else 780,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "quickRot"
    )

    var popped by remember { mutableStateOf(false) }
    val tapPopScale by animateFloatAsState(
        targetValue = if (popped) 1.45f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "quickTapPop"
    )
    LaunchedEffect(popped) {
        if (popped) {
            delay(220L)
            popped = false
        }
    }

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(if (isSelected) SnapPeerBlue.copy(alpha = 0.16f) else Color.Transparent)
            .clickable {
                popped = true
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = emoji,
            fontSize = 22.sp,
            modifier = Modifier.graphicsLayer {
                val combinedScale = scaleIdle * tapPopScale
                scaleX = combinedScale
                scaleY = combinedScale
                rotationZ = rotateIdle
            }
        )
    }
}

@Composable
private fun SnapchatMessageActionOverlay(
    message: ChatMessageDoc,
    isMine: Boolean,
    peerName: String,
    isSaved: Boolean,
    notifyWithChatPreview: Boolean,
    selectedReactionEmoji: String?,
    fontStylePreset: ChatMessageFontStyle = ChatMessageFontStyle.DEFAULT,
    onReact: (String) -> Unit,
    onToggleSave: () -> Unit,
    onSaveToDevice: (() -> Unit)? = null,
    onToggleNotifyPreview: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
    onReply: () -> Unit,
    onForward: () -> Unit,
    onSnapReply: () -> Unit,
    onDismiss: () -> Unit
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
    }

    val barColor = if (isMine) SnapMyRed else SnapPeerBlue
    val senderLabel = if (isMine) "ME" else peerName.uppercase(Locale.getDefault())
    val timeLabel = remember(message.createdAt) {
        val ms = message.createdAt?.toDate()?.time
        if (ms == null) {
            "Just now"
        } else {
            SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))
        }
    }
    var showMoreEmojis by remember { mutableStateOf(false) }
    var burstEvent by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(burstEvent) {
        if (burstEvent != null) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, animationSpec = tween(700, easing = FastOutSlowInEasing))
            burstEvent = null
        }
    }

    fun triggerReaction(emoji: String) {
        burstEvent = System.nanoTime() to emoji
        onReact(emoji)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .testTag("snap_message_action_overlay")
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top / Centered Message Preview Card + Live Emoji Reaction Pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SnapWhite,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = senderLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.7.sp
                                    ),
                                    color = barColor
                                )
                                Text(
                                    text = timeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SnapMutedText
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Min),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(barColor)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = messagePreviewSummary(message),
                                    style = if (!message.isDeleted && message.messageType == "text") {
                                        MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = fontStylePreset.fontFamily,
                                            fontWeight = fontStylePreset.fontWeight,
                                            fontStyle = fontStylePreset.fontStyle
                                        )
                                    } else {
                                        MaterialTheme.typography.bodyLarge
                                    },
                                    color = SnapCharcoal,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // 700ms 4-mini-emoji upward floating fade-out burst over the preview card
                    val activeBurst = burstEvent
                    if (activeBurst != null) {
                        val p = burstProgress.value
                        val particleConfigs = listOf(
                            Triple(-68f, -12f, 18.sp),
                            Triple(-22f, -26f, 22.sp),
                            Triple(26f, -20f, 20.sp),
                            Triple(72f, -10f, 17.sp)
                        )
                        particleConfigs.forEachIndexed { idx, (xOffset, _, fontSz) ->
                            val liftY = -20f - (p * (85f + idx * 14f))
                            val fade = (1f - p).coerceIn(0f, 1f)
                            val scale = 0.85f + (p * 0.45f)
                            Text(
                                text = activeBurst.second,
                                fontSize = fontSz,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .graphicsLayer {
                                        translationX = xOffset + (p * ((idx - 1.5f) * 14f))
                                        translationY = liftY
                                        alpha = fade
                                        scaleX = scale
                                        scaleY = scale
                                    }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Floating Animated Emoji Reaction Pill
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SnapWhite,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        QUICK_REACTION_EMOJIS.forEach { emoji ->
                            AnimatedQuickReactionButton(
                                emoji = emoji,
                                isSelected = selectedReactionEmoji == emoji,
                                onClick = { triggerReaction(emoji) }
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (showMoreEmojis) SnapLightGray else Color.Transparent)
                                .clickable { showMoreEmojis = !showMoreEmojis },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "More reactions",
                                tint = SnapCharcoal,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(visible = showMoreEmojis) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = SnapWhite,
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            EXTRA_REACTION_EMOJIS.forEach { emoji ->
                                AnimatedQuickReactionButton(
                                    emoji = emoji,
                                    isSelected = selectedReactionEmoji == emoji,
                                    onClick = { triggerReaction(emoji) }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Clean White Action Sheet
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = SnapWhite,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(top = 10.dp, bottom = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(SnapDragHandleGray)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // 1. Chat Reply (top priority)
                        if (!message.isDeleted) {
                            SnapActionSheetRow(
                                icon = Icons.AutoMirrored.Rounded.Reply,
                                label = "Chat Reply",
                                onClick = onReply,
                                modifier = Modifier.testTag("message_action_reply")
                            )
                        }
                        // 2. Copy
                        if (!message.isDeleted && message.text.isNotBlank() && message.messageType != "voice_note") {
                            SnapActionSheetRow(
                                icon = Icons.Rounded.ContentCopy,
                                label = "Copy",
                                onClick = onCopy,
                                modifier = Modifier.testTag("message_action_copy")
                            )
                        }
                        // 3. Delete
                        SnapActionSheetRow(
                            icon = Icons.Rounded.DeleteOutline,
                            label = "Delete",
                            tint = SnapDangerRed,
                            onClick = onRequestDelete,
                            modifier = Modifier.testTag("message_action_delete")
                        )

                        HorizontalDivider(
                            thickness = 1.dp,
                            color = SnapHairline,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                        )

                        // Save to Device (for images, videos, and voice notes)
                        if (onSaveToDevice != null) {
                            val saveLabel = when (message.messageType) {
                                "image" -> "Save Image to Device"
                                "video" -> "Save Video to Device"
                                "voice_note" -> "Save Voice Note to Device"
                                else -> "Save to Device"
                            }
                            SnapActionSheetRow(
                                icon = Icons.Rounded.Download,
                                label = saveLabel,
                                onClick = onSaveToDevice,
                                modifier = Modifier.testTag("message_action_save_to_device")
                            )
                        }
                        // Save in Chat
                        SnapActionSheetRow(
                            icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            label = if (isSaved) "Unsave" else "Save in Chat",
                            onClick = onToggleSave,
                            modifier = Modifier.testTag("message_action_save")
                        )
                        if (isMine && !message.isDeleted && message.messageType == "text" && message.text.isNotBlank()) {
                            SnapActionSheetRow(
                                icon = Icons.Rounded.Edit,
                                label = "Edit",
                                onClick = onEdit,
                                modifier = Modifier.testTag("message_action_edit")
                            )
                        }
                        // Notify with Chat preview
                        SnapActionSheetRow(
                            icon = if (notifyWithChatPreview) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            label = "Notify with Chat preview",
                            trailingLabel = if (notifyWithChatPreview) "On" else "Off",
                            onClick = onToggleNotifyPreview,
                            modifier = Modifier.testTag("message_action_notify_preview")
                        )
                        // Forward message & Snap Reply
                        if (!message.isDeleted) {
                            SnapActionSheetRow(
                                icon = Icons.Rounded.Share,
                                label = "Forward message",
                                onClick = onForward,
                                modifier = Modifier.testTag("message_action_forward")
                            )
                            SnapActionSheetRow(
                                icon = Icons.Rounded.PhotoCamera,
                                label = "Snap Reply",
                                onClick = onSnapReply,
                                modifier = Modifier.testTag("message_action_snap_reply")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SnapActionSheetRow(
    icon: ImageVector,
    label: String,
    tint: Color = SnapCharcoal,
    trailingLabel: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = tint,
            modifier = Modifier.weight(1f)
        )
        if (!trailingLabel.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SnapLightGray
            ) {
                Text(
                    text = trailingLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = SnapMutedText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForwardMessageSheet(
    targets: List<ForwardTargetOption>,
    messageSummary: String,
    onSelectTarget: (ForwardTargetOption) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite,
        contentColor = SnapCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Forward to Friend",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = SnapCharcoal
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SnapOffWhite,
                border = BorderStroke(1.dp, SnapHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = messageSummary,
                    style = MaterialTheme.typography.bodySmall,
                    color = SnapMutedText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }

            if (targets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No active friend conversations available to forward to.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SnapMutedText,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(targets, key = { it.conversationId }) { target ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectTarget(target) }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("forward_target_${target.peerUid}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            if (!target.peerPhotoUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = target.peerPhotoUrl,
                                    contentDescription = target.peerName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .border(1.dp, SnapHairline, CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(SnapLightGray),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = target.peerName.take(1).uppercase(Locale.getDefault()),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = SnapPeerBlue
                                    )
                                }
                            }
                            Text(
                                text = target.peerName,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = SnapCharcoal,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Forward to ${target.peerName}",
                                tint = SnapPeerBlue,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private data class AttachGridItem(
    val label: String,
    val icon: ImageVector,
    val color: Color,
    val tag: String,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaAndVoiceAttachmentSheet(
    permissionError: String?,
    onPickPhoto: () -> Unit,
    onCaptureCamera: () -> Unit,
    onPickVideo: () -> Unit,
    onPickDocument: () -> Unit,
    onStartVoice: () -> Unit,
    onShareLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    val gridItems = listOf(
        AttachGridItem("Gallery", Icons.Rounded.PhotoLibrary, AttachGalleryViolet, "attach_grid_gallery", onPickPhoto),
        AttachGridItem("Camera", Icons.Rounded.PhotoCamera, AttachCameraCoral, "attach_grid_camera", onCaptureCamera),
        AttachGridItem("Video", Icons.Rounded.VideoLibrary, AttachVideoOrange, "attach_grid_video", onPickVideo),
        AttachGridItem("Document", Icons.Rounded.Description, AttachDocBlue, "attach_grid_document", onPickDocument),
        AttachGridItem("Voice", Icons.Rounded.Mic, AttachVoiceTeal, "attach_grid_voice", onStartVoice),
        AttachGridItem("Location", Icons.Rounded.LocationOn, AttachLocationGreen, "attach_grid_location", onShareLocation)
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite,
        contentColor = SnapCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (!permissionError.isNullOrBlank()) {
                Text(
                    text = permissionError,
                    style = MaterialTheme.typography.bodySmall,
                    color = SnapDangerRed
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    gridItems.take(3).forEach { item ->
                        CircularAttachButton(item = item, modifier = Modifier.weight(1f))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    gridItems.drop(3).forEach { item ->
                        CircularAttachButton(item = item, modifier = Modifier.weight(1f))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun LocationShareBottomSheet(
    isLoading: Boolean,
    resolvedLocation: ResolvedDeviceLocation?,
    errorMessage: String?,
    onRetry: () -> Unit,
    onSendCurrentLocation: (ResolvedDeviceLocation) -> Unit,
    onSendLiveLocation: (ResolvedDeviceLocation, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val durations = listOf(15 to "15 min", 60 to "1 hour", 480 to "8 hours")
    var selectedDurationMins by remember { mutableIntStateOf(15) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite,
        contentColor = SnapCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(AttachLocationGreen.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = AttachLocationGreen
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Share Location",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = SnapCharcoal
                    )
                    Text(
                        text = "Send a one-time pin or live location updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = SnapMutedText
                    )
                }
            }

            when {
                isLoading -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = AttachLocationGreen
                            )
                            Text(
                                text = "Finding your current GPS location...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SnapCharcoal
                            )
                        }
                    }
                }

                !errorMessage.isNullOrBlank() || resolvedLocation == null -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SnapDangerRed.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, SnapDangerRed.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = errorMessage ?: "Unable to fetch your location.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SnapCharcoal
                            )
                            OutlinedButton(
                                onClick = onRetry,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Try Again", color = SnapCharcoal)
                            }
                        }
                    }
                }

                else -> {
                    val coordText = remember(resolvedLocation.latitude, resolvedLocation.longitude) {
                        StudyVerseLocationHelper.formatCoordinates(
                            resolvedLocation.latitude,
                            resolvedLocation.longitude
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SnapOffWhite,
                        border = BorderStroke(1.dp, SnapHairline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(AttachLocationGreen.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MyLocation,
                                    contentDescription = null,
                                    tint = AttachLocationGreen
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = resolvedLocation.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = SnapCharcoal,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = coordText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SnapMutedText
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onSendCurrentLocation(resolvedLocation) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SnapPeerBlue,
                            contentColor = SnapWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("send_current_location_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send Current Location", fontWeight = FontWeight.Bold)
                    }

                    HorizontalDivider(thickness = 1.dp, color = SnapHairline)

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Share Live Location",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = SnapCharcoal
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            durations.forEach { (mins, label) ->
                                FilterChip(
                                    selected = selectedDurationMins == mins,
                                    onClick = { selectedDurationMins = mins },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AttachLocationGreen.copy(alpha = 0.16f),
                                        selectedLabelColor = AttachLocationGreen
                                    ),
                                    modifier = Modifier.testTag("live_location_duration_$mins")
                                )
                            }
                        }
                        Button(
                            onClick = { onSendLiveLocation(resolvedLocation, selectedDurationMins) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AttachLocationGreen,
                                contentColor = SnapWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("send_live_location_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val durLabel = durations.firstOrNull { it.first == selectedDurationMins }?.second ?: "$selectedDurationMins min"
                            Text("Share Live Location ($durLabel)", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun SnapLocationMessageCard(
    message: ChatMessageDoc,
    isMine: Boolean,
    onStopLiveLocation: () -> Unit
) {
    val context = LocalContext.current
    val lat = message.locationLat ?: return
    val lng = message.locationLng ?: return
    val label = message.locationLabel?.takeIf { it.isNotBlank() }
        ?: StudyVerseLocationHelper.formatCoordinates(lat, lng)
    val expiresAtMs = message.liveLocationExpiresAt?.toDate()?.time
    val nowMs by produceState(
        initialValue = System.currentTimeMillis(),
        key1 = message.id,
        key2 = message.isLiveLocation,
        key3 = expiresAtMs
    ) {
        while (message.isLiveLocation && expiresAtMs != null && System.currentTimeMillis() < expiresAtMs) {
            value = System.currentTimeMillis()
            delay(1_000L)
        }
        value = System.currentTimeMillis()
    }
    val isLiveActive = message.isLiveLocationCurrentlyActive(nowMs)
    val remainingLabel = remember(isLiveActive, expiresAtMs, nowMs) {
        if (!isLiveActive || expiresAtMs == null) {
            null
        } else {
            val totalSecs = ((expiresAtMs - nowMs).coerceAtLeast(0L)) / 1000L
            val hrs = totalSecs / 3600L
            val mins = (totalSecs % 3600L) / 60L
            val secs = totalSecs % 60L
            when {
                hrs > 0 -> "${hrs}h ${mins}m left"
                mins > 0 -> "${mins}m ${secs}s left"
                else -> "${secs}s left"
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "live_location_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "live_pulse_alpha"
    )

    val openMaps = {
        val encodedLabel = Uri.encode(label)
        val geoIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://maps.google.com/?q=$lat,$lng")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launchedGeo = runCatching { context.startActivity(geoIntent) }.isSuccess
        if (!launchedGeo) {
            runCatching { context.startActivity(webIntent) }
        }
    }

    Surface(
        onClick = openMaps,
        shape = RoundedCornerShape(14.dp),
        color = SnapOffWhite,
        border = BorderStroke(
            width = 1.dp,
            color = if (isLiveActive) AttachLocationGreen.copy(alpha = 0.45f) else SnapHairline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 290.dp)
            .testTag("chat_location_card_${message.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Styled map preview canvas with streets, park blocks, and glowing center pin
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .background(Color(0xFFEBF5EE)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    // Subtle green park patches
                    drawRoundRect(
                        color = Color(0xFFD5EEDB),
                        topLeft = Offset(w * 0.06f, h * 0.12f),
                        size = androidx.compose.ui.geometry.Size(w * 0.24f, h * 0.34f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
                    )
                    drawRoundRect(
                        color = Color(0xFFDCEEE2),
                        topLeft = Offset(w * 0.68f, h * 0.56f),
                        size = androidx.compose.ui.geometry.Size(w * 0.26f, h * 0.32f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
                    )
                    // Clean road grid
                    drawLine(
                        color = Color.White,
                        start = Offset(0f, h * 0.36f),
                        end = Offset(w, h * 0.44f),
                        strokeWidth = 10f
                    )
                    drawLine(
                        color = Color.White,
                        start = Offset(w * 0.34f, 0f),
                        end = Offset(w * 0.48f, h),
                        strokeWidth = 9f
                    )
                    drawLine(
                        color = Color(0xFFF3F6F9),
                        start = Offset(0f, h * 0.72f),
                        end = Offset(w, h * 0.68f),
                        strokeWidth = 6f
                    )
                    drawLine(
                        color = Color(0xFFF3F6F9),
                        start = Offset(w * 0.74f, 0f),
                        end = Offset(w * 0.66f, h),
                        strokeWidth = 6f
                    )
                    // Center pin glow
                    val pinAccent = if (isLiveActive) AttachLocationGreen else SnapPeerBlue
                    drawCircle(
                        color = pinAccent.copy(alpha = if (isLiveActive) 0.22f * pulseAlpha else 0.18f),
                        radius = 36f,
                        center = Offset(w / 2f, h / 2f)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SnapWhite)
                        .border(
                            width = 2.dp,
                            color = if (isLiveActive) AttachLocationGreen else SnapPeerBlue,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isLiveActive) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = if (isLiveActive) AttachLocationGreen else SnapPeerBlue,
                        modifier = Modifier.size(21.dp)
                    )
                }

                if (message.isLiveLocation) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isLiveActive) AttachLocationGreen else SnapMutedText,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isLiveActive) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .alpha(pulseAlpha)
                                        .clip(CircleShape)
                                        .background(SnapWhite)
                                )
                            }
                            Text(
                                text = if (isLiveActive) "LIVE" else "ENDED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = SnapWhite
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SnapWhite)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = when {
                        isLiveActive -> "Live Location"
                        message.isLiveLocation -> "Live location ended"
                        else -> "Current Location"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isLiveActive) AttachLocationGreen else SnapPeerBlue
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = SnapCharcoal,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = remainingLabel ?: StudyVerseLocationHelper.formatCoordinates(lat, lng),
                        style = MaterialTheme.typography.labelSmall,
                        color = SnapMutedText
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Open in Maps",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SnapPeerBlue
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = SnapPeerBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (isMine && isLiveActive) {
                    OutlinedButton(
                        onClick = onStopLiveLocation,
                        border = BorderStroke(1.dp, SnapDangerRed.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("stop_live_location_button_${message.id}")
                    ) {
                        Text(
                            text = "Stop Sharing",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SnapDangerRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CircularAttachButton(
    item: AttachGridItem,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = item.onClick)
            .padding(vertical = 6.dp)
            .testTag(item.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(item.color),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                tint = SnapWhite,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = SnapCharcoal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MediaSheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = SnapPeerBlue,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = SnapOffWhite,
        border = BorderStroke(1.dp, SnapHairline),
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = SnapCharcoal
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SnapMutedText
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReportUserBottomSheet(
    peerName: String,
    isAlreadyBlocked: Boolean,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmitReport: (reason: String, details: String, alsoBlock: Boolean) -> Unit
) {
    val reasons = remember {
        listOf(
            "Spam or fake profile",
            "Harassment or abuse",
            "Inappropriate media/content",
            "Scam or impersonation",
            "Other concern"
        )
    }
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }
    var alsoBlockUser by remember(isAlreadyBlocked) { mutableStateOf(!isAlreadyBlocked) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SnapWhite,
        contentColor = SnapCharcoal
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SnapDangerRed.copy(alpha = 0.12f),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = SnapDangerRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Report $peerName",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = SnapCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Help us keep StudyVerse safe",
                            style = MaterialTheme.typography.labelMedium,
                            color = SnapMutedText
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close report sheet",
                        tint = SnapCharcoal
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(1.dp, SnapHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Your report is private and sent directly to our safety team for review. $peerName will not be notified that you reported them.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SnapMutedText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }

            Text(
                text = "Why are you reporting this account?",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = SnapCharcoal
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reasons.forEach { reason ->
                    val selected = selectedReason == reason
                    FilterChip(
                        selected = selected,
                        onClick = { selectedReason = reason },
                        label = {
                            Text(
                                text = reason,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                )
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SnapDangerRed.copy(alpha = 0.14f),
                            selectedLabelColor = SnapDangerRed
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            selectedBorderColor = SnapDangerRed.copy(alpha = 0.45f),
                            borderColor = SnapHairline
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("report_reason_${reason.lowercase(Locale.ROOT).replace(" ", "_").replace("/", "_")}")
                    )
                }
            }

            OutlinedTextField(
                value = details,
                onValueChange = { if (it.length <= 500) details = it },
                label = { Text("Additional details (optional)") },
                placeholder = { Text("Tell us what happened...") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_details_input")
            )

            if (!isAlreadyBlocked) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF9FAFB),
                    border = BorderStroke(1.dp, SnapHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Also block this user",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = SnapCharcoal
                            )
                            Text(
                                text = "Stop receiving messages and calls from $peerName",
                                style = MaterialTheme.typography.labelSmall,
                                color = SnapMutedText
                            )
                        }
                        Switch(
                            checked = alsoBlockUser,
                            onCheckedChange = { alsoBlockUser = it },
                            modifier = Modifier.testTag("report_also_block_switch")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel", color = SnapCharcoal, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { onSubmitReport(selectedReason, details.trim(), alsoBlockUser) },
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SnapDangerRed,
                        contentColor = SnapWhite
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("submit_report_button")
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            color = SnapWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Submitting...", fontWeight = FontWeight.Bold)
                    } else {
                        Text("Submit Report", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun buildPresenceSubtitle(
    peerProfile: PublicUserDirectory?,
    isPeerBlocked: Boolean,
    isBlockedByPeer: Boolean = false,
    nowMs: Long = System.currentTimeMillis()
): String {
    if (isPeerBlocked) return "Blocked"
    if (isBlockedByPeer) return "Unavailable"
    if (peerProfile == null) return "Tap to view profile"
    if (peerProfile.isActivelyOnline(nowMs)) return "Online"
    return peerProfile.formatPresenceLabel(nowMs)
}

private fun messagePreviewSummary(message: ChatMessageDoc): String {
    if (message.isDeleted) return "Deleted message"
    return when (message.messageType) {
        "voice_note" -> "Voice note"
        "image" -> message.text.takeIf { it.isNotBlank() && !isAutoGeneratedMediaPlaceholderText(message) } ?: "Photo"
        "video" -> message.text.takeIf { it.isNotBlank() && !isAutoGeneratedMediaPlaceholderText(message) } ?: "Video"
        "document" -> message.mediaName?.takeIf { it.isNotBlank() }
            ?: message.text.takeIf { it.isNotBlank() }
            ?: "Document"
        "location" -> {
            val label = message.locationLabel?.takeIf { it.isNotBlank() }
            val prefix = if (message.isLiveLocation) "Live Location" else "Location"
            if (label != null) "$prefix • $label" else prefix
        }
        else -> message.text.ifBlank { "Message" }
    }
}

private fun formatDurationSeconds(totalSeconds: Long): String {
    val safe = totalSeconds.coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return String.format(Locale.getDefault(), "%d:%02d", mins, secs)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMediaAttachmentPreview(
    message: ChatMessageDoc,
    isMine: Boolean,
    onOpenMediaViewer: () -> Unit,
    onLongPressMedia: () -> Unit
) {
    val context = LocalContext.current
    val mediaUrl = message.mediaUrl ?: return
    val mediaName = message.mediaName?.takeIf { it.isNotBlank() } ?: "Attachment"
    val sizeText = remember(message.mediaSizeBytes) {
        val bytes = message.mediaSizeBytes ?: 0L
        when {
            bytes <= 0L -> ""
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
        }
    }

    fun openExternalDocument() {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(mediaUrl))
            context.startActivity(intent)
        }
    }

    if (message.isViewLimitedMedia) {
        val isVideo = message.messageType == "video"
        val mediaKindLabel = if (isVideo) "Video" else "Photo"
        val isExhausted = message.isViewLimitExhausted
        val pillAccent = if (isMine) SnapMyRed else SnapPeerBlue
        val badgeText = when {
            isExhausted -> "Opened"
            message.maxViews == 1 -> "1x View"
            else -> "${message.maxViews}x Views"
        }
        val subtitleText = when {
            isExhausted -> "$mediaKindLabel • View limit reached"
            isMine -> "${message.viewCount}/${message.maxViews} opened • Protected"
            message.maxViews == 2 && message.viewCount == 1 -> "Tap to view • 1 view left"
            else -> "Tap to open • Saving blocked"
        }
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (isExhausted) SnapSavedCardGray else pillAccent.copy(alpha = 0.10f),
            border = BorderStroke(
                1.dp,
                if (isExhausted) SnapHairline else pillAccent.copy(alpha = 0.35f)
            ),
            modifier = Modifier
                .widthIn(min = 196.dp, max = 258.dp)
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onOpenMediaViewer,
                    onLongClick = onLongPressMedia,
                    onLongClickLabel = "Limited media options"
                )
                .testTag("chat_limited_media_pill_${message.id}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isExhausted) SnapMutedText.copy(alpha = 0.16f) else pillAccent.copy(alpha = 0.18f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExhausted) {
                            Icons.Rounded.CheckCircle
                        } else if (message.maxViews == 1) {
                            Icons.Rounded.LooksOne
                        } else {
                            Icons.Rounded.LooksTwo
                        },
                        contentDescription = badgeText,
                        tint = if (isExhausted) SnapMutedText else pillAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (isExhausted) SnapMutedText else pillAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isExhausted) "Opened • $mediaKindLabel" else "$mediaKindLabel • $badgeText",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isExhausted) SnapMutedText else SnapCharcoal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = subtitleText,
                        style = MaterialTheme.typography.labelSmall,
                        color = SnapMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else if (message.messageType == "image") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 260.dp)
                .height(190.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, SnapHairline, RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onOpenMediaViewer,
                    onLongClick = onLongPressMedia,
                    onLongClickLabel = "Image options"
                )
                .testTag("chat_image_attachment_${message.id}")
        ) {
            AsyncImage(
                model = mediaUrl,
                contentDescription = mediaName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = "Tap to view",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    } else if (message.messageType == "voice_note") {
        val accentColor = if (isMine) SnapMyRed else SnapPeerBlue
        var isPlaying by remember(mediaUrl) { mutableStateOf(false) }
        var isPreparing by remember(mediaUrl) { mutableStateOf(false) }
        var durationMs by remember(mediaUrl) {
            val estimatedSec = ((message.mediaSizeBytes ?: 24_000L) / 12_000L).coerceAtLeast(1L)
            mutableIntStateOf((estimatedSec * 1000L).toInt())
        }
        var currentPositionMs by remember(mediaUrl) { mutableIntStateOf(0) }
        val playerHolder = remember(mediaUrl) { arrayOfNulls<MediaPlayer>(1) }

        val waveformBars = remember(message.id) {
            val seed = message.id.hashCode()
            List(24) { idx ->
                val raw = abs((seed * 31 + idx * 17) % 100) / 100f
                6f + raw * 18f
            }
        }

        DisposableEffect(mediaUrl) {
            onDispose {
                runCatching { playerHolder[0]?.release() }
                playerHolder[0] = null
            }
        }

        LaunchedEffect(isPlaying) {
            while (isPlaying) {
                val mp = playerHolder[0]
                if (mp != null) {
                    runCatching {
                        if (mp.duration > 0) durationMs = mp.duration
                        currentPositionMs = mp.currentPosition.coerceIn(0, durationMs.coerceAtLeast(1))
                    }
                }
                delay(80L)
            }
        }

        val playbackFraction = if (durationMs > 0) {
            (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        val activeBarCount = (playbackFraction * waveformBars.size).roundToInt()

        val displaySeconds = if (isPlaying || currentPositionMs > 0) {
            (currentPositionMs / 1000L)
        } else {
            (durationMs / 1000L).coerceAtLeast(1L)
        }

        val liveRipple = if (isPlaying) {
            val liveWaveTransition = rememberInfiniteTransition(label = "voicePlay_${message.id}")
            val animated by liveWaveTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1.25f,
                animationSpec = infiniteRepeatable(
                    animation = tween(360, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "voiceBarRipple"
            )
            animated
        } else {
            1f
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SnapSavedCardGray,
            modifier = Modifier
                .widthIn(min = 210.dp, max = 270.dp)
                .testTag("voice_note_player_${message.id}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .clickable {
                            val existing = playerHolder[0]
                            if (isPlaying && existing != null) {
                                runCatching { existing.pause() }
                                isPlaying = false
                            } else if (!isPlaying && existing != null && !isPreparing) {
                                runCatching {
                                    existing.start()
                                    isPlaying = true
                                }.onFailure {
                                    runCatching { existing.release() }
                                    playerHolder[0] = null
                                }
                            } else if (!isPreparing) {
                                isPreparing = true
                                runCatching {
                                    val mp = MediaPlayer().apply {
                                        setDataSource(mediaUrl)
                                        setOnPreparedListener { prepared ->
                                            isPreparing = false
                                            if (prepared.duration > 0) {
                                                durationMs = prepared.duration
                                            }
                                            prepared.start()
                                            isPlaying = true
                                        }
                                        setOnCompletionListener { finished ->
                                            isPlaying = false
                                            currentPositionMs = 0
                                            runCatching { finished.seekTo(0) }
                                        }
                                        setOnErrorListener { failed, _, _ ->
                                            isPreparing = false
                                            isPlaying = false
                                            runCatching { failed.release() }
                                            playerHolder[0] = null
                                            true
                                        }
                                        prepareAsync()
                                    }
                                    playerHolder[0] = mp
                                }.onFailure {
                                    isPreparing = false
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isPreparing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = SnapWhite
                        )
                    } else {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                            tint = SnapWhite,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    waveformBars.forEachIndexed { idx, baseHeight ->
                        val isFilled = idx < activeBarCount || (isPlaying && idx == activeBarCount)
                        val animatedMultiplier = if (isPlaying && idx == activeBarCount) liveRipple else 1f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height((baseHeight * animatedMultiplier).coerceIn(5f, 24f).dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (isFilled) accentColor else Color(0xFFCBD5E1)
                                )
                        )
                    }
                }

                Text(
                    text = formatDurationSeconds(displaySeconds),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = SnapMutedText,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
        }
    } else if (message.messageType == "video") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 260.dp)
                .height(168.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF0F172A), Color(0xFF1E293B))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onOpenMediaViewer,
                    onLongClick = onLongPressMedia,
                    onLongClickLabel = "Video options"
                )
                .testTag("chat_video_attachment_${message.id}")
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Play video in app",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = mediaName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (sizeText.isNotBlank()) {
                    Text(
                        text = sizeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }
    } else {
        Surface(
            onClick = { openExternalDocument() },
            shape = RoundedCornerShape(12.dp),
            color = SnapOffWhite,
            border = BorderStroke(1.dp, SnapHairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Description,
                    contentDescription = null,
                    tint = SnapPeerBlue,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mediaName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = SnapCharcoal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (sizeText.isNotBlank()) {
                        Text(
                            text = sizeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = SnapMutedText
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = "Open attachment",
                    tint = SnapMutedText,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun PeerTypingPeekAvatar(
    peerName: String,
    photoUrl: String?,
    isRecording: Boolean = false,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "peerTypingPeekBounce")
    val bobDp by transition.animateFloat(
        initialValue = 0f,
        targetValue = -4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "peerTypingBobDp"
    )
    val dotAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "peerTypingDotAlpha"
    )
    val accentColor = if (isRecording) SnapMyRed else SnapPeerBlue

    Row(
        modifier = modifier
            .offset(y = (6f + bobDp).dp)
            .testTag("chat_peer_typing_peek_avatar"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.size(38.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(SnapWhite)
                    .border(2.dp, accentColor, CircleShape)
                    .padding(2.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = photoUrl,
                        contentDescription = if (isRecording) "$peerName is recording audio" else "$peerName is typing",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(SnapLightGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = peerName.take(1).uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = accentColor
                        )
                    }
                }
            }

            if (isRecording) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(SnapMyRed)
                        .border(1.5.dp, SnapWhite, CircleShape)
                        .testTag("chat_peer_recording_mic_badge"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = "Recording audio",
                        tint = SnapWhite,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = SnapWhite,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = dotAlpha))
                )
                Text(
                    text = if (isRecording) "Recording audio..." else "Typing...",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accentColor
                )
            }
        }
    }
}

private data class EmojiCategorySection(
    val title: String,
    val emojis: List<String>
)

private val SNAP_EMOJI_CATEGORIES = listOf(
    EmojiCategorySection(
        title = "Smileys",
        emojis = listOf(
            "😀", "😂", "🥹", "😍", "🥳", "😎",
            "🤩", "😜", "😇", "🤔", "🤯", "😭",
            "😴", "🫡", "🙏", "👏", "🙌", "🤝"
        )
    ),
    EmojiCategorySection(
        title = "Reactions",
        emojis = listOf(
            "❤️", "🔥", "💯", "✨", "👍", "👎",
            "🫶", "💙", "😮", "👀", "⚡", "💥",
            "🌟", "✅", "❌", "💬", "🤗", "🎉"
        )
    ),
    EmojiCategorySection(
        title = "Study",
        emojis = listOf(
            "📚", "📖", "✏️", "📝", "🧠", "💡",
            "🎯", "🏆", "🧪", "🔬", "📐", "💻",
            "📊", "🗓️", "⏰", "🎓", "📌", "🔍"
        )
    ),
    EmojiCategorySection(
        title = "Fun",
        emojis = listOf(
            "🎊", "🎵", "🎧", "☕", "🍕", "🚀",
            "🌈", "🌻", "🍀", "🐶", "🐱", "🎮",
            "🏀", "🏃", "🌍", "💫", "🫶", "🙌"
        )
    )
)

@Composable
private fun ChatEmojiPickerTray(
    onSelectEmoji: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategoryIndex by remember { mutableIntStateOf(0) }
    val activeCategory = SNAP_EMOJI_CATEGORIES.getOrElse(selectedCategoryIndex) {
        SNAP_EMOJI_CATEGORIES.first()
    }

    Surface(
        color = SnapWhite,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_emoji_picker_tray")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = SnapHairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SNAP_EMOJI_CATEGORIES.forEachIndexed { index, category ->
                        val selected = index == selectedCategoryIndex
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategoryIndex = index },
                            label = {
                                Text(
                                    text = category.title,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SnapPeerBlue.copy(alpha = 0.14f),
                                selectedLabelColor = SnapPeerBlue,
                                containerColor = SnapLightGray,
                                labelColor = SnapCharcoal
                            ),
                            border = null,
                            modifier = Modifier.testTag("chat_emoji_tab_${category.title.lowercase(Locale.getDefault())}")
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_emoji_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardHide,
                        contentDescription = "Hide emoji tray",
                        tint = SnapMutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 48.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
            ) {
                gridItemsIndexed(
                    items = activeCategory.emojis,
                    key = { idx, emoji -> "${activeCategory.title}_${idx}_$emoji" }
                ) { index, emoji ->
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectEmoji(emoji) }
                            .testTag("chat_emoji_cell_${selectedCategoryIndex}_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = emoji,
                            fontSize = 25.sp
                        )
                    }
                }
            }
        }
    }
}

private data class ChatThemeVisualPalette(
    val wallpaperBrush: Brush,
    val sentBubbleColor: Color,
    val sentBubbleBorder: Color,
    val sentTextColor: Color,
    val sentMetaColor: Color,
    val sentHeaderColor: Color,
    val sentReplySurface: Color,
    val receivedBubbleColor: Color,
    val receivedBubbleBorder: Color,
    val receivedTextColor: Color,
    val receivedMetaColor: Color,
    val receivedHeaderColor: Color,
    val receivedReplySurface: Color,
    val deliveryTickColor: Color,
    val readReceiptColor: Color,
    val accentColor: Color,
    val decorDotColor: Color,
    val emptyStateTitleColor: Color,
    val emptyStateSubtitleColor: Color,
    val isDark: Boolean = false
)

private fun chatThemeVisualPalette(
    preset: ChatThemePreset,
    isSystemDark: Boolean = false
): ChatThemeVisualPalette = when (preset) {
    ChatThemePreset.DEFAULT -> if (isSystemDark) {
        ChatThemeVisualPalette(
            wallpaperBrush = Brush.verticalGradient(listOf(Color(0xFF0B141A), Color(0xFF0E1820))),
            sentBubbleColor = Color(0xFF005C4B),
            sentBubbleBorder = Color(0xFF076D59),
            sentTextColor = Color(0xFFE9EDEF),
            sentMetaColor = Color(0xFFA6C6BE),
            sentHeaderColor = Color(0xFF25D366),
            sentReplySurface = Color(0xFF024E40),
            receivedBubbleColor = Color(0xFF202C33),
            receivedBubbleBorder = Color(0xFF2A3942),
            receivedTextColor = Color(0xFFE9EDEF),
            receivedMetaColor = Color(0xFF8696A0),
            receivedHeaderColor = Color(0xFF53BDEB),
            receivedReplySurface = Color(0xFF182229),
            deliveryTickColor = Color(0xFFB0BEC5),
            readReceiptColor = Color(0xFF29B6F6),
            accentColor = Color(0xFF25D366),
            decorDotColor = Color(0xFF94A3B8).copy(alpha = 0.06f),
            emptyStateTitleColor = Color(0xFFE9EDEF),
            emptyStateSubtitleColor = Color(0xFF8696A0),
            isDark = true
        )
    } else {
        ChatThemeVisualPalette(
            wallpaperBrush = Brush.verticalGradient(listOf(Color(0xFFEFEAE2), Color(0xFFEAE4DA))),
            sentBubbleColor = Color(0xFFE7FFDB),
            sentBubbleBorder = Color(0xFFD2ECC5),
            sentTextColor = Color(0xFF111B21),
            sentMetaColor = Color(0xFF536B58),
            sentHeaderColor = Color(0xFF15803D),
            sentReplySurface = Color(0xFFD6F3C8),
            receivedBubbleColor = Color(0xFFFFFFFF),
            receivedBubbleBorder = Color(0xFFE3DDD3),
            receivedTextColor = Color(0xFF111B21),
            receivedMetaColor = Color(0xFF667781),
            receivedHeaderColor = Color(0xFF0288D1),
            receivedReplySurface = Color(0xFFF3F4F6),
            deliveryTickColor = Color(0xFF546E7A),
            readReceiptColor = Color(0xFF0288D1),
            accentColor = Color(0xFF0FADFF),
            decorDotColor = Color(0xFF8C7E6A).copy(alpha = 0.085f),
            emptyStateTitleColor = Color(0xFF111B21),
            emptyStateSubtitleColor = Color(0xFF667781)
        )
    }
    ChatThemePreset.LOVE -> ChatThemeVisualPalette(
        wallpaperBrush = Brush.verticalGradient(
            listOf(Color(0xFFFFF1F5), Color(0xFFFFE4EE), Color(0xFFFCE7F3))
        ),
        sentBubbleColor = Color(0xFFFFD6E7),
        sentBubbleBorder = Color(0xFFF9A8D4),
        sentTextColor = Color(0xFF3B0724),
        sentMetaColor = Color(0xFF831843).copy(alpha = 0.72f),
        sentHeaderColor = Color(0xFFBE185D),
        sentReplySurface = Color(0xFFFFC1DB),
        receivedBubbleColor = Color(0xFFFFFFFF),
        receivedBubbleBorder = Color(0xFFFBCFE8),
        receivedTextColor = Color(0xFF1F1722),
        receivedMetaColor = Color(0xFF7B5A6B),
        receivedHeaderColor = Color(0xFFDB2777),
        receivedReplySurface = Color(0xFFFFF5F9),
        deliveryTickColor = Color(0xFF546E7A),
        readReceiptColor = Color(0xFF7B1FA2),
        accentColor = Color(0xFFDB2777),
        decorDotColor = Color(0xFFF472B6).copy(alpha = 0.14f),
        emptyStateTitleColor = Color(0xFF4A0D2E),
        emptyStateSubtitleColor = Color(0xFF831843).copy(alpha = 0.75f)
    )
    ChatThemePreset.FRIENDS -> ChatThemeVisualPalette(
        wallpaperBrush = Brush.verticalGradient(
            listOf(Color(0xFFEEF2FF), Color(0xFFE0F2FE), Color(0xFFF5F3FF))
        ),
        sentBubbleColor = Color(0xFFDBEAFE),
        sentBubbleBorder = Color(0xFF93C5FD),
        sentTextColor = Color(0xFF172554),
        sentMetaColor = Color(0xFF3B5580),
        sentHeaderColor = Color(0xFF1D4ED8),
        sentReplySurface = Color(0xFFBFDBFE),
        receivedBubbleColor = Color(0xFFFFFFFF),
        receivedBubbleBorder = Color(0xFFDDD6FE),
        receivedTextColor = Color(0xFF16181C),
        receivedMetaColor = Color(0xFF5B647A),
        receivedHeaderColor = Color(0xFF6D28D9),
        receivedReplySurface = Color(0xFFF5F3FF),
        deliveryTickColor = Color(0xFF546E7A),
        readReceiptColor = Color(0xFF00897B),
        accentColor = Color(0xFF4F46E5),
        decorDotColor = Color(0xFF6366F1).copy(alpha = 0.12f),
        emptyStateTitleColor = Color(0xFF1E1B4B),
        emptyStateSubtitleColor = Color(0xFF475569)
    )
    ChatThemePreset.NATURAL -> ChatThemeVisualPalette(
        wallpaperBrush = Brush.verticalGradient(
            listOf(Color(0xFFECFDF5), Color(0xFFF0FDF4), Color(0xFFE6F7EE))
        ),
        sentBubbleColor = Color(0xFFD1FAE5),
        sentBubbleBorder = Color(0xFF86EFAC),
        sentTextColor = Color(0xFF064E3B),
        sentMetaColor = Color(0xFF2D6A56),
        sentHeaderColor = Color(0xFF047857),
        sentReplySurface = Color(0xFFA7F3D0),
        receivedBubbleColor = Color(0xFFFFFFFF),
        receivedBubbleBorder = Color(0xFFCDE7D8),
        receivedTextColor = Color(0xFF142921),
        receivedMetaColor = Color(0xFF527266),
        receivedHeaderColor = Color(0xFF15803D),
        receivedReplySurface = Color(0xFFF0FDF4),
        deliveryTickColor = Color(0xFF546E7A),
        readReceiptColor = Color(0xFF1565C0),
        accentColor = Color(0xFF059669),
        decorDotColor = Color(0xFF10B981).copy(alpha = 0.11f),
        emptyStateTitleColor = Color(0xFF064E3B),
        emptyStateSubtitleColor = Color(0xFF3F6B5B)
    )
    ChatThemePreset.CUTE -> ChatThemeVisualPalette(
        wallpaperBrush = Brush.verticalGradient(
            listOf(Color(0xFFFFF7ED), Color(0xFFFDF2F8), Color(0xFFFEF3C7))
        ),
        sentBubbleColor = Color(0xFFFDE2E4),
        sentBubbleBorder = Color(0xFFFDBA74).copy(alpha = 0.72f),
        sentTextColor = Color(0xFF431407),
        sentMetaColor = Color(0xFF7C2D12).copy(alpha = 0.74f),
        sentHeaderColor = Color(0xFFEA580C),
        sentReplySurface = Color(0xFFFECDD3),
        receivedBubbleColor = Color(0xFFFFFFFF),
        receivedBubbleBorder = Color(0xFFFED7AA),
        receivedTextColor = Color(0xFF23181A),
        receivedMetaColor = Color(0xFF7C6268),
        receivedHeaderColor = Color(0xFFEC4899),
        receivedReplySurface = Color(0xFFFFF7ED),
        deliveryTickColor = Color(0xFF546E7A),
        readReceiptColor = Color(0xFFC2185B),
        accentColor = Color(0xFFF97316),
        decorDotColor = Color(0xFFFB7185).copy(alpha = 0.14f),
        emptyStateTitleColor = Color(0xFF431407),
        emptyStateSubtitleColor = Color(0xFF7C5A52)
    )
    ChatThemePreset.MIDNIGHT -> ChatThemeVisualPalette(
        wallpaperBrush = Brush.verticalGradient(
            listOf(Color(0xFF0B1020), Color(0xFF111827), Color(0xFF17203A))
        ),
        sentBubbleColor = Color(0xFF1E3A8A),
        sentBubbleBorder = Color(0xFF3B82F6).copy(alpha = 0.45f),
        sentTextColor = Color(0xFFF8FAFC),
        sentMetaColor = Color(0xFFCBD5E1),
        sentHeaderColor = Color(0xFF93C5FD),
        sentReplySurface = Color(0xFF172554),
        receivedBubbleColor = Color(0xFF1E293B),
        receivedBubbleBorder = Color(0xFF334155),
        receivedTextColor = Color(0xFFF1F5F9),
        receivedMetaColor = Color(0xFF94A3B8),
        receivedHeaderColor = Color(0xFFA5B4FC),
        receivedReplySurface = Color(0xFF0F172A),
        deliveryTickColor = Color(0xFFB0BEC5),
        readReceiptColor = Color(0xFF00E5FF),
        accentColor = Color(0xFF60A5FA),
        decorDotColor = Color(0xFFBAE6FD).copy(alpha = 0.16f),
        emptyStateTitleColor = Color(0xFFF8FAFC),
        emptyStateSubtitleColor = Color(0xFFCBD5E1),
        isDark = true
    )
}

@Composable
private fun ChatThemeWallpaperDecor(
    preset: ChatThemePreset,
    palette: ChatThemeVisualPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        when (preset) {
            ChatThemePreset.MIDNIGHT -> {
                val stars = listOf(
                    Triple(0.12f, 0.10f, 3.2f),
                    Triple(0.28f, 0.22f, 2.4f),
                    Triple(0.76f, 0.14f, 3.8f),
                    Triple(0.88f, 0.34f, 2.2f),
                    Triple(0.18f, 0.56f, 2.8f),
                    Triple(0.62f, 0.48f, 2.0f),
                    Triple(0.82f, 0.72f, 3.4f),
                    Triple(0.35f, 0.84f, 2.6f),
                    Triple(0.10f, 0.88f, 2.0f),
                    Triple(0.52f, 0.16f, 2.0f)
                )
                stars.forEach { (fx, fy, r) ->
                    drawCircle(
                        color = palette.decorDotColor,
                        radius = r * density,
                        center = Offset(w * fx, h * fy)
                    )
                }
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.05f),
                    radius = w * 0.42f,
                    center = Offset(w * 0.88f, h * 0.12f)
                )
            }
            ChatThemePreset.DEFAULT -> {
                // Faint tiled geometric & study doodle pattern (zero bitmap allocations)
                val step = 88.dp.toPx()
                val stroke = Stroke(width = 1.15.dp.toPx())
                val motifColor = palette.decorDotColor
                val cols = (w / step).toInt() + 2
                val rows = (h / step).toInt() + 2
                for (row in 0 until rows) {
                    val xOffset = if (row % 2 == 0) 0f else step * 0.5f
                    val cy = row * step + step * 0.42f
                    for (col in -1 until cols) {
                        val cx = col * step + xOffset + step * 0.42f
                        when ((row * 3 + col).mod(4)) {
                            0 -> {
                                // Subtle hollow circle & inner dot
                                drawCircle(
                                    color = motifColor,
                                    radius = 8.dp.toPx(),
                                    center = Offset(cx, cy),
                                    style = stroke
                                )
                                drawCircle(
                                    color = motifColor,
                                    radius = 2.dp.toPx(),
                                    center = Offset(cx, cy)
                                )
                            }
                            1 -> {
                                // Subtle open-book / notebook card glyph
                                val rectW = 14.dp.toPx()
                                val rectH = 11.dp.toPx()
                                rotate(degrees = -12f, pivot = Offset(cx, cy)) {
                                    drawRect(
                                        color = motifColor,
                                        topLeft = Offset(cx - rectW / 2f, cy - rectH / 2f),
                                        size = Size(rectW, rectH),
                                        style = stroke
                                    )
                                    drawLine(
                                        color = motifColor,
                                        start = Offset(cx, cy - rectH / 2f),
                                        end = Offset(cx, cy + rectH / 2f),
                                        strokeWidth = stroke.width
                                    )
                                }
                            }
                            2 -> {
                                // Subtle rotated diamond
                                val side = 10.dp.toPx()
                                rotate(degrees = 45f, pivot = Offset(cx, cy)) {
                                    drawRect(
                                        color = motifColor,
                                        topLeft = Offset(cx - side / 2f, cy - side / 2f),
                                        size = Size(side, side),
                                        style = stroke
                                    )
                                }
                            }
                            else -> {
                                // Subtle study sparkle / plus cross
                                val arm = 5.5.dp.toPx()
                                drawLine(
                                    color = motifColor,
                                    start = Offset(cx - arm, cy),
                                    end = Offset(cx + arm, cy),
                                    strokeWidth = stroke.width
                                )
                                drawLine(
                                    color = motifColor,
                                    start = Offset(cx, cy - arm),
                                    end = Offset(cx, cy + arm),
                                    strokeWidth = stroke.width
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                drawCircle(
                    color = palette.decorDotColor,
                    radius = w * 0.38f,
                    center = Offset(w * 0.88f, h * 0.12f)
                )
                drawCircle(
                    color = palette.decorDotColor,
                    radius = w * 0.32f,
                    center = Offset(w * 0.12f, h * 0.78f)
                )
                drawCircle(
                    color = palette.decorDotColor.copy(alpha = palette.decorDotColor.alpha * 0.7f),
                    radius = w * 0.20f,
                    center = Offset(w * 0.55f, h * 0.42f)
                )
            }
        }
    }
}

@Composable
private fun InAppChatMediaViewerOverlay(
    message: ChatMessageDoc,
    senderLabel: String,
    allowSave: Boolean = !message.isViewLimitedMedia,
    onSaveToDevice: () -> Unit,
    onReply: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val mediaUrl = message.mediaUrl.orEmpty()
    val mediaName = message.mediaName?.takeIf { it.isNotBlank() }
        ?: if (message.messageType == "video") "Shared Video" else "Shared Photo"
    val timeLabel = remember(message.createdAt) {
        val ms = message.createdAt?.toDate()?.time
        if (ms == null) "" else SimpleDateFormat("MMM d • h:mm a", Locale.getDefault()).format(Date(ms))
    }

    var zoomScale by remember(message.id) { mutableFloatStateOf(1f) }
    var panOffset by remember(message.id) { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF8090B10))
            .testTag("in_app_media_viewer_overlay")
    ) {
        if (message.messageType == "image") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(message.id) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (zoomScale > 1.05f) {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                } else {
                                    zoomScale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(message.id) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val updatedScale = (zoomScale * zoom).coerceIn(1f, 4f)
                            zoomScale = updatedScale
                            if (updatedScale <= 1.02f) {
                                panOffset = Offset.Zero
                            } else {
                                val maxOffsetX = (size.width * (updatedScale - 1f)) / 2f
                                val maxOffsetY = (size.height * (updatedScale - 1f)) / 2f
                                panOffset = Offset(
                                    x = (panOffset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                                    y = (panOffset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                                )
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = mediaUrl,
                    contentDescription = mediaName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        }
                        .testTag("media_viewer_image")
                )
            }
        } else {
            val exoPlayer = remember(mediaUrl) {
                ExoPlayer.Builder(context).build().apply {
                    setMediaItem(MediaItem.fromUri(mediaUrl))
                    prepare()
                    playWhenReady = true
                }
            }
            DisposableEffect(exoPlayer) {
                onDispose {
                    runCatching {
                        exoPlayer.stop()
                        exoPlayer.release()
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 76.dp),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        if (view.player != exoPlayer) {
                            view.player = exoPlayer
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("media_viewer_video_player")
                )
            }
        }

        // Top Bar (Close + Sender Info + Reset Zoom)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("media_viewer_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close media viewer",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = senderLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (timeLabel.isNotBlank()) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.76f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (!allowSave) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFF59E0B).copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = Color(0xFFFCD34D),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (message.maxViews == 1) {
                                "View Once • No Save"
                            } else {
                                "View ${message.viewCount.coerceAtLeast(1)}/${message.maxViews} • No Save"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            } else if (message.messageType == "image" && zoomScale > 1.05f) {
                Surface(
                    onClick = {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = "Reset ${String.format(Locale.US, "%.1fx", zoomScale)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Bottom Bar (Caption + Save to Device & Reply actions)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val caption = message.text.trim()
            if (caption.isNotBlank() && !isAutoGeneratedMediaPlaceholderText(message)) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (allowSave) {
                    OutlinedButton(
                        onClick = onSaveToDevice,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("media_viewer_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save to Device", fontWeight = FontWeight.SemiBold)
                    }
                }
                Button(
                    onClick = onReply,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SnapPeerBlue,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("media_viewer_reply_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Reply,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reply", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private val chatMediaDownloadHttpClient by lazy { OkHttpClient() }

private suspend fun saveChatMediaToDevice(
    context: Context,
    message: ChatMessageDoc
): Result<String> = withContext(Dispatchers.IO) {
    runCatching {
        val url = message.mediaUrl?.takeIf { it.isNotBlank() }
            ?: error("Media link unavailable")
        val request = Request.Builder().url(url).build()
        val response = chatMediaDownloadHttpClient.newCall(request).execute()
        response.use { res ->
            if (!res.isSuccessful) {
                error("Download failed (${res.code})")
            }
            val body = res.body ?: error("Empty media response")
            val responseMime = res.header("Content-Type")?.substringBefore(';')?.trim()
            val resolvedMime = message.mediaMimeType?.takeIf { it.isNotBlank() }
                ?: responseMime
                ?: when (message.messageType) {
                    "image" -> "image/jpeg"
                    "video" -> "video/mp4"
                    "voice_note" -> "audio/mp4"
                    else -> "application/octet-stream"
                }
            val defaultExt = when {
                resolvedMime.contains("png", ignoreCase = true) -> "png"
                resolvedMime.contains("webp", ignoreCase = true) -> "webp"
                resolvedMime.contains("jpeg", ignoreCase = true) || resolvedMime.contains("jpg", ignoreCase = true) -> "jpg"
                resolvedMime.contains("mp4", ignoreCase = true) && message.messageType == "video" -> "mp4"
                resolvedMime.contains("webm", ignoreCase = true) -> "webm"
                resolvedMime.contains("mpeg", ignoreCase = true) || resolvedMime.contains("mp3", ignoreCase = true) -> "mp3"
                resolvedMime.contains("aac", ignoreCase = true) -> "aac"
                message.messageType == "voice_note" -> "m4a"
                message.messageType == "video" -> "mp4"
                else -> "jpg"
            }
            val rawBase = (message.mediaName ?: "StudyVerse_${message.messageType}_${System.currentTimeMillis()}")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(48)
            val fileName = if (rawBase.contains('.')) rawBase else "$rawBase.$defaultExt"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val (collectionUri, relativeDir, savedToast) = when (message.messageType) {
                    "image" -> Triple(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        "${Environment.DIRECTORY_PICTURES}/StudyVerse",
                        "Photo saved to Gallery"
                    )
                    "video" -> Triple(
                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                        "${Environment.DIRECTORY_MOVIES}/StudyVerse",
                        "Video saved to Gallery"
                    )
                    "voice_note" -> Triple(
                        MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                        "${Environment.DIRECTORY_MUSIC}/StudyVerse",
                        "Voice note saved to Music"
                    )
                    else -> Triple(
                        MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                        "${Environment.DIRECTORY_DOWNLOADS}/StudyVerse",
                        "Saved to Downloads"
                    )
                }
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, resolvedMime)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativeDir)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val itemUri = resolver.insert(collectionUri, values)
                    ?: error("Unable to create device media entry")
                try {
                    resolver.openOutputStream(itemUri)?.use { out ->
                        body.byteStream().use { input -> input.copyTo(out) }
                    } ?: error("Unable to open output stream")
                    val completeValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    resolver.update(itemUri, completeValues, null, null)
                } catch (t: Throwable) {
                    runCatching { resolver.delete(itemUri, null, null) }
                    throw t
                }
                savedToast
            } else {
                val targetDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir,
                    "StudyVerse"
                ).apply { mkdirs() }
                val destFile = File(targetDir, fileName)
                FileOutputStream(destFile).use { out ->
                    body.byteStream().use { input -> input.copyTo(out) }
                }
                "Saved to Downloads/StudyVerse"
            }
        }
    }
}

private val AUTO_GENERATED_MEDIA_FILENAME_REGEX = Regex(
    "^(IMG|VID|PXL|DSC|DCIM|Screenshot|Screen_Recording|chat_capture|tutor_capture|media|image|photo|video)[-_ .0-9a-zA-Z]*\\.(jpg|jpeg|png|webp|heic|heif|mp4|mov|webm|3gp|mkv)$",
    RegexOption.IGNORE_CASE
)

private fun isAutoGeneratedMediaPlaceholderText(message: ChatMessageDoc): Boolean {
    if (message.isDeleted || message.mediaUrl.isNullOrBlank()) return false
    if (message.messageType != "image" && message.messageType != "video") return false
    val trimmed = message.text.trim()
    if (trimmed.isEmpty()) return true
    val lower = trimmed.lowercase(Locale.ROOT)
    if (lower == "photo" ||
        lower == "video" ||
        lower == "image" ||
        lower == "shared a photo" ||
        lower == "shared a video" ||
        lower == "shared photo" ||
        lower == "shared video" ||
        lower == "shared image" ||
        lower.startsWith("shared photo:") ||
        lower.startsWith("shared video:") ||
        lower.startsWith("shared image:") ||
        lower.startsWith("photo:") ||
        lower.startsWith("video:") ||
        lower.startsWith("🔒 photo") ||
        lower.startsWith("🔒 video") ||
        lower.startsWith("photo • 1x") ||
        lower.startsWith("photo • 2x") ||
        lower.startsWith("video • 1x") ||
        lower.startsWith("video • 2x")
    ) {
        return true
    }
    val mediaName = message.mediaName?.trim().orEmpty()
    if (mediaName.isNotEmpty() && trimmed.equals(mediaName, ignoreCase = true)) {
        return true
    }
    if (AUTO_GENERATED_MEDIA_FILENAME_REGEX.matches(trimmed)) {
        return true
    }
    return false
}

private enum class OptimisticMediaUploadStatus {
    UPLOADING,
    CANCELLED,
    FAILED
}

private data class OptimisticMediaUploadItem(
    val localId: String,
    val uri: Uri,
    val kind: ChatMediaKind,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val caption: String,
    val replyToMessageId: String?,
    val replyPreviewText: String?,
    val attachment: ValidatedMediaAttachment,
    val progress: Float = 0.06f,
    val status: OptimisticMediaUploadStatus = OptimisticMediaUploadStatus.UPLOADING,
    val errorMessage: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
    val maxViews: Int = 0,
    val localCachePath: String? = null,
    val fontStyle: String = ChatMessageFontStyle.DEFAULT.id
)

@Composable
private fun OptimisticMediaUploadBubble(
    item: OptimisticMediaUploadItem,
    themePalette: ChatThemeVisualPalette,
    fontStylePreset: ChatMessageFontStyle = ChatMessageFontStyle.DEFAULT,
    onCancelUpload: () -> Unit,
    onRetryUpload: () -> Unit,
    onDismissUpload: () -> Unit
) {
    val context = LocalContext.current
    val percent = (item.progress * 100f).roundToInt().coerceIn(1, 99)
    val animatedProgress by animateFloatAsState(
        targetValue = item.progress.coerceIn(0.05f, 0.99f),
        animationSpec = tween(durationMillis = 180),
        label = "optimisticMediaUploadProgress"
    )
    val videoThumbnail by produceState<Bitmap?>(initialValue = null, item.uri, item.localCachePath, item.kind) {
        value = if (item.kind == ChatMediaKind.VIDEO) {
            extractSafeVideoThumbnail(context, item.uri, item.localCachePath)
        } else {
            null
        }
    }
    val bubbleShape = RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 4.dp,
        bottomStart = 12.dp,
        bottomEnd = 12.dp
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp)
            .testTag("optimistic_media_bubble_${item.localId}"),
        horizontalAlignment = Alignment.End
    ) {
        Surface(
            shape = bubbleShape,
            color = themePalette.sentBubbleColor,
            border = BorderStroke(0.75.dp, themePalette.sentBubbleBorder),
            shadowElevation = 0.5.dp,
            modifier = Modifier.widthIn(min = 204.dp, max = 268.dp)
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF101626)),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.kind == ChatMediaKind.VIDEO) {
                        if (videoThumbnail != null) {
                            Image(
                                bitmap = videoThumbnail!!.asImageBitmap(),
                                contentDescription = "Uploading video preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color(0xFF0F172A), Color(0xFF1E293B))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video upload preview",
                                    tint = Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                    } else {
                        AsyncImage(
                            model = item.uri,
                            contentDescription = "Uploading ${item.kind.label}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (item.kind == ChatMediaKind.VIDEO) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Video",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    if (item.maxViews > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF111827).copy(alpha = 0.84f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFFFCD34D),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "${item.maxViews}x View",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Dark translucent overlay over thumbnail while uploading, cancelled, or failed
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.48f))
                    )

                    if (item.status == OptimisticMediaUploadStatus.UPLOADING) {
                        // Center circular progress ring + tappable X cancel button
                        Box(
                            modifier = Modifier.size(62.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.72f),
                                modifier = Modifier.size(56.dp)
                            ) {}
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.size(56.dp),
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.24f),
                                strokeWidth = 3.5.dp
                            )
                            IconButton(
                                onClick = onCancelUpload,
                                modifier = Modifier
                                    .size(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .testTag("cancel_media_upload_${item.localId}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Cancel media upload",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = "Uploading $percent%",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        // Failed or Cancelled: show dismiss X in top-right and prominent ↑ Retry pill in center
                        IconButton(
                            onClick = onDismissUpload,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(38.dp)
                                .testTag("dismiss_media_upload_${item.localId}")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove failed upload",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            onClick = onRetryUpload,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.78f),
                            border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("retry_media_upload_${item.localId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowUpward,
                                    contentDescription = "Retry upload",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Retry",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.68f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = if (item.status == OptimisticMediaUploadStatus.CANCELLED) {
                                    "Cancelled"
                                } else {
                                    "Tap Retry to send"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (item.caption.isNotBlank()) {
                    Text(
                        text = item.caption,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = fontStylePreset.fontFamily,
                            fontWeight = fontStylePreset.fontWeight,
                            fontStyle = fontStylePreset.fontStyle
                        ),
                        color = themePalette.sentTextColor,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 1.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (item.status) {
                            OptimisticMediaUploadStatus.UPLOADING -> "Sending ${item.kind.label.lowercase()}..."
                            OptimisticMediaUploadStatus.CANCELLED -> "Upload cancelled"
                            OptimisticMediaUploadStatus.FAILED -> "Upload failed"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.status == OptimisticMediaUploadStatus.UPLOADING) {
                            themePalette.sentMetaColor
                        } else {
                            Color(0xFFD32F2F)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun PeerInChatPeekBadge(
    peerName: String,
    photoUrl: String?,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "peerInChatPeek")
    val bobDp by transition.animateFloat(
        initialValue = 0f,
        targetValue = -3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "peerInChatBobDp"
    )
    val pulseScale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "peerInChatPulseScale"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "peerInChatPulseAlpha"
    )

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 16.dp, bottomStart = 6.dp),
        color = SnapWhite.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, SnapOnlineGreen.copy(alpha = 0.35f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .offset(y = (6f + bobDp).dp)
            .testTag("chat_peer_in_chat_peek_badge")
    ) {
        Row(
            modifier = Modifier.padding(start = 5.dp, end = 11.dp, top = 4.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(modifier = Modifier.size(32.dp)) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(SnapWhite)
                        .border(1.8.dp, SnapOnlineGreen, CircleShape)
                        .padding(1.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = "$peerName is in chat",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(SnapLightGray),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = peerName.take(1).uppercase(Locale.getDefault()),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = SnapOnlineGreen
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(13.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .scale(pulseScale)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(SnapOnlineGreen)
                    )
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(SnapOnlineGreen)
                            .border(1.5.dp, SnapWhite, CircleShape)
                    )
                }
            }

            Text(
                text = "In chat",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = SnapCharcoal,
                maxLines = 1
            )
        }
    }
}

private class ProgressCountingRequestBody(
    private val delegate: RequestBody,
    private val onProgress: (Float) -> Unit
) : RequestBody() {
    override fun contentType(): MediaType? = delegate.contentType()
    override fun contentLength(): Long = runCatching { delegate.contentLength() }.getOrDefault(-1L)

    override fun writeTo(sink: BufferedSink) {
        val totalBytes = contentLength().coerceAtLeast(1L)
        var bytesWritten = 0L
        val countingSink = object : ForwardingSink(sink) {
            override fun write(source: Buffer, byteCount: Long) {
                super.write(source, byteCount)
                bytesWritten += byteCount
                onProgress((bytesWritten.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
            }
        }
        val buffered = countingSink.buffer()
        delegate.writeTo(buffered)
        buffered.flush()
    }
}

private suspend fun extractSafeVideoThumbnail(
    context: Context,
    uri: Uri,
    localCachePath: String? = null,
    maxSizePx: Int = 640
): Bitmap? = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        val filePath = localCachePath
            ?.takeIf { it.isNotBlank() }
            ?.let(::File)
            ?.takeIf { it.exists() && it.canRead() && it.length() > 0L }
            ?.absolutePath
            ?: uri.takeIf { it.scheme == "file" && !it.path.isNullOrBlank() }
                ?.path
                ?.let(::File)
                ?.takeIf { it.exists() && it.canRead() && it.length() > 0L }
                ?.absolutePath

        if (filePath != null) {
            retriever.setDataSource(filePath)
        } else {
            retriever.setDataSource(context.applicationContext, uri)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            retriever.getScaledFrameAtTime(
                0L,
                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                maxSizePx,
                maxSizePx
            )
        } else {
            val raw = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (raw != null && maxOf(raw.width, raw.height) > maxSizePx) {
                val ratio = maxSizePx.toFloat() / maxOf(raw.width, raw.height).toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * ratio).roundToInt().coerceAtLeast(1),
                    (raw.height * ratio).roundToInt().coerceAtLeast(1),
                    true
                )
                if (scaled !== raw) runCatching { raw.recycle() }
                scaled
            } else {
                raw
            }
        }
    } catch (_: Throwable) {
        null
    } finally {
        runCatching { retriever.release() }
    }
}

private suspend fun uploadChatMediaWithProgress(
    context: Context,
    attachment: ValidatedMediaAttachment,
    localCachePath: String? = null,
    callRef: AtomicReference<Call?>,
    onProgress: (Float) -> Unit
): MediaUploadResult = withContext(Dispatchers.IO) {
    if (!CloudinaryConfig.isConfigured()) {
        return@withContext MediaUploadResult.NotConfigured(
            "Cloudinary unsigned upload keys are not set."
        )
    }
    val cloudName = CloudinaryConfig.cloudName
    val uploadPreset = CloudinaryConfig.uploadPreset
    val mainHandler = Handler(Looper.getMainLooper())
    var lastPostedFraction = -1f
    var lastPostedTimeMs = 0L

    fun postProgressToMain(value: Float) {
        val now = System.currentTimeMillis()
        if (value - lastPostedFraction >= 0.02f || now - lastPostedTimeMs >= 70L || value >= 0.95f) {
            lastPostedFraction = value
            lastPostedTimeMs = now
            mainHandler.post { onProgress(value) }
        }
    }

    var preparedTempFile: File? = null
    try {
        val preparedRes = when (attachment.kind) {
            ChatMediaKind.IMAGE -> prepareCompressedImageTempFile(
                context = context,
                uri = attachment.uri,
                displayName = attachment.displayName,
                localCachePath = localCachePath
            )
            ChatMediaKind.VIDEO -> prepareStreamedMediaTempFile(
                context = context,
                uri = attachment.uri,
                displayName = attachment.displayName,
                mimeType = attachment.mimeType,
                maxBytes = MAX_CHAT_VIDEO_UPLOAD_BYTES,
                mediaLabel = "video",
                localCachePath = localCachePath
            )
            else -> prepareStreamedMediaTempFile(
                context = context,
                uri = attachment.uri,
                displayName = attachment.displayName,
                mimeType = attachment.mimeType,
                maxBytes = attachment.kind.maxBytes,
                mediaLabel = attachment.kind.label.lowercase(Locale.ROOT),
                localCachePath = localCachePath
            )
        }

        val prepared = preparedRes.getOrElse { err ->
            return@withContext MediaUploadResult.Failure(
                err.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Could not send media, try a smaller file"
            )
        }
        preparedTempFile = prepared.tempFile
        if (!isActive) throw CancellationException("Upload cancelled")

        postProgressToMain(0.14f)

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()

        val resolvedMime = prepared.mimeType.ifBlank { "application/octet-stream" }
        val fileBody = prepared.tempFile.asRequestBody(resolvedMime.toMediaTypeOrNull())
        val progressBody = ProgressCountingRequestBody(fileBody) { fraction ->
            val mapped = 0.14f + (fraction * 0.82f)
            postProgressToMain(mapped)
        }

        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("upload_preset", uploadPreset)
            .addFormDataPart("folder", "studyverse_chat")
            .addFormDataPart("file", prepared.displayName, progressBody)
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/auto/upload")
            .post(multipart)
            .build()

        val call = client.newCall(request)
        callRef.set(call)
        try {
            call.execute().use { response ->
                if (!isActive) throw CancellationException("Upload cancelled")
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val apiErr = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull().orEmpty()
                    return@withContext MediaUploadResult.Failure(
                        apiErr.ifBlank { "Could not send media, try a smaller file (HTTP ${response.code})" }
                    )
                }
                val json = JSONObject(rawBody)
                val secureUrl = json.optString("secure_url").trim()
                if (!secureUrl.startsWith("https://")) {
                    return@withContext MediaUploadResult.Failure("Could not send media, try a smaller file")
                }
                val uploadedBytes = json.optLong("bytes", prepared.sizeBytes)
                MediaUploadResult.Success(
                    secureUrl = secureUrl,
                    bytes = uploadedBytes,
                    displayName = prepared.displayName
                )
            }
        } finally {
            callRef.set(null)
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: OutOfMemoryError) {
        MediaUploadResult.Failure("Could not send media, try a smaller file")
    } catch (t: Throwable) {
        if (!isActive) throw CancellationException("Upload cancelled")
        MediaUploadResult.Failure(
            t.localizedMessage?.takeIf { it.isNotBlank() } ?: "Could not send media, try a smaller file"
        )
    } finally {
        runCatching { preparedTempFile?.delete() }
    }
}

private enum class ChatMessageFontStyle(
    val id: String,
    val label: String,
    val fontFamily: FontFamily,
    val fontWeight: FontWeight,
    val fontStyle: FontStyle
) {
    DEFAULT("default", "Default", FontFamily.Default, FontWeight.Normal, FontStyle.Normal),
    CLASSIC("classic", "Classic", FontFamily.Serif, FontWeight.Normal, FontStyle.Normal),
    BOLD("bold", "Bold", FontFamily.SansSerif, FontWeight.Bold, FontStyle.Normal),
    ITALIC("italic", "Italic", FontFamily.SansSerif, FontWeight.Normal, FontStyle.Italic),
    MONO("mono", "Mono", FontFamily.Monospace, FontWeight.Medium, FontStyle.Normal);

    companion object {
        fun fromId(id: String?): ChatMessageFontStyle {
            val normalized = id?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return when (normalized) {
                "serif" -> CLASSIC
                "monospace" -> MONO
                "cursive" -> ITALIC
                else -> entries.firstOrNull { it.id == normalized } ?: DEFAULT
            }
        }
    }
}

private const val CHAT_FONT_PREFS_NAME = "studyverse_chat_font_prefs"
private const val CHAT_FONT_STYLE_KEY = "selected_chat_font_style"

private fun readSavedChatFontStyle(context: Context): ChatMessageFontStyle {
    val prefs = context.applicationContext.getSharedPreferences(CHAT_FONT_PREFS_NAME, Context.MODE_PRIVATE)
    return ChatMessageFontStyle.fromId(prefs.getString(CHAT_FONT_STYLE_KEY, ChatMessageFontStyle.DEFAULT.id))
}

private fun saveChatFontStyle(context: Context, style: ChatMessageFontStyle) {
    context.applicationContext
        .getSharedPreferences(CHAT_FONT_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(CHAT_FONT_STYLE_KEY, style.id)
        .apply()
}

@Composable
private fun ChatFontStylePickerTray(
    selectedStyle: ChatMessageFontStyle,
    onSelectStyle: (ChatMessageFontStyle) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SnapWhite,
        modifier = modifier
            .fillMaxWidth()
            .testTag("chat_font_style_picker_tray")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = SnapHairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Font Style",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = SnapCharcoal
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_font_style_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardHide,
                        contentDescription = "Hide font style picker",
                        tint = SnapMutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChatMessageFontStyle.entries.forEach { preset ->
                    val isSelected = preset == selectedStyle
                    Surface(
                        onClick = { onSelectStyle(preset) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) SnapPeerBlue.copy(alpha = 0.14f) else SnapLightGray,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) SnapPeerBlue else SnapHairline
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("chat_font_style_option_${preset.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Aa",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = preset.fontFamily,
                                    fontWeight = preset.fontWeight,
                                    fontStyle = preset.fontStyle
                                ),
                                color = if (isSelected) SnapPeerBlue else SnapCharcoal
                            )
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) SnapPeerBlue else SnapMutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatInputBar(
    controller: ChatComposerController,
    isMessagingRestricted: Boolean,
    isPeerBlocked: Boolean,
    isBlockedByPeer: Boolean,
    isEditing: Boolean,
    isSending: Boolean,
    hasReadyCloudMedia: Boolean,
    showEmojiTray: Boolean,
    showFontStyleTray: Boolean,
    selectedFontStyle: ChatMessageFontStyle,
    focusRequester: FocusRequester,
    onTextChange: (String) -> Unit,
    onCameraClick: () -> Unit,
    onMicClick: () -> Unit,
    onToggleEmojiTray: () -> Unit,
    onToggleFontStyleTray: () -> Unit,
    onAttachClick: () -> Unit,
    onSend: (String) -> Unit
) {
    val currentText = controller.text
    val hasSendableContent = if (isEditing) {
        currentText.isNotBlank()
    } else {
        currentText.isNotBlank() || hasReadyCloudMedia
    }
    val showSendButton = (hasSendableContent && !isMessagingRestricted) || isEditing
    val canTriggerSend = hasSendableContent && !isMessagingRestricted && !(isEditing && isSending)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = onCameraClick,
            enabled = !isMessagingRestricted && !isEditing,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("chat_camera_button")
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(SnapLightGray),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = "Capture photo",
                    tint = if (!isMessagingRestricted && !isEditing) {
                        SnapCharcoal
                    } else {
                        SnapMutedText.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SnapLightGray,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (currentText.isEmpty()) {
                        Text(
                            text = when {
                                isPeerBlocked -> "You blocked this user"
                                isBlockedByPeer -> "Unavailable to this user"
                                isEditing -> "Edit message..."
                                else -> "Send chat"
                            },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = selectedFontStyle.fontFamily,
                                fontWeight = selectedFontStyle.fontWeight,
                                fontStyle = selectedFontStyle.fontStyle
                            ),
                            color = SnapMutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = currentText,
                        onValueChange = { updated ->
                            controller.text = updated
                            onTextChange(updated)
                        },
                        enabled = !isMessagingRestricted,
                        singleLine = false,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (canTriggerSend) {
                                    onSend(currentText)
                                }
                            }
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = SnapCharcoal,
                            fontFamily = selectedFontStyle.fontFamily,
                            fontWeight = selectedFontStyle.fontWeight,
                            fontStyle = selectedFontStyle.fontStyle
                        ),
                        cursorBrush = SolidColor(SnapPeerBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .testTag("chat_message_input")
                    )
                }

                IconButton(
                    onClick = onToggleFontStyleTray,
                    enabled = !isMessagingRestricted,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("chat_font_style_button")
                ) {
                    val isFontHighlighted = showFontStyleTray || selectedFontStyle != ChatMessageFontStyle.DEFAULT
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = selectedFontStyle.fontFamily,
                            fontStyle = selectedFontStyle.fontStyle
                        ),
                        color = when {
                            isMessagingRestricted -> SnapMutedText.copy(alpha = 0.45f)
                            isFontHighlighted -> SnapPeerBlue
                            else -> SnapCharcoal
                        }
                    )
                }
            }
        }

        IconButton(
            onClick = onToggleEmojiTray,
            enabled = !isMessagingRestricted,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("chat_emoji_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEmotions,
                contentDescription = if (showEmojiTray) "Close emoji picker" else "Open emoji picker",
                tint = when {
                    isMessagingRestricted -> SnapMutedText.copy(alpha = 0.45f)
                    showEmojiTray -> SnapPeerBlue
                    else -> SnapCharcoal
                },
                modifier = Modifier.size(22.dp)
            )
        }

        IconButton(
            onClick = onAttachClick,
            enabled = !isMessagingRestricted && !isEditing,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("chat_attach_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoLibrary,
                contentDescription = "Attach media or voice note",
                tint = if (!isMessagingRestricted && !isEditing) {
                    SnapCharcoal
                } else {
                    SnapMutedText.copy(alpha = 0.45f)
                },
                modifier = Modifier.size(22.dp)
            )
        }

        if (showSendButton) {
            IconButton(
                onClick = { onSend(currentText) },
                enabled = canTriggerSend,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_send_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (canTriggerSend) SnapPeerBlue else SnapLightGray),
                    contentAlignment = Alignment.Center
                ) {
                    if (isEditing && isSending) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = SnapWhite
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = if (isEditing) "Save edited message" else "Send message",
                            tint = if (canTriggerSend) SnapWhite else SnapMutedText.copy(alpha = 0.55f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        } else {
            IconButton(
                onClick = onMicClick,
                enabled = !isMessagingRestricted,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_mic_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SnapLightGray),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Record voice note",
                        tint = if (!isMessagingRestricted) {
                            SnapCharcoal
                        } else {
                            SnapMutedText.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaSendPreviewOverlay(
    uri: Uri,
    kind: ChatMediaKind,
    peerName: String,
    initialCaption: String,
    onDismiss: () -> Unit,
    onSend: (caption: String, maxViews: Int) -> Unit
) {
    val context = LocalContext.current
    var caption by remember(uri) { mutableStateOf(initialCaption) }
    var selectedMaxViews by remember(uri) { mutableIntStateOf(0) } // 0 = ∞ Keep, 1 = 1x, 2 = 2x

    val videoPreviewBitmap by produceState<Bitmap?>(initialValue = null, uri, kind) {
        value = if (kind == ChatMediaKind.VIDEO) {
            extractSafeVideoThumbnail(context, uri)
        } else {
            null
        }
    }

    val modeBannerText = when (selectedMaxViews) {
        1 -> "View Once • Disappears after 1 open • Saving blocked"
        2 -> "View Twice • Disappears after 2 opens • Saving blocked"
        else -> "Keep in chat • Unlimited views"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070A12))
            .imePadding()
            .testTag("media_send_preview_overlay")
    ) {
        // Center Media Preview
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 76.dp, bottom = 156.dp),
            contentAlignment = Alignment.Center
        ) {
            if (kind == ChatMediaKind.VIDEO) {
                if (videoPreviewBitmap != null) {
                    Box(contentAlignment = Alignment.Center) {
                        Image(
                            bitmap = videoPreviewBitmap!!.asImageBitmap(),
                            contentDescription = "Selected video preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.7f)),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Video ready",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.45f)),
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Videocam,
                                    contentDescription = "Video ready to send",
                                    tint = Color.White,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }
                        Text(
                            text = "Video ready to send",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            } else {
                AsyncImage(
                    model = uri,
                    contentDescription = "Selected ${kind.label} preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top Bar (Close + Recipient)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("media_preview_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cancel media send",
                    tint = Color.White
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Send ${kind.label} to $peerName",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = modeBannerText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selectedMaxViews > 0) Color(0xFFFCD34D) else Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Bottom Bar: View-Limit Selector Pills (∞ Keep / 1x / 2x) + Caption + Send Button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.90f))
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Crisp ∞ / 1x / 2x toggle pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val options = listOf(
                    Triple(0, "Keep", Icons.Rounded.AllInclusive),
                    Triple(1, "1x View Once", Icons.Rounded.LooksOne),
                    Triple(2, "2x View Twice", Icons.Rounded.LooksTwo)
                )
                options.forEach { (limit, label, icon) ->
                    val isSelected = selectedMaxViews == limit
                    val accent = when (limit) {
                        0 -> SnapPeerBlue
                        1 -> Color(0xFFF59E0B)
                        else -> Color(0xFF10B981)
                    }
                    Surface(
                        onClick = { selectedMaxViews = limit },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) accent else Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) accent else Color.White.copy(alpha = 0.30f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("media_view_limit_$limit")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Caption Input + Send FAB
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (caption.isEmpty()) {
                            Text(
                                text = "Add a caption...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                        BasicTextField(
                            value = caption,
                            onValueChange = { if (it.length <= 500) caption = it },
                            maxLines = 3,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(SnapPeerBlue),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("media_preview_caption_input")
                        )
                    }
                }

                Surface(
                    onClick = { onSend(caption.trim(), selectedMaxViews) },
                    shape = CircleShape,
                    color = SnapPeerBlue,
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("media_preview_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send ${kind.label}",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun isChatSystemAlertMessage(message: ChatMessageDoc): Boolean {
    if (message.isDeleted || message.messageType != "text") return false
    val trimmed = message.text.trim()
    return (trimmed.startsWith("📸") && trimmed.contains("took a screenshot", ignoreCase = true)) ||
        (trimmed.startsWith("💾") && trimmed.contains("saved your", ignoreCase = true))
}

@Composable
private fun ChatSystemAlertPill(
    message: ChatMessageDoc,
    themePalette: ChatThemeVisualPalette
) {
    val isScreenshot = message.text.trim().startsWith("📸")
    val pillBg = if (themePalette.isDark) {
        if (isScreenshot) Color(0xFF2D1F28) else Color(0xFF1E2B33)
    } else {
        if (isScreenshot) Color(0xFFFFF1F2) else Color(0xFFEFF6FF)
    }
    val pillBorder = if (themePalette.isDark) {
        if (isScreenshot) Color(0xFF5B2B3F) else Color(0xFF2E495C)
    } else {
        if (isScreenshot) Color(0xFFFECDD3) else Color(0xFFBFDBFE)
    }
    val textColor = if (themePalette.isDark) {
        if (isScreenshot) Color(0xFFFDA4AF) else Color(0xFF93C5FD)
    } else {
        if (isScreenshot) Color(0xFF9F1239) else Color(0xFF1E40AF)
    }
    val timeLabel = remember(message.createdAt) {
        val ms = message.createdAt?.toDate()?.time
        if (ms == null) {
            ""
        } else {
            CHAT_TIME_FORMATTER.get()?.format(Date(ms))?.lowercase(Locale.getDefault()) ?: ""
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp, horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = pillBg,
            border = BorderStroke(1.dp, pillBorder),
            shadowElevation = 0.5.dp,
            modifier = Modifier.testTag("chat_system_alert_pill_${message.id}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = message.text.trim(),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    ),
                    color = textColor,
                    textAlign = TextAlign.Center
                )
                if (timeLabel.isNotBlank()) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = textColor.copy(alpha = 0.72f)
                    )
                }
            }
        }
    }
}

private fun showLocalSecurityAlertNotification(
    context: Context,
    conversationId: String,
    peerName: String,
    alertText: String
) {
    if (!StudyVerseNotificationContract.isPostNotificationsGranted(context)) return
    StudyVerseNotificationContract.ensureNotificationChannels(context)
    val openIntent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(StudyVerseNotificationContract.EXTRA_CONVERSATION_ID, conversationId)
    }
    val pendingIntent = PendingIntent.getActivity(
        context,
        conversationId.hashCode(),
        openIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(context, StudyVerseNotificationContract.CHANNEL_MESSAGES)
        .setSmallIcon(R.mipmap.ic_launcher)
        .setContentTitle(peerName)
        .setContentText(alertText)
        .setStyle(NotificationCompat.BigTextStyle().bigText(alertText))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)
        .setContentIntent(pendingIntent)
        .build()

    runCatching {
        NotificationManagerCompat.from(context).notify(
            (conversationId + alertText).hashCode() and 0x7FFFFFFF,
            notification
        )
    }
}



